import apiClient from '@/shared/services/api';
import { RoommatePost } from '@/shared/types/tenant';

export interface PublicTenant {
  id: number;
  fullName: string;
  avatarUrl?: string;
  gender?: 'MALE' | 'FEMALE' | 'OTHER';
  genderPreference?: 'ANY' | 'MALE_ONLY' | 'FEMALE_ONLY';
  smokes?: boolean;
  hasPet?: boolean;
  bio?: string;
  joinedAt?: string;
  openPostsCount: number;
  posts?: RoommatePost[];
}

export const publicTenantService = {
  getTenantProfile: async (id: number | string): Promise<PublicTenant> => {
    const res = await apiClient.get<PublicTenant>(`/api/v1/public/tenants/${id}`);
    return res.data;
  },
};
