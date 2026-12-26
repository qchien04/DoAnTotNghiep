package com.doan.core.business.service.impl;

import com.doan.core.business.dto.complaint.ComplaintHandleRequest;
import com.doan.core.business.dto.complaint.ComplaintResponse;
import com.doan.core.business.dto.complaint.LandlordComplaintFilterRequest;
import com.doan.core.business.dto.complaint.TenantComplaintFilterRequest;
import com.doan.core.business.dto.complaint.TenantComplaintRequest;
import com.doan.core.business.entity.Complaint;
import com.doan.core.business.entity.ContractTenant;
import com.doan.core.business.enums.ComplaintSeverity;
import com.doan.core.business.enums.ComplaintStatus;
import com.doan.core.business.entity.Notification;
import com.doan.core.business.enums.NotificationType;
import com.doan.core.business.repository.ComplaintRepository;
import com.doan.core.business.repository.ContractTenantRepository;
import com.doan.core.business.repository.NotificationRepository;
import com.doan.core.business.service.ComplaintService;
import com.doan.core.common.data.PageResponse;
import com.doan.core.common.exception.BaseException;
import com.doan.core.common.exception.ErrorCode;
import com.doan.core.common.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class ComplaintServiceImpl implements ComplaintService {

    private final ComplaintRepository complaintRepository;
    private final ContractTenantRepository contractTenantRepository;
    private final NotificationRepository notificationRepository;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ComplaintResponse> getComplaints(LandlordComplaintFilterRequest filter) {
        Long landlordId = SecurityUtils.getCurrentUserId();
        if (filter == null) {
            filter = new LandlordComplaintFilterRequest();
        }
        String kw = filter.getResolvedKeyword();
        Pageable pageable = filter.toPageable();

        log.info(
                "Lấy danh sách khiếu nại báo hỏng cho chủ trọ id: {}, tòa: {}, trạng thái: {}, keyword: {}, pageable: {}",
                landlordId, filter.getBuildingId(), filter.getStatus(), kw, pageable);
        Page<Complaint> complaints = complaintRepository.filterComplaints(landlordId, filter.getBuildingId(), filter.getStatus(), kw,
                pageable);

        Page<ComplaintResponse> dtoPage = complaints.map(ComplaintResponse::fromEntity);
        return PageResponse.from(dtoPage);
    }

    @Override
    @Transactional(readOnly = true)
    public ComplaintResponse getComplaintForLandlord(Long complaintId) {
        Long landlordId = SecurityUtils.getCurrentUserId();
        Complaint complaint = complaintRepository.findByIdAndContractLandlordId(complaintId, landlordId)
                .orElseThrow(() -> new BaseException(ErrorCode.COMPLAINT_NOT_FOUND));

        return ComplaintResponse.fromEntity(complaint);
    }

    @Override
    @Transactional
    public ComplaintResponse handleComplaint(Long complaintId, ComplaintHandleRequest request) {
        Long landlordId = SecurityUtils.getCurrentUserId();
        log.info("Xử lý khiếu nại id: {} của chủ trọ: {}, trạng thái mới: {}", complaintId, landlordId,
                request.getStatus());

        Complaint complaint = complaintRepository.findByIdAndContractLandlordId(complaintId, landlordId)
                .orElseThrow(() -> new BaseException(ErrorCode.COMPLAINT_NOT_FOUND));

        ComplaintStatus newStatus = request.getStatus();

        complaint.setStatus(newStatus);
        complaint.setResolutionNote(request.getResolutionNote());

        if (newStatus == ComplaintStatus.RESOLVED) {
            complaint.setResolvedAt(LocalDateTime.now());
        }

        Complaint updated = complaintRepository.save(complaint);

        // Bắn thông báo đẩy cho khách thuê
        if (complaint.getTenant() != null && complaint.getTenant().getUser() != null) {
            String statusLabel = toVietnameseStatus(updated.getStatus());
            String noteSuffix = (updated.getResolutionNote() != null && !updated.getResolutionNote().isBlank())
                    ? ". Ghi chú từ chủ trọ: " + updated.getResolutionNote().trim()
                    : "";
            Notification n = Notification.builder()
                    .user(complaint.getTenant().getUser())
                    .title("Cập nhật tiến độ xử lý khiếu nại: " + complaint.getTitle())
                    .content("Trạng thái mới: " + statusLabel + noteSuffix)
                    .notificationType(NotificationType.COMPLAINT)
                    .relatedEntityType("COMPLAINT")
                    .relatedEntityId(complaint.getId())
                    .isRead(false)
                    .build();
            notificationRepository.save(n);
        }

        return ComplaintResponse.fromEntity(updated);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ComplaintResponse> getMyComplaints(TenantComplaintFilterRequest filter) {
        Long userId = SecurityUtils.getCurrentUserId();
        if (filter == null) {
            filter = new TenantComplaintFilterRequest();
        }
        String kw = filter.getResolvedKeyword();
        Pageable pageable = filter.toPageable();

        log.info(
                "Lấy danh sách khiếu nại của người thuê userId: {}, status: {}, severity: {}, keyword: {}, pageable: {}",
                userId, filter.getStatus(), filter.getSeverity(), kw, pageable);
        Page<Complaint> complaints = complaintRepository.filterTenantComplaints(
                userId, filter.getStatus(), filter.getSeverity(), kw, pageable);
        Page<ComplaintResponse> dtoPage = complaints.map(ComplaintResponse::fromEntity);
        return PageResponse.from(dtoPage);
    }

    @Override
    @Transactional
    public ComplaintResponse createComplaint(TenantComplaintRequest request) {
        Long userId = SecurityUtils.getCurrentUserId();

        ContractTenant ct = contractTenantRepository.findByContractIdAndUserId(request.getContractId(), userId)
                .orElseThrow(() -> new BaseException(ErrorCode.BAD_REQUEST,
                        "Hợp đồng không tồn tại, đã kết thúc hoặc bạn không tham gia hợp đồng này"));

        ComplaintSeverity sev = request.getUrgency() != null ? request.getUrgency() : ComplaintSeverity.MEDIUM;

        Complaint complaint = Complaint.builder()
                .contract(ct.getContract())
                .tenant(ct.getTenant())
                .title(request.getTitle().trim())
                .content(request.getContent().trim())
                .incidentType(request.getType())
                .severity(sev)
                .images(request.getImages())
                .status(ComplaintStatus.PENDING)
                .build();

        Complaint saved = complaintRepository.save(complaint);
        log.info("Người thuê gửi khiếu nại thành công: id={}, contractId={}", saved.getId(), request.getContractId());
        return ComplaintResponse.fromEntity(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public ComplaintResponse getComplaintForTenant(Long complaintId) {
        Long userId = SecurityUtils.getCurrentUserId();
        Complaint complaint = findOwnedComplaintForTenant(complaintId, userId);
        return ComplaintResponse.fromEntity(complaint);
    }

    @Override
    @Transactional
    public void deleteComplaint(Long complaintId) {
        Long userId = SecurityUtils.getCurrentUserId();
        Complaint complaint = findOwnedComplaintForTenant(complaintId, userId);

        if (complaint.getStatus() != ComplaintStatus.PENDING) {
            throw new BaseException(ErrorCode.BAD_REQUEST,
                    "Chỉ có thể xóa báo hỏng đang ở trạng thái chờ tiếp nhận");
        }

        complaintRepository.delete(complaint);
        log.info("Người thuê userId={} đã xóa khiếu nại báo hỏng id={}", userId, complaintId);
    }

    private Complaint findOwnedComplaintForTenant(Long complaintId, Long userId) {
        Complaint complaint = complaintRepository.findById(complaintId)
                .orElseThrow(() -> new BaseException(ErrorCode.NOT_FOUND, "Không tìm thấy khiếu nại"));

        if (complaint.getTenant() == null || complaint.getTenant().getUser() == null
                || !complaint.getTenant().getUser().getId().equals(userId)) {
            throw new BaseException(ErrorCode.FORBIDDEN, "Bạn không có quyền thao tác với khiếu nại này");
        }

        return complaint;
    }

    private String toVietnameseStatus(ComplaintStatus status) {
        if (status == null) {
            return "Không xác định";
        }
        return switch (status) {
            case PENDING -> "Chờ xử lý";
            case PROCESSING -> "Đang xử lý";
            case RESOLVED -> "Đã giải quyết";
            case REJECTED -> "Từ chối";
        };
    }
}
