import apiClient from '@/shared/services/api';
import { PageResponse } from '@/shared/types/api';
import { Room } from '@/shared/types/landlord';

export interface PublicLandlord {
  id: number;
  fullName: string;
  avatarUrl?: string;
  phone?: string;
  bio?: string;
  verified: boolean;
  verifiedAt?: string;
  hasBadWarning?: boolean;
  warningCount?: number;
  warningNote?: string | null;
  joinedAt?: string;
  buildingCount: number;
  availableRoomsCount: number;
  areas?: string[];
  rooms?: Room[];
}

export interface SearchLandlordsParams {
  keyword?: string;
  verifiedOnly?: boolean;
  page?: number;
  size?: number;
}

export const publicLandlordService = {
  searchLandlords: async (
    params: SearchLandlordsParams = {},
  ): Promise<PageResponse<PublicLandlord>> => {
    const queryParams: Record<string, string | number | boolean> = {
      page: params.page ?? 0,
      size: params.size ?? 12,
    };
    if (params.keyword && params.keyword.trim()) {
      queryParams.keyword = params.keyword.trim();
    }
    if (params.verifiedOnly) {
      queryParams.verifiedOnly = true;
    }

    const res = await apiClient.get<PageResponse<PublicLandlord>>('/api/v1/public/landlords', {
      params: queryParams,
    });
    return res.data;
  },

  getLandlordProfile: async (id: number | string): Promise<PublicLandlord> => {
    const res = await apiClient.get<PublicLandlord>(`/api/v1/public/landlords/${id}`);
    return res.data;
  },
};
