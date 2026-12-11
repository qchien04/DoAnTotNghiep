import React, { useState } from 'react';
import { Eye, Gavel, RotateCcw, Search } from 'lucide-react';
import { Tooltip } from 'antd';
import {
  BadWarningBadge,
  Button,
  Form,
  Input,
  Modal,
  ReportEvidenceList,
  Select,
  StatusBadge,
  Table,
  Tag,
} from '@/shared/components';
import { useEnforceReportAction, useReports } from '@/shared/hooks';
import {
  DisputeReport,
  DisputeReportStatus,
  DisputeReportType,
  EnforceReportDto,
} from '@/shared/types/admin';
import {
  formatReportDateTime,
  REPORT_ACTION_LABELS,
  REPORT_STATUS_LABELS,
  REPORT_VIOLATION_META,
} from '@/shared/constants/reportMeta';

export const AdminReportsPage: React.FC = () => {
  const [page, setPage] = useState(0);
  const [size, setSize] = useState(10);
  const [keyword, setKeyword] = useState('');
  const [statusFilter, setStatusFilter] = useState<DisputeReportStatus | 'ALL'>('ALL');
  const [violationFilter, setViolationFilter] = useState<DisputeReportType | 'ALL'>('ALL');

  const { pageInfo, isLoading } = useReports({
    page,
    size,
    keyword,
    status: statusFilter,
    violationType: violationFilter,
  });
  const { enforceReportAction, isEnforcing } = useEnforceReportAction();

  const [detailModalOpen, setDetailModalOpen] = useState(false);
  const [selectedReport, setSelectedReport] = useState<DisputeReport | null>(null);
  const [form] = Form.useForm();

  const handleReset = () => {
    setKeyword('');
    setStatusFilter('ALL');
    setViolationFilter('ALL');
    setPage(0);
  };

  const handleOpenDetail = (report: DisputeReport) => {
    setSelectedReport(report);
    form.resetFields();
    setDetailModalOpen(true);
  };

  const handleEnforceSubmit = async () => {
    if (!selectedReport) return;
    try {
      const values = await form.validateFields();
      await enforceReportAction({
        id: selectedReport.id,
        dto: {
          action: values.action,
          conclusionNote: values.conclusionNote.trim(),
        } as EnforceReportDto,
      });
      setDetailModalOpen(false);
    } catch {
      // Lỗi validate hoặc mutation đã được hiển thị trực tiếp
    }
  };

  const actionOptions = selectedReport
    ? [
        { label: REPORT_ACTION_LABELS.DISMISS, value: 'DISMISS' },
        { label: REPORT_ACTION_LABELS.WARN_USER, value: 'WARN_USER' },
        ...(selectedReport.room?.id
          ? [{ label: REPORT_ACTION_LABELS.HIDE_ROOM, value: 'HIDE_ROOM' }]
          : []),
        { label: REPORT_ACTION_LABELS.BAN_USER, value: 'BAN_USER' },
      ]
    : [];

  const columns = [
    {
      title: 'Mã / Thời gian',
      dataIndex: 'code',
      key: 'code',
      width: 155,
      render: (code: string, r: DisputeReport) => (
        <div>
          <p className="font-semibold text-stay-text text-[14px] m-0">{code}</p>
          <p className="text-[13px] text-stay-text-secondary mt-0.5 mb-0">
            {formatReportDateTime(r.createdAt)}
          </p>
        </div>
      ),
    },
    {
      title: 'Chủ trọ bị báo xấu',
      key: 'landlord',
      render: (_: any, r: DisputeReport) => (
        <div className="space-y-0.5">
          <div className="flex items-center gap-1.5 flex-wrap">
            <p className="text-[14px] font-medium text-stay-text m-0">
              {r.landlord?.fullName || '—'}
            </p>
            <BadWarningBadge
              hasWarning={r.landlord?.hasBadWarning}
              warningCount={r.landlord?.warningCount}
              warningNote={r.landlord?.warningNote}
            />
          </div>
          <p className="text-[13px] text-stay-text-secondary m-0">
            {r.landlord?.phone || (r.landlord?.id ? `ID #${r.landlord.id}` : '—')}
            {(r.landlord?.reportCount ?? 0) > 1 ? ` · ${r.landlord?.reportCount} đơn` : ''}
          </p>
        </div>
      ),
    },
    {
      title: 'Người báo cáo',
      key: 'reporter',
      render: (_: any, r: DisputeReport) => (
        <div className="space-y-0.5">
          <p className="text-[14px] font-medium text-stay-text m-0">
            {r.reporter?.fullName || '—'}
          </p>
          <p className="text-[13px] text-stay-text-secondary m-0">
            {r.reporter?.phone || '—'}
          </p>
        </div>
      ),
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
        <div className="max-w-[280px] space-y-0.5">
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
        <Tooltip title={r.status === 'PENDING' ? 'Xem & xử lý đơn' : 'Xem chi tiết'}>
          <button
            type="button"
            className="stay-action-btn"
            onClick={() => handleOpenDetail(r)}
          >
            {r.status === 'PENDING' ? <Gavel className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
          </button>
        </Tooltip>
      ),
    },
  ];

  return (
    <div className="flex-1 flex flex-col min-h-0 space-y-3.5">
      {/* Filter Bar */}
      <div className="p-4 rounded-xl bg-stay-card-bg border border-[#D7D7DB] dark:border-slate-700 shadow-none flex flex-wrap items-center gap-3">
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

      {/* Detail & Enforce Modal */}
      <Modal
        open={detailModalOpen}
        onCancel={() => setDetailModalOpen(false)}
        footer={
          selectedReport?.status === 'PENDING' ? (
            <div className="flex items-center justify-end gap-2">
              <Button variant="outline" size="sm" onClick={() => setDetailModalOpen(false)} disabled={isEnforcing}>
                Hủy
              </Button>
              <Button variant="primary" size="sm" onClick={handleEnforceSubmit} loading={isEnforcing}>
                Xác nhận xử lý
              </Button>
            </div>
          ) : (
            <div className="flex items-center justify-end">
              <Button variant="outline" size="sm" onClick={() => setDetailModalOpen(false)}>
                Đóng
              </Button>
            </div>
          )
        }
        width={660}
        destroyOnClose
        title={
          <div className="flex flex-wrap items-center gap-2.5 pr-6">
            <span className="text-[16px] font-semibold text-stay-text">
              Chi tiết đơn báo xấu {selectedReport?.code || ''}
            </span>
            {selectedReport && (
              <StatusBadge
                status={selectedReport.status}
                label={REPORT_STATUS_LABELS[selectedReport.status] || selectedReport.status}
              />
            )}
          </div>
        }
      >
        {selectedReport && (
          <div className="divide-y divide-stay-border-subtle">
            {/* Thông tin chung */}
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-x-6 gap-y-4 pb-4">
              <div>
                <div className="text-[13px] text-stay-text-secondary mb-1">Đối tượng bị tố cáo</div>
                <div className="flex items-center gap-1.5 flex-wrap">
                  <div className="text-[14px] font-medium text-stay-text">
                    {selectedReport.landlord?.fullName || '—'}
                  </div>
                  <BadWarningBadge
                    hasWarning={selectedReport.landlord?.hasBadWarning}
                    warningCount={selectedReport.landlord?.warningCount}
                    warningNote={selectedReport.landlord?.warningNote}
                  />
                </div>
                <div className="text-[13px] text-stay-text-secondary mt-0.5">
                  {selectedReport.landlord?.phone || (selectedReport.landlord?.id ? `ID #${selectedReport.landlord.id}` : '—')} · {selectedReport.landlord?.reportCount ?? 0} lượt báo xấu
                </div>
              </div>

              <div>
                <div className="text-[13px] text-stay-text-secondary mb-1">Người báo cáo</div>
                <div className="text-[14px] font-medium text-stay-text">
                  {selectedReport.reporter?.fullName || '—'}
                </div>
                {selectedReport.reporter?.phone && (
                  <div className="text-[13px] text-stay-text-secondary mt-0.5">
                    {selectedReport.reporter.phone}
                  </div>
                )}
              </div>

              <div>
                <div className="text-[13px] text-stay-text-secondary mb-1">Loại vi phạm</div>
                <Tag status={REPORT_VIOLATION_META[selectedReport.violationType]?.tag || 'pending'}>
                  {REPORT_VIOLATION_META[selectedReport.violationType]?.label || selectedReport.violationType}
                </Tag>
              </div>

              <div>
                <div className="text-[13px] text-stay-text-secondary mb-1">Ngày gửi</div>
                <div className="text-[14px] font-medium text-stay-text">
                  {formatReportDateTime(selectedReport.createdAt)}
                </div>
              </div>
            </div>

            {/* Nội dung chi tiết */}
            <div className="py-4 space-y-2">
              <h4 className="text-[14px] font-semibold text-stay-text m-0">Nội dung chi tiết</h4>
              <p className="text-[14px] text-stay-text whitespace-pre-line leading-relaxed m-0">
                {selectedReport.description}
              </p>
            </div>

            {/* Tệp bằng chứng (Ảnh / PDF) */}
            {selectedReport.evidenceImages && selectedReport.evidenceImages.length > 0 && (
              <div className="py-4 space-y-2.5">
                <h4 className="text-[14px] font-semibold text-stay-text m-0">
                  Tệp bằng chứng ({selectedReport.evidenceImages.length})
                </h4>
                <ReportEvidenceList files={selectedReport.evidenceImages} />
              </div>
            )}

            {/* Form xử lý hoặc Kết quả đã xử lý */}
            <div className="pt-4 space-y-3">
              <h4 className="text-[14px] font-semibold text-stay-text m-0">
                {selectedReport.status === 'PENDING' ? 'Xử lý đơn báo xấu' : 'Kết quả xử lý'}
              </h4>
              {selectedReport.status === 'PENDING' ? (
                <Form form={form} layout="vertical" requiredMark={false} className="space-y-3">
                  <Form.Item
                    name="action"
                    label={<span className="text-[14px] font-medium text-stay-text">Biện pháp xử lý</span>}
                    rules={[{ required: true, message: 'Vui lòng chọn biện pháp xử lý' }]}
                    className="mb-0"
                  >
                    <Select size="large" placeholder="Chọn quyết định xử lý" options={actionOptions} />
                  </Form.Item>

                  <Form.Item
                    name="conclusionNote"
                    label={<span className="text-[14px] font-medium text-stay-text">Kết luận xử lý</span>}
                    rules={[{ required: true, message: 'Vui lòng nhập kết luận xử lý' }]}
                    className="mb-0"
                  >
                    <Input.TextArea
                      rows={3}
                      maxLength={2000}
                      showCount
                      placeholder="Ghi rõ căn cứ xác minh và lý do xử lý..."
                    />
                  </Form.Item>
                </Form>
              ) : (
                <div className="space-y-3">
                  <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                    <div>
                      <div className="text-[13px] text-stay-text-secondary mb-0.5">Biện pháp áp dụng</div>
                      <div className="text-[14px] font-medium text-stay-text">
                        {selectedReport.adminAction
                          ? REPORT_ACTION_LABELS[selectedReport.adminAction]
                          : 'Đã hoàn tất'}
                      </div>
                    </div>
                    <div>
                      <div className="text-[13px] text-stay-text-secondary mb-0.5">Người &amp; thời gian xử lý</div>
                      <div className="text-[14px] font-medium text-stay-text">
                        {selectedReport.handledByName ? `${selectedReport.handledByName} · ` : ''}
                        {formatReportDateTime(selectedReport.handledAt)}
                      </div>
                    </div>
                  </div>
                  {selectedReport.conclusionNote && (
                    <div>
                      <div className="text-[13px] text-stay-text-secondary mb-0.5">Ghi chú kết luận</div>
                      <p className="text-[14px] text-stay-text whitespace-pre-line leading-relaxed m-0">
                        {selectedReport.conclusionNote}
                      </p>
                    </div>
                  )}
                </div>
              )}
            </div>
          </div>
        )}
      </Modal>
    </div>
  );
};
