import React, { useState, useMemo } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Modal, Button, Input, Select, Tooltip } from 'antd';
import {
  Search,
  MapPin,
  PlusCircle,
  RotateCcw,
  Compass,
  CigaretteOff,
  SlidersHorizontal,
  X,
  LayoutGrid,
  Map as MapIcon,
} from 'lucide-react';
import { useRoommatePosts } from '@/shared/hooks';
import { SearchAreaMapPicker, SearchAreaValue } from '@/shared/components';
import { RoommateBigMap } from './components/RoommateBigMap';
import {
  getProvinces,
  getWardsByProvinceId,
} from '@/shared/constants/vietnamLocations';

const POPULAR_PROVINCES = [
  { id: 1, name: 'Hà Nội' },
  { id: 79, name: 'TP. HCM' },
  { id: 48, name: 'Đà Nẵng' },
];

const PRICE_PRESETS = [
  { value: 'ALL', label: 'Tất cả' },
  { value: 'UNDER_1M8', label: '< 1.8 tr' },
  { value: '1M8_2M5', label: '1.8 - 2.5 tr' },
  { value: 'OVER_2M5', label: '> 2.5 tr' },
];

const PRICE_OPTIONS = [
  { value: 'ALL', label: 'Mọi mức giá' },
  { value: 'UNDER_1M8', label: 'Dưới 1.8 triệu' },
  { value: '1M8_2M5', label: '1.8 - 2.5 triệu' },
  { value: 'OVER_2M5', label: 'Trên 2.5 triệu' },
];

const ROOM_FILTER_PRESETS = [
  { value: 'ALL', label: 'Tất cả' },
  { value: 'HAS_ROOM', label: 'Đã có phòng' },
  { value: 'NO_ROOM', label: 'Chưa có phòng' },
];

const GENDER_PRESETS = [
  { value: 'ALL', label: 'Tất cả' },
  { value: 'MALE_ONLY', label: 'Nam' },
  { value: 'FEMALE_ONLY', label: 'Nữ' },
];

// Khoảng cách Haversine (km)
const getHaversineDistanceKm = (lat1: number, lon1: number, lat2: number, lon2: number) => {
  const R = 6371;
  const dLat = ((lat2 - lat1) * Math.PI) / 180;
  const dLon = ((lon2 - lon1) * Math.PI) / 180;
  const a =
    Math.sin(dLat / 2) * Math.sin(dLat / 2) +
    Math.cos((lat1 * Math.PI) / 180) *
    Math.cos((lat2 * Math.PI) / 180) *
    Math.sin(dLon / 2) *
    Math.sin(dLon / 2);
  return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
};

/** Huy hiệu giới tính (chỉ icon riêng biệt kèm Tooltip) */
const GenderBadge: React.FC<{ preference?: 'ANY' | 'MALE_ONLY' | 'FEMALE_ONLY' }> = ({ preference }) => {
  if (preference === 'MALE_ONLY') {
    return (
      <Tooltip title="Ưu tiên Nam">
        <span className="w-7 h-7 rounded-lg flex items-center justify-center bg-blue-500/10 text-blue-600 dark:text-blue-400 border border-blue-500/20 transition-all hover:scale-110 cursor-pointer shadow-2xs">
          <svg viewBox="0 0 24 24" className="w-3.5 h-3.5" fill="none" stroke="currentColor" strokeWidth="2.2" strokeLinecap="round" strokeLinejoin="round">
            <circle cx="10" cy="14" r="5" />
            <path d="M19 5l-5.4 5.4" />
            <path d="M19 5h-5" />
            <path d="M19 5v5" />
          </svg>
        </span>
      </Tooltip>
    );
  }
  if (preference === 'FEMALE_ONLY') {
    return (
      <Tooltip title="Ưu tiên Nữ">
        <span className="w-7 h-7 rounded-lg flex items-center justify-center bg-rose-500/10 text-rose-500 dark:text-rose-400 border border-rose-500/20 transition-all hover:scale-110 cursor-pointer shadow-2xs">
          <svg viewBox="0 0 24 24" className="w-3.5 h-3.5" fill="none" stroke="currentColor" strokeWidth="2.2" strokeLinecap="round" strokeLinejoin="round">
            <circle cx="12" cy="9" r="5" />
            <path d="M12 14v7" />
            <path d="M9 18h6" />
          </svg>
        </span>
      </Tooltip>
    );
  }
  return (
    <Tooltip title="Nam hoặc Nữ đều được">
      <span className="w-7 h-7 rounded-lg flex items-center justify-center bg-purple-500/10 text-purple-600 dark:text-purple-400 border border-purple-500/20 transition-all hover:scale-110 cursor-pointer shadow-2xs">
        <svg viewBox="0 0 24 24" className="w-3.5 h-3.5" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
          <circle cx="10" cy="12" r="4.5" />
          <path d="M13.5 8.5L18 4" />
          <path d="M14 4h4v4" />
          <path d="M10 16.5V21" />
          <path d="M7.5 19h5" />
        </svg>
      </span>
    </Tooltip>
  );
};

