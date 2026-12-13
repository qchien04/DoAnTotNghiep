import apiClient from './api';
import { NotificationResponse } from '@/shared/types/notification';

export const notificationService = {
  getRecentNotifications: async (): Promise<NotificationResponse[]> => {
    const res = await apiClient.get<NotificationResponse[]>('/api/v1/notifications/recent');
    return res.data;
  },

  getUnreadCount: async (): Promise<number> => {
    const res = await apiClient.get<number>('/api/v1/notifications/unread-count');
    return res.data;
  },

  markAsRead: async (id: number | string): Promise<void> => {
    await apiClient.patch(`/api/v1/notifications/${id}/read`);
  },

  markAllAsRead: async (): Promise<void> => {
    await apiClient.patch('/api/v1/notifications/read-all');
  },
};
