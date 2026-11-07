package com.doan.core.business.service.impl;

import com.doan.core.business.dto.landlord.complaint.ComplaintHandleRequest;
import com.doan.core.business.dto.landlord.complaint.ComplaintResponse;
import com.doan.core.business.dto.landlord.complaint.LandlordComplaintFilterRequest;
import com.doan.core.business.entity.Complaint;
import com.doan.core.business.enums.ComplaintStatus;
import com.doan.core.business.entity.Notification;
import com.doan.core.business.enums.NotificationType;
import com.doan.core.business.repository.ComplaintRepository;
import com.doan.core.business.repository.NotificationRepository;
import com.doan.core.business.service.LandlordComplaintService;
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

import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class LandlordComplaintServiceImpl implements LandlordComplaintService {

    private final ComplaintRepository complaintRepository;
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
    public ComplaintResponse getComplaintById(Long complaintId) {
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

        if (request.getStatus() == null) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Trạng thái không được để trống");
        }
        ComplaintStatus newStatus = request.getStatus();

        complaint.setStatus(newStatus);
        complaint.setResolutionNote(request.getResolutionNote());

        if (newStatus == ComplaintStatus.RESOLVED) {
            complaint.setResolvedAt(Instant.now());
        }

        Complaint updated = complaintRepository.save(complaint);

        // Bắn thông báo đẩy cho khách thuê
        if (complaint.getTenant() != null && complaint.getTenant().getUser() != null) {
            Notification n = Notification.builder()
                    .user(complaint.getTenant().getUser())
                    .title("Cập nhật tiến độ xử lý khiếu nại: " + complaint.getTitle())
                    .content("Trạng thái mới: " + complaint.getStatus() + ". Ghi chú từ chủ trọ: "
                            + complaint.getResolutionNote())
                    .notificationType(NotificationType.COMPLAINT)
                    .relatedEntityType("COMPLAINT")
                    .relatedEntityId(complaint.getId())
                    .isRead(false)
                    .build();
            notificationRepository.save(n);
        }

        return ComplaintResponse.fromEntity(updated);
    }
}
