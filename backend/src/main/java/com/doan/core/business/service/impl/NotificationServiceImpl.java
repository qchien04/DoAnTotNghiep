package com.doan.core.business.service.impl;

import com.doan.core.business.dto.notification.NotificationResponse;
import com.doan.core.business.entity.Notification;
import com.doan.core.business.enums.NotificationType;
import com.doan.core.business.repository.NotificationRepository;
import com.doan.core.business.service.NotificationService;
import com.doan.core.common.data.PageResponse;
import com.doan.core.common.exception.BaseException;
import com.doan.core.common.exception.ErrorCode;
import com.doan.core.common.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;

    @Override
    @Transactional(readOnly = true)
    public List<NotificationResponse> getMyRecentNotifications() {
        Long userId = SecurityUtils.getCurrentUserId();
        List<Notification> list = notificationRepository.findTop20ByUserIdOrderByCreatedAtDesc(userId);
        return list.stream().map(NotificationResponse::from).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> getMyNotifications(Boolean unreadOnly, NotificationType type, int page, int size) {
        Long userId = SecurityUtils.getCurrentUserId();
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 50);
        Page<Notification> result = notificationRepository.findUserNotifications(
                userId,
                Boolean.TRUE.equals(unreadOnly),
                type,
                PageRequest.of(safePage, safeSize));
        return PageResponse.from(result.map(NotificationResponse::from));
    }

    @Override
    @Transactional(readOnly = true)
    public long getUnreadCount() {
        Long userId = SecurityUtils.getCurrentUserId();
        return notificationRepository.countByUserIdAndIsReadFalse(userId);
    }

    @Override
    @Transactional
    public void markAsRead(Long id) {
        Long userId = SecurityUtils.getCurrentUserId();
        Notification n = notificationRepository.findById(id)
                .orElseThrow(() -> new BaseException(ErrorCode.NOT_FOUND, "Không tìm thấy thông báo"));
        if (!n.getUser().getId().equals(userId)) {
            throw new BaseException(ErrorCode.FORBIDDEN, "Bạn không có quyền thao tác trên thông báo này");
        }
        n.setIsRead(true);
        notificationRepository.save(n);
    }

    @Override
    @Transactional
    public void markAllAsRead() {
        Long userId = SecurityUtils.getCurrentUserId();
        notificationRepository.markAllAsReadByUserId(userId);
    }
}
