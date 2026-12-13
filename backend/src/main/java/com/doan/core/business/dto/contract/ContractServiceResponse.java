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
public class ContractServiceResponse {
    private Long id;
    private Long serviceId;
    private String serviceName;
    private String unit;
    private Long appliedUnitPrice;
    private BillingMethod billingMethod;
    private Integer lastIndex;
}
