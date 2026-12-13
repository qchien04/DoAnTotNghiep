package com.doan.core.business.dto.tenant;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TenantRoomInvitationResponse {

    private boolean hasPendingInvitation;
    private RoomLinkInvitationDto invitation;
}
