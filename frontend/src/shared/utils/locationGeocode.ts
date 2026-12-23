import {
  VIETNAM_WARDS,
  getProvinces,
  getWardsByProvinceId,
  getProvinceName,
  findClosestWardByCoords,
} from '@/shared/constants/vietnamLocations';

export interface ReverseGeocodeResult {
  provinceName: string;
  provinceId: number;
  wardName: string;
  wardId?: number;
  city: string;
  district: string;
  displayName: string;
  streetOrPlace?: string;
}

export const removeAccents = (str: string): string => {
  return (str || '')
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .replace(/đ/g, 'd')
    .replace(/Đ/g, 'D')
    .toLowerCase()
    .trim();
};

/**
 * Reverse geocode từ toạ độ: ưu tiên BigDataCloud / Photon,
 * nếu tên không khớp danh mục 34 tỉnh / 3.321 phường xã hoặc mất mạng
 * thì đối chiếu trực tiếp toạ độ gần nhất từ danh mục địa chính chính thức.
 */
export const reverseGeocodeLocation = async (
  lat: number,
  lng: number
): Promise<ReverseGeocodeResult> => {
  let rawProvince = '';
  let rawDistrictOrWard = '';
  let rawDisplayName = '';
  let rawStreet = '';

  // 1. Thử nguồn BigDataCloud (Client-side, CORS enabled, hỗ trợ tiếng Việt)
  try {
    const controller = new AbortController();
    const timeoutId = setTimeout(() => controller.abort(), 3000);

    const res = await fetch(
      `https://api.bigdatacloud.net/data/reverse-geocode-client?latitude=${lat}&longitude=${lng}&localityLanguage=vi`,
      { signal: controller.signal }
    );
    clearTimeout(timeoutId);

    if (res.ok) {
      const data = await res.json();
      rawProvince = data.principalSubdivision || data.city || '';

      const adminList = data.localityInfo?.administrative || [];
      const wardAdmin = adminList.find(
        (a: any) =>
          a.adminLevel >= 6 ||
          /^(xã|phường|thị trấn|xa|phuong|thi tran)/i.test(a.name)
      );

      rawDistrictOrWard = wardAdmin?.name || data.locality || data.city || '';
      if (/^xa\s+/i.test(rawDistrictOrWard)) {
        rawDistrictOrWard = rawDistrictOrWard.replace(/^xa\s+/i, 'Xã ');
      } else if (/^phuong\s+/i.test(rawDistrictOrWard)) {
        rawDistrictOrWard = rawDistrictOrWard.replace(/^phuong\s+/i, 'Phường ');
      }

      rawDisplayName = [
        rawDistrictOrWard,
        data.city !== rawDistrictOrWard ? data.city : '',
        data.principalSubdivision,
        data.countryName,
      ]
        .filter(Boolean)
        .join(', ');
    }
  } catch {
    // Nếu BigDataCloud lỗi, thử tiếp Photon
  }

  // 2. Fallback sang Photon nếu BigDataCloud chưa có kết quả
  if (!rawProvince) {
    try {
      const controller = new AbortController();
      const timeoutId = setTimeout(() => controller.abort(), 3000);

      const res = await fetch(`https://photon.komoot.io/reverse?lat=${lat}&lon=${lng}`, {
        signal: controller.signal,
      });
      clearTimeout(timeoutId);

      if (res.ok) {
        const data = await res.json();
        const prop = data.features?.[0]?.properties;
        if (prop) {
          rawProvince = prop.state || prop.city || '';
          rawDistrictOrWard = prop.district || prop.locality || prop.name || '';
          rawStreet = prop.street || '';
          rawDisplayName = [prop.name, prop.street, prop.district, prop.city, prop.state]
            .filter(Boolean)
            .join(', ');
        }
      }
    } catch {
      // Bỏ qua lỗi mạng
    }
  }

  const nearestLocation = findClosestWardByCoords(lat, lng);

  // Khớp với danh mục chuẩn VIETNAM_PROVINCES và VIETNAM_WARDS
  const allProvs = getProvinces();
  const cleanRawProv = removeAccents(rawProvince).replace(/thanh pho |tinh /gi, '');
  const matchedProvince = cleanRawProv
    ? allProvs.find((p) => {
        const cleanP = removeAccents(p.name).replace(/thanh pho |tinh /gi, '');
        return cleanP.includes(cleanRawProv) || cleanRawProv.includes(cleanP);
      })
    : nearestLocation?.province;

  const provinceId = matchedProvince?.id ?? nearestLocation?.province.id ?? 1;
  const provinceName = matchedProvince?.name ?? nearestLocation?.province.name ?? getProvinceName(1);

  const wards = getWardsByProvinceId(provinceId);
  const cleanRawWard = removeAccents(rawDistrictOrWard).replace(/phuong |xa |thi tran /gi, '');
  const matchedWard = cleanRawWard
    ? wards.find((w) => {
        const cleanW = removeAccents(w.name).replace(/phuong |xa |thi tran /gi, '');
        return cleanW === cleanRawWard || cleanW.includes(cleanRawWard) || cleanRawWard.includes(cleanW);
      })
    : undefined;

  const resolvedWard =
    matchedWard ??
    (nearestLocation && nearestLocation.province.id === provinceId ? nearestLocation.ward : undefined);

  const wardId = resolvedWard?.id;
  const wardName = resolvedWard?.name || rawDistrictOrWard || '';

  return {
    provinceName,
    provinceId,
    wardName,
    wardId,
    city: provinceName,
    district: wardName,
    displayName: rawDisplayName || (wardName ? `${wardName}, ${provinceName}` : provinceName),
    streetOrPlace: rawStreet,
  };
};

