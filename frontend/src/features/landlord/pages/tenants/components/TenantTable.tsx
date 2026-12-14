import React from 'react';
import { Eye, Edit2, Trash2, UserCheck, UserX } from 'lucide-react';
import { Tooltip } from 'antd';
import { Table, Popconfirm, StatusBadge } from '@/shared/components';
import { Tenant, TenantLinkStatus } from '@/shared/types/landlord';
import { PageResponse } from '@/shared/types/api';

interface TenantTableProps {
  pageInfo?: PageResponse<Tenant>;
  isLoading: boolean;
  isDeleting: boolean;
  onPageChange?: (page: number, size: number) => void;
  onView: (tenant: Tenant) => void;
  onEdit: (tenant: Tenant) => void;
  onDelete: (id: string | number) => void;
  onRemoveFromContract?: (tenantId: string | number, contractId: string | number) => void;
  onAssignContract?: (tenant: Tenant) => void;
  onInvite: (tenant: Tenant) => void;
  onCancelInvite: (tenant: Tenant) => void;
}

export const TenantTable: React.FC<TenantTableProps> = ({
  pageInfo,
  isLoading,
  isDeleting,
  onPageChange,
  onView,
  onEdit,
  onDelete,
  onInvite,
  onCancelInvite,
}) => {
  const renderLinkStatus = (status: TenantLinkStatus) => {
    switch (status) {
      case 'LINKED':
        return <StatusBadge status="LINKED" label="Đã liên kết" />;
      case 'PENDING':
        return <StatusBadge status="PENDING" label="Chờ xác nhận" />;
      case 'REJECTED':
        return <StatusBadge status="REJECTED" label="Từ chối liên kết" />;
      default:
        return <StatusBadge status="NOT_LINKED" label="Chưa liên kết" />;
    }
  };

  const columns = [
    {
      title: 'STT',
      key: 'stt',
      width: 60,
      render: (_: any, __: any, index: number) => (
        <span className="text-[14px] text-stay-text-secondary font-medium">
          {index + 1}
        </span>
      ),
    },
    {
      title: 'Khách thuê',
      key: 'name',
      ellipsis: { showTitle: true },
      render: (_: any, r: Tenant) => (
        <div>
          <span className="font-medium text-stay-text text-[14px] block truncate">{r.fullName}</span>
          <span className="text-[12px] text-stay-text-secondary mt-0.5 block">{r.phone}</span>
        </div>
      ),
    },
    {
      title: 'CCCD',
      dataIndex: 'idCardNumber',
      key: 'idCardNumber',
      width: 140,
      ellipsis: { showTitle: true },
      render: (val: string) => (
        <span className="text-[14px] text-stay-text">
          {val || '—'}
        </span>
      ),
    },
    {
      title: 'Quê quán',
      dataIndex: 'hometown',
      key: 'hometown',
      width: 140,
      ellipsis: { showTitle: true },
      render: (val: string) => <span className="text-[14px] text-stay-text-secondary">{val || '—'}</span>,
    },
    {
      title: 'Tài khoản',
      key: 'linkStatus',
      width: 150,
      ellipsis: { showTitle: true },
      render: (_: any, r: Tenant) => renderLinkStatus(r.linkStatus),
    },
    {
      title: 'Thao tác',
      key: 'actions',
      width: 150,
      fixed: 'right' as const,
      render: (_: any, r: Tenant) => (
        <div className="flex items-center justify-start gap-1.5">
          <Tooltip title="Xem chi tiết">
            <button
              type="button"
              className="stay-action-btn"
              onClick={() => onView(r)}
            >
              <Eye className="w-4 h-4" />
            </button>
          </Tooltip>

          {r.linkStatus === 'PENDING' && (
            <Tooltip title="Hủy lời mời liên kết">
              <button
                type="button"
                className="stay-action-btn"
                onClick={() => onCancelInvite(r)}
              >
                <UserX className="w-4 h-4" />
              </button>
            </Tooltip>
          )}

          {(r.linkStatus === 'NOT_LINKED' || r.linkStatus === 'REJECTED') && (
            <Tooltip title="Mời liên kết tài khoản">
              <button
                type="button"
                className="stay-action-btn"
                onClick={() => onInvite(r)}
              >
                <UserCheck className="w-4 h-4" />
              </button>
            </Tooltip>
          )}

          <Tooltip title="Chỉnh sửa">
            <button
              type="button"
              className="stay-action-btn"
              onClick={() => onEdit(r)}
            >
              <Edit2 className="w-4 h-4" />
            </button>
          </Tooltip>

          <Tooltip title="Xóa hồ sơ khách thuê">
            <Popconfirm
              title="Xác nhận xóa hồ sơ khách thuê?"
              onConfirm={() => onDelete(r.id)}
              okText="Xóa vĩnh viễn"
              cancelText="Hủy"
              okButtonProps={{ danger: true }}
            >
              <button
                type="button"
                className="stay-action-btn text-rose-600 hover:bg-rose-50"
                disabled={isDeleting}
              >
                <Trash2 className="w-4 h-4" />
              </button>
            </Popconfirm>
          </Tooltip>
        </div>
      ),
    },
  ];

  return (
    <Table
      dataSource={pageInfo?.items ?? []}
      columns={columns}
      rowKey="id"
      loading={isLoading}
      pagination={{
        current: (pageInfo?.page ?? 0) + 1,
        pageSize: pageInfo?.size ?? 10,
        total: pageInfo?.totalElements ?? 0,
        showSizeChanger: true,
        pageSizeOptions: ['10', '20', '50'],
        showTotal: (total) => `Tổng ${total} khách thuê`,
        onChange: (page, pageSize) => onPageChange?.(page - 1, pageSize),
      }}
      scroll={{ x: 'max-content' }}
      className="overflow-x-auto"
    />
  );
};

