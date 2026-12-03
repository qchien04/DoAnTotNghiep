import React, { useState, useEffect, useMemo } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Input, Select, Avatar } from 'antd';
import { Search, ArrowRight, MapPin } from 'lucide-react';
import { Room } from '@/shared/types/landlord';
import { RoommatePost } from '@/shared/types/tenant';
import { RoomCard } from '@/features/room/components/RoomCard';
import { publicRoomService } from '@/features/room/services/publicRoomService';
import { publicLandlordService, PublicLandlord } from '@/features/landlords/services/publicLandlordService';
import { tenantService } from '@/shared/services/tenantService';
import { VerifiedLandlordBadge } from '@/shared/components/VerifiedLandlordBadge';
import { getProvinces } from '@/shared/constants/vietnamLocations';
import { useAuthStore } from '@/stores/useAuthStore';

const QUICK_CITIES = [
  { id: 1, label: 'Hà Nội' },
  { id: 79, label: 'TP. Hồ Chí Minh' },
  { id: 48, label: 'Đà Nẵng' },
];

const formatPriceShort = (price?: number | null): string => {
  const num = Number(price || 0);
  if (num <= 0) return 'Thỏa thuận';
  if (num >= 1000000) {
    return `${(num / 1000000).toFixed(1).replace(/\.0$/, '')} tr/tháng`;
  }
  return `${num.toLocaleString('vi-VN')} đ/tháng`;
};

