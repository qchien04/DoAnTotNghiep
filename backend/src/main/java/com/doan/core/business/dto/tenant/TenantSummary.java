package com.doan.core.business.dto.tenant;

import com.doan.core.business.entity.ContractTenant;
import com.doan.core.business.entity.Tenant;
import com.doan.core.business.enums.Gender;
import com.doan.core.business.enums.TenantLinkStatus;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Thông tin tóm tắt khách thuê dùng chung")
public class TenantSummary {

    private Long id;
    private Long userId;
    private String fullName;
    private String phone;
    private String idCardNumber;
    private Gender gender;
    private LocalDate dateOfBirth;
    private String hometown;
    private Boolean isRepresentative;
    private Boolean isResident;
    private TenantLinkStatus linkStatus;

    public static TenantSummary fromTenant(Tenant tenant) {
        if (tenant == null) {
            return null;
        }
        return TenantSummary.builder()
                .id(tenant.getId())
                .userId(tenant.getUser() != null ? tenant.getUser().getId() : null)
                .fullName(tenant.getFullName())
                .phone(tenant.getPhone())
                .idCardNumber(tenant.getIdCardNumber())
                .gender(tenant.getGender())
                .dateOfBirth(tenant.getDateOfBirth())
                .hometown(tenant.getHometown())
                .linkStatus(tenant.getLinkStatus())
                .build();
    }

    public static TenantSummary fromContractTenant(ContractTenant ct) {
        if (ct == null || ct.getTenant() == null) {
            return null;
        }
        Tenant tenant = ct.getTenant();
        return TenantSummary.builder()
                .id(tenant.getId())
                .userId(tenant.getUser() != null ? tenant.getUser().getId() : null)
                .fullName(tenant.getFullName())
                .phone(tenant.getPhone())
                .idCardNumber(tenant.getIdCardNumber())
                .gender(tenant.getGender())
                .dateOfBirth(tenant.getDateOfBirth())
                .hometown(tenant.getHometown())
                .isRepresentative(Boolean.TRUE.equals(ct.getIsRepresentative()))
                .isResident(ct.getIsResident())
                .linkStatus(tenant.getLinkStatus())
                .build();
    }
}
