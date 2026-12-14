package com.doan.core.business.dto.invoice;

import com.doan.core.business.dto.room.RoomResponse;
import com.doan.core.business.entity.Contract;
import com.doan.core.business.entity.Invoice;
import com.doan.core.business.enums.InvoiceStatus;
import com.doan.core.business.enums.InvoiceType;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Thông tin chi tiết hóa đơn tiền phòng (lồng tối đa 1 cấp)")
public class InvoiceResponse {

        private Long id;
        private Long contractId;
        private RoomResponse room;
        private String billingPeriod;
        private InvoiceType invoiceType;
        private LocalDate dueDate;
        private Long roomPrice;
        private Long servicesAmount;
        private Long totalAmount;
        private Long paidAmount;
        private Long remainingAmount;
        private Long depositApplied;
        private Long refundAmount;
        private InvoiceStatus status;
        private LocalDateTime paidAt;
        private String cancelReason;
        private String paymentNote;
        private String note;
        private List<InvoiceItemResponse> items;
        private LocalDateTime createdAt;

        public static InvoiceResponse fromEntity(Invoice invoice) {
                if (invoice == null)
                        return null;

                List<InvoiceItemResponse> itemList = invoice.getItems() != null
                                ? invoice.getItems().stream().map(item -> {
                                        int qty = item.getQuantity() != null ? item.getQuantity() : 0;
                                        long unitPrice = item.getUnitPrice() != null ? item.getUnitPrice() : 0L;
                                        return InvoiceItemResponse.builder()
                                                        .id(item.getId())
                                                        .contractServiceId(item.getContractService() != null
                                                                        ? item.getContractService().getId()
                                                                        : null)
                                                        .itemType(item.getItemType())
                                                        .itemName(item.getItemName())
                                                        .previousIndex(item.getPreviousIndex())
                                                        .currentIndex(item.getCurrentIndex())
                                                        .quantity(item.getQuantity())
                                                        .unitPrice(item.getUnitPrice())
                                                        .amount((long) qty * unitPrice)
                                                        .note(item.getNote())
                                                        .build();
                                }).collect(Collectors.toList())
                                : List.of();

                Contract contract = invoice.getContract();
                long remaining = Math.max(0, invoice.getTotalAmount() - invoice.getPaidAmount());

                return InvoiceResponse.builder()
                                .id(invoice.getId())
                                .contractId(contract != null ? contract.getId() : null)
                                .room(contract != null ? RoomResponse.brief(contract.getRoom()) : null)
                                .billingPeriod(invoice.getBillingPeriod())
                                .invoiceType(invoice.getInvoiceType())
                                .dueDate(invoice.getDueDate())
                                .roomPrice(invoice.getRoomPrice())
                                .servicesAmount(invoice.getServicesAmount())
                                .totalAmount(invoice.getTotalAmount())
                                .paidAmount(invoice.getPaidAmount())
                                .remainingAmount(remaining)
                                .depositApplied(invoice.getDepositApplied())
                                .refundAmount(invoice.getRefundAmount())
                                .status(invoice.getStatus())
                                .paidAt(invoice.getPaidAt())
                                .cancelReason(invoice.getCancelReason())
                                .paymentNote(invoice.getPaymentNote())
                                .note(invoice.getNote())
                                .items(itemList)
                                .createdAt(invoice.getCreatedAt())
                                .build();
        }
}
