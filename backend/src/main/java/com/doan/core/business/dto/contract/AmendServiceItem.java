package com.doan.core.business.dto.contract;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Chi tiết dịch vụ trong phiên bản hợp đồng mới")
public class AmendServiceItem {

    @Schema(description = "ID dòng ContractUtilityService cũ nếu giữ lại dịch vụ từ bản trước")
    private Long contractServiceId;

    @Schema(description = "ID dịch vụ gốc (UtilityService) nếu chọn từ danh mục dịch vụ của chủ trọ")
    private Long serviceId;

    @Min(value = 0, message = "Đơn giá áp dụng không được là số âm")
    @Schema(description = "Đơn giá áp dụng mới (VNĐ). Nếu để trống sẽ dùng đơn giá hiện tại", example = "4000")
    private Long appliedUnitPrice;

    @Min(value = 0, message = "Chỉ số đồng hồ không được là số âm")
    @Schema(description = "Chỉ số đồng hồ ban đầu cho dịch vụ mới hoặc giữ nguyên chỉ số cũ nếu null")
    private Integer initialIndex;
}
