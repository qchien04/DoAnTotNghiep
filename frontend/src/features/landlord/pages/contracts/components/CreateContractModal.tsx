import React, { useEffect, useMemo, useState } from 'react';
import { InputNumber, Select as AntSelect } from 'antd';
import { Plus, Trash2 } from 'lucide-react';
import { Button, Form, Input, Modal, Select } from '@/shared/components';
import { RichTextEditor } from '@/shared/components/ui/RichTextEditor';
import { CreateContractDto, Tenant } from '@/shared/types/landlord';
import { useRoomDetail, useRooms, useServices, useTenants } from '@/shared/hooks';
import {
  formatServicePriceWithUnit,
  getBillingMethodInfo,
  resolveServiceUnit,
} from '@/shared/utils/serviceUtils';

interface EditableCreateService {
  key: string;
  serviceId: number | string;
  serviceName: string;
  unit: string;
  billingMethod: string;
  billingMethodLabel: string;
  appliedUnitPrice: number;
  initialIndex: number;
}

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
  const totalMonths = m - 1 + safeMonths;
  const targetYear = y + Math.floor(totalMonths / 12);
  const targetMonth = totalMonths % 12;
  const daysInTargetMonth = new Date(targetYear, targetMonth + 1, 0).getDate();
  const clampedDay = Math.min(d, daysInTargetMonth);
  const end = new Date(targetYear, targetMonth, clampedDay);
  end.setDate(end.getDate() - 1);
  return `${end.getFullYear()}-${String(end.getMonth() + 1).padStart(2, '0')}-${String(end.getDate()).padStart(2, '0')}`;
};

const QUICK_DURATION_MONTHS = [3, 6, 12];

