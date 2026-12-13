package com.doan.core.business.repository;

import com.doan.core.business.entity.Conversation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ConversationRepository extends JpaRepository<Conversation, Long> {

    Optional<Conversation> findByDirectKey(String directKey);

    Optional<Conversation> findByPostId(Long postId);

    @Query("SELECT c FROM Conversation c " +
            "LEFT JOIN FETCH c.post " +
            "WHERE EXISTS (SELECT 1 FROM ConversationParticipant cp WHERE cp.conversation = c AND cp.user.id = :userId) " +
            "ORDER BY COALESCE(c.lastMessageAt, c.createdAt) DESC")
    List<Conversation> findUserConversations(@Param("userId") Long userId);

    @Query("SELECT c FROM Conversation c " +
            "LEFT JOIN FETCH c.post " +
            "WHERE c.id = :id")
    Optional<Conversation> findByIdWithPost(@Param("id") Long id);
}
