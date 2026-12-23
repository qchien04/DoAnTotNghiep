import React from 'react';
import { Image } from 'antd';
import { Modal, Button, StatusBadge } from '@/shared/components';
import { Complaint } from '@/shared/types/landlord';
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

interface ComplaintDetailModalProps {
  open: boolean;
  onCancel: () => void;
  complaint: Complaint | null;
}

export const ComplaintDetailModal: React.FC<ComplaintDetailModalProps> = ({
  open,
  onCancel,
  complaint,
}) => {
  if (!complaint) return null;

  return (
    <Modal
      open={open}
      onCancel={onCancel}
      footer={
        <div className="flex items-center justify-end pt-1">
          <Button
            variant="outline"
            size="md"
            onClick={onCancel}
            className="h-9 px-4 rounded-lg border border-stay-border text-stay-text hover:bg-stay-bg-app bg-stay-card-bg font-medium text-[14px]"
          >
            Đóng
          </Button>
        </div>
      }
      width={720}
      title={`Chi tiết khiếu nại: #${complaint.id}`}
      centered
      destroyOnClose
    >
      <div className="space-y-4 pt-2 text-sm">
        {/* Tiêu đề & Ngày gửi & Trạng thái */}
        <div className="space-y-2">
          {(complaint.room || complaint.contractId) && (
            <div className="flex items-center gap-2 text-sm text-stay-text-secondary bg-stay-bg-app px-3 py-1.5 rounded-lg border border-stay-border-subtle">
              <span className="font-medium text-stay-text">
                {complaint.room?.name || 'Phòng thuê'}
              </span>
              {complaint.room?.buildingName && (
                <span>• {complaint.room.buildingName}</span>
              )}
              {complaint.contractId && (
                <span className="text-stay-text-muted">
                  (Hợp đồng: HD{complaint.contractId})
                </span>
              )}
            </div>
          )}
          <div className="flex items-center justify-between gap-3 flex-wrap">
            <span className="font-semibold text-stay-text text-base">
              {complaint.title}
            </span>
            <div className="flex items-center gap-2.5">
              <span className="text-stay-text-secondary text-sm">
                {complaint.createdAt ? new Date(complaint.createdAt).toLocaleDateString('vi-VN') : '—'}
              </span>
              <StatusBadge status={complaint.status} />
            </div>
          </div>
          <p className="text-stay-text whitespace-pre-line leading-relaxed text-sm">
            {complaint.content}
          </p>
        </div>

        {(() => {
          const images = parseComplaintImages(complaint.images);
          if (images.length === 0) return null;
          return (
            <div className="space-y-2 pt-3 border-t border-stay-border-subtle">
              <span className="text-sm font-semibold text-stay-text block">
                Ảnh chụp hiện trạng ({images.length})
              </span>
              <Image.PreviewGroup>
                <div className="flex flex-wrap gap-2.5">
                  {images.map((src, idx) => (
                    <Image
                      key={`${src}-${idx}`}
                      src={src}
                      width={96}
                      height={96}
                      className="rounded-lg object-cover border border-stay-border"
                    />
                  ))}
                </div>
              </Image.PreviewGroup>
            </div>
          );
        })()}

        {/* Phản hồi từ chủ nhà */}
        <div className="space-y-1.5 pt-3.5 border-t border-stay-border-subtle">
          <span className="text-sm font-semibold text-stay-text block">
            Phản hồi & Tiến độ từ chủ trọ:
          </span>
          <div className="text-stay-text whitespace-pre-line leading-relaxed text-sm">
            {complaint.resolutionNote || 'Chủ trọ đã tiếp nhận sự cố và đang hẹn thợ kỹ thuật qua kiểm tra trực tiếp.'}
          </div>
        </div>
      </div>
    </Modal>
  );
};
