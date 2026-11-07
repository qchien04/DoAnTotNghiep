package com.doan.core.business.dto.tenant;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TenantRejectApplicationRequest {

    @Builder.Default
    private String reason = "Tiêu chí sinh hoạt chưa phù hợp";
}
