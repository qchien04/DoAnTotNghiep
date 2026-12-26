import React, { useEffect, useRef, useState } from 'react';
import { Segmented, Spin } from 'antd';
import { UserCheck, UserPlus, X } from 'lucide-react';
import { Modal, Form, Input, Select, UserAvatar } from '@/shared/components';
import { useTenantDetail } from '@/shared/hooks';
import { CreateTenantDto, LinkableUser, Tenant } from '@/shared/types/landlord';
import { LinkableUserPicker } from './LinkableUserPicker';

type CreateTenantMode = 'manual' | 'link';

interface TenantFormModalProps {
  open: boolean;
  editingTenant: Tenant | null;
  confirmLoading: boolean;
  initialLinkUser?: LinkableUser | null;
  initialGender?: string;
  onCancel: () => void;
  onSubmit: (values: CreateTenantDto) => Promise<void>;
}

export const TenantFormModal: React.FC<TenantFormModalProps> = ({
  open,
  editingTenant,
  confirmLoading,
  initialLinkUser = null,
  initialGender,
  onCancel,
  onSubmit,
}) => {
  const [form] = Form.useForm();
  const syncedDetailRef = useRef(false);
  const [createMode, setCreateMode] = useState<CreateTenantMode>('manual');
  const [selectedUser, setSelectedUser] = useState<LinkableUser | null>(null);
  const [linkUserError, setLinkUserError] = useState<string | null>(null);
  const { tenant: detailedTenant, isLoading: isFetchingDetail } = useTenantDetail(
    open && editingTenant?.id ? editingTenant.id : undefined
  );
  const activeTenant = editingTenant ? (detailedTenant || editingTenant) : null;

  const toFormValues = (tenant: Tenant) => ({
    fullName: tenant.fullName,
    phone: tenant.phone,
    idCardNumber: tenant.idCardNumber,
    hometown: tenant.hometown,
    gender: tenant.gender || 'MALE',
    dateOfBirth: tenant.dateOfBirth,
  });

  useEffect(() => {
    if (!open) {
      syncedDetailRef.current = false;
      return;
    }
    form.resetFields();
    syncedDetailRef.current = false;
    setLinkUserError(null);
    if (editingTenant) {
      setCreateMode('manual');
      setSelectedUser(null);
      form.setFieldsValue(toFormValues(editingTenant));
    } else if (initialLinkUser) {
      setCreateMode('link');
      setSelectedUser(initialLinkUser);
      form.setFieldsValue({
        fullName: initialLinkUser.fullName,
        gender: initialGender || 'MALE',
        hometown: 'Hà Nội',
      });
    } else {
      setCreateMode('manual');
      setSelectedUser(null);
      form.setFieldsValue({
        gender: 'MALE',
        hometown: 'Hà Nội',
      });
    }
  }, [open, editingTenant, initialLinkUser, initialGender, form]);

  useEffect(() => {
    if (open && editingTenant && detailedTenant && !syncedDetailRef.current) {
      syncedDetailRef.current = true;
      form.setFieldsValue(toFormValues(detailedTenant));
    }
  }, [open, editingTenant, detailedTenant, form]);

  const handleModeChange = (mode: CreateTenantMode) => {
    setCreateMode(mode);
    setLinkUserError(null);
    if (mode === 'manual') {
      setSelectedUser(null);
    }
  };

  const handleSelectLinkUser = (user: LinkableUser | null) => {
    setSelectedUser(user);
    setLinkUserError(null);
    if (user) {
      form.setFieldsValue({
        fullName: user.fullName,
      });
    }
  };

  const handleFinish = async () => {
    try {
      if (!editingTenant && createMode === 'link' && !selectedUser) {
        setLinkUserError('Vui lòng chọn tài khoản hệ thống muốn liên kết');
        await form.validateFields();
        return;
      }
      const values = await form.validateFields();
      const payload: CreateTenantDto = {
        ...(values as CreateTenantDto),
        ...(!editingTenant && createMode === 'link' && selectedUser
          ? { linkUserId: selectedUser.id }
          : {}),
      };
      await onSubmit(payload);
    } catch {
      // Form validation error is shown inline, mutation error is handled in mutation hook
    }
  };

  return (
    <Modal
      title={activeTenant ? `Cập nhật khách thuê: ${activeTenant.fullName}` : 'Thêm khách thuê'}
      open={open}
      onOk={handleFinish}
      onCancel={onCancel}
      confirmLoading={confirmLoading}
      okText={
        activeTenant
          ? 'Lưu cập nhật'
          : createMode === 'link'
            ? 'Lưu & gửi lời mời'
            : 'Lưu khách thuê'
      }
      cancelText="Hủy"
      width={720}
    >
      <Spin spinning={!!editingTenant && isFetchingDetail}>
      <Form form={form} layout="vertical" className="mt-4 space-y-4">
        {!editingTenant && (
          <div className="space-y-3 rounded-xl border border-stay-border bg-stay-bg-app p-3.5">
            <Segmented
              block
              value={createMode}
              onChange={(val) => handleModeChange(val as CreateTenantMode)}
              options={[
                {
                  value: 'manual',
                  label: (
                    <span className="inline-flex items-center gap-1.5 py-0.5 text-sm font-medium">
                      <UserPlus className="w-4 h-4" />
                      Khách thuê thường
                    </span>
                  ),
                },
                {
                  value: 'link',
                  label: (
                    <span className="inline-flex items-center gap-1.5 py-0.5 text-sm font-medium">
                      <UserCheck className="w-4 h-4" />
                      Liên kết tài khoản hệ thống
                    </span>
                  ),
                },
              ]}
            />

            {createMode === 'link' && (
              <div className="space-y-2 pt-1">
                {selectedUser ? (
                  <div className="flex items-center justify-between gap-3 rounded-lg border border-stay-primary/25 bg-stay-primary-subtle px-3 py-2.5">
                    <div className="flex items-center gap-3 min-w-0">
                      <UserAvatar name={selectedUser.fullName} avatarUrl={selectedUser.avatarUrl} size="sm" />
                      <div className="min-w-0">
                        <div className="text-sm font-semibold text-stay-text truncate">
                          {selectedUser.fullName}
                        </div>
                        <div className="text-xs text-stay-text-secondary truncate">
                          {selectedUser.email || selectedUser.username}
                        </div>
                      </div>
                    </div>
                    <button
                      type="button"
                      onClick={() => handleSelectLinkUser(null)}
                      className="inline-flex items-center gap-1 rounded-md px-2 py-1 text-xs font-medium text-stay-text-secondary hover:bg-stay-card-bg hover:text-stay-text transition-colors shrink-0"
                    >
                      <X className="w-3.5 h-3.5" />
                      Đổi tài khoản
                    </button>
                  </div>
                ) : (
                  <LinkableUserPicker
                    open={open && createMode === 'link'}
                    selectedUser={selectedUser}
                    onSelectUser={handleSelectLinkUser}
                    emptyHint="Tìm tài khoản người thuê để tự điền họ tên và gửi lời mời liên kết ngay khi lưu."
                  />
                )}

                {linkUserError ? (
                  <p className="text-xs text-red-500">{linkUserError}</p>
                ) : (
                  <p className="text-xs text-stay-text-muted">
                    Sau khi lưu, hệ thống sẽ gửi lời mời để người thuê xác nhận liên kết với hồ sơ này.
                  </p>
                )}
              </div>
            )}
          </div>
        )}

        <div className="space-y-4">
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <Form.Item
              label={<span className="text-stay-text font-medium">Họ và tên khách thuê</span>}
              name="fullName"
              rules={[{ required: true, message: 'Nhập họ và tên' }]}
              className="mb-0"
            >
              <Input placeholder="Ví dụ: Lê Văn Cường..." className="h-10" />
            </Form.Item>

            <Form.Item
              label={<span className="text-stay-text font-medium">Số điện thoại liên lạc</span>}
              name="phone"
              rules={[{ required: true, message: 'Nhập số điện thoại' }]}
              className="mb-0"
            >
              <Input placeholder="Ví dụ: 0905111222..." className="h-10" />
            </Form.Item>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <Form.Item
              label={<span className="text-stay-text font-medium">Số định danh CCCD / CMND</span>}
              name="idCardNumber"
              rules={[{ required: true, message: 'Nhập số CCCD' }]}
              className="mb-0"
            >
              <Input placeholder="Ví dụ: 001200009999..." className="h-10" />
            </Form.Item>

            <Form.Item
              label={<span className="text-stay-text font-medium">Quê quán / Nơi thường trú</span>}
              name="hometown"
              className="mb-0"
            >
              <Input placeholder="Ví dụ: Hà Nội, Hải Phòng..." className="h-10" />
            </Form.Item>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <Form.Item
              label={<span className="text-stay-text font-medium">Giới tính</span>}
              name="gender"
              className="mb-0"
            >
              <Select
                className="w-full h-10"
                options={[
                  { label: 'Nam', value: 'MALE' },
                  { label: 'Nữ', value: 'FEMALE' },
                  { label: 'Khác', value: 'OTHER' },
                ]}
              />
            </Form.Item>

            <Form.Item
              label={<span className="text-stay-text font-medium">Ngày sinh</span>}
              name="dateOfBirth"
              className="mb-0"
            >
              <Input type="date" className="h-10" />
            </Form.Item>
          </div>
        </div>
      </Form>
      </Spin>
    </Modal >
  );
};
