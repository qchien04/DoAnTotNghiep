import React, { useState, useEffect } from 'react';
import { Link, useParams, useNavigate } from 'react-router-dom';
import {
  MapPin,
  Phone,
  Copy,
  Flag,
  Home,
  MessageSquare,
} from 'lucide-react';
import { Avatar, Image, message } from 'antd';
import { publicRoomService } from '../services/publicRoomService';
import { LeafletMap } from '@/shared/components/ui/LeafletMap';
import { BadWarningBadge, Button, Skeleton } from '@/shared/components';
import { PublicRoomItem } from './RoomSearchPage';
import { formatFullAddress, getProvinceName, getWardName } from '@/shared/constants/vietnamLocations';
import { useAuthStore } from '@/stores/useAuthStore';
import { useFloatingChatStore } from '@/stores/useFloatingChatStore';
import { ReportLandlordModal } from '../components/ReportLandlordModal';

const DEFAULT_ROOM_IMG =
  'https://images.unsplash.com/photo-1522771739844-6a9f6d5f14af?auto=format&fit=crop&w=1200&q=80';

const formatCurrency = (amount?: number | null) => {
  if (amount === undefined || amount === null || Number.isNaN(Number(amount))) return 'Thỏa thuận';
  return `${Number(amount).toLocaleString('vi-VN')} đ`;
};

const getFurnishingLabel = (level?: string) => {
  if (!level) return 'Chưa cập nhật';
  const map: Record<string, string> = {
    FULL: 'Đầy đủ nội thất',
    BASIC: 'Nội thất cơ bản',
    EMPTY: 'Phòng trống',
    NONE: 'Không nội thất',
  };
  return map[level.toUpperCase()] || level;
};

const getRoomStatusLabel = (status?: string) => {
  if (!status) return 'Còn trống';
  const map: Record<string, string> = {
    AVAILABLE: 'Còn trống',
    OCCUPIED: 'Đang có người thuê',
    UNDER_MAINTENANCE: 'Đang bảo trì',
    STOPPED: 'Ngừng cho thuê',
  };
  return map[status.toUpperCase()] || status;
};

