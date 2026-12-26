import React, { useEffect, useState, useMemo } from 'react';
import {
  Plus,
  Minus,
  Trash2,
  HelpCircle,
} from 'lucide-react';
import { Modal, Form, Input, Select, Button, DatePicker } from '@/shared/components';
import { InputNumber, message, Tooltip, Spin } from 'antd';
import { useContracts, useContractDetail } from '@/shared/hooks';
import {
  CreateInvoiceRequest,
  UpdateInvoiceRequest,
  InvoiceAdjustmentRequest,
  ContractServiceItem,
  InvoiceResponse,
  PendingBillingContract,
} from '@/shared/types/landlord';
import { DynamicServiceItem, BillAdjustmentItem } from '../types';
import { formatBillingPeriod, parseBillingPeriod } from '../utils/billingPeriod';

interface CreateBillModalProps {
  open: boolean;
  confirmLoading: boolean;
  editingBill?: InvoiceResponse | null;
  prefillContract?: PendingBillingContract | null;
  onCancel: () => void;
  onSubmit: (dto: CreateInvoiceRequest) => Promise<void>;
  onUpdate?: (
    id: string | number,
    dto: UpdateInvoiceRequest,
    alsoPublish?: boolean
  ) => Promise<void>;
}

const formatLocalIsoDate = (date: Date): string => {
  const y = date.getFullYear();
  const m = String(date.getMonth() + 1).padStart(2, '0');
  const d = String(date.getDate()).padStart(2, '0');
  return `${y}-${m}-${d}`;
};

