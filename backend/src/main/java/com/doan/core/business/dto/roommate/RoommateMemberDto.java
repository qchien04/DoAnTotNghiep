package com.doan.core.business.dto.roommate;

import com.doan.core.business.entity.RoommateApplication;
import com.doan.core.business.entity.RoommatePost;
import lombok.*;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoommateMemberDto {
    private Long userId;
    private String fullName;
    private String avatarUrl;
    private Boolean isAuthor;
    private LocalDateTime joinedAt;

    public static RoommateMemberDto fromAuthor(RoommatePost post) {
        if (post == null || post.getAuthor() == null) {
            return null;
        }
        return RoommateMemberDto.builder()
                .userId(post.getAuthor().getId())
                .fullName(post.getAuthor().getFullName())
                .avatarUrl(post.getAuthor().getAvatarUrl())
                .isAuthor(true)
                .joinedAt(post.getCreatedAt())
                .build();
    }

    public static RoommateMemberDto fromApplication(RoommateApplication app) {
        if (app == null || app.getApplicant() == null) {
            return null;
        }
        return RoommateMemberDto.builder()
                .userId(app.getApplicant().getId())
                .fullName(app.getApplicant().getFullName())
                .avatarUrl(app.getApplicant().getAvatarUrl())
                .isAuthor(false)
                .joinedAt(app.getCreatedAt())
                .build();
    }
}
