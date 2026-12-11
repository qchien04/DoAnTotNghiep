import React, { useEffect, useRef, useState } from 'react';
import { message } from 'antd';
import { ExternalLink, FileText, Upload, X } from 'lucide-react';
import { Button, Form, Input, Modal, Select } from '@/shared/components';
import { fileService } from '@/shared/services/fileService';
import { useCreateReport } from '@/shared/hooks';
import { DisputeReportType } from '@/shared/types/admin';

interface ReportLandlordModalProps {
  open: boolean;
  onCancel: () => void;
  landlordId: number;
  landlordName: string;
  landlordPhone?: string;
}

interface UploadedEvidenceItem {
  url: string;
  name: string;
  size: number;
  isPdf: boolean;
}

const MAX_EVIDENCE_FILES = 5;
const MAX_EVIDENCE_SIZE = 15 * 1024 * 1024; // 15MB
const ALLOWED_IMAGE_EXTS = new Set(['jpg', 'jpeg', 'png', 'webp', 'gif', 'svg']);

const VIOLATION_OPTIONS: { label: string; value: DisputeReportType }[] = [
  { label: 'Lừa đảo tiền cọc / Yêu cầu chuyển khoản trước', value: 'DEPOSIT_FRAUD' },
  { label: 'Thông tin hoặc cam kết không đúng thực tế', value: 'FAKE_INFO' },
  { label: 'Thái độ xúc phạm, quấy rối hoặc đe dọa', value: 'HARASSMENT' },
  { label: 'Lý do khác', value: 'OTHER' },
];

const formatFileSize = (bytes: number): string => {
  if (!bytes || bytes <= 0) return '';
  if (bytes >= 1024 * 1024) {
    return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
  }
  return `${Math.max(1, Math.round(bytes / 1024))} KB`;
};

const isSupportedEvidenceFile = (file: File): boolean => {
  const lowerName = file.name.toLowerCase();
  const ext = lowerName.includes('.') ? lowerName.split('.').pop() || '' : '';
  const isPdf = file.type === 'application/pdf' || ext === 'pdf';
  const isImage = file.type.startsWith('image/') || ALLOWED_IMAGE_EXTS.has(ext);
  return isPdf || isImage;
};

