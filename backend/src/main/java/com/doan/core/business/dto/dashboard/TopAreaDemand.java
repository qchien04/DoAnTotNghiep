package com.doan.core.business.dto.dashboard;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TopAreaDemand {
    private String district;
    private String city;
    private long postCount;
    private int percentage;
}
