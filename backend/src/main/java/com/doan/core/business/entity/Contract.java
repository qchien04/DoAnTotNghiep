package com.doan.core.business.entity;

import com.doan.core.business.enums.ContractStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.hibernate.annotations.BatchSize;

/**
 * Entity Hợp đồng thuê phòng trọ
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "contracts")
public class Contract extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "room_id", nullable = false)
    private Room room;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "landlord_id", nullable = false)
    private User landlord;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Column(name = "rent_price", nullable = false)
    private Long rentPrice;

    @Column(name = "deposit_amount", nullable = false)
    private Long depositAmount;

    @Column(name = "payment_cycle_day", nullable = false)
    @Builder.Default
    private Integer paymentCycleDay = 5;

    @Column(name = "deposit_refund_amount")
    private Long depositRefundAmount;

    @Column(name = "terminated_at")
    private java.time.Instant terminatedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    @Builder.Default
    private ContractStatus status = ContractStatus.ACTIVE; // ACTIVE, SUPERSEDED, TERMINATED

    @Column(name = "root_contract_id")
    private Long rootContractId;

    @Column(name = "parent_contract_id")
    private Long parentContractId;

    @Column(name = "version", nullable = false, columnDefinition = "INTEGER DEFAULT 1")
    @Builder.Default
    private Integer version = 1;

    @Column(name = "amendment_reason", length = 500)
    private String amendmentReason;

    @Column(name = "terms_and_conditions", columnDefinition = "TEXT")
    private String termsAndConditions;

    @OneToMany(mappedBy = "contract", cascade = CascadeType.ALL, orphanRemoval = true)
    @BatchSize(size = 30)
    @Builder.Default
    private List<ContractService> contractServices = new ArrayList<>();

    @OneToMany(mappedBy = "contract", cascade = CascadeType.ALL, orphanRemoval = true)
    @BatchSize(size = 30)
    @Builder.Default
    private List<ContractTenant> contractTenants = new ArrayList<>();
}
