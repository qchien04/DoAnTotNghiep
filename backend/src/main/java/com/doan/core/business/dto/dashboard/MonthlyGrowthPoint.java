package com.doan.core.business.dto.dashboard;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MonthlyGrowthPoint {
    private String month;
    private long users;
    private long posts;
    private long successfulMatches;
}
