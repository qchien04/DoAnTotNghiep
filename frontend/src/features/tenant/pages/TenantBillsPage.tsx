import React, { useState } from 'react';
import { useTenantInvoices, useConfirmInvoiceTransferred } from '@/shared/hooks';
import { Button, Table, Input, StatusBadge, Tag } from '@/shared/components';
import { Tooltip, Select } from 'antd';
import {
  CheckCircle2,
  Search,
  Eye,
  RotateCcw,
} from 'lucide-react';
import { InvoiceResponse, InvoiceStatus } from '@/shared/types/landlord';
import { formatCurrency } from '@/shared/utils';
import { BillDetailModal } from '@/features/landlord/pages/bills/components/BillDetailModal';

export const TenantBillsPage: React.FC = () => {
  // Filter & Search states
  const [page, setPage] = useState(0);
  const [size, setSize] = useState(10);
  const [statusFilter, setStatusFilter] = useState<
    'ALL' | 'UNPAID' | 'PARTIALLY_PAID' | 'PAID' | 'OVERDUE' | 'PENDING_REFUND' | 'REFUND'
  >('ALL');
  const [searchKeyword, setSearchKeyword] = useState('');
  const [sortBy, setSortBy] = useState<string>('id');
  const sortDirection: 'desc' | 'asc' = 'desc';

  const { pageInfo, isLoading } = useTenantInvoices({
    page,
    size,
    status: statusFilter === 'ALL' ? undefined : statusFilter,
    keyword: searchKeyword || undefined,
    sortBy,
    sortDirection,
  });
  const { confirmTransferred, isConfirming } = useConfirmInvoiceTransferred();

  // Detail Modal State
  const [detailModalOpen, setDetailModalOpen] = useState(false);
  const [selectedBill, setSelectedBill] = useState<InvoiceResponse | null>(null);

  const handleOpenDetail = (bill: InvoiceResponse) => {
    setSelectedBill(bill);
    setDetailModalOpen(true);
  };

  const handleConfirmDirect = async (billId: number | string) => {
    try {
      await confirmTransferred(String(billId));
    } catch {
      // Handled in mutation hook
    }
  };

  const renderStatus = (st: InvoiceStatus | string, size: 'sm' | 'md' | 'lg' = 'md') => (
    <StatusBadge status={st} size={size} />
  );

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
      title: 'Kỳ cước',
      key: 'billingPeriod',
      width: 110,
      render: (_: any, r: InvoiceResponse) => (
        <div className="space-y-0.5">
          <span className="text-sm text-stay-text font-medium block">
            {r.billingPeriod || '—'}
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
      title: 'Phòng & Tòa nhà',
      key: 'roomInfo',
      ellipsis: { showTitle: true },
      render: (_: any, r: InvoiceResponse) => (
        <div>
          <span
            onClick={() => handleOpenDetail(r)}
            className="font-medium text-sm text-stay-text block cursor-pointer hover:text-stay-primary hover:underline"
          >
            {r.room?.name || 'Phòng thuê'}
          </span>
          {r.room?.buildingName && (
            <span className="text-xs text-stay-text-muted block truncate">
              {r.room.buildingName}
            </span>
          )}
        </div>
      ),
    },
    {
      title: 'Hạn nộp',
      key: 'dueDate',
      width: 110,
      render: (_: any, r: InvoiceResponse) => (
        <span className="text-sm text-stay-text-secondary">
          {r.dueDate || '—'}
        </span>
      ),
    },
    {
      title: 'Tổng tiền',
      key: 'totalAmount',
      width: 150,
      render: (_: any, r: InvoiceResponse) => (
        <div>
          <span className="font-medium text-stay-text text-sm block">
            {formatCurrency(r.totalAmount ?? 0)}
          </span>
          {r.status === 'PENDING_REFUND' && (
            <span className="text-xs text-purple-600 font-medium block">
              Chủ cần hoàn: {formatCurrency(r.refundAmount ?? 0)}
            </span>
          )}
          {r.status === 'REFUND' && (
            <span className="text-xs text-teal-600 font-medium block">
              Đã hoàn cọc: {formatCurrency(r.refundAmount ?? 0)}
            </span>
          )}
          {r.remainingAmount !== undefined &&
            r.remainingAmount > 0 &&
            (r.status === 'UNPAID' || r.status === 'PARTIALLY_PAID' || r.status === 'OVERDUE') && (
              <span className="text-xs text-rose-600 block">
                Còn nợ: {formatCurrency(r.remainingAmount)}
              </span>
            )}
        </div>
      ),
    },
    {
      title: 'Trạng thái',
      key: 'status',
      width: 140,
      render: (_: any, r: InvoiceResponse) => renderStatus(r.status),
    },
    {
      title: 'Thao tác',
      key: 'action',
      width: 120,
      fixed: 'right' as const,
      render: (_: any, r: InvoiceResponse) => {
        const canPay =
          r.status === 'UNPAID' || r.status === 'PARTIALLY_PAID' || r.status === 'OVERDUE';
        return (
          <div className="flex items-center justify-start gap-1.5">
            <Tooltip title="Xem chi tiết hóa đơn">
              <button
                type="button"
                className="stay-action-btn"
                onClick={() => handleOpenDetail(r)}
              >
                <Eye className="w-4 h-4" />
              </button>
            </Tooltip>

            <Tooltip
              title={
                canPay
                  ? 'Báo đã chuyển khoản'
                  : r.status === 'PENDING_REFUND'
                    ? 'Đang chờ chủ trọ hoàn tiền cọc'
                    : 'Không cần chuyển khoản'
              }
            >
              <button
                type="button"
                className={`stay-action-btn ${!canPay ? 'opacity-40 cursor-not-allowed' : ''}`}
                onClick={() => canPay && handleConfirmDirect(r.id)}
                disabled={!canPay || isConfirming}
              >
                <CheckCircle2 className="w-4 h-4" />
              </button>
            </Tooltip>
          </div>
        );
      },
    },
  ];

  return (
    <div className="flex-1 flex flex-col min-h-0 space-y-3.5">
      {/* Filter & Search Bar - Standardized like Landlord */}
      <div className="bg-stay-card-bg p-4 rounded-xl border border-[#D7D7DB] dark:border-slate-700 shadow-none flex flex-wrap items-center gap-3">
        <Input
          placeholder="Tìm mã HĐ, tháng, phòng..."
          prefix={<Search className="w-4 h-4 text-[#8C8C8C]" />}
          value={searchKeyword}
          onChange={(e) => {
            setSearchKeyword(e.target.value);
            setPage(0);
          }}
          allowClear
          className="w-full sm:w-[300px] h-[40px] rounded-[8px]"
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
            { label: 'Chờ thanh toán', value: 'UNPAID' },
            { label: 'Thanh toán 1 phần', value: 'PARTIALLY_PAID' },
            { label: 'Đã thanh toán', value: 'PAID' },
            { label: 'Quá hạn nộp', value: 'OVERDUE' },
            { label: 'Chờ hoàn cọc', value: 'PENDING_REFUND' },
            { label: 'Đã hoàn cọc', value: 'REFUND' },
          ]}
        />

        <Select
          value={sortBy}
          onChange={(val) => {
            setSortBy(val);
            setPage(0);
          }}
          className="w-full sm:w-[170px] h-[40px] rounded-[8px]"
          options={[
            { label: 'Mới nhất', value: 'id' },
            { label: 'Tổng tiền', value: 'totalamount' },
            { label: 'Hạn nộp', value: 'duedate' },
            { label: 'Kỳ cước', value: 'billingperiod' },
          ]}
        />

        <Button
          icon={<RotateCcw className="w-4 h-4 text-stay-text-secondary" />}
          onClick={() => {
            setSearchKeyword('');
            setStatusFilter('ALL');
            setSortBy('id');
            setPage(0);
          }}
          className="h-[40px] rounded-[8px] border-[#D7D7DB] dark:border-stay-border text-stay-text hover:text-stay-primary font-medium"
        >
          Đặt lại
        </Button>
      </div>

      {/* Bill Table */}
      <Table<InvoiceResponse>
        rowKey="id"
        dataSource={pageInfo?.items ?? []}
        columns={columns}
        loading={isLoading}
        scroll={{ x: 'max-content' }}
        className="overflow-x-auto"
        pagination={{
          current: (pageInfo?.page ?? 0) + 1,
          pageSize: pageInfo?.size ?? 10,
          total: pageInfo?.totalElements ?? 0,
          showSizeChanger: true,
          pageSizeOptions: ['10', '20', '50'],
          showTotal: (total) => `Tổng ${total} hóa đơn`,
          onChange: (p, s) => {
            setPage(p - 1);
            setSize(s);
          },
        }}
      />

      {/* Detail Modal */}
      <BillDetailModal
        open={detailModalOpen}
        bill={selectedBill}
        onCancel={() => setDetailModalOpen(false)}
        isTenantView
        onConfirmTransferred={(b) => {
          handleConfirmDirect(b.id);
          setDetailModalOpen(false);
        }}
        isConfirmingTransferred={isConfirming}
      />
    </div>
  );
};
