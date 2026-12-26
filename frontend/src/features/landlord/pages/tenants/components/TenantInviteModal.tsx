import React, { useEffect, useState } from 'react';
import { HelpCircle } from 'lucide-react';
import { Tooltip } from 'antd';
import { Modal } from '@/shared/components';
import { LinkableUser, Tenant } from '@/shared/types/landlord';
import { LinkableUserPicker } from './LinkableUserPicker';

interface TenantInviteModalProps {
  open: boolean;
  tenant: Tenant | null;
  confirmLoading: boolean;
  onCancel: () => void;
  onSubmit: (user: LinkableUser) => Promise<void>;
}

export const TenantInviteModal: React.FC<TenantInviteModalProps> = ({
  open,
  tenant,
  confirmLoading,
  onCancel,
  onSubmit,
}) => {
  const [selectedUser, setSelectedUser] = useState<LinkableUser | null>(null);

  useEffect(() => {
    if (open) {
      setSelectedUser(null);
    }
  }, [open, tenant?.id]);

  const handleOk = async () => {
    if (!selectedUser) return;
    await onSubmit(selectedUser);
  };

  return (
    <Modal
      title={
        <div className="flex items-center gap-1.5">
          <span>Mời liên kết tài khoản</span>
          <Tooltip title="Sau khi khách thuê xác nhận, tài khoản sẽ được kết nối để xem hợp đồng và hóa đơn">
            <HelpCircle className="w-3.5 h-3.5 text-stay-text-muted hover:text-stay-primary cursor-pointer inline" />
          </Tooltip>
        </div>
      }
      open={open}
      onOk={handleOk}
      onCancel={onCancel}
      confirmLoading={confirmLoading}
      okButtonProps={{ disabled: !selectedUser }}
      okText="Gửi lời mời"
      cancelText="Hủy"
      width={520}
    >
      <div className="py-2 space-y-3">
        <p className="text-sm text-stay-text-secondary">
          Chọn tài khoản của khách thuê <strong className="text-stay-text">{tenant?.fullName}</strong>:
        </p>

        <LinkableUserPicker
          open={open}
          selectedUser={selectedUser}
          onSelectUser={setSelectedUser}
        />
      </div>
    </Modal>
  );
};
