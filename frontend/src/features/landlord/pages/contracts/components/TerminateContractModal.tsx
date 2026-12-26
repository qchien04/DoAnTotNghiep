import React, { useEffect, useMemo, useRef, useState } from 'react';
import { Modal, Select, Input, Button, StatusBadge } from '@/shared/components';
import { Checkbox, InputNumber, Spin, Tooltip } from 'antd';
import { HelpCircle, FileText, Plus, Minus, Trash2, AlertTriangle, Info } from 'lucide-react';
import {
  ContractServiceItem,
  InvoiceAdjustmentRequest,
  RentalContract,
  TerminateContractDto,
} from '@/shared/types/landlord';
import { useTerminationPreview } from '@/shared/hooks';
import { message } from '@/shared/components';

interface TerminateContractModalProps {
  open: boolean;
  contract: RentalContract | null;
  confirmLoading: boolean;
  onCancel: () => void;
  onSubmit: (contractId: string | number, dto: TerminateContractDto) => Promise<void>;
}

interface DynamicServiceRow {
  key: string;
  contractServiceId: string | number;
  serviceName: string;
  unit: string;
  billingMethod: string;
  unitPrice: number;
  previousIndex: number;
  currentIndex: number;
  quantity: number;
  amount: number;
}

interface AdjustmentRow {
  id: string;
  type: 'SURCHARGE' | 'DISCOUNT';
  reason: string;
  quantity: number;
  unit: string;
  unitCost: number;
}