export const HomePage: React.FC = () => {
  const navigate = useNavigate();
  const { isAuthenticated, user } = useAuthStore();

  const [keyword, setKeyword] = useState('');
  const [selectedProvinceId, setSelectedProvinceId] = useState<number | undefined>(undefined);

  const [rooms, setRooms] = useState<Room[]>([]);
  const [posts, setPosts] = useState<RoommatePost[]>([]);
  const [landlords, setLandlords] = useState<PublicLandlord[]>([]);
  const [loading, setLoading] = useState<boolean>(true);

  const provinceOptions = useMemo(
    () => getProvinces().map((p) => ({ value: p.id, label: p.name })),
    [],
  );

  useEffect(() => {
    let active = true;

    const loadData = async () => {
      setLoading(true);
      const [roomRes, postRes, landlordRes] = await Promise.allSettled([
        publicRoomService.searchRooms({
          page: 0,
          size: 6,
          sortBy: 'id',
          sortDirection: 'desc',
        }),
        tenantService.searchPosts({ page: 0, size: 3 }),
        publicLandlordService.searchLandlords({ page: 0, size: 4 }),
      ]);

      if (!active) return;

      if (roomRes.status === 'fulfilled' && roomRes.value) {
        setRooms(roomRes.value.items || []);
      }
      if (postRes.status === 'fulfilled' && postRes.value) {
        setPosts(postRes.value.items || []);
      }
      if (landlordRes.status === 'fulfilled' && landlordRes.value) {
        setLandlords(landlordRes.value.items || []);
      }
      setLoading(false);
    };

    loadData();
    return () => {
      active = false;
    };
  }, []);

  const handleSearch = (e: React.FormEvent) => {
    e.preventDefault();
    const params = new URLSearchParams();
    if (keyword.trim()) {
      params.set('keyword', keyword.trim());
    }
    if (selectedProvinceId) {
      params.set('provinceId', String(selectedProvinceId));
    }
    const qs = params.toString();
    navigate(qs ? `/rooms?${qs}` : '/rooms');
  };

  const landlordTargetPath =
    isAuthenticated && user?.role === 'ROLE_LANDLORD' ? '/landlord/rooms' : '/register';

  return (
    <div className="bg-stay-bg-app text-stay-text">
      {/* Search Hero */}
      <section className="bg-stay-card-bg border-b border-stay-border">
        <div className="max-w-4xl mx-auto px-4 sm:px-6 lg:px-8 py-12 sm:py-16 text-center space-y-6">
          <h1 className="text-2xl sm:text-4xl font-semibold tracking-tight text-stay-text m-0">
            Tìm phòng trọ &amp; bạn ở ghép
          </h1>

          <form
            onSubmit={handleSearch}
            className="bg-stay-bg-app border border-stay-border rounded-xl p-1.5 flex flex-col sm:flex-row items-stretch sm:items-center gap-2 text-left"
          >
            <div className="flex-1 min-w-0">
              <Input
                value={keyword}
                onChange={(e) => setKeyword(e.target.value)}
                placeholder="Tên đường, quận, khu vực..."
                prefix={<Search className="w-4 h-4 text-stay-text-muted" />}
                variant="borderless"
                allowClear
                className="h-10 text-[14px]"
              />
            </div>

            <div className="hidden sm:block w-px h-6 bg-stay-border shrink-0" />

            <div className="sm:w-48 shrink-0">
              <Select
                value={selectedProvinceId}
                onChange={(val) => setSelectedProvinceId(val)}
                options={provinceOptions}
                placeholder="Tỉnh / Thành phố"
                allowClear
                showSearch
                optionFilterProp="label"
                variant="borderless"
                className="w-full h-10"
              />
            </div>

            <button
              type="submit"
              className="h-10 px-6 rounded-lg bg-stay-primary hover:bg-stay-primary-hover text-white text-[14px] font-medium transition-colors shrink-0 cursor-pointer"
            >
              Tìm phòng
            </button>
          </form>

          <div className="flex flex-wrap items-center justify-center gap-x-5 gap-y-2 text-[13px] text-stay-text-secondary">
            {QUICK_CITIES.map((city) => (
              <Link
                key={city.id}
                to={`/rooms?provinceId=${city.id}`}
                className="hover:text-stay-primary transition-colors"
              >
                {city.label}
              </Link>
            ))}
            <span className="text-stay-border">·</span>
            <Link to="/roommates" className="hover:text-stay-primary transition-colors">
              Ở ghép
            </Link>
            <Link to="/landlords" className="hover:text-stay-primary transition-colors">
              Chủ trọ
            </Link>
          </div>
        </div>
      </section>

      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-10 space-y-12">
        {/* Phòng mới */}
        <section className="space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="text-lg sm:text-xl font-semibold text-stay-text m-0">
              Phòng mới đăng
            </h2>
            <Link
              to="/rooms"
              className="text-[13px] font-medium text-stay-primary hover:text-stay-primary-hover inline-flex items-center gap-1"
            >
              <span>Xem tất cả</span>
              <ArrowRight className="w-3.5 h-3.5" />
            </Link>
          </div>

          {loading ? (
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-5">
              {Array.from({ length: 3 }).map((_, idx) => (
                <div
                  key={idx}
                  className="bg-stay-card-bg border border-stay-border rounded-2xl overflow-hidden animate-pulse"
                >
                  <div className="h-48 bg-stay-border-subtle" />
                  <div className="p-4 space-y-2.5">
                    <div className="h-4 w-3/4 bg-stay-border-subtle rounded" />
                    <div className="h-3 w-1/2 bg-stay-border-subtle rounded" />
                  </div>
                </div>
              ))}
            </div>
          ) : rooms.length > 0 ? (
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-5">
              {rooms.map((room) => (
                <RoomCard key={room.id} room={room} />
              ))}
            </div>
          ) : (
            <div className="bg-stay-card-bg border border-stay-border rounded-xl py-10 px-4 text-center text-[14px] text-stay-text-secondary">
              Chưa có phòng nào đang mở.{' '}
              <Link to="/rooms" className="text-stay-primary font-medium">
                Đến trang tìm phòng
              </Link>
            </div>
          )}
        </section>

        {/* Tin ở ghép */}
        {posts.length > 0 && (
          <section className="space-y-4">
            <div className="flex items-center justify-between">
              <h2 className="text-lg sm:text-xl font-semibold text-stay-text m-0">
                Tìm bạn ở ghép
              </h2>
              <Link
                to="/roommates"
                className="text-[13px] font-medium text-stay-primary hover:text-stay-primary-hover inline-flex items-center gap-1"
              >
                <span>Xem tất cả</span>
                <ArrowRight className="w-3.5 h-3.5" />
              </Link>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
              {posts.map((post) => (
                <Link
                  key={post.id}
                  to={`/roommates/${post.id}`}
                  className="group bg-stay-card-bg border border-stay-border hover:border-stay-primary/60 rounded-xl p-4 flex flex-col justify-between gap-3 transition-colors"
                >
                  <div className="space-y-1.5">
                    <h3 className="text-[15px] font-medium text-stay-text group-hover:text-stay-primary transition-colors line-clamp-2 m-0">
                      {post.title}
                    </h3>
                    <p className="text-[13px] text-stay-text-secondary flex items-center gap-1 m-0 truncate">
                      <MapPin className="w-3.5 h-3.5 text-stay-text-muted shrink-0" />
                      <span className="truncate">{post.areaName || post.district || 'Chưa rõ'}</span>
                    </p>
                  </div>

                  <div className="pt-3 border-t border-stay-border-subtle flex items-center justify-between gap-2 text-[13px]">
                    <div className="flex items-center gap-2 min-w-0">
                      <Avatar
                        src={post.author?.avatarUrl}
                        size={22}
                        className="bg-stay-primary-subtle text-stay-primary text-xs shrink-0"
                      >
                        {post.author?.fullName?.charAt(0)?.toUpperCase() || 'U'}
                      </Avatar>
                      <span className="text-stay-text-secondary truncate">
                        {post.author?.fullName || 'Thành viên'}
                      </span>
                    </div>
                    <span className="font-semibold text-stay-text tabular-nums shrink-0">
                      {formatPriceShort(post.sharePrice)}
                    </span>
                  </div>
                </Link>
              ))}
            </div>
          </section>
        )}

        {/* Chủ trọ */}
        {landlords.length > 0 && (
          <section className="space-y-4">
            <div className="flex items-center justify-between">
              <h2 className="text-lg sm:text-xl font-semibold text-stay-text m-0">
                Chủ trọ
              </h2>
              <Link
                to="/landlords"
                className="text-[13px] font-medium text-stay-primary hover:text-stay-primary-hover inline-flex items-center gap-1"
              >
                <span>Xem tất cả</span>
                <ArrowRight className="w-3.5 h-3.5" />
              </Link>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
              {landlords.map((item) => (
                <Link
                  key={item.id}
                  to={`/landlords/${item.id}`}
                  className="group bg-stay-card-bg border border-stay-border hover:border-stay-primary/60 rounded-xl p-4 flex items-center gap-3 transition-colors"
                >
                  <Avatar
                    src={item.avatarUrl}
                    size={40}
                    className="bg-stay-primary-subtle text-stay-primary font-medium shrink-0"
                  >
                    {item.fullName?.charAt(0)?.toUpperCase() || 'C'}
                  </Avatar>
                  <div className="min-w-0 flex-1">
                    <div className="flex items-center gap-1">
                      <p className="text-[14px] font-medium text-stay-text group-hover:text-stay-primary transition-colors truncate m-0">
                        {item.fullName}
                      </p>
                      {item.verified && (
                        <VerifiedLandlordBadge size="sm" showText={false} className="shrink-0" />
                      )}
                    </div>
                    <p className="text-xs text-stay-text-secondary mt-0.5 mb-0 tabular-nums">
                      {item.availableRoomsCount} phòng trống
                    </p>
                  </div>
                </Link>
              ))}
            </div>
          </section>
        )}

        {/* Single-line landlord footer bar */}
        <div className="border-t border-stay-border pt-6 flex flex-col sm:flex-row sm:items-center justify-between gap-3 text-[14px]">
          <span className="text-stay-text-secondary">Bạn có phòng cho thuê?</span>
          <Link
            to={landlordTargetPath}
            className="font-medium text-stay-primary hover:text-stay-primary-hover inline-flex items-center gap-1"
          >
            <span>
              {isAuthenticated && user?.role === 'ROLE_LANDLORD'
                ? 'Đăng phòng ngay'
                : 'Tạo tài khoản chủ trọ'}
            </span>
            <ArrowRight className="w-4 h-4" />
          </Link>
        </div>
      </div>
    </div>
  );
};
