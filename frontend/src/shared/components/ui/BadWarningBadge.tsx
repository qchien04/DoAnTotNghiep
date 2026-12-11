import React from 'react';
import { AlertTriangle } from 'lucide-react';
import { Tooltip } from 'antd';

interface BadWarningBadgeProps {
  hasWarning?: boolean | null;
  warningCount?: number | null;
  warningNote?: string | null;
  variant?: 'badge' | 'banner';
  className?: string;
}

export const BadWarningBadge: React.FC<BadWarningBadgeProps> = ({
  hasWarning,
  warningCount,
  warningNote,
  variant = 'badge',
  className = '',
}) => {
  if (!hasWarning) {
    return null;
  }

  const count = warningCount && warningCount > 0 ? warningCount : 1;
  const tooltipText = warningNote
    ? `Tài khoản có ${count} tố cáo vi phạm đã được Admin xác minh: ${warningNote}`
    : `Tài khoản đã bị Admin duyệt cảnh báo xấu (${count} lần)`;

  if (variant === 'banner') {
    return (
      <div
        className={`flex items-start gap-3 p-3.5 rounded-xl bg-rose-500/10 border border-rose-500/30 text-rose-700 dark:text-rose-300 ${className}`}
      >
        <AlertTriangle className="w-5 h-5 text-rose-600 dark:text-rose-400 shrink-0 mt-0.5" />
        <div className="min-w-0 space-y-0.5">
          <p className="text-xs sm:text-sm font-bold text-rose-700 dark:text-rose-300 m-0">
            Cảnh báo xấu ({count} lần vi phạm đã xác minh)
          </p>
          <p className="text-xs text-rose-600/90 dark:text-rose-300/90 leading-relaxed m-0">
            {warningNote || 'Tài khoản này đã bị tố cáo và được Quản trị viên xác nhận vi phạm. Vui lòng thận trọng khi giao dịch.'}
          </p>
        </div>
      </div>
    );
  }

  return (
    <Tooltip title={tooltipText}>
      <span
        className={`inline-flex items-center gap-1 px-2 py-0.5 rounded-full text-[11px] font-semibold bg-rose-500/15 text-rose-700 dark:text-rose-300 border border-rose-500/30 shrink-0 ${className}`}
      >
        <AlertTriangle className="w-3 h-3 text-rose-600 dark:text-rose-400 shrink-0" />
        <span>Cảnh báo xấu{count > 1 ? ` (${count})` : ''}</span>
      </span>
    </Tooltip>
  );
};

export default BadWarningBadge;
