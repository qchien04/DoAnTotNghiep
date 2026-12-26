import React, { useState } from 'react';
import {
  usePendingTenantLink,
  useTenantContracts,
  useAcceptTenantLink,
  useRejectTenantLink,
} from '@/shared/hooks';
import { Table, StatusBadge, Button, Input } from '@/shared/components';
import { Select, Tooltip } from 'antd';
import { Eye, Search, RotateCcw } from 'lucide-react';
import { RentalContract } from '@/shared/types/landlord';
import { formatCurrency, formatDate, isTenantCurrentContract } from '@/shared/utils';
import { TenantLinkInviteBanner } from './components/TenantLinkInviteBanner';
import { TenantLinkInvitationModal } from './components/TenantLinkInvitationModal';
import { TenantContractDetailModal } from './components/TenantContractDetailModal';
import { useAuthStore } from '@/stores/useAuthStore';

export const TenantContractsPage: React.FC = () => {
  const currentUserId = useAuthStore((s) => s.user?.id);
  const [page, setPage] = useState(0);
  const [size, setSize] = useState(10);
  const [statusFilter, setStatusFilter] = useState<string>('ALL');
  const [keyword, setKeyword] = useState('');

  // Lời mời liên kết tài khoản từ chủ trọ
  const { invitationData, refetch: refetchInvitation } = usePendingTenantLink();
  const { acceptTenantLink } = useAcceptTenantLink();
  const { rejectTenantLink } = useRejectTenantLink();

  // Danh sách hợp đồng thuê phòng của người thuê (Server-side Pagination)
  const { pageInfo: contractsPageInfo, isLoading, refetch: refetchContracts } = useTenantContracts({
    page,
    size,
    status: statusFilter,
    keyword,
  });

  // Modal State
  const [selectedContract, setSelectedContract] = useState<RentalContract | null>(null);
  const [detailModalOpen, setDetailModalOpen] = useState(false);
  const [inviteModalOpen, setInviteModalOpen] = useState(false);

  const handleOpenDetail = (contract: RentalContract) => {
    setSelectedContract(contract);
    setDetailModalOpen(true);
  };

  const handleAcceptInvite = async () => {
    const inviteId = invitationData?.invitation?.id;
    if (!inviteId) return;
    try {
      await acceptTenantLink(inviteId);
      setInviteModalOpen(false);
      refetchInvitation();
      refetchContracts();
    } catch {
      // Handled in mutation hook
    }
  };

  const handleRejectInvite = async (reason: string) => {
    const inviteId = invitationData?.invitation?.id;
    if (!inviteId) return;
    try {
      await rejectTenantLink({ invitationId: inviteId, reason });
      setInviteModalOpen(false);
      refetchInvitation();
      refetchContracts();
    } catch {
      // Handled in mutation hook
    }
  };

  const handleResetFilters = () => {
    setStatusFilter('ALL');
    setKeyword('');
    setPage(0);
  };

  const contracts = contractsPageInfo?.items || [];

  const columns = [
    {
      title: 'STT',
      key: 'stt',
      width: 55,
      render: (_: any, __: any, index: number) => (
        <span className="text-sm text-stay-text-secondary">
          {index + 1}
        </span>
      ),
    },
    {
      title: 'Mã HĐ',
      key: 'id',
      width: 95,
      render: (_: any, record: RentalContract) => (
        <span className="text-sm font-medium text-stay-primary">
          HD{record.id}
        </span>
      ),
    },
    {
      title: 'Phòng',
      key: 'room',
      render: (_: any, record: RentalContract) => (
        <div>
          <span
            onClick={() => handleOpenDetail(record)}
            className="font-medium text-sm text-stay-text block cursor-pointer hover:text-stay-primary hover:underline"
          >
            {record.room?.name
              ? /^phòng\s/i.test(record.room.name.trim())
                ? record.room.name.trim()
                : `Phòng ${record.room.name.trim()}`
              : '—'}
          </span>
          {record.room?.buildingName && (
            <span className="text-xs text-stay-text-muted block">
              {record.room.buildingName}
            </span>
          )}
        </div>
      ),
    },
    {
      title: 'Chủ trọ',
      key: 'landlord',
      render: (_: any, record: RentalContract) => (
        <div>
          <p className="font-medium text-[14px] text-stay-text truncate">
            {record.landlord?.fullName || '—'}
          </p>
          {record.landlord?.phone && (
            <p className="text-[12px] text-stay-text-secondary truncate">
              {record.landlord.phone}
            </p>
          )}
        </div>
      ),
    },
    {
      title: 'Tiền thuê & Cọc',
      key: 'price',
      align: 'right' as const,
      render: (_: any, record: RentalContract) => (
        <div className="text-right">
          <div className="font-semibold text-[14px] text-stay-text">
            {formatCurrency(record.rentPrice)}/tháng
          </div>
          <div className="text-[12px] text-stay-text-muted mt-0.5">
            Cọc: {formatCurrency(record.depositAmount)}
          </div>
        </div>
      ),
    },
    {
      title: 'Thời hạn thuê',
      key: 'duration',
      width: 170,
      render: (_: any, record: RentalContract) => (
        <span className="text-[14px] text-stay-text">
          {record.startDate ? formatDate(record.startDate) : '—'} → {record.endDate ? formatDate(record.endDate) : '—'}
        </span>
      ),
    },
    {
      title: 'Vai trò',
      key: 'role',
      align: 'center' as const,
      width: 120,
      render: (_: any, record: RentalContract) => {
        const isRep =
          (currentUserId != null &&
            record.representativeTenant?.tenant?.user?.id != null &&
            String(record.representativeTenant.tenant.user.id) === String(currentUserId)) ||
          Boolean(
            record.tenants?.some(
              (ct) =>
                currentUserId != null &&
                ct.tenant?.user?.id != null &&
                String(ct.tenant.user.id) === String(currentUserId) &&
                ct.isRepresentative
            )
          );
        return isRep ? (
          <span className="inline-flex items-center px-2 py-0.5 rounded-full text-xs font-semibold bg-stay-primary-subtle text-stay-primary border border-stay-primary/20">
            Đại diện
          </span>
        ) : (
          <span className="inline-flex items-center px-2 py-0.5 rounded-full text-xs font-medium text-stay-text-muted bg-stay-bg-app border border-stay-border">
            Thành viên
          </span>
        );
      },
    },
    {
      title: 'Trạng thái',
      key: 'status',
      align: 'center' as const,
      width: 130,
      render: (_: any, record: RentalContract) =>
        isTenantCurrentContract(record, currentUserId) ? (
          <StatusBadge status="ACTIVE" label="Đang thuê" />
        ) : (
          <StatusBadge status={record.status} />
        ),
    },
    {
      title: 'Thao tác',
      key: 'action',
      align: 'center' as const,
      width: 80,
      render: (_: any, record: RentalContract) => (
        <div className="flex items-center justify-center">
          <Tooltip title="Xem chi tiết hợp đồng">
            <button
              type="button"
              className="stay-action-btn"
              onClick={() => handleOpenDetail(record)}
            >
              <Eye className="w-4 h-4" />
            </button>
          </Tooltip>
        </div>
      ),
    },
  ];

  return (
    <div className="flex-1 flex flex-col min-h-0 space-y-3.5">
      {/* 1. Lời mời liên kết tài khoản từ chủ trọ (nếu có) */}
      {invitationData?.hasPendingInvitation && invitationData.invitation && (
        <TenantLinkInviteBanner
          invitation={invitationData.invitation}
          onOpenInviteModal={() => setInviteModalOpen(true)}
        />
      )}

      {/* 2. Bộ lọc & Tìm kiếm - Chuẩn hóa đồng bộ giao diện toàn sàn */}
      <div className="bg-stay-card-bg p-3.5 sm:p-4 rounded-[8px] border border-[#D7D7DB] dark:border-slate-700 shadow-none flex flex-wrap items-center gap-3">
        <Input
          placeholder="Tìm theo phòng, tòa nhà, chủ trọ..."
          prefix={<Search className="w-4 h-4 text-[#8C8C8C]" />}
          value={keyword}
          onChange={(e) => {
            setKeyword(e.target.value);
            setPage(0);
          }}
          allowClear
          className="w-full sm:w-[320px] h-[40px] rounded-[8px]"
        />

        <Select
          value={statusFilter}
          onChange={(val) => {
            setStatusFilter(val);
            setPage(0);
          }}
          className="w-full sm:w-[200px] h-[40px] rounded-[8px]"
          options={[
            { label: 'Tất cả trạng thái', value: 'ALL' },
            { label: 'Đang thuê (Hiệu lực)', value: 'ACTIVE' },
            { label: 'Đã thay thế (Bản cũ)', value: 'SUPERSEDED' },
            { label: 'Đã thanh lý (Kết thúc)', value: 'TERMINATED' },
          ]}
        />

        <Button
          icon={<RotateCcw className="w-4 h-4 text-stay-text-secondary" />}
          onClick={handleResetFilters}
          className="h-[40px] rounded-[8px] border-[#D7D7DB] dark:border-slate-700 text-stay-text hover:text-stay-primary font-medium"
        >
          Đặt lại
        </Button>
      </div>

      {/* 3. Bảng danh sách hợp đồng */}
      <Table<RentalContract>
        rowKey="id"
        columns={columns}
        dataSource={contracts}
        loading={isLoading}
        scroll={{ x: 'max-content' }}
        className="overflow-x-auto"
        pagination={{
          current: (contractsPageInfo?.page ?? 0) + 1,
          pageSize: contractsPageInfo?.size ?? 10,
          total: contractsPageInfo?.totalElements ?? 0,
          showSizeChanger: true,
          pageSizeOptions: ['10', '20', '50'],
          showTotal: (total) => `Tổng ${total} hợp đồng`,
          onChange: (p, s) => {
            setPage(p - 1);
            setSize(s);
          },
        }}
      />

      {/* Modal chi tiết hợp đồng */}
      <TenantContractDetailModal
        open={detailModalOpen}
        contract={selectedContract}
        onCancel={() => {
          setDetailModalOpen(false);
          setSelectedContract(null);
        }}
      />

      {/* Modal phản hồi lời mời liên kết tài khoản */}
      <TenantLinkInvitationModal
        open={inviteModalOpen}
        invitation={invitationData?.invitation}
        onCancel={() => setInviteModalOpen(false)}
        onAccept={handleAcceptInvite}
        onReject={handleRejectInvite}
      />
    </div>
  );
};
