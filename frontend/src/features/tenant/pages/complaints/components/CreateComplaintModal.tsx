import React, { useEffect, useRef, useState } from 'react';
import { Modal, Form, Input, Select, Button } from '@/shared/components';
import { message } from 'antd';
import { Loader2, Plus, Trash2 } from 'lucide-react';
import { CreateTenantComplaintDto } from '@/shared/types/tenant';
import { useTenantContracts } from '@/shared/hooks';
import { fileService } from '@/shared/services/fileService';
import { env } from '@/configs/env';

interface CreateComplaintModalProps {
  open: boolean;
  onCancel: () => void;
  onSubmit: (data: CreateTenantComplaintDto) => Promise<void>;
  loading?: boolean;
}

export const CreateComplaintModal: React.FC<CreateComplaintModalProps> = ({
  open,
  onCancel,
  onSubmit,
  loading,
}) => {
  const [form] = Form.useForm();
  const fileInputRef = useRef<HTMLInputElement>(null);
  const [uploadedImages, setUploadedImages] = useState<string[]>([]);
  const [isUploadingImages, setIsUploadingImages] = useState(false);
  const { pageInfo: contractsPage, isLoading: isContractsLoading } = useTenantContracts({
    status: 'ACTIVE',
    size: 50,
  });

  const activeContracts = contractsPage?.items ?? [];

  useEffect(() => {
    if (open) {
      if (activeContracts.length === 1) {
        form.setFieldsValue({ contractId: activeContracts[0].id });
      }
    } else {
      form.resetFields();
      setUploadedImages([]);
      setIsUploadingImages(false);
    }
  }, [open, activeContracts, form]);

  const contractOptions = activeContracts.map((c) => ({
    value: c.id,
    label: `${c.room?.name || 'Phòng thuê'}`,
  }));

  const resolveImageUrl = (url: string) => {
    if (!url) return url;
    if (url.startsWith('/') && env.API_BASE_URL) {
      return `${env.API_BASE_URL}${url}`;
    }
    return url;
  };

  const handleBatchUpload = async (files: File[]) => {
    const validFiles = files.filter((f) => {
      if (!f.type.startsWith('image/')) {
        message.warning(`Tệp ${f.name} không phải hình ảnh.`);
        return false;
      }
      if (f.size > 15 * 1024 * 1024) {
        message.warning(`Tệp ${f.name} vượt quá 15MB.`);
        return false;
      }
      return true;
    });
    if (validFiles.length === 0) return;

    const remaining = 5 - uploadedImages.length;
    if (remaining <= 0) {
      message.warning('Chỉ được tải tối đa 5 ảnh hiện trạng.');
      return;
    }

    const batch = validFiles.slice(0, remaining);
    try {
      setIsUploadingImages(true);
      const urls = await fileService.uploadMultipleImages(batch, 'complaints');
      if (urls.length > 0) {
        setUploadedImages((prev) => [...prev, ...urls]);
        message.success(`Đã tải lên ${urls.length} ảnh hiện trạng!`);
      } else {
        message.error('Không nhận được đường dẫn ảnh từ máy chủ.');
      }
    } catch {
      message.error('Tải ảnh hiện trạng thất bại, vui lòng thử lại.');
    } finally {
      setIsUploadingImages(false);
    }
  };

  const handleFinish = async () => {
    try {
      const values = await form.validateFields();
      await onSubmit({
        contractId: values.contractId,
        type: values.type,
        title: values.title.trim(),
        content: values.content.trim(),
        urgency: values.urgency,
        images: uploadedImages,
      });
      form.resetFields();
      setUploadedImages([]);
    } catch {
      // Form validation error is shown inline, mutation error is handled in mutation hook
    }
  };

  return (
    <Modal
      open={open}
      onCancel={onCancel}
      footer={null}
      width={800}
      title={<span className="text-base font-bold text-stay-text">Báo hỏng & Phản ánh sự cố</span>}
    >
      <Form
        form={form}
        layout="vertical"
        className="space-y-4 pt-2"
        initialValues={{
          type: 'AIR_CONDITIONER',
          urgency: 'MEDIUM',
        }}
      >
        {/* Hợp đồng / Phòng trọ phát sinh sự cố */}
        <Form.Item
          name="contractId"
          label="Phòng trọ / Hợp đồng áp dụng"
          rules={[{ required: true, message: 'Vui lòng chọn phòng trọ / hợp đồng phát sinh sự cố!' }]}
          extra={
            activeContracts.length > 1
              ? 'Bạn đang có nhiều hợp đồng thuê có hiệu lực, vui lòng chọn đúng phòng cần gửi phản ánh.'
              : undefined
          }
        >
          <Select
            placeholder={
              isContractsLoading
                ? 'Đang tải danh sách hợp đồng...'
                : activeContracts.length === 0
                  ? 'Chưa có hợp đồng thuê có hiệu lực'
                  : 'Chọn phòng trọ / hợp đồng cần báo hỏng'
            }
            loading={isContractsLoading}
            options={contractOptions}
            disabled={activeContracts.length === 0}
          />
        </Form.Item>

        {/* Section 1 */}
        <div className="space-y-3">
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <Form.Item
              name="type"
              label="Loại sự cố"
              rules={[{ required: true, message: 'Vui lòng chọn loại sự cố!' }]}
              className="mb-0"
            >
              <Select
                options={[
                  { label: 'Điều hòa & Điện lạnh', value: 'AIR_CONDITIONER' },
                  { label: 'Điện sinh hoạt (Đèn, quạt, ổ cắm)', value: 'ELECTRICITY' },
                  { label: 'Nước sinh hoạt (Vòi sen, đường ống, bình nóng lạnh)', value: 'WATER' },
                  { label: 'An ninh trật tự & Khóa cửa', value: 'SECURITY' },
                  { label: 'Cơ sở vật chất khác', value: 'OTHER' },
                ]}
              />
            </Form.Item>

            <Form.Item
              name="urgency"
              label="Mức độ khẩn cấp"
              rules={[{ required: true, message: 'Vui lòng chọn mức độ!' }]}
              className="mb-0"
            >
              <Select
                options={[
                  { label: 'Khẩn cấp (Xử lý ngay trong ngày)', value: 'URGENT' },
                  { label: 'Cao (Xử lý trong vòng 24h)', value: 'HIGH' },
                  { label: 'Bình thường (1 - 2 ngày)', value: 'MEDIUM' },
                  { label: 'Thấp (Sửa chữa định kỳ)', value: 'LOW' },
                ]}
              />
            </Form.Item>
          </div>
        </div>

        {/* Section 2 */}
        <div className="space-y-3 pt-4 border-t border-stay-border-subtle">
          <div className="space-y-3">
            <Form.Item
              name="title"
              label="Tiêu đề"
              rules={[{ required: true, message: 'Vui lòng nhập tiêu đề sự cố!' }]}
              className="mb-0"
            >
              <Input placeholder="Ví dụ: Điều hòa chảy nước và không mát..." />
            </Form.Item>

            <Form.Item
              name="content"
              label="Mô tả sự cố"
              rules={[{ required: true, message: 'Vui lòng nhập nội dung mô tả chi tiết!' }]}
              className="mb-0"
            >
              <Input.TextArea
                rows={3}
                placeholder="Mô tả hiện tượng và thời gian phát sinh..."
              />
            </Form.Item>
          </div>
        </div>

        {/* Section 3 */}
        <div className="space-y-2 pt-3 border-t border-stay-border-subtle">
          <label className="font-semibold text-stay-text text-sm block">
            Ảnh chụp hiện trạng ({uploadedImages.length}/5)
          </label>
          <input
            ref={fileInputRef}
            type="file"
            accept="image/*"
            multiple
            className="hidden"
            onChange={(e) => {
              const files = Array.from(e.target.files || []);
              e.target.value = '';
              if (files.length > 0) {
                void handleBatchUpload(files);
              }
            }}
          />
          <div className="flex flex-wrap items-center gap-2.5">
            {uploadedImages.map((url, idx) => (
              <div
                key={`${url}-${idx}`}
                className="group relative w-16 h-16 rounded-lg overflow-hidden border border-stay-border bg-stay-bg-app shrink-0"
              >
                <img
                  src={resolveImageUrl(url)}
                  alt={`Ảnh hiện trạng ${idx + 1}`}
                  className="w-full h-full object-cover"
                />
                <button
                  type="button"
                  onClick={() =>
                    setUploadedImages((prev) => prev.filter((_, i) => i !== idx))
                  }
                  className="absolute top-1 right-1 p-0.5 rounded bg-rose-600 text-white opacity-90 hover:opacity-100 cursor-pointer"
                  title="Xóa ảnh"
                >
                  <Trash2 className="w-3 h-3" />
                </button>
              </div>
            ))}
            {uploadedImages.length < 5 && (
              <button
                type="button"
                disabled={isUploadingImages}
                onClick={() => fileInputRef.current?.click()}
                title="Thêm ảnh hiện trạng"
                className="w-16 h-16 rounded-lg border border-dashed border-stay-border hover:border-stay-primary bg-stay-bg-app/60 hover:bg-stay-bg-app text-stay-text-secondary hover:text-stay-primary flex flex-col items-center justify-center gap-0.5 transition-colors cursor-pointer disabled:opacity-50 shrink-0"
              >
                {isUploadingImages ? (
                  <Loader2 className="w-4 h-4 animate-spin" />
                ) : (
                  <>
                    <Plus className="w-4 h-4" />
                    <span className="text-[11px] font-medium">Thêm</span>
                  </>
                )}
              </button>
            )}
          </div>
        </div>

        {/* Actions */}
        <div className="flex items-center justify-end gap-3 pt-3 border-t border-stay-border">
          <Button variant="outline" size="md" onClick={onCancel}>
            Hủy
          </Button>
          <Button
            variant="primary"
            size="md"
            loading={loading}
            disabled={isUploadingImages}
            onClick={handleFinish}
          >
            Gửi khiếu nại
          </Button>
        </div>
      </Form>
    </Modal>
  );
};
