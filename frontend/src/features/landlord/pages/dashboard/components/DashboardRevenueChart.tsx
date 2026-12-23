import React from 'react';

import { LandlordDashboardData, RevenueTrendItem } from '@/shared/types/landlord';

interface DashboardRevenueChartProps {
  revenueTrend: LandlordDashboardData['revenueTrend'];
}

export const DashboardRevenueChart: React.FC<DashboardRevenueChartProps> = ({ revenueTrend }) => {
  const items = revenueTrend || [];
  const maxVal = Math.max(1, ...items.map((item) => Number(item.revenue) || 0));

  return (
    <div className="p-5 rounded-lg bg-stay-card-bg border border-stay-border">
      <div className="flex items-center justify-between mb-6">
        <h2 className="text-sm font-semibold text-stay-text">
          Doanh thu 6 tháng gần nhất
        </h2>
        <span className="text-xs text-stay-text-secondary">Đơn vị: triệu VNĐ</span>
      </div>

      <div className="h-56 flex items-end justify-between gap-4 sm:gap-6 pt-4 px-2 sm:px-4 border-b border-stay-border-subtle">
        {items.map((item: RevenueTrendItem) => {
          const rev = Number(item.revenue) || 0;
          const heightPercent = rev > 0 ? Math.max(8, Math.round((rev / maxVal) * 100)) : 2;
          const millions = (rev / 1000000).toFixed(1);
          return (
            <div key={item.month} className="flex-1 h-full flex flex-col items-center justify-end gap-1.5 group">
              <span className="text-xs font-medium text-stay-text-secondary tabular-nums">
                {millions}M
              </span>
              <div className="flex-1 w-full flex items-end justify-center min-h-0">
                <div
                  style={{ height: `${heightPercent}%` }}
                  className={`w-full max-w-[42px] rounded-t transition-all cursor-pointer ${
                    rev > 0
                      ? 'bg-stay-primary/85 group-hover:bg-stay-primary'
                      : 'bg-stay-border'
                  }`}
                  title={`${item.month}: ${rev.toLocaleString('vi-VN')} đ`}
                />
              </div>
              <span className="text-xs text-stay-text pb-1">{item.month}</span>
            </div>
          );
        })}
      </div>
    </div>
  );
};
