import React from 'react';
import { History } from 'lucide-react';
import { StatusBadge } from './ui/StatusBadge';
import { formatCurrency, formatDate } from '@/shared/utils';

export interface ContractHistoryServiceItem {
  id?: number | string;
  serviceName: string;
  appliedUnitPrice: number;
  unit?: string;
  billingMethod?: string;
}

export interface ContractHistoryVersionItem {
  id: number | string;
  version?: number;
  status: string;
  startDate: string;
  endDate: string;
  rentPrice: number;
  depositAmount: number;
  paymentCycleDay?: number;
  termsAndConditions?: string;
  amendmentReason?: string;
  createdAt?: string;
  services?: ContractHistoryServiceItem[];
}

interface ContractVersionTimelineProps {
  versions: ContractHistoryVersionItem[];
  currentContractId?: number | string;
  isLoading?: boolean;
}

export const ContractVersionTimeline: React.FC<ContractVersionTimelineProps> = ({
  versions,
  currentContractId,
  isLoading = false,
}) => {
  if (isLoading) {
    return (
      <div className="py-4 text-center text-sm text-stay-text-muted border border-stay-border rounded-xl bg-stay-bg-app">
        Đang tải lịch sử phiên bản hợp đồng...
      </div>
    );
  }

  if (!versions || versions.length === 0) {
    return (
      <div className="py-4 text-center text-sm text-stay-text-muted border border-dashed border-stay-border rounded-xl bg-stay-bg-app">
        Chưa có dữ liệu lịch sử phiên bản.
      </div>
    );
  }

  const ascVersions = [...versions].sort(
    (a, b) => (a.version ?? 1) - (b.version ?? 1) || Number(a.id) - Number(b.id)
  );

  const pairs = ascVersions.map((ver, idx) => ({
    current: ver,
    previous: idx > 0 ? ascVersions[idx - 1] : null,
  }));

  const descPairs = [...pairs].reverse();

  return (
    <div className="space-y-2.5 pt-2 border-t border-stay-border-subtle">
      <div className="flex items-center gap-2">
        <History className="w-4 h-4 text-stay-primary" />
        <span className="text-sm font-semibold text-stay-text">
          Lịch sử thay đổi hợp đồng
        </span>
      </div>

      <div className="space-y-2.5">
        {descPairs.map(({ current, previous }) => {
          const isViewing =
            currentContractId !== undefined && String(current.id) === String(currentContractId);

          const changes: string[] = [];

          if (previous) {
            if (Number(previous.rentPrice) !== Number(current.rentPrice)) {
              const delta = Number(current.rentPrice) - Number(previous.rentPrice);
              const deltaLabel = delta > 0 ? `+${formatCurrency(delta)}` : formatCurrency(delta);
              changes.push(
                `Giá phòng: ${formatCurrency(previous.rentPrice)} → ${formatCurrency(current.rentPrice)}/tháng (${deltaLabel})`
              );
            }

            if (Number(previous.depositAmount) !== Number(current.depositAmount)) {
              changes.push(
                `Tiền cọc: ${formatCurrency(previous.depositAmount)} → ${formatCurrency(current.depositAmount)}`
              );
            }

            if (previous.startDate !== current.startDate || previous.endDate !== current.endDate) {
              changes.push(
                `Thời hạn: ${formatDate(previous.startDate)} → ${formatDate(previous.endDate)}`
              );
            }

            if (
              previous.paymentCycleDay !== undefined &&
              current.paymentCycleDay !== undefined &&
              previous.paymentCycleDay !== current.paymentCycleDay
            ) {
              changes.push(
                `Chu kỳ thu tiền: Ngày ${previous.paymentCycleDay} → Ngày ${current.paymentCycleDay}`
              );
            }

            if ((previous.termsAndConditions || '') !== (current.termsAndConditions || '')) {
              changes.push('Điều khoản & quy định hợp đồng đã được cập nhật.');
            }

            const prevServices = previous.services || [];
            const currServices = current.services || [];
            const prevByName = new Map(prevServices.map((s) => [s.serviceName, s]));
            const currByName = new Map(currServices.map((s) => [s.serviceName, s]));

            currServices.forEach((cs) => {
              const old = prevByName.get(cs.serviceName);
              if (!old) {
                changes.push(
                  `Thêm dịch vụ: ${cs.serviceName} (${formatCurrency(cs.appliedUnitPrice)}/${cs.unit || 'kỳ'})`
                );
              } else if (Number(old.appliedUnitPrice) !== Number(cs.appliedUnitPrice)) {
                changes.push(
                  `Giá ${cs.serviceName}: ${formatCurrency(old.appliedUnitPrice)} → ${formatCurrency(cs.appliedUnitPrice)}/${cs.unit || 'kỳ'}`
                );
              }
            });

            prevServices.forEach((ps) => {
              if (!currByName.has(ps.serviceName)) {
                changes.push(`Ngừng áp dụng dịch vụ: ${ps.serviceName}`);
              }
            });
          }

          return (
            <div
              key={current.id}
              className={`rounded-xl border p-3.5 space-y-2 text-sm ${
                isViewing
                  ? 'bg-stay-primary-subtle/30 border-stay-primary/35'
                  : 'bg-stay-card-bg border-stay-border'
              }`}
            >
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div className="flex flex-wrap items-center gap-2">
                  <span className="font-semibold text-stay-text">
                    Phiên bản {current.version ?? 1}
                  </span>
                  <span className="text-stay-text-secondary">· HD{current.id}</span>
                  <StatusBadge status={current.status} size="sm" />
                  {isViewing && (
                    <span className="text-xs font-medium text-stay-primary">
                      (Đang xem)
                    </span>
                  )}
                </div>

                {current.createdAt && (
                  <span className="text-xs text-stay-text-muted">
                    Cập nhật: {formatDate(current.createdAt)}
                  </span>
                )}
              </div>

              {current.amendmentReason && (
                <p className="text-sm text-stay-text bg-stay-bg-app border border-stay-border-subtle rounded-lg px-3 py-2 m-0">
                  <span className="font-medium text-stay-text-secondary">Lý do điều chỉnh: </span>
                  {current.amendmentReason}
                </p>
              )}

              {previous ? (
                changes.length > 0 ? (
                  <ul className="list-disc pl-5 space-y-1 text-sm text-stay-text-secondary m-0">
                    {changes.map((line, i) => (
                      <li key={i}>{line}</li>
                    ))}
                  </ul>
                ) : (
                  <p className="text-sm text-stay-text-muted m-0">
                    Kế thừa nguyên trạng điều khoản và giá từ phiên bản {previous.version ?? 1}.
                  </p>
                )
              ) : (
                <div className="text-sm text-stay-text-secondary flex flex-wrap gap-x-5 gap-y-1">
                  <span>Khởi tạo hợp đồng gốc</span>
                  <span>
                    Giá thuê:{' '}
                    <span className="font-medium text-stay-text">
                      {formatCurrency(current.rentPrice)}/tháng
                    </span>
                  </span>
                  <span>
                    Cọc:{' '}
                    <span className="font-medium text-stay-text">
                      {formatCurrency(current.depositAmount)}
                    </span>
                  </span>
                  <span>
                    Thời hạn:{' '}
                    <span className="font-medium text-stay-text">
                      {formatDate(current.startDate)} → {formatDate(current.endDate)}
                    </span>
                  </span>
                </div>
              )}
            </div>
          );
        })}
      </div>
    </div>
  );
};
