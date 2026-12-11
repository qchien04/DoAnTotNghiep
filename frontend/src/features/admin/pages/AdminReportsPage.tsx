import React, { useState } from 'react';
import { ExternalLink, Eye, Gavel, RotateCcw, Search } from 'lucide-react';
import { Image, Tooltip } from 'antd';
import {
  BadWarningBadge,
  Button,
  Form,
  Input,
  Modal,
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
  ReportEnforceAction,
} from '@/shared/types/admin';

const VIOLATION_META: Record<DisputeReportType, { label: string; tag: 'rented' | 'pending' }> = {
  DEPOSIT_FRAUD: { label: 'Lừa đảo tiền cọc', tag: 'rented' },
  FAKE_INFO: { label: 'Thông tin phòng sai thực tế', tag: 'rented' },
  HARASSMENT: { label: 'Xúc phạm / Đe dọa', tag: 'rented' },
  OTHER: { label: 'Lý do khác', tag: 'pending' },
};

const ACTION_LABELS: Record<ReportEnforceAction, string> = {
  DISMISS: 'Bác bỏ tố cáo',
  WARN_USER: 'Gửi cảnh cáo tới chủ trọ',
  HIDE_ROOM: 'Ẩn phòng liên quan khỏi sàn',
  BAN_USER: 'Khóa tài khoản chủ trọ & ẩn toàn bộ phòng',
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
        { label: ACTION_LABELS.DISMISS, value: 'DISMISS' },
        { label: ACTION_LABELS.WARN_USER, value: 'WARN_USER' },
        ...(selectedReport.room?.id
          ? [{ label: ACTION_LABELS.HIDE_ROOM, value: 'HIDE_ROOM' }]
          : []),
        { label: ACTION_LABELS.BAN_USER, value: 'BAN_USER' },
      ]
    : [];

  const columns = [
    {
      title: 'Mã / Thời gian',
      dataIndex: 'code',
      key: 'code',
      width: 150,
      render: (code: string, r: DisputeReport) => (
        <div>
          <p className="font-medium text-stay-text text-sm">{code}</p>
          <p className="text-xs text-stay-text-muted">{formatDateTime(r.createdAt)}</p>
        </div>
      ),
    },
    {
      title: 'Chủ trọ bị tố cáo',
      key: 'landlord',
      render: (_: any, r: DisputeReport) => (
        <div className="space-y-0.5">
          <div className="flex items-center gap-1.5 flex-wrap">
            <p className="text-sm font-medium text-stay-text m-0">{r.landlord?.fullName || '—'}</p>
            <BadWarningBadge
              hasWarning={r.landlord?.hasBadWarning}
              warningCount={r.landlord?.warningCount}
              warningNote={r.landlord?.warningNote}
            />
          </div>
          <p className="text-xs text-stay-text-muted m-0">
            {r.landlord?.phone || (r.landlord?.id ? `ID #${r.landlord.id}` : '—')}
            {(r.landlord?.reportCount ?? 0) > 1 ? ` · ${r.landlord?.reportCount} đơn` : ''}
          </p>
          {r.room?.name && (
            <p className="text-xs text-stay-text-secondary truncate max-w-[240px]">
              Phòng: {r.room.name}
            </p>
          )}
        </div>
      ),
    },
    {
      title: 'Người báo cáo',
      key: 'reporter',
      render: (_: any, r: DisputeReport) => (
        <div>
          <p className="text-sm font-medium text-stay-text">{r.reporter?.fullName || '—'}</p>
          <p className="text-xs text-stay-text-muted">
            {r.reporter?.phone || (r.reporter?.id ? `UID #${r.reporter.id}` : '—')}
          </p>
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
          <p className="text-sm text-stay-text line-clamp-2">{val}</p>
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
        width={640}
        destroyOnClose
        title={
          <div className="flex items-center gap-2 text-stay-text font-semibold text-base">
            <span>Chi tiết báo xấu {selectedReport?.code || ''}</span>
          </div>
        }
      >
        {selectedReport && (
          <div className="space-y-4 py-2">
            {/* Thông tin đối tượng & người gửi */}
            <div className="p-3.5 rounded-xl bg-stay-bg-app border border-stay-border grid grid-cols-1 sm:grid-cols-2 gap-3 text-sm">
              <div>
                <span className="text-xs text-stay-text-muted block mb-0.5">Đối tượng bị tố cáo</span>
                <div className="flex items-center gap-1.5 flex-wrap">
                  <p className="font-medium text-stay-text m-0">{selectedReport.landlord?.fullName || '—'}</p>
                  <BadWarningBadge
                    hasWarning={selectedReport.landlord?.hasBadWarning}
                    warningCount={selectedReport.landlord?.warningCount}
                    warningNote={selectedReport.landlord?.warningNote}
                  />
                </div>
                <p className="text-xs text-stay-text-secondary m-0">
                  {selectedReport.landlord?.phone || (selectedReport.landlord?.id ? `ID #${selectedReport.landlord.id}` : '—')} · {selectedReport.landlord?.reportCount ?? 0} lượt báo xấu
                </p>
              </div>

              <div>
                <span className="text-xs text-stay-text-muted block mb-0.5">Người báo cáo</span>
                <p className="font-medium text-stay-text">{selectedReport.reporter?.fullName || '—'}</p>
                <p className="text-xs text-stay-text-secondary">
                  {selectedReport.reporter?.phone || (selectedReport.reporter?.id ? `UID #${selectedReport.reporter.id}` : '—')} · {formatDateTime(selectedReport.createdAt)}
                </p>
              </div>

              {selectedReport.room && (
                <div className="sm:col-span-2 pt-2.5 border-t border-stay-border-subtle flex items-start justify-between gap-2">
                  <div>
                    <span className="text-xs text-stay-text-muted block mb-0.5">
                      Phòng liên quan (bản ghi tại thời điểm báo xấu)
                    </span>
                    <p className="font-medium text-stay-text">
                      {selectedReport.room.name || '—'}
                      {selectedReport.room.buildingName
                        ? ` · ${selectedReport.room.buildingName}`
                        : ''}
                    </p>
                    <p className="text-xs text-stay-text-secondary">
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

            {/* Nội dung mô tả */}
            <div className="space-y-1.5">
              <div className="flex items-center justify-between">
                <span className="text-xs text-stay-text-muted">Nội dung chi tiết</span>
                <Tag status={VIOLATION_META[selectedReport.violationType]?.tag || 'pending'}>
                  {VIOLATION_META[selectedReport.violationType]?.label || selectedReport.violationType}
                </Tag>
              </div>
              <p className="text-sm text-stay-text whitespace-pre-line leading-relaxed p-3 rounded-xl border border-stay-border-subtle bg-stay-card-bg">
                {selectedReport.description}
              </p>
            </div>

            {/* Ảnh bằng chứng */}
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

            {/* Form xử lý hoặc Kết quả đã xử lý */}
            <div className="pt-3 border-t border-stay-border-subtle">
              {selectedReport.status === 'PENDING' ? (
                <Form form={form} layout="vertical" className="space-y-3">
                  <Form.Item
                    name="action"
                    label="Biện pháp xử lý"
                    rules={[{ required: true, message: 'Vui lòng chọn biện pháp xử lý' }]}
                  >
                    <Select placeholder="Chọn quyết định xử lý" options={actionOptions} />
                  </Form.Item>

                  <Form.Item
                    name="conclusionNote"
                    label="Kết luận xử lý"
                    rules={[{ required: true, message: 'Vui lòng nhập kết luận xử lý' }]}
                  >
                    <Input.TextArea
                      rows={3}
                      maxLength={2000}
                      placeholder="Ghi rõ căn cứ xác minh và lý do xử lý..."
                    />
                  </Form.Item>
                </Form>
              ) : (
                <div className="space-y-2 text-sm">
                  <div className="flex items-center justify-between">
                    <span className="text-xs text-stay-text-muted">Kết quả xử lý</span>
                    <span className="text-xs text-stay-text-muted">
                      {selectedReport.handledByName ? `${selectedReport.handledByName} · ` : ''}
                      {formatDateTime(selectedReport.handledAt)}
                    </span>
                  </div>
                  <p className="font-medium text-stay-text">
                    {selectedReport.adminAction
                      ? ACTION_LABELS[selectedReport.adminAction]
                      : 'Đã hoàn tất'}
                  </p>
                  {selectedReport.conclusionNote && (
                    <p className="text-sm text-stay-text-secondary whitespace-pre-line">
                      {selectedReport.conclusionNote}
                    </p>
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
