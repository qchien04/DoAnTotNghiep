package com.doan.core.business.dto.tenant;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TenantRejectRoomLinkRequest {

    @Builder.Default
    private String reason = "Tôi không thuê phòng này";
}
