package com.doan.core.business.dto.tenant;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TenantLinkPendingResponse {

    private boolean hasPendingInvitation;
    private TenantLinkInvitationDto invitation;
}
