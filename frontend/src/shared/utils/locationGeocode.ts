import {
  getProvinces,
  getWardsByProvinceId,
  getProvinceName,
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

// Bảng tọa độ trung tâm các tỉnh/thành lớn tại Việt Nam để fallback ngoại tuyến (offline)
export const PROVINCE_CENTROIDS: { id: number; name: string; lat: number; lng: number }[] = [
  { id: 1, name: 'Thành phố Hà Nội', lat: 21.0285, lng: 105.8048 },
  { id: 79, name: 'Thành phố Hồ Chí Minh', lat: 10.8231, lng: 106.6297 },
  { id: 48, name: 'Thành phố Đà Nẵng', lat: 16.0544, lng: 108.2022 },
  { id: 31, name: 'Thành phố Hải Phòng', lat: 20.8449, lng: 106.6881 },
  { id: 92, name: 'Thành phố Cần Thơ', lat: 10.0452, lng: 105.7469 },
  { id: 24, name: 'Thành phố Bắc Ninh', lat: 21.1861, lng: 106.0763 },
  { id: 19, name: 'Tỉnh Thái Nguyên', lat: 21.5942, lng: 105.8482 },
  { id: 22, name: 'Thành phố Quảng Ninh', lat: 21.0069, lng: 107.2925 },
  { id: 33, name: 'Tỉnh Hưng Yên', lat: 20.6464, lng: 106.0511 },
  { id: 37, name: 'Tỉnh Ninh Bình', lat: 20.2506, lng: 105.9745 },
  { id: 38, name: 'Tỉnh Thanh Hoá', lat: 19.8067, lng: 105.7852 },
  { id: 40, name: 'Tỉnh Nghệ An', lat: 18.6796, lng: 105.6813 },
  { id: 42, name: 'Tỉnh Hà Tĩnh', lat: 18.3559, lng: 105.8877 },
  { id: 44, name: 'Tỉnh Quảng Trị', lat: 16.7497, lng: 107.1855 },
  { id: 46, name: 'Thành phố Huế', lat: 16.4637, lng: 107.5909 },
  { id: 51, name: 'Tỉnh Quảng Ngãi', lat: 15.1205, lng: 108.7923 },
  { id: 52, name: 'Tỉnh Gia Lai', lat: 13.9833, lng: 108.0000 },
  { id: 56, name: 'Tỉnh Khánh Hoà', lat: 12.2388, lng: 109.1967 },
  { id: 66, name: 'Tỉnh Đắk Lắk', lat: 12.6667, lng: 108.0500 },
  { id: 68, name: 'Tỉnh Lâm Đồng', lat: 11.9404, lng: 108.4583 },
  { id: 75, name: 'Thành phố Đồng Nai', lat: 10.9460, lng: 106.8242 },
  { id: 80, name: 'Tỉnh Tây Ninh', lat: 11.3351, lng: 106.1098 },
  { id: 82, name: 'Tỉnh Đồng Tháp', lat: 10.4578, lng: 105.6322 },
  { id: 86, name: 'Tỉnh Vĩnh Long', lat: 10.2537, lng: 105.9722 },
  { id: 91, name: 'Tỉnh An Giang', lat: 10.3888, lng: 105.4359 },
  { id: 96, name: 'Tỉnh Cà Mau', lat: 9.1769, lng: 105.1524 },
];

export const DISTRICT_CENTROIDS: Record<string, { lat: number; lng: number }> = {
  'Cầu Giấy': { lat: 21.0366, lng: 105.7828 },
  'Đống Đa': { lat: 21.0181, lng: 105.8236 },
  'Thanh Xuân': { lat: 20.9937, lng: 105.8122 },
  'Hai Bà Trưng': { lat: 21.0069, lng: 105.8524 },
  'Ba Đình': { lat: 21.0341, lng: 105.8326 },
  'Nam Từ Liêm': { lat: 21.0135, lng: 105.7652 },
  'Bắc Từ Liêm': { lat: 21.0632, lng: 105.7594 },
  'Hoàng Mai': { lat: 20.9744, lng: 105.8569 },
  'Hà Đông': { lat: 20.9723, lng: 105.7774 },
  'Tây Hồ': { lat: 21.0712, lng: 105.8231 },
  'Long Biên': { lat: 21.0362, lng: 105.8923 },
  'Gia Lâm': { lat: 21.0125, lng: 105.9452 },
};

// Khoảng cách theo công thức Haversine (km)
const calcDistanceKm = (lat1: number, lon1: number, lat2: number, lon2: number): number => {
  const R = 6371;
  const dLat = ((lat2 - lat1) * Math.PI) / 180;
  const dLon = ((lon2 - lon1) * Math.PI) / 180;
  const a =
    Math.sin(dLat / 2) * Math.sin(dLat / 2) +
    Math.cos((lat1 * Math.PI) / 180) * Math.cos((lat2 * Math.PI) / 180) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
  const c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
  return R * c;
};

/**
 * Tìm tỉnh/thành gần nhất theo tọa độ hoàn toàn offline
 */
export const findClosestProvinceOffline = (lat: number, lng: number) => {
  let closest = PROVINCE_CENTROIDS[0];
  let minDistance = calcDistanceKm(lat, lng, closest.lat, closest.lng);

  for (let i = 1; i < PROVINCE_CENTROIDS.length; i++) {
    const item = PROVINCE_CENTROIDS[i];
    const dist = calcDistanceKm(lat, lng, item.lat, item.lng);
    if (dist < minDistance) {
      minDistance = dist;
      closest = item;
    }
  }

  return closest;
};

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
 * Reverse geocode an toàn, tự động thử nhiều nguồn (BigDataCloud, Photon)
 * và fallback tính toán offline nếu bị lỗi mạng hoặc connection refused.
 */
export const reverseGeocodeLocation = async (lat: number, lng: number): Promise<ReverseGeocodeResult> => {
  let rawProvince = '';
  let rawDistrictOrWard = '';
  let rawDisplayName = '';
  let rawStreet = '';

  // 1. Thử nguồn BigDataCloud (Client-side, CORS enabled, hỗ trợ tiếng Việt chuẩn)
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

      // Trích xuất xã/phường từ administrative (adminLevel >= 6) hoặc locality
      const adminList = data.localityInfo?.administrative || [];
      const wardAdmin = adminList.find(
        (a: any) =>
          a.adminLevel >= 6 ||
          /^(xã|phường|thị trấn|xa|phuong|thi tran)/i.test(a.name)
      );

      rawDistrictOrWard = wardAdmin?.name || data.locality || data.city || '';

      // Chuẩn hóa tiền tố "Xa " thành "Xã ", "Phuong " thành "Phường " nếu BigDataCloud trả về không dấu
      if (/^xa\s+/i.test(rawDistrictOrWard)) {
        rawDistrictOrWard = rawDistrictOrWard.replace(/^xa\s+/i, 'Xã ');
      } else if (/^phuong\s+/i.test(rawDistrictOrWard)) {
        rawDistrictOrWard = rawDistrictOrWard.replace(/^phuong\s+/i, 'Phường ');
      }

      rawDisplayName = [rawDistrictOrWard, data.city !== rawDistrictOrWard ? data.city : '', data.principalSubdivision, data.countryName]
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

  // 3. Fallback sang tính toán offline nếu cả 2 API ngoại vi đều không phản hồi
  if (!rawProvince) {
    const closest = findClosestProvinceOffline(lat, lng);
    rawProvince = closest.name;
    rawDistrictOrWard = 'Khu vực trung tâm';
    rawDisplayName = `${closest.name}, Việt Nam`;
  }

  // Khớp với danh mục chuẩn VIETNAM_PROVINCES và VIETNAM_WARDS
  const allProvs = getProvinces();
  const cleanRawProv = removeAccents(rawProvince).replace(/thanh pho |tinh /gi, '');
  const matchedProvince = allProvs.find((p) => {
    const cleanP = removeAccents(p.name).replace(/thanh pho |tinh /gi, '');
    return cleanP.includes(cleanRawProv) || cleanRawProv.includes(cleanP);
  });

  let provinceId = matchedProvince ? matchedProvince.id : 1;
  let provinceName = matchedProvince ? matchedProvince.name : getProvinceName(1);
  let wardId: number | undefined = undefined;
  let wardName = rawDistrictOrWard || '';

  if (matchedProvince) {
    const wards = getWardsByProvinceId(matchedProvince.id);
    const cleanRawWard = removeAccents(rawDistrictOrWard).replace(/phuong |xa |quan |thi tran /gi, '');

    let matchedWard = wards.find((w) => {
      const cleanW = removeAccents(w.name).replace(/phuong |xa |quan |thi tran /gi, '');
      return cleanW.includes(cleanRawWard) || cleanRawWard.includes(cleanW);
    });

    // Nếu không khớp tên chính xác (do bộ mock chỉ có 5 xã/phường mẫu),
    // fallback về xã/phường hợp lệ trong tỉnh đó để đảm bảo luôn có wardId hợp lệ
    if (!matchedWard && wards.length > 0) {
      const isXa = /xã|xa/i.test(rawDistrictOrWard);
      matchedWard = wards.find((w) => (isXa ? /xã/i.test(w.name) : /phường/i.test(w.name))) || wards[0];
    }

    if (matchedWard) {
      wardId = matchedWard.id;
      // Ưu tiên tên xã thực tế từ bản đồ
      wardName = rawDistrictOrWard || matchedWard.name;
    }
  }

  const finalWardOrDistrict = wardName || rawDistrictOrWard || 'Cầu Giấy';

  return {
    provinceName,
    provinceId,
    wardName: finalWardOrDistrict,
    wardId,
    city: provinceName,
    district: finalWardOrDistrict,
    displayName: rawDisplayName || `${finalWardOrDistrict}, ${provinceName}`,
    streetOrPlace: rawStreet,
  };
};

/**
 * Tìm kiếm địa điểm an toàn, hỗ trợ Photon, Nominatim và fallback từ điển địa phương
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
    // fallback offline
  }

  // 3. Fallback offline: tìm kiếm trong danh mục quận/huyện hoặc tỉnh/thành Việt Nam
  const cleanQ = query.toLowerCase();
  for (const [name, coords] of Object.entries(DISTRICT_CENTROIDS)) {
    if (cleanQ.includes(name.toLowerCase())) {
      return { lat: coords.lat, lng: coords.lng, displayName: `Quận ${name}, Hà Nội` };
    }
  }
  for (const prov of PROVINCE_CENTROIDS) {
    if (cleanQ.includes(prov.name.toLowerCase().replace(/thành phố |tỉnh /gi, ''))) {
      return { lat: prov.lat, lng: prov.lng, displayName: `${prov.name}, Việt Nam` };
    }
  }

  return null;
};
