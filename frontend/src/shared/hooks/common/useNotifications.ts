import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { notificationService } from '@/shared/services/notificationService';
import { notificationKeys } from '../queryKeys';
import { useAuthStore } from '@/stores/useAuthStore';

export const useRecentNotifications = () => {
  const { isAuthenticated } = useAuthStore();

  const query = useQuery({
    queryKey: notificationKeys.recent(),
    queryFn: () => notificationService.getRecentNotifications(),
    enabled: isAuthenticated,
    staleTime: 10 * 1000,
    refetchInterval: 30 * 1000,
  });

  return {
    notifications: query.data ?? [],
    isLoading: query.isLoading,
    isError: query.isError,
    error: query.error,
    refetch: query.refetch,
  };
};

export const useUnreadNotificationCount = () => {
  const { isAuthenticated } = useAuthStore();

  const query = useQuery({
    queryKey: notificationKeys.unreadCount(),
    queryFn: () => notificationService.getUnreadCount(),
    enabled: isAuthenticated,
    staleTime: 10 * 1000,
    refetchInterval: 30 * 1000,
  });

  return {
    unreadCount: query.data ?? 0,
    isLoading: query.isLoading,
    refetch: query.refetch,
  };
};

export const useMarkNotificationAsRead = () => {
  const queryClient = useQueryClient();

  const mutation = useMutation({
    mutationFn: (id: number | string) => notificationService.markAsRead(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: notificationKeys.all });
    },
  });

  return {
    markAsRead: mutation.mutateAsync,
    isPending: mutation.isPending,
  };
};

export const useMarkAllNotificationsAsRead = () => {
  const queryClient = useQueryClient();

  const mutation = useMutation({
    mutationFn: () => notificationService.markAllAsRead(),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: notificationKeys.all });
    },
  });

  return {
    markAllAsRead: mutation.mutateAsync,
    isPending: mutation.isPending,
  };
};
