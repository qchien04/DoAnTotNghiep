package com.doan.core.business.dto.dashboard;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OverdueDebtItem {
    private String roomName;
    private String buildingName;
    private String tenantName;
    private String phone;
    private Long debtAmount;
    private Long daysLate;
}
