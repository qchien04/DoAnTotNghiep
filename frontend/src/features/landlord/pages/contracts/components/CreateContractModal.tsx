import React, { useEffect } from 'react';
import { Modal, Form, Input, Select } from '@/shared/components';
import { InputNumber } from 'antd';
import { CreateContractDto } from '@/shared/types/landlord';
import { useRooms, useTenants, useRoomDetail, useServices } from '@/shared/hooks';
import {
  resolveServiceUnit,
  formatServicePriceWithUnit,
  getBillingMethodInfo,
} from '@/shared/utils/serviceUtils';

interface CreateContractModalProps {
  open: boolean;
  confirmLoading: boolean;
  onCancel: () => void;
  onSubmit: (values: CreateContractDto) => Promise<void>;
}

const getLocalTodayIso = (): string => {
  const now = new Date();
  const y = now.getFullYear();
  const m = String(now.getMonth() + 1).padStart(2, '0');
  const d = String(now.getDate()).padStart(2, '0');
  return `${y}-${m}-${d}`;
};

const calculateEndDate = (startDateStr: string, months: number): string => {
  if (!startDateStr || !/^\d{4}-\d{2}-\d{2}$/.test(startDateStr)) {
    return '';
  }
  const [y, m, d] = startDateStr.split('-').map(Number);
  const safeMonths = Math.max(1, Number(months || 12));
  const totalMonths = (m - 1) + safeMonths;
  const targetYear = y + Math.floor(totalMonths / 12);
  const targetMonth = totalMonths % 12;
  const daysInTargetMonth = new Date(targetYear, targetMonth + 1, 0).getDate();
  const clampedDay = Math.min(d, daysInTargetMonth);
  const end = new Date(targetYear, targetMonth, clampedDay);
  end.setDate(end.getDate() - 1);
  return `${end.getFullYear()}-${String(end.getMonth() + 1).padStart(2, '0')}-${String(end.getDate()).padStart(2, '0')}`;
};

const QUICK_DURATION_MONTHS = [3, 6, 12];

