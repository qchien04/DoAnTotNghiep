package com.doan.core.business.dto.tenant;

import com.doan.core.business.dto.landlord.tenant.TenantResponse;
import com.doan.core.business.enums.ContractStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TenantContractResponse {

    private Long id;
    private ContractStatus status; // ACTIVE, SUPERSEDED, TERMINATED
    private Long rootContractId;
    private Long parentContractId;
    private Integer version;
    private String amendmentReason;
    private LocalDateTime createdAt;
    private Boolean isCurrent;
    private Boolean isRepresentative;
    private LocalDate startDate;
    private LocalDate endDate;
    private BigDecimal monthlyRent;
    private BigDecimal depositAmount;
    private BigDecimal depositRefundAmount;
    private Integer paymentCycleDay;
    private String termsAndConditions;
    private String pdfFileUrl;

    // Room info
    private Long roomId;
    private String roomName;
    private String buildingName;
    private String buildingAddress;
    private Double roomArea;

    // Landlord info
    private String landlordName;
    private String landlordPhone;

    // Tenants in room
    private TenantResponse representativeTenant;
    private List<TenantResponse> tenants;

    // Contract Services
    private List<TenantContractServiceDto> services;
}
