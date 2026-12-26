import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { Eye, Plus, RotateCcw, Search } from 'lucide-react';
import { Select, Tabs, Tooltip } from 'antd';
import {
  BadWarningBadge,
  Button,
  Input,
  Modal,
  ReportEvidenceList,
  StatusBadge,
  Table,
  Tag,
} from '@/shared/components';
import type { ReportScope } from '@/shared/services/reportService';
import { CreateReportModal } from './CreateReportModal';
import { useMyReports } from '@/shared/hooks';
import {
  DisputeReport,
  DisputeReportStatus,
  DisputeReportType,
} from '@/shared/types/admin';
import {
  formatReportDateTime,
  REPORT_ACTION_LABELS,
  REPORT_STATUS_LABELS,
  REPORT_VIOLATION_META,
} from '@/shared/constants/reportMeta';

export const MyReportsPage: React.FC = () => {
  const [page, setPage] = useState(0);
  const [size, setSize] = useState(10);
  const [keyword, setKeyword] = useState('');
  const [reportScope, setReportScope] = useState<ReportScope>('AGAINST_ME');
  const [statusFilter, setStatusFilter] = useState<DisputeReportStatus | 'ALL'>('ALL');
  const [violationFilter, setViolationFilter] = useState<DisputeReportType | 'ALL'>('ALL');

  const { pageInfo, isLoading } = useMyReports({
    scope: reportScope,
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
      width: 155,
      render: (code: string, r: DisputeReport) => (
        <div>
          <span className="font-semibold text-stay-text text-[14px]">{code}</span>
          <p className="text-[13px] text-stay-text-secondary mt-0.5 mb-0">
            {formatReportDateTime(r.createdAt)}
          </p>
        </div>
      ),
    },
    {
      title: reportScope === 'AGAINST_ME' ? 'Người tố cáo' : 'Đối tượng bị tố cáo',
      key: 'landlord',
      render: (_: any, r: DisputeReport) => {
        const targetUser = reportScope === 'AGAINST_ME' ? r.reporter : r.landlord;
        return (
          <div className="space-y-0.5">
            <div className="flex items-center gap-1.5 flex-wrap">
              {targetUser?.id ? (
                <Link
                  to={`/profile/${targetUser.id}`}
                  className="text-[14px] font-medium text-stay-text hover:text-stay-primary transition-colors"
                >
                  {targetUser.fullName || '—'}
                </Link>
              ) : (
                <p className="text-[14px] font-medium text-stay-text m-0">{targetUser?.fullName || '—'}</p>
              )}
              {reportScope === 'SENT_BY_ME' && (
                <BadWarningBadge
                  hasWarning={r.landlord?.hasBadWarning}
                  warningCount={r.landlord?.warningCount}
                  warningNote={r.landlord?.warningNote}
                />
              )}
            </div>
            <p className="text-[13px] text-stay-text-secondary m-0">
              {targetUser?.phone || '—'}
            </p>
          </div>
        );
      },
    },
    {
      title: 'Loại vi phạm',
      dataIndex: 'violationType',
      key: 'violationType',
      render: (type: DisputeReportType) => {
        const meta = REPORT_VIOLATION_META[type] || { label: type, tag: 'pending' as const };
        return <Tag status={meta.tag}>{meta.label}</Tag>;
      },
    },
    {
      title: 'Nội dung',
      dataIndex: 'description',
      key: 'description',
      render: (val: string, r: DisputeReport) => (
        <div className="max-w-[300px] space-y-0.5">
          <p className="text-[14px] text-stay-text line-clamp-2 m-0">{val}</p>
          {r.evidenceImages && r.evidenceImages.length > 0 && (
            <span className="text-[13px] text-stay-text-secondary">
              {r.evidenceImages.length} tệp bằng chứng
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
      render: (st: DisputeReportStatus) => (
        <StatusBadge status={st} label={REPORT_STATUS_LABELS[st] || st} />
      ),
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
      <Tabs
        activeKey={reportScope}
        onChange={(key) => {
          setReportScope(key as ReportScope);
          setPage(0);
        }}
        items={[
          { key: 'AGAINST_ME', label: 'Bị tố cáo' },
          { key: 'SENT_BY_ME', label: 'Đơn tôi đã gửi' },
        ]}
        className="mb-0!"
      />

      {/* Filter Bar */}
      <div className="bg-stay-card-bg p-4 rounded-xl border border-[#D7D7DB] dark:border-slate-700 shadow-none flex flex-wrap items-center gap-3">
        <Input
          placeholder={
            reportScope === 'AGAINST_ME'
              ? 'Tìm theo mã đơn, tên hoặc SĐT người tố cáo...'
              : 'Tìm theo mã đơn, tên hoặc SĐT đối tượng bị tố cáo...'
          }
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
            { label: REPORT_VIOLATION_META.DEPOSIT_FRAUD.label, value: 'DEPOSIT_FRAUD' },
            { label: REPORT_VIOLATION_META.FAKE_INFO.label, value: 'FAKE_INFO' },
            { label: REPORT_VIOLATION_META.HARASSMENT.label, value: 'HARASSMENT' },
            { label: REPORT_VIOLATION_META.OTHER.label, value: 'OTHER' },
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
          <div className="flex items-center justify-end pt-1">
            <Button
              variant="outline"
              size="md"
              onClick={() => setDetailModalOpen(false)}
              className="h-9 px-4"
            >
              Đóng
            </Button>
          </div>
        }
        width={760}
        centered
        destroyOnClose
        title={
          selectedReport ? (
            <div className="flex items-center justify-between gap-4 pr-6 py-0.5 flex-wrap">
              <div className="flex items-center gap-2.5">
                <span className="text-base font-semibold text-stay-text">
                  Chi tiết đơn báo xấu
                </span>
                <span className="text-xs font-medium px-2 py-0.5 rounded-md bg-stay-bg-app border border-stay-border text-stay-text-secondary">
                  {selectedReport.code}
                </span>
              </div>
              <div className="flex items-center gap-2">
                <span className="text-sm font-normal text-stay-text-secondary">Trạng thái:</span>
                <StatusBadge
                  status={selectedReport.status}
                  label={REPORT_STATUS_LABELS[selectedReport.status] || selectedReport.status}
                  size="lg"
                />
              </div>
            </div>
          ) : (
            'Chi tiết đơn báo xấu'
          )
        }
      >
        {selectedReport && (
          <div className="space-y-4 pt-2 text-sm">
            {/* Khối thông tin chung */}
            <div className="bg-stay-bg-app/50 border border-stay-border rounded-xl p-4 grid grid-cols-1 sm:grid-cols-3 gap-4">
              <div>
                <div className="text-xs text-stay-text-secondary mb-1">
                  {reportScope === 'AGAINST_ME' ? 'Người báo cáo' : 'Đối tượng bị báo xấu'}
                </div>
                {(() => {
                  const detailUser =
                    reportScope === 'AGAINST_ME' ? selectedReport.reporter : selectedReport.landlord;
                  return (
                    <>
                      <div className="flex items-center gap-2 flex-wrap">
                        {detailUser?.id ? (
                          <Link
                            to={`/profile/${detailUser.id}`}
                            className="font-semibold text-stay-text hover:text-stay-primary transition-colors"
                          >
                            {detailUser.fullName || '—'}
                          </Link>
                        ) : (
                          <span className="font-semibold text-stay-text">
                            {detailUser?.fullName || '—'}
                          </span>
                        )}
                        {reportScope === 'SENT_BY_ME' && (
                          <BadWarningBadge
                            hasWarning={selectedReport.landlord?.hasBadWarning}
                            warningCount={selectedReport.landlord?.warningCount}
                            warningNote={selectedReport.landlord?.warningNote}
                          />
                        )}
                      </div>
                      {detailUser?.phone && (
                        <div className="text-xs text-stay-text-secondary mt-0.5">
                          {detailUser.phone}
                        </div>
                      )}
                    </>
                  );
                })()}
              </div>

              <div>
                <div className="text-xs text-stay-text-secondary mb-1">Loại vi phạm</div>
                <Tag status={REPORT_VIOLATION_META[selectedReport.violationType]?.tag || 'pending'}>
                  {REPORT_VIOLATION_META[selectedReport.violationType]?.label ||
                    selectedReport.violationType}
                </Tag>
              </div>

              <div>
                <div className="text-xs text-stay-text-secondary mb-1">Thời gian gửi</div>
                <div className="font-medium text-stay-text">
                  {formatReportDateTime(selectedReport.createdAt)}
                </div>
              </div>
            </div>

            {/* Nội dung chi tiết */}
            <div className="space-y-1.5">
              <span className="text-sm font-semibold text-stay-text block">Nội dung chi tiết</span>
              <div className="p-3.5 rounded-xl bg-stay-bg-app/50 border border-stay-border text-stay-text whitespace-pre-line leading-relaxed">
                {selectedReport.description}
              </div>
            </div>

            {/* Tệp bằng chứng */}
            {selectedReport.evidenceImages && selectedReport.evidenceImages.length > 0 && (
              <div className="space-y-2">
                <span className="text-sm font-semibold text-stay-text block">
                  Bằng chứng đính kèm
                </span>
                <ReportEvidenceList files={selectedReport.evidenceImages} />
              </div>
            )}

            {/* Kết quả xử lý */}
            <div className="bg-stay-card-bg border border-stay-border rounded-xl p-4 space-y-3">
              <div className="pb-2 border-b border-stay-border-subtle">
                <span className="text-sm font-semibold text-stay-text block">Kết quả xử lý</span>
              </div>

              {selectedReport.status === 'PENDING' ? (
                <p className="text-stay-text-secondary m-0">
                  Đơn báo xấu đang chờ quản trị viên xem xét và phản hồi.
                </p>
              ) : (
                <div className="space-y-3">
                  <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                    <div>
                      <div className="text-xs text-stay-text-secondary mb-0.5">Biện pháp áp dụng</div>
                      <div className="font-medium text-stay-text">
                        {selectedReport.adminAction
                          ? REPORT_ACTION_LABELS[selectedReport.adminAction] ||
                            selectedReport.adminAction
                          : 'Đã hoàn tất'}
                      </div>
                    </div>
                    <div>
                      <div className="text-xs text-stay-text-secondary mb-0.5">Thời gian xử lý</div>
                      <div className="font-medium text-stay-text">
                        {formatReportDateTime(selectedReport.handledAt)}
                      </div>
                    </div>
                  </div>
                  {selectedReport.conclusionNote && (
                    <div className="pt-2 border-t border-stay-border-subtle">
                      <div className="text-xs text-stay-text-secondary mb-1">Ghi chú kết luận</div>
                      <div className="p-3 rounded-lg bg-stay-bg-app/60 border border-stay-border text-stay-text whitespace-pre-line leading-relaxed">
                        {selectedReport.conclusionNote}
                      </div>
                    </div>
                  )}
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
