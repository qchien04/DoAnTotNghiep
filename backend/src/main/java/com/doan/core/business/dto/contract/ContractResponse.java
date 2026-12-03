package com.doan.core.business.dto.contract;

import com.doan.core.business.dto.contract.ContractRoomInfo;
import com.doan.core.business.dto.invoice.InvoiceResponse;
import com.doan.core.business.dto.tenant.TenantSummary;
import com.doan.core.business.enums.BillingMethod;
import com.doan.core.business.entity.Contract;
import com.doan.core.business.entity.ContractTenant;
import com.doan.core.business.entity.Room;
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
import java.util.stream.Collectors;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Thông tin chi tiết hợp đồng thuê phòng")
public class ContractResponse {

        private Long id;
        private ContractRoomInfo room;
        private TenantSummary representativeTenant;
        private LocalDate startDate;
        private LocalDate endDate;
        private Long rentPrice;
        private Long depositAmount;
        private Integer paymentCycleDay;
        private Long depositRefundAmount;
        private Instant terminatedAt;
        private InvoiceResponse terminationInvoice;
        private ContractStatus status;
        private Long rootContractId;
        private Long parentContractId;
        private Integer version;
        private String amendmentReason;
        private String termsAndConditions;
        private List<ContractServiceResponse> services;
        private List<TenantSummary> tenants;
        private LocalDateTime createdAt;

        @Data
        @Builder
        @NoArgsConstructor
        @AllArgsConstructor
        public static class ContractServiceResponse {
                private Long id;
                private Long serviceId;
                private String serviceName;
                private String unit;
                private Long appliedUnitPrice;
                private BillingMethod billingMethod;
                private Integer lastIndex;
        }

        public static ContractResponse fromEntity(Contract contract) {
                if (contract == null)
                        return null;

                List<ContractServiceResponse> sList = contract.getContractServices() != null
                                ? contract.getContractServices().stream().map(cs -> ContractServiceResponse.builder()
                                                .id(cs.getId())
                                                .serviceId(cs.getService() != null ? cs.getService().getId() : null)
                                                .serviceName(cs.getServiceName())
                                                .unit(cs.getUnit())
                                                .appliedUnitPrice(cs.getAppliedUnitPrice())
                                                .billingMethod(cs.getBillingMethod())
                                                .lastIndex(cs.getLastIndex())
                                                .build()).collect(Collectors.toList())
                                : List.of();

                List<TenantSummary> tenantList = contract.getContractTenants() != null
                                ? contract.getContractTenants().stream()
                                                .map(TenantSummary::fromContractTenant)
                                                .collect(Collectors.toList())
                                : List.of();

                Room room = contract.getRoom();
                ContractRoomInfo roomInfo = ContractRoomInfo.fromEntity(room);

                ContractTenant repCt = contract.getContractTenants() != null
                                ? contract.getContractTenants().stream()
                                                .filter(ct -> Boolean.TRUE.equals(ct.getIsRepresentative()))
                                                .findFirst()
                                                .orElse(null)
                                : null;
                TenantSummary repTenant = TenantSummary.fromContractTenant(repCt);

                return ContractResponse.builder()
                                .id(contract.getId())
                                .room(roomInfo)
                                .representativeTenant(repTenant)
                                .startDate(contract.getStartDate())
                                .endDate(contract.getEndDate())
                                .rentPrice(contract.getRentPrice())
                                .depositAmount(contract.getDepositAmount())
                                .paymentCycleDay(contract.getPaymentCycleDay())
                                .depositRefundAmount(contract.getDepositRefundAmount())
                                .terminatedAt(contract.getTerminatedAt())
                                .status(contract.getStatus())
                                .rootContractId(contract.getRootContractId())
                                .parentContractId(contract.getParentContractId())
                                .version(contract.getVersion())
                                .amendmentReason(contract.getAmendmentReason())
                                .termsAndConditions(contract.getTermsAndConditions())
                                .services(sList)
                                .tenants(tenantList)
                                .createdAt(contract.getCreatedAt())
                                .build();
        }
}
