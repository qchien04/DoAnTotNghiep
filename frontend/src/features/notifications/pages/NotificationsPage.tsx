import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Pagination } from 'antd';
import { Bell, CheckCheck, Clock, ExternalLink, Inbox, Loader2 } from 'lucide-react';
import { Button, Select } from '@/shared/components';
import {
  useNotificationsList,
  useUnreadNotificationCount,
  useMarkNotificationAsRead,
  useMarkAllNotificationsAsRead,
} from '@/shared/hooks';
import { useAuthStore } from '@/stores/useAuthStore';
import { NotificationResponse, NotificationType } from '@/shared/types/notification';
import {
  formatRelativeTime,
  getNotificationIcon,
  getNotificationIconBg,
  getNotificationTypeLabel,
  resolveNotificationLink,
} from '@/shared/components/ui/notificationUtils';

export const NotificationsPage: React.FC = () => {
  const navigate = useNavigate();
  const { user } = useAuthStore();
  const [tab, setTab] = useState<'ALL' | 'UNREAD'>('ALL');
  const [typeFilter, setTypeFilter] = useState<NotificationType | 'ALL'>('ALL');
  const [page, setPage] = useState(0);
  const [pageSize, setPageSize] = useState(10);

  const { notifications, totalElements, isLoading } = useNotificationsList({
    unreadOnly: tab === 'UNREAD',
    type: typeFilter === 'ALL' ? undefined : typeFilter,
    page,
    size: pageSize,
  });
  const { unreadCount } = useUnreadNotificationCount();
  const { markAsRead } = useMarkNotificationAsRead();
  const { markAllAsRead, isPending: isMarkingAll } = useMarkAllNotificationsAsRead();

  const handleNotificationClick = async (item: NotificationResponse) => {
    if (!item.isRead) {
      try {
        await markAsRead(item.id);
      } catch {
        // handled
      }
    }
    navigate(resolveNotificationLink(item.notificationType, user?.role, item.relatedEntityType));
  };

  const handleMarkAsReadOnly = async (e: React.MouseEvent, item: NotificationResponse) => {
    e.stopPropagation();
    if (!item.isRead) {
      await markAsRead(item.id);
    }
  };

  return (
    <div className="space-y-4">
      <div className="p-5 rounded-xl bg-stay-card-bg border border-stay-border flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div className="flex items-center gap-3">
          <div className="w-10 h-10 rounded-xl bg-stay-primary/10 text-stay-primary flex items-center justify-center shrink-0">
            <Bell className="w-5 h-5" />
          </div>
          <div>
            <h2 className="text-base font-semibold text-stay-text">Tất cả thông báo</h2>
            <p className="text-xs text-stay-text-secondary">
              {unreadCount > 0
                ? `Bạn hiện có ${unreadCount} thông báo chưa đọc`
                : 'Tất cả thông báo đều đã được đọc'}
            </p>
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-2.5">
          <div className="inline-flex rounded-xl border border-stay-border bg-stay-bg-app p-1">
            <button
              type="button"
              onClick={() => {
                setTab('ALL');
                setPage(0);
              }}
              className={`px-3 py-1.5 rounded-lg text-xs font-medium transition-colors cursor-pointer ${
                tab === 'ALL'
                  ? 'bg-stay-card-bg text-stay-text shadow-xs'
                  : 'text-stay-text-secondary hover:text-stay-text'
              }`}
            >
              Tất cả
            </button>
            <button
              type="button"
              onClick={() => {
                setTab('UNREAD');
                setPage(0);
              }}
              className={`px-3 py-1.5 rounded-lg text-xs font-medium transition-colors cursor-pointer ${
                tab === 'UNREAD'
                  ? 'bg-stay-card-bg text-stay-text shadow-xs'
                  : 'text-stay-text-secondary hover:text-stay-text'
              }`}
            >
              Chưa đọc {unreadCount > 0 ? `(${unreadCount})` : ''}
            </button>
          </div>

          <Select
            value={typeFilter}
            onChange={(val) => {
              setTypeFilter(val as NotificationType | 'ALL');
              setPage(0);
            }}
            className="w-44 h-9"
            options={[
              { label: 'Mọi loại thông báo', value: 'ALL' },
              { label: 'Hóa đơn', value: 'INVOICE' },
              { label: 'Hợp đồng', value: 'CONTRACT' },
              { label: 'Khiếu nại', value: 'COMPLAINT' },
              { label: 'Ở ghép', value: 'ROOMMATE' },
              { label: 'Liên kết phòng', value: 'ROOM_LINK' },
              { label: 'Hệ thống / Kiểm duyệt', value: 'SYSTEM' },
            ]}
          />

          {unreadCount > 0 && (
            <Button
              variant="outline"
              size="sm"
              loading={isMarkingAll}
              onClick={() => void markAllAsRead()}
              icon={<CheckCheck className="w-4 h-4" />}
              className="h-9"
            >
              Đánh dấu tất cả đã đọc
            </Button>
          )}
        </div>
      </div>

      <div className="rounded-xl bg-stay-card-bg border border-stay-border overflow-hidden">
        {isLoading ? (
          <div className="py-16 flex flex-col items-center justify-center gap-2 text-stay-text-secondary">
            <Loader2 className="w-6 h-6 animate-spin text-stay-primary" />
            <span className="text-sm">Đang tải danh sách thông báo...</span>
          </div>
        ) : notifications.length === 0 ? (
          <div className="py-16 flex flex-col items-center justify-center gap-2 text-stay-text-muted">
            <Inbox className="w-10 h-10" />
            <p className="text-sm">Không có thông báo nào phù hợp</p>
          </div>
        ) : (
          <div className="divide-y divide-stay-border/60">
            {notifications.map((item) => (
              <div
                key={item.id}
                onClick={() => void handleNotificationClick(item)}
                className={`p-4 sm:px-5 flex items-start gap-3.5 hover:bg-stay-bg-app/70 transition-colors cursor-pointer ${
                  !item.isRead ? 'bg-stay-primary-subtle/25' : ''
                }`}
              >
                <div
                  className={`w-9 h-9 rounded-xl shrink-0 flex items-center justify-center border mt-0.5 ${getNotificationIconBg(
                    item.notificationType,
                    item.relatedEntityType
                  )}`}
                >
                  {getNotificationIcon(item.notificationType, item.relatedEntityType)}
                </div>

                <div className="flex-1 min-w-0 space-y-1">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <div className="flex items-center gap-2 min-w-0">
                      <p
                        className={`text-sm ${
                          !item.isRead
                            ? 'font-semibold text-stay-text'
                            : 'font-medium text-stay-text-secondary'
                        }`}
                      >
                        {item.title}
                      </p>
                      {!item.isRead && (
                        <span className="w-2 h-2 rounded-full bg-rose-500 shrink-0" />
                      )}
                    </div>
                    <span className="text-[11px] font-medium px-2 py-0.5 rounded-md bg-stay-bg-app border border-stay-border text-stay-text-secondary shrink-0">
                      {getNotificationTypeLabel(item.notificationType, item.relatedEntityType)}
                    </span>
                  </div>

                  <p className="text-sm text-stay-text-secondary leading-relaxed">
                    {item.content}
                  </p>

                  <div className="flex flex-wrap items-center justify-between gap-2 pt-1">
                    <span className="inline-flex items-center gap-1.5 text-xs text-stay-text-muted">
                      <Clock className="w-3.5 h-3.5" />
                      {formatRelativeTime(item.createdAt)}
                      {item.createdAt
                        ? ` (${new Date(item.createdAt).toLocaleString('vi-VN')})`
                        : ''}
                    </span>

                    <div className="flex items-center gap-3">
                      {!item.isRead && (
                        <button
                          type="button"
                          onClick={(e) => void handleMarkAsReadOnly(e, item)}
                          className="text-xs font-medium text-stay-primary hover:underline cursor-pointer"
                        >
                          Đánh dấu đã đọc
                        </button>
                      )}
                      <span className="inline-flex items-center gap-1 text-xs font-medium text-stay-text-muted">
                        Đi tới chi tiết
                        <ExternalLink className="w-3 h-3" />
                      </span>
                    </div>
                  </div>
                </div>
              </div>
            ))}
          </div>
        )}

        {totalElements > 0 && (
          <div className="px-5 py-3 border-t border-stay-border flex justify-end">
            <Pagination
              current={page + 1}
              pageSize={pageSize}
              total={totalElements}
              showSizeChanger
              pageSizeOptions={['10', '20', '50']}
              showTotal={(total) => `Tổng ${total} thông báo`}
              onChange={(nextPage, nextSize) => {
                if (nextSize && nextSize !== pageSize) {
                  setPageSize(nextSize);
                  setPage(0);
                } else {
                  setPage(nextPage - 1);
                }
              }}
            />
          </div>
        )}
      </div>
    </div>
  );
};

export default NotificationsPage;
