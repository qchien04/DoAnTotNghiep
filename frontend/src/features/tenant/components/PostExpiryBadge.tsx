import React from 'react';
import { Button, Popconfirm, Tooltip } from 'antd';
import { Clock, RotateCw, AlertTriangle, CheckCircle2 } from 'lucide-react';
import { useRenewRoommatePost } from '@/shared/hooks/tenant/useRoommatePosts';

interface PostExpiryBadgeProps {
  expiresAt?: string;
  postId: string | number;
  isAuthor?: boolean;
  showRenewButton?: boolean;
  className?: string;
}

export const PostExpiryBadge: React.FC<PostExpiryBadgeProps> = ({
  expiresAt,
  postId,
  isAuthor = false,
  showRenewButton = true,
  className = '',
}) => {
  const { renewPost, isRenewing } = useRenewRoommatePost();

  if (!expiresAt) {
    return null;
  }

  const expiryTime = new Date(expiresAt).getTime();
  const now = Date.now();
  const diffHours = Math.floor((expiryTime - now) / (1000 * 60 * 60));
  const diffDays = Math.ceil(diffHours / 24);
  const isExpired = expiryTime <= now;
  const isExpiringSoon = !isExpired && diffDays <= 5;

  const handleRenew = async () => {
    try {
      await renewPost(postId);
    } catch {
      // Handled in mutation onError
    }
  };

  // Màu sắc theo trạng thái
  let badgeStyle = 'bg-stay-bg-app text-stay-text-secondary border-stay-border';
  let icon = <Clock size={13} className="text-stay-text-muted" />;
  let labelText = `Còn ${diffDays} ngày`;

  if (isExpired) {
    badgeStyle = 'bg-rose-50 text-rose-600 border-rose-200 dark:bg-rose-950/40 dark:text-rose-400 dark:border-rose-900/60';
    icon = <AlertTriangle size={13} className="text-rose-500" />;
    labelText = 'Đã hết hạn';
  } else if (isExpiringSoon) {
    badgeStyle = 'bg-amber-50 text-amber-700 border-amber-200 dark:bg-amber-950/40 dark:text-amber-400 dark:border-amber-900/60';
    icon = <AlertTriangle size={13} className="text-amber-500" />;
    labelText = diffHours < 24 ? `Hết hạn sau ${diffHours} giờ` : `Còn ${diffDays} ngày`;
  } else {
    badgeStyle = 'bg-emerald-50 text-emerald-700 border-emerald-200 dark:bg-emerald-950/40 dark:text-emerald-400 dark:border-emerald-900/60';
    icon = <CheckCircle2 size={13} className="text-emerald-500" />;
    labelText = `Còn ${diffDays} ngày`;
  }

  return (
    <div className={`inline-flex items-center gap-1.5 ${className}`}>
      <Tooltip title={`Thời hạn hiển thị đến: ${new Date(expiresAt).toLocaleDateString('vi-VN')} ${new Date(expiresAt).toLocaleTimeString('vi-VN', { hour: '2-digit', minute: '2-digit' })}`}>
        <div
          className={`inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-xs font-medium border shadow-2xs ${badgeStyle}`}
        >
          {icon}
          <span>{labelText}</span>
        </div>
      </Tooltip>

      {isAuthor && showRenewButton && (
        <Popconfirm
          title="Gia hạn tin đăng tìm bạn"
          description="Đặt lại thời hạn hiển thị tối đa 30 ngày kể từ hôm nay và kích hoạt lại tin đăng nếu đã hết hạn?"
          okText="Gia hạn ngay"
          cancelText="Hủy"
          okButtonProps={{ loading: isRenewing, className: 'bg-stay-primary! text-white!' }}
          onConfirm={handleRenew}
        >
          <Button
            size="small"
            type="text"
            icon={<RotateCw size={13} className={isRenewing ? 'animate-spin' : ''} />}
            loading={isRenewing}
            className="text-xs font-medium text-stay-primary hover:text-stay-primary-hover hover:bg-stay-primary-subtle rounded-md h-7 px-2"
          >
            Gia hạn
          </Button>
        </Popconfirm>
      )}
    </div>
  );
};
