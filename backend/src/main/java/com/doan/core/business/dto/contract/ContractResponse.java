package com.doan.core.business.dto.contract;

import com.doan.core.business.dto.room.RoomResponse;
import com.doan.core.business.dto.user.UserSummary;
import com.doan.core.business.entity.Building;
import com.doan.core.business.entity.Contract;
import com.doan.core.business.entity.ContractTenant;
import com.doan.core.business.entity.Room;
import com.doan.core.business.entity.User;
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
        private RoomResponse room;
        private UserSummary landlord;
        private ContractTenantResponse representativeTenant;
        private LocalDate startDate;
        private LocalDate endDate;
        private Long rentPrice;
        private Long depositAmount;
        private Integer paymentCycleDay;
        private Long depositRefundAmount;
        private Instant terminatedAt;
        private ContractStatus status;
        private Long rootContractId;
        private Long parentContractId;
        private Integer version;
        private String amendmentReason;
        private String termsAndConditions;
        private List<ContractServiceResponse> services;
        private List<ContractTenantResponse> tenants;
        private LocalDateTime createdAt;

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

                List<ContractTenantResponse> tenantList = contract.getContractTenants() != null
                                ? contract.getContractTenants().stream()
                                                .map(ContractTenantResponse::fromEntity)
                                                .collect(Collectors.toList())
                                : List.of();

                Room room = contract.getRoom();
                RoomResponse roomInfo = RoomResponse.forContract(room);

                Building building = room != null ? room.getBuilding() : null;
                User landlord = (building != null && building.getLandlord() != null)
                                ? building.getLandlord()
                                : contract.getLandlord();

                ContractTenant repCt = contract.getContractTenants() != null
                                ? contract.getContractTenants().stream()
                                                .filter(ct -> Boolean.TRUE.equals(ct.getIsRepresentative()))
                                                .findFirst()
                                                .orElse(null)
                                : null;
                ContractTenantResponse repTenant = ContractTenantResponse.fromEntity(repCt);

                return ContractResponse.builder()
                                .id(contract.getId())
                                .room(roomInfo)
                                .landlord(UserSummary.withContact(landlord))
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
