import React, { useEffect, useState } from 'react';
import { Check, HelpCircle, Search } from 'lucide-react';
import { Tooltip } from 'antd';
import { Input, Modal, UserAvatar } from '@/shared/components';
import { useSearchLinkableUsers } from '@/shared/hooks';
import { LinkableUser, Tenant } from '@/shared/types/landlord';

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
  const [keyword, setKeyword] = useState('');
  const [debouncedKeyword, setDebouncedKeyword] = useState('');
  const [selectedUser, setSelectedUser] = useState<LinkableUser | null>(null);

  useEffect(() => {
    if (open) {
      const initial = tenant?.phone ?? '';
      setKeyword(initial);
      setDebouncedKeyword(initial);
      setSelectedUser(null);
    }
  }, [open, tenant?.id, tenant?.phone]);

  useEffect(() => {
    const timer = setTimeout(() => {
      setDebouncedKeyword(keyword);
    }, 250);
    return () => clearTimeout(timer);
  }, [keyword]);

  const { users, isLoading } = useSearchLinkableUsers(debouncedKeyword, open);
  const hasKeyword = debouncedKeyword.trim().length > 0;

  const handleKeywordChange = (value: string) => {
    setKeyword(value);
    setSelectedUser(null);
  };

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

        <Input
          prefix={<Search className="w-4 h-4 text-stay-text-muted" />}
          value={keyword}
          onChange={(e) => handleKeywordChange(e.target.value)}
          placeholder="Tìm theo tên, số điện thoại hoặc email..."
          allowClear
          className="h-10"
        />

        {hasKeyword ? (
          <div className="border border-stay-border rounded-lg divide-y divide-stay-border bg-stay-card-bg max-h-64 overflow-y-auto">
            {isLoading ? (
              <div className="px-3 py-4 text-center text-sm text-stay-text-muted">
                Đang tìm kiếm...
              </div>
            ) : users.length === 0 ? (
              <div className="px-3 py-4 text-center text-sm text-stay-text-muted">
                Không tìm thấy tài khoản phù hợp
              </div>
            ) : (
              users.map((user) => {
                const isSelected = String(selectedUser?.id) === String(user.id);
                const subText = [user.phone, user.email].filter(Boolean).join(' • ') || user.username;
                return (
                  <button
                    key={user.id}
                    type="button"
                    onClick={() => setSelectedUser(user)}
                    className={`w-full flex items-center gap-3 px-3 py-2.5 text-left transition-colors ${
                      isSelected ? 'bg-stay-primary-subtle' : 'hover:bg-stay-bg-app'
                    }`}
                  >
                    <UserAvatar name={user.fullName} avatarUrl={user.avatarUrl} size="sm" />
                    <div className="min-w-0 flex-1">
                      <div className="text-sm font-medium text-stay-text truncate">
                        {user.fullName}
                      </div>
                      <div className="text-xs text-stay-text-secondary truncate">
                        {subText}
                      </div>
                    </div>
                    {isSelected && <Check className="w-4 h-4 text-stay-primary shrink-0" />}
                  </button>
                );
              })
            )}
          </div>
        ) : (
          <p className="text-xs text-stay-text-muted">
            Nhập tên, số điện thoại hoặc email để hiện danh sách tài khoản khớp.
          </p>
        )}
      </div>
    </Modal>
  );
};
