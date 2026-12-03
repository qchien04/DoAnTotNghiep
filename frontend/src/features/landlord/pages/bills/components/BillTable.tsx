import React from 'react';
import { Eye, Edit3, Send, DollarSign, XCircle, RotateCcw } from 'lucide-react';
import { Table, StatusBadge, Tag } from '@/shared/components';
import { Popconfirm, Tooltip } from 'antd';
import { InvoiceResponse, InvoiceStatus } from '@/shared/types/landlord';
import { PageResponse } from '@/shared/types/api';

interface BillTableProps {
  pageInfo?: PageResponse<InvoiceResponse>;
  isLoading: boolean;
  onPageChange?: (page: number, size: number) => void;
  onOpenDetail: (bill: InvoiceResponse) => void;
  onOpenEdit?: (bill: InvoiceResponse) => void;
  onOpenPayment: (bill: InvoiceResponse) => void;
  onOpenCancel: (bill: InvoiceResponse) => void;
  onPublish?: (bill: InvoiceResponse) => void;
  onConfirmRefund?: (bill: InvoiceResponse) => void;
}

export const BillTable: React.FC<BillTableProps> = ({
  pageInfo,
  isLoading,
  onPageChange,
  onOpenDetail,
  onOpenEdit,
  onOpenPayment,
  onOpenCancel,
  onPublish,
  onConfirmRefund,
}) => {
  const renderStatus = (st: InvoiceStatus) => <StatusBadge status={st} />;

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
      key: 'room',
      ellipsis: { showTitle: true },
      render: (_: any, r: InvoiceResponse) => (
        <div>
          <span
            onClick={() => onOpenDetail(r)}
            className="font-medium text-[14px] text-stay-text block cursor-pointer hover:text-stay-primary hover:underline"
          >
            {r.room?.name || '—'}
          </span>
          {r.room?.buildingName && (
            <span className="text-[12px] text-stay-text-muted block truncate">{r.room.buildingName}</span>
          )}
        </div>
      ),
    },
    {
      title: 'Đại diện',
      key: 'representativeTenant',
      width: 180,
      ellipsis: { showTitle: true },
      render: (_: any, r: InvoiceResponse) => (
        <div>
          <span className="text-[14px] font-medium text-stay-text block truncate">
            {r.tenant?.fullName || '—'}
          </span>
          {r.tenant?.phone && (
            <span className="text-[12px] text-stay-text-secondary block truncate">
              {r.tenant.phone}
            </span>
          )}
        </div>
      ),
    },
    {
      title: 'Kỳ cước',
      key: 'billingPeriod',
      width: 140,
      ellipsis: { showTitle: true },
      render: (_: any, r: InvoiceResponse) => (
        <div className="space-y-0.5">
          <span className="text-[14px] text-stay-text-secondary block">
            {r.billingPeriod}
          </span>
          {r.invoiceType === 'TERMINATION' && (
            <Tag color="purple" className="text-[11px] m-0">
              Thanh lý HĐ
            </Tag>
          )}
        </div>
      ),
    },
    {
      title: 'Tổng tiền',
      key: 'totalAmount',
      width: 170,
      render: (_: any, r: InvoiceResponse) => (
        <div>
          <span className="font-semibold text-stay-text text-[14px]">
            {(r.totalAmount ?? 0).toLocaleString()} đ
          </span>
          {r.status === 'PENDING_REFUND' && (
            <span className="text-[12px] text-purple-600 font-medium block">
              Hoàn cọc: {(r.refundAmount ?? 0).toLocaleString()} đ
            </span>
          )}
          {r.status === 'REFUND' && (
            <span className="text-[12px] text-teal-600 font-medium block">
              Đã hoàn: {(r.refundAmount ?? 0).toLocaleString()} đ
            </span>
          )}
          {r.remainingAmount !== undefined &&
            r.remainingAmount > 0 &&
            (r.status === 'UNPAID' || r.status === 'PARTIALLY_PAID' || r.status === 'OVERDUE') && (
              <span className="text-[12px] text-rose-600 block">
                Còn nợ: {r.remainingAmount.toLocaleString()} đ
              </span>
            )}
        </div>
      ),
    },
    {
      title: 'Hạn nộp',
      dataIndex: 'dueDate',
      key: 'dueDate',
      width: 120,
      ellipsis: { showTitle: true },
      render: (val: string) => <span className="text-[14px] text-stay-text-secondary">{val || '—'}</span>,
    },
    {
      title: 'Trạng thái',
      key: 'status',
      width: 140,
      ellipsis: { showTitle: true },
      render: (_: any, r: InvoiceResponse) => renderStatus(r.status),
    },
    {
      title: 'Thao tác',
      key: 'action',
      width: 120,
      fixed: 'right' as const,
      render: (_: any, r: InvoiceResponse) => (
        <div className="flex items-center justify-start gap-1.5">
          <Tooltip title="Xem chi tiết">
            <button
              type="button"
              className="stay-action-btn"
              onClick={() => onOpenDetail(r)}
            >
              <Eye className="w-4 h-4" />
            </button>
          </Tooltip>

          {r.status === 'DRAFT' && (
            <>
              {onOpenEdit && (
                <Tooltip title="Chỉnh sửa bản nháp">
                  <button
                    type="button"
                    className="stay-action-btn"
                    onClick={() => onOpenEdit(r)}
                  >
                    <Edit3 className="w-4 h-4" />
                  </button>
                </Tooltip>
              )}
              <Tooltip title="Ban hành hóa đơn">
                <button
                  type="button"
                  className="stay-action-btn"
                  onClick={() => onPublish && onPublish(r)}
                >
                  <Send className="w-4 h-4" />
                </button>
              </Tooltip>
              <Tooltip title="Hủy hóa đơn">
                <button
                  type="button"
                  className="stay-action-btn"
                  onClick={() => onOpenCancel(r)}
                >
                  <XCircle className="w-4 h-4" />
                </button>
              </Tooltip>
            </>
          )}

          {(r.status === 'UNPAID' || r.status === 'PARTIALLY_PAID' || r.status === 'OVERDUE') && (
            <>
              {onOpenEdit && r.invoiceType !== 'TERMINATION' && Number(r.paidAmount || 0) === 0 && (
                <Tooltip title="Điều chỉnh hóa đơn">
                  <button
                    type="button"
                    className="stay-action-btn"
                    onClick={() => onOpenEdit(r)}
                  >
                    <Edit3 className="w-4 h-4" />
                  </button>
                </Tooltip>
              )}
              <Tooltip title="Xác nhận thu tiền">
                <button
                  type="button"
                  className="stay-action-btn"
                  onClick={() => onOpenPayment(r)}
                >
                  <DollarSign className="w-4 h-4" />
                </button>
              </Tooltip>
              {r.invoiceType !== 'TERMINATION' && (
                <Tooltip title="Hủy hóa đơn">
                  <button
                    type="button"
                    className="stay-action-btn"
                    onClick={() => onOpenCancel(r)}
                  >
                    <XCircle className="w-4 h-4" />
                  </button>
                </Tooltip>
              )}
            </>
          )}

          {r.status === 'PENDING_REFUND' && onConfirmRefund && (
            <Popconfirm
              title="Xác nhận đã hoàn tiền cọc dư?"
              description={`Đánh dấu đã trả ${(r.refundAmount ?? 0).toLocaleString()} đ cho khách thuê (REFUND).`}
              okText="Đã hoàn tiền"
              cancelText="Hủy"
              onConfirm={() => onConfirmRefund(r)}
            >
              <Tooltip title="Xác nhận đã hoàn cọc (REFUND)">
                <button
                  type="button"
                  className="stay-action-btn text-purple-600 hover:bg-purple-50 dark:hover:bg-purple-950/30"
                >
                  <RotateCcw className="w-4 h-4" />
                </button>
              </Tooltip>
            </Popconfirm>
          )}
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
        showTotal: (total) => `Tổng ${total} hóa đơn`,
        onChange: (page, pageSize) => onPageChange?.(page - 1, pageSize),
      }}
      scroll={{ x: 'max-content' }}
      className="overflow-x-auto"
    />
  );
};
