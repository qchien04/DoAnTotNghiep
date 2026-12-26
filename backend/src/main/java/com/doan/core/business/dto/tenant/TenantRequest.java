package com.doan.core.business.dto.tenant;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

import com.doan.core.business.enums.Gender;

@Data
@Schema(description = "Yêu cầu thêm mới hoặc cập nhật hồ sơ khách thuê")
public class TenantRequest {


    @NotBlank(message = "Họ và tên khách thuê không được để trống")
    @Schema(description = "Họ và tên", example = "Lê Văn Cường")
    private String fullName;

    @NotBlank(message = "Số điện thoại không được để trống")
    @Schema(description = "Số điện thoại liên hệ", example = "0905111222")
    private String phone;

    @NotBlank(message = "Số CCCD/CMND không được để trống")
    @Schema(description = "Số CMND/CCCD", example = "001200009999")
    private String idCardNumber;

    @Schema(description = "Giới tính (MALE, FEMALE, OTHER)", example = "MALE")
    private Gender gender;

    @Schema(description = "Ngày sinh")
    private LocalDate dateOfBirth;

    @Schema(description = "Quê quán", example = "Hải Phòng")
    private String hometown;

    @Schema(description = "ID tài khoản người dùng hệ thống để gửi lời mời liên kết ngay khi tạo (tùy chọn)", example = "3")
    private Long linkUserId;
}
