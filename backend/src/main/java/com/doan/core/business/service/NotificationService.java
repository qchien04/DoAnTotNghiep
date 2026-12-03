package com.doan.core.business.service;

import com.doan.core.business.dto.notification.NotificationResponse;
import com.doan.core.common.data.PageResponse;

import java.util.List;

public interface NotificationService {

    PageResponse<NotificationResponse> getMyNotifications(int page, int size);

    List<NotificationResponse> getMyRecentNotifications();

    long getUnreadCount();

    void markAsRead(Long id);

    void markAllAsRead();
}
