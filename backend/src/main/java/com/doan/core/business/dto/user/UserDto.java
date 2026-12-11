package com.doan.core.business.dto.user;

import com.doan.core.business.enums.Gender;
import com.doan.core.business.enums.GenderPreference;
import com.doan.core.business.entity.Role;
import com.doan.core.business.entity.User;
import com.doan.core.business.enums.UserStatus;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Thông tin chi tiết người dùng")
public class UserDto {

    @Schema(description = "ID người dùng", example = "1")
    private Long id;

    @Schema(description = "Tên đăng nhập", example = "landlord")
    private String username;

    @Schema(description = "Họ và tên", example = "Nguyễn Văn Chủ Nhà")
    private String fullName;

    @Schema(description = "Địa chỉ email", example = "landlord@gmail.com")
    private String email;

    @Schema(description = "Số điện thoại", example = "0988888888")
    private String phone;

    @Schema(description = "Đường dẫn ảnh đại diện")
    private String avatarUrl;

    @Schema(description = "Ngày sinh")
    private LocalDate dateOfBirth;

    @Schema(description = "Giới tính", example = "MALE")
    private Gender gender;

    @Schema(description = "Tiêu chí giới tính mong muốn", example = "ANY")
    private GenderPreference genderPreference;

    @Schema(description = "Có hút thuốc lá không", example = "false")
    private Boolean smokes;

    @Schema(description = "Có nuôi thú cưng không", example = "false")
    private Boolean hasPet;

    @Schema(description = "Giới thiệu bản thân")
    private String bio;

    @Schema(description = "Vai trò người dùng")
    private Role role;

    @Schema(description = "Trạng thái người dùng", example = "ACTIVE")
    private UserStatus status;

    @Schema(description = "Trạng thái kích hoạt", example = "true")
    private Boolean enabled;

    @Schema(description = "Chủ trọ đã xác minh giấy tờ chưa")
    private Boolean landlordVerified;

    @Schema(description = "Trạng thái xác minh chủ trọ (UNVERIFIED, PENDING, VERIFIED, REJECTED)")
    private String landlordVerificationStatus;

    @Schema(description = "Lý do từ chối xác minh (nếu có)")
    private String landlordRejectionReason;

    @Schema(description = "Thời gian xác minh")
    private LocalDateTime landlordVerifiedAt;

    @Schema(description = "Tài khoản có cảnh báo xấu từ Admin hay không")
    private Boolean hasBadWarning;

    @Schema(description = "Số lần bị tố cáo được duyệt cảnh báo")
    private Integer warningCount;

    @Schema(description = "Ghi chú cảnh báo xấu gần nhất")
    private String warningNote;

    @Schema(description = "Thời điểm tạo tài khoản")
    private LocalDateTime createdAt;

    public static UserDto fromEntity(User user) {
        if (user == null)
            return null;
        return UserDto.builder()
                .id(user.getId())
                .username(user.getUsername())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .phone(user.getPhone())
                .avatarUrl(user.getAvatarUrl())
                .dateOfBirth(user.getDateOfBirth())
                .gender(user.getGender())
                .genderPreference(user.getGenderPreference())
                .smokes(user.getSmokes())
                .hasPet(user.getHasPet())
                .bio(user.getBio())
                .landlordVerified(user.getLandlordVerified())
                .landlordVerificationStatus(user.getLandlordVerificationStatus())
                .landlordRejectionReason(user.getLandlordRejectionReason())
                .landlordVerifiedAt(user.getLandlordVerifiedAt())
                .hasBadWarning(user.getHasBadWarning())
                .warningCount(user.getWarningCount())
                .warningNote(user.getWarningNote())
                .role(user.getRole())
                .status(user.getStatus())
                .enabled(user.getEnabled())
                .createdAt(user.getCreatedAt())
                .build();
    }

    public static UserDto forPublicProfile(User user) {
        if (user == null)
            return null;
        return UserDto.builder()
                .id(user.getId())
                .username(user.getUsername())
                .fullName(user.getFullName())
                .avatarUrl(user.getAvatarUrl())
                .gender(user.getGender())
                .genderPreference(user.getGenderPreference())
                .smokes(user.getSmokes())
                .hasPet(user.getHasPet())
                .bio(user.getBio())
                .landlordVerified(user.getLandlordVerified())
                .landlordVerificationStatus(user.getLandlordVerificationStatus())
                .hasBadWarning(user.getHasBadWarning())
                .warningCount(user.getWarningCount())
                .warningNote(user.getWarningNote())
                .role(user.getRole())
                .status(user.getStatus())
                .createdAt(user.getCreatedAt())
                .build();
    }
}
