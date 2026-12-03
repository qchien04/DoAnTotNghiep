package com.doan.core.business.dto.contract;

import com.doan.core.business.enums.InvoiceStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Dữ liệu xem trước khi mở modal thanh lý hợp đồng")
public class TerminationPreviewResponse {

    private Long contractId;
    private String roomName;
    private String buildingName;
    private String representativeName;
    private Long depositAmount;
    private boolean canTerminate;
    private List<BlockingInvoiceItem> blockingInvoices;
    private boolean monthlyInvoiceExists;
    private long residentCount;
    private List<ContractResponse.ContractServiceResponse> services;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class BlockingInvoiceItem {
        private Long id;
        private String billingPeriod;
        private Long totalAmount;
        private Long paidAmount;
        private Long remainingAmount;
        private InvoiceStatus status;
    }
}