/**
 * Tìm kiếm địa điểm an toàn, hỗ trợ Photon, Nominatim và danh mục tỉnh/phường Việt Nam
 */
export const searchLocation = async (
  query: string
): Promise<{ lat: number; lng: number; displayName: string } | null> => {
  if (!query.trim()) return null;

  // 1. Thử Photon
  try {
    const res = await fetch(`https://photon.komoot.io/api/?q=${encodeURIComponent(query.trim())}&limit=1`);
    if (res.ok) {
      const data = await res.json();
      const feature = data.features?.[0];
      if (feature && feature.geometry && feature.geometry.coordinates) {
        const [lon, lat] = feature.geometry.coordinates;
        const prop = feature.properties || {};
        const displayName = [prop.name, prop.street, prop.district, prop.city, prop.state, prop.country]
          .filter(Boolean)
          .join(', ');
        return { lat, lng: lon, displayName: displayName || query };
      }
    }
  } catch {
    // thử tiếp
  }

  // 2. Thử OpenStreetMap Nominatim nếu mạng cho phép
  try {
    const res = await fetch(
      `https://nominatim.openstreetmap.org/search?format=json&q=${encodeURIComponent(query.trim())}&countrycodes=vn&limit=1`,
      { headers: { 'Accept-Language': 'vi,en' } }
    );
    if (res.ok) {
      const results = await res.json();
      if (results && results.length > 0) {
        return {
          lat: parseFloat(results[0].lat),
          lng: parseFloat(results[0].lon),
          displayName: results[0].display_name,
        };
      }
    }
  } catch {
    // fallback tra danh mục địa chính
  }

  // 3. Tra trực tiếp danh mục 34 tỉnh & 3.321 phường/xã
  const cleanQ = removeAccents(query);
  for (const ward of VIETNAM_WARDS) {
    if (ward.lat == null || ward.lng == null) continue;
    const cleanW = removeAccents(ward.name).replace(/^(phuong|xa|thi tran)\s+/i, '');
    if (cleanW && cleanQ.includes(cleanW)) {
      return {
        lat: ward.lat,
        lng: ward.lng,
        displayName: `${ward.name}, ${getProvinceName(ward.provinceId)}`,
      };
    }
  }
  for (const prov of getProvinces()) {
    if (prov.lat == null || prov.lng == null) continue;
    const cleanP = removeAccents(prov.name).replace(/^(thanh pho|tinh)\s+/i, '');
    if (cleanP && cleanQ.includes(cleanP)) {
      return { lat: prov.lat, lng: prov.lng, displayName: `${prov.name}, Việt Nam` };
    }
  }

  return null;
};
