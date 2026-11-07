package com.doan.core.business.dto.landlord.dashboard;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LandlordDashboardFilterRequest {

    private String billingPeriod;
}
