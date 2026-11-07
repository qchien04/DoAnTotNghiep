package com.doan.core.business.dto.landlord.tenant;

import com.doan.core.business.entity.Contract;
import com.doan.core.business.entity.ContractTenant;
import com.doan.core.business.entity.Room;
import com.doan.core.business.entity.Tenant;
import com.doan.core.business.enums.ContractStatus;
import com.doan.core.business.enums.Gender;
import com.doan.core.business.enums.TenantLinkStatus;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Thông tin chi tiết khách thuê phòng")
public class TenantResponse {

    private Long id;
    private Long roomId;
    private String roomName;
    private String buildingName;
    private Long contractId;
    private Long userId;
    private String userEmail;
    private String fullName;
    private String phone;
    private String idCardNumber;
    private Gender gender;
    private LocalDate dateOfBirth;
    private String hometown;
    private String idCardPhotoFront;
    private String idCardPhotoBack;
    private Boolean isRepresentative;
    private TenantLinkStatus linkStatus;
    private LocalDateTime createdAt;
    private List<TenantContractSummaryResponse> contracts;

    public static TenantResponse fromEntity(Tenant tenant) {
        if (tenant == null)
            return null;

        List<TenantContractSummaryResponse> contractList = new ArrayList<>();
        if (tenant.getContractTenants() != null) {
            for (ContractTenant ct : tenant.getContractTenants()) {
                if (ct.getContract() != null) {
                    Contract c = ct.getContract();
                    Room rm = c.getRoom();
                    Long bId = null;
                    String bName = null;
                    if (rm != null && rm.getBuilding() != null) {
                        bId = rm.getBuilding().getId();
                        bName = rm.getBuilding().getName();
                    }
                    contractList.add(TenantContractSummaryResponse.builder()
                            .contractId(c.getId())
                            .roomId(rm != null ? rm.getId() : null)
                            .roomName(rm != null ? rm.getName() : null)
                            .buildingId(bId)
                            .buildingName(bName)
                            .startDate(c.getStartDate())
                            .endDate(c.getEndDate())
                            .rentPrice(c.getRentPrice())
                            .depositAmount(c.getDepositAmount())
                            .isRepresentative(Boolean.TRUE.equals(ct.getIsRepresentative()))
                            .status(c.getStatus())
                            .build());
                }
            }
        }

        // Sắp xếp: hợp đồng ACTIVE lên đầu, sau đó sắp xếp theo ngày bắt đầu giảm dần
        contractList.sort((c1, c2) -> {
            if (c1.getStatus() == ContractStatus.ACTIVE && c2.getStatus() != ContractStatus.ACTIVE) return -1;
            if (c1.getStatus() != ContractStatus.ACTIVE && c2.getStatus() == ContractStatus.ACTIVE) return 1;
            if (c1.getStartDate() != null && c2.getStartDate() != null) {
                return c2.getStartDate().compareTo(c1.getStartDate());
            }
            return 0;
        });

        TenantContractSummaryResponse primaryActive = contractList.stream()
                .filter(c -> c.getStatus() == ContractStatus.ACTIVE)
                .findFirst()
                .orElse(!contractList.isEmpty() ? contractList.get(0) : null);

        Long rId = primaryActive != null ? primaryActive.getRoomId() : null;
        String rName = primaryActive != null ? primaryActive.getRoomName() : null;
        String bName = primaryActive != null ? primaryActive.getBuildingName() : null;
        Long cId = primaryActive != null ? primaryActive.getContractId() : null;
        boolean isRep = primaryActive != null && Boolean.TRUE.equals(primaryActive.getIsRepresentative());

        return TenantResponse.builder()
                .id(tenant.getId())
                .roomId(rId)
                .roomName(rName)
                .buildingName(bName)
                .contractId(cId)
                .userId(tenant.getUser() != null ? tenant.getUser().getId() : null)
                .userEmail(tenant.getUser() != null ? tenant.getUser().getEmail() : null)
                .fullName(tenant.getFullName())
                .phone(tenant.getPhone())
                .idCardNumber(tenant.getIdCardNumber())
                .gender(tenant.getGender())
                .dateOfBirth(tenant.getDateOfBirth())
                .hometown(tenant.getHometown())
                .idCardPhotoFront(tenant.getIdCardPhotoFront())
                .idCardPhotoBack(tenant.getIdCardPhotoBack())
                .isRepresentative(isRep)
                .linkStatus(tenant.getLinkStatus())
                .createdAt(tenant.getCreatedAt())
                .contracts(contractList)
                .build();
    }

    public static TenantResponse fromContractTenant(ContractTenant ct) {
        if (ct == null || ct.getTenant() == null)
            return null;
        Tenant tenant = ct.getTenant();
        return TenantResponse.builder()
                .id(tenant.getId())
                .fullName(tenant.getFullName())
                .phone(tenant.getPhone())
                .idCardNumber(tenant.getIdCardNumber())
                .gender(tenant.getGender())
                .dateOfBirth(tenant.getDateOfBirth())
                .hometown(tenant.getHometown())
                .idCardPhotoFront(tenant.getIdCardPhotoFront())
                .idCardPhotoBack(tenant.getIdCardPhotoBack())
                .isRepresentative(Boolean.TRUE.equals(ct.getIsRepresentative()))
                .userId(tenant.getUser() != null ? tenant.getUser().getId() : null)
                .userEmail(tenant.getUser() != null ? tenant.getUser().getEmail() : null)
                .linkStatus(tenant.getLinkStatus())
                .createdAt(tenant.getCreatedAt())
                .build();
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Thông tin tóm tắt hợp đồng thuê phòng của khách thuê")
    public static class TenantContractSummaryResponse {
        private Long contractId;
        private Long roomId;
        private String roomName;
        private Long buildingId;
        private String buildingName;
        private LocalDate startDate;
        private LocalDate endDate;
        private Long rentPrice;
        private Long depositAmount;
        private Boolean isRepresentative;
        private ContractStatus status;
    }
}
