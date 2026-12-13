import React, { useEffect, useMemo, useRef, useState } from 'react';
import { InputNumber, Select } from 'antd';
import { Plus, Trash2 } from 'lucide-react';
import { Button, Form, Input, Modal } from '@/shared/components';
import { RichTextEditor } from '@/shared/components/ui/RichTextEditor';
import { AmendContractDto, RentalContract, UtilityService } from '@/shared/types/landlord';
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
    open && contract?.id ? contract.id : undefined,
  );
  const { services: landlordServices } = useServices();

  const activeContract = detailedContract || contract;
  const [serviceRows, setServiceRows] = useState<EditableAmendService[]>([]);
  const [selectedAddServiceId, setSelectedAddServiceId] = useState<number | string | undefined>(
    undefined,
  );
  const hasEditedServicesRef = useRef(false);
  const initializedContractIdRef = useRef<string | number | null>(null);

  useEffect(() => {
    if (!open) {
      hasEditedServicesRef.current = false;
      initializedContractIdRef.current = null;
      setSelectedAddServiceId(undefined);
      return;
    }

    if (activeContract) {
      const isNewContractOpen = initializedContractIdRef.current !== activeContract.id;
      if (isNewContractOpen) {
        initializedContractIdRef.current = activeContract.id;
        form.setFieldsValue({
          rentPrice: Number(activeContract.rentPrice || 0),
          endDate: activeContract.endDate || '',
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
          }),
        );
        setServiceRows(initialRows);
      }
    }
  }, [open, activeContract, form]);

  const availableServicesToAdd = useMemo(() => {
    const usedServiceIds = new Set(
      serviceRows.map((r) => String(r.serviceId ?? '')).filter(Boolean),
    );
    return (landlordServices || []).filter(
      (s: UtilityService) => !usedServiceIds.has(String(s.id)),
    );
  }, [landlordServices, serviceRows]);

  if (!activeContract) return null;

  const handleUpdateServicePrice = (key: string, val: number) => {
    hasEditedServicesRef.current = true;
    setServiceRows((prev) =>
      prev.map((r) => (r.key === key ? { ...r, appliedUnitPrice: val } : r)),
    );
  };

  const handleUpdateInitialIndex = (key: string, val: number) => {
    hasEditedServicesRef.current = true;
    setServiceRows((prev) =>
      prev.map((r) => (r.key === key ? { ...r, initialIndex: val } : r)),
    );
  };

  const handleAddService = () => {
    if (!selectedAddServiceId) return;
    const found = (landlordServices || []).find(
      (s: UtilityService) => String(s.id) === String(selectedAddServiceId),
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
    setSelectedAddServiceId(undefined);
  };

  const handleRemoveServiceRow = (key: string) => {
    hasEditedServicesRef.current = true;
    setServiceRows((prev) => prev.filter((r) => r.key !== key));
  };

  const handleFinish = async () => {
    try {
      const values = await form.validateFields();
      const today = new Date().toISOString().split('T')[0];
      const nextEndDate = values.endDate || activeContract.endDate;
      const effectiveStartDate =
        nextEndDate && today < nextEndDate ? today : activeContract.startDate;

      const dto: AmendContractDto = {
        startDate: effectiveStartDate,
        endDate: nextEndDate,
        rentPrice: Number(values.rentPrice),
        termsAndConditions: values.termsAndConditions,
        amendmentReason: values.amendmentReason.trim(),
        services: serviceRows.map((row) => ({
          contractServiceId: row.contractServiceId,
          serviceId: row.serviceId,
          appliedUnitPrice: Number(row.appliedUnitPrice ?? 0),
          initialIndex:
            row.billingMethod === 'METER_INDEX' ? Number(row.initialIndex ?? 0) : undefined,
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
      title="Điều chỉnh hợp đồng"
      width={820}
      centered
      destroyOnClose
      confirmLoading={confirmLoading}
      onOk={handleFinish}
      okText="Lưu phiên bản mới"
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
            <span className="text-stay-text-muted block">Ngày bắt đầu bản cũ</span>
            <span className="font-semibold text-stay-text text-sm">
              {activeContract.startDate}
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
            label="Lý do điều chỉnh hợp đồng"
            name="amendmentReason"
            rules={[{ required: true, message: 'Vui lòng nhập lý do điều chỉnh' }]}
            className="mb-0"
          >
            <Input
              placeholder="Ví dụ: Điều chỉnh giá điện nước, bổ sung dịch vụ hoặc gia hạn..."
              className="h-10 rounded-lg"
            />
          </Form.Item>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <Form.Item
              label={`Giá thuê phòng mới (Cũ: ${formatCurrency(Number(activeContract.rentPrice || 0))})`}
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
              label="Ngày kết thúc hợp đồng"
              name="endDate"
              rules={[{ required: true, message: 'Chọn ngày kết thúc hợp đồng' }]}
              className="mb-0"
            >
              <Input type="date" className="h-10 rounded-lg" />
            </Form.Item>
          </div>

          {/* Danh sách dịch vụ tiện ích */}
          <div className="space-y-3 pt-2 border-t border-stay-border-subtle">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <span className="text-stay-text font-medium text-[14px]">
                Dịch vụ áp dụng ({serviceRows.length})
              </span>

              <div className="flex items-center gap-2 w-full sm:w-auto">
                <Select
                  placeholder="Chọn dịch vụ để thêm..."
                  value={selectedAddServiceId}
                  onChange={(val) => setSelectedAddServiceId(val)}
                  allowClear
                  showSearch
                  optionFilterProp="label"
                  className="flex-1 sm:w-60 h-9"
                  options={availableServicesToAdd.map((s: UtilityService) => ({
                    value: s.id,
                    label: `${s.name} (${formatCurrency(Number(s.unitPrice || 0))}/${s.unit})`,
                  }))}
                />
                <Button
                  type="default"
                  icon={<Plus className="w-4 h-4" />}
                  onClick={handleAddService}
                  disabled={!selectedAddServiceId}
                  className="h-9 rounded-lg"
                >
                  Thêm dịch vụ
                </Button>
              </div>
            </div>

            {serviceRows.length > 0 ? (
              <div className="border border-stay-border rounded-xl overflow-x-auto bg-stay-card-bg">
                <table className="w-full text-left border-collapse text-sm">
                  <thead>
                    <tr className="bg-stay-bg-app border-b border-stay-border text-stay-text-secondary font-semibold">
                      <th className="py-2 px-3">Dịch vụ</th>
                      <th className="py-2 px-3">Cách tính</th>
                      <th className="py-2 px-3 w-44">Đơn giá áp dụng</th>
                      <th className="py-2 px-3 w-36 text-right">Chỉ số</th>
                      <th className="py-2 px-3 w-14 text-center">Xóa</th>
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
                              handleUpdateServicePrice(row.key, Number(val ?? 0))
                            }
                            formatter={(val) => `${val}`.replace(/\B(?=(\d{3})+(?!\d))/g, ',')}
                            parser={(val) => (val ? Number(val.replace(/,/g, '')) : 0) as any}
                            className="w-full"
                          />
                        </td>
                        <td className="py-2 px-3 text-right">
                          {row.billingMethod === 'METER_INDEX' ? (
                            <InputNumber
                              min={0}
                              value={row.initialIndex ?? 0}
                              onChange={(val) =>
                                handleUpdateInitialIndex(row.key, Number(val ?? 0))
                              }
                              className="w-24"
                            />
                          ) : (
                            <span className="text-stay-text-muted">—</span>
                          )}
                        </td>
                        <td className="py-2 px-3 text-center">
                          <button
                            type="button"
                            onClick={() => handleRemoveServiceRow(row.key)}
                            className="p-1.5 rounded-lg text-rose-500 hover:bg-rose-500/10 transition-colors cursor-pointer"
                            title="Xóa dịch vụ khỏi hợp đồng"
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
                Hợp đồng chưa có dịch vụ nào. Chọn dịch vụ ở trên để thêm vào hợp đồng.
              </div>
            )}
          </div>

          <Form.Item
            name="termsAndConditions"
            label="Điều khoản & thỏa thuận chung"
            className="mb-0 pt-2 border-t border-stay-border-subtle"
          >
            <RichTextEditor placeholder="Cập nhật nội dung điều khoản, quy định hợp đồng..." />
          </Form.Item>
        </Form>
      </div>
    </Modal>
  );
};
