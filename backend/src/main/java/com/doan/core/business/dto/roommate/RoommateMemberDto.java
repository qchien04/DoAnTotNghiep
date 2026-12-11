package com.doan.core.business.dto.roommate;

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
}
