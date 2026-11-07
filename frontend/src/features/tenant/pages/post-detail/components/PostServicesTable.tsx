import React from 'react';
import { PostServiceItem } from '@/shared/types/tenant';

interface PostServicesTableProps {
  services?: PostServiceItem[];
  embedded?: boolean;
}

export const PostServicesTable: React.FC<PostServicesTableProps> = ({ services, embedded = false }) => {
  if (!services || services.length === 0) return null;

  return (
    <div className={embedded ? 'space-y-2 pt-3 border-t border-stay-border-subtle' : 'p-5 sm:p-6 rounded-2xl bg-stay-card-bg border border-stay-border shadow-xs space-y-3'}>
      <h3 className="text-sm font-bold text-stay-text m-0">Chi phí dịch vụ</h3>
      <div className="grid grid-cols-1 sm:grid-cols-2 gap-x-6 gap-y-1.5 text-sm">
        {services.map((srv, idx) => (
          <div key={idx} className="flex items-center justify-between py-1 border-b border-stay-border-subtle">
            <span className="text-stay-text-secondary">{srv.name}</span>
            <span className="font-semibold text-stay-text">
              {Number(srv.unitPrice || 0).toLocaleString()} đ/{srv.unit || 'tháng'}
            </span>
          </div>
        ))}
      </div>
    </div>
  );
};

