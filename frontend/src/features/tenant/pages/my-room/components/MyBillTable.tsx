import React from 'react';
import { useNavigate } from 'react-router-dom';
import { Table, StatusBadge } from '@/shared/components';
import { Tooltip } from 'antd';
import { Eye } from 'lucide-react';
import { InvoiceResponse } from '@/shared/types/landlord';
import { PageResponse } from '@/shared/types/api';

interface MyBillTableProps {
  pageInfo?: PageResponse<InvoiceResponse>;
  bills?: InvoiceResponse[];
  isLoading?: boolean;
  onPageChange?: (page: number, size: number) => void;
}

export const MyBillTable: React.FC<MyBillTableProps> = ({
  pageInfo,
  bills,
  isLoading,
  onPageChange,
}) => {
  const navigate = useNavigate();
  const billColumns = [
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
      title: 'Kỳ cước tháng',
      dataIndex: 'billingPeriod',
      key: 'billingPeriod',
      render: (val: string) => <span className="font-medium text-[14px] text-stay-text">{val}</span>,
    },
    {
      title: 'Tiền phòng',
      dataIndex: 'roomPrice',
      key: 'roomPrice',
      width: 130,
      align: 'right' as const,
      render: (val: number) => (
        <span className="text-[14px] text-stay-text font-medium">
          {(val ?? 0).toLocaleString()} đ
        </span>
      ),
    },
    {
      title: 'Tiền dịch vụ',
      dataIndex: 'servicesAmount',
      key: 'servicesAmount',
      width: 130,
      align: 'right' as const,
      render: (val: number) => (
        <span className="text-[14px] text-stay-text font-medium">
          {(val ?? 0).toLocaleString()} đ
        </span>
      ),
    },
    {
      title: 'Tổng tiền',
      dataIndex: 'totalAmount',
      key: 'totalAmount',
      width: 150,
      align: 'right' as const,
      render: (val: number) => (
        <span className="font-semibold text-[14px] text-stay-primary">
          {val?.toLocaleString()} đ
        </span>
      ),
    },
    {
      title: 'Hạn thanh toán',
      dataIndex: 'dueDate',
      key: 'dueDate',
      width: 120,
      render: (d: string) => <span className="text-stay-text-secondary">{d || '—'}</span>,
    },
    {
      title: 'Trạng thái',
      dataIndex: 'status',
      key: 'status',
      width: 140,
      render: (st: string) => <StatusBadge status={st} />,
    },
    {
      title: 'Thao tác',
      key: 'action',
      width: 90,
      fixed: 'right' as const,
      render: (_: any) => {
        return (
          <div className="flex items-center justify-start gap-1.5">
            <Tooltip title="Xem chi tiết hóa đơn">
              <button
                type="button"
                className="stay-action-btn"
                onClick={() => navigate('/tenant/bills')}
              >
                <Eye className="w-4 h-4" />
              </button>
            </Tooltip>
          </div>
        );
      },
    },
  ];

  return (
    <div>
      <div>
        <h3 className="text-sm font-bold text-stay-text pb-3">
          Lịch Sử Hóa Đơn
        </h3>
      </div>

      <Table
        dataSource={pageInfo?.items ?? bills ?? []}
        columns={billColumns}
        rowKey="id"
        loading={isLoading}
        scroll={{ x: 'max-content' }}
        className="overflow-x-auto"
        pagination={
          pageInfo
            ? {
              current: (pageInfo.page ?? 0) + 1,
              pageSize: pageInfo.size ?? 10,
              total: pageInfo.totalElements ?? 0,
              showSizeChanger: true,
              pageSizeOptions: ['10', '20', '50'],
              showTotal: (total) => `Tổng ${total} hóa đơn`,
              onChange: (p, s) => onPageChange?.(p - 1, s),
            }
            : { pageSize: 5 }
        }
      />
    </div>
  );
};
