import React, { useRef, useState, useEffect } from 'react';
import { Checkbox, message } from 'antd';
import { ImagePlus, X } from 'lucide-react';
import { Modal, Form, Select, Input, Button } from '@/shared/components';
import { fileService } from '@/shared/services/fileService';
import { useCreateReport } from '@/shared/hooks';
import { DisputeReportType } from '@/shared/types/admin';

interface ReportLandlordModalProps {
  open: boolean;
  onCancel: () => void;
  landlordId: number;
  landlordName: string;
  landlordPhone?: string;
  roomId?: number;
  roomTitle?: string;
}

const VIOLATION_OPTIONS: { label: string; value: DisputeReportType }[] = [
  { label: 'Lừa đảo tiền cọc / Yêu cầu chuyển khoản trước', value: 'DEPOSIT_FRAUD' },
  { label: 'Thông tin, giá hoặc hình ảnh phòng không đúng thực tế', value: 'FAKE_INFO' },
  { label: 'Thái độ xúc phạm, quấy rối hoặc đe dọa', value: 'HARASSMENT' },
  { label: 'Lý do khác', value: 'OTHER' },
];

export const ReportLandlordModal: React.FC<ReportLandlordModalProps> = ({
  open,
  onCancel,
  landlordId,
  landlordName,
  landlordPhone,
  roomId,
  roomTitle,
}) => {
  const [form] = Form.useForm();
  const fileInputRef = useRef<HTMLInputElement | null>(null);
  const { createReport, isSubmitting } = useCreateReport();

  const [attachRoom, setAttachRoom] = useState(Boolean(roomId));
  const [evidenceImages, setEvidenceImages] = useState<string[]>([]);
  const [isUploading, setIsUploading] = useState(false);

  useEffect(() => {
    if (open) {
      form.resetFields();
      setAttachRoom(Boolean(roomId));
      setEvidenceImages([]);
    }
  }, [open, roomId, form]);

  const handleFileChange = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const files = Array.from(e.target.files || []);
    e.target.value = '';
    if (files.length === 0) return;

    const remaining = 5 - evidenceImages.length;
    if (remaining <= 0) {
      message.warning('Chỉ được đính kèm tối đa 5 ảnh bằng chứng.');
      return;
    }

    const validFiles = files.slice(0, remaining).filter((f) => {
      const isImage = f.type.startsWith('image/');
      const isUnderLimit = f.size <= 10 * 1024 * 1024;
      if (!isImage) message.warning(`"${f.name}" không phải tệp hình ảnh.`);
      if (!isUnderLimit) message.warning(`"${f.name}" vượt quá 10MB.`);
      return isImage && isUnderLimit;
    });

    if (validFiles.length === 0) return;

    try {
      setIsUploading(true);
      const uploadedUrls = await fileService.uploadMultipleImages(validFiles, 'reports');
      setEvidenceImages((prev) => [...prev, ...uploadedUrls].slice(0, 5));
    } catch (err: any) {
      message.error(err?.response?.data?.message || 'Tải ảnh bằng chứng thất bại.');
    } finally {
      setIsUploading(false);
    }
  };

  const handleRemoveImage = (index: number) => {
    setEvidenceImages((prev) => prev.filter((_, idx) => idx !== index));
  };

  const handleFinish = async (values: { violationType: DisputeReportType; description: string }) => {
    await createReport({
      landlordId,
      roomId: attachRoom && roomId ? roomId : undefined,
      violationType: values.violationType,
      description: values.description.trim(),
      evidenceImages,
    });
    onCancel();
  };

  return (
    <Modal
      open={open}
      onCancel={onCancel}
      footer={null}
      width={540}
      destroyOnClose
      title={<span className="text-base font-semibold text-stay-text">Báo xấu chủ trọ</span>}
    >
      <Form form={form} layout="vertical" onFinish={handleFinish} className="pt-2 space-y-4">
        <div className="p-3 rounded-xl bg-stay-bg-app border border-stay-border space-y-2 text-sm">
          <div className="flex items-center justify-between gap-2">
            <span className="text-stay-text-secondary">Chủ trọ bị báo xấu:</span>
            <span className="font-medium text-stay-text">
              {landlordName}
              {landlordPhone ? ` (${landlordPhone})` : ''}
            </span>
          </div>

          {roomId && roomTitle && (
            <Checkbox
              checked={attachRoom}
              onChange={(e) => setAttachRoom(e.target.checked)}
              className="text-xs text-stay-text-secondary"
            >
              <span className="text-xs text-stay-text">
                Đính kèm phòng đang xem: <span className="font-medium">{roomTitle}</span>
              </span>
            </Checkbox>
          )}
        </div>

        <Form.Item
          name="violationType"
          label="Loại vi phạm"
          rules={[{ required: true, message: 'Vui lòng chọn loại vi phạm' }]}
        >
          <Select placeholder="Chọn lý do báo xấu" options={VIOLATION_OPTIONS} />
        </Form.Item>

        <Form.Item
          name="description"
          label="Mô tả chi tiết"
          rules={[
            { required: true, message: 'Vui lòng nhập mô tả chi tiết' },
            { min: 10, message: 'Vui lòng mô tả ít nhất 10 ký tự' },
          ]}
        >
          <Input.TextArea
            rows={4}
            maxLength={2000}
            showCount
            placeholder="Mô tả cụ thể sự việc, thời điểm hoặc nội dung trao đổi với chủ trọ..."
          />
        </Form.Item>

        <div className="space-y-2">
          <div className="flex items-center justify-between">
            <span className="text-sm font-medium text-stay-text">
              Ảnh bằng chứng <span className="text-xs font-normal text-stay-text-muted">(tùy chọn, tối đa 5 ảnh)</span>
            </span>
            <button
              type="button"
              disabled={isUploading || evidenceImages.length >= 5}
              onClick={() => fileInputRef.current?.click()}
              className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-medium border border-stay-border bg-stay-card-bg text-stay-text hover:bg-stay-bg-app disabled:opacity-50 cursor-pointer"
            >
              <ImagePlus className="w-3.5 h-3.5" />
              <span>{isUploading ? 'Đang tải...' : 'Thêm ảnh'}</span>
            </button>
            <input
              ref={fileInputRef}
              type="file"
              accept="image/*"
              multiple
              className="hidden"
              onChange={handleFileChange}
            />
          </div>

          {evidenceImages.length > 0 && (
            <div className="flex flex-wrap gap-2 pt-1">
              {evidenceImages.map((url, idx) => (
                <div
                  key={`${url}-${idx}`}
                  className="relative w-16 h-16 rounded-lg overflow-hidden border border-stay-border bg-stay-bg-app"
                >
                  <img src={url} alt={`Bằng chứng ${idx + 1}`} className="w-full h-full object-cover" />
                  <button
                    type="button"
                    onClick={() => handleRemoveImage(idx)}
                    className="absolute top-0.5 right-0.5 w-5 h-5 rounded-full bg-black/65 text-white flex items-center justify-center hover:bg-black cursor-pointer"
                    aria-label="Xóa ảnh"
                  >
                    <X className="w-3 h-3" />
                  </button>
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
            Gửi báo xấu
          </Button>
        </div>
      </Form>
    </Modal>
  );
};
