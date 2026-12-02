package com.doan.core.business.dto.landlord.tenant;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
@Schema(description = "Yêu cầu mời liên kết tài khoản hệ thống cho khách thuê")
public class TenantLinkInviteRequest {

    @Schema(description = "ID tài khoản người dùng được chọn từ danh sách tìm kiếm", example = "3")
    @NotNull(message = "ID tài khoản người dùng không được để trống")
    private Long userId;
}
