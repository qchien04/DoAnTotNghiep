import { RoommateApplication, RoommatePost } from '@/shared/types/tenant';

export interface RoommateGroupMemberItem {
  id: string | number;
  userId?: string | number;
  name: string;
  avatar?: string;
  phone?: string;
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
      phone: post.author.phone,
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
      phone: app.applicant?.phone,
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
