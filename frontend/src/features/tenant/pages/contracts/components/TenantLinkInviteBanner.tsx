import React from 'react';
import { Button } from '@/shared/components';
import { Mail } from 'lucide-react';
import { TenantLinkInvitation } from '@/shared/types/tenant';

interface TenantLinkInviteBannerProps {
  invitation?: TenantLinkInvitation;
  onOpenInviteModal: () => void;
}

export const TenantLinkInviteBanner: React.FC<TenantLinkInviteBannerProps> = ({
  invitation,
  onOpenInviteModal,
}) => {
  const landlord = invitation?.landlordName || 'Chủ trọ';
  const tenantInfo = invitation?.tenantName ? ` (${invitation.tenantName})` : '';

  return (
    <div className="p-4 rounded-xl bg-stay-primary/5 border border-stay-primary/20 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
      <div className="flex items-start gap-3">
        <div className="p-2 rounded-lg bg-stay-primary text-white shrink-0 mt-0.5">
          <Mail className="w-4 h-4" />
        </div>
        <div>
          <p className="font-bold text-sm text-stay-text">
            Chủ nhà {landlord} vừa gửi lời mời liên kết tài khoản khách thuê{tenantInfo}!
          </p>
          <p className="text-stay-text-secondary mt-0.5">
            Xác nhận liên kết để theo dõi hợp đồng, nhận thông báo đóng tiền và thanh toán hóa đơn.
          </p>
        </div>
      </div>

      <div className="flex items-center gap-2 shrink-0">
        <Button variant="primary" size="sm" onClick={onOpenInviteModal}>
          Xem chi tiết lời mời
        </Button>
      </div>
    </div>
  );
};