export const ReportLandlordModal: React.FC<ReportLandlordModalProps> = ({
  open,
  onCancel,
  landlordId,
  landlordName,
  landlordPhone,
}) => {
  const [form] = Form.useForm();
  const fileInputRef = useRef<HTMLInputElement | null>(null);
  const { createReport, isSubmitting } = useCreateReport();

  const [evidenceFiles, setEvidenceFiles] = useState<UploadedEvidenceItem[]>([]);
  const [isUploading, setIsUploading] = useState(false);

  useEffect(() => {
    if (open) {
      form.resetFields();
      setEvidenceFiles([]);
    }
  }, [open, form]);

  const handleFileChange = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const files = Array.from(e.target.files || []);
    e.target.value = '';
    if (files.length === 0) return;

    const remaining = MAX_EVIDENCE_FILES - evidenceFiles.length;
    if (remaining <= 0) {
      message.warning(`Chỉ được đính kèm tối đa ${MAX_EVIDENCE_FILES} tệp bằng chứng.`);
      return;
    }

    if (files.length > remaining) {
      message.warning(`Chỉ chọn thêm tối đa ${remaining} tệp nữa.`);
    }

    const validFiles = files.slice(0, remaining).filter((file) => {
      const supported = isSupportedEvidenceFile(file);
      const underLimit = file.size <= MAX_EVIDENCE_SIZE;
      if (!supported) {
        message.warning(`"${file.name}" không đúng định dạng (chỉ nhận ảnh hoặc PDF).`);
      } else if (!underLimit) {
        message.warning(`"${file.name}" vượt quá dung lượng tối đa 15MB.`);
      }
      return supported && underLimit;
    });

    if (validFiles.length === 0) return;

    try {
      setIsUploading(true);
      const uploaded = await fileService.uploadMultipleFiles(validFiles, 'reports');
      const items: UploadedEvidenceItem[] = uploaded.map((res, idx) => {
        const srcFile = validFiles[idx];
        const lowerName = (res.originalFileName || srcFile?.name || '').toLowerCase();
        const isPdf =
          res.contentType === 'application/pdf' ||
          lowerName.endsWith('.pdf') ||
          res.url.toLowerCase().endsWith('.pdf');

        return {
          url: res.url,
          name: res.originalFileName || srcFile?.name || `Tệp ${idx + 1}`,
          size: res.size || srcFile?.size || 0,
          isPdf,
        };
      });
      setEvidenceFiles((prev) => [...prev, ...items].slice(0, MAX_EVIDENCE_FILES));
    } catch (err: any) {
      message.error(err?.response?.data?.message || 'Tải tệp bằng chứng thất bại.');
    } finally {
      setIsUploading(false);
    }
  };

  const handleRemoveFile = (index: number) => {
    setEvidenceFiles((prev) => prev.filter((_, idx) => idx !== index));
  };

  const handleFinish = async (values: { violationType: DisputeReportType; description: string }) => {
    await createReport({
      landlordId,
      violationType: values.violationType,
      description: values.description.trim(),
      evidenceImages: evidenceFiles.map((item) => item.url),
    });
    onCancel();
  };

  return (
    <Modal
      open={open}
      onCancel={onCancel}
      footer={null}
      width={580}
      destroyOnClose
      title={<span className="text-[16px] font-semibold text-stay-text">Báo xấu chủ trọ</span>}
    >
      <Form
        form={form}
        layout="vertical"
        requiredMark={false}
        onFinish={handleFinish}
        className="pt-2 space-y-4"
      >
        {/* Đối tượng bị báo xấu */}
        <div className="pb-3.5 border-b border-stay-border-subtle flex items-center justify-between gap-4">
          <span className="text-[14px] text-stay-text-secondary">Chủ trọ bị báo xấu</span>
          <span className="text-[14px] font-semibold text-stay-text text-right">
            {landlordName}
            {landlordPhone ? ` · ${landlordPhone}` : ''}
          </span>
        </div>

        <Form.Item
          name="violationType"
          label={<span className="text-[14px] font-medium text-stay-text">Loại vi phạm</span>}
          rules={[{ required: true, message: 'Vui lòng chọn loại vi phạm' }]}
          className="mb-0"
        >
          <Select size="large" placeholder="Chọn lý do báo xấu" options={VIOLATION_OPTIONS} />
        </Form.Item>

        <Form.Item
          name="description"
          label={<span className="text-[14px] font-medium text-stay-text">Mô tả chi tiết</span>}
          rules={[
            { required: true, message: 'Vui lòng nhập mô tả chi tiết' },
            { min: 10, message: 'Vui lòng mô tả ít nhất 10 ký tự' },
          ]}
          className="mb-0"
        >
          <Input.TextArea
            rows={4}
            maxLength={2000}
            showCount
            placeholder="Mô tả cụ thể sự việc, thời điểm và nội dung trao đổi với chủ trọ..."
          />
        </Form.Item>

        {/* Tệp bằng chứng (Ảnh / PDF tối đa 15MB) */}
        <div className="space-y-2.5">
          <div className="flex items-center justify-between gap-2">
            <span className="text-[14px] font-medium text-stay-text">
              Tệp bằng chứng{' '}
            </span>
            <span className="text-[13px] text-stay-text-secondary tabular-nums">
              {evidenceFiles.length}/{MAX_EVIDENCE_FILES} tệp
            </span>
          </div>

          <input
            ref={fileInputRef}
            type="file"
            accept="image/jpeg,image/png,image/webp,image/gif,image/svg+xml,application/pdf,.pdf"
            multiple
            style={{ display: 'none' }}
            tabIndex={-1}
            aria-hidden="true"
            onChange={handleFileChange}
          />

          <button
            type="button"
            disabled={isUploading || evidenceFiles.length >= MAX_EVIDENCE_FILES}
            onClick={() => fileInputRef.current?.click()}
            className="w-full rounded-lg border border-dashed border-stay-border bg-stay-card-bg px-4 py-3 flex items-center justify-center gap-2.5 text-[14px] text-stay-text-secondary hover:border-stay-primary hover:text-stay-primary disabled:opacity-50 disabled:cursor-not-allowed transition-colors cursor-pointer"
          >
            <Upload className="w-4 h-4 shrink-0" />
            <span>
              {isUploading
                ? 'Đang tải tệp lên...'
                : 'Tải lên ảnh (JPG, PNG, WEBP, GIF) hoặc PDF · tối đa 15MB/tệp'}
            </span>
          </button>

          {evidenceFiles.length > 0 && (
            <div className="rounded-lg border border-stay-border bg-stay-card-bg divide-y divide-stay-border-subtle">
              {evidenceFiles.map((item, idx) => (
                <div
                  key={`${item.url}-${idx}`}
                  className="flex items-center justify-between gap-3 px-3 py-2"
                >
                  <div className="flex items-center gap-3 min-w-0">
                    {item.isPdf ? (
                      <div className="w-10 h-10 rounded-lg border border-stay-border flex items-center justify-center shrink-0">
                        <FileText className="w-4 h-4 text-stay-primary" />
                      </div>
                    ) : (
                      <img
                        src={item.url}
                        alt={item.name}
                        className="w-10 h-10 rounded-lg object-cover border border-stay-border shrink-0"
                      />
                    )}
                    <div className="min-w-0">
                      <div className="text-[14px] font-medium text-stay-text truncate">
                        {item.name}
                      </div>
                      <div className="text-[12px] text-stay-text-secondary">
                        {item.isPdf ? 'PDF' : 'Hình ảnh'}
                        {item.size ? ` · ${formatFileSize(item.size)}` : ''}
                      </div>
                    </div>
                  </div>

                  <div className="flex items-center gap-1.5 shrink-0">
                    <a
                      href={item.url}
                      target="_blank"
                      rel="noreferrer"
                      className="w-7 h-7 rounded-md flex items-center justify-center text-stay-text-secondary hover:text-stay-primary transition-colors"
                      title="Xem tệp"
                    >
                      <ExternalLink className="w-3.5 h-3.5" />
                    </a>
                    <button
                      type="button"
                      onClick={() => handleRemoveFile(idx)}
                      className="w-7 h-7 rounded-md flex items-center justify-center text-stay-text-secondary hover:text-red-500 transition-colors cursor-pointer"
                      aria-label="Xóa tệp"
                    >
                      <X className="w-4 h-4" />
                    </button>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>

        <div className="flex items-center justify-end gap-2 pt-3 border-t border-stay-border-subtle">
          <Button variant="outline" size="sm" onClick={onCancel} disabled={isSubmitting}>
            Hủy
          </Button>
          <Button
            variant="primary"
            size="sm"
            htmlType="submit"
            loading={isSubmitting}
            disabled={isUploading}
          >
            Gửi đơn báo xấu
          </Button>
        </div>
      </Form>
    </Modal>
  );
};
