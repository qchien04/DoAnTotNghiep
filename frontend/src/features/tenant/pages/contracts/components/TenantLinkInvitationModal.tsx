import React, { useState } from 'react';
import { Modal, Button, Input } from '@/shared/components';
import { Check } from 'lucide-react';
import { TenantLinkInvitation } from '@/shared/types/tenant';

interface TenantLinkInvitationModalProps {
  open: boolean;
  invitation?: TenantLinkInvitation;
  onCancel: () => void;
  onAccept: () => void;
  onReject: (reason: string) => void;
}

export const TenantLinkInvitationModal: React.FC<TenantLinkInvitationModalProps> = ({
  open,
  invitation,
  onCancel,
  onAccept,
  onReject,
}) => {
  const [rejectMode, setRejectMode] = useState(false);
  const [rejectReason, setRejectReason] = useState('Tôi không phải khách thuê của hồ sơ này');

  const handleConfirmReject = () => {
    onReject(rejectReason);
    setRejectMode(false);
  };

  const landlordInfo = `${invitation?.landlordName || 'Chủ trọ'}${invitation?.landlordPhone ? ` - SĐT: ${invitation.landlordPhone}` : ''}`;
  const tenantInfo = `${invitation?.tenantName || 'Khách thuê'}${invitation?.tenantPhone ? ` - SĐT: ${invitation.tenantPhone}` : ''}`;
  const inviteDateText = invitation?.inviteDate
    ? new Date(invitation.inviteDate).toLocaleDateString('vi-VN')
    : '—';

  return (
    <Modal
      open={open}
      onCancel={() => {
        setRejectMode(false);
        onCancel();
      }}
      footer={null}
      width={680}
      title={<span className="text-base font-bold text-stay-text">Lời mời liên kết tài khoản khách thuê</span>}
    >
      <div className="space-y-4 pt-2">
        {!rejectMode ? (
          <>
            <p className="text-stay-text-secondary">
              Chủ trọ gửi đề nghị liên kết tài khoản hệ thống của bạn với hồ sơ khách thuê dưới đây:
            </p>

            <div className="border border-stay-border rounded-xl overflow-hidden shadow-2xs">
              <table className="w-full text-left border-collapse">
                <thead>
                  <tr className="bg-stay-bg-app border-b border-stay-border text-stay-text font-bold">
                    <th className="p-3 w-1/3">Mục thông tin</th>
                    <th className="p-3 w-2/3">Chi tiết</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-stay-border">
                  <tr>
                    <td className="p-3 font-semibold text-stay-text">Chủ nhà trọ</td>
                    <td className="p-3 text-stay-text">{landlordInfo}</td>
                  </tr>
                  <tr>
                    <td className="p-3 font-semibold text-stay-text">Hồ sơ khách thuê</td>
                    <td className="p-3 text-stay-text">{tenantInfo}</td>
                  </tr>
                  <tr>
                    <td className="p-3 font-semibold text-stay-text">Ngày gửi lời mời</td>
                    <td className="p-3 text-stay-text">{inviteDateText}</td>
                  </tr>
                </tbody>
              </table>
            </div>

            <div className="flex items-center justify-between pt-3 border-t border-stay-border">
              <Button
                variant="outline"
                size="md"
                className="text-red-600 hover:bg-red-50 border-red-200"
                onClick={() => setRejectMode(true)}
              >
                Từ chối liên kết
              </Button>

              <div className="flex items-center gap-2">
                <Button variant="outline" size="md" onClick={onCancel}>
                  Để sau
                </Button>
                <Button
                  variant="primary"
                  size="md"
                  icon={<Check className="w-4 h-4" />}
                  onClick={onAccept}
                >
                  Chấp nhận liên kết
                </Button>
              </div>
            </div>
          </>
        ) : (
          <div className="space-y-4">
            <div>
              <label className="text-slate-500 block mb-1">
                Lý do từ chối lời mời liên kết:
              </label>
              <Input.TextArea
                rows={3}
                value={rejectReason}
                onChange={(e) => setRejectReason(e.target.value)}
              />
            </div>

            <div className="flex items-center justify-end gap-2 pt-2 border-t border-stay-border">
              <Button variant="outline" size="sm" onClick={() => setRejectMode(false)}>
                Quay lại
              </Button>
              <Button
                variant="primary"
                size="sm"
                className="bg-red-600 hover:bg-red-700 text-white"
                onClick={handleConfirmReject}
              >
                Xác nhận từ chối
              </Button>
            </div>
          </div>
        )}
      </div>
    </Modal>
  );
};
