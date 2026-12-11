import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { ExternalLink, Eye, Plus, RotateCcw, Search } from 'lucide-react';
import { Image, Select, Tooltip } from 'antd';
import {
  BadWarningBadge,
  Button,
  Input,
  Modal,
  StatusBadge,
  Table,
  Tag,
} from '@/shared/components';
import { CreateReportModal } from './CreateReportModal';
import { useMyReports } from '@/shared/hooks';
import {
  DisputeReport,
  DisputeReportStatus,
  DisputeReportType,
  ReportEnforceAction,
} from '@/shared/types/admin';

const VIOLATION_META: Record<DisputeReportType, { label: string; tag: 'rented' | 'pending' }> = {
  DEPOSIT_FRAUD: { label: 'Lừa đảo tiền cọc', tag: 'rented' },
  FAKE_INFO: { label: 'Thông tin phòng sai thực tế', tag: 'rented' },
  HARASSMENT: { label: 'Xúc phạm / Đe dọa', tag: 'rented' },
  OTHER: { label: 'Lý do khác', tag: 'pending' },
};

const ACTION_LABELS: Record<ReportEnforceAction, string> = {
  DISMISS: 'Không phát hiện vi phạm (bác bỏ đơn)',
  WARN_USER: 'Đã gửi cảnh cáo tới chủ trọ',
  HIDE_ROOM: 'Đã ẩn phòng vi phạm khỏi sàn',
  BAN_USER: 'Đã khóa tài khoản chủ trọ & ẩn toàn bộ phòng',
};

const formatDateTime = (iso?: string | null) => {
  if (!iso) return '—';
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return iso;
  return d.toLocaleString('vi-VN', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  });
};

