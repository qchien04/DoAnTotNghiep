package com.doan.core.business.dto.contract;

import com.doan.core.business.enums.InvoiceStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BlockingInvoiceItem {
    private Long id;
    private String billingPeriod;
    private Long totalAmount;
    private Long paidAmount;
    private Long remainingAmount;
    private InvoiceStatus status;
}
