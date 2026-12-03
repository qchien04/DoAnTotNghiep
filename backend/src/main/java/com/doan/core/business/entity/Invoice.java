package com.doan.core.business.entity;

import com.doan.core.business.enums.InvoiceStatus;
import com.doan.core.business.enums.InvoiceType;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Entity Hóa đơn tiền phòng hàng tháng
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "invoices")
public class Invoice extends BaseEntity {


    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "contract_id", nullable = false)
    private Contract contract;

    @Enumerated(EnumType.STRING)
    @Column(name = "invoice_type", nullable = false, length = 20)
    @Builder.Default
    private InvoiceType invoiceType = InvoiceType.MONTHLY;

    @Column(name = "billing_period", nullable = false, length = 20)
    private String billingPeriod; // Ví dụ: "10/2026"

    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    @Column(name = "room_price", nullable = false)
    private Long roomPrice;

    @Column(name = "services_amount", nullable = false)
    @Builder.Default
    private Long servicesAmount = 0L;

    @Column(name = "total_amount", nullable = false)
    private Long totalAmount;

    @Column(name = "paid_amount", nullable = false)
    @Builder.Default
    private Long paidAmount = 0L;

    @Column(name = "deposit_applied", nullable = false)
    @Builder.Default
    private Long depositApplied = 0L;

    @Column(name = "refund_amount", nullable = false)
    @Builder.Default
    private Long refundAmount = 0L;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    @Builder.Default
    private InvoiceStatus status = InvoiceStatus.UNPAID; // DRAFT, UNPAID, PARTIALLY_PAID, PAID, OVERDUE, PENDING_REFUND, REFUND, CANCELLED

    @Column(name = "payment_method", length = 30)
    private String paymentMethod; // CASH, BANK_TRANSFER

    @Column(name = "paid_at")
    private Instant paidAt;

    @Column(name = "cancel_reason")
    private String cancelReason;

    @Column(name = "payment_note", columnDefinition = "TEXT")
    private String paymentNote;

    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL, orphanRemoval = true)
    @org.hibernate.annotations.BatchSize(size = 30)
    @Builder.Default
    private List<InvoiceItem> items = new ArrayList<>();
}
