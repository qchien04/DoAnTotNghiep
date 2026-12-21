import React, { useState } from 'react';
import { Dropdown, Badge } from 'antd';
import { Link, useNavigate } from 'react-router-dom';
import {
  Bell,
  CheckCheck,
  AlertTriangle,
  FileSignature,
  DollarSign,
  Sparkles,
  ShieldAlert,
  ChevronRight,
  Clock,
  Inbox,
  Loader2,
  Building2,
} from 'lucide-react';
import { AppTooltip } from './Tooltip';
import {
  useRecentNotifications,
  useUnreadNotificationCount,
  useMarkNotificationAsRead,
  useMarkAllNotificationsAsRead,
} from '@/shared/hooks';
import { useAuthStore } from '@/stores/useAuthStore';
import { NotificationResponse } from '@/shared/types/notification';

export interface NotificationDropdownProps {
  notifications?: NotificationResponse[];
  viewAllLink?: string;
  viewAllText?: string;
  onMarkAllAsRead?: () => void;
  className?: string;
}

const formatRelativeTime = (dateStr?: string) => {
  if (!dateStr) return '';
  const date = new Date(dateStr);
  const now = new Date();
  const diffSec = Math.floor((now.getTime() - date.getTime()) / 1000);

  if (diffSec < 60) return 'Vừa xong';
  const diffMin = Math.floor(diffSec / 60);
  if (diffMin < 60) return `${diffMin} phút trước`;
  const diffHours = Math.floor(diffMin / 60);
  if (diffHours < 24) return `${diffHours} giờ trước`;
  const diffDays = Math.floor(diffHours / 24);
  if (diffDays < 7) return `${diffDays} ngày trước`;

  return date.toLocaleDateString('vi-VN', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
  });
};

const resolveNotificationLink = (
  type: string,
  role?: string,
  relatedEntityType?: string
) => {
  const isLandlord = role === 'ROLE_LANDLORD';
  const isAdmin = role === 'ROLE_ADMIN';

  if (relatedEntityType === 'ROOM') {
    if (isAdmin) return '/admin/rooms/moderation';
    if (isLandlord) return '/landlord/rooms';
  }
  if (relatedEntityType === 'REPORT' && isAdmin) {
    return '/admin/reports';
  }

  switch (type) {
    case 'INVOICE':
      return isLandlord ? '/landlord/bills' : '/tenant/bills';
    case 'CONTRACT':
      return isLandlord ? '/landlord/contracts' : '/tenant/contracts';
    case 'COMPLAINT':
      return isLandlord ? '/landlord/complaints' : '/tenant/complaints';
    case 'ROOM_LINK':
      return '/tenant/contracts';
    case 'ROOMMATE':
      return isLandlord ? '/roommates' : '/tenant/posts';
    case 'SYSTEM':
    default:
      if (isAdmin) return '/admin';
      return isLandlord ? '/landlord' : '/tenant/contracts';
  }
};

const getIcon = (type: string, relatedEntityType?: string) => {
  if (relatedEntityType === 'ROOM') {
    return <Building2 className="w-4 h-4 text-indigo-500" />;
  }
  switch (type) {
    case 'COMPLAINT':
      return <AlertTriangle className="w-4 h-4 text-amber-500" />;
    case 'INVOICE':
      return <DollarSign className="w-4 h-4 text-emerald-500" />;
    case 'CONTRACT':
    case 'ROOM_LINK':
      return <FileSignature className="w-4 h-4 text-blue-500" />;
    case 'ROOMMATE':
      return <Sparkles className="w-4 h-4 text-purple-500" />;
    case 'SYSTEM':
    default:
      return <ShieldAlert className="w-4 h-4 text-slate-500" />;
  }
};

const getIconBg = (type: string, relatedEntityType?: string) => {
  if (relatedEntityType === 'ROOM') {
    return 'bg-indigo-50 dark:bg-indigo-950/40 border-indigo-200 dark:border-indigo-900/50';
  }
  switch (type) {
    case 'COMPLAINT':
      return 'bg-amber-50 dark:bg-amber-950/40 border-amber-200 dark:border-amber-900/50';
    case 'INVOICE':
      return 'bg-emerald-50 dark:bg-emerald-950/40 border-emerald-200 dark:border-emerald-900/50';
    case 'CONTRACT':
    case 'ROOM_LINK':
      return 'bg-blue-50 dark:bg-blue-950/40 border-blue-200 dark:border-blue-900/50';
    case 'ROOMMATE':
      return 'bg-purple-50 dark:bg-purple-950/40 border-purple-200 dark:border-purple-900/50';
    case 'SYSTEM':
    default:
      return 'bg-slate-100 dark:bg-slate-800 border-slate-200 dark:border-slate-700';
  }
};

