package com.doan.core.business.dto.invoice;

import com.doan.core.business.dto.contract.ContractBrief;
import com.doan.core.business.dto.room.RoomBrief;
import com.doan.core.business.dto.tenant.TenantSummary;
import com.doan.core.business.entity.Contract;
import com.doan.core.business.entity.ContractTenant;
import com.doan.core.business.entity.Invoice;
import com.doan.core.business.enums.InvoiceItemType;
import com.doan.core.business.enums.InvoiceStatus;
import com.doan.core.business.enums.InvoiceType;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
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
        private ContractBrief contract;
        private RoomBrief room;
        private TenantSummary tenant;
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
        private String paymentMethod;
        private Instant paidAt;
        private String cancelReason;
        private String paymentNote;
        private List<InvoiceItemResponse> items;
        private LocalDateTime createdAt;

        @Data
        @Builder
        @NoArgsConstructor
        @AllArgsConstructor
        public static class InvoiceItemResponse {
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

        public static InvoiceResponse fromEntity(Invoice invoice) {
                if (invoice == null)
                        return null;

                List<InvoiceItemResponse> itemList = invoice.getItems() != null
                                ? invoice.getItems().stream().map(item -> InvoiceItemResponse.builder()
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
                                                .amount(item.getAmount())
                                                .note(item.getNote())
                                                .build()).collect(Collectors.toList())
                                : List.of();

                Contract contract = invoice.getContract();
                ContractTenant repCt = (contract != null && contract.getContractTenants() != null)
                                ? contract.getContractTenants().stream()
                                                .filter(ct -> Boolean.TRUE.equals(ct.getIsRepresentative()))
                                                .findFirst()
                                                .orElse(null)
                                : null;

                long remaining = Math.max(0, invoice.getTotalAmount() - invoice.getPaidAmount());

                return InvoiceResponse.builder()
                                .id(invoice.getId())
                                .contract(ContractBrief.fromEntity(contract))
                                .room(contract != null ? RoomBrief.fromEntity(contract.getRoom()) : null)
                                .tenant(TenantSummary.fromContractTenant(repCt))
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
                                .paymentMethod(invoice.getPaymentMethod())
                                .paidAt(invoice.getPaidAt())
                                .cancelReason(invoice.getCancelReason())
                                .paymentNote(invoice.getPaymentNote())
                                .items(itemList)
                                .createdAt(invoice.getCreatedAt())
                                .build();
        }
}
