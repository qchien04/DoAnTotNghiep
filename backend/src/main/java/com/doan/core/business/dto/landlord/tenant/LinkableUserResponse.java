package com.doan.core.business.dto.landlord.tenant;

import com.doan.core.business.entity.User;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Thông tin tài khoản gợi ý khi mời liên kết khách thuê")
public class LinkableUserResponse {

    private Long id;
    private String fullName;
    private String username;
    private String phone;
    private String email;
    private String avatarUrl;

    public static LinkableUserResponse fromEntity(User user) {
        if (user == null) {
            return null;
        }
        return LinkableUserResponse.builder()
                .id(user.getId())
                .fullName(user.getFullName())
                .username(user.getUsername())
                .phone(user.getPhone())
                .email(user.getEmail())
                .avatarUrl(user.getAvatarUrl())
                .build();
    }
}
