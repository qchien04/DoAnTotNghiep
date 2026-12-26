import React from 'react';
import { Users, FileText, Info, Printer, FileDown } from 'lucide-react';
import {
  Modal,
  Button,
  StatusBadge,
  ContractVersionTimeline,
} from '@/shared/components';
import { RichTextViewer } from '@/shared/components/ui/RichTextEditor';
import { ContractTenant, RentalContract } from '@/shared/types/landlord';
import {
  formatCurrency,
  formatDate,
  getBillingMethodShortLabel,
  isTenantCurrentContract,
} from '@/shared/utils';
import { downloadContractWord, printContractPdf } from '@/shared/utils/contractDocument';
import { useTenantContractHistory } from '@/shared/hooks';
import { useAuthStore } from '@/stores/useAuthStore';

interface TenantContractDetailModalProps {
  open: boolean;
  contract: RentalContract | null;
  onCancel: () => void;
}

export const TenantContractDetailModal: React.FC<TenantContractDetailModalProps> = ({
  open,
  contract,
  onCancel,
}) => {
  const currentUserId = useAuthStore((s) => s.user?.id);
  const { history, isLoading: isHistoryLoading } = useTenantContractHistory(
    open && contract?.id ? contract.id : undefined
  );

  if (!contract) return null;

  const isCurrent = isTenantCurrentContract(contract, currentUserId);

  const tenants: ContractTenant[] =
    contract.tenants && contract.tenants.length > 0
      ? contract.tenants
      : contract.representativeTenant
        ? [contract.representativeTenant]
        : [];

  const services = contract.services || [];

  return (
    <Modal
      open={open}
      onCancel={onCancel}
      title={
        <div className="flex items-center justify-between gap-4 pr-6 py-0.5">
          <div className="flex items-center gap-2.5">
            <FileText className="w-5 h-5 text-stay-primary" />
            <span className="font-semibold text-stay-text text-base">
              Chi tiết hợp đồng
            </span>
            <span className="text-xs font-medium px-2 py-0.5 rounded-md bg-stay-bg-app border border-stay-border text-stay-text-secondary">
              HD{contract.id}
            </span>
          </div>
          <div className="flex items-center gap-2">
            <span className="text-sm text-stay-text-secondary font-normal">Trạng thái:</span>
            {isCurrent ? (
              <StatusBadge status="ACTIVE" label="Đang thuê" size="lg" />
            ) : (
              <StatusBadge status={contract.status} size="lg" />
            )}
          </div>
        </div>
      }
      width={920}
      centered
      destroyOnClose
      footer={
        <div className="flex flex-wrap items-center justify-between gap-2.5 w-full pt-1">
          <div className="flex items-center gap-2">
            <Button
              key="print-pdf"
              variant="outline"
              size="md"
              onClick={() => printContractPdf(contract)}
              className="h-9 px-3.5 rounded-lg border border-stay-border text-stay-text hover:bg-stay-bg-app bg-stay-card-bg font-medium text-[14px]"
            >
              <Printer className="w-4 h-4 mr-1.5" />
              In / PDF
            </Button>
            <Button
              key="download-word"
              variant="outline"
              size="md"
              onClick={() => downloadContractWord(contract)}
              className="h-9 px-3.5 rounded-lg border border-stay-border text-stay-text hover:bg-stay-bg-app bg-stay-card-bg font-medium text-[14px]"
            >
              <FileDown className="w-4 h-4 mr-1.5" />
              Tải Word
            </Button>
          </div>

          <Button
            key="close"
            variant="outline"
            size="md"
            onClick={onCancel}
            className="h-9 px-4 rounded-lg border border-stay-border text-stay-text hover:bg-stay-bg-app bg-stay-card-bg font-medium text-[14px] ml-auto"
          >
            Đóng
          </Button>
        </div>
      }
    >
      <div className="mt-4 space-y-4 text-sm">
        {contract.amendmentReason && (
          <div className="flex items-start gap-2.5 p-3 rounded-xl bg-stay-primary-subtle/40 border border-stay-primary/25 text-sm text-stay-text">
            <Info className="w-4 h-4 text-stay-primary shrink-0 mt-0.5" />
            <div>
              <span className="font-semibold">Ghi chú điều chỉnh (v{contract.version ?? 1}): </span>
              <span>{contract.amendmentReason}</span>
            </div>
          </div>
        )}

        {/* SECTION 1: TỔNG QUAN HỢP ĐỒNG */}
        <div className="space-y-2">
          <div className="flex items-center gap-2">
            <FileText className="w-4 h-4 text-stay-primary" />
            <span className="text-sm font-semibold text-stay-text">
              Thông tin phòng thuê &amp; Điều khoản hợp đồng
            </span>
          </div>

          <div className="">

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-y-2.5 gap-x-8 text-sm">
              <div className="flex items-center gap-2">
                <span className="text-stay-text-secondary w-32 shrink-0">
                  Tòa nhà / Khu:
                </span>
                <span className="text-stay-text font-medium">
                  {contract.room?.buildingName || 'Phòng độc lập'}
                </span>
              </div>

              <div className="flex items-center gap-2">
                <span className="text-stay-text-secondary w-32 shrink-0">
                  Chủ trọ:
                </span>
                <span className="text-stay-text font-medium">
                  {contract.landlord?.fullName || '—'}{contract.landlord?.phone ? ` (${contract.landlord.phone})` : ''}
                </span>
              </div>

              <div className="flex items-center gap-2">
                <span className="text-stay-text-secondary w-32 shrink-0">
                  Phòng thuê:
                </span>
                <span className="text-stay-text font-medium">
                  {contract.room?.name || '—'}
                </span>
              </div>

              <div className="flex items-center gap-2">
                <span className="text-stay-text-secondary w-32 shrink-0">
                  Đại diện:
                </span>
                <span className="text-stay-text font-medium">
                  {contract.representativeTenant?.tenant?.fullName || 'Chưa cập nhật'}
                  {contract.representativeTenant?.tenant?.phone ? ` - ${contract.representativeTenant.tenant.phone}` : ''}
                  {contract.representativeTenant && !contract.representativeTenant.isResident && (
                    <span className="text-xs text-stay-text-secondary font-normal ml-1.5">
                      (Không cư trú tại phòng)
                    </span>
                  )}
                </span>
              </div>
            </div>

            <div className="pt-3 border-t border-stay-border-subtle grid grid-cols-1 sm:grid-cols-2 gap-y-2.5 gap-x-8 text-sm">
              <div className="flex items-center gap-2">
                <span className="text-stay-text-secondary w-32 shrink-0">
                  Tiền thuê phòng:
                </span>
                <span className="font-semibold text-stay-text">
                  {formatCurrency(contract.rentPrice)}/tháng
                </span>
              </div>

              <div className="flex items-center gap-2">
                <span className="text-stay-text-secondary w-32 shrink-0">
                  Tiền đặt cọc:
                </span>
                <span className="text-stay-text font-medium">
                  {formatCurrency(contract.depositAmount)}
                </span>
              </div>

              <div className="flex items-center gap-2">
                <span className="text-stay-text-secondary w-32 shrink-0">
                  Thời hạn hợp đồng:
                </span>
                <span className="text-stay-text font-medium">
                  {contract.startDate ? formatDate(contract.startDate) : '—'} → {contract.endDate ? formatDate(contract.endDate) : '—'}
                </span>
              </div>

              <div className="flex items-center gap-2">
                <span className="text-stay-text-secondary w-32 shrink-0">
                  Chu kỳ thu tiền:
                </span>
                <span className="text-stay-text font-medium">
                  Ngày {contract.paymentCycleDay || 5} hàng tháng
                </span>
              </div>

              {contract.status === 'TERMINATED' && (
                <>
                  <div className="flex items-center gap-2">
                    <span className="text-stay-text-secondary w-32 shrink-0">
                      Ngày thanh lý:
                    </span>
                    <span className="text-stay-text font-medium">
                      {contract.terminatedAt ? formatDate(contract.terminatedAt) : '—'}
                    </span>
                  </div>

                  <div className="flex items-center gap-2">
                    <span className="text-stay-text-secondary w-32 shrink-0">
                      Hoàn trả tiền cọc:
                    </span>
                    <span className="font-semibold text-stay-text">
                      {formatCurrency(contract.depositRefundAmount ?? 0)}
                    </span>
                  </div>
                </>
              )}
            </div>
          </div>
        </div>

        {/* SECTION 2: BẢNG DANH SÁCH KHÁCH THUÊ TRONG PHÒNG */}
        <div className="space-y-2 pt-2 border-t border-stay-border-subtle">
          <div className="flex items-center gap-2">
            <Users className="w-4 h-4 text-stay-primary" />
            <span className="text-sm font-semibold text-stay-text">
              Khách thuê đang ở
            </span>
          </div>

          <div className="border border-stay-border rounded-xl overflow-hidden bg-stay-card-bg">
            <table className="w-full text-left border-collapse text-sm">
              <thead>
                <tr className="bg-stay-bg-app border-b border-stay-border text-stay-text-secondary font-semibold text-sm">
                  <th className="py-2.5 px-3 w-12 text-center">STT</th>
                  <th className="py-2.5 px-3">Họ và tên</th>
                  <th className="py-2.5 px-3">Số điện thoại</th>
                  <th className="py-2.5 px-3">CCCD / CMND</th>
                  <th className="py-2.5 px-3">Quê quán</th>
                  <th className="py-2.5 px-3 text-center">Vai trò</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-stay-border-subtle">
                {tenants.length > 0 ? (
                  tenants.map((ct, idx) => (
                    <tr key={ct.tenant?.id || idx} className="hover:bg-stay-bg-app/50 transition">
                      <td className="py-2.5 px-3 text-center text-stay-text-muted">{idx + 1}</td>
                      <td className="py-2.5 px-3 font-medium text-stay-text">
                        {ct.tenant?.fullName}
                      </td>
                      <td className="py-2.5 px-3 text-stay-text-secondary">{ct.tenant?.phone || '—'}</td>
                      <td className="py-2.5 px-3 text-stay-text-secondary">{ct.tenant?.idCardNumber || '—'}</td>
                      <td className="py-2.5 px-3 text-stay-text-secondary">{ct.tenant?.hometown || '—'}</td>
                      <td className="py-2.5 px-3 text-center">
                        {ct.isRepresentative && !ct.isResident ? (
                          <span className="inline-flex items-center px-2 py-0.5 rounded-full text-xs font-medium bg-stay-bg-app text-stay-text-secondary border border-stay-border">
                            Đại diện (Không cư trú)
                          </span>
                        ) : ct.isRepresentative ? (
                          <span className="inline-flex items-center px-2 py-0.5 rounded-full text-xs font-semibold bg-stay-primary-subtle text-stay-primary border border-stay-primary/20">
                            Đại diện · Cư trú
                          </span>
                        ) : (
                          <span className="inline-flex items-center px-2 py-0.5 rounded-full text-xs font-medium text-stay-text-muted bg-stay-bg-app border border-stay-border">
                            Thành viên ở
                          </span>
                        )}
                      </td>
                    </tr>
                  ))
                ) : (
                  <tr>
                    <td colSpan={6} className="py-4 text-center text-xs text-stay-text-muted">
                      Chưa có danh sách khách thuê
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        </div>

        {/* SECTION 3: BẢNG DỊCH VỤ TIỆN ÍCH ÁP DỤNG */}
        <div className="space-y-2 pt-2 border-t border-stay-border-subtle">
          <div className="flex items-center gap-2">
            <span className="text-sm font-semibold text-stay-text">
              Dịch vụ tiện ích thỏa thuận
            </span>
          </div>

          {services.length > 0 ? (
            <div className="border border-stay-border rounded-xl overflow-hidden bg-stay-card-bg">
              <table className="w-full text-left border-collapse text-sm">
                <thead>
                  <tr className="bg-stay-bg-app border-b border-stay-border text-stay-text-secondary font-semibold text-sm">
                    <th className="py-2.5 px-3 w-12 text-center">STT</th>
                    <th className="py-2.5 px-3">Tên dịch vụ</th>
                    <th className="py-2.5 px-3">Đơn giá áp dụng</th>
                    <th className="py-2.5 px-3">Hình thức tính</th>
                    <th className="py-2.5 px-3 text-right">Chỉ số bắt đầu</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-stay-border-subtle">
                  {services.map((srv, idx) => (
                    <tr key={srv.id || idx} className="hover:bg-stay-bg-app/50 transition">
                      <td className="py-2.5 px-3 text-center text-stay-text-muted">{idx + 1}</td>
                      <td className="py-2.5 px-3 font-medium text-stay-text">
                        {srv.serviceName}
                      </td>
                      <td className="py-2.5 px-3 font-semibold text-stay-text">
                        {Number(srv.appliedUnitPrice || 0).toLocaleString()} đ / {srv.unit || 'kỳ'}
                      </td>
                      <td className="py-2.5 px-3 text-stay-text-secondary">
                        {getBillingMethodShortLabel(srv.billingMethod)}
                      </td>
                      <td className="py-2.5 px-3 text-right font-medium text-stay-text">
                        {srv.billingMethod === 'METER_INDEX' && srv.lastIndex !== undefined ? (
                          srv.lastIndex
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
            <div className="py-3.5 text-center text-xs text-stay-text-muted border border-dashed border-stay-border rounded-xl bg-stay-bg-app">
              Hợp đồng này không đăng ký dịch vụ tính phí riêng.
            </div>
          )}
        </div>

        {/* SECTION 4: ĐIỀU KHOẢN VÀ QUY ĐỊNH */}
        {contract.termsAndConditions && (
          <div className="space-y-1.5 pt-2 border-t border-stay-border-subtle">
            <div className="flex items-center gap-2">
              <FileText className="w-4 h-4 text-stay-primary" />
              <span className="text-sm font-semibold text-stay-text">
                Điều khoản & Quy định hợp đồng
              </span>
            </div>
            <div className="p-3.5 rounded-xl bg-stay-bg-app/40 border border-stay-border">
              <RichTextViewer content={contract.termsAndConditions} />
            </div>
          </div>
        )}

        {/* SECTION 5: LỊCH SỬ PHIÊN BẢN CÔNG KHAI */}
        <ContractVersionTimeline
          versions={history.map((h) => ({
            id: h.id,
            version: h.version,
            status: h.status,
            startDate: h.startDate,
            endDate: h.endDate,
            rentPrice: h.rentPrice,
            depositAmount: h.depositAmount,
            paymentCycleDay: h.paymentCycleDay,
            termsAndConditions: h.termsAndConditions,
            amendmentReason: h.amendmentReason,
            createdAt: h.createdAt,
            services: h.services,
          }))}
          currentContractId={contract.id}
          isLoading={isHistoryLoading}
        />
      </div>
    </Modal>
  );
};
