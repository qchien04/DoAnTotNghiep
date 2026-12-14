import React from 'react';
import { Modal, Popconfirm, Tooltip } from 'antd';
import { FileText, UserPlus, LogOut } from 'lucide-react';
import { Button, StatusBadge } from '@/shared/components';
import { useTenantDetail, useLandlordTenantContracts } from '@/shared/hooks';
import { Tenant, TenantLinkStatus } from '@/shared/types/landlord';

interface TenantDetailModalProps {
  open: boolean;
  tenant: Tenant | null;
  onCancel: () => void;
  onEdit?: (tenant: Tenant) => void;
  onAssignContract?: (tenant: Tenant) => void;
  onRemoveFromContract?: (tenantId: string | number, contractId: string | number) => void;
}

export const TenantDetailModal: React.FC<TenantDetailModalProps> = ({
  open,
  tenant,
  onCancel,
  onEdit,
  onAssignContract,
  onRemoveFromContract,
}) => {
  const { tenant: detailedTenant } = useTenantDetail(
    open && tenant?.id ? tenant.id : undefined
  );
  const activeTenant = detailedTenant || tenant;
  const { contracts, isLoading: isContractsLoading } = useLandlordTenantContracts(
    activeTenant?.id,
    open
  );

  if (!activeTenant) return null;

  const renderLinkStatus = (st?: TenantLinkStatus) => {
    switch (st) {
      case 'LINKED':
        return <StatusBadge status="LINKED" size="lg" label="Đã liên kết" />;
      case 'PENDING':
        return <StatusBadge status="PENDING" size="lg" label="Chờ xác nhận" />;
      case 'REJECTED':
        return <StatusBadge status="REJECTED" size="lg" label="Từ chối liên kết" />;
      default:
        return <StatusBadge status="NOT_LINKED" size="lg" label="Chưa liên kết" />;
    }
  };

  return (
    <Modal
      open={open}
      onCancel={onCancel}
      title={
        <div className="flex items-center justify-between gap-4 pr-6 py-0.5">
          <span className="font-semibold text-stay-text text-base">
            Chi tiết khách thuê: {activeTenant.fullName}
          </span>
        </div>
      }
      width={940}
      centered
      destroyOnClose
      footer={
        <div className="flex items-center justify-end gap-2.5 w-full pt-1">
          <Button
            key="close"
            variant="outline"
            size="md"
            onClick={onCancel}
            className="h-9 px-4 rounded-lg border border-stay-border text-stay-text hover:bg-stay-bg-app bg-stay-card-bg font-medium text-[14px]"
          >
            Đóng
          </Button>
          {onEdit && (
            <Button
              key="edit"
              variant="primary"
              size="md"
              onClick={() => {
                onCancel();
                onEdit(activeTenant);
              }}
              className="h-9 px-4 rounded-lg bg-stay-primary hover:bg-stay-primary-hover text-white font-medium text-[14px] shadow-xs"
            >
              Chỉnh sửa
            </Button>
          )}
        </div>
      }
    >
      <div className="mt-4 space-y-5 text-[14px]">
        {/* SECTION 1: THÔNG TIN CÁ NHÂN */}
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-x-8 gap-y-1 text-[14px]">
          <div className="flex items-baseline gap-2 py-1.5 border-b border-stay-border-subtle sm:col-span-2">
            <span className="text-stay-text-secondary shrink-0">Họ và tên:</span>
            <span className="text-stay-text font-semibold">{activeTenant.fullName}</span>
          </div>

          <div className="flex items-baseline gap-2 py-1.5 border-b border-stay-border-subtle">
            <span className="text-stay-text-secondary shrink-0 min-w-[110px]">Số điện thoại:</span>
            <span className="text-stay-text font-medium">{activeTenant.phone || '—'}</span>
          </div>

          <div className="flex items-baseline gap-2 py-1.5 border-b border-stay-border-subtle">
            <span className="text-stay-text-secondary shrink-0 min-w-[110px]">CCCD / CMND:</span>
            <span className="text-stay-text font-medium">{activeTenant.idCardNumber || '—'}</span>
          </div>

          <div className="flex items-baseline gap-2 py-1.5 border-b border-stay-border-subtle">
            <span className="text-stay-text-secondary shrink-0 min-w-[110px]">Quê quán:</span>
            <span className="text-stay-text font-medium">{activeTenant.hometown || '—'}</span>
          </div>

          <div className="flex items-baseline gap-2 py-1.5 border-b border-stay-border-subtle">
            <span className="text-stay-text-secondary shrink-0 min-w-[110px]">Giới tính:</span>
            <span className="text-stay-text font-medium">
              {activeTenant.gender === 'MALE' ? 'Nam' : activeTenant.gender === 'FEMALE' ? 'Nữ' : 'Khác'}
            </span>
          </div>

          {activeTenant.user?.email && (
            <div className="flex items-baseline gap-2 py-1.5 border-b border-stay-border-subtle sm:col-span-2">
              <span className="text-stay-text-secondary shrink-0">Email tài khoản:</span>
              <span className="text-stay-text font-medium">{activeTenant.user.email}</span>
            </div>
          )}

          <div className="flex items-center gap-2 py-1.5 border-b border-stay-border-subtle sm:col-span-2">
            <span className="text-stay-text-secondary shrink-0">Trạng thái liên kết:</span>
            <div>{renderLinkStatus(activeTenant.linkStatus)}</div>
          </div>
        </div>

        {/* SECTION 2: DANH SÁCH HỢP ĐỒNG THUÊ */}
        <div className="space-y-2.5 pt-2 border-t border-stay-border-subtle">
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-2">
              <FileText className="w-4 h-4 text-stay-primary" />
              <span className="font-semibold text-stay-text text-[14px]">
                Danh sách hợp đồng thuê
              </span>
            </div>
            {onAssignContract && (
              <button
                type="button"
                onClick={() => onAssignContract(activeTenant)}
                className="inline-flex items-center gap-1.5 px-3 py-1 rounded-lg text-xs font-semibold bg-stay-primary text-white hover:bg-stay-primary-hover transition cursor-pointer"
              >
                <UserPlus className="w-3.5 h-3.5" />
                <span>+ Thêm vào hợp đồng</span>
              </button>
            )}
          </div>

          <div className="border border-stay-border rounded-xl overflow-hidden bg-stay-card-bg">
            <table className="w-full text-left border-collapse text-sm">
              <thead>
                <tr className="bg-stay-bg-app border-b border-stay-border text-stay-text-secondary font-semibold text-sm">
                  <th className="py-2.5 px-3 w-12 text-center">STT</th>
                  <th className="py-2.5 px-3">Tòa nhà / Phòng</th>
                  <th className="py-2.5 px-3">Thời hạn hợp đồng</th>
                  <th className="py-2.5 px-3 text-right">Tiền thuê</th>
                  <th className="py-2.5 px-3 text-center">Vai trò</th>
                  <th className="py-2.5 px-3 text-center">Trạng thái</th>
                  <th className="py-2.5 px-3 text-center w-20">Thao tác</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-stay-border-subtle">
                {isContractsLoading ? (
                  <tr>
                    <td colSpan={7} className="py-6 text-center text-stay-text-secondary text-sm">
                      Đang tải danh sách hợp đồng...
                    </td>
                  </tr>
                ) : contracts.length > 0 ? (
                  contracts.map((c, idx) => {
                    const isRep =
                      (c.representativeTenant?.tenant?.id != null &&
                        String(c.representativeTenant.tenant.id) === String(activeTenant.id)) ||
                      Boolean(
                        c.tenants?.some(
                          (ct) => String(ct.tenant?.id) === String(activeTenant.id) && ct.isRepresentative
                        )
                      );
                    return (
                      <tr key={c.id || idx} className="hover:bg-stay-bg-app/50 transition">
                        <td className="py-2.5 px-3 text-center text-stay-text-muted">{idx + 1}</td>
                        <td className="py-2.5 px-3">
                          <span className="font-medium text-stay-text block">
                            {c.room?.name || '—'}
                          </span>
                          {c.room?.buildingName && (
                            <span className="text-xs text-stay-text-muted block">
                              {c.room.buildingName}
                            </span>
                          )}
                        </td>
                        <td className="py-2.5 px-3 text-stay-text-secondary">
                          {c.startDate || '—'} → {c.endDate || '—'}
                        </td>
                        <td className="py-2.5 px-3 text-right font-medium text-stay-text">
                          {c.rentPrice != null ? `${Number(c.rentPrice).toLocaleString()} đ` : '—'}
                        </td>
                        <td className="py-2.5 px-3 text-center">
                          {isRep ? (
                            <span className="inline-flex items-center px-2 py-0.5 rounded-full text-xs font-semibold bg-stay-primary-subtle text-stay-primary border border-stay-primary/20">
                              Đại diện
                            </span>
                          ) : (
                            <span className="inline-flex items-center px-2 py-0.5 rounded-full text-xs font-medium text-stay-text-muted bg-stay-bg-app border border-stay-border">
                              Thành viên
                            </span>
                          )}
                        </td>
                        <td className="py-2.5 px-3 text-center">
                          <StatusBadge status={c.status} size="sm" />
                        </td>
                        <td className="py-2.5 px-3 text-center">
                          {c.status === 'ACTIVE' ? (
                            !isRep && onRemoveFromContract ? (
                              <Tooltip title="Chuyển khách ra khỏi phòng này">
                                <Popconfirm
                                  title="Chuyển khách ra khỏi phòng?"
                                  onConfirm={() => onRemoveFromContract(activeTenant.id, c.id)}
                                  okText="Chuyển ra"
                                  cancelText="Hủy"
                                >
                                  <button
                                    type="button"
                                    className="stay-action-btn text-amber-600 hover:bg-amber-50 mx-auto"
                                  >
                                    <LogOut className="w-3.5 h-3.5" />
                                  </button>
                                </Popconfirm>
                              </Tooltip>
                            ) : (
                              <Tooltip title="Đại diện hợp đồng không thể chuyển khỏi phòng (cần thanh lý hợp đồng)">
                                <span className="text-stay-text-muted text-xs cursor-not-allowed">—</span>
                              </Tooltip>
                            )
                          ) : (
                            <span className="text-stay-text-muted text-xs">—</span>
                          )}
                        </td>
                      </tr>
                    );
                  })
                ) : (
                  <tr>
                    <td colSpan={7} className="py-4 text-center text-xs text-stay-text-muted">
                      Khách thuê chưa tham gia hợp đồng nào.
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        </div>
      </div>
    </Modal>
  );
};
