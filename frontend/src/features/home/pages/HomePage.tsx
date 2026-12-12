import React, { useEffect, useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Input, Select } from 'antd';
import { ArrowRight, FileText, MapPin, Search, Users } from 'lucide-react';
import { publicRoomService } from '@/features/room/services/publicRoomService';
import { RoomCard } from '@/features/room/components/RoomCard';
import { Room } from '@/shared/types/landlord';
import { getProvinces } from '@/shared/constants/vietnamLocations';
import { useAuthStore } from '@/stores/useAuthStore';

const PRODUCT_PILLARS = [
  {
    icon: MapPin,
    title: 'Tìm phòng trực quan theo khu vực',
    description:
      'Lọc phòng trống theo mức giá, diện tích, tiện ích và khoanh vùng trực tiếp trên bản đồ trước khi hẹn xem.',
  },
  {
    icon: Users,
    title: 'Kết nối bạn ở ghép phù hợp',
    description:
      'Đăng tin tìm người ở cùng hoặc tham gia nhóm có sẵn, trao đổi rõ ràng về chi phí và thói quen sinh hoạt.',
  },
  {
    icon: FileText,
    title: 'Hợp đồng và hóa đơn minh bạch',
    description:
      'Lưu giữ thông tin hợp đồng, đơn giá dịch vụ và hóa đơn điện nước hàng tháng ngay trên tài khoản cá nhân.',
  },
];

