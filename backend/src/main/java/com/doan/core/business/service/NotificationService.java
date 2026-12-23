package com.doan.core.business.service;

import com.doan.core.business.dto.notification.NotificationResponse;
import com.doan.core.business.enums.NotificationType;
import com.doan.core.common.data.PageResponse;

import java.util.List;

public interface NotificationService {

    List<NotificationResponse> getMyRecentNotifications();

    PageResponse<NotificationResponse> getMyNotifications(Boolean unreadOnly, NotificationType type, int page, int size);

    long getUnreadCount();

    void markAsRead(Long id);

    void markAllAsRead();
}
