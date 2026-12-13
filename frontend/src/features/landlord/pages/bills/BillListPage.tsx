import React, { useState } from 'react';
import { Tabs } from 'antd';
import {
  useBills,
  usePendingBillingContracts,
  useCreateBill,
  useUpdateBill,
  usePublishBill,
  useCancelBill,
  useConfirmPayment,
  useConfirmRefund,
} from '@/shared/hooks';
import { message } from '@/shared/components';
import {
  InvoiceResponse,
  CreateInvoiceRequest,
  UpdateInvoiceRequest,
  InvoiceStatus,
  InvoiceType,
  InvoicePaymentRequest,
  PendingBillingContract,
} from '@/shared/types/landlord';
import { BillFilter } from './components/BillFilter';
import { BillTable } from './components/BillTable';
import { PendingBillingTab } from './components/PendingBillingTab';
import { CreateBillModal } from './components/CreateBillModal';
import { BillDetailModal } from './components/BillDetailModal';
import { ConfirmPaymentModal } from './components/ConfirmPaymentModal';
import { CancelBillModal } from './components/CancelBillModal';

const getCurrentBillingPeriod = (): string => {
  const now = new Date();
  return `${String(now.getMonth() + 1).padStart(2, '0')}/${now.getFullYear()}`;
};

export const BillListPage: React.FC = () => {
  const [activeTab, setActiveTab] = useState<'pending' | 'invoices'>('pending');
  const [pendingPeriod, setPendingPeriod] = useState<string>(() => getCurrentBillingPeriod());
  const [pendingKeyword, setPendingKeyword] = useState('');

  const [page, setPage] = useState(0);
  const [size, setSize] = useState(10);
  const [billingMonth, setBillingMonth] = useState<string>('ALL');
  const [invoiceTypeFilter, setInvoiceTypeFilter] = useState<InvoiceType | 'ALL'>('ALL');
  const [statusFilter, setStatusFilter] = useState<InvoiceStatus | 'ALL'>('ALL');

  const { contracts: pendingContracts, isLoading: isPendingLoading } =
    usePendingBillingContracts({
      billingPeriod: pendingPeriod,
      keyword: pendingKeyword || undefined,
    });

  const { pageInfo: billsPageInfo, isLoading } = useBills({
    page,
    size,
    billingPeriod: billingMonth,
    invoiceType: invoiceTypeFilter,
    status: statusFilter,
  });
  const { createBill, isCreating } = useCreateBill();
  const { updateBill, isUpdating } = useUpdateBill();
  const { publishBill, isPublishing } = usePublishBill();
  const { cancelBill } = useCancelBill();
  const { confirmPayment, isConfirming } = useConfirmPayment();
  const { confirmRefund, isConfirmingRefund } = useConfirmRefund();

  // Create / Edit Bill Modal (UC 23 & UC 24)
  const [createModalOpen, setCreateModalOpen] = useState(false);
  const [editingBill, setEditingBill] = useState<InvoiceResponse | null>(null);
  const [prefillContract, setPrefillContract] = useState<PendingBillingContract | null>(null);

  // Detail Modal
  const [detailModalOpen, setDetailModalOpen] = useState(false);
  const [viewingBill, setViewingBill] = useState<InvoiceResponse | null>(null);

  // Confirm Payment Modal (UC 26)
  const [paymentModalOpen, setPaymentModalOpen] = useState(false);
  const [selectedBill, setSelectedBill] = useState<InvoiceResponse | null>(null);

  // Cancel Modal (UC 25)
  const [cancelModalOpen, setCancelModalOpen] = useState(false);
  const [cancelReason, setCancelReason] = useState('');

  const handleCreateSubmit = async (dto: CreateInvoiceRequest) => {
    try {
      await createBill(dto);
      setCreateModalOpen(false);
      setEditingBill(null);
      setPrefillContract(null);
    } catch {
      // Đã xử lý thông báo trong hook useCreateBill
    }
  };

  const handleOpenCreateForPending = (contract: PendingBillingContract) => {
    setEditingBill(null);
    setPrefillContract(contract);
    setCreateModalOpen(true);
  };

  const handleOpenEdit = (bill: InvoiceResponse) => {
    setPrefillContract(null);
    setEditingBill(bill);
    setCreateModalOpen(true);
  };

  const handleUpdateSubmit = async (
    id: string | number,
    dto: UpdateInvoiceRequest,
    alsoPublish?: boolean
  ) => {
    try {
      await updateBill({ id, dto });
      if (alsoPublish) {
        await publishBill(id);
      }
      setCreateModalOpen(false);
      setEditingBill(null);
    } catch {
      // Đã xử lý thông báo trong hook useUpdateBill / usePublishBill
    }
  };

  const handlePublishBill = async (bill: InvoiceResponse) => {
    try {
      await publishBill(bill.id);
    } catch {
      // Đã xử lý thông báo trong hook usePublishBill
    }
  };

  const handleOpenDetail = (bill: InvoiceResponse) => {
    setViewingBill(bill);
    setDetailModalOpen(true);
  };

  const handleOpenPayment = (bill: InvoiceResponse) => {
    setSelectedBill(bill);
    setPaymentModalOpen(true);
  };

  const handlePaymentSubmit = async (billId: string | number, dto: InvoicePaymentRequest) => {
    try {
      await confirmPayment({ id: billId, dto });
      setPaymentModalOpen(false);
      setSelectedBill(null);
    } catch {
      // Đã xử lý thông báo trong hook useConfirmPayment
    }
  };

  const handleOpenCancel = (bill: InvoiceResponse) => {
    setSelectedBill(bill);
    setCancelReason('Lập nhầm phòng hoặc sai số chỉ số dịch vụ');
    setCancelModalOpen(true);
  };

  const handleCancelSubmit = async () => {
    if (!selectedBill) return;
    const trimmed = cancelReason.trim();
    if (!trimmed) {
      message.warning('Vui lòng nhập lý do hủy hóa đơn!');
      return;
    }
    try {
      await cancelBill({ id: selectedBill.id, cancelReason: trimmed });
      setCancelModalOpen(false);
      setSelectedBill(null);
    } catch {
      // Đã xử lý thông báo trong hook useCancelBill
    }
  };

  const handleConfirmRefund = async (bill: InvoiceResponse) => {
    try {
      await confirmRefund({ id: bill.id });
    } catch {
      // Handled in useConfirmRefund
    }
  };

  return (
    <div className="flex-1 flex flex-col min-h-0 space-y-3.5">
      <Tabs
        activeKey={activeTab}
        onChange={(key) => setActiveTab(key as 'pending' | 'invoices')}
        items={[
          {
            key: 'pending',
            label: `Cần lập hóa đơn (${pendingContracts.length})`,
          },
          {
            key: 'invoices',
            label: 'Danh sách hóa đơn',
          },
        ]}
        className="mb-0!"
      />

      {activeTab === 'pending' ? (
        <PendingBillingTab
          contracts={pendingContracts}
          isLoading={isPendingLoading}
          billingPeriod={pendingPeriod}
          onBillingPeriodChange={setPendingPeriod}
          keyword={pendingKeyword}
          onKeywordChange={setPendingKeyword}
          onReset={() => {
            setPendingPeriod(getCurrentBillingPeriod());
            setPendingKeyword('');
          }}
          onCreateForContract={handleOpenCreateForPending}
        />
      ) : (
        <>
          {/* Filter Bar */}
          <BillFilter
            billingMonth={billingMonth}
            onBillingMonthChange={(m) => {
              setBillingMonth(m);
              setPage(0);
            }}
            invoiceTypeFilter={invoiceTypeFilter}
            onInvoiceTypeFilterChange={(t) => {
              setInvoiceTypeFilter(t);
              setPage(0);
            }}
            statusFilter={statusFilter}
            onStatusFilterChange={(s) => {
              setStatusFilter(s);
              setPage(0);
            }}
            onOpenCreate={() => {
              setPrefillContract(null);
              setEditingBill(null);
              setCreateModalOpen(true);
            }}
          />

          {/* Bills Table */}
          <BillTable
            pageInfo={billsPageInfo}
            isLoading={isLoading}
            onPageChange={(p, s) => {
              setPage(p);
              setSize(s);
            }}
            onOpenDetail={handleOpenDetail}
            onOpenEdit={handleOpenEdit}
            onOpenPayment={handleOpenPayment}
            onOpenCancel={handleOpenCancel}
            onPublish={handlePublishBill}
            onConfirmRefund={handleConfirmRefund}
          />
        </>
      )}

      {/* Create / Edit Modal */}
      <CreateBillModal
        open={createModalOpen}
        confirmLoading={isCreating || isUpdating || isPublishing}
        editingBill={editingBill}
        prefillContract={prefillContract}
        onCancel={() => {
          setCreateModalOpen(false);
          setEditingBill(null);
          setPrefillContract(null);
        }}
        onSubmit={handleCreateSubmit}
        onUpdate={handleUpdateSubmit}
      />

      {/* Detail Modal */}
      <BillDetailModal
        open={detailModalOpen}
        bill={viewingBill}
        onCancel={() => setDetailModalOpen(false)}
        onOpenEdit={handleOpenEdit}
        onOpenPayment={handleOpenPayment}
        onPublish={handlePublishBill}
        onConfirmRefund={handleConfirmRefund}
        isConfirmingRefund={isConfirmingRefund}
      />

      {/* Confirm Payment Modal */}
      <ConfirmPaymentModal
        open={paymentModalOpen}
        bill={selectedBill}
        confirmLoading={isConfirming}
        onCancel={() => setPaymentModalOpen(false)}
        onSubmit={handlePaymentSubmit}
      />

      {/* Cancel Modal */}
      <CancelBillModal
        open={cancelModalOpen}
        bill={selectedBill}
        cancelReason={cancelReason}
        onCancelReasonChange={setCancelReason}
        onCancel={() => setCancelModalOpen(false)}
        onSubmit={handleCancelSubmit}
      />
    </div>
  );
};
