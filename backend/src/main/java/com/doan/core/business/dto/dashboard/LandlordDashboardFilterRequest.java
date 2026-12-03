package com.doan.core.business.dto.dashboard;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LandlordDashboardFilterRequest {

    private String billingPeriod;
}
