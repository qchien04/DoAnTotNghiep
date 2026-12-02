import React, { useEffect, useRef, useState } from 'react';
import { InputNumber } from 'antd';
import { Trash2 } from 'lucide-react';
import { Modal, Form, Input, Select } from '@/shared/components';
import {
  RentalContract,
  AmendContractDto,
  UtilityService,
} from '@/shared/types/landlord';
import { useContractDetail, useServices } from '@/shared/hooks';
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
  const { services: masterServices } = useServices();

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
        const today = new Date().toISOString().split('T')[0];
        form.setFieldsValue({
          startDate: today,
          endDate: activeContract.endDate,
          rentPrice: Number(activeContract.rentPrice || 0),
          depositAmount: Number(activeContract.depositAmount || 0),
          paymentCycleDay: activeContract.paymentCycleDay || 5,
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

  const existingMasterIds = new Set(
    serviceRows
      .filter((r) => r.serviceId !== undefined && r.serviceId !== null)
      .map((r) => String(r.serviceId))
  );
  const addableServices = (masterServices || []).filter(
    (ms: UtilityService) => !existingMasterIds.has(String(ms.id))
  );

  const handleSelectAddService = (serviceId: number | string) => {
    const found = (masterServices || []).find(
      (ms: UtilityService) => String(ms.id) === String(serviceId)
    );
    if (!found) return;

    hasEditedServicesRef.current = true;
    setServiceRows((prev) => [
      ...prev,
      {
        key: `new-${found.id}-${Date.now()}`,
        serviceId: found.id,
        serviceName: found.name,
        unit: found.unit,
        billingMethod: found.billingMethod,
        appliedUnitPrice: Number(found.unitPrice || 0),
        initialIndex: 0,
        isNew: true,
      },
    ]);
  };

  const handleRemoveService = (key: string) => {
    hasEditedServicesRef.current = true;
    setServiceRows((prev) => prev.filter((r) => r.key !== key));
  };

  const handleUpdateServiceRow = (
    key: string,
    field: 'appliedUnitPrice' | 'initialIndex',
    val: number
  ) => {
    hasEditedServicesRef.current = true;
    setServiceRows((prev) =>
      prev.map((r) => (r.key === key ? { ...r, [field]: val } : r))
    );
  };

  const handleFinish = async () => {
    try {
      const values = await form.validateFields();
      const dto: AmendContractDto = {
        startDate: values.startDate,
        endDate: values.endDate,
        rentPrice: Number(values.rentPrice),
        depositAmount: Number(values.depositAmount ?? 0),
        paymentCycleDay: Number(values.paymentCycleDay ?? 5),
        termsAndConditions: values.termsAndConditions,
        amendmentReason: values.amendmentReason.trim(),
        services: serviceRows.map((row) => ({
          contractServiceId: row.contractServiceId,
          serviceId: row.serviceId,
          appliedUnitPrice: Number(row.appliedUnitPrice ?? 0),
          initialIndex:
            row.billingMethod === 'METER_INDEX' && row.isNew
              ? Number(row.initialIndex ?? 0)
              : undefined,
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
      title="Điều chỉnh / Gia hạn hợp đồng"
      width={860}
      centered
      destroyOnClose
      confirmLoading={confirmLoading}
      onOk={handleFinish}
      okText="Lưu thay đổi"
      cancelText="Hủy"
    >
      <div className="mt-3 space-y-4">
        <Form form={form} layout="vertical" className="space-y-4">
          <Form.Item
            label="Lý do điều chỉnh / gia hạn"
            name="amendmentReason"
            rules={[{ required: true, message: 'Vui lòng nhập lý do điều chỉnh' }]}
            className="mb-0"
          >
            <Input
              placeholder="Nhập lý do điều chỉnh hoặc gia hạn hợp đồng..."
              className="h-10 rounded-lg"
            />
          </Form.Item>

          <div className="grid grid-cols-1 sm:grid-cols-3 gap-3.5 pt-2 border-t border-stay-border-subtle">
            <Form.Item
              label="Ngày bắt đầu áp dụng"
              name="startDate"
              rules={[{ required: true, message: 'Chọn ngày bắt đầu áp dụng' }]}
              className="mb-0"
            >
              <Input type="date" className="h-10 rounded-lg" />
            </Form.Item>

            <Form.Item
              label="Ngày kết thúc mới"
              name="endDate"
              rules={[{ required: true, message: 'Chọn ngày kết thúc hợp đồng' }]}
              className="mb-0"
            >
              <Input type="date" className="h-10 rounded-lg" />
            </Form.Item>

            <Form.Item
              label="Ngày thu tiền hàng tháng"
              name="paymentCycleDay"
              rules={[{ required: true, message: 'Nhập ngày thu tiền' }]}
              className="mb-0"
            >
              <InputNumber min={1} max={31} className="w-full h-10" />
            </Form.Item>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3.5 pt-2 border-t border-stay-border-subtle">
            <Form.Item
              label="Giá thuê phòng (VNĐ/tháng)"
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

            <Form.Item
              label="Tiền đặt cọc (VNĐ)"
              name="depositAmount"
              rules={[{ required: true, message: 'Nhập tiền đặt cọc' }]}
              className="mb-0"
            >
              <InputNumber
                min={0}
                step={100000}
                addonAfter="VNĐ"
                formatter={(val) => `${val}`.replace(/\B(?=(\d{3})+(?!\d))/g, ',')}
                parser={(val) => (val ? Number(val.replace(/,/g, '')) : 0) as any}
                className="w-full h-10 font-medium"
              />
            </Form.Item>
          </div>

          {/* Dịch vụ áp dụng */}
          <div className="space-y-2.5 pt-2 border-t border-stay-border-subtle">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <span className="text-stay-text font-medium text-[14px]">
                Dịch vụ áp dụng ({serviceRows.length})
              </span>

              <Select
                value={undefined}
                onChange={(val) => {
                  if (val !== undefined && val !== null) {
                    handleSelectAddService(val);
                  }
                }}
                disabled={addableServices.length === 0}
                placeholder={
                  addableServices.length > 0
                    ? '+ Chọn dịch vụ để thêm'
                    : 'Đã chọn hết dịch vụ hiện có'
                }
                className="w-[260px] h-9"
                options={addableServices.map((ms: UtilityService) => ({
                  value: ms.id,
                  label: `${ms.name} (${formatCurrency(ms.unitPrice)}/${ms.unit})`,
                }))}
              />
            </div>

            {serviceRows.length > 0 ? (
              <div className="border border-stay-border rounded-xl overflow-x-auto bg-stay-card-bg">
                <table className="w-full text-left border-collapse text-sm">
                  <thead>
                    <tr className="bg-stay-bg-app border-b border-stay-border text-stay-text-secondary font-semibold">
                      <th className="py-2 px-3">Dịch vụ</th>
                      <th className="py-2 px-3">Cách tính</th>
                      <th className="py-2 px-3 w-44">Đơn giá áp dụng</th>
                      <th className="py-2 px-3 w-32 text-right">Chỉ số công tơ</th>
                      <th className="py-2 px-3 w-16 text-center">Xóa</th>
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
                              handleUpdateServiceRow(row.key, 'appliedUnitPrice', Number(val ?? 0))
                            }
                            formatter={(val) => `${val}`.replace(/\B(?=(\d{3})+(?!\d))/g, ',')}
                            parser={(val) => (val ? Number(val.replace(/,/g, '')) : 0) as any}
                            className="w-full"
                          />
                        </td>
                        <td className="py-2 px-3 text-right">
                          {row.billingMethod === 'METER_INDEX' ? (
                            row.isNew ? (
                              <InputNumber
                                min={0}
                                value={row.initialIndex}
                                onChange={(val) =>
                                  handleUpdateServiceRow(row.key, 'initialIndex', Number(val ?? 0))
                                }
                                placeholder="Chỉ số đầu"
                                className="w-full"
                              />
                            ) : (
                              <span className="text-sm text-stay-text-secondary">
                                {row.initialIndex ?? 0}
                              </span>
                            )
                          ) : (
                            <span className="text-stay-text-muted">—</span>
                          )}
                        </td>
                        <td className="py-2 px-3 text-center">
                          <button
                            type="button"
                            onClick={() => handleRemoveService(row.key)}
                            className="p-1.5 rounded-lg text-rose-500 hover:bg-rose-500/10 cursor-pointer"
                            title="Xóa dịch vụ"
                          >
                            <Trash2 className="w-4 h-4" />
                          </button>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            ) : (
              <div className="py-3 text-center text-xs text-stay-text-muted border border-dashed border-stay-border rounded-xl bg-stay-bg-app">
                Chưa có dịch vụ nào được chọn.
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
