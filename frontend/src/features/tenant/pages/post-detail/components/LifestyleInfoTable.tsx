import React from 'react';
import { RoommatePost } from '@/shared/types/tenant';

interface LifestyleInfoTableProps {
  post: RoommatePost;
}

export const LifestyleInfoTable: React.FC<LifestyleInfoTableProps> = ({ post }) => {
  const genderText =
    post.genderPreference === 'MALE_ONLY'
      ? 'Nam'
      : post.genderPreference === 'FEMALE_ONLY'
      ? 'Nữ'
      : 'Nam hoặc Nữ';

  const smokingText = post.isNoSmoking ? 'Không hút thuốc' : 'Có thể hút thuốc';
  const petText = post.isPetFriendly ? 'Cho phép nuôi thú cưng' : 'Không nuôi thú cưng';

  return (
    <div className="space-y-1.5">
      <h3 className="text-sm font-bold text-stay-text m-0">Thói quen sinh hoạt</h3>
      <div className="text-sm text-stay-text-secondary space-y-1">
        <p className="m-0">• Giới tính: <strong className="text-stay-text font-medium">{genderText}</strong></p>
        <p className="m-0">• Hút thuốc: <strong className="text-stay-text font-medium">{smokingText}</strong></p>
        <p className="m-0">• Thú cưng: <strong className="text-stay-text font-medium">{petText}</strong></p>
      </div>
    </div>
  );
};

