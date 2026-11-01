import React from 'react';
import { Modal, Button } from '@/shared/components';
import { Check } from 'lucide-react';
import { RoommateApplication } from '@/shared/types/tenant';

interface ReviewApplicantModalProps {
  open: boolean;
  onCancel: () => void;
  applicant: RoommateApplication | null;
  onApprove: () => void;
  onOpenReject: () => void;
}

export const ReviewApplicantModal: React.FC<ReviewApplicantModalProps> = ({
  open,
  onCancel,
  applicant,
  onApprove,
  onOpenReject,
}) => {
  if (!applicant) return null;

  return (
    <Modal
      open={open}
      onCancel={onCancel}
      footer={null}
      width={840}
      title={
        <span className="text-base font-semibold text-stay-text">
          Hồ sơ ứng viên • {applicant.applicantName || `#${applicant.id}`}
        </span>
      }
    >
      <div className="space-y-4 pt-2">
        {/* Applicant Summary */}
        <div className="p-4 rounded-xl bg-stay-bg-app border border-stay-border space-y-3">
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2">
            <div>
              <span className="font-bold text-stay-text text-base block">
                {applicant.applicantName} {applicant.birthYear ? `(${applicant.birthYear})` : ''}
              </span>
              <span className="text-stay-text-secondary text-sm">
                {applicant.hometown && `Quê quán: ${applicant.hometown} • `}
                {applicant.occupationOrSchool || 'Sinh viên / Người đi làm'}
              </span>
            </div>
            {applicant.phone && (
              <div className="text-left sm:text-right">
                <span className="text-xs text-stay-text-muted block">Số điện thoại liên hệ:</span>
                <span className="text-sm font-semibold text-stay-primary">
                  {applicant.phone}
                </span>
              </div>
            )}
          </div>

          {applicant.introMessage && (
            <div className="pt-2 border-t border-stay-border">
              <span className="text-xs text-stay-text-muted block mb-1 font-medium">Lời giới thiệu của ứng viên:</span>
              <div className="p-3 rounded-lg bg-stay-card-bg border border-stay-border text-stay-text text-sm leading-relaxed">
                "{applicant.introMessage}"
              </div>
            </div>
          )}
        </div>

        {/* Actions */}
        <div className="flex items-center justify-between pt-3 border-t border-stay-border">
          <Button
            variant="outline"
            size="md"
            className="text-red-600 hover:bg-red-50 border-red-200"
            onClick={onOpenReject}
          >
            Từ chối ứng viên
          </Button>

          <div className="flex items-center gap-2">
            <Button variant="outline" size="md" onClick={onCancel}>
              Đóng
            </Button>
            <Button
              variant="primary"
              size="md"
              icon={<Check className="w-4 h-4" />}
              onClick={onApprove}
            >
              Đồng ý cho vào nhóm
            </Button>
          </div>
        </div>
      </div>
    </Modal>
  );
};
