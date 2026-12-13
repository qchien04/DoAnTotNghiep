package com.doan.core.business.dto.user;

import com.doan.core.business.entity.User;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Thông tin tóm tắt người dùng dùng chung toàn hệ thống")
public class UserSummary {

    private Long id;
    private String username;
    private String fullName;
    private String avatarUrl;
    private String phone;
    private String email;
    private String role;
    private Boolean verified;
    private Boolean hasBadWarning;
    private Integer warningCount;
    private String warningNote;

    public static UserSummary publicProfile(User user) {
        if (user == null) {
            return null;
        }
        return UserSummary.builder()
                .id(user.getId())
                .username(user.getUsername())
                .fullName(user.getFullName())
                .avatarUrl(user.getAvatarUrl())
                .hasBadWarning(user.getHasBadWarning())
                .warningCount(user.getWarningCount())
                .warningNote(user.getWarningNote())
                .build();
    }

    public static UserSummary withContact(User user) {
        if (user == null) {
            return null;
        }
        return UserSummary.builder()
                .id(user.getId())
                .username(user.getUsername())
                .fullName(user.getFullName())
                .avatarUrl(user.getAvatarUrl())
                .phone(user.getPhone())
                .hasBadWarning(user.getHasBadWarning())
                .warningCount(user.getWarningCount())
                .warningNote(user.getWarningNote())
                .build();
    }

    public static UserSummary landlordPublic(User user) {
        if (user == null) {
            return null;
        }
        return UserSummary.builder()
                .id(user.getId())
                .username(user.getUsername())
                .fullName(user.getFullName())
                .avatarUrl(user.getAvatarUrl())
                .phone(user.getPhone())
                .verified(Boolean.TRUE.equals(user.getLandlordVerified()))
                .hasBadWarning(user.getHasBadWarning())
                .warningCount(user.getWarningCount())
                .warningNote(user.getWarningNote())
                .build();
    }

    public static UserSummary withVerificationContact(User user) {
        if (user == null) {
            return null;
        }
        return UserSummary.builder()
                .id(user.getId())
                .fullName(user.getFullName())
                .avatarUrl(user.getAvatarUrl())
                .phone(user.getPhone())
                .email(user.getEmail())
                .verified(Boolean.TRUE.equals(user.getLandlordVerified()))
                .build();
    }

    public static UserSummary accountRef(User user) {
        if (user == null) {
            return null;
        }
        return UserSummary.builder()
                .id(user.getId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .build();
    }

    public static UserSummary chatParticipant(User user) {
        if (user == null) {
            return null;
        }
        return UserSummary.builder()
                .id(user.getId())
                .username(user.getUsername())
                .fullName(user.getFullName())
                .avatarUrl(user.getAvatarUrl())
                .role(user.getRole() != null ? user.getRole().name() : null)
                .verified(Boolean.TRUE.equals(user.getLandlordVerified()))
                .build();
    }
}
