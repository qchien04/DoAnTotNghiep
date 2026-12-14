package com.doan.core.business.dto.tenant;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TenantLinkRejectRequest {

    @Builder.Default
    private String reason = "Tôi không liên kết hồ sơ khách thuê này";
}
