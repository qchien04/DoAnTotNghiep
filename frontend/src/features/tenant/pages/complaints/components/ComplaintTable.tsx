import React from 'react';
import { Eye, Trash2 } from 'lucide-react';
import { Tooltip } from 'antd';
import { Table, StatusBadge, Popconfirm } from '@/shared/components';
import { Complaint } from '@/shared/types/landlord';
import { PageResponse } from '@/shared/types/api';
import {
  getComplaintIncidentTypeLabel,
  getComplaintSeverityLabel,
} from '@/shared/utils';

interface ComplaintTableProps {
  pageInfo?: PageResponse<Complaint>;
  isLoading?: boolean;
  onPageChange?: (page: number, size: number) => void;
  onOpenDetail: (cmp: Complaint) => void;
  onDelete?: (id: string | number) => void;
  isDeleting?: boolean;
}

export const ComplaintTable: React.FC<ComplaintTableProps> = ({
  pageInfo,
  isLoading,
  onPageChange,
  onOpenDetail,
  onDelete,
  isDeleting,
}) => {
  const renderStatus = (st: string) => (
    <StatusBadge
      status={st}
      label={st === 'PENDING' ? 'Chờ tiếp nhận' : st === 'RESOLVED' ? 'Đã khắc phục' : undefined}
    />
  );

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
      title: 'Phòng',
      key: 'roomInfo',
      width: 170,
      render: (_: any, r: Complaint) => {
        const roomName = r.room?.name;
        return (
          <div className="space-y-0.5">
            <span className="text-[14px] text-stay-text font-medium block">
              {roomName || 'Phòng thuê'}
            </span>
          </div>
        );
      },
    },
    {
      title: 'Loại sự cố',
      dataIndex: 'type',
      key: 'type',
      width: 140,
      render: (t: string) => (
        <span className="text-[14px] text-stay-text-secondary">
          {getComplaintIncidentTypeLabel(t)}
        </span>
      ),
    },
    {
      title: 'Tiêu đề sự cố',
      dataIndex: 'title',
      key: 'title',
      render: (val: string, r: Complaint) => (
        <div className="space-y-0.5">
          <span
            onClick={() => onOpenDetail(r)}
            className="font-medium text-stay-text text-[14px] line-clamp-1 cursor-pointer hover:text-stay-primary hover:underline"
          >
            {val}
          </span>
          <p className="text-[12px] text-stay-text-muted line-clamp-1">{r.content}</p>
        </div>
      ),
    },
    {
      title: 'Mức độ',
      dataIndex: 'urgency',
      key: 'urgency',
      width: 120,
      render: (urg: string) => {
        const isUrgent = urg === 'HIGH' || urg === 'URGENT';
        return (
          <span
            className={` font-semibold px-2 py-0.5 rounded ${isUrgent
              ? 'text-rose-600 dark:text-rose-400'
              : 'text-stay-text-secondary'
              }`}
          >
            {getComplaintSeverityLabel(urg)}
          </span>
        );
      },
    },
    {
      title: 'Ngày gửi',
      dataIndex: 'createdAt',
      key: 'createdAt',
      width: 120,
      render: (d: string) => (
        <span className="text-[14px] text-stay-text-secondary">
          {d ? new Date(d).toLocaleDateString('vi-VN') : '—'}
        </span>
      ),
    },
    {
      title: 'Trạng thái',
      dataIndex: 'status',
      key: 'status',
      width: 140,
      render: (st: string) => renderStatus(st),
    },
    {
      title: 'Phản hồi chủ nhà',
      dataIndex: 'resolutionNote',
      key: 'resolutionNote',
      width: 200,
      ellipsis: { showTitle: true },
      render: (val: string) => (
        <span className="text-sm text-stay-text-secondary">
          {val || '—'}
        </span>
      ),
    },
    {
      title: 'Thao tác',
      key: 'action',
      width: 120,
      fixed: 'right' as const,
      render: (_: any, r: Complaint) => {
        return (
          <div className="flex items-center justify-start gap-1.5">
            <Tooltip title="Xem chi tiết sự cố">
              <button
                type="button"
                className="stay-action-btn"
                onClick={() => onOpenDetail(r)}
              >
                <Eye className="w-4 h-4" />
              </button>
            </Tooltip>

            {r.status === 'PENDING' && onDelete && (
              <Popconfirm
                title="Xác nhận xóa báo hỏng?"
                description={`Bạn có chắc muốn xóa phản ánh "${r.title}"?`}
                onConfirm={() => onDelete(r.id)}
                okText="Xóa"
                cancelText="Hủy"
              >
                <Tooltip title="Xóa báo hỏng">
                  <button
                    type="button"
                    className="stay-action-btn"
                    disabled={isDeleting}
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>
                </Tooltip>
              </Popconfirm>
            )}
          </div>
        );
      },
    },
  ];

  return (
    <Table
      dataSource={pageInfo?.items ?? []}
      columns={columns}
      rowKey="id"
      loading={isLoading}
      scroll={{ x: 'max-content' }}
      className="overflow-x-auto"
      pagination={{
        current: (pageInfo?.page ?? 0) + 1,
        pageSize: pageInfo?.size ?? 10,
        total: pageInfo?.totalElements ?? 0,
        showSizeChanger: true,
        pageSizeOptions: ['10', '20', '50'],
        showTotal: (total) => `Tổng ${total} phản ánh`,
        onChange: (page, pageSize) => onPageChange?.(page - 1, pageSize),
      }}
    />
  );
};
