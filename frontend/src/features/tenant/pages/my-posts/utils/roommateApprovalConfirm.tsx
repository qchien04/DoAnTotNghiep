import { Modal } from 'antd';
import { RoommateApplication, RoommatePost } from '@/shared/types/tenant';
import { getApplicantCompatibilityWarnings } from './roommateGroupUtils';

/**
 * Nếu ứng viên có tiêu chí chưa phù hợp (nam/nữ, hút thuốc, thú cưng),
 * hiển thị cảnh báo xác nhận trước khi gọi API duyệt vào nhóm.
 */
export const confirmApplicantApproval = (
  post: RoommatePost | null | undefined,
  applicant: RoommateApplication,
  onConfirmApprove: () => Promise<void> | void
): void => {
  const warnings = getApplicantCompatibilityWarnings(post, applicant);

  if (warnings.length === 0) {
    void onConfirmApprove();
    return;
  }

  Modal.confirm({
    title: 'Cảnh báo tiêu chí chưa phù hợp',
    width: 480,
    content: (
      <div className="space-y-2.5 pt-1 text-sm text-stay-text-secondary">
        <p className="m-0">
          Ứng viên <span className="font-semibold text-stay-text">{applicant.applicant?.fullName || 'này'}</span> chưa đáp ứng các tiêu chí của bài đăng:
        </p>
        <ul className="list-disc pl-5 space-y-1 text-amber-700 dark:text-amber-400 m-0">
          {warnings.map((warning) => (
            <li key={warning}>{warning}</li>
          ))}
        </ul>
        <p className="m-0 font-medium text-stay-text">
          Bạn vẫn muốn cho ứng viên này vào nhóm chứ?
        </p>
      </div>
    ),
    okText: 'Vẫn cho vào nhóm',
    cancelText: 'Hủy',
    okButtonProps: { className: 'bg-stay-primary! text-white!' },
    onOk: () => onConfirmApprove(),
  });
};
