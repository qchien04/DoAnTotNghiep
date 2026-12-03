import React from 'react';
import { Receipt } from 'lucide-react';
import { InvoiceResponse } from '@/shared/types/landlord';
import { StatusBadge, Tag } from '@/shared/components';
import { formatCurrency, formatDate } from '@/shared/utils';

interface TerminationSettlementSectionProps {
  invoice?: InvoiceResponse | null;
  terminatedAt?: string | null;
  depositAmount?: number | null;
  depositRefundAmount?: number | null;
}

export const TerminationSettlementSection: React.FC<TerminationSettlementSectionProps> = ({
  invoice,
  terminatedAt,
  depositAmount,
  depositRefundAmount,
}) => {
  const items = invoice?.items || [];
  const deposit = invoice?.depositApplied ?? depositAmount ?? 0;
  const totalCost = invoice?.totalAmount ?? 0;
  const refund = invoice?.refundAmount ?? depositRefundAmount ?? 0;
  const remaining = invoice?.remainingAmount ?? Math.max(0, totalCost - (invoice?.paidAmount ?? 0));

  return (
    <div className="space-y-3 pt-2 border-t border-stay-border-subtle">
      <div className="flex items-center justify-between gap-2 flex-wrap">
        <div className="flex items-center gap-2">
          <Receipt className="w-4 h-4 text-stay-primary" />
          <span className="text-sm font-semibold text-stay-text">
            Quyết toán &amp; Hóa đơn thanh lý {invoice ? `#${invoice.id}` : ''}
          </span>
        </div>
        <div className="flex items-center gap-2">
          {terminatedAt && (
            <span className="text-xs text-stay-text-secondary">
              Ngày thanh lý: {formatDate(terminatedAt)}
            </span>
          )}
          {invoice?.status && <StatusBadge status={invoice.status} size="sm" />}
        </div>
      </div>

      <div className="border border-stay-border rounded-xl overflow-hidden bg-stay-card-bg">
        {items.length > 0 && (
          <table className="w-full text-left border-collapse text-sm">
            <thead>
              <tr className="bg-stay-bg-app border-b border-stay-border text-stay-text-secondary font-semibold text-xs">
                <th className="py-2 px-3">Khoản mục</th>
                <th className="py-2 px-3 text-center">Chi tiết / Chỉ số</th>
                <th className="py-2 px-3 text-right">Thành tiền</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-stay-border-subtle text-stay-text">
              {items.map((item, idx) => {
                const isDiscount = item.itemType === 'DISCOUNT';
                const isSurcharge = item.itemType === 'SURCHARGE';
                return (
                  <tr key={item.id ?? idx} className="hover:bg-stay-bg-app/40 transition-colors">
                    <td className="py-2 px-3">
                      <div className="flex items-center gap-1.5">
                        {isSurcharge && (
                          <Tag color="warning" className="m-0 text-[11px]">
                            Phụ thu
                          </Tag>
                        )}
                        {isDiscount && (
                          <Tag color="error" className="m-0 text-[11px]">
                            Giảm trừ
                          </Tag>
                        )}
                        <span className="font-medium">{item.itemName}</span>
                      </div>
                    </td>
                    <td className="py-2 px-3 text-center text-xs text-stay-text-secondary">
                      {item.note || `${item.quantity ?? 1}`}
                    </td>
                    <td
                      className={`py-2 px-3 text-right font-semibold tabular-nums ${
                        isDiscount ? 'text-rose-600' : 'text-stay-text'
                      }`}
                    >
                      {isDiscount ? '-' : ''}
                      {formatCurrency(item.amount || 0)}
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        )}

        <div className="p-3.5 bg-stay-bg-app/50 border-t border-stay-border-subtle space-y-1.5 text-sm">
          <div className="flex justify-between text-stay-text-secondary">
            <span>Tổng chi phí dịch vụ &amp; phát sinh:</span>
            <span className="font-medium text-stay-text tabular-nums">{formatCurrency(totalCost)}</span>
          </div>
          <div className="flex justify-between text-stay-text-secondary">
            <span>Tiền cọc hợp đồng áp dụng:</span>
            <span className="font-medium text-stay-text tabular-nums">{formatCurrency(deposit)}</span>
          </div>
          {refund > 0 ? (
            <div className="flex justify-between items-center pt-1.5 border-t border-stay-border-subtle">
              <span className="font-semibold text-stay-text">
                {invoice?.status === 'REFUND' ? 'Đã hoàn trả khách thuê:' : 'Chủ trọ cần hoàn trả khách:'}
              </span>
              <span
                className={`font-bold text-base tabular-nums ${
                  invoice?.status === 'REFUND' ? 'text-teal-600' : 'text-purple-600'
                }`}
              >
                {formatCurrency(refund)}
              </span>
            </div>
          ) : remaining > 0 ? (
            <div className="flex justify-between items-center pt-1.5 border-t border-stay-border-subtle">
              <span className="font-semibold text-stay-text">Khách thuê cần đóng thêm:</span>
              <span className="font-bold text-base text-rose-600 tabular-nums">
                {formatCurrency(remaining)}
              </span>
            </div>
          ) : (
            <div className="flex justify-between items-center pt-1.5 border-t border-stay-border-subtle">
              <span className="font-semibold text-stay-text">Số dư sau đối soát:</span>
              <span className="font-bold text-emerald-600 tabular-nums">0 đ (Đã quyết toán đủ)</span>
            </div>
          )}

          {invoice?.paymentNote && (
            <p className="text-xs text-stay-text-secondary pt-1 m-0">
              Ghi chú: {invoice.paymentNote}
            </p>
          )}
        </div>
      </div>
    </div>
  );
};
