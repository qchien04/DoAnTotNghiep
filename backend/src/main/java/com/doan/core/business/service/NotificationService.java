package com.doan.core.business.service;

import com.doan.core.business.dto.notification.NotificationResponse;

import java.util.List;

public interface NotificationService {

    List<NotificationResponse> getMyRecentNotifications();

    long getUnreadCount();

    void markAsRead(Long id);

    void markAllAsRead();
}
