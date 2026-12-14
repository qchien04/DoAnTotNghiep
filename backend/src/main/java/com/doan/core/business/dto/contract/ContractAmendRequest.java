package com.doan.core.business.dto.contract;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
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
@Schema(description = "Yêu cầu điều chỉnh giá hợp đồng (tạo phiên bản clone mới kèm lịch sử công khai)")
public class ContractAmendRequest {

    @Schema(description = "Ngày bắt đầu áp dụng phiên bản hợp đồng mới (mặc định là ngày hiện tại)", example = "2026-12-01")
    private LocalDate startDate;

    @NotNull(message = "Ngày kết thúc hợp đồng không được để trống")
    @Schema(description = "Ngày kết thúc hợp đồng", example = "2027-11-30")
    private LocalDate endDate;

    @NotNull(message = "Giá thuê phòng không được để trống")
    @Min(value = 1, message = "Giá thuê phòng phải lớn hơn 0")
    @Schema(description = "Giá thuê phòng mới thỏa thuận (VNĐ/tháng)", example = "4000000")
    private Long rentPrice;

    @Schema(description = "Điều khoản và quy định bổ sung")
    private String termsAndConditions;

    @NotBlank(message = "Vui lòng nhập lý do điều chỉnh giá hợp đồng để công khai minh bạch")
    @Size(max = 500, message = "Lý do điều chỉnh tối đa 500 ký tự")
    @Schema(description = "Lý do điều chỉnh giá hợp đồng", example = "Điều chỉnh giá điện nước theo biểu giá mới")
    private String amendmentReason;

    @Schema(description = "Danh sách dịch vụ tiện ích áp dụng cho phiên bản mới")
    private List<@Valid ContractServiceItemRequest> services;
}