export const CreateBillModal: React.FC<CreateBillModalProps> = ({
  open,
  confirmLoading,
  editingBill,
  prefillContract,
  onCancel,
  onSubmit,
  onUpdate,
}) => {
  const [form] = Form.useForm();
  const isEditMode = Boolean(editingBill);

  const [selectedContractId, setSelectedContractId] = useState<number | string | null>(null);
  const [dynamicServices, setDynamicServices] = useState<DynamicServiceItem[]>([]);
  const [roomRentPrice, setRoomRentPrice] = useState<number>(0);
  const [adjustments, setAdjustments] = useState<BillAdjustmentItem[]>([]);

  const { contract: selectedContract, isLoading: isContractLoading } =
    useContractDetail(selectedContractId);

  const buildDefaultDynamicItem = (
    cs: ContractServiceItem,
    idx: number,
    tenantCount: number
  ): DynamicServiceItem => {
    const method = cs.billingMethod || 'FIXED_PER_ROOM';
    const price = Number(cs.appliedUnitPrice || 0);
    const prevIdx = cs.lastIndex !== undefined && cs.lastIndex !== null ? Number(cs.lastIndex) : 0;
    let qty = 1;

    if (method === 'METER_INDEX') {
      qty = 0;
    } else if (method === 'FIXED_PER_PERSON') {
      qty = tenantCount > 0 ? tenantCount : 1;
    } else {
      qty = 1;
    }

    return {
      key: `service-${cs.id || idx}-${Date.now()}`,
      contractServiceId: cs.id,
      serviceName: cs.serviceName,
      billingMethod: method,
      unit: cs.unit || (method === 'METER_INDEX' ? 'số' : 'tháng'),
      unitPrice: price,
      previousIndex: method === 'METER_INDEX' ? prevIdx : undefined,
      currentIndex: method === 'METER_INDEX' ? prevIdx : undefined,
      quantity: qty,
      amount: qty * price,
      note: cs.unit,
    };
  };

  // Nạp dữ liệu bảng dịch vụ theo hợp đồng (hoặc merge với dữ liệu cũ khi ở chế độ Chỉnh sửa)
  useEffect(() => {
    if (!open) return;

    if (isEditMode && editingBill) {
      setRoomRentPrice(Number(editingBill.roomPrice ?? selectedContract?.rentPrice ?? 0));

      const billServiceItems = (editingBill.items || []).filter(
        (it) => it.itemType === 'SERVICE' || (!it.itemType && it.contractServiceId != null)
      );
      const contractServices = selectedContract?.services || [];
      const csById = new Map<string, ContractServiceItem>();
      contractServices.forEach((cs) => {
        if (cs.id !== undefined && cs.id !== null) {
          csById.set(String(cs.id), cs);
        }
      });

      const merged: DynamicServiceItem[] = billServiceItems.map((it, idx) => {
        const cs = it.contractServiceId != null ? csById.get(String(it.contractServiceId)) : undefined;
        const method =
          cs?.billingMethod ||
          (it.previousIndex !== undefined && it.previousIndex !== null
            ? 'METER_INDEX'
            : 'FIXED_PER_ROOM');
        const price = Number(cs?.appliedUnitPrice ?? it.unitPrice ?? 0);
        const prevIdx =
          it.previousIndex !== undefined && it.previousIndex !== null
            ? Number(it.previousIndex)
            : Number(cs?.lastIndex ?? 0);
        const curIdx =
          it.currentIndex !== undefined && it.currentIndex !== null
            ? Number(it.currentIndex)
            : undefined;
        const qty =
          method === 'METER_INDEX'
            ? curIdx !== undefined
              ? Math.max(0, curIdx - prevIdx)
              : 0
            : Number(it.quantity ?? 1);

        return {
          key: `edit-service-${it.contractServiceId || idx}-${editingBill.id}`,
          contractServiceId: it.contractServiceId,
          serviceName: cs?.serviceName || it.itemName,
          billingMethod: method,
          unit: cs?.unit || (method === 'METER_INDEX' ? 'số' : 'tháng'),
          unitPrice: price,
          previousIndex: method === 'METER_INDEX' ? prevIdx : undefined,
          currentIndex: method === 'METER_INDEX' ? curIdx : undefined,
          quantity: qty,
          amount: qty * price,
          note: it.note,
        };
      });

      setDynamicServices(merged);
      return;
    }

    if (selectedContract) {
      const rent = Number(selectedContract.rentPrice || 0);
      setRoomRentPrice(rent);

      const contractServices: ContractServiceItem[] = selectedContract.services || [];
      const tenantCount = (selectedContract.tenants || []).filter(
        (t) => Boolean(t.isResident)
      ).length;
      setDynamicServices(
        contractServices.map((cs, idx) => buildDefaultDynamicItem(cs, idx, tenantCount))
      );
    } else {
      setRoomRentPrice(0);
      setDynamicServices([]);
    }
  }, [open, isEditMode, editingBill, selectedContract]);

  // Khởi tạo form khi mở Modal
  useEffect(() => {
    if (!open) return;

    form.resetFields();

    if (editingBill) {
      const billAdjustments: BillAdjustmentItem[] = (editingBill.items || [])
        .filter((it) => it.itemType === 'SURCHARGE' || it.itemType === 'DISCOUNT')
        .map((it, idx) => ({
          id: `edit-adj-${it.id || idx}-${Date.now()}`,
          type: it.itemType === 'DISCOUNT' ? 'DISCOUNT' : 'SURCHARGE',
          reason: it.itemName,
          quantity: Number(it.quantity || 1),
          unitCost:
            Number(it.unitPrice || 0) > 0
              ? Number(it.unitPrice)
              : Number(it.amount || 0),
          unit: 'lần',
        }));

      setSelectedContractId(editingBill.contractId ?? null);
      setAdjustments(billAdjustments);

      form.setFieldsValue({
        contractId: editingBill.contractId,
        billingPeriod: editingBill.billingPeriod,
        dueDate: editingBill.dueDate,
        note: editingBill.note || '',
      });
    } else if (prefillContract) {
      const today = new Date();
      const defaultPeriod = prefillContract.billingPeriod
        || `${String(today.getMonth() + 1).padStart(2, '0')}/${today.getFullYear()}`;
      const due = new Date(today.getFullYear(), today.getMonth(), today.getDate() + 10);
      const defaultDueDate = formatLocalIsoDate(due);

      setSelectedContractId(prefillContract.contractId);
      setAdjustments([]);

      form.setFieldsValue({
        contractId: prefillContract.contractId,
        billingPeriod: defaultPeriod,
        dueDate: defaultDueDate,
        note: '',
      });
    } else {
      const today = new Date();
      const defaultPeriod = `${String(today.getMonth() + 1).padStart(2, '0')}/${today.getFullYear()}`;
      const due = new Date(today.getFullYear(), today.getMonth(), today.getDate() + 10);
      const defaultDueDate = formatLocalIsoDate(due);

      setSelectedContractId(null);
      setAdjustments([]);

      form.setFieldsValue({
        billingPeriod: defaultPeriod,
        dueDate: defaultDueDate,
        note: '',
      });
    }
  }, [open, editingBill, prefillContract, form]);

  const handleContractSelectChange = (contractId: number | string) => {
    setSelectedContractId(contractId);
  };

  const handleServiceChange = (key: string, value: any) => {
    setDynamicServices((prev) =>
      prev.map((item) => {
        if (item.key !== key) return item;
        const updated = { ...item };

        if (item.billingMethod === 'METER_INDEX') {
          if (value === null || value === undefined || value === '') {
            updated.currentIndex = undefined;
            updated.quantity = 0;
            updated.amount = 0;
          } else {
            const cur = Number(value);
            const prevIdx = Number(item.previousIndex || 0);
            updated.currentIndex = cur;
            updated.quantity = Math.max(0, cur - prevIdx);
            updated.amount = updated.quantity * Number(updated.unitPrice || 0);
          }
        } else {
          const qty = value !== null && value !== undefined ? Number(value) : 0;
          updated.quantity = qty;
          updated.amount = qty * Number(updated.unitPrice || 0);
        }

        return updated;
      })
    );
  };

  const handleRemoveService = (key: string) => {
    setDynamicServices((prev) => prev.filter((s) => s.key !== key));
  };

  // Danh sách dịch vụ của hợp đồng đang bị bỏ bớt (có thể thêm lại dễ dàng)
  const removedContractServices = useMemo(() => {
    if (!selectedContract?.services) return [];
    const activeIds = new Set(
      dynamicServices.map((d) => String(d.contractServiceId))
    );
    return selectedContract.services.filter((cs) => !activeIds.has(String(cs.id)));
  }, [selectedContract, dynamicServices]);

  const handleRestoreService = (csId: number | string) => {
    const cs = selectedContract?.services?.find((s) => String(s.id) === String(csId));
    if (!cs) return;
    const tenantCount = (selectedContract?.tenants || []).filter(
      (t) => Boolean(t.isResident)
    ).length;
    setDynamicServices((prev) => [
      ...prev,
      buildDefaultDynamicItem(cs, prev.length, tenantCount),
    ]);
  };

  const handleAddAdjustment = (type: 'SURCHARGE' | 'DISCOUNT') => {
    const newItem: BillAdjustmentItem = {
      id: `adj-${Date.now()}-${Math.random().toString(36).substring(2, 7)}`,
      type,
      reason: '',
      quantity: 1,
      unitCost: 0,
      unit: 'lần',
    };
    setAdjustments((prev) => [...prev, newItem]);
  };

  const handleRemoveAdjustment = (id: string) => {
    setAdjustments((prev) => prev.filter((item) => item.id !== id));
  };

  const handleAdjustmentChange = (
    id: string,
    field: keyof BillAdjustmentItem,
    value: any
  ) => {
    setAdjustments((prev) =>
      prev.map((item) => (item.id === id ? { ...item, [field]: value } : item))
    );
  };

  const servicesTotal = useMemo(() => {
    return dynamicServices.reduce((acc, cur) => acc + (cur.amount || 0), 0);
  }, [dynamicServices]);

  const totalSurcharge = useMemo(() => {
    return adjustments
      .filter((a) => a.type === 'SURCHARGE')
      .reduce((acc, cur) => acc + Number(cur.quantity || 0) * Number(cur.unitCost || 0), 0);
  }, [adjustments]);

  const totalDiscount = useMemo(() => {
    return adjustments
      .filter((a) => a.type === 'DISCOUNT')
      .reduce((acc, cur) => acc + Number(cur.quantity || 0) * Number(cur.unitCost || 0), 0);
  }, [adjustments]);

  const grandTotal = useMemo(() => {
    return Math.max(0, roomRentPrice + servicesTotal + totalSurcharge - totalDiscount);
  }, [roomRentPrice, servicesTotal, totalSurcharge, totalDiscount]);

  const buildAdjustmentsPayload = (): InvoiceAdjustmentRequest[] | null => {
    for (let i = 0; i < adjustments.length; i++) {
      const adj = adjustments[i];
      const label = adj.type === 'SURCHARGE' ? 'phụ thu' : 'giảm tiền';
      if (!adj.reason || !adj.reason.trim()) {
        message.warning(`Vui lòng nhập nguyên nhân cho khoản ${label} thứ ${i + 1}!`);
        return null;
      }
      if (!adj.unitCost || adj.unitCost <= 0) {
        message.warning(`Vui lòng nhập đơn giá lớn hơn 0 cho khoản ${label}: "${adj.reason}"!`);
        return null;
      }
    }

    return adjustments.map((adj) => {
      const qty = Number(adj.quantity || 1);
      const cost = Math.abs(Number(adj.unitCost || 0));
      const unit = adj.unit?.trim() || 'lần';

      return {
        type: adj.type,
        reason: adj.reason.trim(),
        quantity: qty,
        unitPrice: cost,
        amount: qty * cost,
        note: `${qty} ${unit} x ${cost.toLocaleString()} đ`,
      };
    });
  };

  const validateMeterServicesIfFinalizing = (mustHaveReadings: boolean): boolean => {
    for (const item of dynamicServices) {
      if (item.billingMethod === 'METER_INDEX') {
        if (mustHaveReadings && (item.currentIndex === undefined || item.currentIndex === null)) {
          message.warning(`Vui lòng nhập chỉ số mới cho dịch vụ: ${item.serviceName}`);
          return false;
        }
        if (
          item.currentIndex !== undefined &&
          item.currentIndex !== null &&
          item.previousIndex !== undefined &&
          item.currentIndex < item.previousIndex
        ) {
          message.warning(
            `Chỉ số mới của ${item.serviceName} (${item.currentIndex}) không được nhỏ hơn chỉ số cũ (${item.previousIndex})`
          );
          return false;
        }
      }
    }
    return true;
  };

  const handleCreateFinish = async (isDraft: boolean) => {
    try {
      const values = await form.validateFields();
      if (!selectedContractId || !selectedContract) {
        message.warning('Vui lòng chọn hợp đồng thuê để lập hóa đơn!');
        return;
      }

      if (!validateMeterServicesIfFinalizing(!isDraft)) {
        return;
      }

      const adjustmentDtos = buildAdjustmentsPayload();
      if (!adjustmentDtos) return;

      const payload: CreateInvoiceRequest = {
        contractId: Number(selectedContract.id),
        billingPeriod: values.billingPeriod.trim(),
        dueDate: values.dueDate,
        isDraft,
        note: values.note?.trim() || undefined,
        items: dynamicServices.map((item) => ({
          contractServiceId: Number(item.contractServiceId),
          currentIndex:
            item.billingMethod === 'METER_INDEX' && item.currentIndex !== undefined
              ? Number(item.currentIndex)
              : undefined,
          quantity:
            item.billingMethod !== 'METER_INDEX' && item.quantity !== undefined
              ? Number(item.quantity)
              : undefined,
        })),
        adjustments: adjustmentDtos,
      };

      await onSubmit(payload);
    } catch (err: any) {
      if (err && !err.isAxiosError && !err.errorFields && err.message) {
        message.warning(err.message);
      }
    }
  };

  const handleUpdateFinish = async (alsoPublish: boolean) => {
    if (!editingBill || !onUpdate) return;
    try {
      const values = await form.validateFields();
      const willBeFinal = editingBill.status !== 'DRAFT' || alsoPublish;

      if (!validateMeterServicesIfFinalizing(willBeFinal)) {
        return;
      }

      const adjustmentDtos = buildAdjustmentsPayload();
      if (!adjustmentDtos) return;

      const dto: UpdateInvoiceRequest = {
        dueDate: values.dueDate,
        note: values.note?.trim() ?? '',
        items: dynamicServices.map((item) => ({
          contractServiceId: Number(item.contractServiceId),
          currentIndex:
            item.billingMethod === 'METER_INDEX' && item.currentIndex !== undefined
              ? Number(item.currentIndex)
              : undefined,
          quantity:
            item.billingMethod !== 'METER_INDEX' && item.quantity !== undefined
              ? Number(item.quantity)
              : undefined,
        })),
        adjustments: adjustmentDtos,
      };

      await onUpdate(editingBill.id, dto, alsoPublish);
    } catch (err: any) {
      if (err && !err.isAxiosError && !err.errorFields && err.message) {
        message.warning(err.message);
      }
    }
  };

  return (
    <Modal
      title={
        isEditMode && editingBill
          ? editingBill.status === 'DRAFT'
            ? `Chỉnh sửa bản nháp hóa đơn ${editingBill.id}`
            : `Điều chỉnh hóa đơn ${editingBill.id}`
          : 'Lập hóa đơn thu tiền'
      }
      open={open}
      onCancel={onCancel}
      width={960}
      footer={
        <div className="flex flex-col sm:flex-row items-center justify-between gap-3 pt-2">
          <div className="text-stay-text-secondary flex items-center gap-1.5" />
          <div className="flex items-center gap-2">
            <Button onClick={onCancel} disabled={confirmLoading}>
              Đóng
            </Button>

            {isEditMode && editingBill ? (
              editingBill.status === 'DRAFT' ? (
                <>
                  <Button
                    variant="outline"
                    loading={confirmLoading}
                    onClick={() => handleUpdateFinish(false)}
                  >
                    Lưu bản nháp
                  </Button>
                  <Button
                    variant="primary"
                    loading={confirmLoading}
                    onClick={() => handleUpdateFinish(true)}
                  >
                    Lưu &amp; Ban hành
                  </Button>
                </>
              ) : (
                <Button
                  variant="primary"
                  loading={confirmLoading}
                  onClick={() => handleUpdateFinish(false)}
                >
                  Lưu thay đổi
                </Button>
              )
            ) : (
              <>
                <Tooltip title="Lưu nháp để chỉnh sửa sau, khách thuê chưa nhận được thông báo cước">
                  <Button
                    variant="outline"
                    loading={confirmLoading}
                    onClick={() => handleCreateFinish(true)}
                  >
                    Lưu bản nháp
                  </Button>
                </Tooltip>
                <Button
                  variant="primary"
                  loading={confirmLoading}
                  onClick={() => handleCreateFinish(false)}
                >
                  Lập hóa đơn
                </Button>
              </>
            )}
          </div>
        </div>
      }
    >
      <Form
        form={form}
        layout="vertical"
        className="mt-4 space-y-4"
        onValuesChange={(changed) => {
          if (changed.contractId && !isEditMode) {
            handleContractSelectChange(changed.contractId);
          }
        }}
      >
        {/* SECTION 1: HỢP ĐỒNG & THỜI HẠN */}
        <div className="space-y-3">
          {!isEditMode && prefillContract && (
            <Form.Item name="contractId" hidden noStyle>
              <Input />
            </Form.Item>
          )}
          <div className="grid grid-cols-1 md:grid-cols-3 gap-3">
            {isEditMode && editingBill ? (
              <Form.Item
                label={<span className="text-stay-text">Hợp đồng &amp; Phòng</span>}
                className="mb-0"
              >
                <Input
                  value={`HĐ ${editingBill.contractId || '—'} - ${editingBill.room?.name || 'Phòng'}`}
                  disabled
                  className="h-9"
                />
              </Form.Item>
            ) : prefillContract ? (
              <Form.Item
                label={<span className="text-stay-text">Hợp đồng &amp; Phòng</span>}
                className="mb-0"
              >
                <Input
                  value={`HĐ ${prefillContract.contractId} - ${prefillContract.roomName}${prefillContract.representativeName ? ` • ${prefillContract.representativeName}` : ''}`}
                  disabled
                  className="h-9"
                />
              </Form.Item>
            ) : (
              <Form.Item
                label={<span className="text-stay-text">Hợp đồng thuê phòng</span>}
                name="contractId"
                rules={[{ required: true, message: 'Vui lòng chọn hợp đồng thuê' }]}
                className="mb-0"
              >
                <Select.Infinite
                  useQueryHook={useContracts}
                  params={{ status: 'ACTIVE' }}
                  pageSize={10}
                  showSearch
                  placeholder="Chọn hợp đồng thuê..."
                  className="w-full h-9"
                  mapOption={(c: any) => ({
                    label: `HĐ ${c.id} - ${c.room?.name || 'Phòng ' + c.id}${c.room?.buildingName ? ` (${c.room.buildingName})` : ''} • ${c.representativeTenant?.tenant?.fullName || 'Khách thuê'} • ${(c.rentPrice || 0).toLocaleString()} đ`,
                    value: c.id,
                  })}
                />
              </Form.Item>
            )}

            <Form.Item
              label={<span className="text-stay-text">Kỳ cước hóa đơn</span>}
              name="billingPeriod"
              rules={[{ required: true, message: 'Vui lòng chọn kỳ cước' }]}
              getValueProps={(val) => ({ value: parseBillingPeriod(val) })}
              getValueFromEvent={(date) => formatBillingPeriod(date)}
              className="mb-0"
            >
              <DatePicker
                picker="month"
                format="MM/YYYY"
                allowClear={false}
                placeholder="Chọn tháng/năm"
                disabled={isEditMode}
                className="h-9! rounded-[8px]!"
              />
            </Form.Item>

            <Form.Item
              label={<span className="text-stay-text">Hạn nộp tiền</span>}
              name="dueDate"
              rules={[{ required: true, message: 'Chọn hạn nộp' }]}
              className="mb-0"
            >
              <Input type="date" className="h-9" />
            </Form.Item>
          </div>
        </div>

        {/* THÔNG TIN HỢP ĐỒNG & KHÁCH THUÊ */}
        {isContractLoading ? (
          <div className="p-3.5 rounded-xl bg-stay-card-bg border border-stay-border flex items-center justify-center gap-2 text-sm text-stay-text-secondary">
            <Spin size="small" />
            <span>Đang tải chi tiết hợp đồng...</span>
          </div>
        ) : selectedContract ? (
          <div className="p-3.5 rounded-xl bg-stay-card-bg border border-stay-border grid grid-cols-1 sm:grid-cols-4 gap-3 text-sm">
            <div>
              <span className="text-stay-text-secondary block mb-0.5">Phòng &amp; Khu trọ:</span>
              <span className="font-medium text-stay-text">
                {selectedContract.room?.name || `Phòng ${selectedContract.id}`}
              </span>
              {selectedContract.room?.buildingName && (
                <span className="font-normal text-stay-text-secondary text-xs block">
                  {selectedContract.room.buildingName}
                </span>
              )}
            </div>
            <div>
              <span className="text-stay-text-secondary block mb-0.5">Đại diện:</span>
              <span className="font-medium text-stay-text block truncate">
                {selectedContract.representativeTenant?.tenant?.fullName || '—'}
              </span>
              {selectedContract.representativeTenant?.tenant?.phone && (
                <span className="text-stay-text-secondary text-xs block mt-0.5">
                  {selectedContract.representativeTenant.tenant.phone}
                </span>
              )}
            </div>
            <div>
              <span className="text-stay-text-secondary block mb-0.5">Thời hạn hợp đồng:</span>
              <span className="font-medium text-stay-text block">
                {selectedContract.startDate} → {selectedContract.endDate}
              </span>
            </div>
            <div>
              <span className="text-stay-text-secondary block mb-0.5">Tiền thuê phòng:</span>
              <span className="font-semibold text-stay-text">
                {roomRentPrice.toLocaleString()} đ/tháng
              </span>
            </div>
          </div>
        ) : !isEditMode ? (
          <div className="p-3.5 rounded-xl border border-dashed border-stay-border bg-stay-bg-app text-center text-sm text-stay-text-secondary">
            Vui lòng chọn hợp đồng để nạp thông tin phòng và bảng dịch vụ.
          </div>
        ) : null}

        {/* SECTION 2: BẢNG DỊCH VỤ THEO HỢP ĐỒNG */}
        <div className="space-y-2 pt-4 border-t border-stay-border-subtle">
          <div className="flex items-center justify-between gap-2 flex-wrap">
            <div className="flex items-center gap-1.5">
              <span className="text-sm font-semibold text-stay-text block">
                Dịch vụ hợp đồng
              </span>
              <Tooltip title="Chỉ số điện/nước và phí dịch vụ cố định được tải từ hợp đồng thuê phòng">
                <HelpCircle className="w-3.5 h-3.5 text-stay-text-muted hover:text-stay-primary cursor-pointer inline" />
              </Tooltip>
            </div>

            {removedContractServices.length > 0 && (
              <Select
                value={undefined}
                placeholder="+ Thêm lại dịch vụ hợp đồng"
                onChange={(val) => {
                  if (val !== undefined && val !== null) {
                    handleRestoreService(val as string | number);
                  }
                }}
                className="w-56 h-8"
                options={removedContractServices
                  .filter((cs) => cs.id !== undefined)
                  .map((cs) => ({
                    label: cs.serviceName,
                    value: cs.id as string | number,
                  }))}
              />
            )}
          </div>

          {dynamicServices.length === 0 ? (
            <div className="p-3.5 rounded-xl border border-dashed border-stay-border bg-stay-card-bg text-center text-stay-text-secondary text-sm">
              Hợp đồng này không có dịch vụ tiện ích nào được áp dụng trong kỳ hóa đơn.
            </div>
          ) : (
            <div className="rounded-xl border border-stay-border overflow-hidden bg-stay-card-bg">
              <table className="w-full text-left border-collapse text-sm">
                <thead className="bg-stay-bg-app text-stay-text-secondary border-b border-stay-border text-sm font-semibold">
                  <tr>
                    <th className="p-2.5 pl-3">Dịch vụ</th>
                    <th className="p-2.5 text-right w-28">Đơn giá</th>
                    <th className="p-2.5 text-center w-24">Chỉ số cũ</th>
                    <th className="p-2.5 text-center w-36">Chỉ số mới / SL</th>
                    <th className="p-2.5 text-center w-24">Sử dụng</th>
                    <th className="p-2.5 text-right w-32">Thành tiền</th>
                    <th className="p-2.5 text-center w-10 pr-3"></th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-stay-border text-stay-text">
                  {dynamicServices.map((svc) => (
                    <tr key={svc.key} className="hover:bg-stay-bg-app/40 transition-colors">
                      <td className="p-2.5 pl-3">
                        <p className="font-medium text-stay-text m-0">{svc.serviceName}</p>
                        <p className="text-xs text-stay-text-secondary m-0">
                          {svc.billingMethod === 'METER_INDEX'
                            ? 'Theo công tơ'
                            : svc.billingMethod === 'FIXED_PER_PERSON'
                              ? 'Theo người'
                              : svc.billingMethod === 'FIXED_PER_UNIT'
                                ? 'Theo số lượng'
                                : 'Cố định / phòng'}
                        </p>
                      </td>

                      <td className="p-2.5 text-right whitespace-nowrap text-stay-text-secondary">
                        {svc.unitPrice.toLocaleString()} đ/{svc.unit}
                      </td>

                      <td className="p-2.5 text-center whitespace-nowrap">
                        {svc.billingMethod === 'METER_INDEX' ? (
                          <span className="px-2 py-0.5 rounded bg-stay-bg-app border border-stay-border font-semibold text-stay-text">
                            {svc.previousIndex ?? 0}
                          </span>
                        ) : (
                          <span className="text-stay-text-muted">-</span>
                        )}
                      </td>

                      <td className="p-2.5 text-center">
                        {svc.billingMethod === 'METER_INDEX' ? (
                          <InputNumber
                            min={svc.previousIndex ?? 0}
                            value={svc.currentIndex}
                            onChange={(val) => handleServiceChange(svc.key, val)}
                            className="w-full h-8 font-bold text-center"
                            placeholder="Số mới"
                          />
                        ) : svc.billingMethod === 'FIXED_PER_ROOM' ? (
                          <span className="text-xs text-stay-text-secondary">1 phòng</span>
                        ) : (
                          <InputNumber
                            min={0}
                            value={svc.quantity}
                            onChange={(val) => handleServiceChange(svc.key, val)}
                            className="w-full h-8 font-bold text-center"
                          />
                        )}
                      </td>

                      <td className="p-2.5 text-center whitespace-nowrap text-stay-text tabular-nums">
                        {svc.quantity}
                      </td>

                      <td className="p-2.5 text-right whitespace-nowrap font-bold text-stay-text tabular-nums">
                        {svc.amount.toLocaleString()} đ
                      </td>

                      <td className="p-2.5 text-center pr-3">
                        <Button
                          size="small"
                          type="text"
                          danger
                          icon={<Trash2 className="w-3.5 h-3.5" />}
                          onClick={() => handleRemoveService(svc.key)}
                          title="Bỏ dịch vụ này khỏi hóa đơn"
                          className="rounded-lg hover:bg-rose-500/10"
                        />
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>

        {/* SECTION 3: BẢNG PHỤ THU & GIẢM TRỪ */}
        <div className="space-y-2 pt-4 border-t border-stay-border-subtle">
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-1.5">
              <h3 className="text-sm font-semibold text-stay-text m-0">
                Phụ thu &amp; giảm trừ
              </h3>
              <Tooltip title="Thêm khoản phát sinh ngoài hợp đồng như tiền thẻ xe, làm chìa khóa hoặc chiết khấu">
                <HelpCircle className="w-3.5 h-3.5 text-stay-text-muted hover:text-stay-primary cursor-pointer inline" />
              </Tooltip>
            </div>

            {adjustments.length > 0 && (
              <div className="flex items-center gap-2">
                <Button
                  size="small"
                  variant="outline"
                  icon={<Plus className="w-3.5 h-3.5" />}
                  onClick={() => handleAddAdjustment('SURCHARGE')}
                  className="rounded-lg"
                >
                  Phụ thu
                </Button>
                <Button
                  size="small"
                  variant="outline"
                  icon={<Minus className="w-3.5 h-3.5" />}
                  onClick={() => handleAddAdjustment('DISCOUNT')}
                  className="rounded-lg"
                >
                  Giảm trừ
                </Button>
              </div>
            )}
          </div>

          {adjustments.length === 0 ? (
            <div className="p-4 rounded-xl border border-dashed border-stay-border bg-stay-card-bg flex flex-col items-center justify-center gap-2.5 text-center">
              <span className="text-stay-text-secondary text-xs">
                Chưa có phụ thu hoặc giảm trừ nào.
              </span>
              <div className="flex items-center gap-2">
                <Button
                  size="small"
                  variant="outline"
                  icon={<Plus className="w-3.5 h-3.5" />}
                  onClick={() => handleAddAdjustment('SURCHARGE')}
                  className="rounded-lg"
                >
                  Phụ thu
                </Button>
                <Button
                  size="small"
                  variant="outline"
                  icon={<Minus className="w-3.5 h-3.5" />}
                  onClick={() => handleAddAdjustment('DISCOUNT')}
                  className="rounded-lg"
                >
                  Giảm trừ
                </Button>
              </div>
            </div>
          ) : (
            <div className="rounded-xl border border-stay-border overflow-hidden bg-stay-card-bg">
              <table className="w-full text-left border-collapse text-sm">
                <thead className="bg-stay-bg-app text-stay-text-secondary border-b border-stay-border text-sm font-semibold">
                  <tr>
                    <th className="p-2.5 pl-3 w-28 text-center">Loại</th>
                    <th className="p-2.5">Nguyên nhân / Nội dung</th>
                    <th className="p-2.5 text-center w-20">SL</th>
                    <th className="p-2.5 text-center w-24">Đơn vị</th>
                    <th className="p-2.5 text-right w-36">Đơn giá (VNĐ)</th>
                    <th className="p-2.5 text-right w-32">Thành tiền</th>
                    <th className="p-2.5 text-center w-10 pr-3"></th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-stay-border text-stay-text">
                  {adjustments.map((adj) => {
                    const isSurcharge = adj.type === 'SURCHARGE';
                    const rowTotal = Number(adj.quantity || 1) * Number(adj.unitCost || 0);

                    return (
                      <tr key={adj.id} className="hover:bg-stay-bg-app/40 transition-colors">
                        <td className="p-2.5 pl-3 text-center">
                          <span
                            className={`inline-flex items-center rounded-md border px-2 py-0.5 text-xs font-medium ${
                              isSurcharge
                                ? 'bg-stay-primary-subtle text-stay-primary border-stay-primary/20'
                                : 'bg-stay-bg-app text-stay-text-secondary border-stay-border'
                            }`}
                          >
                            {isSurcharge ? 'Phụ thu' : 'Giảm trừ'}
                          </span>
                        </td>

                        <td className="p-2.5">
                          <Input
                            placeholder={
                              isSurcharge
                                ? 'Nguyên nhân phụ thu (vd: Thẻ xe, sửa khóa...)'
                                : 'Lý do giảm trừ (vd: Giảm giá lễ, bù tiền điện...)'
                            }
                            value={adj.reason}
                            onChange={(e) => handleAdjustmentChange(adj.id, 'reason', e.target.value)}
                            className="w-full h-8"
                          />
                        </td>

                        <td className="p-2.5 text-center">
                          <InputNumber
                            min={1}
                            value={adj.quantity}
                            onChange={(val) => handleAdjustmentChange(adj.id, 'quantity', val || 1)}
                            className="w-full h-8 font-bold text-center"
                          />
                        </td>

                        <td className="p-2.5 text-center">
                          <Input
                            placeholder="lần"
                            value={adj.unit}
                            onChange={(e) => handleAdjustmentChange(adj.id, 'unit', e.target.value)}
                            className="w-full h-8 text-center"
                          />
                        </td>

                        <td className="p-2.5 text-right">
                          <InputNumber
                            min={0}
                            step={10000}
                            value={adj.unitCost}
                            onChange={(val) => handleAdjustmentChange(adj.id, 'unitCost', val || 0)}
                            formatter={(val) => `${val}`.replace(/\B(?=(\d{3})+(?!\d))/g, ',')}
                            parser={(val) => (val ? Number(val.replace(/,/g, '')) : 0) as any}
                            placeholder="0"
                            className="w-full h-8 font-bold text-right"
                          />
                        </td>

                        <td
                          className={`p-2.5 text-right whitespace-nowrap font-bold ${isSurcharge ? 'text-stay-text' : 'text-rose-600'
                            }`}
                        >
                          {isSurcharge ? '+' : '-'} {rowTotal.toLocaleString()} đ
                        </td>

                        <td className="p-2.5 text-center pr-3">
                          <Button
                            size="small"
                            type="text"
                            danger
                            icon={<Trash2 className="w-3.5 h-3.5" />}
                            onClick={() => handleRemoveAdjustment(adj.id)}
                            title="Xóa dòng này"
                            className="rounded-lg hover:bg-rose-500/10"
                          />
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          )}
        </div>

        {/* GHI CHÚ HÓA ĐƠN */}
        <div className="pt-2 border-t border-stay-border-subtle">
          <Form.Item
            label={<span className="text-sm font-semibold text-stay-text">Ghi chú hóa đơn</span>}
            name="note"
            className="mb-0"
          >
            <Input.TextArea
              rows={2}
              maxLength={500}
              showCount
              placeholder="Nhập ghi chú gửi khách thuê (ví dụ: thông tin chuyển khoản, lưu ý chỉ số điện nước...)"
            />
          </Form.Item>
        </div>

        {/* SECTION 4: TỔNG KẾT CHI PHÍ */}
        <div className="p-3.5 rounded-xl bg-stay-card-bg border border-stay-border space-y-2 text-[14px]">
          <div className="flex justify-between items-center text-stay-text-secondary">
            <span>Tiền thuê phòng:</span>
            <span className="font-semibold text-stay-text">{roomRentPrice.toLocaleString()} đ</span>
          </div>
          {servicesTotal > 0 && (
            <div className="flex justify-between items-center text-stay-text-secondary">
              <span>Tiền dịch vụ:</span>
              <span className="font-semibold text-stay-text">{servicesTotal.toLocaleString()} đ</span>
            </div>
          )}
          {totalSurcharge > 0 && (
            <div className="flex justify-between items-center text-stay-text-secondary">
              <span>Phụ thu phát sinh:</span>
              <span className="font-semibold text-stay-text">+{totalSurcharge.toLocaleString()} đ</span>
            </div>
          )}
          {totalDiscount > 0 && (
            <div className="flex justify-between items-center text-stay-text-secondary">
              <span>Giảm trừ:</span>
              <span className="font-semibold text-stay-text">-{totalDiscount.toLocaleString()} đ</span>
            </div>
          )}
          <div className="pt-2.5 border-t border-stay-border flex justify-between items-center">
            <span className="font-bold text-stay-text text-[14px]">TỔNG TIỀN HÓA ĐƠN:</span>
            <span className="text-[16px] font-bold text-stay-text tabular-nums">
              {grandTotal.toLocaleString()} VNĐ
            </span>
          </div>
        </div>
      </Form>
    </Modal>
  );
};
