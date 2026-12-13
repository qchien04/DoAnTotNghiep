package com.doan.core.business.dto.chat;

import com.doan.core.business.dto.user.UserSummary;
import com.doan.core.business.enums.MessageType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageResponse {
    private Long id;
    private Long conversationId;
    private UserSummary sender;
    private MessageType type;
    private String content;
    private LocalDateTime createdAt;
}
