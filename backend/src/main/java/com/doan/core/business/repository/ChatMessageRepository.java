package com.doan.core.business.repository;

import com.doan.core.business.entity.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    @Query("SELECT m FROM ChatMessage m JOIN FETCH m.sender " +
            "WHERE m.conversation.id = :conversationId " +
            "ORDER BY m.createdAt ASC, m.id ASC")
    List<ChatMessage> findByConversationIdOrderByCreatedAtAsc(@Param("conversationId") Long conversationId);

    @Query("SELECT m FROM ChatMessage m JOIN FETCH m.sender " +
            "WHERE m.conversation.id IN :conversationIds " +
            "AND m.id IN (" +
            "   SELECT MAX(m2.id) FROM ChatMessage m2 " +
            "   WHERE m2.conversation.id IN :conversationIds " +
            "   GROUP BY m2.conversation.id" +
            ")")
    List<ChatMessage> findLatestMessagesByConversationIds(@Param("conversationIds") Collection<Long> conversationIds);

    @Query("SELECT m.conversation.id, COUNT(m) FROM ChatMessage m " +
            "JOIN ConversationParticipant cp ON cp.conversation = m.conversation " +
            "WHERE cp.user.id = :userId " +
            "AND m.sender.id <> :userId " +
            "AND (cp.lastReadAt IS NULL OR m.createdAt > cp.lastReadAt) " +
            "GROUP BY m.conversation.id")
    List<Object[]> countUnreadMessagesByConversation(@Param("userId") Long userId);
}
