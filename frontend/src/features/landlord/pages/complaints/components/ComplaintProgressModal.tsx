import React, { useEffect } from 'react';
import { Image } from 'antd';
import { Modal, Form, Radio, Input } from '@/shared/components';
import { Complaint, UpdateComplaintProgressDto } from '@/shared/types/landlord';
import { env } from '@/configs/env';

const parseComplaintImages = (raw?: string | string[]): string[] => {
  if (!raw) return [];
  const items = Array.isArray(raw)
    ? raw
    : raw
        .split(',')
        .map((s) => s.trim())
        .filter(Boolean);
  return items.map((u) => (u.startsWith('/') && env.API_BASE_URL ? `${env.API_BASE_URL}${u}` : u));
};

interface ComplaintProgressModalProps {
  open: boolean;
  complaint: Complaint | null;
  confirmLoading: boolean;
  onCancel: () => void;
  onSubmit: (complaintId: string | number, dto: UpdateComplaintProgressDto) => Promise<void>;
}

export const ComplaintProgressModal: React.FC<ComplaintProgressModalProps> = ({
  open,
  complaint,
  confirmLoading,
  onCancel,
  onSubmit,
}) => {
  const [form] = Form.useForm();

  useEffect(() => {
    if (open && complaint) {
      form.resetFields();
      form.setFieldsValue({
        status: complaint.status === 'PENDING' ? 'PROCESSING' : complaint.status,
        resolutionNote: complaint.resolutionNote || 'Chủ nhà đã hẹn thợ kiểm tra và khắc phục.',
      });
    }
  }, [open, complaint]);

  const handleFinish = async () => {
    if (!complaint) return;
    try {
      const values = await form.validateFields();
      await onSubmit(complaint.id, values as UpdateComplaintProgressDto);
    } catch {
      // Form validation error is shown inline, mutation error is handled in mutation hook
    }
  };

  return (
    <Modal
      title="Phản hồi khiếu nại"
      open={open}
      onOk={handleFinish}
      onCancel={onCancel}
      confirmLoading={confirmLoading}
      okText="Lưu & báo khách"
      cancelText="Hủy"
      width={700}
    >
      <Form form={form} layout="vertical" className="mt-4 space-y-4">
        <div className="space-y-1.5 pb-1 text-stay-text text-sm">
          <p>
            Khiếu nại: <strong className="text-stay-primary">#{complaint?.id}</strong> | Phòng:{' '}
            <strong className="text-stay-text">{complaint?.room?.name || '—'}</strong>
          </p>
          <p className="text-stay-text-secondary">
            Nội dung phản ánh:{' '}
            <strong className="text-stay-text">{complaint?.title}</strong> - {complaint?.content || ''}
          </p>
          {(() => {
            const images = parseComplaintImages(complaint?.images);
            if (images.length === 0) return null;
            return (
              <div className="pt-2">
                <span className="text-xs font-medium text-stay-text-secondary block mb-1.5">
                  Ảnh hiện trạng đính kèm ({images.length}):
                </span>
                <Image.PreviewGroup>
                  <div className="flex flex-wrap gap-2">
                    {images.map((src, idx) => (
                      <Image
                        key={`${src}-${idx}`}
                        src={src}
                        width={80}
                        height={80}
                        className="rounded-lg object-cover border border-stay-border"
                      />
                    ))}
                  </div>
                </Image.PreviewGroup>
              </div>
            );
          })()}
        </div>

        <div className="pt-3 border-t border-stay-border-subtle">
          <Form.Item
            label={<span className="text-stay-text font-medium">Trạng thái xử lý</span>}
            name="status"
            rules={[{ required: true, message: 'Chọn trạng thái' }]}
          >
            <Radio.Group className="flex flex-wrap gap-3">
              <Radio value="PROCESSING">Đang xử lý</Radio>
              <Radio value="RESOLVED">Đã giải quyết</Radio>
              <Radio value="REJECTED">Từ chối</Radio>
            </Radio.Group>
          </Form.Item>

          <Form.Item
            label={<span className="text-stay-text font-medium ">Nội dung phản hồi</span>}
            name="resolutionNote"
            rules={[{ required: true, message: 'Nhập nội dung phản hồi ' }]}
          >
            <Input.TextArea
              rows={4}
              placeholder="Ví dụ: Đã liên hệ thợ điện nước, sẽ qua phòng lúc 14h chiều nay..."
              className="rounded-lg p-3"
            />
          </Form.Item>
        </div>
      </Form>
    </Modal>
  );
};
