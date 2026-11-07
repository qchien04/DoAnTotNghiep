package com.doan.core.business.dto.landlord.complaint;

import com.doan.core.business.dto.landlord.contract.ContractResponse;
import com.doan.core.business.dto.landlord.tenant.TenantResponse;
import com.doan.core.business.entity.Complaint;
import com.doan.core.business.entity.Contract;
import com.doan.core.business.entity.Tenant;
import com.doan.core.business.enums.ComplaintIncidentType;
import com.doan.core.business.enums.ComplaintSeverity;
import com.doan.core.business.enums.ComplaintStatus;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Thông tin chi tiết khiếu nại báo hỏng thiết bị")
public class ComplaintResponse {

    private Long id;
    private ContractResponse contract;
    private TenantResponse tenant;
    private String title;
    private String content;
    private ComplaintIncidentType incidentType;
    private ComplaintSeverity severity;
    private String images;
    private ComplaintStatus status;
    private String resolutionNote;
    private Instant resolvedAt;
    private LocalDateTime createdAt;

    public static ComplaintResponse fromEntity(Complaint complaint) {
        if (complaint == null)
            return null;

        Contract contract = complaint.getContract();
        Tenant tenant = complaint.getTenant();

        return ComplaintResponse.builder()
                .id(complaint.getId())
                .contract(contract != null ? ContractResponse.fromEntity(contract) : null)
                .tenant(tenant != null ? TenantResponse.fromEntity(tenant) : null)
                .title(complaint.getTitle())
                .content(complaint.getContent())
                .incidentType(complaint.getIncidentType())
                .severity(complaint.getSeverity())
                .images(complaint.getImages())
                .status(complaint.getStatus())
                .resolutionNote(complaint.getResolutionNote())
                .resolvedAt(complaint.getResolvedAt())
                .createdAt(complaint.getCreatedAt())
                .build();
    }
}