/** Huy hiệu hút thuốc (chỉ icon riêng biệt kèm Tooltip) */
const SmokingBadge: React.FC<{ isNoSmoking?: boolean }> = ({ isNoSmoking }) => {
  if (isNoSmoking) {
    return (
      <Tooltip title="Không hút thuốc">
        <span className="w-7 h-7 rounded-lg flex items-center justify-center bg-emerald-500/10 text-emerald-600 dark:text-emerald-400 border border-emerald-500/20 transition-all hover:scale-110 cursor-pointer shadow-2xs">
          <CigaretteOff className="w-3.5 h-3.5" />
        </span>
      </Tooltip>
    );
  }
  return (
    <Tooltip title="Cho phép hút thuốc">
      <span className="w-7 h-7 rounded-lg flex items-center justify-center bg-amber-500/10 text-amber-600 dark:text-amber-400 border border-amber-500/20 transition-all hover:scale-110 cursor-pointer shadow-2xs">
        <svg viewBox="0 0 24 24" className="w-3.5 h-3.5" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
          <path d="M18 12H2v4h16" />
          <path d="M22 12v4" />
          <path d="M18 8c0-2-1.5-2.5-1.5-4.5" />
          <path d="M21 8c0-2-1.5-2.5-1.5-4.5" />
        </svg>
      </span>
    </Tooltip>
  );
};

/** Huy hiệu thú cưng (chỉ icon riêng biệt kèm Tooltip) */
const PetBadge: React.FC<{ isPetFriendly?: boolean }> = ({ isPetFriendly }) => {
  if (isPetFriendly) {
    return (
      <Tooltip title="Cho phép nuôi thú cưng">
        <span className="w-7 h-7 rounded-lg flex items-center justify-center bg-amber-500/10 text-amber-600 dark:text-amber-400 border border-amber-500/20 transition-all hover:scale-110 cursor-pointer shadow-2xs">
          <svg viewBox="0 0 24 24" className="w-3.5 h-3.5" fill="currentColor">
            <ellipse cx="12" cy="16.5" rx="4.5" ry="3.5" />
            <ellipse cx="6" cy="11.5" rx="2" ry="2.8" />
            <ellipse cx="10" cy="7.5" rx="1.8" ry="2.5" />
            <ellipse cx="14" cy="7.5" rx="1.8" ry="2.5" />
            <ellipse cx="18" cy="11.5" rx="2" ry="2.8" />
          </svg>
        </span>
      </Tooltip>
    );
  }
  return (
    <Tooltip title="Không nuôi thú cưng">
      <span className="w-7 h-7 rounded-lg flex items-center justify-center bg-slate-500/10 text-slate-500 dark:text-slate-400 border border-slate-500/20 transition-all hover:scale-110 cursor-pointer shadow-2xs">
        <svg viewBox="0 0 24 24" className="w-3.5 h-3.5" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round">
          <circle cx="12" cy="16" r="3" fill="currentColor" stroke="none" />
          <circle cx="7" cy="11" r="1.5" fill="currentColor" stroke="none" />
          <circle cx="10" cy="7" r="1.3" fill="currentColor" stroke="none" />
          <circle cx="14" cy="7" r="1.3" fill="currentColor" stroke="none" />
          <circle cx="17" cy="11" r="1.5" fill="currentColor" stroke="none" />
          <line x1="4" y1="4" x2="20" y2="20" stroke="currentColor" strokeWidth="2.2" />
        </svg>
      </span>
    </Tooltip>
  );
};

