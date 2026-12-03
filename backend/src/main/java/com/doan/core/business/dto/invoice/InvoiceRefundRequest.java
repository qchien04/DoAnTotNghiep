package com.doan.core.business.dto.invoice;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "Yêu cầu xác nhận chủ trọ đã hoàn tiền cọc dư cho khách thuê")
public class InvoiceRefundRequest {

    @Schema(description = "Hình thức hoàn tiền (CASH, BANK_TRANSFER)", example = "BANK_TRANSFER")
    private String paymentMethod = "BANK_TRANSFER";

    @Schema(description = "Ghi chú hoàn tiền", example = "Đã chuyển khoản hoàn cọc trả phòng")
    private String paymentNote;
}
