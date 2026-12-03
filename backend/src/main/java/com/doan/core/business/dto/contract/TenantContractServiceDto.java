package com.doan.core.business.dto.contract;

import com.doan.core.business.enums.BillingMethod;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TenantContractServiceDto {
    private Long id;
    private String serviceName;
    private Long appliedUnitPrice;
    private String unit;
    private BillingMethod billingMethod;
    private Integer lastIndex;
}
