package com.doan.core.business.entity;

import com.doan.core.business.enums.InvitationStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Entity Lời mời liên kết tài khoản hệ thống cho khách thuê
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tenant_link_invitations")
public class TenantLinkInvitation extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "invited_by", nullable = false)
    private User invitedBy;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    @Builder.Default
    private InvitationStatus status = InvitationStatus.PENDING; // PENDING, ACCEPTED, REJECTED, CANCELLED

    @Column(name = "reject_reason")
    private String rejectReason;

    @Column(name = "responded_at")
    private LocalDateTime respondedAt;
}
