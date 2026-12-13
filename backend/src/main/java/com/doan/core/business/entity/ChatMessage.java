package com.doan.core.business.entity;

import com.doan.core.business.enums.MessageType;
import jakarta.persistence.*;
import lombok.*;

/**
 * Tin nhắn trong hệ thống hội thoại hợp nhất (DIRECT và ROOMMATE_GROUP).
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "chat_messages")
public class ChatMessage extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "conversation_id", nullable = false)
    private Conversation conversation;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sender_id", nullable = false)
    private User sender;

    @Enumerated(EnumType.STRING)
    @Column(name = "message_type", nullable = false, length = 20, columnDefinition = "varchar(20) default 'TEXT'")
    @Builder.Default
    private MessageType type = MessageType.TEXT;

    @Column(name = "content", nullable = false, columnDefinition = "TEXT")
    private String content;
}
