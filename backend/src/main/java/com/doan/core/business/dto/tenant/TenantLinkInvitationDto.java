package com.doan.core.business.dto.tenant;

import com.doan.core.business.enums.InvitationStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TenantLinkInvitationDto {
    private String id;
    private String landlordName;
    private String landlordPhone;
    private String tenantName;
    private String tenantPhone;
    private String inviteDate;
    private InvitationStatus status; // PENDING, ACCEPTED, REJECTED, CANCELLED
}
