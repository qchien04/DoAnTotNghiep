import apiClient from './api';
import { Amenity } from '@/shared/types/amenity';

export const amenityService = {
  // Public - Lấy toàn bộ danh mục 16 tiện ích chuẩn hóa
  getAllPublicAmenities: async (): Promise<Amenity[]> => {
    const res = await apiClient.get<Amenity[]>('/api/v1/public/amenities');
    return res.data;
  },
};
