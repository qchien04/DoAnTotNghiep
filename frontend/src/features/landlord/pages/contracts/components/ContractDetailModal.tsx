import React from 'react';
import { Users, Zap, FileText, LogOut, FileEdit, Info, Printer, FileDown } from 'lucide-react';
import { Tooltip, Popconfirm } from 'antd';
import {
  Modal,
  Button,
  StatusBadge,
  ContractVersionTimeline,
} from '@/shared/components';
import { RichTextViewer } from '@/shared/components/ui/RichTextEditor';
import { ContractTenant, RentalContract } from '@/shared/types/landlord';
import { formatCurrency, formatDate, getBillingMethodShortLabel } from '@/shared/utils';
import { downloadContractWord, printContractPdf } from '@/shared/utils/contractDocument';
import { useContractDetail, useContractHistory, useRemoveTenantFromContract } from '@/shared/hooks';
import { useAuthStore } from '@/stores/useAuthStore';

interface ContractDetailModalProps {
  open: boolean;
  contract: RentalContract | null;
  onCancel: () => void;
  onOpenAmend?: (contract: RentalContract) => void;
  onOpenTerminate?: (contract: RentalContract) => void;
}

export const ContractDetailModal: React.FC<ContractDetailModalProps> = ({
  open,
  contract,
  onCancel,
  onOpenAmend,
  onOpenTerminate,
}) => {
  // Tải chi tiết đầy đủ hợp đồng (dịch vụ & khách thuê) từ Backend
  const { contract: detailedContract, refetch: refetchDetail } = useContractDetail(
    open && contract?.id ? contract.id : undefined
  );
  const { history, isLoading: isHistoryLoading } = useContractHistory(
    open && contract?.id ? contract.id : undefined
  );
  const { removeTenantFromContract } = useRemoveTenantFromContract();
  const currentUser = useAuthStore((s) => s.user);

  if (!contract) return null;

  const activeContract = detailedContract || contract;

  const buildPrintablePayload = () => ({
    ...activeContract,
    landlord: {
      fullName: currentUser?.fullName,
      phone: currentUser?.phone,
      email: currentUser?.email,
      idCardNumber: currentUser?.idCardNumber,
    },
  });

  const handleRemoveTenant = async (tenantId: string | number) => {
    try {
      await removeTenantFromContract(tenantId, activeContract.id);
      refetchDetail?.();
    } catch {
      // Handled in mutation hook
    }
  };

  // Danh sách khách thuê với fallback Đại diện nếu mảng rỗng
  const tenants: ContractTenant[] =
    activeContract.tenants && activeContract.tenants.length > 0
      ? activeContract.tenants
      : activeContract.representativeTenant
        ? [activeContract.representativeTenant]
        : [];

  const services = activeContract.services || [];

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
          </div>
          <div className="flex items-center gap-2">
            <span className="text-sm text-stay-text-secondary font-normal">Trạng thái:</span>
            <StatusBadge status={activeContract.status} size="lg" />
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
              onClick={() => printContractPdf(buildPrintablePayload())}
              className="h-9 px-3.5 rounded-lg border border-stay-border text-stay-text hover:bg-stay-bg-app bg-stay-card-bg font-medium text-[14px]"
            >
              <Printer className="w-4 h-4 mr-1.5" />
              In / PDF
            </Button>
            <Button
              key="download-word"
              variant="outline"
              size="md"
              onClick={() => downloadContractWord(buildPrintablePayload())}
              className="h-9 px-3.5 rounded-lg border border-stay-border text-stay-text hover:bg-stay-bg-app bg-stay-card-bg font-medium text-[14px]"
            >
              <FileDown className="w-4 h-4 mr-1.5" />
              Tải Word
            </Button>
          </div>

          <div className="flex items-center gap-2.5 ml-auto">
            <Button
              key="close"
              variant="outline"
              size="md"
              onClick={onCancel}
              className="h-9 px-4 rounded-lg border border-stay-border text-stay-text hover:bg-stay-bg-app bg-stay-card-bg font-medium text-[14px]"
            >
              Đóng
            </Button>
            {activeContract.status === 'ACTIVE' && onOpenAmend && (
              <Button
                key="amend"
                variant="outline"
                size="md"
                onClick={() => {
                  onCancel();
                  onOpenAmend(activeContract);
                }}
                className="h-9 px-4 rounded-lg border border-stay-primary/40 text-stay-primary hover:bg-stay-primary-subtle font-medium text-[14px]"
              >
                <FileEdit className="w-4 h-4 mr-1.5" />
                Điều chỉnh giá
              </Button>
            )}
            {activeContract.status === 'ACTIVE' && onOpenTerminate && (
              <Button
                key="terminate"
                variant="primary"
                size="md"
                onClick={() => {
                  onCancel();
                  onOpenTerminate(activeContract);
                }}
                className="h-9 px-4 rounded-lg font-medium text-white shadow-xs text-[14px] bg-stay-primary hover:bg-stay-primary-hover"
              >
                Thanh lý hợp đồng
              </Button>
            )}
          </div>
        </div>
      }
    >
      <div className="mt-4 space-y-4 text-sm">
        {activeContract.amendmentReason && (
          <div className="flex items-start gap-2.5 p-3 rounded-xl bg-stay-primary-subtle/40 border border-stay-primary/25 text-sm text-stay-text">
            <Info className="w-4 h-4 text-stay-primary shrink-0 mt-0.5" />
            <div>
              <span className="font-semibold">Ghi chú điều chỉnh (v{activeContract.version ?? 1}): </span>
              <span>{activeContract.amendmentReason}</span>
            </div>
          </div>
        )}

        {/* SECTION 1: TỔNG QUAN HỢP ĐỒNG */}
        <div className="bg-stay-bg-app/40 border border-stay-border rounded-xl p-4 space-y-3">
          <div className="flex items-center gap-2 pb-2 border-b border-stay-border-subtle">
            <FileText className="w-4 h-4 text-stay-primary" />
            <span className="text-sm font-semibold text-stay-text">
              Thông tin phòng thuê & Điều khoản hợp đồng
            </span>
          </div>

          {/* Căn hộ & Khách thuê đại diện */}
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-y-2.5 gap-x-8 text-sm">
            <div className="flex items-center gap-2">
              <span className="text-stay-text-secondary w-32 shrink-0">
                Tòa nhà / Khu:
              </span>
              <span className="text-stay-text font-medium">
                {activeContract.room?.buildingName || 'Phòng độc lập'}
              </span>
            </div>

            <div className="flex items-center gap-2">
              <span className="text-stay-text-secondary w-32 shrink-0">
                Đại diện:
              </span>
              <span className="text-stay-text font-medium">
                {activeContract.representativeTenant?.tenant?.fullName || '—'}
                {activeContract.representativeTenant && !activeContract.representativeTenant.isResident && (
                  <span className="text-xs text-stay-text-secondary font-normal ml-1.5">
                    (Không cư trú tại phòng)
                  </span>
                )}
              </span>
            </div>

            <div className="flex items-center gap-2">
              <span className="text-stay-text-secondary w-32 shrink-0">
                Phòng thuê:
              </span>
              <span className="text-stay-text font-medium">
                {activeContract.room?.name || '—'}
              </span>
            </div>

            <div className="flex items-center gap-2">
              <span className="text-stay-text-secondary w-32 shrink-0">
                Số điện thoại:
              </span>
              <span className="text-stay-text font-medium">
                {activeContract.representativeTenant?.tenant?.phone || '—'}
              </span>
            </div>
          </div>

          {/* Điều khoản tài chính & Thời hạn */}
          <div className="pt-3 border-t border-stay-border-subtle grid grid-cols-1 sm:grid-cols-2 gap-y-2.5 gap-x-8 text-sm">
            <div className="flex items-center gap-2">
              <span className="text-stay-text-secondary w-32 shrink-0">
                Tiền thuê phòng:
              </span>
              <span className="font-semibold text-stay-text">
                {Number(activeContract.rentPrice || 0).toLocaleString()} đ/tháng
              </span>
            </div>

            <div className="flex items-center gap-2">
              <span className="text-stay-text-secondary w-32 shrink-0">
                Tiền đặt cọc:
              </span>
              <span className="text-stay-text font-medium">
                {Number(activeContract.depositAmount || 0).toLocaleString()} đ
              </span>
            </div>

            <div className="flex items-center gap-2">
              <span className="text-stay-text-secondary w-32 shrink-0">
                Thời hạn hợp đồng:
              </span>
              <span className="text-stay-text font-medium">
                {activeContract.startDate || '—'} → {activeContract.endDate || '—'}
              </span>
            </div>

            <div className="flex items-center gap-2">
              <span className="text-stay-text-secondary w-32 shrink-0">
                Chu kỳ thu tiền:
              </span>
              <span className="text-stay-text font-medium">
                Ngày {activeContract.paymentCycleDay || 5} hàng tháng
              </span>
            </div>

            {activeContract.status === 'TERMINATED' && (
              <>
                <div className="flex items-center gap-2">
                  <span className="text-stay-text-secondary w-32 shrink-0">
                    Ngày thanh lý:
                  </span>
                  <span className="text-stay-text font-medium">
                    {activeContract.terminatedAt ? formatDate(activeContract.terminatedAt) : '—'}
                  </span>
                </div>

                <div className="flex items-center gap-2">
                  <span className="text-stay-text-secondary w-32 shrink-0">
                    Hoàn trả tiền cọc:
                  </span>
                  <span className="font-semibold text-stay-text">
                    {formatCurrency(activeContract.depositRefundAmount ?? 0)}
                  </span>
                </div>
              </>
            )}
          </div>
        </div>

        {/* SECTION 2: BẢNG DANH SÁCH KHÁCH THUÊ TRONG PHÒNG */}
        <div className="space-y-2 pt-2 border-t border-stay-border-subtle">
          <div className="flex items-center gap-2">
            <Users className="w-4 h-4 text-stay-primary" />
            <span className="text-sm font-semibold text-stay-text">
              Các bên tham gia &amp; Khách ở phòng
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
                  <th className="py-2.5 px-3 text-center w-16">Thao tác</th>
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
                          <span className="inline-flex items-center px-2 py-0.5 rounded-full text-xs font-medium bg-amber-50 text-amber-700 border border-amber-200 dark:bg-amber-950/40 dark:text-amber-300 dark:border-amber-800">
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
                      <td className="py-2.5 px-3 text-center">
                        {!ct.isRepresentative && activeContract.status === 'ACTIVE' && ct.tenant?.id ? (
                          <Tooltip title="Chuyển khách ra khỏi hợp đồng này">
                            <Popconfirm
                              title="Chuyển khách ra khỏi hợp đồng?"
                              description={`Xác nhận chuyển ${ct.tenant?.fullName} ra khỏi hợp đồng phòng ${activeContract.room?.name || ''}?`}
                              onConfirm={() => handleRemoveTenant(ct.tenant.id)}
                              okText="Chuyển ra"
                              cancelText="Hủy"
                            >
                              <button
                                type="button"
                                className="stay-action-btn text-amber-600 hover:bg-amber-50"
                              >
                                <LogOut className="w-3.5 h-3.5" />
                              </button>
                            </Popconfirm>
                          </Tooltip>
                        ) : (
                          <span className="text-gray-400 text-xs">—</span>
                        )}
                      </td>
                    </tr>
                  ))
                ) : (
                  <tr>
                    <td colSpan={7} className="py-4 text-center text-xs text-stay-text-muted">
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
            <Zap className="w-4 h-4 text-stay-primary" />
            <span className="text-sm font-semibold text-stay-text">
              Dịch vụ tiện ích thỏa thuận ({services.length})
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
                    <th className="py-2.5 px-3 text-right">Chỉ số gần nhất</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-stay-border-subtle">
                  {services.map((srv, idx) => (
                    <tr key={srv.id || idx} className="hover:bg-stay-bg-app/50 transition">
                      <td className="py-2.5 px-3 text-center text-stay-text-muted">{idx + 1}</td>
                      <td className="py-2.5 px-3 font-medium text-stay-text">
                        {srv.serviceName || `Dịch vụ #${srv.serviceId}`}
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
        {activeContract.termsAndConditions && (
          <div className="space-y-1.5 pt-2 border-t border-stay-border-subtle">
            <div className="flex items-center gap-2">
              <FileText className="w-4 h-4 text-stay-primary" />
              <span className="text-sm font-semibold text-stay-text">
                Điều khoản & Quy định hợp đồng
              </span>
            </div>
            <div className="p-3.5 rounded-xl bg-stay-bg-app/40 border border-stay-border">
              <RichTextViewer content={activeContract.termsAndConditions} />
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
          currentContractId={activeContract.id}
          isLoading={isHistoryLoading}
        />
      </div>
    </Modal>
  );
};