export const MyReportsPage: React.FC = () => {
  const [page, setPage] = useState(0);
  const [size, setSize] = useState(10);
  const [keyword, setKeyword] = useState('');
  const [statusFilter, setStatusFilter] = useState<DisputeReportStatus | 'ALL'>('ALL');
  const [violationFilter, setViolationFilter] = useState<DisputeReportType | 'ALL'>('ALL');

  const { pageInfo, isLoading } = useMyReports({
    page,
    size,
    keyword: keyword || undefined,
    status: statusFilter,
    violationType: violationFilter,
  });

  const [detailModalOpen, setDetailModalOpen] = useState(false);
  const [createModalOpen, setCreateModalOpen] = useState(false);
  const [selectedReport, setSelectedReport] = useState<DisputeReport | null>(null);

  const handleReset = () => {
    setKeyword('');
    setStatusFilter('ALL');
    setViolationFilter('ALL');
    setPage(0);
  };

  const columns = [
    {
      title: 'Mã đơn',
      dataIndex: 'code',
      key: 'code',
      width: 145,
      render: (code: string, r: DisputeReport) => (
        <div>
          <span className="font-semibold text-stay-text font-mono text-xs">{code}</span>
          <p className="text-xs text-stay-text-muted mt-0.5 mb-0">
            {formatDateTime(r.createdAt)}
          </p>
        </div>
      ),
    },
    {
      title: 'Đối tượng bị tố cáo',
      key: 'landlord',
      render: (_: any, r: DisputeReport) => (
        <div className="space-y-0.5">
          <div className="flex items-center gap-1.5 flex-wrap">
            {r.landlord?.id ? (
              <Link
                to={`/profile/${r.landlord.id}`}
                className="text-sm font-medium text-stay-text hover:text-stay-primary transition-colors"
              >
                {r.landlord.fullName || '—'}
              </Link>
            ) : (
              <p className="text-sm font-medium text-stay-text m-0">{r.landlord?.fullName || '—'}</p>
            )}
            <BadWarningBadge
              hasWarning={r.landlord?.hasBadWarning}
              warningCount={r.landlord?.warningCount}
              warningNote={r.landlord?.warningNote}
            />
          </div>
          <p className="text-xs text-stay-text-secondary m-0">
            {r.landlord?.phone || '—'}
          </p>
          {r.room?.name && (
            <p className="text-xs text-stay-text-muted m-0">
              Phòng: {r.room.name}
              {r.room.buildingName ? ` · ${r.room.buildingName}` : ''}
            </p>
          )}
        </div>
      ),
    },
    {
      title: 'Loại vi phạm',
      dataIndex: 'violationType',
      key: 'violationType',
      render: (type: DisputeReportType) => {
        const meta = VIOLATION_META[type] || { label: type, tag: 'pending' as const };
        return <Tag status={meta.tag}>{meta.label}</Tag>;
      },
    },
    {
      title: 'Nội dung',
      dataIndex: 'description',
      key: 'description',
      render: (val: string, r: DisputeReport) => (
        <div className="max-w-[280px] space-y-0.5">
          <p className="text-sm text-stay-text line-clamp-2 m-0">{val}</p>
          {r.evidenceImages && r.evidenceImages.length > 0 && (
            <span className="text-xs text-stay-text-muted">
              {r.evidenceImages.length} ảnh bằng chứng
            </span>
          )}
        </div>
      ),
    },
    {
      title: 'Trạng thái',
      dataIndex: 'status',
      key: 'status',
      width: 140,
      render: (st: DisputeReportStatus) => {
        if (st === 'RESOLVED') return <StatusBadge status="RESOLVED" label="Đã xử lý" />;
        if (st === 'REJECTED') return <StatusBadge status="REJECTED" label="Đã bác bỏ" />;
        return <StatusBadge status="PENDING" label="Chờ xử lý" />;
      },
    },
    {
      title: 'Thao tác',
      key: 'action',
      width: 90,
      fixed: 'right' as const,
      render: (_: any, r: DisputeReport) => (
        <Tooltip title="Xem chi tiết">
          <button
            type="button"
            className="stay-action-btn"
            onClick={() => {
              setSelectedReport(r);
              setDetailModalOpen(true);
            }}
          >
            <Eye className="w-4 h-4" />
          </button>
        </Tooltip>
      ),
    },
  ];

  return (
    <div className="flex-1 flex flex-col min-h-0 space-y-3.5">
      {/* Filter Bar */}
      <div className="bg-stay-card-bg p-4 rounded-xl border border-[#D7D7DB] dark:border-slate-700 shadow-none flex flex-wrap items-center gap-3">
        <Input
          placeholder="Tìm theo mã đơn, tên hoặc SĐT chủ trọ..."
          prefix={<Search className="w-4 h-4 text-[#8C8C8C]" />}
          value={keyword}
          onChange={(e) => {
            setKeyword(e.target.value);
            setPage(0);
          }}
          allowClear
          className="w-full sm:w-[320px] h-[40px] rounded-[8px]"
        />

        <Select
          value={statusFilter}
          onChange={(val) => {
            setStatusFilter(val);
            setPage(0);
          }}
          className="w-full sm:w-[190px] h-[40px] rounded-[8px]"
          options={[
            { label: 'Tất cả trạng thái', value: 'ALL' },
            { label: 'Chờ xử lý', value: 'PENDING' },
            { label: 'Đã xử lý', value: 'RESOLVED' },
            { label: 'Đã bác bỏ', value: 'REJECTED' },
          ]}
        />

        <Select
          value={violationFilter}
          onChange={(val) => {
            setViolationFilter(val);
            setPage(0);
          }}
          className="w-full sm:w-[220px] h-[40px] rounded-[8px]"
          options={[
            { label: 'Tất cả loại vi phạm', value: 'ALL' },
            { label: VIOLATION_META.DEPOSIT_FRAUD.label, value: 'DEPOSIT_FRAUD' },
            { label: VIOLATION_META.FAKE_INFO.label, value: 'FAKE_INFO' },
            { label: VIOLATION_META.HARASSMENT.label, value: 'HARASSMENT' },
            { label: VIOLATION_META.OTHER.label, value: 'OTHER' },
          ]}
        />

        <Button
          icon={<RotateCcw className="w-4 h-4 text-stay-text-secondary" />}
          onClick={handleReset}
          className="h-[40px] rounded-[8px] border-[#D7D7DB] dark:border-stay-border text-stay-text hover:text-stay-primary font-medium"
        >
          Đặt lại
        </Button>

        <Button
          variant="primary"
          icon={<Plus className="w-4 h-4" />}
          onClick={() => setCreateModalOpen(true)}
          className="h-[40px] rounded-[8px] ml-auto font-semibold"
        >
          Gửi tố cáo
        </Button>
      </div>

      {/* Reports Table */}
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
          showTotal: (total) => `Tổng ${total} đơn báo xấu`,
          onChange: (p, s) => {
            setPage(p - 1);
            setSize(s);
          },
        }}
        scroll={{ x: 'max-content' }}
        className="overflow-x-auto"
      />

      {/* Detail Modal */}
      <Modal
        open={detailModalOpen}
        onCancel={() => setDetailModalOpen(false)}
        footer={
          <div className="flex items-center justify-end">
            <Button variant="outline" size="sm" onClick={() => setDetailModalOpen(false)}>
              Đóng
            </Button>
          </div>
        }
        width={620}
        destroyOnClose
        title={
          <div className="flex items-center gap-2 text-stay-text font-semibold text-base">
            <span>Chi tiết đơn báo xấu {selectedReport?.code || ''}</span>
          </div>
        }
      >
        {selectedReport && (
          <div className="space-y-4 py-2">
            <div className="p-3.5 rounded-xl bg-stay-bg-app border border-stay-border grid grid-cols-1 sm:grid-cols-2 gap-3 text-sm">
              <div>
                <span className="text-xs text-stay-text-muted block mb-0.5">Tài khoản bị tố cáo</span>
                <div className="flex items-center gap-2 flex-wrap">
                  {selectedReport.landlord?.id ? (
                    <Link
                      to={`/profile/${selectedReport.landlord.id}`}
                      className="font-medium text-stay-text hover:text-stay-primary transition-colors"
                    >
                      {selectedReport.landlord.fullName || '—'}
                    </Link>
                  ) : (
                    <p className="font-medium text-stay-text m-0">
                      {selectedReport.landlord?.fullName || '—'}
                    </p>
                  )}
                  <BadWarningBadge
                    hasWarning={selectedReport.landlord?.hasBadWarning}
                    warningCount={selectedReport.landlord?.warningCount}
                    warningNote={selectedReport.landlord?.warningNote}
                  />
                </div>
                <p className="text-xs text-stay-text-secondary m-0">
                  {selectedReport.landlord?.phone || '—'}
                </p>
              </div>

              <div>
                <span className="text-xs text-stay-text-muted block mb-0.5">Ngày gửi</span>
                <p className="font-medium text-stay-text m-0">
                  {formatDateTime(selectedReport.createdAt)}
                </p>
              </div>

              {selectedReport.room && (
                <div className="sm:col-span-2 pt-2.5 border-t border-stay-border-subtle flex items-start justify-between gap-2">
                  <div>
                    <span className="text-xs text-stay-text-muted block mb-0.5">
                      Phòng liên quan
                    </span>
                    <p className="font-medium text-stay-text m-0">
                      {selectedReport.room.name || '—'}
                      {selectedReport.room.buildingName
                        ? ` · ${selectedReport.room.buildingName}`
                        : ''}
                    </p>
                    <p className="text-xs text-stay-text-secondary m-0">
                      {selectedReport.room.listedPrice
                        ? `Giá niêm yết: ${Number(selectedReport.room.listedPrice).toLocaleString('vi-VN')} đ/tháng`
                        : ''}
                      {selectedReport.room.addressDetail
                        ? ` · ${selectedReport.room.addressDetail}`
                        : ''}
                    </p>
                  </div>

                  {selectedReport.room.id && selectedReport.room.isPublic && (
                    <a
                      href={`/rooms/${selectedReport.room.id}`}
                      target="_blank"
                      rel="noreferrer"
                      className="inline-flex items-center gap-1 text-xs font-medium text-stay-primary hover:underline shrink-0"
                    >
                      <span>Xem phòng</span>
                      <ExternalLink className="w-3.5 h-3.5" />
                    </a>
                  )}
                </div>
              )}
            </div>

            <div className="space-y-1.5">
              <div className="flex items-center justify-between">
                <span className="text-xs text-stay-text-muted">Nội dung đã gửi</span>
                <Tag status={VIOLATION_META[selectedReport.violationType]?.tag || 'pending'}>
                  {VIOLATION_META[selectedReport.violationType]?.label || selectedReport.violationType}
                </Tag>
              </div>
              <p className="text-sm text-stay-text whitespace-pre-line leading-relaxed p-3 rounded-xl border border-stay-border-subtle bg-stay-card-bg m-0">
                {selectedReport.description}
              </p>
            </div>

            {selectedReport.evidenceImages && selectedReport.evidenceImages.length > 0 && (
              <div className="space-y-1.5">
                <span className="text-xs text-stay-text-muted block">
                  Ảnh bằng chứng ({selectedReport.evidenceImages.length})
                </span>
                <Image.PreviewGroup>
                  <div className="flex flex-wrap gap-2">
                    {selectedReport.evidenceImages.map((url, idx) => (
                      <Image
                        key={`${url}-${idx}`}
                        src={url}
                        alt={`Bằng chứng ${idx + 1}`}
                        width={84}
                        height={84}
                        className="object-cover rounded-lg border border-stay-border"
                      />
                    ))}
                  </div>
                </Image.PreviewGroup>
              </div>
            )}

            <div className="pt-3 border-t border-stay-border-subtle">
              {selectedReport.status === 'PENDING' ? (
                <p className="text-sm text-stay-text-secondary m-0">
                  Đơn báo xấu đang chờ quản trị viên xem xét và phản hồi.
                </p>
              ) : (
                <div className="p-3.5 rounded-xl bg-stay-bg-app border border-stay-border space-y-2 text-sm">
                  <div className="flex items-center justify-between gap-2">
                    <span className="text-xs font-medium text-stay-text-muted">
                      Kết quả xử lý từ quản trị viên
                    </span>
                    <StatusBadge
                      status={selectedReport.status}
                      label={selectedReport.status === 'RESOLVED' ? 'Đã xử lý' : 'Đã bác bỏ'}
                    />
                  </div>
                  {selectedReport.adminAction && (
                    <p className="font-medium text-stay-text m-0">
                      {ACTION_LABELS[selectedReport.adminAction] || selectedReport.adminAction}
                    </p>
                  )}
                  {selectedReport.conclusionNote && (
                    <p className="text-stay-text-secondary whitespace-pre-line m-0">
                      {selectedReport.conclusionNote}
                    </p>
                  )}
                  <p className="text-xs text-stay-text-muted m-0">
                    {selectedReport.handledAt
                      ? `Thời gian xử lý: ${formatDateTime(selectedReport.handledAt)}`
                      : ''}
                  </p>
                </div>
              )}
            </div>
          </div>
        )}
      </Modal>

      <CreateReportModal open={createModalOpen} onClose={() => setCreateModalOpen(false)} />
    </div>
  );
};
