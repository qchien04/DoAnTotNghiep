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
    private String username;
    private String fullName;
    private String avatarUrl;
    private Boolean isAuthor;
    private Boolean hasBadWarning;
    private Integer warningCount;
    private String warningNote;
    private LocalDateTime joinedAt;

    public static RoommateMemberDto fromAuthor(RoommatePost post) {
        if (post == null || post.getAuthor() == null) {
            return null;
        }
        return RoommateMemberDto.builder()
                .userId(post.getAuthor().getId())
                .username(post.getAuthor().getUsername())
                .fullName(post.getAuthor().getFullName())
                .avatarUrl(post.getAuthor().getAvatarUrl())
                .isAuthor(true)
                .hasBadWarning(post.getAuthor().getHasBadWarning())
                .warningCount(post.getAuthor().getWarningCount())
                .warningNote(post.getAuthor().getWarningNote())
                .joinedAt(post.getCreatedAt())
                .build();
    }

    public static RoommateMemberDto fromApplication(RoommateApplication app) {
        if (app == null || app.getApplicant() == null) {
            return null;
        }
        return RoommateMemberDto.builder()
                .userId(app.getApplicant().getId())
                .username(app.getApplicant().getUsername())
                .fullName(app.getApplicant().getFullName())
                .avatarUrl(app.getApplicant().getAvatarUrl())
                .isAuthor(false)
                .hasBadWarning(app.getApplicant().getHasBadWarning())
                .warningCount(app.getApplicant().getWarningCount())
                .warningNote(app.getApplicant().getWarningNote())
                .joinedAt(app.getCreatedAt())
                .build();
    }
}
