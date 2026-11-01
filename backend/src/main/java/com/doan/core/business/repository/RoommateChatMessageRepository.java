package com.doan.core.business.repository;

import com.doan.core.business.entity.RoommateChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RoommateChatMessageRepository extends JpaRepository<RoommateChatMessage, Long> {

    @Query("SELECT m FROM RoommateChatMessage m JOIN FETCH m.sender WHERE m.post.id = :postId ORDER BY m.createdAt ASC")
    List<RoommateChatMessage> findByPostIdOrderByCreatedAtAsc(@Param("postId") Long postId);
}
