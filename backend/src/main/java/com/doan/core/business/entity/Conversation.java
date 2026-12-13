package com.doan.core.business.entity;

import com.doan.core.business.enums.ConversationType;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Thực thể cuộc hội thoại hợp nhất cho cả nhắn tin 1-1 (DIRECT) và nhóm ở ghép (ROOMMATE_GROUP).
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "conversations")
public class Conversation extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 30)
    private ConversationType type;

    /**
     * Khóa duy nhất dạng "{minUserId}_{maxUserId}" cho hội thoại DIRECT (NULL với ROOMMATE_GROUP).
     */
    @Column(name = "direct_key", unique = true, length = 60)
    private String directKey;

    /**
     * Bài đăng ở ghép gắn với hội thoại nhóm (NULL với DIRECT).
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "post_id", unique = true)
    private RoommatePost post;

    @Column(name = "last_message_at")
    private LocalDateTime lastMessageAt;
}