export const RoommateSearchPage: React.FC = () => {
  const navigate = useNavigate();
  const [viewMode, setViewMode] = useState<'grid' | 'map'>('grid');
  const [keyword, setKeyword] = useState('');
  const [selectedProvinceId, setSelectedProvinceId] = useState<number | undefined>(undefined);
  const [selectedWardId, setSelectedWardId] = useState<number | undefined>(undefined);
  const [selectedPrice, setSelectedPrice] = useState('ALL');
  const [selectedRoomFilter, setSelectedRoomFilter] = useState<'ALL' | 'HAS_ROOM' | 'NO_ROOM'>('ALL');
  const [selectedGender, setSelectedGender] = useState('ALL');
  const [isMapModalOpen, setIsMapModalOpen] = useState<boolean>(false);
  const [mapArea, setMapArea] = useState<SearchAreaValue | null>(null);
  const [tempMapArea, setTempMapArea] = useState<SearchAreaValue | null>(null);

  // Danh mục Tỉnh / Thành phố & Phường / Xã
  const provinces = useMemo(() => getProvinces(), []);
  const availableWards = useMemo(
    () => (selectedProvinceId ? getWardsByProvinceId(selectedProvinceId) : []),
    [selectedProvinceId]
  );

  // Lấy dữ liệu bài đăng từ backend
  const { pageInfo } = useRoommatePosts();
  const allPosts = pageInfo?.items ?? [];

  // Đếm nhanh số tiêu chí đang lọc
  const activeFilterCount = useMemo(() => {
    let count = 0;
    if (keyword.trim()) count++;
    if (selectedProvinceId) count++;
    if (selectedWardId) count++;
    if (selectedPrice !== 'ALL') count++;
    if (selectedRoomFilter !== 'ALL') count++;
    if (selectedGender !== 'ALL') count++;
    if (mapArea) count++;
    return count;
  }, [keyword, selectedProvinceId, selectedWardId, selectedPrice, selectedRoomFilter, selectedGender, mapArea]);

  // Bộ lọc
  const filteredPosts = useMemo(() => {
    return allPosts.filter((post) => {
      // Từ khóa
      if (keyword.trim()) {
        const query = keyword.toLowerCase().trim();
        const matchTitle = (post.title || '').toLowerCase().includes(query);
        const matchArea = (post.areaName || '').toLowerCase().includes(query);
        const matchAuthor = (post.author?.fullName || '').toLowerCase().includes(query);
        const matchDesc = (post.description || '').toLowerCase().includes(query);
        if (!matchTitle && !matchArea && !matchAuthor && !matchDesc) return false;
      }

      // Tỉnh / Thành phố
      if (selectedProvinceId) {
        const provObj = provinces.find((p) => p.id === selectedProvinceId);
        const provName = provObj ? provObj.name.toLowerCase() : '';
        const matchRoomProv = post.room?.provinceId === selectedProvinceId;
        const postCity = (post.city || '').toLowerCase();
        const postArea = (post.areaName || '').toLowerCase();
        const postDist = (post.district || '').toLowerCase();

        const matchCity = provName && (
          postCity.includes(provName) ||
          postArea.includes(provName) ||
          postDist.includes(provName)
        );

        const isHanoiFallback = selectedProvinceId === 1 && (
          postCity.includes('hà nội') ||
          postArea.includes('hà nội') ||
          ['cầu giấy', 'đống đa', 'hai bà trưng', 'thanh xuân', 'nam từ liêm', 'ba đình', 'hoàng mai', 'hà đông', 'tây hồ', 'bắc từ liêm', 'long biên'].some(
            (d) => postDist.includes(d) || postArea.includes(d)
          )
        );

        const isHcmFallback = selectedProvinceId === 79 && (
          postCity.includes('hồ chí minh') || postCity.includes('hcm') || postCity.includes('sài gòn') ||
          postArea.includes('hồ chí minh') || postArea.includes('hcm')
        );

        if (!matchRoomProv && !matchCity && !isHanoiFallback && !isHcmFallback) {
          return false;
        }
      }

      // Phường / Xã
      if (selectedWardId) {
        const wardObj = availableWards.find((w) => w.id === selectedWardId);
        const wardName = wardObj ? wardObj.name.toLowerCase() : '';
        const matchRoomWard = post.room?.wardId === selectedWardId;
        const postDist = (post.district || '').toLowerCase();
        const postArea = (post.areaName || '').toLowerCase();
        const postAddress = (post.room?.addressDetail || '').toLowerCase();

        const matchWardText = wardName && (
          postDist.includes(wardName) ||
          postArea.includes(wardName) ||
          postAddress.includes(wardName)
        );

        if (!matchRoomWard && !matchWardText) {
          return false;
        }
      }

      // Giá share
      if (selectedPrice === 'UNDER_1M8' && post.sharePrice >= 1800000) return false;
      if (selectedPrice === '1M8_2M5' && (post.sharePrice < 1800000 || post.sharePrice > 2500000)) return false;
      if (selectedPrice === 'OVER_2M5' && post.sharePrice <= 2500000) return false;

      // Loại bài đăng (có phòng hay chưa có phòng)
      if (selectedRoomFilter === 'HAS_ROOM' && !post.room) return false;
      if (selectedRoomFilter === 'NO_ROOM' && post.room) return false;

      // Giới tính
      if (selectedGender !== 'ALL') {
        const pref = post.genderPreference;
        if (selectedGender === 'MALE_ONLY' && pref !== 'MALE_ONLY' && pref !== 'ANY') return false;
        if (selectedGender === 'FEMALE_ONLY' && pref !== 'FEMALE_ONLY' && pref !== 'ANY') return false;
      }

      // Bán kính bản đồ: Chỉ giữ lại bài đăng có vị trí nằm bên trong vòng tròn bán kính mapArea.radiusKm
      if (mapArea?.latitude && mapArea?.longitude) {
        const rawLat = post.latitude ?? post.room?.latitude;
        const rawLng = post.longitude ?? post.room?.longitude;
        if (rawLat == null || rawLng == null) return false;

        const postLat = Number(rawLat);
        const postLng = Number(rawLng);
        if (isNaN(postLat) || isNaN(postLng)) return false;

        const dist = getHaversineDistanceKm(
          Number(mapArea.latitude),
          Number(mapArea.longitude),
          postLat,
          postLng
        );

        if (dist > Number(mapArea.radiusKm)) return false;
      }

      return true;
    });
  }, [allPosts, keyword, selectedProvinceId, selectedWardId, selectedPrice, selectedRoomFilter, selectedGender, mapArea]);

  // Đếm số bài đăng nằm trong bán kính đang chọn trong modal theo thời gian thực
  const previewMatchingCount = useMemo(() => {
    if (!tempMapArea?.latitude || !tempMapArea?.longitude) return 0;
    return allPosts.filter((post) => {
      const rawLat = post.latitude ?? post.room?.latitude;
      const rawLng = post.longitude ?? post.room?.longitude;
      if (rawLat == null || rawLng == null) return false;
      const lat = Number(rawLat);
      const lng = Number(rawLng);
      if (isNaN(lat) || isNaN(lng)) return false;
      const dist = getHaversineDistanceKm(
        Number(tempMapArea.latitude),
        Number(tempMapArea.longitude),
        lat,
        lng
      );
      return dist <= Number(tempMapArea.radiusKm);
    }).length;
  }, [allPosts, tempMapArea]);

  const handleOpenMapModal = () => {
    setTempMapArea(mapArea || { latitude: 21.0366, longitude: 105.7828, radiusKm: 3 });
    setIsMapModalOpen(true);
  };

  const handleResetFilters = () => {
    setKeyword('');
    setSelectedProvinceId(undefined);
    setSelectedWardId(undefined);
    setSelectedPrice('ALL');
    setSelectedRoomFilter('ALL');
    setSelectedGender('ALL');
    setMapArea(null);
    setTempMapArea(null);
  };

  return (
    <div className="min-h-screen bg-stay-bg py-6 px-4 sm:px-6 lg:px-8">
      <div className="max-w-7xl mx-auto space-y-6">
        {/* Tiêu đề trang & Nút hành động */}
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 pb-2 border-b border-stay-border-subtle">
          <div>
            <h1 className="text-xl sm:text-2xl font-bold text-stay-text tracking-tight m-0">
              Tìm Bạn Ở Ghép
            </h1>
          </div>

          <div className="flex items-center gap-3">
            {/* Chuyển đổi View: Grid Card vs Big Map */}
            <div className="bg-stay-card-bg border border-stay-border rounded-xl p-1 flex items-center shadow-xs">
              <button
                type="button"
                onClick={() => setViewMode('grid')}
                className={`flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-semibold transition cursor-pointer ${
                  viewMode === 'grid'
                    ? 'bg-stay-primary text-white shadow-xs'
                    : 'text-stay-text-secondary hover:text-stay-text'
                }`}
              >
                <LayoutGrid className="w-4 h-4" />
                <span className="hidden md:inline">Danh sách</span>
              </button>
              <button
                type="button"
                onClick={() => setViewMode('map')}
                className={`flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-semibold transition cursor-pointer ${
                  viewMode === 'map'
                    ? 'bg-stay-primary text-white shadow-xs'
                    : 'text-stay-text-secondary hover:text-stay-text'
                }`}
              >
                <MapIcon className="w-4 h-4" />
                <span className="hidden md:inline">Bản đồ</span>
              </button>
            </div>

            <Link
              to="/tenant/create-post"
              className="inline-flex items-center gap-1.5 px-4 py-2 rounded-xl text-xs sm:text-sm font-semibold bg-stay-primary text-white hover:bg-stay-primary-hover transition-colors shrink-0 shadow-xs"
            >
              <PlusCircle className="w-4 h-4" />
              <span>Đăng bài</span>
            </Link>
          </div>
        </div>

        {/* Bố cục 2 Cột: Cột trái (Sidebar bộ lọc) + Cột phải (Danh sách bài đăng) */}
        <div className="flex flex-col lg:flex-row gap-6 items-start">
          {/* Cột trái: Sidebar bộ lọc */}
          <div className="w-full lg:w-[320px] xl:w-[340px] shrink-0 lg:sticky lg:top-20 z-10">
            <div className="bg-stay-card-bg border border-stay-border rounded-2xl shadow-sm flex flex-col h-auto max-h-[calc(100vh-6rem)] overflow-hidden transition-colors">
              {/* Header cố định trên đầu Sidebar */}
              <div className="p-4 sm:p-5 pb-3.5 border-b border-stay-border shrink-0 bg-stay-card-bg z-10">
                <div className="flex items-center justify-between">
                  <div className="flex items-center gap-2.5">
                    <div className="w-8 h-8 rounded-xl bg-stay-primary-subtle text-stay-primary flex items-center justify-center">
                      <SlidersHorizontal className="w-4 h-4" />
                    </div>
                    <div>
                      <h2 className="text-sm sm:text-base font-bold text-stay-text m-0 flex items-center gap-2">
                        Bộ Lọc Tìm Kiếm
                        {activeFilterCount > 0 && (
                          <span className="text-[11px] font-semibold px-2 py-0.5 rounded-full bg-stay-primary-subtle text-stay-primary border border-stay-primary/20">
                            {activeFilterCount}
                          </span>
                        )}
                      </h2>
                    </div>
                  </div>

                  <button
                    type="button"
                    onClick={handleResetFilters}
                    disabled={activeFilterCount === 0}
                    className={`text-xs flex items-center gap-1.5 transition font-medium cursor-pointer ${activeFilterCount > 0
                      ? 'text-stay-text-secondary hover:text-stay-primary'
                      : 'text-stay-text-muted cursor-not-allowed opacity-50'
                      }`}
                  >
                    <RotateCcw className="w-3.5 h-3.5" />
                    <span>Đặt lại</span>
                  </button>
                </div>
              </div>

              {/* Thân Sidebar */}
              <div className="p-4 sm:p-5 space-y-4.5 overflow-y-auto flex-1 custom-sidebar-scroll">
                {/* 1. Widget Quét Bán Kính Trên Bản Đồ */}
                <div>
                  <div className="flex items-center gap-2">
                    <Button
                      type="primary"
                      icon={<Compass className="w-3.5 h-3.5" />}
                      onClick={handleOpenMapModal}
                      className="flex-1 h-8.5 text-xs font-semibold rounded-lg bg-stay-primary hover:bg-stay-primary-hover text-white shadow-sm flex items-center justify-center gap-1.5"
                    >
                      {mapArea ? 'Đổi vùng bán kính' : 'Quét bán kính bản đồ'}
                    </Button>
                    {mapArea && (
                      <Tooltip title="Xóa bộ lọc bán kính">
                        <Button
                          danger
                          icon={<X className="w-3.5 h-3.5" />}
                          onClick={() => {
                            setMapArea(null);
                            setTempMapArea(null);
                          }}
                          className="h-8.5 px-3 rounded-lg"
                        />
                      </Tooltip>
                    )}
                  </div>
                </div>

                {/* 2. Từ khóa tìm kiếm */}
                <div>
                  <Input
                    prefix={<Search className="w-4 h-4 text-stay-text-muted" />}
                    placeholder="Tiêu đề, địa chỉ, người đăng..."
                    value={keyword}
                    onChange={(e) => setKeyword(e.target.value)}
                    allowClear
                    className="h-9 rounded-xl border-stay-border hover:border-stay-primary focus:border-stay-primary"
                  />
                </div>

                {/* 3. Loại bài đăng */}
                <div>
                  <div className="grid grid-cols-3 gap-1.5 p-1 bg-stay-bg-app rounded-xl border border-stay-border">
                    {ROOM_FILTER_PRESETS.map((item) => {
                      const isSelected = selectedRoomFilter === item.value;
                      return (
                        <button
                          key={item.value}
                          type="button"
                          onClick={() => setSelectedRoomFilter(item.value as any)}
                          className={`text-xs py-1.5 px-1 rounded-lg font-medium transition cursor-pointer text-center truncate ${isSelected
                            ? 'bg-stay-primary text-white shadow-xs'
                            : 'text-stay-text-secondary hover:text-stay-text'
                            }`}
                        >
                          {item.label}
                        </button>
                      );
                    })}
                  </div>
                </div>

                {/* 4. Khu vực Tỉnh / Thành phố & Phường / Xã */}
                <div className="space-y-2">

                  {/* Quick city chips */}
                  <div className="flex items-center gap-1.5 flex-wrap">
                    {POPULAR_PROVINCES.map((prov) => {
                      const isSelected = selectedProvinceId === prov.id;
                      return (
                        <button
                          key={prov.id}
                          type="button"
                          onClick={() => {
                            setSelectedProvinceId(isSelected ? undefined : prov.id);
                            setSelectedWardId(undefined);
                          }}
                          className={`text-xs px-2.5 py-1 rounded-lg border transition cursor-pointer font-medium ${isSelected
                            ? 'bg-stay-primary text-white border-stay-primary shadow-xs'
                            : 'bg-stay-bg-app text-stay-text-secondary border-stay-border hover:border-stay-primary/50'
                            }`}
                        >
                          {prov.name}
                        </button>
                      );
                    })}
                  </div>

                  <div className="grid grid-cols-2 gap-2">
                    <Select
                      showSearch
                      allowClear
                      placeholder="Tỉnh / TP"
                      optionFilterProp="label"
                      value={selectedProvinceId}
                      onChange={(val) => {
                        setSelectedProvinceId(val);
                        setSelectedWardId(undefined);
                      }}
                      options={provinces.map((p) => ({ value: p.id, label: p.name }))}
                      className="w-full h-9"
                    />

                    <Select
                      showSearch
                      allowClear
                      disabled={!selectedProvinceId}
                      placeholder={selectedProvinceId ? 'Phường / Xã' : 'Phường / Xã'}
                      optionFilterProp="label"
                      value={selectedWardId}
                      onChange={(val) => setSelectedWardId(val)}
                      options={availableWards.map((w) => ({ value: w.id, label: w.name }))}
                      className="w-full h-9"
                    />
                  </div>
                </div>

                {/* 5. Mức giá chia sẻ */}
                <div className="space-y-2">
                  <label className="block text-xs font-bold text-stay-text">
                    Ngân sách chia sẻ (/người)
                  </label>
                  <div className="flex items-center gap-1.5 flex-wrap">
                    {PRICE_PRESETS.map((item) => {
                      const isSelected = selectedPrice === item.value;
                      return (
                        <button
                          key={item.value}
                          type="button"
                          onClick={() => setSelectedPrice(item.value)}
                          className={`text-xs px-2.5 py-1 rounded-lg border transition cursor-pointer font-medium ${isSelected
                            ? 'bg-stay-primary text-white border-stay-primary shadow-xs'
                            : 'bg-stay-bg-app text-stay-text-secondary border-stay-border hover:border-stay-primary/50'
                            }`}
                        >
                          {item.label}
                        </button>
                      );
                    })}
                  </div>
                  <Select
                    value={selectedPrice}
                    onChange={setSelectedPrice}
                    options={PRICE_OPTIONS}
                    className="w-full h-9"
                  />
                </div>

                {/* 6. Ưu tiên giới tính */}
                <div>
                  <label className="block text-xs font-bold text-stay-text mb-1.5">
                    Ưu tiên giới tính
                  </label>
                  <div className="grid grid-cols-3 gap-1.5 p-1 bg-stay-bg-app rounded-xl border border-stay-border">
                    {GENDER_PRESETS.map((item) => {
                      const isSelected = selectedGender === item.value;
                      return (
                        <button
                          key={item.value}
                          type="button"
                          onClick={() => setSelectedGender(item.value)}
                          className={`text-xs py-1.5 px-1 rounded-lg font-medium transition cursor-pointer text-center truncate ${isSelected
                            ? 'bg-stay-primary text-white shadow-xs'
                            : 'text-stay-text-secondary hover:text-stay-text'
                            }`}
                        >
                          {item.label}
                        </button>
                      );
                    })}
                  </div>
                </div>
              </div>
            </div>
          </div>

          {/* Cột phải: Danh sách kết quả bài đăng hoặc Bản đồ */}
          <div className="flex-1 w-full min-w-0 space-y-4">
            {viewMode === 'grid' ? (
              /* View 1: Danh sách Cards lưới */
              filteredPosts.length === 0 ? (
                <div className="bg-stay-card-bg border border-stay-border rounded-2xl py-16 px-4 text-center">
                  <p className="text-sm font-bold text-stay-text m-0">Không tìm thấy bài đăng nào phù hợp</p>
                  <p className="text-xs text-stay-text-secondary mt-1.5 m-0">
                    Vui lòng thử điều chỉnh lại bán kính, mức giá hoặc từ khóa tìm kiếm.
                  </p>
                  <button
                    type="button"
                    onClick={handleResetFilters}
                    className="mt-4 px-4 py-2 rounded-xl text-xs font-semibold bg-stay-primary text-white hover:bg-stay-primary-hover transition-colors cursor-pointer shadow-xs"
                  >
                    Đặt lại bộ lọc
                  </button>
                </div>
              ) : (
                <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-2 2xl:grid-cols-3 gap-5">
                  {filteredPosts.map((post) => {
                    const coverImg =
                      post.imageUrls?.[0] ||
                      post.room?.coverImageUrl ||
                      post.room?.imageUrls?.[0] ||
                      'https://images.unsplash.com/photo-1522708323590-d24dbb6b0267?w=600&auto=format&fit=crop&q=80';
                    const isHasRoom = post.postType === 'HAS_ROOM' || Boolean(post.room);

                    return (
                      <div
                        key={post.id}
                        onClick={() => navigate(`/roommates/${post.id}`)}
                        className="group bg-stay-card-bg rounded-xl border border-stay-border hover:border-stay-primary/60 hover:shadow-md transition-all flex flex-col justify-between overflow-hidden shadow-2xs cursor-pointer"
                      >
                        <div>
                          {/* Ảnh đại diện phòng / bài đăng */}
                          <div className="relative aspect-16/9 w-full overflow-hidden bg-stay-bg-app border-b border-stay-border">
                            <img
                              src={coverImg}
                              alt={post.title}
                              className="w-full h-full object-cover group-hover:scale-102 transition-transform duration-300"
                              onError={(e) => {
                                (e.target as HTMLImageElement).src =
                                  'https://images.unsplash.com/photo-1522708323590-d24dbb6b0267?w=600&auto=format&fit=crop&q=80';
                              }}
                            />

                            {/* Huy hiệu loại tin */}
                            <div className="absolute top-2.5 left-2.5">
                              <span
                                className={`px-2 py-0.5 rounded-md text-[11px] font-semibold backdrop-blur-xs ${isHasRoom
                                  ? 'bg-stay-primary text-white'
                                  : 'bg-emerald-600 text-white'
                                  }`}
                              >
                                {isHasRoom ? 'Đã có phòng' : 'Tìm bạn cùng thuê'}
                              </span>
                            </div>

                            {/* Huy hiệu số slot còn trống */}
                            <div className="absolute top-2.5 right-2.5 px-2 py-0.5 rounded-md bg-black/65 text-white text-[11px] font-medium backdrop-blur-xs">
                              Cần tìm {post.neededRoommates} bạn
                            </div>
                          </div>

                          {/* Nội dung bài viết */}
                          <div className="p-4 space-y-3">
                            {/* Tác giả & Ngày đăng */}
                            <div className="flex items-center justify-between ">
                              <div className="flex items-center gap-2 min-w-0">
                                <img
                                  src={
                                    post.author?.avatarUrl ||
                                    'https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=100'
                                  }
                                  alt={post.author?.fullName || 'Người dùng'}
                                  className="w-6 h-6 rounded-full object-cover border border-stay-border shrink-0"
                                />
                                <span className="font-semibold text-stay-text truncate">
                                  {post.author?.fullName || 'Người dùng Roomi'}
                                </span>
                              </div>
                              <span className="text-[11px] text-stay-text-muted shrink-0">
                                {post.createdAt ? new Date(post.createdAt).toLocaleDateString('vi-VN') : 'Mới đăng'}
                              </span>
                            </div>

                            {/* Tiêu đề bài đăng */}
                            <h3 className="text-sm font-bold text-stay-text group-hover:text-stay-primary transition-colors line-clamp-2 block leading-snug m-0">
                              {post.title}
                            </h3>

                            {/* Địa chỉ khu vực */}
                            <div className="flex items-center gap-1.5 text-stay-text-secondary">
                              <MapPin className="w-3.5 h-3.5 text-stay-primary shrink-0" />
                              <span className="truncate">{post.areaName || post.district || 'Hà Nội'}</span>
                            </div>

                            {/* Tiêu chí nhanh chỉ hiển thị Icon riêng biệt */}
                            <div className="flex items-center gap-1.5 pt-1">
                              <GenderBadge preference={post.genderPreference} />
                              <SmokingBadge isNoSmoking={post.isNoSmoking} />
                              <PetBadge isPetFriendly={post.isPetFriendly} />
                            </div>
                          </div>
                        </div>

                        {/* Phần chân Card: Giá chia sẻ */}
                        <div className="p-4 pt-3 border-t border-stay-border bg-stay-card-bg flex items-center justify-between">
                          <div>
                            <span className="text-[10px] text-stay-text-muted block uppercase tracking-wider">
                              Giá chia sẻ
                            </span>
                            <div className="flex items-baseline gap-1">
                              <span className="text-base font-bold text-stay-primary">
                                {post.sharePrice.toLocaleString()} đ
                              </span>
                              <span className="text-[11px] text-stay-text-secondary">/người/tháng</span>
                            </div>
                          </div>
                        </div>
                      </div>
                    );
                  })}
                </div>
              )
            ) : (
              /* View 2: Big Map View toàn màn hình */
              <div className="space-y-4">
                <RoommateBigMap
                  posts={filteredPosts}
                  mapArea={mapArea}
                  onPostClick={(post) => navigate(`/roommates/${post.id}`)}
                  height="calc(100vh - 200px)"
                />
              </div>
            )}
          </div>
        </div>
      </div>

      {/* Modal popup bản đồ quét bán kính tìm bạn ở ghép */}
      <Modal
        title={
          <div className="flex items-center gap-2.5 text-stay-text">
            <div className="w-8 h-8 rounded-lg bg-stay-primary-subtle text-stay-primary flex items-center justify-center">
              <Compass className="w-4.5 h-4.5 text-stay-primary" />
            </div>
            <div>
              <div className="font-bold text-sm text-stay-text">Quét Bán Kính Khu Vực Tìm Bạn Ở Ghép</div>
              <div className="text-[11px] text-stay-text-muted font-normal">
                Kéo tâm hoặc thay đổi bán kính để lọc các bài đăng tìm bạn quanh khu vực bạn muốn
              </div>
            </div>
          </div>
        }
        open={isMapModalOpen}
        onCancel={() => setIsMapModalOpen(false)}
        width={840}
        destroyOnClose
        centered
        footer={
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-2">
              <span className="text-xs text-stay-text-secondary">
                Bán kính: <strong>{tempMapArea?.radiusKm || 3} km</strong> • Tìm thấy{' '}
                <strong className="text-stay-primary font-bold">{previewMatchingCount}</strong> bài đăng trong vùng quét
              </span>
              {mapArea && (
                <Button
                  danger
                  type="text"
                  size="small"
                  onClick={() => {
                    setMapArea(null);
                    setTempMapArea(null);
                    setIsMapModalOpen(false);
                  }}
                  className="text-xs font-medium ml-2"
                >
                  Xóa bộ lọc
                </Button>
              )}
            </div>
            <div className="flex items-center gap-2">
              <Button onClick={() => setIsMapModalOpen(false)} className="text-xs font-medium">
                Hủy bỏ
              </Button>
              <Button
                type="primary"
                onClick={() => {
                  setMapArea(tempMapArea || { latitude: 21.0366, longitude: 105.7828, radiusKm: 3 });
                  setIsMapModalOpen(false);
                }}
                className="bg-stay-primary hover:bg-stay-primary-hover text-xs font-semibold text-white px-5"
              >
                Áp dụng bộ lọc ({previewMatchingCount})
              </Button>
            </div>
          </div>
        }
      >
        <div className="py-2">
          <SearchAreaMapPicker
            value={tempMapArea || { latitude: 21.0366, longitude: 105.7828, radiusKm: 3 }}
            onChange={(val) => setTempMapArea(val)}
            height={440}
            markers={allPosts
              .filter((p) => (p.latitude && p.longitude) || (p.room?.latitude && p.room?.longitude))
              .map((p) => ({
                id: p.id,
                latitude: Number(p.latitude ?? p.room?.latitude),
                longitude: Number(p.longitude ?? p.room?.longitude),
                title: p.title,
                sharePrice: p.sharePrice,
                authorName: p.author?.fullName,
                roomAddress: p.areaName || p.district || p.room?.addressDetail,
              }))}
            onMarkerClick={(id) => {
              setIsMapModalOpen(false);
              navigate(`/roommates/${id}`);
            }}
          />
        </div>
      </Modal>
    </div>
  );
};
