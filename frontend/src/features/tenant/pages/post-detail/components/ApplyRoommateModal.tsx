import React, { useState, useEffect } from 'react';
import { Modal, Button, Input } from '@/shared/components';
import { useAuthStore } from '@/stores/useAuthStore';
import { UserCheck } from 'lucide-react';

interface ApplyRoommateModalProps {
  open: boolean;
  onCancel: () => void;
  onSubmit: (data: {
    introMessage: string;
    gender?: string;
  }) => Promise<void>;
  loading?: boolean;
}

export const ApplyRoommateModal: React.FC<ApplyRoommateModalProps> = ({
  open,
  onCancel,
  onSubmit,
  loading,
}) => {
  const { user } = useAuthStore();

  const [fullName, setFullName] = useState('');
  const [phone, setPhone] = useState('');
  const [introMessage, setIntroMessage] = useState('');

  useEffect(() => {
    if (open) {
      setFullName(user?.fullName || '');
      setPhone(user?.phone || '');
      setIntroMessage(
        'Chào bạn, mình xem thông tin bài đăng thấy rất phù hợp. Rất mong muốn được trao đổi thêm để vào ở cùng phòng!'
      );
    }
  }, [open, user]);

  const handleConfirm = async () => {
    await onSubmit({
      introMessage,
      gender: user?.gender || 'MALE',
    });
  };

  return (
    <Modal
      open={open}
      onCancel={onCancel}
      footer={null}
      width={600}
      title={
        <div className="flex items-center gap-2">
          <UserCheck className="w-5 h-5 text-stay-primary" />
          <span className="text-base font-bold text-stay-text">
            Ứng Tuyển Vào Nhóm Ở Ghép
          </span>
        </div>
      }
    >
      <div className="space-y-4 pt-2">
        {/* Thông tin ứng viên */}
        <div className="space-y-3">
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <span className="text-stay-text-secondary font-medium block mb-1 text-xs">Họ và tên:</span>
              <Input
                value={fullName}
                onChange={(e) => setFullName(e.target.value)}
                placeholder="Nhập họ và tên"
                disabled
              />
            </div>
            <div>
              <span className="text-stay-text-secondary font-medium block mb-1 text-xs">Số điện thoại:</span>
              <Input
                value={phone}
                onChange={(e) => setPhone(e.target.value)}
                placeholder="Nhập số điện thoại"
                disabled
              />
            </div>
          </div>

          <div>
            <span className="text-stay-text-secondary font-medium block mb-1 text-xs">
              Lời nhắn gửi chủ bài đăng <span className="text-rose-500">*</span>
            </span>
            <Input.TextArea
              rows={4}
              value={introMessage}
              onChange={(e) => setIntroMessage(e.target.value)}
              placeholder="Chia sẻ lý do bạn muốn ở ghép, giờ giấc làm việc/học tập..."
            />
          </div>
        </div>

        {/* Footer Actions */}
        <div className="flex items-center justify-end gap-3 pt-3 border-t border-stay-border">
          <Button variant="outline" size="md" onClick={onCancel}>
            Hủy bỏ
          </Button>
          <Button
            variant="primary"
            size="md"
            loading={loading}
            onClick={handleConfirm}
          >
            Gửi đơn ứng tuyển
          </Button>
        </div>
      </div>
    </Modal>
  );
};
