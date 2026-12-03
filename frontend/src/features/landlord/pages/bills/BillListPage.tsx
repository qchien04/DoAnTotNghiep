import React, { useState } from 'react';
import {
  useBills,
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
} from '@/shared/types/landlord';
import { BillFilter } from './components/BillFilter';
import { BillTable } from './components/BillTable';
import { CreateBillModal } from './components/CreateBillModal';
import { BillDetailModal } from './components/BillDetailModal';
import { ConfirmPaymentModal } from './components/ConfirmPaymentModal';
import { CancelBillModal } from './components/CancelBillModal';

export const BillListPage: React.FC = () => {
  const [page, setPage] = useState(0);
  const [size, setSize] = useState(10);
  const [billingMonth, setBillingMonth] = useState<string>('ALL');
  const [invoiceTypeFilter, setInvoiceTypeFilter] = useState<InvoiceType | 'ALL'>('ALL');
  const [statusFilter, setStatusFilter] = useState<InvoiceStatus | 'ALL'>('ALL');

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
    } catch {
      // Đã xử lý thông báo trong hook useCreateBill
    }
  };

  const handleOpenEdit = (bill: InvoiceResponse) => {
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

      {/* Create / Edit Modal */}
      <CreateBillModal
        open={createModalOpen}
        confirmLoading={isCreating || isUpdating || isPublishing}
        editingBill={editingBill}
        onCancel={() => {
          setCreateModalOpen(false);
          setEditingBill(null);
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
