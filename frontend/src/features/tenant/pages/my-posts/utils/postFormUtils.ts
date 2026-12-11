import { SearchAreaValue } from '@/shared/components';
import { getProvinceName, getWardName } from '@/shared/constants/vietnamLocations';

export type PostSource = 'MY_ROOM' | 'PLATFORM_ROOM' | 'UNLISTED_ROOM' | 'NO_ROOM';

export const DEFAULT_COORDS: SearchAreaValue = {
  latitude: 21.0285,
  longitude: 105.8048,
  radiusKm: 3,
};

export const GENDER_OPTIONS = [
  { value: 'ANY', label: 'Tất cả' },
  { value: 'MALE_ONLY', label: 'Nam' },
  { value: 'FEMALE_ONLY', label: 'Nữ' },
];

export const SMOKING_OPTIONS = [
  { value: 'YES', label: 'Không hút thuốc' },
  { value: 'NO', label: 'Chấp nhận hút' },
];

export const PET_OPTIONS = [
  { value: 'NO', label: 'Không thú cưng' },
  { value: 'YES', label: 'Cho phép thú cưng' },
];

export const formatMoney = (v: number) => `${Math.round(v).toLocaleString('vi-VN')} đ`;

export const getPriceSourceLabel = (postSource: PostSource): string => {
  switch (postSource) {
    case 'MY_ROOM':
      return 'Theo hợp đồng đang thuê';
    case 'PLATFORM_ROOM':
      return 'Theo giá niêm yết trên sàn';
    case 'UNLISTED_ROOM':
      return 'Tiền thuê thực tế/tháng';
    default:
      return 'Ngân sách dự kiến/tháng';
  }
};

export const extractLocationFromRoom = (room: {
  fullAddress?: string;
  address?: string;
  addressDetail?: string;
  provinceId?: number;
  wardId?: number;
}) => {
  let city = room.provinceId ? getProvinceName(room.provinceId) : '';
  let district = room.wardId ? getWardName(room.wardId) : '';

  const rawAddress = room.fullAddress || room.addressDetail || room.address || '';
  if (rawAddress) {
    const parts = rawAddress
      .split(',')
      .map((p) => p.trim())
      .filter(Boolean);
    if (!city && parts.length >= 1) city = parts[parts.length - 1];
    if (!district && parts.length >= 2) district = parts[parts.length - 2];
  }

  return {
    city: city || 'Thành phố Hà Nội',
    district: district || '',
  };
};
