package com.doan.core.business.dto.contract;

import com.doan.core.business.dto.tenant.TenantResponse;
import com.doan.core.business.entity.ContractTenant;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Thông tin khách thuê trong hợp đồng kèm vai trò đại diện/cư trú")
public class ContractTenantResponse {

    private TenantResponse tenant;
    private Boolean isRepresentative;
    private Boolean isResident;

    public static ContractTenantResponse fromEntity(ContractTenant ct) {
        if (ct == null || ct.getTenant() == null) {
            return null;
        }
        return ContractTenantResponse.builder()
                .tenant(TenantResponse.fromEntity(ct.getTenant()))
                .isRepresentative(Boolean.TRUE.equals(ct.getIsRepresentative()))
                .isResident(ct.getIsResident())
                .build();
    }
}