export const NotificationDropdown: React.FC<NotificationDropdownProps> = ({
  notifications: propNotifications,
  viewAllLink,
  viewAllText = 'Xem chi tiết thông báo',
  onMarkAllAsRead,
  className = '',
}) => {
  const [open, setOpen] = useState(false);
  const navigate = useNavigate();
  const { user } = useAuthStore();

  const { notifications: fetchedNotifications, isLoading } = useRecentNotifications();
  const { unreadCount: fetchedUnreadCount } = useUnreadNotificationCount();
  const { markAsRead } = useMarkNotificationAsRead();
  const { markAllAsRead, isPending: isMarkingAll } = useMarkAllNotificationsAsRead();

  const notifications = propNotifications || fetchedNotifications || [];
  const unreadCount =
    propNotifications !== undefined
      ? notifications.filter((n) => !n.isRead).length
      : fetchedUnreadCount;

  const defaultViewAllLink = user?.role === 'ROLE_LANDLORD' ? '/landlord/bills' : '/tenant/contracts';
  const targetViewAllLink = viewAllLink || defaultViewAllLink;

  const handleMarkAllAsRead = async () => {
    try {
      await markAllAsRead();
    } catch {
      // handled
    }
    onMarkAllAsRead?.();
  };

  const handleItemClick = async (item: NotificationResponse) => {
    if (!item.isRead) {
      try {
        await markAsRead(item.id);
      } catch {
        // handled
      }
    }
    setOpen(false);
    const targetLink = resolveNotificationLink(
      item.notificationType,
      user?.role,
      item.relatedEntityType
    );
    navigate(targetLink);
  };

  const dropdownContent = (
    <div className="w-80 sm:w-96 bg-stay-card-bg border border-stay-border rounded-2xl shadow-2xl overflow-hidden animate-in fade-in zoom-in-95 duration-150">
      {/* Header */}
      <div className="px-4 py-3 border-b border-stay-border bg-stay-bg-app/40 flex items-center justify-between">
        <div className="flex items-center gap-2">
          <span className="font-semibold text-sm text-stay-text">Thông báo</span>
        </div>

        {unreadCount > 0 && (
          <button
            type="button"
            onClick={handleMarkAllAsRead}
            disabled={isMarkingAll}
            className="flex items-center gap-1 text-xs text-stay-primary hover:text-stay-primary-hover font-medium transition-colors cursor-pointer disabled:opacity-50"
          >
            <AppTooltip text="Đánh dấu đã đọc tất cả">
              <span className="flex items-center gap-1">
                <CheckCheck className="w-4 h-4" />
              </span>
            </AppTooltip>
          </button>
        )}
      </div>

      {/* Notifications List */}
      <div className="max-h-80 overflow-y-auto divide-y divide-stay-border/40">
        {isLoading && notifications.length === 0 ? (
          <div className="py-8 text-center text-stay-text-secondary flex flex-col items-center justify-center gap-2">
            <Loader2 className="w-6 h-6 animate-spin text-stay-primary" />
            <p className="text-xs">Đang tải thông báo...</p>
          </div>
        ) : notifications.length > 0 ? (
          notifications.map((item) => (
            <div
              key={item.id}
              onClick={() => handleItemClick(item)}
              className={`p-3.5 flex items-start gap-3 hover:bg-stay-bg-app/70 transition-colors cursor-pointer relative group ${!item.isRead ? 'bg-stay-primary-subtle/30' : ''
                }`}
            >
              {/* Icon */}
              <div
                className={`w-8 h-8 rounded-xl shrink-0 flex items-center justify-center border ${getIconBg(
                  item.notificationType,
                  item.relatedEntityType
                )}`}
              >
                {getIcon(item.notificationType, item.relatedEntityType)}
              </div>

              {/* Text content */}
              <div className="flex-1 min-w-0 space-y-1">
                <div className="flex items-center justify-between gap-2">
                  <p
                    className={`text-sm truncate ${!item.isRead
                      ? 'font-semibold text-stay-text'
                      : 'font-medium text-stay-text-secondary'
                      }`}
                  >
                    {item.title}
                  </p>
                  {!item.isRead && (
                    <span className="w-2 h-2 rounded-full bg-red-500 shrink-0" />
                  )}
                </div>

                <p className="text-xs text-stay-text-secondary line-clamp-2 leading-relaxed">
                  {item.content}
                </p>

                <div className="flex items-center gap-1 text-xs text-stay-text-muted">
                  <Clock className="w-3 h-3" />
                  <span>{formatRelativeTime(item.createdAt)}</span>
                </div>
              </div>
            </div>
          ))
        ) : (
          <div className="py-8 text-center text-stay-text-secondary space-y-2">
            <Inbox className="w-8 h-8 mx-auto text-stay-text-muted" />
            <p className="text-xs text-stay-text-muted">Không có thông báo nào</p>
          </div>
        )}
      </div>

      {/* Footer */}
      <div className="p-2 border-t border-stay-border bg-stay-bg-app/40 text-center">
        <Link
          to={targetViewAllLink}
          onClick={() => setOpen(false)}
          className="flex items-center justify-center gap-1.5 py-1.5 px-3 text-xs font-semibold text-stay-primary hover:text-stay-primary-hover hover:bg-stay-bg-app rounded-xl transition-all"
        >
          <span>{viewAllText}</span>
          <ChevronRight className="w-3.5 h-3.5" />
        </Link>
      </div>
    </div>
  );

  return (
    <Dropdown
      open={open}
      onOpenChange={setOpen}
      popupRender={() => dropdownContent}
      trigger={['click']}
      placement="bottomRight"
    >
      <div
        className={`p-2 rounded-xl hover:bg-stay-bg-app text-stay-text-secondary hover:text-stay-primary transition-colors cursor-pointer inline-flex items-center justify-center ${className}`}
        title="Thông báo"
      >
        <Badge count={unreadCount} overflowCount={99} size="small" offset={[2, -2]}>
          <Bell className="w-5 h-5" />
        </Badge>
      </div>
    </Dropdown>
  );
};

export default NotificationDropdown;
