import React from 'react';
import { RotateCcw, Plus } from 'lucide-react';
import { Select, Button, DatePicker } from '@/shared/components';
import { InvoiceStatus, InvoiceType } from '@/shared/types/landlord';
import { formatBillingPeriod, parseBillingPeriod } from '../utils/billingPeriod';

interface BillFilterProps {
  billingMonth: string;
  onBillingMonthChange: (val: string) => void;
  invoiceTypeFilter?: InvoiceType | 'ALL';
  onInvoiceTypeFilterChange?: (val: InvoiceType | 'ALL') => void;
  statusFilter: InvoiceStatus | 'ALL';
  onStatusFilterChange: (val: InvoiceStatus | 'ALL') => void;
  onReset?: () => void;
  onOpenCreate?: () => void;
}

export const BillFilter: React.FC<BillFilterProps> = ({
  billingMonth,
  onBillingMonthChange,
  invoiceTypeFilter = 'ALL',
  onInvoiceTypeFilterChange,
  statusFilter,
  onStatusFilterChange,
  onReset,
  onOpenCreate,
}) => {
  const handleReset = () => {
    if (onReset) {
      onReset();
    } else {
      onBillingMonthChange('ALL');
      onInvoiceTypeFilterChange?.('ALL');
      onStatusFilterChange('ALL');
    }
  };

  return (
    <div className="bg-stay-card-bg p-4 rounded-xl border border-[#D7D7DB] dark:border-slate-700 shadow-none flex flex-wrap items-center gap-3">
      <div className="w-full sm:w-[200px]">
        <DatePicker
          picker="month"
          format="MM/YYYY"
          allowClear
          placeholder="Tất cả kỳ cước"
          value={parseBillingPeriod(billingMonth)}
          onChange={(date) => onBillingMonthChange(formatBillingPeriod(date, 'ALL'))}
          className="h-[40px]! rounded-[8px]!"
        />
      </div>

      {onInvoiceTypeFilterChange && (
        <Select
          value={invoiceTypeFilter}
          onChange={(val) => onInvoiceTypeFilterChange(val as InvoiceType | 'ALL')}
          className="w-full sm:w-[180px] h-[40px] rounded-[8px]"
          options={[
            { label: 'Tất cả loại HĐ', value: 'ALL' },
            { label: 'Hàng tháng', value: 'MONTHLY' },
            { label: 'Thanh lý HĐ', value: 'TERMINATION' },
          ]}
        />
      )}

      <Select
        value={statusFilter}
        onChange={(val) => onStatusFilterChange(val as InvoiceStatus | 'ALL')}
        className="w-full sm:w-[210px] h-[40px] rounded-[8px]"
        options={[
          { label: 'Tất cả trạng thái', value: 'ALL' },
          { label: 'Bản nháp (DRAFT)', value: 'DRAFT' },
          { label: 'Chờ thanh toán', value: 'UNPAID' },
          { label: 'Thanh toán một phần', value: 'PARTIALLY_PAID' },
          { label: 'Đã thanh toán', value: 'PAID' },
          { label: 'Quá hạn nộp', value: 'OVERDUE' },
          { label: 'Chờ hoàn cọc', value: 'PENDING_REFUND' },
          { label: 'Đã hoàn cọc', value: 'REFUND' },
          { label: 'Đã hủy', value: 'CANCELLED' },
        ]}
      />

      <Button
        icon={<RotateCcw className="w-4 h-4 text-stay-text-secondary" />}
        onClick={handleReset}
        className="h-[40px] rounded-[8px] border-[#D7D7DB] dark:border-stay-border text-stay-text hover:text-stay-primary font-medium"
      >
        Đặt lại
      </Button>

      {onOpenCreate && (
        <Button
          type="primary"
          icon={<Plus className="w-4 h-4" />}
          onClick={onOpenCreate}
          className="ml-auto bg-stay-primary hover:bg-stay-primary-hover h-[40px] px-4 font-medium"
        >
          Lập hóa đơn
        </Button>
      )}
    </div>
  );
};
