package com.doan.core.business.repository;

import com.doan.core.business.entity.Notification;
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

    List<Notification> findByUserIdAndDeletedAtIsNullOrderByCreatedAtDesc(Long userId);

    List<Notification> findTop20ByUserIdAndDeletedAtIsNullOrderByCreatedAtDesc(Long userId);

    Page<Notification> findByUserIdAndDeletedAtIsNull(Long userId, Pageable pageable);

    long countByUserIdAndIsReadFalseAndDeletedAtIsNull(Long userId);

    @Modifying
    @Query("UPDATE Notification n SET n.isRead = true WHERE n.user.id = :userId AND n.isRead = false AND n.deletedAt IS NULL")
    void markAllAsReadByUserId(@Param("userId") Long userId);
}