export const TerminateContractModal: React.FC<TerminateContractModalProps> = ({
  open,
  contract,
  confirmLoading,
  onCancel,
  onSubmit,
}) => {
  const { preview, isLoading: isPreviewLoading } = useTerminationPreview(
    open && contract?.id ? contract.id : undefined,
    open && Boolean(contract?.id)
  );

  const [dynamicServices, setDynamicServices] = useState<DynamicServiceRow[]>([]);
  const [adjustments, setAdjustments] = useState<AdjustmentRow[]>([]);
  const [note, setNote] = useState('');
  const [alreadyRefunded, setAlreadyRefunded] = useState(false);
  const initializedContractRef = useRef<string | number | null>(null);

  const sourceServices: ContractServiceItem[] = useMemo(
    () => preview?.services ?? contract?.services ?? [],
    [preview?.services, contract?.services]
  );

  useEffect(() => {
    if (!open || !contract) {
      initializedContractRef.current = null;
      return;
    }

    if (isPreviewLoading) return;
    if (initializedContractRef.current === contract.id) return;
    initializedContractRef.current = contract.id;

    const residentCount = Math.max(1, Number(preview?.residentCount || 1));
    const rows: DynamicServiceRow[] = sourceServices.map((cs) => {
      const method = cs.billingMethod || 'FIXED_PER_ROOM';
      const unitPrice = Number(cs.appliedUnitPrice || 0);
      const prevIdx = Number(cs.lastIndex ?? 0);
      const defaultQty =
        method === 'METER_INDEX'
          ? 0
          : method === 'FIXED_PER_PERSON'
            ? residentCount
            : method === 'FIXED_PER_ROOM'
              ? 1
              : 1;

      return {
        key: String(cs.id),
        contractServiceId: cs.id!,
        serviceName: cs.serviceName,
        unit: cs.unit,
        billingMethod: method,
        unitPrice,
        previousIndex: prevIdx,
        currentIndex: prevIdx,
        quantity: defaultQty,
        amount: defaultQty * unitPrice,
      };
    });

    setDynamicServices(rows);
    setAdjustments([]);
    setNote('');
    setAlreadyRefunded(false);
  }, [open, contract, isPreviewLoading, preview?.residentCount, sourceServices]);

  const removedServices = useMemo(() => {
    const activeIds = new Set(dynamicServices.map((d) => String(d.contractServiceId)));
    return sourceServices.filter((cs) => cs.id !== undefined && !activeIds.has(String(cs.id)));
  }, [sourceServices, dynamicServices]);

  const handleServiceChange = (key: string, val: number | null) => {
    setDynamicServices((prev) =>
      prev.map((row) => {
        if (row.key !== key) return row;
        if (row.billingMethod === 'METER_INDEX') {
          const nextIdx = Number(val ?? row.previousIndex);
          const consumed = Math.max(0, nextIdx - row.previousIndex);
          return {
            ...row,
            currentIndex: nextIdx,
            quantity: consumed,
            amount: consumed * row.unitPrice,
          };
        }
        const nextQty = Math.max(0, Number(val ?? 0));
        return {
          ...row,
          quantity: nextQty,
          amount: nextQty * row.unitPrice,
        };
      })
    );
  };

  const handleRemoveService = (key: string) => {
    setDynamicServices((prev) => prev.filter((row) => row.key !== key));
  };

  const handleRestoreService = (csId: string | number) => {
    const cs = sourceServices.find((s) => String(s.id) === String(csId));
    if (!cs) return;
    const residentCount = Math.max(1, Number(preview?.residentCount || 1));
    const method = cs.billingMethod || 'FIXED_PER_ROOM';
    const unitPrice = Number(cs.appliedUnitPrice || 0);
    const prevIdx = Number(cs.lastIndex ?? 0);
    const defaultQty =
      method === 'METER_INDEX' ? 0 : method === 'FIXED_PER_PERSON' ? residentCount : 1;

    setDynamicServices((prev) => [
      ...prev,
      {
        key: String(cs.id),
        contractServiceId: cs.id!,
        serviceName: cs.serviceName,
        unit: cs.unit,
        billingMethod: method,
        unitPrice,
        previousIndex: prevIdx,
        currentIndex: prevIdx,
        quantity: defaultQty,
        amount: defaultQty * unitPrice,
      },
    ]);
  };

  const handleAddAdjustment = (type: 'SURCHARGE' | 'DISCOUNT') => {
    setAdjustments((prev) => [
      ...prev,
      {
        id: `adj-${Date.now()}-${Math.random().toString(36).substring(2, 7)}`,
        type,
        reason: '',
        quantity: 1,
        unit: 'lần',
        unitCost: 0,
      },
    ]);
  };

  const handleAdjustmentChange = (id: string, field: keyof AdjustmentRow, val: any) => {
    setAdjustments((prev) => prev.map((a) => (a.id === id ? { ...a, [field]: val } : a)));
  };

  const handleRemoveAdjustment = (id: string) => {
    setAdjustments((prev) => prev.filter((a) => a.id !== id));
  };

  const servicesTotal = useMemo(
    () => dynamicServices.reduce((sum, s) => sum + Number(s.amount || 0), 0),
    [dynamicServices]
  );

  const totalSurcharge = useMemo(
    () =>
      adjustments
        .filter((a) => a.type === 'SURCHARGE')
        .reduce((sum, a) => sum + Number(a.quantity || 1) * Number(a.unitCost || 0), 0),
    [adjustments]
  );

  const totalDiscount = useMemo(
    () =>
      adjustments
        .filter((a) => a.type === 'DISCOUNT')
        .reduce((sum, a) => sum + Number(a.quantity || 1) * Number(a.unitCost || 0), 0),
    [adjustments]
  );

  const grandTotal = Math.max(0, servicesTotal + totalSurcharge - totalDiscount);
  const depositAmount = Number(preview?.depositAmount ?? contract?.depositAmount ?? 0);
  const refundAmount = Math.max(0, depositAmount - grandTotal);
  const owedAmount = Math.max(0, grandTotal - depositAmount);
  const isBlocked = Boolean(preview && !preview.canTerminate);

  const handleConfirm = async () => {
    if (!contract || isBlocked) return;

    for (const svc of dynamicServices) {
      if (svc.billingMethod === 'METER_INDEX' && svc.currentIndex < svc.previousIndex) {
        message.warning(
          `Chỉ số mới của ${svc.serviceName} (${svc.currentIndex}) không được nhỏ hơn chỉ số cũ (${svc.previousIndex}).`
        );
        return;
      }
    }

    const adjustmentDtos: InvoiceAdjustmentRequest[] = [];
    for (const adj of adjustments) {
      const reason = adj.reason.trim();
      const qty = Math.max(1, Number(adj.quantity || 1));
      const unitPrice = Math.max(0, Number(adj.unitCost || 0));
      if (!reason && unitPrice > 0) {
        message.warning('Vui lòng nhập nội dung cho khoản phụ thu hoặc giảm trừ.');
        return;
      }
      if (!reason && unitPrice === 0) continue;
      adjustmentDtos.push({
        type: adj.type,
        reason,
        quantity: qty,
        unitPrice,
        amount: qty * unitPrice,
        note: `${qty} ${adj.unit.trim() || 'lần'} x ${unitPrice.toLocaleString()} đ`,
      });
    }

    const dto: TerminateContractDto = {
      items: dynamicServices.map((s) => ({
        contractServiceId: Number(s.contractServiceId),
        currentIndex: s.billingMethod === 'METER_INDEX' ? Number(s.currentIndex) : undefined,
        quantity: s.billingMethod !== 'METER_INDEX' ? Number(s.quantity) : undefined,
      })),
      adjustments: adjustmentDtos,
      alreadyRefunded: refundAmount > 0 ? alreadyRefunded : false,
      note: note.trim() || undefined,
    };

    try {
      await onSubmit(contract.id, dto);
    } catch {
      // Handled in mutation hook
    }
  };

  return (
    <Modal
      title={
        <div className="flex items-center gap-2">
          <FileText className="w-5 h-5 text-rose-500" />
          <span>Thanh lý hợp đồng {contract?.id}</span>
        </div>
      }
      open={open}
      onOk={handleConfirm}
      onCancel={onCancel}
      confirmLoading={confirmLoading}
      okText="Xác nhận thanh lý"
      cancelText="Đóng"
      okButtonProps={{
        disabled: isPreviewLoading || isBlocked,
      }}
      width={920}
    >
      {isPreviewLoading ? (
        <div className="py-12 flex flex-col items-center justify-center gap-2 text-stay-text-secondary">
          <Spin />
          <span className="text-sm">Đang kiểm tra hóa đơn và dịch vụ hợp đồng...</span>
        </div>
      ) : (
        <div className="mt-4 space-y-4">
          {/* Cảnh báo chặn thanh lý nếu còn hóa đơn chưa hoàn tất */}
          {isBlocked && preview && (
            <div className="p-4 rounded-xl bg-rose-50 dark:bg-rose-950/30 border border-rose-200 dark:border-rose-800 space-y-2.5 text-sm">
              <div className="flex items-start gap-2 text-rose-700 dark:text-rose-300 font-semibold">
                <AlertTriangle className="w-4 h-4 shrink-0 mt-0.5" />
                <span>
                  Không thể thanh lý: Hợp đồng vẫn còn {preview.blockingInvoices.length} hóa đơn chưa
                  hoàn tất thanh toán hoặc đang lưu nháp.
                </span>
              </div>
              <div className="rounded-lg border border-rose-500/25 overflow-hidden bg-stay-card-bg">
                <table className="w-full text-left text-xs">
                  <thead className="bg-stay-bg-app text-stay-text-secondary border-b border-stay-border">
                    <tr>
                      <th className="p-2 pl-3">Mã HĐ</th>
                      <th className="p-2">Kỳ cước</th>
                      <th className="p-2">Trạng thái</th>
                      <th className="p-2 text-right pr-3">Còn phải xử lý</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-rose-100 dark:divide-rose-900/50">
                    {preview.blockingInvoices.map((inv) => (
                      <tr key={inv.id}>
                        <td className="p-2 pl-3 font-medium">Mã {inv.id}</td>
                        <td className="p-2">{inv.billingPeriod}</td>
                        <td className="p-2">
                          <StatusBadge status={inv.status} size="sm" />
                        </td>
                        <td className="p-2 text-right pr-3 font-semibold text-rose-600">
                          {(inv.status === 'DRAFT' ? inv.totalAmount : inv.remainingAmount).toLocaleString()} đ
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
              <p className="text-xs text-rose-700/90 dark:text-rose-300/90 m-0">
                Vui lòng thu đủ tiền hoặc hủy hóa đơn nháp ở mục <strong>Hóa đơn</strong> trước khi thực hiện thanh lý.
              </p>
            </div>
          )}

          {/* Nhắc nhẹ nếu tháng hiện tại đã lập hóa đơn định kỳ */}
          {!isBlocked && preview?.monthlyInvoiceExists && (
            <div className="p-3 rounded-xl bg-stay-primary-subtle/50 border border-stay-primary/25 flex items-start gap-2 text-xs text-stay-text">
              <Info className="w-4 h-4 text-stay-primary shrink-0 mt-0.5" />
              <span>
                Tháng hiện tại đã có hóa đơn định kỳ. Nếu các dịch vụ cố định (Wifi, rác...) đã thu trong kỳ rồi, bạn có thể bấm biểu tượng thùng rác để bỏ bớt khỏi hóa đơn thanh lý.
              </span>
            </div>
          )}

          {/* 1. Tóm tắt hợp đồng */}
          <div className="bg-stay-bg-app/40 border border-stay-border rounded-xl p-4 text-sm">
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3">
              <div>
                <span className="text-stay-text-secondary block text-xs mb-0.5">Phòng thuê</span>
                <span className="text-stay-text font-semibold">
                  {preview?.roomName || contract?.room?.name || '—'}
                </span>
                {(preview?.buildingName || contract?.room?.buildingName) && (
                  <span className="text-stay-text-secondary text-xs block">
                    {preview?.buildingName || contract?.room?.buildingName}
                  </span>
                )}
              </div>
              <div>
                <span className="text-stay-text-secondary block text-xs mb-0.5">Đại diện hợp đồng</span>
                <span className="text-stay-text font-medium">
                  {preview?.representativeName || contract?.representativeTenant?.tenant?.fullName || '—'}
                </span>
              </div>
              <div>
                <span className="text-stay-text-secondary block text-xs mb-0.5">Thời hạn HĐ</span>
                <span className="text-stay-text font-medium">
                  {contract?.startDate} → {contract?.endDate}
                </span>
              </div>
              <div>
                <span className="text-stay-text-secondary block text-xs mb-0.5">Tiền cọc đang giữ</span>
                <span className="text-stay-primary font-bold">
                  {depositAmount.toLocaleString()} VNĐ
                </span>
              </div>
            </div>
          </div>

          {/* 2. Danh sách dịch vụ chốt trả phòng (không có tiền phòng) */}
          <div className="space-y-2 pt-3 border-t border-stay-border-subtle">
            <div className="flex items-center justify-between gap-2 flex-wrap">
              <div className="flex items-center gap-1.5">
                <span className="text-sm font-semibold text-stay-text">
                  1. Dịch vụ kỳ thanh lý
                </span>
                <Tooltip title="Chỉ tính tiền dịch vụ khi thanh lý (không tính tiền phòng). Có thể xóa dịch vụ đã thu hoặc không sử dụng.">
                  <HelpCircle className="w-3.5 h-3.5 text-stay-text-muted cursor-pointer inline" />
                </Tooltip>
              </div>

              {removedServices.length > 0 && (
                <Select
                  value={undefined}
                  placeholder="+ Thêm lại dịch vụ"
                  onChange={(val) => {
                    if (val !== undefined && val !== null) {
                      handleRestoreService(val as string | number);
                    }
                  }}
                  className="w-52 h-8"
                  options={removedServices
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
                Không có dịch vụ nào cần tính thêm khi thanh lý.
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
                      <th className="p-2.5 text-center w-20">Sử dụng</th>
                      <th className="p-2.5 text-right w-32">Thành tiền</th>
                      <th className="p-2.5 text-center w-10 pr-3" />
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
                              {svc.previousIndex}
                            </span>
                          ) : (
                            <span className="text-stay-text-muted">—</span>
                          )}
                        </td>
                        <td className="p-2.5 text-center">
                          {svc.billingMethod === 'METER_INDEX' ? (
                            <InputNumber
                              min={svc.previousIndex}
                              value={svc.currentIndex}
                              onChange={(val) => handleServiceChange(svc.key, val)}
                              className="w-full h-8 font-bold text-center"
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
                        <td className="p-2.5 text-center tabular-nums">{svc.quantity}</td>
                        <td className="p-2.5 text-right font-bold tabular-nums whitespace-nowrap">
                          {svc.amount.toLocaleString()} đ
                        </td>
                        <td className="p-2.5 text-center pr-3">
                          <Button
                            size="small"
                            type="text"
                            danger
                            icon={<Trash2 className="w-3.5 h-3.5" />}
                            onClick={() => handleRemoveService(svc.key)}
                            title="Bỏ dịch vụ này"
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

          {/* 3. Phụ thu & Giảm trừ */}
          <div className="space-y-2 pt-3 border-t border-stay-border-subtle">
            <div className="flex items-center justify-between gap-2 flex-wrap">
              <div className="flex items-center gap-1.5">
                <span className="text-sm font-semibold text-stay-text">
                  2. Phụ thu &amp; giảm trừ
                </span>
                <Tooltip title="Dùng Phụ thu khi khách ở lố ngày, hư hỏng/mất mát đồ hoặc phát sinh thêm; Giảm trừ để hoàn/bớt tiền.">
                  <HelpCircle className="w-3.5 h-3.5 text-stay-text-muted cursor-pointer inline" />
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
                  Chưa có khoản phụ thu hoặc giảm trừ nào.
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
                      <th className="p-2.5">Nội dung / Lý do</th>
                      <th className="p-2.5 text-center w-20">SL</th>
                      <th className="p-2.5 text-center w-24">Đơn vị</th>
                      <th className="p-2.5 text-right w-36">Đơn giá (VNĐ)</th>
                      <th className="p-2.5 text-right w-32">Thành tiền</th>
                      <th className="p-2.5 text-center w-10 pr-3" />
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
                                  ? 'Vd: Ở lố 3 ngày, sửa đồ, mất thẻ từ...'
                                  : 'Vd: Miễn tiền rác, trả phòng sớm...'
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
                              step={50000}
                              value={adj.unitCost}
                              onChange={(val) => handleAdjustmentChange(adj.id, 'unitCost', val || 0)}
                              formatter={(val) => `${val}`.replace(/\B(?=(\d{3})+(?!\d))/g, ',')}
                              parser={(val) => (val ? Number(val.replace(/,/g, '')) : 0) as any}
                              className="w-full h-8 font-bold text-right"
                            />
                          </td>
                          <td
                            className={`p-2.5 text-right whitespace-nowrap font-bold ${
                              isSurcharge ? 'text-stay-text' : 'text-rose-600'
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

          {/* 4. Ghi chú & Tổng kết đối soát tiền cọc */}
          <div className="space-y-3 pt-3 border-t border-stay-border-subtle">
            <div>
              <span className="text-xs font-medium text-stay-text-secondary block mb-1">
                Ghi chú thanh lý (tùy chọn)
              </span>
              <Input
                placeholder="Vd: Bàn giao đủ chìa khóa, phòng sạch sẽ..."
                value={note}
                onChange={(e) => setNote(e.target.value)}
                className="h-9"
              />
            </div>

            <div className="p-4 rounded-xl bg-stay-card-bg border border-stay-border space-y-2 text-sm">
              <div className="flex justify-between items-center text-stay-text-secondary">
                <span>Tiền dịch vụ kỳ thanh lý:</span>
                <span className="font-semibold text-stay-text tabular-nums">
                  {servicesTotal.toLocaleString()} đ
                </span>
              </div>
              {totalSurcharge > 0 && (
                <div className="flex justify-between items-center text-stay-text-secondary">
                  <span>Phụ thu phát sinh:</span>
                  <span className="font-semibold text-stay-text tabular-nums">
                    +{totalSurcharge.toLocaleString()} đ
                  </span>
                </div>
              )}
              {totalDiscount > 0 && (
                <div className="flex justify-between items-center text-stay-text-secondary">
                  <span>Giảm trừ:</span>
                  <span className="font-semibold text-rose-600 tabular-nums">
                    -{totalDiscount.toLocaleString()} đ
                  </span>
                </div>
              )}
              <div className="flex justify-between items-center text-stay-text-secondary pt-1.5 border-t border-stay-border-subtle">
                <span>Tổng tiền hóa đơn thanh lý:</span>
                <span className="font-semibold text-stay-text tabular-nums">
                  {grandTotal.toLocaleString()} đ
                </span>
              </div>
              <div className="flex justify-between items-center text-stay-text-secondary">
                <span>Tiền cọc hợp đồng đang giữ:</span>
                <span className="font-semibold text-stay-text tabular-nums">
                  {depositAmount.toLocaleString()} đ
                </span>
              </div>

              <div className="pt-2.5 border-t border-stay-border flex flex-col gap-2">
                {refundAmount > 0 ? (
                  <>
                    <div className="flex justify-between items-center">
                      <span className="font-bold text-stay-text text-[15px]">
                        Chủ trọ phải trả lại khách:
                      </span>
                      <span className="text-[17px] font-bold text-stay-secondary tabular-nums">
                        {refundAmount.toLocaleString()} VNĐ
                      </span>
                    </div>
                    <div className="flex flex-wrap items-center justify-between gap-3 pt-1">
                      <Checkbox
                        checked={alreadyRefunded}
                        onChange={(e) => setAlreadyRefunded(e.target.checked)}
                      >
                        <span className="text-xs text-stay-text">
                          Đã hoàn tiền cọc cho khách ngay
                        </span>
                      </Checkbox>
                    </div>
                  </>
                ) : owedAmount > 0 ? (
                  <div className="flex justify-between items-center">
                    <span className="font-bold text-stay-text text-[15px]">
                      Trừ hết cọc — Khách cần đóng thêm:
                    </span>
                    <span className="text-[17px] font-bold text-rose-600 tabular-nums">
                      {owedAmount.toLocaleString()} VNĐ
                    </span>
                  </div>
                ) : (
                  <div className="flex justify-between items-center">
                    <span className="font-bold text-stay-text text-[15px]">
                      Số tiền cuối cùng cần thanh toán:
                    </span>
                    <span className="text-[17px] font-bold text-stay-text tabular-nums">
                      0 VNĐ (Vừa đủ cọc)
                    </span>
                  </div>
                )}
              </div>
            </div>
          </div>
        </div>
      )}
    </Modal>
  );
};
