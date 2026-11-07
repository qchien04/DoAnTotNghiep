package com.doan.core.business.dto.tenant;

import com.doan.core.business.enums.InvitationStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TenantRoomInvitationResponse {

    private boolean hasPendingInvitation;
    private RoomLinkInvitationDto invitation;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RoomLinkInvitationDto {
        private String id;
        private String landlordName;
        private String landlordPhone;
        private String buildingName;
        private String roomName;
        private String address;
        private BigDecimal monthlyRent;
        private String roleInRoom; // REPRESENTATIVE, MEMBER
        private String inviteDate;
        private InvitationStatus status; // PENDING, ACCEPTED, REJECTED
    }
}
