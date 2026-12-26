import React from 'react';
import { Modal, Button } from '@/shared/components';
import { Check, AlertTriangle } from 'lucide-react';
import { RoommateApplication, RoommatePost } from '@/shared/types/tenant';
import { Tooltip } from 'antd';
import { getApplicantCompatibilityWarnings } from '../utils/roommateGroupUtils';

interface ReviewApplicantModalProps {
  open: boolean;
  onCancel: () => void;
  applicant: RoommateApplication | null;
  post?: RoommatePost | null;
  onApprove: () => void;
  onOpenReject: () => void;
}

export const ReviewApplicantModal: React.FC<ReviewApplicantModalProps> = ({
  open,
  onCancel,
  applicant,
  post,
  onApprove,
  onOpenReject,
}) => {
  if (!applicant) return null;

  const isGroupFull = Boolean(post && post.currentRoommates >= post.neededRoommates + 1);
  const compatibilityWarnings = getApplicantCompatibilityWarnings(post, applicant);

  return (
    <Modal
      open={open}
      onCancel={onCancel}
      footer={null}
      width={840}
      title={
        <span className="text-base font-semibold text-stay-text">
          Hồ sơ ứng viên • {applicant.applicant?.fullName || applicant.id}
        </span>
      }
    >
      <div className="space-y-4 pt-2">
        {/* Warning if group is already full */}
        {isGroupFull && (
          <div className="p-2.5 rounded-xl bg-amber-500/10 border border-amber-500/30 text-amber-800 dark:text-amber-400 text-xs flex items-center gap-2">
            <AlertTriangle className="w-4 h-4 text-amber-600 dark:text-amber-400 shrink-0" />
            <p className="font-medium">
              Nhóm đã đủ {post?.currentRoommates}/{((post?.neededRoommates || 1) + 1)} người. Cần mời bớt thành viên trước khi duyệt thêm.
            </p>
          </div>
        )}

        {/* Warning if gender / smoking / pet criteria mismatch */}
        {compatibilityWarnings.length > 0 && (
          <div className="p-3 rounded-xl bg-amber-500/10 border border-amber-500/30 text-amber-800 dark:text-amber-400 text-xs space-y-1">
            <div className="flex items-center gap-2 font-semibold">
              <AlertTriangle className="w-4 h-4 text-amber-600 dark:text-amber-400 shrink-0" />
              <span>Cảnh báo tiêu chí chưa phù hợp:</span>
            </div>
            <ul className="list-disc pl-6 space-y-0.5 m-0">
              {compatibilityWarnings.map((warning) => (
                <li key={warning}>{warning}</li>
              ))}
            </ul>
          </div>
        )}

        {/* Applicant Summary */}
        <div className="p-4 rounded-xl bg-stay-bg-app border border-stay-border space-y-3">
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
            <div className="flex items-center gap-3">
              <div className="w-12 h-12 rounded-full overflow-hidden bg-stay-primary-subtle flex items-center justify-center shrink-0 border border-stay-border">
                {applicant.applicant?.avatarUrl ? (
                  <img src={applicant.applicant.avatarUrl} alt={applicant.applicant?.fullName} className="w-full h-full object-cover" />
                ) : (
                  <span className="text-stay-primary font-bold text-lg">
                    {applicant.applicant?.fullName ? applicant.applicant.fullName.charAt(0).toUpperCase() : 'U'}
                  </span>
                )}
              </div>
              <div>
                <span className="font-bold text-stay-text text-base block">
                  {applicant.applicant?.fullName}
                </span>
                <div className="flex items-center gap-2 mt-1 flex-wrap">
                  {applicant.gender && (
                    <span className="text-xs px-2 py-0.5 rounded-full bg-stay-card-bg border border-stay-border text-stay-text-secondary">
                      {applicant.gender === 'MALE' ? 'Nam' : applicant.gender === 'FEMALE' ? 'Nữ' : 'Khác'}
                    </span>
                  )}
                  {applicant.isSmoking !== undefined && (
                    <span className={`text-xs px-2 py-0.5 rounded-full border ${
                      applicant.isSmoking
                        ? 'bg-amber-500/10 border-amber-500/20 text-amber-700 dark:text-amber-400'
                        : 'bg-emerald-500/10 border-emerald-500/20 text-emerald-700 dark:text-emerald-400'
                    }`}>
                      {applicant.isSmoking ? 'Hút thuốc' : 'K.hút thuốc'}
                    </span>
                  )}
                  {applicant.isPet !== undefined && (
                    <span className={`text-xs px-2 py-0.5 rounded-full border ${
                      applicant.isPet
                        ? 'bg-blue-500/10 border-blue-500/20 text-blue-700 dark:text-blue-400'
                        : 'bg-stay-card-bg border-stay-border text-stay-text-secondary'
                    }`}>
                      {applicant.isPet ? 'Nuôi pet' : 'K.nuôi pet'}
                    </span>
                  )}
                </div>
              </div>
            </div>
          </div>

          {applicant.introMessage && (
            <div className="pt-2 border-t border-stay-border">
              <span className="text-xs text-stay-text-muted block mb-1 font-medium">Lời giới thiệu:</span>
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
            Từ chối
          </Button>

          <div className="flex items-center gap-2">
            <Button variant="outline" size="md" onClick={onCancel}>
              Đóng
            </Button>
            {isGroupFull ? (
              <Tooltip title="Nhóm đã đủ người. Cần kick bớt 1 thành viên ra trước khi duyệt đơn mới.">
                <span>
                  <Button
                    variant="primary"
                    size="md"
                    disabled
                    icon={<Check className="w-4 h-4" />}
                  >
                    Đồng ý cho vào nhóm (Đã đủ người)
                  </Button>
                </span>
              </Tooltip>
            ) : (
              <Button
                variant="primary"
                size="md"
                icon={<Check className="w-4 h-4" />}
                onClick={onApprove}
              >
                Đồng ý cho vào nhóm
              </Button>
            )}
          </div>
        </div>
      </div>
    </Modal>
  );
};
