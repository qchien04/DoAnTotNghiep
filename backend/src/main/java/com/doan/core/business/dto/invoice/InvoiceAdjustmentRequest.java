package com.doan.core.business.dto.invoice;

import com.doan.core.business.enums.AdjustmentType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Yêu cầu khoản phụ thu hoặc giảm trừ phát sinh")
public class InvoiceAdjustmentRequest {

    @NotNull(message = "Loại khoản phát sinh không được để trống")
    @Schema(description = "Loại: SURCHARGE (Phụ thu) hoặc DISCOUNT (Giảm trừ)", example = "SURCHARGE", requiredMode = Schema.RequiredMode.REQUIRED)
    private AdjustmentType type;

    @NotBlank(message = "Lý do / tên khoản phát sinh không được để trống")
    @Size(max = 100, message = "Lý do khoản phát sinh tối đa 100 ký tự")
    @Schema(description = "Lý do / tên khoản phát sinh", example = "Phí dọn vệ sinh phát sinh", requiredMode = Schema.RequiredMode.REQUIRED)
    private String reason;

    @PositiveOrZero(message = "Số lượng không được là số âm")
    @Schema(description = "Số lượng", example = "1")
    private Integer quantity;

    @PositiveOrZero(message = "Đơn giá không được là số âm")
    @Schema(description = "Đơn giá", example = "50000")
    private Long unitPrice;

    @PositiveOrZero(message = "Thành tiền không được là số âm")
    @Schema(description = "Thành tiền", example = "50000")
    private Long amount;

    @Size(max = 255, message = "Ghi chú khoản phát sinh tối đa 255 ký tự")
    @Schema(description = "Ghi chú", example = "Dọn rác đột xuất")
    private String note;
}
