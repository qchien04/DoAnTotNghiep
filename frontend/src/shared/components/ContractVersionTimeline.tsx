import React from 'react';
import { History, ArrowRight, PlusCircle, MinusCircle, RefreshCw } from 'lucide-react';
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
      <div className="py-4 text-center text-xs text-stay-text-muted border border-stay-border rounded-xl bg-stay-bg-app">
        Đang tải lịch sử phiên bản hợp đồng...
      </div>
    );
  }

  if (!versions || versions.length === 0) {
    return (
      <div className="py-4 text-center text-xs text-stay-text-muted border border-dashed border-stay-border rounded-xl bg-stay-bg-app">
        Chưa có dữ liệu lịch sử phiên bản.
      </div>
    );
  }

  // Sắp xếp tăng dần để tính diff chính xác giữa phiên bản liền trước và phiên bản sau
  const ascVersions = [...versions].sort(
    (a, b) => (a.version ?? 1) - (b.version ?? 1) || Number(a.id) - Number(b.id)
  );

  const pairs = ascVersions.map((ver, idx) => ({
    current: ver,
    previous: idx > 0 ? ascVersions[idx - 1] : null,
  }));

  // Hiển thị mới nhất lên đầu
  const descPairs = [...pairs].reverse();

  return (
    <div className="space-y-2.5 pt-2 border-t border-stay-border-subtle">
      <div className="flex items-center gap-2">
        <History className="w-4 h-4 text-stay-primary" />
        <span className="text-sm font-semibold text-stay-text">
          Lịch sử thay đổi hợp đồng ({ascVersions.length})
        </span>
      </div>

      <div className="space-y-3 relative pl-4 before:content-[''] before:absolute before:left-[7px] before:top-3 before:bottom-3 before:w-[2px] before:bg-stay-border">
        {descPairs.map(({ current, previous }) => {
          const isViewing =
            currentContractId !== undefined && String(current.id) === String(currentContractId);
          const isActive = current.status === 'ACTIVE';

          const diffs: React.ReactNode[] = [];

          if (previous) {
            if (Number(previous.rentPrice) !== Number(current.rentPrice)) {
              const delta = Number(current.rentPrice) - Number(previous.rentPrice);
              diffs.push(
                <div key="rent" className="flex flex-wrap items-center gap-1.5 text-xs">
                  <RefreshCw className="w-3 h-3 text-stay-primary shrink-0" />
                  <span className="text-stay-text-secondary">Giá phòng:</span>
                  <span className="line-through text-stay-text-muted">
                    {formatCurrency(previous.rentPrice)}
                  </span>
                  <ArrowRight className="w-3 h-3 text-stay-text-muted" />
                  <span className="font-medium text-stay-text">
                    {formatCurrency(current.rentPrice)}/tháng
                  </span>
                  <span
                    className={`px-1.5 py-0.5 rounded text-xs font-medium ${
                      delta > 0
                        ? 'bg-amber-500/15 text-amber-600 dark:text-amber-400'
                        : 'bg-emerald-500/15 text-emerald-600 dark:text-emerald-400'
                    }`}
                  >
                    {delta > 0 ? `+${formatCurrency(delta)}` : formatCurrency(delta)}
                  </span>
                </div>
              );
            }

            if (Number(previous.depositAmount) !== Number(current.depositAmount)) {
              diffs.push(
                <div key="deposit" className="flex flex-wrap items-center gap-1.5 text-xs">
                  <RefreshCw className="w-3 h-3 text-stay-primary shrink-0" />
                  <span className="text-stay-text-secondary">Tiền cọc:</span>
                  <span className="line-through text-stay-text-muted">
                    {formatCurrency(previous.depositAmount)}
                  </span>
                  <ArrowRight className="w-3 h-3 text-stay-text-muted" />
                  <span className="font-medium text-stay-text">
                    {formatCurrency(current.depositAmount)}
                  </span>
                </div>
              );
            }

            if (
              previous.startDate !== current.startDate ||
              previous.endDate !== current.endDate
            ) {
              diffs.push(
                <div key="dates" className="flex flex-wrap items-center gap-1.5 text-xs">
                  <RefreshCw className="w-3 h-3 text-stay-primary shrink-0" />
                  <span className="text-stay-text-secondary">Thời hạn:</span>
                  <span className="line-through text-stay-text-muted">
                    {formatDate(previous.startDate)} → {formatDate(previous.endDate)}
                  </span>
                  <ArrowRight className="w-3 h-3 text-stay-text-muted" />
                  <span className="font-medium text-stay-text">
                    {formatDate(current.startDate)} → {formatDate(current.endDate)}
                  </span>
                </div>
              );
            }

            if (
              previous.paymentCycleDay !== undefined &&
              current.paymentCycleDay !== undefined &&
              previous.paymentCycleDay !== current.paymentCycleDay
            ) {
              diffs.push(
                <div key="cycle" className="flex flex-wrap items-center gap-1.5 text-xs">
                  <RefreshCw className="w-3 h-3 text-stay-primary shrink-0" />
                  <span className="text-stay-text-secondary">Chu kỳ thu tiền:</span>
                  <span className="line-through text-stay-text-muted">
                    Ngày {previous.paymentCycleDay}
                  </span>
                  <ArrowRight className="w-3 h-3 text-stay-text-muted" />
                  <span className="font-medium text-stay-text">
                    Ngày {current.paymentCycleDay}
                  </span>
                </div>
              );
            }

            if ((previous.termsAndConditions || '') !== (current.termsAndConditions || '')) {
              diffs.push(
                <div key="terms" className="flex items-center gap-1.5 text-xs">
                  <RefreshCw className="w-3 h-3 text-stay-primary shrink-0" />
                  <span className="text-stay-text-secondary">
                    Điều khoản & quy định hợp đồng đã được cập nhật.
                  </span>
                </div>
              );
            }

            // Diff dịch vụ
            const prevServices = previous.services || [];
            const currServices = current.services || [];
            const prevByName = new Map(prevServices.map((s) => [s.serviceName, s]));
            const currByName = new Map(currServices.map((s) => [s.serviceName, s]));

            currServices.forEach((cs) => {
              const old = prevByName.get(cs.serviceName);
              if (!old) {
                diffs.push(
                  <div key={`add-${cs.serviceName}`} className="flex items-center gap-1.5 text-xs">
                    <PlusCircle className="w-3 h-3 text-emerald-500 shrink-0" />
                    <span className="text-stay-text-secondary">Thêm dịch vụ:</span>
                    <span className="font-medium text-stay-text">
                      {cs.serviceName} ({formatCurrency(cs.appliedUnitPrice)}/{cs.unit || 'kỳ'})
                    </span>
                  </div>
                );
              } else if (Number(old.appliedUnitPrice) !== Number(cs.appliedUnitPrice)) {
                diffs.push(
                  <div key={`upd-${cs.serviceName}`} className="flex flex-wrap items-center gap-1.5 text-xs">
                    <RefreshCw className="w-3 h-3 text-stay-primary shrink-0" />
                    <span className="text-stay-text-secondary">Giá {cs.serviceName}:</span>
                    <span className="line-through text-stay-text-muted">
                      {formatCurrency(old.appliedUnitPrice)}
                    </span>
                    <ArrowRight className="w-3 h-3 text-stay-text-muted" />
                    <span className="font-medium text-stay-text">
                      {formatCurrency(cs.appliedUnitPrice)}/{cs.unit || 'kỳ'}
                    </span>
                  </div>
                );
              }
            });

            prevServices.forEach((ps) => {
              if (!currByName.has(ps.serviceName)) {
                diffs.push(
                  <div key={`rem-${ps.serviceName}`} className="flex items-center gap-1.5 text-xs">
                    <MinusCircle className="w-3 h-3 text-rose-500 shrink-0" />
                    <span className="text-stay-text-secondary">Ngừng áp dụng dịch vụ:</span>
                    <span className="font-medium text-stay-text">{ps.serviceName}</span>
                  </div>
                );
              }
            });
          }

          return (
            <div key={current.id} className="relative">
              {/* Timeline dot */}
              <span
                className={`absolute -left-[13px] top-3.5 w-3 h-3 rounded-full border-2 border-stay-card-bg ${
                  isActive ? 'bg-emerald-500' : 'bg-stay-primary'
                }`}
              />

              <div
                className={`rounded-xl border p-3 space-y-2 transition ${
                  isViewing
                    ? 'bg-stay-primary-subtle/30 border-stay-primary/40'
                    : 'bg-stay-card-bg border-stay-border'
                }`}
              >
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div className="flex flex-wrap items-center gap-2">
                    <span className="text-xs font-semibold px-2 py-0.5 rounded bg-stay-bg-app border border-stay-border text-stay-text">
                      v{current.version ?? 1}
                    </span>
                    <span className="text-xs text-stay-text-secondary">
                      #HD{current.id}
                    </span>
                    <StatusBadge status={current.status} size="sm" />
                    {isViewing && (
                      <span className="text-xs font-medium px-2 py-0.5 rounded-full bg-stay-primary-subtle text-stay-primary border border-stay-primary/20">
                        Đang xem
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
                  <div className="text-xs text-stay-text bg-stay-bg-app/70 border border-stay-border-subtle rounded-lg px-2.5 py-1.5">
                    <span className="font-medium text-stay-text-secondary">Lý do điều chỉnh: </span>
                    <span>{current.amendmentReason}</span>
                  </div>
                )}

                {previous ? (
                  <div className="space-y-1 pl-0.5">
                    {diffs.length > 0 ? (
                      diffs
                    ) : (
                      <p className="text-xs text-stay-text-muted m-0">
                        Kế thừa nguyên trạng điều khoản và giá từ phiên bản v{previous.version ?? 1}.
                      </p>
                    )}
                  </div>
                ) : (
                  <div className="text-xs text-stay-text-secondary flex flex-wrap gap-x-4 gap-y-1">
                    <span>Khởi tạo hợp đồng gốc</span>
                    <span>
                      Giá thuê: <span className="font-medium text-stay-text">{formatCurrency(current.rentPrice)}/tháng</span>
                    </span>
                    <span>
                      Cọc: <span className="font-medium text-stay-text">{formatCurrency(current.depositAmount)}</span>
                    </span>
                    <span>
                      Thời hạn: <span className="font-medium text-stay-text">{formatDate(current.startDate)} → {formatDate(current.endDate)}</span>
                    </span>
                  </div>
                )}
              </div>
            </div>
          );
        })}
      </div>
    </div>
  );
};