const toEditableService = (s: any, idx = 0): EditableCreateService => {
  const info = getBillingMethodInfo(
    s.billingMethod,
    s.chargingType,
    s.serviceName || s.name,
    s.category
  );
  return {
    key: `srv-${s.id}-${idx}`,
    serviceId: s.id,
    serviceName: s.serviceName || s.name || 'Dịch vụ',
    unit: resolveServiceUnit(s),
    billingMethod: s.billingMethod || 'FIXED_PER_ROOM',
    billingMethodLabel: info.shortLabel,
    appliedUnitPrice: Number(s.unitPrice ?? s.appliedUnitPrice ?? 0),
    initialIndex: 0,
  };
};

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
  const watchedRepresentativeId = Form.useWatch('representativeTenantId', form);

  const [tenantRows, setTenantRows] = useState<Tenant[]>([]);
  const [selectedAddTenantId, setSelectedAddTenantId] = useState<number | string | undefined>(
    undefined
  );
  const [selectedAddTenantOption, setSelectedAddTenantOption] = useState<Tenant | null>(null);

  const [serviceRows, setServiceRows] = useState<EditableCreateService[]>([]);
  const [selectedAddServiceId, setSelectedAddServiceId] = useState<number | string | undefined>(
    undefined
  );

  // Tự động điền giá thuê, đặt cọc và danh sách dịch vụ khi chọn phòng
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

      form.setFieldsValue({
        rentPrice: rent > 0 ? rent : undefined,
        depositAmount: deposit,
      });
      setServiceRows(preselectedServices.map((s: any, idx: number) => toEditableService(s, idx)));
      setSelectedAddServiceId(undefined);
    }
  }, [detailedRoom, form]);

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
        tenantIds: [],
      });
      setTenantRows([]);
      setSelectedAddTenantId(undefined);
      setSelectedAddTenantOption(null);
      setServiceRows([]);
      setSelectedAddServiceId(undefined);
    }
  }, [open, form]);

  const addedTenantIds = useMemo(
    () => new Set(tenantRows.map((t) => String(t.id))),
    [tenantRows]
  );

  const syncTenantRows = (nextRows: Tenant[]) => {
    setTenantRows(nextRows);
    form.setFieldsValue({
      tenantIds: nextRows.map((t) => t.id),
    });
  };

  const handleAddTenant = () => {
    if (!selectedAddTenantOption) return;
    if (addedTenantIds.has(String(selectedAddTenantOption.id))) {
      setSelectedAddTenantId(undefined);
      setSelectedAddTenantOption(null);
      return;
    }
    syncTenantRows([...tenantRows, selectedAddTenantOption]);
    setSelectedAddTenantId(undefined);
    setSelectedAddTenantOption(null);
  };

  const handleRemoveTenantRow = (tenantId: number | string) => {
    syncTenantRows(tenantRows.filter((t) => String(t.id) !== String(tenantId)));
  };

  // Gộp dịch vụ cấu hình ở phòng + danh mục dịch vụ của chủ trọ để có thể thêm bớt tự do
  const catalogServices = useMemo(() => {
    const map = new Map<string, any>();
    (services || []).forEach((s: any) => {
      if (s?.id != null) map.set(String(s.id), s);
    });
    (detailedRoom?.services || []).forEach((s: any) => {
      if (s?.id != null) map.set(String(s.id), s);
    });
    return Array.from(map.values());
  }, [services, detailedRoom?.services]);

  const availableServicesToAdd = useMemo(() => {
    const usedIds = new Set(serviceRows.map((r) => String(r.serviceId)));
    return catalogServices.filter((s: any) => !usedIds.has(String(s.id)));
  }, [catalogServices, serviceRows]);

  const handleQuickDuration = (months: number) => {
    const startDate = form.getFieldValue('startDate') || getLocalTodayIso();
    const nextEnd = calculateEndDate(startDate, months);
    if (nextEnd) {
      form.setFieldsValue({ endDate: nextEnd });
    }
  };

  const handleAddService = () => {
    if (!selectedAddServiceId) return;
    const found = catalogServices.find((s: any) => String(s.id) === String(selectedAddServiceId));
    if (!found) return;
    setServiceRows((prev) => [...prev, toEditableService(found, Date.now())]);
    setSelectedAddServiceId(undefined);
  };

  const handleUpdateServicePrice = (key: string, val: number) => {
    setServiceRows((prev) =>
      prev.map((r) => (r.key === key ? { ...r, appliedUnitPrice: val } : r))
    );
  };

  const handleUpdateInitialIndex = (key: string, val: number) => {
    setServiceRows((prev) =>
      prev.map((r) => (r.key === key ? { ...r, initialIndex: val } : r))
    );
  };

  const handleRemoveServiceRow = (key: string) => {
    setServiceRows((prev) => prev.filter((r) => r.key !== key));
  };

  const handleFinish = async () => {
    try {
      const values = await form.validateFields();

      const serviceItems = serviceRows.map((row) => ({
        serviceId: Number(row.serviceId),
        initialIndex: row.billingMethod === 'METER_INDEX' ? Number(row.initialIndex ?? 0) : 0,
        appliedUnitPrice: Number(row.appliedUnitPrice ?? 0),
      }));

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
      >
        {/* SECTION 1: PHÒNG & KHÁCH HÀNG */}
        <div className="space-y-4">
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
                onChange={(_val, option: any) => {
                  const chosenTenant: Tenant | undefined = option?.tenant;
                  if (chosenTenant && tenantRows.length === 0) {
                    syncTenantRows([chosenTenant]);
                  }
                }}
                mapOption={(t: any) => ({
                  label: `${t.fullName} (${t.phone || '—'}) - CCCD: ${t.idCardNumber || '—'}`,
                  value: t.id,
                  tenant: t,
                })}
              />
            </Form.Item>
          </div>

          {/* BẢNG KHÁCH THUÊ Ở TRONG PHÒNG */}
          <div className="space-y-2.5 pt-2">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div>
                <span className="text-stay-text font-medium text-sm">
                  Khách thuê ở trong phòng <span className="text-rose-500">*</span>
                </span>
                {detailedRoom?.maxCapacity && (
                  <span className="text-xs text-stay-text-secondary ml-2">
                    Sức chứa phòng: {detailedRoom.maxCapacity} người (Đang chọn:{' '}
                    {tenantRows.length})
                  </span>
                )}
              </div>

              <div className="flex items-center gap-2 w-full sm:w-auto">
                <Select.Infinite
                  useQueryHook={useTenants}
                  value={selectedAddTenantId}
                  onChange={(val, option: any) => {
                    setSelectedAddTenantId(val);
                    setSelectedAddTenantOption(option?.tenant || null);
                  }}
                  allowClear
                  placeholder="Chọn khách thuê để thêm..."
                  className="flex-1 sm:w-72 h-9"
                  mapOption={(t: any) => ({
                    label: `${t.fullName} (${t.phone || '—'}) - CCCD: ${t.idCardNumber || '—'}`,
                    value: t.id,
                    disabled: addedTenantIds.has(String(t.id)),
                    tenant: t,
                  })}
                />
                <Button
                  type="default"
                  icon={<Plus className="w-4 h-4" />}
                  onClick={handleAddTenant}
                  disabled={!selectedAddTenantId || !selectedAddTenantOption}
                  className="h-9 rounded-lg shrink-0"
                >
                  Thêm khách
                </Button>
              </div>
            </div>

            {tenantRows.length > 0 ? (
              <div className="border border-stay-border rounded-xl overflow-x-auto bg-stay-card-bg">
                <table className="w-full text-left border-collapse text-sm">
                  <thead>
                    <tr className="bg-stay-bg-app border-b border-stay-border text-stay-text-secondary font-semibold">
                      <th className="py-2 px-3 w-12 text-center">STT</th>
                      <th className="py-2 px-3">Họ và tên</th>
                      <th className="py-2 px-3">Số điện thoại</th>
                      <th className="py-2 px-3">CCCD / CMND</th>
                      <th className="py-2 px-3">Quê quán</th>
                      <th className="py-2 px-3 text-center">Vai trò</th>
                      <th className="py-2 px-3 w-14 text-center">Xóa</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-stay-border-subtle">
                    {tenantRows.map((tenant, idx) => {
                      const isRep =
                        watchedRepresentativeId != null &&
                        String(watchedRepresentativeId) === String(tenant.id);
                      return (
                        <tr key={tenant.id}>
                          <td className="py-2 px-3 text-center text-stay-text-muted">
                            {idx + 1}
                          </td>
                          <td className="py-2 px-3 font-medium text-stay-text">
                            {tenant.fullName}
                          </td>
                          <td className="py-2 px-3 text-stay-text-secondary">
                            {tenant.phone || '—'}
                          </td>
                          <td className="py-2 px-3 text-stay-text-secondary">
                            {tenant.idCardNumber || '—'}
                          </td>
                          <td className="py-2 px-3 text-stay-text-secondary">
                            {tenant.hometown || '—'}
                          </td>
                          <td className="py-2 px-3 text-center">
                            {isRep ? (
                              <span className="inline-flex items-center px-2 py-0.5 rounded-full text-xs font-semibold bg-stay-primary-subtle text-stay-primary border border-stay-primary/20">
                                Đại diện
                              </span>
                            ) : (
                              <span className="inline-flex items-center px-2 py-0.5 rounded-full text-xs font-medium text-stay-text-muted bg-stay-bg-app border border-stay-border">
                                Thành viên ở
                              </span>
                            )}
                          </td>
                          <td className="py-2 px-3 text-center">
                            <button
                              type="button"
                              onClick={() => handleRemoveTenantRow(tenant.id)}
                              className="p-1.5 rounded-lg text-rose-500 hover:bg-rose-500/10 transition-colors cursor-pointer"
                              title="Xóa khách thuê khỏi phòng"
                            >
                              <Trash2 className="w-4 h-4" />
                            </button>
                          </td>
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
              </div>
            ) : (
              <div className="py-3 text-center text-xs text-stay-text-muted border border-dashed border-stay-border rounded-xl bg-stay-bg-app">
                Chưa có khách thuê nào. Chọn đại diện hợp đồng hoặc thêm khách thuê ở trên.
              </div>
            )}

            <Form.Item
              name="tenantIds"
              rules={[
                { required: true, message: 'Vui lòng chọn ít nhất 1 khách thuê ở trong phòng' },
              ]}
              className="mb-0"
            >
              <input type="hidden" />
            </Form.Item>

            <p className="text-xs text-stay-text-muted m-0">
              Nếu đại diện chỉ đứng tên ký hợp đồng và không ở tại phòng, xóa người đó khỏi bảng này.
            </p>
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
                <span className="text-stay-text font-medium">Tiền thuê phòng thỏa thuận</span>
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
                <span className="text-stay-text font-medium">Tiền đặt cọc giữ phòng</span>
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

        {/* SECTION 4: DỊCH VỤ ÁP DỤNG (DẠNG BẢNG ĐỒNG BỘ VỚI CHỈNH SỬA HỢP ĐỒNG) */}
        <div className="space-y-3 pt-4 border-t border-stay-border-subtle">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <span className="text-stay-text font-medium text-sm">
              Dịch vụ áp dụng trong hợp đồng
            </span>

            <div className="flex items-center gap-2 w-full sm:w-auto">
              <AntSelect
                placeholder="Chọn dịch vụ để thêm..."
                value={selectedAddServiceId}
                onChange={(val) => setSelectedAddServiceId(val)}
                allowClear
                showSearch
                optionFilterProp="label"
                className="flex-1 sm:w-64 h-9"
                options={availableServicesToAdd.map((s: any) => ({
                  value: s.id,
                  label: `${s.serviceName || s.name} (${formatServicePriceWithUnit(s)})`,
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
                    <th className="py-2 px-3 w-48">Đơn giá áp dụng</th>
                    <th className="py-2 px-3 w-36 text-right">Chỉ số ban đầu</th>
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
                        {row.billingMethodLabel} ({row.unit})
                      </td>
                      <td className="py-2 px-3">
                        <InputNumber
                          min={0}
                          step={500}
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
                            value={row.initialIndex}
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
              Chưa có dịch vụ nào. Chọn phòng trống để tự động điền hoặc thêm dịch vụ ở trên.
            </div>
          )}
        </div>

        {/* SECTION 5: ĐIỀU KHOẢN */}
        <div className="space-y-3 pt-4 border-t border-stay-border-subtle">
          <Form.Item
            name="termsAndConditions"
            label="Điều khoản & thỏa thuận chung"
            className="mb-0"
          >
            <RichTextEditor placeholder="Soạn thảo điều khoản hợp đồng: tiêu đề, quy định giờ giấc, giữ gìn tài sản..." />
          </Form.Item>
        </div>
      </Form>
    </Modal>
  );
};
