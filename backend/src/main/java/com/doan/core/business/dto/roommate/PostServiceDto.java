package com.doan.core.business.dto.roommate;

import com.doan.core.business.enums.BillingMethod;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Thông tin dịch vụ tiện ích đi kèm trong bài đăng ở ghép")
public class PostServiceDto {

    @Schema(description = "Tên dịch vụ", example = "Tiền điện sinh hoạt")
    private String name;

    @Schema(description = "Đơn giá", example = "3500")
    private Long unitPrice;

    @Schema(description = "Đơn vị tính", example = "kWh")
    private String unit;

    @Schema(description = "Phương thức tính phí", example = "METER_INDEX")
    private BillingMethod billingMethod;
}
