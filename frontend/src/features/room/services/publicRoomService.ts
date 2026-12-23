import apiClient from '@/shared/services/api';
import { PageResponse } from '@/shared/types/api';
import { Room } from '@/shared/types/landlord';

export interface GeoZone {
  latitude: number;
  longitude: number;
  radiusInMeters: number;
}

export interface PublicRoomSearchRequest {
  landlordId?: number | string;
  keyword?: string;
  district?: string;
  provinceId?: number;
  wardId?: number;
  minPrice?: number;
  maxPrice?: number;
  minArea?: number;
  maxArea?: number;
  amenities?: string[];
  zones?: GeoZone[];
  page?: number;
  size?: number;
  sortBy?: string;
  sortDirection?: 'asc' | 'desc';
}

export const publicRoomService = {
  searchRooms: async (req: PublicRoomSearchRequest): Promise<PageResponse<Room>> => {
    const res = await apiClient.post<PageResponse<Room>>('/api/v1/public/rooms/search', req);
    return res.data;
  },

  getRoomDetail: async (id: number | string): Promise<Room> => {
    const res = await apiClient.get<Room>(`/api/v1/public/rooms/${id}`);
    return res.data;
  },
};