export const RoomDetailPage: React.FC = () => {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const { user, isAuthenticated } = useAuthStore();

  const [room, setRoom] = useState<PublicRoomItem | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const [activeIndex, setActiveIndex] = useState(0);
  const [copied, setCopied] = useState(false);
  const [reportModalOpen, setReportModalOpen] = useState(false);

  useEffect(() => {
    if (!id) {
      setIsLoading(false);
      return;
    }

    let cancelled = false;
    setIsLoading(true);
    setActiveIndex(0);

    const mapFoundToItem = (found: any): PublicRoomItem => {
      const priceNum = Number(found.listedPrice || found.price || 0);
      const priceTxt = priceNum > 0 ? `${priceNum.toLocaleString('vi-VN')} đ/tháng` : 'Thỏa thuận';
      const loc =
        found.fullAddress ||
        formatFullAddress(found.addressDetail, found.wardId, found.provinceId) ||
        found.addressDetail ||
        'Chưa cập nhật địa chỉ';

      const images: string[] =
        Array.isArray(found.imageUrls) && found.imageUrls.length > 0
          ? found.imageUrls
          : found.coverImageUrl
            ? [found.coverImageUrl]
            : [DEFAULT_ROOM_IMG];

      return {
        id: found.id,
        title: found.name
          ? `${found.name}${found.buildingName ? ` - ${found.buildingName}` : ''}`
          : `Phòng #${found.id}`,
        buildingName: found.buildingName,
        status: found.status,
        floor: found.floor != null ? Number(found.floor) : undefined,
        maxCapacity: found.maxCapacity != null ? Number(found.maxCapacity) : undefined,
        furnishingLevel: found.furnishingLevel,
        price: priceNum,
        priceDisplay: priceTxt,
        location: loc,
        district: found.ward || getWardName(found.wardId) || found.province || getProvinceName(found.provinceId) || '',
        latitude: found.latitude ? Number(found.latitude) : 21.0285,
        longitude: found.longitude ? Number(found.longitude) : 105.8048,
        area: Number(found.area || 0),
        imageUrl: images[0],
        gallery: images,
        amenities: Array.isArray(found.amenities) ? found.amenities : [],
        description: found.description || '',
        deposit:
          found.standardDeposit != null && Number(found.standardDeposit) > 0
            ? `${Number(found.standardDeposit).toLocaleString('vi-VN')} đ`
            : 'Thỏa thuận',
        services: Array.isArray(found.services) ? found.services : [],
        landlordId: found.landlord?.id ? Number(found.landlord.id) : undefined,
        landlordName: found.landlord?.fullName || 'Chủ trọ Roomi',
        landlordPhone: found.landlord?.phone || '',
        landlordAvatarUrl: found.landlord?.avatarUrl,
        landlordVerified: Boolean(found.landlord?.verified),
        landlordHasBadWarning: Boolean(found.landlord?.hasBadWarning),
        landlordWarningCount: found.landlord?.warningCount,
        landlordWarningNote: found.landlord?.warningNote,
        createdAt: found.createdAt,
      };
    };

    publicRoomService
      .getRoomDetail(id)
      .then((res) => {
        if (cancelled) return;
        setRoom(res ? mapFoundToItem(res) : null);
      })
      .catch(() => {
        if (!cancelled) setRoom(null);
      })
      .finally(() => {
        if (!cancelled) setIsLoading(false);
      });

    return () => {
      cancelled = true;
    };
  }, [id]);

  const handleCopyPhone = () => {
    if (!room?.landlordPhone) return;
    navigator.clipboard.writeText(room.landlordPhone.replace(/\D/g, ''));
    setCopied(true);
    message.success('Đã sao chép số điện thoại chủ nhà!');
    setTimeout(() => setCopied(false), 2000);
  };

  const handleOpenReport = () => {
    if (!room) return;
    if (!isAuthenticated || !user) {
      message.info('Vui lòng đăng nhập để gửi báo xấu chủ trọ.');
      navigate('/login');
      return;
    }
    if (!room.landlordId) {
      message.warning('Không xác định được thông tin chủ trọ của phòng này.');
      return;
    }
    if (Number(user.id) === Number(room.landlordId)) {
      message.warning('Không thể tự báo xấu tài khoản của chính mình.');
      return;
    }
    setReportModalOpen(true);
  };

  const handleStartChat = async () => {
    if (!room?.landlordId) return;
    if (!isAuthenticated || !user) {
      message.info('Vui lòng đăng nhập để nhắn tin với chủ trọ.');
      navigate('/login');
      return;
    }
    if (Number(user.id) === Number(room.landlordId)) {
      message.info('Đây là phòng do chính bạn quản lý.');
      return;
    }
    await useFloatingChatStore
      .getState()
      .openDirectChat(Number(room.landlordId), `Chào anh/chị, mình muốn hỏi thêm về "${room.title}".`);
  };

  if (isLoading) {
    return (
      <div className="min-h-[85vh] bg-stay-bg-app py-6 px-4 sm:px-6 lg:px-8">
        <div className="max-w-6xl mx-auto bg-stay-card-bg rounded-2xl border border-stay-border p-6 sm:p-8">
          <Skeleton active paragraph={{ rows: 10 }} />
        </div>
      </div>
    );
  }

  if (!room) {
    return (
      <div className="min-h-[75vh] bg-stay-bg-app flex items-center justify-center px-4">
        <div className="max-w-md w-full p-6 rounded-2xl bg-stay-card-bg border border-stay-border text-center space-y-4">
          <Home className="w-8 h-8 text-stay-text-muted mx-auto" />
          <div className="space-y-1">
            <h1 className="text-base font-semibold text-stay-text m-0">
              Không tìm thấy thông tin phòng trọ
            </h1>
            <p className="text-[14px] text-stay-text-secondary m-0">
              Phòng này có thể đã được cho thuê hoặc tạm ngừng hiển thị.
            </p>
          </div>
          <Button variant="primary" size="sm" onClick={() => navigate('/rooms')}>
            Quay lại danh sách phòng
          </Button>
        </div>
      </div>
    );
  }

  const galleryImages = room.gallery && room.gallery.length > 0 ? room.gallery : [room.imageUrl];
  const currentImage = galleryImages[activeIndex] || galleryImages[0];
  const canReportLandlord = Boolean(room.landlordId && Number(user?.id) !== Number(room.landlordId));

  // Gom toàn bộ chi phí thuê & dịch vụ vào 1 bảng thống nhất từ services của phòng
  const costRows: { label: string; value: string }[] = [
    {
      label: 'Tiền thuê phòng',
      value: room.price > 0 ? `${formatCurrency(room.price)} / tháng` : 'Thỏa thuận',
    },
    {
      label: 'Tiền đặt cọc',
      value: room.deposit,
    },
  ];

  if (room.services && room.services.length > 0) {
    room.services.forEach((srv) => {
      if (srv.unitPrice != null) {
        costRows.push({
          label: srv.name,
          value: `${Number(srv.unitPrice).toLocaleString('vi-VN')} đ${srv.unit ? ` / ${srv.unit}` : ''}`,
        });
      }
    });
  }

  return (
    <div className="min-h-[85vh] bg-stay-bg-app py-6 px-4 sm:px-6 lg:px-8">
      <div className="max-w-6xl mx-auto">
        {/* MASTER CARD THỐNG NHẤT */}
        <div className="bg-stay-card-bg rounded-2xl border border-stay-border p-5 sm:p-8 space-y-8 shadow-xs">
          {/* TẦNG 1 (7 / 5 cân đối): Ảnh bên trái & Thông tin chính + Liên hệ bên phải */}
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 lg:gap-8 items-start pb-8 border-b border-stay-border">
            {/* Ảnh phòng (7 cols) */}
            <div className="lg:col-span-7 space-y-2.5">
              <Image.PreviewGroup items={galleryImages}>
                <div className="relative aspect-[16/10] w-full rounded-xl overflow-hidden border border-stay-border bg-stay-bg-app">
                  <Image
                    src={currentImage}
                    alt={room.title}
                    width="100%"
                    height="100%"
                    fallback={DEFAULT_ROOM_IMG}
                    className="w-full h-full object-cover"
                    style={{ width: '100%', height: '100%', objectFit: 'cover' }}
                  />
                  {galleryImages.length > 1 && (
                    <span className="pointer-events-none absolute bottom-3 right-3 px-2.5 py-1 rounded-md bg-black/60 text-white text-xs font-medium">
                      {activeIndex + 1} / {galleryImages.length}
                    </span>
                  )}
                </div>
              </Image.PreviewGroup>

              {galleryImages.length > 1 && (
                <div className="flex items-center gap-2 overflow-x-auto pb-0.5">
                  {galleryImages.map((img, idx) => (
                    <button
                      key={`${img}-${idx}`}
                      type="button"
                      onClick={() => setActiveIndex(idx)}
                      className={`w-16 h-12 rounded-lg overflow-hidden border shrink-0 transition-opacity cursor-pointer ${activeIndex === idx
                          ? 'border-stay-primary ring-1 ring-stay-primary opacity-100'
                          : 'border-stay-border opacity-60 hover:opacity-100'
                        }`}
                    >
                      <img src={img} alt={`Ảnh ${idx + 1}`} className="w-full h-full object-cover" />
                    </button>
                  ))}
                </div>
              )}
            </div>

            {/* Thông tin tổng quan & Liên hệ (5 cols) */}
            <div className="lg:col-span-5 flex flex-col space-y-5">
              {/* Tiêu đề & Địa chỉ (hiển thị duy nhất tại đây) */}
              <div className="space-y-1.5">
                <h1 className="text-xl sm:text-2xl font-semibold text-stay-text leading-snug m-0">
                  {room.title}
                </h1>
                <p className="text-[14px] text-stay-text-secondary flex items-start gap-1.5 m-0">
                  <MapPin className="w-4 h-4 text-stay-text-muted shrink-0 mt-0.5" />
                  <span>{room.location}</span>
                </p>
              </div>

              {/* Giá thuê nổi bật */}
              <div className="flex items-baseline gap-1.5">
                <span className="text-2xl font-semibold text-stay-primary tabular-nums">
                  {formatCurrency(room.price)}
                </span>
                {room.price > 0 && (
                  <span className="text-[14px] text-stay-text-secondary">/ tháng</span>
                )}
              </div>

              {/* Thông số cơ bản kiểu Key-Value đồng bộ */}
              <div className="grid grid-cols-2 gap-x-6 text-[14px]">
                <div className="flex items-center justify-between py-2 border-b border-stay-border-subtle">
                  <span className="text-stay-text-secondary">Diện tích</span>
                  <span className="text-stay-text font-medium">
                    {room.area > 0 ? `${room.area} m²` : '—'}
                  </span>
                </div>
                <div className="flex items-center justify-between py-2 border-b border-stay-border-subtle">
                  <span className="text-stay-text-secondary">Vị trí tầng</span>
                  <span className="text-stay-text font-medium">
                    {room.floor != null ? `Tầng ${room.floor}` : '—'}
                  </span>
                </div>
                <div className="flex items-center justify-between py-2 border-b border-stay-border-subtle">
                  <span className="text-stay-text-secondary">Sức chứa</span>
                  <span className="text-stay-text font-medium">
                    {room.maxCapacity != null ? `${room.maxCapacity} người` : '—'}
                  </span>
                </div>
                <div className="flex items-center justify-between py-2 border-b border-stay-border-subtle">
                  <span className="text-stay-text-secondary">Tình trạng</span>
                  <span className="text-stay-text font-medium">{getRoomStatusLabel(room.status)}</span>
                </div>
                <div className="col-span-2 flex items-center justify-between py-2 border-b border-stay-border-subtle">
                  <span className="text-stay-text-secondary">Nội thất</span>
                  <span className="text-stay-text font-medium">{getFurnishingLabel(room.furnishingLevel)}</span>
                </div>
              </div>

              {/* Chủ trọ & Liên hệ */}
              <div className="pt-1 space-y-3">
                <div className="flex items-center justify-between gap-3">
                  {room.landlordId ? (
                    <Link
                      to={`/landlords/${room.landlordId}`}
                      className="flex items-center gap-3 min-w-0 group"
                    >
                      <Avatar
                        src={room.landlordAvatarUrl}
                        size={38}
                        className="bg-stay-primary-subtle text-stay-primary font-medium shrink-0"
                      >
                        {room.landlordName?.charAt(0)?.toUpperCase() || 'C'}
                      </Avatar>
                      <div className="min-w-0">
                        <div className="flex items-center gap-1.5 flex-wrap">
                          <p className="text-[14px] font-medium text-stay-text group-hover:text-stay-primary transition-colors truncate m-0">
                            {room.landlordName}
                          </p>
                          <BadWarningBadge
                            hasWarning={room.landlordHasBadWarning}
                            warningCount={room.landlordWarningCount}
                            warningNote={room.landlordWarningNote}
                          />
                        </div>
                        <p className="text-xs text-stay-text-secondary m-0">Xem hồ sơ chủ trọ</p>
                      </div>
                    </Link>
                  ) : (
                    <div className="flex items-center gap-3 min-w-0">
                      <Avatar
                        src={room.landlordAvatarUrl}
                        size={38}
                        className="bg-stay-primary-subtle text-stay-primary font-medium shrink-0"
                      >
                        {room.landlordName?.charAt(0)?.toUpperCase() || 'C'}
                      </Avatar>
                      <div className="min-w-0">
                        <div className="flex items-center gap-1.5 flex-wrap">
                          <p className="text-[14px] font-medium text-stay-text truncate m-0">
                            {room.landlordName}
                          </p>
                          <BadWarningBadge
                            hasWarning={room.landlordHasBadWarning}
                            warningCount={room.landlordWarningCount}
                            warningNote={room.landlordWarningNote}
                          />
                        </div>
                        <p className="text-xs text-stay-text-secondary m-0">Chủ trọ</p>
                      </div>
                    </div>
                  )}

                  {canReportLandlord && (
                    <button
                      type="button"
                      onClick={handleOpenReport}
                      className="inline-flex items-center gap-1.5 px-2.5 py-1.5 rounded-lg text-xs font-medium border border-stay-border bg-stay-card-bg text-stay-text-secondary hover:text-rose-600 hover:border-rose-300 transition-colors cursor-pointer shrink-0"
                    >
                      <Flag className="w-3.5 h-3.5" />
                      <span>Báo xấu</span>
                    </button>
                  )}
                </div>

                {room.landlordPhone ? (
                  <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
                    <a
                      href={`tel:${room.landlordPhone.replace(/\D/g, '')}`}
                      className="h-10 px-4 rounded-lg text-[14px] font-medium bg-stay-primary hover:bg-stay-primary-hover text-white transition-colors flex items-center justify-center gap-1.5"
                    >
                      <Phone className="w-4 h-4" />
                      <span>{room.landlordPhone}</span>
                    </a>

                    <button
                      type="button"
                      onClick={handleCopyPhone}
                      className="h-10 px-4 rounded-lg text-[14px] font-medium border border-stay-border bg-stay-card-bg text-stay-text hover:bg-stay-bg-app transition-colors flex items-center justify-center gap-1.5 cursor-pointer"
                    >
                      <Copy className="w-3.5 h-3.5" />
                      <span>{copied ? 'Đã sao chép' : 'Sao chép SĐT'}</span>
                    </button>
                  </div>
                ) : (
                  <p className="text-xs text-stay-text-muted m-0">
                    Chủ nhà chưa cập nhật số điện thoại liên hệ.
                  </p>
                )}

                {room.landlordId && Number(user?.id) !== Number(room.landlordId) && (
                  <button
                    type="button"
                    onClick={handleStartChat}
                    className="w-full h-10 px-4 rounded-lg text-[14px] font-medium border border-stay-primary text-stay-primary bg-stay-primary-subtle/50 hover:bg-stay-primary-subtle transition-colors flex items-center justify-center gap-1.5 cursor-pointer"
                  >
                    <MessageSquare className="w-4 h-4" />
                    <span>Nhắn tin với chủ trọ</span>
                  </button>
                )}
              </div>
            </div>
          </div>

          {/* TẦNG 2 (7 / 5 cân đối): Mô tả + Tiện nghi bên trái & Bảng Chi phí đầy đủ bên phải */}
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 lg:gap-8 items-start pb-8 border-b border-stay-border">
            {/* Mô tả & Tiện nghi (7 cols) */}
            <div className="lg:col-span-7 space-y-6">
              <div>
                <span className="text-xs font-semibold text-stay-text-secondary uppercase tracking-wider block mb-2.5">
                  Mô tả phòng trọ
                </span>
                <p className="text-[14px] text-stay-text leading-relaxed whitespace-pre-line m-0">
                  {room.description || 'Chủ nhà chưa cập nhật mô tả chi tiết cho phòng này.'}
                </p>
              </div>

              {room.amenities.length > 0 && (
                <div className="pt-2">
                  <span className="text-xs font-semibold text-stay-text-secondary uppercase tracking-wider block mb-3">
                    Tiện nghi có sẵn
                  </span>
                  <div className="flex flex-wrap gap-2">
                    {room.amenities.map((item, idx) => (
                      <span
                        key={idx}
                        className="inline-flex items-center px-3 py-1.5 rounded-lg bg-stay-bg-app border border-stay-border text-[13px] font-medium text-stay-text"
                      >
                        {item}
                      </span>
                    ))}
                  </div>
                </div>
              )}
            </div>

            {/* Bảng Chi phí thuê & dịch vụ thống nhất (5 cols) */}
            <div className="lg:col-span-5">
              <span className="text-xs font-semibold text-stay-text-secondary uppercase tracking-wider block mb-2">
                Chi phí thuê & dịch vụ
              </span>
              <div className="text-[14px]">
                {costRows.map((row, idx) => (
                  <div
                    key={`${row.label}-${idx}`}
                    className="flex items-center justify-between gap-4 py-2.5 border-b border-stay-border-subtle"
                  >
                    <span className="text-stay-text-secondary">{row.label}</span>
                    <span className="text-stay-text font-medium tabular-nums text-right">
                      {row.value}
                    </span>
                  </div>
                ))}
              </div>
            </div>
          </div>

          {/* TẦNG 3 (Full width): Vị trí trên bản đồ (không lặp lại chữ địa chỉ) */}
          <div className="space-y-3">
            <span className="text-xs font-semibold text-stay-text-secondary uppercase tracking-wider block">
              Vị trí trên bản đồ
            </span>
            <div className="rounded-xl overflow-hidden border border-stay-border h-[320px] w-full">
              <LeafletMap
                center={[room.latitude || 21.0285, room.longitude || 105.8048]}
                zoom={15}
                height="320px"
                markers={[
                  {
                    id: room.id,
                    position: [room.latitude || 21.0285, room.longitude || 105.8048],
                    title: room.title,
                    address: room.location,
                    price: room.priceDisplay,
                  },
                ]}
                showCurrentLocation={false}
              />
            </div>
          </div>
        </div>
      </div>

      {room.landlordId && (
        <ReportLandlordModal
          open={reportModalOpen}
          onCancel={() => setReportModalOpen(false)}
          landlordId={room.landlordId}
          landlordName={room.landlordName}
          landlordPhone={room.landlordPhone}
        />
      )}
    </div>
  );
};
