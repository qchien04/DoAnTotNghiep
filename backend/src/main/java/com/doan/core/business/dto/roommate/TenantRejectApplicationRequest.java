package com.doan.core.business.dto.roommate;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TenantRejectApplicationRequest {

    @Builder.Default
    private String reason = "Tiêu chí sinh hoạt chưa phù hợp";
}
