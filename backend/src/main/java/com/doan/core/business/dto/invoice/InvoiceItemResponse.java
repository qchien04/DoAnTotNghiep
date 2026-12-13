package com.doan.core.business.dto.invoice;

import com.doan.core.business.enums.InvoiceItemType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InvoiceItemResponse {
    private Long id;
    private Long contractServiceId;
    private InvoiceItemType itemType;
    private String itemName;
    private Integer previousIndex;
    private Integer currentIndex;
    private Integer quantity;
    private Long unitPrice;
    private Long amount;
    private String note;
}
