package com.doan.core.business.dto.contract;

import com.doan.core.business.dto.invoice.InvoiceAdjustmentRequest;
import com.doan.core.business.dto.invoice.InvoiceItemRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "Yêu cầu thanh lý hợp đồng: lập hóa đơn quyết toán dịch vụ, phụ thu/giảm trừ và đối soát tiền cọc")
public class ContractTerminateRequest {

    @Valid
    @Schema(description = "Danh sách dịch vụ hợp đồng tính tiền kỳ thanh lý (không bao gồm tiền phòng)")
    private List<InvoiceItemRequest> items;

    @Valid
    @Schema(description = "Danh sách khoản phụ thu (lố ngày, hỏng đồ, mất mát) và giảm trừ")
    private List<InvoiceAdjustmentRequest> adjustments;

    @Schema(description = "Đánh dấu chủ trọ đã hoàn trả tiền cọc dư ngay lúc thanh lý", example = "false")
    private Boolean alreadyRefunded;

    @Schema(description = "Phương thức hoàn tiền nếu đã hoàn ngay (CASH, BANK_TRANSFER)", example = "BANK_TRANSFER")
    private String refundPaymentMethod;

    @Schema(description = "Ghi chú quyết toán thanh lý")
    private String note;
}
