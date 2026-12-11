/**
 * Định nghĩa kiểu dữ liệu cho Role: Quản trị viên (Admin) - 11 Use Cases (UC 47 - 57)
 */

import { Role, User } from './auth';
import { UserSummary } from './landlord';

// 1. Quản lý Người dùng hệ thống (UC 47 - 50)
export type UserAccountStatus = 'ACTIVE' | 'LOCKED';

export interface AdminUserItem extends User {
  status: UserAccountStatus;
  lockReason?: string;
  lockedAt?: string;
  roomCount?: number;
  postCount?: number;
}

export interface CreateAdminUserDto {
  username: string;
  password?: string;
  fullName: string;
  email: string;
  phone?: string;
  role: Role;
  enabled?: boolean;
}

export interface UpdateAdminUserDto {
  fullName?: string;
  email?: string;
  phone?: string;
  role?: Role;
  enabled?: boolean;
}

export interface ToggleLockUserDto {
  locked: boolean;
  reason?: string;
  duration?: 'PERMANENT' | 'TEMPORARY';
}

export interface AdminUserFilterParams {
  keyword?: string;
  role?: Role | 'ALL';
  status?: UserAccountStatus | 'ALL';
  page?: number;
  size?: number;
}

// 3. Quản lý Báo xấu chủ trọ (UC 55 - 56)
export type DisputeReportType = 'DEPOSIT_FRAUD' | 'FAKE_INFO' | 'HARASSMENT' | 'OTHER';
export type DisputeReportStatus = 'PENDING' | 'RESOLVED' | 'REJECTED';
export type ReportEnforceAction = 'DISMISS' | 'WARN_USER' | 'HIDE_ROOM' | 'BAN_USER';

export interface ReportLandlordSummary extends UserSummary {
  id: number;
  fullName: string;
  status?: UserAccountStatus | string;
  reportCount: number;
}

export interface ReportRoomInfo {
  id?: number | null;
  name?: string | null;
  isPublic?: boolean | null;
  buildingName?: string | null;
  listedPrice?: number | null;
  standardDeposit?: number | null;
  addressDetail?: string | null;
}

export interface DisputeReport {
  id: number;
  code: string;
  reporter?: UserSummary | null;
  landlord?: ReportLandlordSummary | null;
  room?: ReportRoomInfo | null;
  violationType: DisputeReportType;
  description: string;
  evidenceImages: string[];
  status: DisputeReportStatus;
  adminAction?: ReportEnforceAction | null;
  conclusionNote?: string | null;
  handledByName?: string | null;
  handledAt?: string | null;
  createdAt: string;
}

export interface AdminReportFilterParams {
  status?: DisputeReportStatus | 'ALL';
  violationType?: DisputeReportType | 'ALL';
  keyword?: string;
  page?: number;
  size?: number;
}

export interface EnforceReportDto {
  action: ReportEnforceAction;
  conclusionNote: string;
}

// 4. Dashboard Phân tích sàn toàn hệ thống (UC 57)
export interface TopAreaDemand {
  district: string;
  city: string;
  postCount: number;
  percentage: number;
}

export interface AdminAnalyticsData {
  totalUsers: number;
  newUsersThisMonth: number;
  totalLandlords: number;
  totalTenants: number;
  totalBuildings: number;
  newBuildingsThisMonth: number;
  totalRoommatePosts: number;
  newPostsThisMonth: number;
  successfulMatchRate: number; // 76.4%
  successfulGroupsCount: number;
  topAreas: TopAreaDemand[];
  monthlyGrowthTrend: {
    month: string;
    users: number;
    posts: number;
    successfulMatches: number;
  }[];
}

export interface PublicUserProfileResponse {
  user: User;
  warningHistory: DisputeReport[];
}
