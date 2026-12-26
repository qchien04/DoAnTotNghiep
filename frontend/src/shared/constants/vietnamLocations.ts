/**
 * Danh mục Địa chính 2 cấp (Tỉnh / Thành phố và Phường / Xã) của Việt Nam
 * Cập nhật sau sáp nhập theo các Nghị quyết mới nhất của Quốc hội (34 tỉnh/thành phố và 3.321 phường/xã)
 * Nguồn chuẩn: vietnamese-provinces-database (v5.2.0)
 * Nạp động 100% từ file JSON chuẩn
 */
import rawProvinces from './vietnam_provinces.json';
import rawWards from './vietnam_wards.json';

export interface Province {
  id: number;
  name: string;
  code: string;
  lat?: number;
  lng?: number;
}

export interface Ward {
  id: number;
  provinceId: number;
  name: string;
  lat?: number;
  lng?: number;
}

export const VIETNAM_PROVINCES: Province[] = rawProvinces as Province[];
export const VIETNAM_WARDS: Ward[] = rawWards as Ward[];

export const getProvinces = (): Province[] => VIETNAM_PROVINCES;

export const getWardsByProvinceId = (provinceId?: number | null): Ward[] => {
  if (!provinceId) return [];
  return VIETNAM_WARDS.filter((w) => w.provinceId === Number(provinceId));
};

export const getProvinceById = (id?: number | null): Province | undefined => {
  if (!id) return undefined;
  return VIETNAM_PROVINCES.find((p) => p.id === Number(id));
};

export const getWardById = (id?: number | null): Ward | undefined => {
  if (!id) return undefined;
  return VIETNAM_WARDS.find((w) => w.id === Number(id));
};

export const isValidWardForProvince = (
  wardId?: number | null,
  provinceId?: number | null
): boolean => {
  if (!wardId) return false;
  const ward = getWardById(wardId);
  if (!ward) return false;
  if (provinceId && ward.provinceId !== Number(provinceId)) return false;
  return true;
};

export const getProvinceName = (id?: number | null): string => {
  const p = getProvinceById(id);
  return p ? p.name : '';
};

export const getWardName = (id?: number | null): string => {
  const w = getWardById(id);
  return w ? w.name : '';
};

export const formatFullAddress = (
  addressDetail?: string,
  wardId?: number | null,
  provinceId?: number | null
): string => {
  const parts: string[] = [];
  const trimmedDetail = addressDetail?.trim() || '';
  const addressLower = trimmedDetail.toLowerCase();
  if (trimmedDetail) {
    parts.push(trimmedDetail);
  }
  const wardName = getWardName(wardId);
  if (wardName && !addressLower.includes(wardName.toLowerCase())) {
    parts.push(wardName);
  }
  const provinceName = getProvinceName(provinceId);
  if (provinceName && !addressLower.includes(provinceName.toLowerCase())) {
    parts.push(provinceName);
  }
  return parts.join(', ');
};

export const findClosestWardByCoords = (
  lat: number,
  lng: number
): { province: Province; ward: Ward } | null => {
  let closestWard: Ward | null = null;
  let minDistSq = Infinity;
  const cosLat = Math.cos((lat * Math.PI) / 180);

  for (const ward of VIETNAM_WARDS) {
    if (ward.lat == null || ward.lng == null) continue;
    const dLat = ward.lat - lat;
    const dLng = (ward.lng - lng) * cosLat;
    const distSq = dLat * dLat + dLng * dLng;
    if (distSq < minDistSq) {
      minDistSq = distSq;
      closestWard = ward;
    }
  }

  if (!closestWard) return null;
  const province = getProvinceById(closestWard.provinceId);
  if (!province) return null;
  return { province, ward: closestWard };
};
