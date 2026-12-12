import apiClient from './api';
import { PageResponse } from '@/shared/types/api';
import { User } from '@/shared/types/auth';
import {
  DisputeReport,
  DisputeReportStatus,
  DisputeReportType,
  PublicUserProfileResponse,
} from '@/shared/types/admin';

export interface CreateReportPayload {
  landlordId: number;
  violationType: DisputeReportType;
  description: string;
  evidenceImages?: string[];
}

export type ReportScope = 'AGAINST_ME' | 'SENT_BY_ME';

export interface MyReportFilterParams {
  scope?: ReportScope;
  keyword?: string;
  status?: DisputeReportStatus | 'ALL';
  violationType?: DisputeReportType | 'ALL';
  page?: number;
  size?: number;
}

export const reportService = {
  createReport: async (payload: CreateReportPayload): Promise<DisputeReport> => {
    const res = await apiClient.post<DisputeReport>('/api/v1/reports', payload);
    return res.data;
  },

  getMyReports: async (
    params?: MyReportFilterParams,
  ): Promise<PageResponse<DisputeReport>> => {
    const queryParams: Record<string, string | number> = {
      page: params?.page ?? 0,
      size: params?.size ?? 10,
    };
    if (params?.keyword && params.keyword.trim()) {
      queryParams.keyword = params.keyword.trim();
    }
    if (params?.status && params.status !== 'ALL') {
      queryParams.status = params.status;
    }
    if (params?.violationType && params.violationType !== 'ALL') {
      queryParams.violationType = params.violationType;
    }

    const endpoint =
      params?.scope === 'AGAINST_ME' ? '/api/v1/reports/against-me' : '/api/v1/reports/my';
    const res = await apiClient.get<PageResponse<DisputeReport>>(endpoint, {
      params: queryParams,
    });
    return res.data;
  },

  searchTargetUsers: async (
    keyword: string = '',
    page: number = 0,
    size: number = 20,
  ): Promise<PageResponse<User>> => {
    const res = await apiClient.get<PageResponse<User>>('/api/v1/reports/search-users', {
      params: { keyword: keyword.trim(), page, size },
    });
    return res.data;
  },

  getPublicUserProfile: async (userId: number | string): Promise<PublicUserProfileResponse> => {
    const res = await apiClient.get<PublicUserProfileResponse>(
      `/api/v1/public/users/${userId}/profile`,
    );
    return res.data;
  },
};
