import React, { useState } from 'react';
import { Modal, Form, Select, Alert } from '@/shared/components';
import { Tenant } from '@/shared/types/landlord';
import { useContracts } from '@/shared/hooks';
import { Home, Users, AlertCircle, FileText } from 'lucide-react';

interface AssignContractModalProps {
  open: boolean;
  tenant: Tenant | null;
  confirmLoading: boolean;
  onCancel: () => void;
  onSubmit: (contractId: number | string) => Promise<void>;
}

export const AssignContractModal: React.FC<AssignContractModalProps> = ({
  open,
  tenant,
  confirmLoading,
  onCancel,
  onSubmit,
}) => {
  const [form] = Form.useForm();
  const [selectedContractId, setSelectedContractId] = useState<number | string | null>(null);

  // Lấy toàn bộ danh sách hợp đồng đang hiệu lực của chủ trọ
  const { pageInfo: contractsPageInfo, isLoading: isContractsLoading } = useContracts({
    status: 'ACTIVE',
    size: 100,
  });

  const activeContracts = contractsPageInfo?.items ?? [];

  // Lọc ra các hợp đồng mà khách thuê này chưa tham gia
  const existingActiveContractIds = new Set(
    (tenant?.contracts || [])
      .filter((c) => c.status === 'ACTIVE')
      .map((c) => String(c.contractId))
  );

  const availableContracts = activeContracts.filter(
    (c) => !existingActiveContractIds.has(String(c.id))
  );

  const selectedContract = activeContracts.find(
    (c) => String(c.id) === String(selectedContractId)
  );

  const handleFinish = async () => {
    try {
      const values = await form.validateFields();
      await onSubmit(values.contractId);
      form.resetFields();
      setSelectedContractId(null);
    } catch {
      // Form validation / mutation errors are handled in form/hook
    }
  };

  const handleClose = () => {
    form.resetFields();
    setSelectedContractId(null);
    onCancel();
  };

  if (!tenant) return null;

  return (
    <Modal
      title={
        <div className="flex items-center gap-2 text-stay-text font-bold text-base">
          <FileText className="w-5 h-5 text-stay-primary" />
          <span>Thêm thành viên vào hợp đồng phòng</span>
        </div>
      }
      open={open}
      onOk={handleFinish}
      onCancel={handleClose}
      confirmLoading={confirmLoading}
      okText="Xác nhận thêm"
      cancelText="Hủy"
      width={560}
      destroyOnClose
    >
      <div className="space-y-4 pt-2">
        {/* Thông tin tóm tắt khách thuê */}
        <div className="bg-stay-bg-app border border-stay-border rounded-xl p-3.5 space-y-2">
          <div className="text-xs font-semibold text-stay-text-secondary uppercase tracking-wider">
            Thông tin khách thuê
          </div>
          <div className="grid grid-cols-2 gap-2 text-[13px]">
            <div>
              <span className="text-stay-text-secondary">Họ và tên: </span>
              <span className="font-semibold text-stay-text">{tenant.fullName}</span>
            </div>
            <div>
              <span className="text-stay-text-secondary">Số điện thoại: </span>
              <span className="font-medium text-stay-text">{tenant.phone || '—'}</span>
            </div>
            <div>
              <span className="text-stay-text-secondary">CCCD / CMND: </span>
              <span className="font-medium text-stay-text">{tenant.idCardNumber || '—'}</span>
            </div>
            <div>
              <span className="text-stay-text-secondary">Quê quán: </span>
              <span className="text-stay-text">{tenant.hometown || '—'}</span>
            </div>
          </div>
        </div>

        {availableContracts.length === 0 && !isContractsLoading ? (
          <Alert
            type="warning"
            showIcon
            icon={<AlertCircle className="w-4 h-4 text-amber-500" />}
            message="Chưa có hợp đồng khả dụng"
            description="Hiện không có hợp đồng phòng nào đang hiệu lực hoặc khách thuê đã tham gia tất cả các hợp đồng hiện tại. Vui lòng tạo hợp đồng mới nếu cần."
            className="rounded-xl border border-amber-200 dark:border-amber-900/40 bg-amber-50 dark:bg-amber-950/20 text-amber-900 dark:text-amber-200"
          />
        ) : (
          <Form form={form} layout="vertical" className="space-y-3">
            <Form.Item
              label={
                <span className="text-stay-text font-medium text-[13px]">
                  Chọn hợp đồng phòng đang thuê
                </span>
              }
              name="contractId"
              rules={[{ required: true, message: 'Vui lòng chọn hợp đồng phòng' }]}
              className="mb-1"
            >
              <Select
                placeholder="-- Chọn phòng / hợp đồng đang hiệu lực --"
                loading={isContractsLoading}
                className="w-full h-10"
                onChange={(val) => setSelectedContractId(val)}
                options={availableContracts.map((c) => {
                  const roomName = c.room?.name || 'Phòng';
                  return {
                    value: c.id,
                    label: `${roomName}`,
                  };
                })}
              />
            </Form.Item>

            {/* Chi tiết hợp đồng được chọn */}
            {selectedContract && (
              <div className="border border-stay-border-subtle rounded-xl p-3 bg-stay-card-bg space-y-1.5 text-xs text-stay-text-secondary">
                <div className="flex items-center justify-between">
                  <div className="flex items-center gap-1.5 text-stay-text font-semibold">
                    <Home className="w-4 h-4 text-stay-primary" />
                    <span>
                      {selectedContract.room?.name} - {selectedContract.room?.buildingName || 'Nhà riêng'}
                    </span>
                  </div>
                  <span className="font-semibold text-stay-primary">
                    {Number(selectedContract.rentPrice).toLocaleString()} đ/tháng
                  </span>
                </div>
                <div className="flex items-center gap-4 text-stay-text-muted pt-1 border-t border-stay-border-subtle">
                  <span>
                    Người đại diện:{' '}
                    <strong className="text-stay-text">
                      {selectedContract.representativeTenant?.fullName || '—'}
                    </strong>
                  </span>
                  <span className="flex items-center gap-1">
                    <Users className="w-3.5 h-3.5" />
                    Đang ở: {selectedContract.room?.currentOccupancy ?? 0} / {selectedContract.room?.maxCapacity ?? 2} người
                  </span>
                </div>
              </div>
            )}

            <div className="pt-1">
              <span className="text-stay-text">
                Vai trò: Thành viên
              </span>
            </div>
          </Form>
        )}
      </div>
    </Modal>
  );
};
