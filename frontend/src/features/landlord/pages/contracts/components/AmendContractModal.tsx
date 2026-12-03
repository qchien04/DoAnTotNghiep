import React, { useEffect, useRef, useState } from 'react';
import { InputNumber } from 'antd';
import { Modal, Form, Input } from '@/shared/components';
import {
  RentalContract,
  AmendContractDto,
} from '@/shared/types/landlord';
import { useContractDetail } from '@/shared/hooks';
import { formatCurrency, getBillingMethodShortLabel } from '@/shared/utils';

interface EditableAmendService {
  key: string;
  contractServiceId?: number | string;
  serviceId?: number | string;
  serviceName: string;
  unit: string;
  billingMethod: string;
  appliedUnitPrice: number;
  initialIndex?: number;
  isNew?: boolean;
}

interface AmendContractModalProps {
  open: boolean;
  contract: RentalContract | null;
  confirmLoading: boolean;
  onCancel: () => void;
  onSubmit: (contractId: number | string, dto: AmendContractDto) => Promise<void>;
}

export const AmendContractModal: React.FC<AmendContractModalProps> = ({
  open,
  contract,
  confirmLoading,
  onCancel,
  onSubmit,
}) => {
  const [form] = Form.useForm();
  const { contract: detailedContract } = useContractDetail(
    open && contract?.id ? contract.id : undefined
  );

  const activeContract = detailedContract || contract;
  const [serviceRows, setServiceRows] = useState<EditableAmendService[]>([]);
  const hasEditedServicesRef = useRef(false);
  const initializedContractIdRef = useRef<string | number | null>(null);

  useEffect(() => {
    if (!open) {
      hasEditedServicesRef.current = false;
      initializedContractIdRef.current = null;
      return;
    }

    if (activeContract) {
      const isNewContractOpen = initializedContractIdRef.current !== activeContract.id;
      if (isNewContractOpen) {
        initializedContractIdRef.current = activeContract.id;
        form.setFieldsValue({
          rentPrice: Number(activeContract.rentPrice || 0),
          termsAndConditions: activeContract.termsAndConditions || '',
          amendmentReason: '',
        });
      }

      if (isNewContractOpen || !hasEditedServicesRef.current) {
        const initialRows: EditableAmendService[] = (activeContract.services || []).map(
          (cs, idx) => ({
            key: `existing-${cs.id ?? idx}`,
            contractServiceId: cs.id,
            serviceId: cs.serviceId,
            serviceName: cs.serviceName,
            unit: cs.unit,
            billingMethod: cs.billingMethod,
            appliedUnitPrice: Number(cs.appliedUnitPrice || 0),
            initialIndex: cs.lastIndex ?? 0,
            isNew: false,
          })
        );
        setServiceRows(initialRows);
      }
    }
  }, [open, activeContract, form]);

  if (!activeContract) return null;

  const handleUpdateServiceRow = (
    key: string,
    val: number
  ) => {
    hasEditedServicesRef.current = true;
    setServiceRows((prev) =>
      prev.map((r) => (r.key === key ? { ...r, appliedUnitPrice: val } : r))
    );
  };

  const handleFinish = async () => {
    try {
      const values = await form.validateFields();
      const today = new Date().toISOString().split('T')[0];
      const effectiveStartDate =
        activeContract.endDate && today < activeContract.endDate
          ? today
          : activeContract.startDate;
      const dto: AmendContractDto = {
        startDate: effectiveStartDate,
        endDate: activeContract.endDate,
        rentPrice: Number(values.rentPrice),
        termsAndConditions: values.termsAndConditions,
        amendmentReason: values.amendmentReason.trim(),
        services: serviceRows.map((row) => ({
          contractServiceId: row.contractServiceId,
          serviceId: row.serviceId,
          appliedUnitPrice: Number(row.appliedUnitPrice ?? 0),
        })),
      };
      await onSubmit(activeContract.id, dto);
    } catch {
      // Validation or API errors handled in form/hook
    }
  };

  return (
    <Modal
      open={open}
      onCancel={onCancel}
      title="Điều chỉnh giá hợp đồng"
      width={780}
      centered
      destroyOnClose
      confirmLoading={confirmLoading}
      onOk={handleFinish}
      okText="Lưu thay đổi giá"
      cancelText="Hủy"
    >
      <div className="mt-3 space-y-4">
        <div className="grid grid-cols-1 sm:grid-cols-3 gap-3 p-3 rounded-xl bg-stay-bg-app border border-stay-border text-xs">
          <div>
            <span className="text-stay-text-muted block">Tiền cọc giữ nguyên</span>
            <span className="font-semibold text-stay-text text-sm">
              {formatCurrency(Number(activeContract.depositAmount || 0))}
            </span>
          </div>
          <div>
            <span className="text-stay-text-muted block">Thời hạn hợp đồng</span>
            <span className="font-semibold text-stay-text text-sm">
              {activeContract.startDate} → {activeContract.endDate}
            </span>
          </div>
          <div>
            <span className="text-stay-text-muted block">Ngày thu tiền hàng tháng</span>
            <span className="font-semibold text-stay-text text-sm">
              Ngày {activeContract.paymentCycleDay || 5}
            </span>
          </div>
        </div>

        <Form form={form} layout="vertical" className="space-y-4">
          <Form.Item
            label="Lý do điều chỉnh giá"
            name="amendmentReason"
            rules={[{ required: true, message: 'Vui lòng nhập lý do điều chỉnh giá' }]}
            className="mb-0"
          >
            <Input
              placeholder="Ví dụ: Điều chỉnh giá điện nước theo biểu giá mới..."
              className="h-10 rounded-lg"
            />
          </Form.Item>

          <Form.Item
            label={`Giá thuê phòng mới (Giá cũ: ${formatCurrency(Number(activeContract.rentPrice || 0))}/tháng)`}
            name="rentPrice"
            rules={[{ required: true, message: 'Nhập giá thuê phòng' }]}
            className="mb-0"
          >
            <InputNumber
              min={1}
              step={100000}
              addonAfter="VNĐ/tháng"
              formatter={(val) => `${val}`.replace(/\B(?=(\d{3})+(?!\d))/g, ',')}
              parser={(val) => (val ? Number(val.replace(/,/g, '')) : 0) as any}
              className="w-full h-10 font-medium"
            />
          </Form.Item>

          {/* Đơn giá dịch vụ áp dụng */}
          <div className="space-y-2.5 pt-2 border-t border-stay-border-subtle">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <span className="text-stay-text font-medium text-[14px]">
                Đơn giá dịch vụ áp dụng ({serviceRows.length})
              </span>
              <span className="text-xs text-stay-text-muted">
                Chỉ điều chỉnh đơn giá, giữ nguyên chỉ số công tơ và danh sách dịch vụ
              </span>
            </div>

            {serviceRows.length > 0 ? (
              <div className="border border-stay-border rounded-xl overflow-x-auto bg-stay-card-bg">
                <table className="w-full text-left border-collapse text-sm">
                  <thead>
                    <tr className="bg-stay-bg-app border-b border-stay-border text-stay-text-secondary font-semibold">
                      <th className="py-2 px-3">Dịch vụ</th>
                      <th className="py-2 px-3">Cách tính</th>
                      <th className="py-2 px-3 w-48">Đơn giá áp dụng mới</th>
                      <th className="py-2 px-3 w-32 text-right">Chỉ số hiện tại</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-stay-border-subtle">
                    {serviceRows.map((row) => (
                      <tr key={row.key}>
                        <td className="py-2 px-3 font-medium text-stay-text">
                          {row.serviceName}
                        </td>
                        <td className="py-2 px-3 text-stay-text-secondary text-xs">
                          {getBillingMethodShortLabel(row.billingMethod)} ({row.unit})
                        </td>
                        <td className="py-2 px-3">
                          <InputNumber
                            min={0}
                            step={1000}
                            value={row.appliedUnitPrice}
                            onChange={(val) =>
                              handleUpdateServiceRow(row.key, Number(val ?? 0))
                            }
                            formatter={(val) => `${val}`.replace(/\B(?=(\d{3})+(?!\d))/g, ',')}
                            parser={(val) => (val ? Number(val.replace(/,/g, '')) : 0) as any}
                            className="w-full"
                          />
                        </td>
                        <td className="py-2 px-3 text-right">
                          {row.billingMethod === 'METER_INDEX' ? (
                            <span className="text-sm text-stay-text-secondary">
                              {row.initialIndex ?? 0}
                            </span>
                          ) : (
                            <span className="text-stay-text-muted">—</span>
                          )}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            ) : (
              <div className="py-3 text-center text-xs text-stay-text-muted border border-dashed border-stay-border rounded-xl bg-stay-bg-app">
                Hợp đồng không có dịch vụ tiện ích nào.
              </div>
            )}
          </div>

          <Form.Item
            name="termsAndConditions"
            label="Điều khoản & thỏa thuận chung"
            className="mb-0 pt-2 border-t border-stay-border-subtle"
          >
            <Input.TextArea rows={3} className="rounded-lg p-3" />
          </Form.Item>
        </Form>
      </div>
    </Modal>
  );
};
