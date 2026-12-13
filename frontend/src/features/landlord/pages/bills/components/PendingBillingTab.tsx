import React from 'react';
import { FilePlus2, RotateCcw, Search } from 'lucide-react';
import { Button, Input, Table, DatePicker } from '@/shared/components';
import { PendingBillingContract } from '@/shared/types/landlord';
import { formatCurrency } from '@/shared/utils';
import { formatBillingPeriod, parseBillingPeriod } from '../utils/billingPeriod';

interface PendingBillingTabProps {
  contracts: PendingBillingContract[];
  isLoading: boolean;
  billingPeriod: string;
  onBillingPeriodChange: (val: string) => void;
  keyword: string;
  onKeywordChange: (val: string) => void;
  onReset: () => void;
  onCreateForContract: (contract: PendingBillingContract) => void;
}

export const PendingBillingTab: React.FC<PendingBillingTabProps> = ({
  contracts,
  isLoading,
  billingPeriod,
  onBillingPeriodChange,
  keyword,
  onKeywordChange,
  onReset,
  onCreateForContract,
}) => {
  const columns = [
    {
      title: 'Phòng & Hợp đồng',
      key: 'room',
      render: (_: unknown, r: PendingBillingContract) => (
        <div>
          <div className="font-semibold text-stay-text text-[14px]">
            {r.roomName || `Phòng #${r.roomId}`}
          </div>
          <div className="text-[13px] text-stay-text-secondary">
            HĐ #{r.contractId}
            {r.buildingName ? ` • ${r.buildingName}` : ''}
          </div>
        </div>
      ),
    },
    {
      title: 'Khách thuê đại diện',
      key: 'tenant',
      render: (_: unknown, r: PendingBillingContract) => (
        <div>
          <div className="font-medium text-stay-text text-[14px]">
            {r.representativeName || '—'}
          </div>
          <div className="text-[13px] text-stay-text-secondary">
            {r.representativePhone || '—'}
          </div>
        </div>
      ),
    },
    {
      title: 'Ngày thu hàng tháng',
      key: 'cycleDay',
      width: 170,
      render: (_: unknown, r: PendingBillingContract) => (
        <span className="text-[14px] text-stay-text">
          Ngày {r.effectiveCycleDay} ({r.billingPeriod})
        </span>
      ),
    },
    {
      title: 'Tiền phòng',
      dataIndex: 'rentPrice',
      key: 'rentPrice',
      align: 'right' as const,
      render: (val: number) => (
        <span className="font-semibold text-stay-text text-[14px]">
          {formatCurrency(Number(val || 0))}
        </span>
      ),
    },
    {
      title: 'Thao tác',
      key: 'action',
      width: 150,
      fixed: 'right' as const,
      render: (_: unknown, r: PendingBillingContract) => (
        <Button
          variant="primary"
          size="sm"
          icon={<FilePlus2 className="w-4 h-4" />}
          onClick={() => onCreateForContract(r)}
        >
          Lập hóa đơn
        </Button>
      ),
    },
  ];

  return (
    <div className="space-y-3.5">
      <div className="p-3.5 sm:p-4 rounded-[8px] bg-stay-card-bg border border-[#D7D7DB] dark:border-slate-700 shadow-none flex flex-wrap items-center gap-3">
        <Input
          placeholder="Tìm theo phòng, tòa nhà, tên hoặc SĐT khách..."
          prefix={<Search className="w-4 h-4 text-[#8C8C8C]" />}
          value={keyword}
          onChange={(e) => onKeywordChange(e.target.value)}
          allowClear
          className="w-full sm:w-[300px] h-[40px] rounded-[8px]"
        />

        <div className="w-full sm:w-[190px]">
          <DatePicker
            picker="month"
            format="MM/YYYY"
            allowClear={false}
            placeholder="Chọn kỳ cước"
            value={parseBillingPeriod(billingPeriod)}
            onChange={(date) => {
              const next = formatBillingPeriod(date);
              if (next) onBillingPeriodChange(next);
            }}
            className="h-[40px]! rounded-[8px]!"
          />
        </div>

        <Button
          icon={<RotateCcw className="w-4 h-4 text-stay-text-secondary" />}
          onClick={onReset}
          className="h-[40px] rounded-[8px] border-[#D7D7DB] dark:border-slate-700 text-stay-text hover:text-stay-primary font-medium"
        >
          Đặt lại
        </Button>
      </div>

      <Table
        dataSource={contracts}
        columns={columns}
        rowKey="contractId"
        loading={isLoading}
        pagination={{
          pageSize: 10,
          showSizeChanger: true,
          pageSizeOptions: ['10', '20', '50'],
          showTotal: (total) => `Tổng ${total} hợp đồng chưa lập hóa đơn`,
        }}
        scroll={{ x: 'max-content' }}
        className="overflow-x-auto"
      />
    </div>
  );
};
