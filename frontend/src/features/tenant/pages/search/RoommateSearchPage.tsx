import React, { useState, useMemo } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Modal, Button, Select, Pagination, Empty, Spin } from 'antd';
import {
  PlusCircle,
  LayoutGrid,
  Map as MapIcon,
} from 'lucide-react';
import { useRoommatePosts } from '@/shared/hooks';
import { SearchAreaMapPicker, SearchAreaValue } from '@/shared/components';
import { RoommatePostCard } from '../../components/RoommatePostCard';
import { RoommateBigMap } from './components/RoommateBigMap';
import {
  RoommateFilterSidebar,
  RoommateFilterValues,
} from './components/RoommateFilterSidebar';
import {
  getProvinces,
  getWardsByProvinceId,
} from '@/shared/constants/vietnamLocations';

const DEFAULT_FILTER_VALUES: RoommateFilterValues = {
  keyword: '',
  provinceId: undefined,
  wardId: undefined,
  minPrice: undefined,
  maxPrice: undefined,
  roomFilter: 'ALL',
  gender: 'ALL',
  noSmokingOnly: false,
  petFriendlyOnly: false,
  mapArea: null,
};

const SORT_OPTIONS = [
  { value: 'id_desc', label: 'Mới nhất' },
  { value: 'price_asc', label: 'Giá tăng dần' },
  { value: 'price_desc', label: 'Giá giảm dần' },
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

export const RoommateSearchPage: React.FC = () => {
  const navigate = useNavigate();
  const [viewMode, setViewMode] = useState<'grid' | 'map'>('grid');
  const [filterValues, setFilterValues] = useState<RoommateFilterValues>(DEFAULT_FILTER_VALUES);
  const [sortKey, setSortKey] = useState<string>('id_desc');
  const [page, setPage] = useState<number>(0);
  const [size, setSize] = useState<number>(12);
  const [isMapModalOpen, setIsMapModalOpen] = useState<boolean>(false);
  const [tempMapArea, setTempMapArea] = useState<SearchAreaValue | null>(null);

  const provinces = useMemo(() => getProvinces(), []);
  const availableWards = useMemo(
    () => (filterValues.provinceId ? getWardsByProvinceId(filterValues.provinceId) : []),
    [filterValues.provinceId]
  );

  // Lấy dữ liệu bài đăng từ backend
  const { pageInfo, isLoading } = useRoommatePosts({ size: 200 });
  const allPosts = pageInfo?.items ?? [];

  // Bộ lọc & sắp xếp
  const filteredPosts = useMemo(() => {
    const matched = allPosts.filter((post) => {
      // Từ khóa
      if (filterValues.keyword.trim()) {
        const query = filterValues.keyword.toLowerCase().trim();
        const matchTitle = (post.title || '').toLowerCase().includes(query);
        const matchArea = (post.areaName || '').toLowerCase().includes(query);
        const matchAuthor = (post.author?.fullName || '').toLowerCase().includes(query);
        const matchDesc = (post.description || '').toLowerCase().includes(query);
        if (!matchTitle && !matchArea && !matchAuthor && !matchDesc) return false;
      }

      // Tỉnh / Thành phố
      if (filterValues.provinceId) {
        const provObj = provinces.find((p) => p.id === filterValues.provinceId);
        const provName = provObj ? provObj.name.toLowerCase() : '';
        const matchRoomProv = post.room?.provinceId === filterValues.provinceId;
        const postCity = (post.city || '').toLowerCase();
        const postArea = (post.areaName || '').toLowerCase();
        const postDist = (post.district || '').toLowerCase();

        const matchCity =
          Boolean(provName) &&
          (postCity.includes(provName) ||
            postArea.includes(provName) ||
            postDist.includes(provName));

        const isHanoiFallback =
          filterValues.provinceId === 1 &&
          (postCity.includes('hà nội') ||
            postArea.includes('hà nội') ||
            [
              'cầu giấy',
              'đống đa',
              'hai bà trưng',
              'thanh xuân',
              'nam từ liêm',
              'ba đình',
              'hoàng mai',
              'hà đông',
              'tây hồ',
              'bắc từ liêm',
              'long biên',
            ].some((d) => postDist.includes(d) || postArea.includes(d)));

        const isHcmFallback =
          filterValues.provinceId === 79 &&
          (postCity.includes('hồ chí minh') ||
            postCity.includes('hcm') ||
            postCity.includes('sài gòn') ||
            postArea.includes('hồ chí minh') ||
            postArea.includes('hcm'));

        if (!matchRoomProv && !matchCity && !isHanoiFallback && !isHcmFallback) {
          return false;
        }
      }

      // Phường / Xã
      if (filterValues.wardId) {
        const wardObj = availableWards.find((w) => w.id === filterValues.wardId);
        const wardName = wardObj ? wardObj.name.toLowerCase() : '';
        const matchRoomWard = post.room?.wardId === filterValues.wardId;
        const postDist = (post.district || '').toLowerCase();
        const postArea = (post.areaName || '').toLowerCase();
        const postAddress = (post.room?.addressDetail || '').toLowerCase();

        const matchWardText =
          Boolean(wardName) &&
          (postDist.includes(wardName) ||
            postArea.includes(wardName) ||
            postAddress.includes(wardName));

        if (!matchRoomWard && !matchWardText) {
          return false;
        }
      }

      // Giá share (Từ – Đến)
      if (filterValues.minPrice !== undefined && post.sharePrice < filterValues.minPrice) {
        return false;
      }
      if (filterValues.maxPrice !== undefined && post.sharePrice > filterValues.maxPrice) {
        return false;
      }

      // Loại bài đăng
      if (filterValues.roomFilter === 'HAS_ROOM' && !post.room) return false;
      if (filterValues.roomFilter === 'NO_ROOM' && post.room) return false;

      // Giới tính
      if (filterValues.gender !== 'ALL') {
        const pref = post.genderPreference;
        if (filterValues.gender === 'MALE_ONLY' && pref !== 'MALE_ONLY' && pref !== 'ANY') {
          return false;
        }
        if (filterValues.gender === 'FEMALE_ONLY' && pref !== 'FEMALE_ONLY' && pref !== 'ANY') {
          return false;
        }
      }

      // Tiêu chí sinh hoạt
      if (filterValues.noSmokingOnly && !post.isNoSmoking) return false;
      if (filterValues.petFriendlyOnly && !post.isPetFriendly) return false;

      // Bán kính bản đồ
      if (filterValues.mapArea?.latitude && filterValues.mapArea?.longitude) {
        const rawLat = post.latitude;
        const rawLng = post.longitude;
        if (rawLat == null || rawLng == null) return false;

        const postLat = Number(rawLat);
        const postLng = Number(rawLng);
        if (Number.isNaN(postLat) || Number.isNaN(postLng)) return false;

        const dist = getHaversineDistanceKm(
          Number(filterValues.mapArea.latitude),
          Number(filterValues.mapArea.longitude),
          postLat,
          postLng
        );

        if (dist > Number(filterValues.mapArea.radiusKm)) return false;
      }

      return true;
    });

    if (sortKey === 'price_asc') {
      return [...matched].sort((a, b) => a.sharePrice - b.sharePrice);
    }
    if (sortKey === 'price_desc') {
      return [...matched].sort((a, b) => b.sharePrice - a.sharePrice);
    }
    return matched;
  }, [allPosts, filterValues, provinces, availableWards, sortKey]);

  const paginatedPosts = useMemo(() => {
    const start = page * size;
    return filteredPosts.slice(start, start + size);
  }, [filteredPosts, page, size]);

  // Đếm số bài đăng nằm trong bán kính đang chọn trong modal theo thời gian thực
  const previewMatchingCount = useMemo(() => {
    if (!tempMapArea?.latitude || !tempMapArea?.longitude) return 0;
    return allPosts.filter((post) => {
      const rawLat = post.latitude;
      const rawLng = post.longitude;
      if (rawLat == null || rawLng == null) return false;
      const lat = Number(rawLat);
      const lng = Number(rawLng);
      if (Number.isNaN(lat) || Number.isNaN(lng)) return false;
      const dist = getHaversineDistanceKm(
        Number(tempMapArea.latitude),
        Number(tempMapArea.longitude),
        lat,
        lng
      );
      return dist <= Number(tempMapArea.radiusKm);
    }).length;
  }, [allPosts, tempMapArea]);

  const handleFilterChange = (updates: Partial<RoommateFilterValues>) => {
    setFilterValues((prev) => ({ ...prev, ...updates }));
    setPage(0);
  };

  const handleOpenMapModal = () => {
    setTempMapArea(
      filterValues.mapArea || { latitude: 21.0366, longitude: 105.7828, radiusKm: 3 }
    );
    setIsMapModalOpen(true);
  };

  const handleResetFilters = () => {
    setFilterValues(DEFAULT_FILTER_VALUES);
    setTempMapArea(null);
    setPage(0);
  };

  return (
    <div className="min-h-screen bg-stay-bg py-6 px-4 sm:px-6 lg:px-8">
      <div className="max-w-7xl mx-auto space-y-6">
        {/* Thanh tiêu đề trang & Công cụ sắp xếp / chuyển đổi View Mode */}
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 pb-3 border-b border-stay-border">
          <div>
            <h1 className="text-xl sm:text-2xl font-bold text-stay-text tracking-tight m-0">
              Tìm Bạn Ở Ghép
            </h1>
            <p className="text-xs text-stay-text-secondary m-0 mt-1">
              {filteredPosts.length} bài đăng phù hợp
              {viewMode === 'map' && (
                <span className="ml-2 font-semibold text-stay-match">
                  • Hiển thị toàn bộ trên bản đồ
                </span>
              )}
            </p>
          </div>

          <div className="flex items-center gap-3 flex-wrap">
            {/* Bộ chọn sắp xếp */}
            <Select
              value={sortKey}
              onChange={(val) => {
                setSortKey(val);
                setPage(0);
              }}
              options={SORT_OPTIONS}
              style={{ height: 40 }}
              className="w-44"
            />

            {/* Chuyển đổi View: Danh sách vs Bản đồ */}
            <div className="h-10 bg-stay-card-bg border border-stay-border rounded-xl p-1 flex items-center shadow-xs">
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
              to="/tenant/posts?create=true"
              className="h-10 inline-flex items-center gap-1.5 px-4 rounded-xl text-xs font-semibold bg-stay-primary text-white hover:bg-stay-primary-hover transition-colors shrink-0 shadow-xs"
            >
              <PlusCircle className="w-4 h-4" />
              <span>Đăng bài</span>
            </Link>
          </div>
        </div>

        {/* Bố cục 2 Cột: Cột trái (Sidebar bộ lọc) + Cột phải (Kết quả / Bản đồ) */}
        <div className="flex flex-col lg:flex-row gap-6 items-start">
          {/* Cột trái: Sidebar bộ lọc */}
          <div className="w-full lg:w-[340px] xl:w-[360px] shrink-0 lg:sticky lg:top-20 z-10">
            <RoommateFilterSidebar
              values={filterValues}
              onChange={handleFilterChange}
              onReset={handleResetFilters}
              onOpenMapModal={handleOpenMapModal}
            />
          </div>

          {/* Cột phải: Danh sách kết quả bài đăng hoặc Bản đồ */}
          <div className="flex-1 w-full min-w-0">
            {isLoading ? (
              <div className="flex flex-col items-center justify-center py-24 bg-stay-card-bg border border-stay-border rounded-2xl">
                <Spin size="large" />
                <p className="text-xs text-stay-text-secondary mt-3 m-0">
                  Đang tìm kiếm bài đăng ở ghép phù hợp...
                </p>
              </div>
            ) : viewMode === 'grid' ? (
              /* View 1: Danh sách Cards lưới */
              <div className="space-y-6">
                {filteredPosts.length === 0 ? (
                  <div className="bg-stay-card-bg border border-stay-border rounded-2xl py-16 px-4 text-center">
                    <Empty
                      description={
                        <div className="space-y-1">
                          <p className="text-sm font-bold text-stay-text m-0">
                            Không tìm thấy bài đăng nào phù hợp
                          </p>
                          <p className="text-xs text-stay-text-secondary m-0">
                            Hãy thử nới lỏng mức giá, khoảng cách hoặc từ khóa tìm kiếm.
                          </p>
                        </div>
                      }
                    />
                    <button
                      type="button"
                      onClick={handleResetFilters}
                      className="mt-4 px-4 py-2 bg-stay-primary text-white text-xs font-semibold rounded-xl hover:bg-stay-primary-hover transition cursor-pointer shadow-sm"
                    >
                      Đặt lại bộ lọc
                    </button>
                  </div>
                ) : (
                  <>
                    <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-5">
                      {paginatedPosts.map((post) => (
                        <RoommatePostCard key={post.id} post={post} />
                      ))}
                    </div>

                    {filteredPosts.length > size && (
                      <div className="flex justify-center pt-4">
                        <Pagination
                          current={page + 1}
                          pageSize={size}
                          total={filteredPosts.length}
                          showSizeChanger
                          pageSizeOptions={['9', '12', '18', '24']}
                          showTotal={(total) => `Tổng ${total} bài đăng`}
                          onChange={(p, s) => {
                            setPage(p - 1);
                            setSize(s);
                            window.scrollTo({ top: 120, behavior: 'smooth' });
                          }}
                        />
                      </div>
                    )}
                  </>
                )}
              </div>
            ) : (
              /* View 2: Big Map View toàn màn hình */
              <div className="space-y-4">
                <RoommateBigMap
                  posts={filteredPosts}
                  mapArea={filterValues.mapArea}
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
          <div>
            <div className="font-bold text-sm text-stay-text">
              Khoanh vùng tìm bạn ở ghép trên bản đồ
            </div>
            <div className="text-xs text-stay-text-secondary font-normal mt-0.5">
              Kéo tâm hoặc thay đổi bán kính để lọc các bài đăng quanh khu vực mong muốn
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
              {filterValues.mapArea && (
                <Button
                  danger
                  type="text"
                  size="small"
                  onClick={() => {
                    handleFilterChange({ mapArea: null });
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
                  handleFilterChange({
                    mapArea: tempMapArea || {
                      latitude: 21.0366,
                      longitude: 105.7828,
                      radiusKm: 3,
                    },
                  });
                  setIsMapModalOpen(false);
                }}
                className="bg-stay-primary hover:bg-stay-primary-hover text-xs font-semibold text-white px-5"
              >
                Áp dụng ({previewMatchingCount})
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
              .filter((p) => Boolean(p.latitude && p.longitude))
              .map((p) => ({
                id: p.id,
                latitude: Number(p.latitude),
                longitude: Number(p.longitude),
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
