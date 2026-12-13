package com.doan.core.business.dto.room;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RuleViolationDetail {
    private String ruleCode;
    private String ruleName;
    private int penaltyPoints;
    private String description;
}
