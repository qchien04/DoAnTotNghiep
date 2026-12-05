import {
  DisputeReportStatus,
  DisputeReportType,
  ReportEnforceAction,
} from '@/shared/types/admin';

export const REPORT_VIOLATION_META: Record<
  DisputeReportType,
  { label: string; tag: 'rented' | 'pending' }
> = {
  DEPOSIT_FRAUD: { label: 'Lừa đảo tiền cọc', tag: 'rented' },
  FAKE_INFO: { label: 'Thông tin sai thực tế', tag: 'rented' },
  HARASSMENT: { label: 'Xúc phạm / Đe dọa', tag: 'rented' },
  OTHER: { label: 'Lý do khác', tag: 'pending' },
};

export const REPORT_STATUS_LABELS: Record<DisputeReportStatus, string> = {
  PENDING: 'Chờ xử lý',
  RESOLVED: 'Đã xử lý',
  REJECTED: 'Đã bác bỏ',
};

export const REPORT_ACTION_LABELS: Record<ReportEnforceAction, string> = {
  DISMISS: 'Bác bỏ đơn báo xấu',
  WARN_USER: 'Gửi cảnh cáo tới chủ trọ',
  HIDE_ROOM: 'Ẩn phòng liên quan khỏi sàn',
  BAN_USER: 'Khóa tài khoản chủ trọ & ẩn toàn bộ phòng',
};

export const formatReportDateTime = (iso?: string | null): string => {
  if (!iso) return '—';
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return iso;
  return d.toLocaleString('vi-VN', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  });
};
