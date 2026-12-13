package com.doan.core.business.dto.invoice;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Thông tin chỉ số mới hoặc số lượng sử dụng của dịch vụ hợp đồng")
public class InvoiceItemRequest {

    @NotNull(message = "ID dịch vụ hợp đồng không được để trống")
    @Schema(description = "ID dịch vụ tiện ích trong hợp đồng", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long contractServiceId;

    @Schema(description = "Chỉ số mới (chỉ áp dụng cho dịch vụ tính theo công tơ METER_INDEX)", example = "150")
    private Integer currentIndex;

    @PositiveOrZero(message = "Số lượng không được là số âm")
    @Schema(description = "Số lượng sử dụng (SL)", example = "1")
    private Integer quantity;
}
