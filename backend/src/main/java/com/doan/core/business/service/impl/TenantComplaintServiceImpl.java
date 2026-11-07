package com.doan.core.business.service.impl;

import com.doan.core.business.dto.landlord.complaint.ComplaintResponse;
import com.doan.core.business.dto.tenant.TenantComplaintFilterRequest;
import com.doan.core.business.dto.tenant.TenantComplaintRequest;
import com.doan.core.business.entity.Complaint;
import com.doan.core.business.entity.Contract;
import com.doan.core.business.entity.ContractTenant;
import com.doan.core.business.entity.Room;
import com.doan.core.business.enums.*;
import com.doan.core.business.entity.Tenant;
import com.doan.core.business.repository.ComplaintRepository;
import com.doan.core.business.repository.ContractTenantRepository;
import com.doan.core.business.service.TenantComplaintService;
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

@Slf4j
@Service
@RequiredArgsConstructor
public class TenantComplaintServiceImpl implements TenantComplaintService {

        private final ComplaintRepository complaintRepository;
        private final ContractTenantRepository contractTenantRepository;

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
                Page<Complaint> complaints = complaintRepository.filterTenantComplaints(userId, filter.getStatus(), filter.getSeverity(), kw,
                                pageable);
                Page<ComplaintResponse> dtoPage = complaints.map(ComplaintResponse::fromEntity);
                return PageResponse.from(dtoPage);
        }

        @Override
        @Transactional
        public ComplaintResponse createComplaint(TenantComplaintRequest request) {
                Long userId = SecurityUtils.getCurrentUserId();
                if (request.getTitle() == null || request.getTitle().trim().isBlank()) {
                        throw new BaseException(ErrorCode.BAD_REQUEST, "Tiêu đề khiếu nại không được để trống");
                }
                if (request.getContent() == null || request.getContent().trim().isBlank()) {
                        throw new BaseException(ErrorCode.BAD_REQUEST, "Nội dung phản ánh không được để trống");
                }

                ContractTenant ct = contractTenantRepository.findByContractIdAndUserId(request.getContractId(), userId)
                                .orElseThrow(() -> new BaseException(ErrorCode.BAD_REQUEST,
                                                "Hợp đồng không tồn tại, đã kết thúc hoặc bạn không tham gia hợp đồng này"));

                ComplaintIncidentType incType = request.getType() != null ? request.getType()
                                : ComplaintIncidentType.OTHER;
                ComplaintSeverity sev = request.getUrgency() != null ? request.getUrgency() : ComplaintSeverity.MEDIUM;

                Complaint complaint = Complaint.builder()
                                .contract(ct.getContract())
                                .tenant(ct.getTenant())
                                .title(request.getTitle().trim())
                                .content(request.getContent().trim())
                                .incidentType(incType)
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
        public ComplaintResponse getComplaintById(Long complaintId) {
                Long userId = SecurityUtils.getCurrentUserId();
                Complaint complaint = complaintRepository.findById(complaintId)
                                .orElseThrow(() -> new BaseException(ErrorCode.NOT_FOUND, "Không tìm thấy khiếu nại"));

                if (complaint.getTenant() == null || complaint.getTenant().getUser() == null
                                || !complaint.getTenant().getUser().getId().equals(userId)) {
                        throw new BaseException(ErrorCode.FORBIDDEN, "Bạn không có quyền xem khiếu nại này");
                }

                return ComplaintResponse.fromEntity(complaint);
        }
}
