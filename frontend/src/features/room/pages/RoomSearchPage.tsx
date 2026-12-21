import React, { useState, useEffect, useCallback } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { Select, Pagination, Empty, Spin } from 'antd';
import {
  LayoutGrid,
  Map as MapIcon,
} from 'lucide-react';
import { Room } from '@/shared/types/landlord';
import { publicRoomService, PublicRoomSearchRequest } from '../services/publicRoomService';
import { RoomCard, RoomFilterSidebar, RoomFilterValues, RoomBigMap, DrawZoneModal } from '../components';
import { circleZonesToGeoZones, PublicRoomItem } from '../types/roomSearch';

export type { PublicRoomItem };

const DEFAULT_FILTER_VALUES: RoomFilterValues = {
  keyword: '',
  district: 'ALL',
  minPrice: 0,
  maxPrice: 15000000,
  minArea: 15,
  maxArea: 80,
  zones: [],
};

const SORT_OPTIONS = [
  { value: 'id_desc', label: 'Mới nhất' },
  { value: 'price_asc', label: 'Giá tăng dần' },
  { value: 'price_desc', label: 'Giá giảm dần' },
  { value: 'area_desc', label: 'Diện tích lớn nhất' },
];

export const RoomSearchPage: React.FC = () => {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();

  // Chế độ xem: grid thẻ phòng hoặc bản đồ lớn
  const [viewMode, setViewMode] = useState<'grid' | 'map'>('grid');

  // Bộ lọc tìm kiếm (khởi tạo từ query params nếu đi từ trang Landing)
  const [filterValues, setFilterValues] = useState<RoomFilterValues>(() => {
    const keyword = searchParams.get('keyword') || '';
    const provinceParam = searchParams.get('provinceId');
    const provinceId = provinceParam && !Number.isNaN(Number(provinceParam))
      ? Number(provinceParam)
      : undefined;
    return {
      ...DEFAULT_FILTER_VALUES,
      keyword,
      provinceId,
    };
  });

  // Sắp xếp
  const [sortKey, setSortKey] = useState<string>('id_desc');

  // Phân trang
  const [page, setPage] = useState<number>(0);
  const [size, setSize] = useState<number>(12);
  const [totalElements, setTotalElements] = useState<number>(0);

  // Dữ liệu danh sách phòng
  const [rooms, setRooms] = useState<Room[]>([]);
  const [isLoading, setIsLoading] = useState<boolean>(false);

  // Modal khoanh vùng không gian bản đồ
  const [isDrawModalOpen, setIsDrawModalOpen] = useState<boolean>(false);

  // Gọi API tìm kiếm phòng từ Backend
  const fetchRooms = useCallback(async () => {
    setIsLoading(true);

    let sortBy = 'id';
    let sortDirection: 'asc' | 'desc' = 'desc';

    if (sortKey === 'price_asc') {
      sortBy = 'listedPrice';
      sortDirection = 'asc';
    } else if (sortKey === 'price_desc') {
      sortBy = 'listedPrice';
      sortDirection = 'desc';
    } else if (sortKey === 'area_desc') {
      sortBy = 'area';
      sortDirection = 'desc';
    }

    const isMapMode = viewMode === 'map';

    const req: PublicRoomSearchRequest = {
      keyword: filterValues.keyword.trim() || undefined,
      district: filterValues.district !== 'ALL' ? filterValues.district : undefined,
      provinceId: filterValues.provinceId,
      wardId: filterValues.wardId,
      minPrice: filterValues.minPrice !== undefined && filterValues.minPrice > 0 ? filterValues.minPrice : undefined,
      maxPrice: filterValues.maxPrice !== undefined && filterValues.maxPrice < 15000000 ? filterValues.maxPrice : undefined,
      minArea: filterValues.minArea !== undefined && filterValues.minArea > 15 ? filterValues.minArea : undefined,
      maxArea: filterValues.maxArea !== undefined && filterValues.maxArea < 80 ? filterValues.maxArea : undefined,
      amenities:
        filterValues.amenities && filterValues.amenities.length > 0
          ? filterValues.amenities
          : undefined,
      zones:
        filterValues.zones.length > 0
          ? circleZonesToGeoZones(filterValues.zones)
          : undefined,
      page: isMapMode ? 0 : page,
      size: isMapMode ? 1000 : size, // Ở chế độ bản đồ: Lấy tất cả phòng không phân trang
      sortBy,
      sortDirection,
    };

    try {
      const res = await publicRoomService.searchRooms(req);
      if (res) {
        const pageData = res;
        const fetchedItems = pageData.items || [];
        setTotalElements(pageData.totalElements || 0);
        setRooms(fetchedItems);
      }
    } catch {
      setRooms([]);
      setTotalElements(0);
    } finally {
      setIsLoading(false);
    }
  }, [filterValues, page, size, sortKey, viewMode]);

  useEffect(() => {
    fetchRooms();
  }, [fetchRooms]);

  const handleFilterChange = (updates: Partial<RoomFilterValues>) => {
    setFilterValues((prev) => ({ ...prev, ...updates }));
    setPage(0); // Reset về trang 1 khi đổi bộ lọc
  };

  const handleResetFilters = () => {
    setFilterValues(DEFAULT_FILTER_VALUES);
    setPage(0);
  };

  const handleApplyZones = (newZones: typeof filterValues.zones) => {
    setFilterValues((prev) => ({ ...prev, zones: newZones }));
    setPage(0);
    setIsDrawModalOpen(false);
  };

  return (
    <div className="min-h-screen bg-stay-bg py-6 px-4 sm:px-6 lg:px-8">
      <div className="max-w-7xl mx-auto space-y-6">


        {/* Thanh tiêu đề trang & Công cụ chuyển đổi View Mode */}
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 pb-3 border-b border-stay-border">
          <div>
            <h1 className="text-xl sm:text-2xl font-bold text-stay-text tracking-tight m-0">
              Tìm Phòng Trọ
            </h1>
            <p className="text-xs text-stay-text-secondary m-0 mt-1">
              {totalElements} phòng trọ phù hợp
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

            {/* Chuyển đổi View: Grid Card 🔲 vs Big Map 🗺️ */}
            <div className="h-10 bg-stay-card-bg border border-stay-border rounded-xl p-1 flex items-center shadow-xs">
              <button
                type="button"
                onClick={() => setViewMode('grid')}
                className={`flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-semibold transition cursor-pointer ${viewMode === 'grid'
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
                className={`flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-semibold transition cursor-pointer ${viewMode === 'map'
                  ? 'bg-stay-primary text-white shadow-xs'
                  : 'text-stay-text-secondary hover:text-stay-text'
                  }`}
              >
                <MapIcon className="w-4 h-4" />
                <span className="hidden md:inline">Bản đồ</span>
              </button>
            </div>
          </div>
        </div>

        {/* Bố cục 2 Cột: Cột trái (Sidebar Bộ lọc) + Cột phải (Kết quả / Bản đồ) */}
        <div className="flex flex-col lg:flex-row gap-6 items-start">
          {/* Cột trái: Sidebar bộ lọc */}
          <div className="w-full lg:w-[340px] xl:w-[360px] shrink-0 lg:sticky lg:top-20 z-10">
            <RoomFilterSidebar
              values={filterValues}
              onChange={handleFilterChange}
              onReset={handleResetFilters}
              onOpenDrawModal={() => setIsDrawModalOpen(true)}
            />
          </div>

          {/* Cột phải: Danh sách Cards hoặc Big Map */}
          <div className="flex-1 w-full min-w-0">
            {isLoading ? (
              <div className="flex flex-col items-center justify-center py-24 bg-stay-card-bg border border-stay-border rounded-2xl">
                <Spin size="large" />
                <p className="text-xs text-stay-text-secondary mt-3 m-0">Đang tìm kiếm phòng trọ phù hợp...</p>
              </div>
            ) : viewMode === 'grid' ? (
              /* View 1: Danh sách Cards lưới */
              <div className="space-y-6">
                {rooms.length === 0 ? (
                  <div className="bg-stay-card-bg border border-stay-border rounded-2xl py-16 px-4 text-center">
                    <Empty
                      description={
                        <div className="space-y-1">
                          <p className="text-sm font-bold text-stay-text m-0">
                            Không tìm thấy phòng trọ phù hợp
                          </p>
                          <p className="text-xs text-stay-text-secondary m-0">
                            Hãy thử nới lỏng mức giá, khoảng cách hoặc bỏ các tiện ích lọc bớt.
                          </p>
                        </div>
                      }
                    />
                    <button
                      onClick={handleResetFilters}
                      className="mt-4 px-4 py-2 bg-stay-primary text-white text-xs font-semibold rounded-xl hover:bg-stay-primary-hover transition cursor-pointer shadow-sm"
                    >
                      Đặt lại bộ lọc
                    </button>
                  </div>
                ) : (
                  <>
                    <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-5">
                      {rooms.map((room) => (
                        <RoomCard
                          key={room.id}
                          room={room}
                          onViewDetail={(id) => navigate(`/rooms/${id}`)}
                        />
                      ))}
                    </div>

                    {/* Phân trang chuẩn Ant Design */}
                    {totalElements > size && (
                      <div className="flex justify-center pt-4">
                        <Pagination
                          current={page + 1}
                          pageSize={size}
                          total={totalElements}
                          showSizeChanger
                          pageSizeOptions={['9', '12', '18', '24']}
                          showTotal={(total) => `Tổng ${total} phòng trọ`}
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
                <RoomBigMap
                  rooms={rooms}
                  zones={filterValues.zones}
                  onRoomClick={(r) => navigate(`/rooms/${r.id}`)}
                  height="calc(100vh - 200px)"
                />
              </div>
            )}
          </div>
        </div>
      </div>

      {/* Modal Khoanh Vùng Bán Kính Trên Bản Đồ */}
      <DrawZoneModal
        open={isDrawModalOpen}
        initialZones={filterValues.zones}
        onCancel={() => setIsDrawModalOpen(false)}
        onApply={handleApplyZones}
      />
    </div>
  );
};

export default RoomSearchPage;
