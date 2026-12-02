package com.doan.core.business.dto.landlord.contract;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Yêu cầu điều chỉnh / gia hạn hợp đồng (tạo phiên bản clone mới kèm lịch sử công khai)")
public class ContractAmendRequest {

    @Schema(description = "Ngày bắt đầu áp dụng phiên bản hợp đồng mới (mặc định là ngày hiện tại)", example = "2026-12-01")
    private LocalDate startDate;

    @NotNull(message = "Ngày kết thúc hợp đồng không được để trống")
    @Schema(description = "Ngày kết thúc hợp đồng mới", example = "2027-11-30")
    private LocalDate endDate;

    @NotNull(message = "Giá thuê phòng không được để trống")
    @Min(value = 1, message = "Giá thuê phòng phải lớn hơn 0")
    @Schema(description = "Giá thuê phòng mới thỏa thuận (VNĐ/tháng)", example = "4000000")
    private Long rentPrice;

    @Min(value = 0, message = "Tiền cọc không được là số âm")
    @Schema(description = "Tiền đặt cọc mới (nếu để trống sẽ giữ nguyên theo hợp đồng hiện tại)", example = "4000000")
    private Long depositAmount;

    @Min(value = 1, message = "Ngày chu kỳ thanh toán phải từ 1 đến 31")
    @Max(value = 31, message = "Ngày chu kỳ thanh toán phải từ 1 đến 31")
    @Schema(description = "Ngày thanh toán hàng tháng", example = "5")
    private Integer paymentCycleDay;

    @Schema(description = "Điều khoản và quy định bổ sung")
    private String termsAndConditions;

    @NotBlank(message = "Vui lòng nhập lý do điều chỉnh hoặc gia hạn hợp đồng để công khai minh bạch")
    @Schema(description = "Lý do điều chỉnh / gia hạn hợp đồng", example = "Gia hạn hợp đồng 12 tháng và điều chỉnh giá điện")
    private String amendmentReason;

    @Schema(description = "Danh sách dịch vụ tiện ích áp dụng cho phiên bản mới (nếu null sẽ giữ nguyên như bản cũ)")
    private List<@Valid AmendServiceItem> services;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Chi tiết dịch vụ trong phiên bản hợp đồng mới")
    public static class AmendServiceItem {

        @Schema(description = "ID dòng ContractService cũ nếu giữ lại dịch vụ từ bản trước")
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
}
