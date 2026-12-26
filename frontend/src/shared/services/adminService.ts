import apiClient from './api';
import { PageResponse } from '@/shared/types/api';
import {
  AdminUserItem,
  CreateAdminUserDto,
  UpdateAdminUserDto,
  ToggleLockUserDto,
  AdminUserFilterParams,
  AdminReportFilterParams,
  AdminDisputeReport,
  EnforceReportDto,
  AdminAnalyticsData,
} from '@/shared/types/admin';

export const adminService = {
  // 1. Quản lý người dùng (UC 47 - 50)
  getUsers: async (params?: AdminUserFilterParams): Promise<PageResponse<AdminUserItem>> => {
    const res = await apiClient.get<PageResponse<AdminUserItem>>('/api/admin/users', { params });
    return res.data;
  },

  getUserById: async (id: string | number): Promise<AdminUserItem> => {
    const res = await apiClient.get<AdminUserItem>(`/api/admin/users/${id}`);
    return res.data;
  },

  createUser: async (dto: CreateAdminUserDto): Promise<AdminUserItem> => {
    const res = await apiClient.post<AdminUserItem>('/api/admin/users', dto);
    return res.data;
  },

  updateUser: async (id: string | number, dto: UpdateAdminUserDto): Promise<AdminUserItem> => {
    const res = await apiClient.put<AdminUserItem>(`/api/admin/users/${id}`, dto);
    return res.data;
  },

  toggleLockUser: async (id: string | number, dto: ToggleLockUserDto): Promise<AdminUserItem> => {
    const res = await apiClient.post<AdminUserItem>(`/api/admin/users/${id}/toggle-lock`, dto);
    return res.data;
  },

  // 2. Báo xấu chủ trọ (UC 55 - 56)
  getDisputeReports: async (params?: AdminReportFilterParams): Promise<PageResponse<AdminDisputeReport>> => {
    const cleanParams: Record<string, any> = {
      page: params?.page ?? 0,
      size: params?.size ?? 10,
    };
    if (params?.status && params.status !== 'ALL') {
      cleanParams.status = params.status;
    }
    if (params?.violationType && params.violationType !== 'ALL') {
      cleanParams.violationType = params.violationType;
    }
    if (params?.keyword?.trim()) {
      cleanParams.keyword = params.keyword.trim();
    }
    const res = await apiClient.get<PageResponse<AdminDisputeReport>>('/api/admin/reports', { params: cleanParams });
    return res.data;
  },

  getReportById: async (id: number | string): Promise<AdminDisputeReport> => {
    const res = await apiClient.get<AdminDisputeReport>(`/api/admin/reports/${id}`);
    return res.data;
  },

  enforceReportAction: async (id: number | string, dto: EnforceReportDto): Promise<AdminDisputeReport> => {
    const res = await apiClient.post<AdminDisputeReport>(`/api/admin/reports/${id}/enforce`, dto);
    return res.data;
  },

  // 4. Dashboard thống kê sàn (UC 57)
  getAnalytics: async (): Promise<AdminAnalyticsData> => {
    const res = await apiClient.get<AdminAnalyticsData>('/api/admin/analytics');
    return res.data;
  },
};