export const CreateContractModal: React.FC<CreateContractModalProps> = ({
  open,
  confirmLoading,
  onCancel,
  onSubmit,
}) => {
  const [form] = Form.useForm();
  const { services } = useServices();

  const watchedRoomId = Form.useWatch('roomId', form);
  const { room: detailedRoom } = useRoomDetail(watchedRoomId);

  const watchedServiceIds = Form.useWatch('serviceIds', form) || [];
  const watchedTenantIds = Form.useWatch('tenantIds', form) || [];

  const roomConfiguredServices =
    detailedRoom?.services && detailedRoom.services.length > 0
      ? detailedRoom.services
      : [];
  const availableServices =
    roomConfiguredServices.length > 0 ? roomConfiguredServices : services;

  const selectedServices = availableServices.filter((s: any) =>
    watchedServiceIds.includes(s.id)
  );

  // Tự động điền thông tin khi chọn phòng
  useEffect(() => {
    if (detailedRoom) {
      const rent = Number(detailedRoom.listedPrice || 0);
      const deposit =
        detailedRoom.standardDeposit !== undefined && detailedRoom.standardDeposit !== null
          ? Number(detailedRoom.standardDeposit)
          : rent;

      const preselectedServices =
        detailedRoom.services && detailedRoom.services.length > 0
          ? detailedRoom.services
          : [];

      const initialMeterReadings: Record<string, number> = {};
      const initialServicePrices: Record<string, number> = {};
      availableServices.forEach((s: any) => {
        if (s.billingMethod === 'METER_INDEX') {
          initialMeterReadings[String(s.id)] = 0;
        }
        initialServicePrices[String(s.id)] = Number(s.unitPrice ?? s.appliedUnitPrice ?? 0);
      });

      form.setFieldsValue({
        rentPrice: rent > 0 ? rent : undefined,
        depositAmount: deposit,
        serviceIds: preselectedServices.map((s: any) => s.id),
        meterReadings: initialMeterReadings,
        servicePrices: initialServicePrices,
      });
    }
  }, [detailedRoom, services, form]);

  // Reset form khi modal mở
  useEffect(() => {
    if (open) {
      form.resetFields();
      const today = getLocalTodayIso();
      form.setFieldsValue({
        startDate: today,
        endDate: calculateEndDate(today, 12),
        paymentCycleDay: 5,
        depositAmount: 0,
      });
    }
  }, [open, form]);

  const handleQuickDuration = (months: number) => {
    const startDate = form.getFieldValue('startDate') || getLocalTodayIso();
    const nextEnd = calculateEndDate(startDate, months);
    if (nextEnd) {
      form.setFieldsValue({ endDate: nextEnd });
    }
  };

  const handleFinish = async () => {
    try {
      const values = await form.validateFields();

      const selectedServiceIds: (number | string)[] = values.serviceIds || [];
      const serviceItems = selectedServiceIds.map((sId) => {
        const key = String(sId);
        const rawPrice = values.servicePrices?.[key];
        const rawIndex = values.meterReadings?.[key];
        return {
          serviceId: Number(sId),
          initialIndex: rawIndex !== undefined && rawIndex !== null ? Number(rawIndex) : 0,
          appliedUnitPrice:
            rawPrice !== undefined && rawPrice !== null ? Number(rawPrice) : undefined,
        };
      });

      const residentTenants: (number | string)[] = values.tenantIds || [];

      const payload: CreateContractDto = {
        roomId: values.roomId,
        representativeTenantId: values.representativeTenantId,
        tenantIds: residentTenants,
        startDate: values.startDate,
        endDate: values.endDate,
        paymentCycleDay: Number(values.paymentCycleDay || 5),
        rentPrice: Number(values.rentPrice || 0),
        depositAmount: Number(values.depositAmount ?? 0),
        termsAndConditions: values.termsAndConditions,
        services: serviceItems,
      };

      await onSubmit(payload);
    } catch {
      // Inline validation errors handled by Form
    }
  };

  return (
    <Modal
      title="Tạo hợp đồng thuê phòng"
      open={open}
      onOk={handleFinish}
      onCancel={onCancel}
      confirmLoading={confirmLoading}
      okText="Tạo và ký hợp đồng"
      cancelText="Hủy"
      width={920}
    >
      <Form
        form={form}
        layout="vertical"
        className="mt-4 space-y-5"
        onValuesChange={(changedValues) => {
          // Gợi ý điền nhanh người đại diện vào danh sách ở phòng nếu danh sách đang trống;
          // người dùng có thể bấm X bỏ đi nếu người đại diện chỉ đứng tên và không trực tiếp ở
          if (changedValues.representativeTenantId) {
            const currentTenantIds: (number | string)[] = form.getFieldValue('tenantIds') || [];
            if (currentTenantIds.length === 0) {
              form.setFieldsValue({
                tenantIds: [changedValues.representativeTenantId],
              });
            }
          }
          if (changedValues.serviceIds) {
            const currentPrices = { ...(form.getFieldValue('servicePrices') || {}) };
            const currentMeters = { ...(form.getFieldValue('meterReadings') || {}) };
            (changedValues.serviceIds as (number | string)[]).forEach((sId) => {
              const key = String(sId);
              const srv = availableServices.find((item: any) => String(item.id) === key);
              if (srv) {
                if (currentPrices[key] === undefined) {
                  currentPrices[key] = Number(srv.unitPrice ?? srv.appliedUnitPrice ?? 0);
                }
                if (srv.billingMethod === 'METER_INDEX' && currentMeters[key] === undefined) {
                  currentMeters[key] = 0;
                }
              }
            });
            form.setFieldsValue({
              servicePrices: currentPrices,
              meterReadings: currentMeters,
            });
          }
        }}
      >
        {/* SECTION 1: PHÒNG & KHÁCH HÀNG */}
        <div className="space-y-3">
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            <Form.Item
              label={<span className="text-stay-text font-medium">Chọn phòng trống</span>}
              name="roomId"
              rules={[{ required: true, message: 'Vui lòng chọn phòng trống' }]}
              className="mb-0"
            >
              <Select.Infinite
                useQueryHook={useRooms}
                params={{ status: 'AVAILABLE' }}
                placeholder="Chọn phòng còn trống..."
                className="w-full h-11"
                mapOption={(r: any) => ({
                  label: `${r.name}${r.buildingName ? ` (${r.buildingName})` : ''} - ${(r.listedPrice || 0).toLocaleString()} đ`,
                  value: r.id,
                })}
              />
            </Form.Item>

            <Form.Item
              label={<span className="text-stay-text font-medium">Đại diện hợp đồng</span>}
              name="representativeTenantId"
              rules={[{ required: true, message: 'Vui lòng chọn người đại diện hợp đồng' }]}
              className="mb-0"
            >
              <Select.Infinite
                useQueryHook={useTenants}
                placeholder="Chọn người ký & thanh toán..."
                className="w-full h-11"
                mapOption={(t: any) => ({
                  label: `${t.fullName} (${t.phone || '—'}) - CCCD: ${t.idCardNumber || '—'}`,
                  value: t.id,
                })}
              />
            </Form.Item>

            <Form.Item
              label={
                <div className="flex items-center justify-between w-full">
                  <span className="text-stay-text font-medium">Khách thuê ở trong phòng</span>
                  {detailedRoom?.maxCapacity && (
                    <span
                      className={`text-xs ${watchedTenantIds.length > detailedRoom.maxCapacity
                        ? 'text-red-500 font-semibold'
                        : 'text-stay-text-secondary'
                        } font-normal`}
                    >
                      Sức chứa phòng: {detailedRoom.maxCapacity} người (Đang chọn:{' '}
                      {watchedTenantIds.length})
                    </span>
                  )}
                </div>
              }
              name="tenantIds"
              extra={
                <span className="text-xs text-stay-text-muted">
                  Nếu đại diện chỉ đứng tên ký hợp đồng và không ở tại phòng, bỏ chọn người đó khỏi danh sách này.
                </span>
              }
              rules={[
                { required: true, message: 'Vui lòng chọn ít nhất 1 khách thuê ở trong phòng' },
                {
                  validator: async (_, val) => {
                    const list = Array.isArray(val) ? val : [];
                    if (detailedRoom?.maxCapacity && list.length > detailedRoom.maxCapacity) {
                      throw new Error(
                        `Số người ở (${list.length}) vượt quá sức chứa tối đa của phòng (${detailedRoom.maxCapacity} người)`
                      );
                    }
                  },
                },
              ]}
              className="mb-0 md:col-span-2"
            >
              <Select.Infinite
                mode="multiple"
                useQueryHook={useTenants}
                placeholder="Chọn danh sách khách thuê thực tế ở trong phòng..."
                className="w-full min-h-[44px]"
                mapOption={(t: any) => ({
                  label: `${t.fullName} (${t.phone || '—'}) - CCCD: ${t.idCardNumber || '—'}`,
                  value: t.id,
                })}
              />
            </Form.Item>
          </div>
        </div>

        {/* SECTION 2: THỜI HẠN & CHU KỲ */}
        <div className="space-y-3 pt-4 border-t border-stay-border-subtle">
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-4 items-start">
            <Form.Item
              label={<span className="text-stay-text font-medium">Ngày bắt đầu</span>}
              name="startDate"
              rules={[{ required: true, message: 'Nhập ngày bắt đầu' }]}
              className="mb-0"
            >
              <Input type="date" className="w-full h-11" />
            </Form.Item>

            <Form.Item
              label={
                <div className="flex items-center justify-between w-full gap-2">
                  <span className="text-stay-text font-medium">Ngày kết thúc</span>
                  <div className="flex items-center gap-1.5">
                    {QUICK_DURATION_MONTHS.map((m) => (
                      <button
                        key={m}
                        type="button"
                        onClick={() => handleQuickDuration(m)}
                        className="text-[11px] font-medium text-stay-primary hover:underline bg-transparent border-0 p-0 cursor-pointer"
                      >
                        +{m} tháng
                      </button>
                    ))}
                  </div>
                </div>
              }
              name="endDate"
              dependencies={['startDate']}
              rules={[
                { required: true, message: 'Nhập ngày kết thúc' },
                ({ getFieldValue }) => ({
                  validator(_, value) {
                    const start = getFieldValue('startDate');
                    if (!value || !start || value > start) {
                      return Promise.resolve();
                    }
                    return Promise.reject(new Error('Ngày kết thúc phải sau ngày bắt đầu'));
                  },
                }),
              ]}
              className="mb-0"
            >
              <Input type="date" className="w-full h-11" />
            </Form.Item>

            <Form.Item
              label={<span className="text-stay-text font-medium">Kỳ thu cước phí</span>}
              name="paymentCycleDay"
              rules={[{ required: true, message: 'Nhập ngày thu tiền' }]}
              className="mb-0"
            >
              <InputNumber
                min={1}
                max={31}
                prefix="Ngày"
                addonAfter="hàng tháng"
                className="w-full h-11 font-medium"
              />
            </Form.Item>
          </div>
        </div>

        {/* SECTION 3: TÀI CHÍNH & TIỀN CỌC */}
        <div className="space-y-3 pt-4 border-t border-stay-border-subtle">
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <Form.Item
              label={
                <span className="text-stay-text font-medium">
                  Tiền thuê phòng thỏa thuận
                </span>
              }
              name="rentPrice"
              rules={[
                { required: true, message: 'Nhập tiền thuê' },
                {
                  validator: async (_, value) => {
                    if (value !== undefined && value !== null && Number(value) <= 0) {
                      throw new Error('Tiền thuê phòng phải lớn hơn 0');
                    }
                  },
                },
              ]}
              className="mb-0"
            >
              <InputNumber
                min={1}
                step={100000}
                addonAfter="VNĐ/tháng"
                formatter={(val) => `${val}`.replace(/\B(?=(\d{3})+(?!\d))/g, ',')}
                parser={(val) => (val ? Number(val.replace(/,/g, '')) : 0) as any}
                className="w-full h-11 font-medium"
              />
            </Form.Item>

            <Form.Item
              label={
                <span className="text-stay-text font-medium">
                  Tiền đặt cọc giữ phòng
                </span>
              }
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
                className="w-full h-11 font-medium"
              />
            </Form.Item>
          </div>
        </div>

        {/* SECTION 4: DỊCH VỤ & ĐƠN GIÁ THỎA THUẬN */}
        <div className="space-y-3 pt-4 border-t border-stay-border-subtle">
          <div className="space-y-3">
            <div>
              <div className="flex items-center justify-between mb-1.5">
                <label className="text-stay-text font-medium text-sm">
                  Dịch vụ áp dụng trong hợp đồng
                </label>
              </div>

              <Form.Item name="serviceIds" className="mb-2">
                <Select
                  mode="multiple"
                  placeholder="Chọn các dịch vụ áp dụng..."
                  className="w-full min-h-[40px]"
                  options={availableServices.map((s: any) => {
                    const info = getBillingMethodInfo(
                      s.billingMethod,
                      s.chargingType,
                      s.serviceName || s.name,
                      s.category
                    );
                    const priceFormatted = formatServicePriceWithUnit(s);
                    return {
                      label: `${s.serviceName || s.name} - ${priceFormatted} [Cách tính: ${info.shortLabel}]`,
                      value: s.id,
                    };
                  })}
                />
              </Form.Item>
            </div>

            {selectedServices.length > 0 && (
              <div className="p-3.5 rounded-lg border border-stay-border space-y-3 mt-3">
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                  {selectedServices.map((srv: any) => {
                    const sUnit = resolveServiceUnit(srv);
                    const sName = srv.serviceName || srv.name || 'Dịch vụ';
                    const isMeter = srv.billingMethod === 'METER_INDEX';
                    return (
                      <div
                        key={srv.id}
                        className="p-3 rounded-lg bg-stay-bg-app border border-stay-border-subtle space-y-2.5"
                      >
                        <div className="text-xs font-semibold text-stay-text">
                          {sName} <span className="text-stay-text-secondary font-normal">({sUnit})</span>
                        </div>

                        <Form.Item
                          label={<span className="text-xs text-stay-text-secondary">Đơn giá áp dụng</span>}
                          name={['servicePrices', String(srv.id)]}
                          rules={[{ required: true, message: 'Nhập đơn giá' }]}
                          className="mb-0"
                        >
                          <InputNumber
                            min={0}
                            step={500}
                            addonAfter={`đ/${sUnit}`}
                            formatter={(val) => `${val}`.replace(/\B(?=(\d{3})+(?!\d))/g, ',')}
                            parser={(val) => (val ? Number(val.replace(/,/g, '')) : 0) as any}
                            className="w-full h-9"
                          />
                        </Form.Item>

                        {isMeter && (
                          <Form.Item
                            label={<span className="text-xs text-stay-text-secondary">Chỉ số bàn giao ban đầu</span>}
                            name={['meterReadings', String(srv.id)]}
                            rules={[
                              {
                                required: true,
                                message: `Nhập chỉ số ban đầu của ${sName} (${sUnit})`,
                              },
                            ]}
                            className="mb-0"
                          >
                            <InputNumber
                              min={0}
                              className="w-full h-9"
                              placeholder={`Chỉ số hiện tại (${sUnit})...`}
                            />
                          </Form.Item>
                        )}
                      </div>
                    );
                  })}
                </div>
              </div>
            )}
          </div>
        </div>

        {/* SECTION 5: ĐIỀU KHOẢN */}
        <div className="space-y-3 pt-4 border-t border-stay-border-subtle">
          <Form.Item
            name="termsAndConditions"
            label="Điều khoản & thỏa thuận chung"
            className="mb-0"
          >
            <Input.TextArea
              rows={3}
              placeholder="Ví dụ: Đóng tiền phòng đúng hạn từ ngày 1-5 hàng tháng, không nuôi thú cưng gây ồn, giữ gìn vệ sinh chung..."
              className="rounded-lg p-3"
            />
          </Form.Item>
        </div>
      </Form>
    </Modal>
  );
};