export const HomePage: React.FC = () => {
  const navigate = useNavigate();
  const { isAuthenticated, user } = useAuthStore();

  const [keyword, setKeyword] = useState('');
  const [selectedProvinceId, setSelectedProvinceId] = useState<number | undefined>(undefined);
  const [latestRooms, setLatestRooms] = useState<Room[]>([]);
  const [loadingRooms, setLoadingRooms] = useState(true);

  const provinces = useMemo(() => getProvinces(), []);

  useEffect(() => {
    let mounted = true;
    const fetchLatestRooms = async () => {
      setLoadingRooms(true);
      try {
        const res = await publicRoomService.searchRooms({
          page: 0,
          size: 6,
          sortBy: 'id',
          sortDirection: 'desc',
        });
        if (mounted) {
          setLatestRooms(res?.items || []);
        }
      } catch {
        if (mounted) {
          setLatestRooms([]);
        }
      } finally {
        if (mounted) {
          setLoadingRooms(false);
        }
      }
    };
    fetchLatestRooms();
    return () => {
      mounted = false;
    };
  }, []);

  const handleHeroSearch = () => {
    const params = new URLSearchParams();
    if (keyword.trim()) {
      params.set('keyword', keyword.trim());
    }
    if (selectedProvinceId) {
      params.set('provinceId', String(selectedProvinceId));
    }
    const query = params.toString();
    navigate(query ? `/rooms?${query}` : '/rooms');
  };

  const handleManageEntry = () => {
    if (isAuthenticated && user?.role === 'ROLE_LANDLORD') {
      navigate('/landlord/rooms');
      return;
    }
    if (isAuthenticated) {
      navigate('/tenant/posts');
      return;
    }
    navigate('/register');
  };

  return (
    <div className="bg-stay-bg text-stay-text">
      {/* 1. Hero — Giới thiệu ngắn gọn + tìm kiếm nhanh + ảnh không gian thực tế */}
      <section className="bg-stay-bg border-b border-stay-border py-14 lg:py-20">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-10 lg:gap-14 items-center">
            <div className="lg:col-span-6">
              <h1 className="text-3xl sm:text-[42px] font-bold text-stay-text tracking-tight leading-[1.18]">
                Tìm phòng trọ và bạn ở ghép dễ dàng.
              </h1>
              <p className="mt-5 text-base text-stay-text-secondary leading-relaxed max-w-xl">
                Tra cứu phòng trống theo khu vực, kết nối người ở ghép cùng nhu cầu và theo dõi hợp
                đồng, hóa đơn hàng tháng trên một nền tảng.
              </p>

              <div className="mt-8 rounded-xl border border-stay-border bg-stay-card-bg p-2 flex flex-col sm:flex-row gap-2">
                <Select
                  showSearch
                  allowClear
                  placeholder="Tỉnh / Thành phố"
                  optionFilterProp="label"
                  value={selectedProvinceId}
                  onChange={(val) => setSelectedProvinceId(val)}
                  options={provinces.map((p) => ({ value: p.id, label: p.name }))}
                  style={{ height: 44 }}
                  className="w-full sm:w-48"
                />
                <Input
                  prefix={<Search className="w-4 h-4 text-stay-text-muted" />}
                  placeholder="Khu vực, tên đường..."
                  value={keyword}
                  onChange={(e) => setKeyword(e.target.value)}
                  onPressEnter={handleHeroSearch}
                  style={{ height: 44 }}
                  className="flex-1 rounded-lg border-stay-border"
                />
                <button
                  type="button"
                  onClick={handleHeroSearch}
                  className="h-11 px-6 rounded-lg bg-stay-primary text-white text-base font-medium hover:opacity-95 transition-opacity shrink-0 cursor-pointer"
                >
                  Tìm phòng
                </button>
              </div>

              <div className="mt-6 flex flex-wrap items-center gap-6 text-base">
                <button
                  type="button"
                  onClick={() => navigate('/rooms')}
                  className="inline-flex items-center gap-1.5 font-medium text-stay-primary hover:underline cursor-pointer"
                >
                  Xem phòng trống
                  <ArrowRight className="w-4 h-4" />
                </button>
                <button
                  type="button"
                  onClick={() => navigate('/roommates')}
                  className="font-medium text-stay-text-secondary hover:text-stay-text cursor-pointer"
                >
                  Tìm người ở ghép
                </button>
              </div>
            </div>

            <div className="lg:col-span-6">
              <div className="rounded-2xl border border-stay-border overflow-hidden aspect-[4/3] bg-stay-card-bg">
                <img
                  src="/images/hero-studio.jpg"
                  alt="Không gian phòng trọ sạch sẽ và đầy đủ ánh sáng trên Roomi"
                  className="w-full h-full object-cover"
                />
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* 2. Giới thiệu 3 tính năng chính */}
      <section className="bg-stay-card-bg border-b border-stay-border py-16">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <h2 className="text-2xl sm:text-3xl font-bold text-stay-text tracking-tight">
            Roomi hỗ trợ trọn vẹn việc thuê và cho thuê
          </h2>

          <div className="mt-10 grid grid-cols-1 md:grid-cols-3 gap-8 lg:gap-12">
            {PRODUCT_PILLARS.map((item) => {
              const Icon = item.icon;
              return (
                <div key={item.title}>
                  <Icon className="w-6 h-6 text-stay-primary" />
                  <h3 className="mt-4 text-lg font-semibold text-stay-text">{item.title}</h3>
                  <p className="mt-2 text-base text-stay-text-secondary leading-relaxed">
                    {item.description}
                  </p>
                </div>
              );
            })}
          </div>
        </div>
      </section>

      {/* 3. Danh sách phòng mới đăng */}
      <section className="bg-stay-bg border-b border-stay-border py-16">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-4">
            <div>
              <h2 className="text-2xl sm:text-3xl font-bold text-stay-text tracking-tight">
                Phòng mới đăng
              </h2>
              <p className="mt-2 text-base text-stay-text-secondary">
                Các phòng đang mở cho thuê gần đây trên hệ thống.
              </p>
            </div>
            <button
              type="button"
              onClick={() => navigate('/rooms')}
              className="inline-flex items-center gap-1.5 text-base font-medium text-stay-primary hover:underline cursor-pointer shrink-0"
            >
              Xem tất cả
              <ArrowRight className="w-4 h-4" />
            </button>
          </div>

          {loadingRooms ? (
            <div className="mt-8 grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
              {[1, 2, 3].map((item) => (
                <div
                  key={item}
                  className="h-72 rounded-xl border border-stay-border bg-stay-card-bg animate-pulse"
                />
              ))}
            </div>
          ) : latestRooms.length > 0 ? (
            <div className="mt-8 grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
              {latestRooms.map((room) => (
                <RoomCard key={room.id} room={room} />
              ))}
            </div>
          ) : (
            <div className="mt-8 rounded-xl border border-stay-border bg-stay-card-bg p-10 text-center">
              <p className="text-base text-stay-text-secondary">
                Hiện chưa có phòng nào được hiển thị. Bạn có thể mở trang tìm phòng để lọc theo khu vực khác.
              </p>
            </div>
          )}
        </div>
      </section>

      {/* 4. CTA cuối trang */}
      <section className="bg-stay-card-bg py-16">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 flex flex-col md:flex-row md:items-center justify-between gap-6">
          <div className="max-w-xl">
            <h2 className="text-2xl font-bold text-stay-text tracking-tight">
              Bắt đầu tìm phòng hoặc quản lý khu trọ ngay hôm nay
            </h2>
            <p className="mt-2 text-base text-stay-text-secondary">
              Tạo tài khoản miễn phí để tìm phòng, đăng tin ở ghép và quản lý hợp đồng cho thuê.
            </p>
          </div>

          <div className="flex flex-wrap items-center gap-3 shrink-0">
            <button
              type="button"
              onClick={() => navigate('/rooms')}
              className="h-11 px-6 rounded-lg bg-stay-primary text-white text-base font-medium hover:opacity-95 transition-opacity cursor-pointer"
            >
              Khám phá phòng trọ
            </button>
            <button
              type="button"
              onClick={handleManageEntry}
              className="h-11 px-6 rounded-lg border border-stay-border bg-stay-bg text-stay-text text-base font-medium hover:border-stay-primary transition-colors cursor-pointer"
            >
              {isAuthenticated ? 'Vào trang quản lý' : 'Đăng ký tài khoản'}
            </button>
          </div>
        </div>
      </section>
    </div>
  );
};

export default HomePage;
