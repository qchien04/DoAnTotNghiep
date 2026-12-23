package com.doan.core.business.repository;

import com.doan.core.business.entity.Notification;
import com.doan.core.business.enums.NotificationType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findTop20ByUserIdOrderByCreatedAtDesc(Long userId);

    @Query("SELECT n FROM Notification n WHERE n.user.id = :userId " +
           "AND (:unreadOnly = false OR n.isRead = false) " +
           "AND (:type IS NULL OR n.notificationType = :type) " +
           "ORDER BY n.createdAt DESC, n.id DESC")
    Page<Notification> findUserNotifications(
            @Param("userId") Long userId,
            @Param("unreadOnly") boolean unreadOnly,
            @Param("type") NotificationType type,
            Pageable pageable);

    long countByUserIdAndIsReadFalse(Long userId);

    @Modifying
    @Query("UPDATE Notification n SET n.isRead = true WHERE n.user.id = :userId AND n.isRead = false")
    void markAllAsReadByUserId(@Param("userId") Long userId);
}
