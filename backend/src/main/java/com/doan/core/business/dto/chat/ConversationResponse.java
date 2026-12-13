package com.doan.core.business.dto.chat;

import com.doan.core.business.dto.user.UserSummary;
import com.doan.core.business.enums.ConversationType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConversationResponse {
    private Long id;
    private ConversationType type;
    private Long postId;
    private String title;
    private UserSummary participant;
    private MessageResponse lastMessage;
    private long unreadCount;
    private LocalDateTime updatedAt;
}
