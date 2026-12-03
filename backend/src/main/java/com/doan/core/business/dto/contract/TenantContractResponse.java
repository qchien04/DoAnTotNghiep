package com.doan.core.business.dto.contract;

import com.doan.core.business.dto.contract.ContractRoomInfo;
import com.doan.core.business.dto.invoice.InvoiceResponse;
import com.doan.core.business.dto.tenant.TenantSummary;
import com.doan.core.business.dto.user.UserSummary;
import com.doan.core.business.enums.ContractStatus;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Thông tin hợp đồng thuê phòng dành cho người thuê")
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
    private Long rentPrice;
    private Long depositAmount;
    private Long depositRefundAmount;
    private Instant terminatedAt;
    private InvoiceResponse terminationInvoice;
    private Integer paymentCycleDay;
    private String termsAndConditions;

    private ContractRoomInfo room;
    private UserSummary landlord;
    private TenantSummary representativeTenant;
    private List<TenantSummary> tenants;
    private List<TenantContractServiceDto> services;
}
