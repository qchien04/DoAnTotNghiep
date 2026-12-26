import React from 'react';

export type StatusType = 'invoice' | 'contract' | 'room' | 'complaint' | 'link';

interface StatusBadgeProps {
  status?: string | null;
  type?: StatusType;
  label?: string;
  size?: 'sm' | 'md' | 'lg';
  className?: string;
}

const SUCCESS_BADGE =
  'bg-stay-secondary-subtle text-stay-secondary border-stay-secondary/25';
const PRIMARY_BADGE =
  'bg-stay-primary-subtle text-stay-primary border-stay-primary/25';
const DANGER_BADGE =
  'bg-rose-500/10 text-rose-600 border-rose-500/25 dark:text-rose-400';
const NEUTRAL_BADGE =
  'bg-stay-bg-app text-stay-text-secondary border-stay-border';

const STATUS_CONFIG: Record<string, { label: string; className: string }> = {
  // Invoice statuses
  PAID: { label: 'Đã thanh toán', className: SUCCESS_BADGE },
  UNPAID: { label: 'Chờ thanh toán', className: PRIMARY_BADGE },
  PARTIALLY_PAID: { label: 'Thanh toán 1 phần', className: PRIMARY_BADGE },
  OVERDUE: { label: 'Quá hạn', className: DANGER_BADGE },
  PENDING_REFUND: { label: 'Chờ hoàn cọc', className: PRIMARY_BADGE },
  REFUND: { label: 'Đã hoàn cọc', className: SUCCESS_BADGE },
  CANCELLED: { label: 'Đã hủy', className: NEUTRAL_BADGE },
  DRAFT: { label: 'Bản nháp', className: NEUTRAL_BADGE },

  // Contract statuses
  ACTIVE: { label: 'Đang hiệu lực', className: SUCCESS_BADGE },
  SUPERSEDED: { label: 'Đã thay thế', className: NEUTRAL_BADGE },
  TERMINATED: { label: 'Đã thanh lý', className: NEUTRAL_BADGE },
  EXPIRED: { label: 'Hết hạn', className: NEUTRAL_BADGE },

  // Room statuses
  AVAILABLE: { label: 'Còn trống', className: SUCCESS_BADGE },
  OCCUPIED: { label: 'Đang thuê', className: PRIMARY_BADGE },
  STOPPED: { label: 'Ngừng sử dụng', className: NEUTRAL_BADGE },

  // Complaint statuses
  PENDING: { label: 'Chờ xử lý', className: PRIMARY_BADGE },
  PROCESSING: { label: 'Đang xử lý', className: PRIMARY_BADGE },
  RESOLVED: { label: 'Đã xử lý', className: SUCCESS_BADGE },
  REJECTED: { label: 'Từ chối', className: DANGER_BADGE },

  // Link statuses
  LINKED: { label: 'Đã liên kết', className: SUCCESS_BADGE },
  NOT_LINKED: { label: 'Chưa liên kết', className: NEUTRAL_BADGE },

  // Roommate Post statuses
  OPEN: { label: 'Đang tìm', className: SUCCESS_BADGE },
  COMPLETED: { label: 'Hoàn thành', className: PRIMARY_BADGE },
  CLOSED: { label: 'Đã đóng', className: NEUTRAL_BADGE },

  // Roommate application statuses
  APPROVED: { label: 'Đã duyệt', className: SUCCESS_BADGE },

  // User / Admin statuses
  LOCKED: { label: 'Đã khóa', className: DANGER_BADGE },
  BANNED: { label: 'Đã khóa', className: DANGER_BADGE },
  PROCESSED: { label: 'Đã xử lý', className: SUCCESS_BADGE },
};

export const StatusBadge: React.FC<StatusBadgeProps> = ({
  status,
  type: _type,
  label,
  size = 'md',
  className = '',
}) => {
  if (!status) {
    return <span className="text-stay-text-muted">—</span>;
  }

  const normalized = status.toUpperCase();
  const config = STATUS_CONFIG[normalized];

  const displayText = label || config?.label || status;
  const styleClasses = config?.className || NEUTRAL_BADGE;

  const sizeClasses =
    size === 'lg'
      ? 'px-3 py-1 text-xs font-semibold'
      : size === 'sm'
        ? 'px-2 py-0.5 text-xs font-medium'
        : 'px-2.5 py-0.5 text-xs font-medium';

  return (
    <span
      className={`inline-flex items-center rounded-full border ${sizeClasses} ${styleClasses} ${className}`}
    >
      {displayText}
    </span>
  );
};

export default StatusBadge;
