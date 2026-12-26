import { RoommateApplication, RoommatePost } from '@/shared/types/tenant';
import { getGenderLabel } from '@/shared/utils';

export interface RoommateGroupMemberItem {
  id: string | number;
  userId?: string | number;
  name: string;
  avatar?: string;
  isAuthor: boolean;
  gender?: string;
  joinedAt?: string;
  hasBadWarning?: boolean;
  warningCount?: number;
  warningNote?: string | null;
  rawApplication?: RoommateApplication;
}

export const splitApplications = (applications: RoommateApplication[] = []) => ({
  pendingApplications: applications.filter((app) => app.status === 'PENDING'),
  approvedMembers: applications.filter((app) => app.status === 'APPROVED'),
});

export const buildGroupMembers = (
  post: RoommatePost | null,
  approvedMembers: RoommateApplication[]
): RoommateGroupMemberItem[] => {
  if (!post) return [];

  const list: RoommateGroupMemberItem[] = [];

  if (post.author) {
    list.push({
      id: `author-${post.author.id}`,
      userId: post.author.id,
      name: post.author.fullName || 'Trưởng nhóm',
      avatar: post.author.avatarUrl,
      isAuthor: true,
      gender:
        post.genderPreference === 'MALE_ONLY'
          ? 'MALE'
          : post.genderPreference === 'FEMALE_ONLY'
            ? 'FEMALE'
            : undefined,
      joinedAt: post.createdAt,
      hasBadWarning: post.author.hasBadWarning,
      warningCount: post.author.warningCount,
      warningNote: post.author.warningNote,
    });
  }

  approvedMembers.forEach((app) => {
    list.push({
      id: app.id,
      userId: app.applicant?.id,
      name: app.applicant?.fullName || 'Thành viên',
      avatar: app.applicant?.avatarUrl,
      isAuthor: false,
      gender: app.gender,
      joinedAt: app.createdAt,
      hasBadWarning: app.applicant?.hasBadWarning,
      warningCount: app.applicant?.warningCount,
      warningNote: app.applicant?.warningNote,
      rawApplication: app,
    });
  });

  return list;
};

/**
 * Kiểm tra độ phù hợp giữa tiêu chí bài đăng (nam/nữ, hút thuốc, thú cưng) với hồ sơ ứng viên.
 */
export const getApplicantCompatibilityWarnings = (
  post?: RoommatePost | null,
  applicant?: RoommateApplication | null
): string[] => {
  if (!post || !applicant) return [];

  const warnings: string[] = [];
  const genderLabel = applicant.gender ? getGenderLabel(applicant.gender) : 'Chưa cập nhật';

  if (post.genderPreference === 'MALE_ONLY' && applicant.gender !== 'MALE') {
    warnings.push(`Bài đăng ưu tiên Nam, nhưng giới tính ứng viên là ${genderLabel}`);
  } else if (post.genderPreference === 'FEMALE_ONLY' && applicant.gender !== 'FEMALE') {
    warnings.push(`Bài đăng ưu tiên Nữ, nhưng giới tính ứng viên là ${genderLabel}`);
  }

  if (post.isNoSmoking === true && applicant.isSmoking === true) {
    warnings.push('Bài đăng yêu cầu không hút thuốc, nhưng ứng viên có hút thuốc');
  }

  if (post.isPetFriendly === false && applicant.isPet === true) {
    warnings.push('Bài đăng không cho phép nuôi thú cưng, nhưng ứng viên có nuôi thú cưng');
  }

  return warnings;
};
