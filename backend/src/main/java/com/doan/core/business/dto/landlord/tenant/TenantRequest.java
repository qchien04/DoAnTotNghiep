package com.doan.core.business.dto.landlord.tenant;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

import com.doan.core.business.enums.Gender;
import com.doan.core.business.enums.TenantRoleInRoom;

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

    @Schema(description = "Đường dẫn ảnh chụp mặt trước CCCD")
    private String idCardPhotoFront;

    @Schema(description = "Đường dẫn ảnh chụp mặt sau CCCD")
    private String idCardPhotoBack;

    @Schema(description = "ID của hợp đồng muốn gán khách thuê vào ngay khi tạo (tùy chọn)", example = "10")
    private Long contractId;

    @Schema(description = "Đánh dấu là đại diện hợp đồng thuê", example = "false")
    private Boolean isRepresentative;

    @Schema(description = "Vai trò trong phòng (REPRESENTATIVE, MEMBER)", example = "MEMBER")
    private TenantRoleInRoom roleInRoom;
}
