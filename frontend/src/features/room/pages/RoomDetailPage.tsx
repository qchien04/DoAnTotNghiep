import React, { useState, useEffect } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import {
  ArrowLeft,
  MapPin,
  Phone,
  User,
  Check,
  ShieldCheck,
  Copy,
  Zap,
  Droplets,
  Home,
  Layers,
} from 'lucide-react';
import { message } from 'antd';
import { authService } from '@/shared/services/authService';
import { LeafletMap } from '@/shared/components/ui/LeafletMap';
import { PublicRoomItem } from './RoomSearchPage';
import { formatFullAddress, getProvinceName, getWardName } from '@/shared/constants/vietnamLocations';

export const RoomDetailPage: React.FC = () => {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const [room, setRoom] = useState<PublicRoomItem | null>(null);
  const [activeImage, setActiveImage] = useState<string>('');
  const [copied, setCopied] = useState(false);

  useEffect(() => {
    if (!id) return;


    const mapFoundToItem = (found: any): PublicRoomItem => {
      const priceNum = Number(found.listedPrice || found.price || 3500000);
      const priceTxt = `${(priceNum / 1000000).toFixed(1)} tr/tháng`;
      const loc =
        formatFullAddress(found.addressDetail, found.wardId, found.provinceId) ||
        found.addressDetail ||
        'Chưa cập nhật địa chỉ';
      const defaultImg =
        'https://images.unsplash.com/photo-1522771739844-6a9f6d5f14af?auto=format&fit=crop&w=1200&q=80';
      const img =
        found.imageUrls && found.imageUrls.length > 0
          ? found.imageUrls[0]
          : found.coverImageUrl || defaultImg;

      return {
        id: found.id,
        title: found.name
          ? `${found.name} - ${found.buildingName || 'Phòng trọ tiện nghi'}`
          : `Phòng #${found.id}`,
        price: priceNum,
        priceDisplay: priceTxt,
        location: loc,
        district: getWardName(found.wardId) || getProvinceName(found.provinceId) || 'Hà Nội',
        latitude: found.latitude ? Number(found.latitude) : 21.0285,
        longitude: found.longitude ? Number(found.longitude) : 105.8048,
        area: Number(found.area || 25),
        imageUrl: img,
        gallery: found.imageUrls && found.imageUrls.length > 0 ? found.imageUrls : [img],
        amenities: found.amenities && found.amenities.length > 0 ? found.amenities : ['Điều hòa', 'Nóng lạnh', 'Wifi', 'Khép kín'],
        description:
          found.description ||
          'Phòng trọ tiện nghi, sạch sẽ, an ninh đảm bảo, giờ giấc tự do không chung chủ.',
        deposit: found.standardDeposit
          ? `${Number(found.standardDeposit).toLocaleString()} đ`
          : priceTxt,
        electricity: '3.800 đ/kWh',
        water: '30.000 đ/m³',
        internet: '100.000 đ/phòng/tháng',
        landlordName: found.landlordName || 'Chủ trọ Roomi',
        landlordPhone: found.landlordPhone || '0988.888.999',
      };
    };

    const fallbackGetPublicRooms = () => {
      authService
        .getPublicRooms()
        .then((res) => {
          if (res && Array.isArray(res)) {
            const found = res.find((r: any) => String(r.id) === String(id));
            if (found) {
              const mapped = mapFoundToItem(found);
              setRoom(mapped);
              setActiveImage(mapped.imageUrl);
              return;
            }
          }
        })
        .catch(() => {
        });
    };

    // If numeric ID, fetch single room detail first
    if (/^\d+$/.test(id)) {
      authService
        .getPublicRoomDetail(id)
        .then((res) => {
          if (res) {
            const mapped = mapFoundToItem(res);
            setRoom(mapped);
            setActiveImage(mapped.imageUrl);
          } else {
            fallbackGetPublicRooms();
          }
        })
        .catch(() => {
          fallbackGetPublicRooms();
        });
    } else {
      fallbackGetPublicRooms();
    }
  }, [id]);

  const handleCopyPhone = () => {
    if (!room) return;
    navigator.clipboard.writeText(room.landlordPhone.replace(/\D/g, ''));
    setCopied(true);
    message.success('Đã sao chép số điện thoại chủ nhà!');
    setTimeout(() => setCopied(false), 2000);
  };

  if (!room) {
    return (
      <div className="min-h-[70vh] flex items-center justify-center bg-stay-bg-app">
        <p className="text-sm text-stay-text-secondary">Đang tải thông tin phòng trọ...</p>
      </div>
    );
  }

  const galleryImages = room.gallery && room.gallery.length > 0 ? room.gallery : [room.imageUrl];

  return (
    <div className="min-h-[85vh] bg-stay-bg-app py-6 px-4 sm:px-6 lg:px-8 transition-colors">
      <div className="max-w-6xl mx-auto space-y-6">
        {/* Back Link */}
        <div>
          <button
            type="button"
            onClick={() => navigate('/rooms')}
            className="inline-flex items-center gap-1.5  font-semibold text-stay-text-secondary hover:text-stay-primary transition-colors cursor-pointer"
          >
            <ArrowLeft className="w-4 h-4" />
            <span>Quay lại danh sách phòng</span>
          </button>
        </div>

        {/* Main Content Layout: 2 Columns */}
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
          {/* Left Column (8 cols): Gallery + Title/Address + Specs + Map + Description + Amenities */}
          <div className="lg:col-span-8 space-y-6">
            {/* Gallery */}
            <div className="space-y-3">
              <div className="aspect-[16/10] w-full rounded-2xl overflow-hidden bg-stay-card-bg border border-stay-border shadow-xs">
                <img
                  src={activeImage || room.imageUrl}
                  alt={room.title}
                  className="w-full h-full object-cover transition-all duration-300"
                />
              </div>

              {galleryImages.length > 1 && (
                <div className="flex items-center gap-2.5 overflow-x-auto pb-1">
                  {galleryImages.map((img: string, idx: number) => (
                    <button
                      key={idx}
                      type="button"
                      onClick={() => setActiveImage(img)}
                      className={`relative w-20 h-16 rounded-xl overflow-hidden border-2 shrink-0 transition-all cursor-pointer ${activeImage === img
                        ? 'border-stay-primary shadow-xs'
                        : 'border-stay-border opacity-70 hover:opacity-100'
                        }`}
                    >
                      <img src={img} alt="" className="w-full h-full object-cover" />
                    </button>
                  ))}
                </div>
              )}
            </div>

            {/* Room Title, Badges & Address */}
            <div className="space-y-2">
              <div className="flex items-center gap-2">
                <span className="px-2 py-0.5 rounded-md text-[11px] font-bold bg-stay-primary-subtle text-stay-primary border border-stay-primary/20">
                  Phòng trọ cho thuê
                </span>
                {room.landlordVerified ? (
                  <span className="inline-flex items-center gap-1 text-[11px] font-semibold text-blue-600 dark:text-blue-400 bg-blue-500/10 px-2.5 py-0.5 rounded-md border border-blue-500/20">
                    <ShieldCheck className="w-3.5 h-3.5 text-blue-500" />
                    <span>Chủ trọ đã xác minh</span>
                  </span>
                ) : (
                  <span className="inline-flex items-center gap-1 text-[11px] font-medium text-stay-text-secondary bg-stay-bg-app px-2 py-0.5 rounded-md border border-stay-border">
                    <span>Phòng công khai</span>
                  </span>
                )}
              </div>
              <h1 className="text-xl sm:text-2xl font-bold text-stay-text tracking-tight m-0">
                {room.title}
              </h1>
            </div>

            {/* Quick Specs Grid */}
            <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 p-4 bg-stay-card-bg rounded-2xl border border-stay-border shadow-xs">
              <div className="space-y-1">
                <span className="text-stay-text-secondary flex items-center gap-1">
                  <Home className="w-3.5 h-3.5 text-stay-primary" />
                  <span>Diện tích</span>
                </span>
                <p className="font-bold text-stay-text text-sm">{room.area} m²</p>
              </div>

              <div className="space-y-1">
                <span className="text-stay-text-secondary flex items-center gap-1">
                  <Layers className="w-3.5 h-3.5 text-stay-primary" />
                  <span>Tiền đặt cọc</span>
                </span>
                <p className="font-bold text-stay-text text-sm">{room.deposit}</p>
              </div>

              <div className="space-y-1">
                <span className="text-stay-text-secondary flex items-center gap-1">
                  <Zap className="w-3.5 h-3.5 text-amber-500" />
                  <span>Tiền điện</span>
                </span>
                <p className="font-bold text-stay-text text-sm">{room.electricity}</p>
              </div>

              <div className="space-y-1">
                <span className="text-stay-text-secondary flex items-center gap-1">
                  <Droplets className="w-3.5 h-3.5 text-blue-500" />
                  <span>Tiền nước</span>
                </span>
                <p className="font-bold text-stay-text text-sm">{room.water}</p>
              </div>
            </div>

            {/* Vị trí trên bản đồ */}
            <div className="p-5 bg-stay-card-bg rounded-2xl border border-stay-border shadow-xs space-y-3">
              <div className="flex items-center justify-between">
                <h2 className="text-sm font-bold text-stay-text uppercase tracking-wider flex items-center gap-1.5 m-0">
                  <MapPin className="w-4 h-4 text-stay-primary" />
                  <span>Vị trí trên bản đồ</span>
                </h2>
                <span className="text-xs text-stay-text-secondary font-medium">{room.district}</span>
              </div>
              <p className="text-xs text-stay-text-secondary m-0">{room.location}</p>
              <div className="rounded-xl overflow-hidden border border-stay-border h-[280px] w-full">
                <LeafletMap
                  center={[room.latitude || 21.0285, room.longitude || 105.8048]}
                  zoom={15}
                  height="280px"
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

            {/* Description */}
            <div className="p-5 bg-stay-card-bg rounded-2xl border border-stay-border shadow-xs space-y-3">
              <h2 className="text-sm font-bold text-stay-text uppercase tracking-wider">
                Mô tả chi tiết phòng trọ
              </h2>
              <p className=" sm:text-sm text-stay-text leading-relaxed whitespace-pre-line">
                {room.description}
              </p>
            </div>

            {/* Amenities */}
            <div className="p-5 bg-stay-card-bg rounded-2xl border border-stay-border shadow-xs space-y-3">
              <h2 className="text-sm font-bold text-stay-text uppercase tracking-wider">
                Tiện nghi & dịch vụ có sẵn
              </h2>
              <div className="grid grid-cols-2 sm:grid-cols-3 gap-2.5">
                {room.amenities.map((item: string, idx: number) => (
                  <div
                    key={idx}
                    className="flex items-center gap-2 p-2.5 rounded-xl bg-stay-bg-app border border-stay-border  text-stay-text font-medium"
                  >
                    <Check className="w-3.5 h-3.5 text-stay-primary shrink-0" />
                    <span>{item}</span>
                  </div>
                ))}
              </div>
            </div>
          </div>

          {/* Right Column (4 cols): Landlord Card & Action */}
          <div className="lg:col-span-4 space-y-5">
            {/* Contact Landlord Card */}
            <div className="p-5 bg-stay-card-bg rounded-2xl border border-stay-border shadow-xs space-y-4 sticky top-20">
              <h3 className="text-sm font-bold text-stay-text">Liên hệ chủ nhà</h3>

              <div className="flex items-center gap-3 p-3 rounded-xl bg-stay-bg-app border border-stay-border">
                <div className="w-10 h-10 rounded-xl bg-stay-primary text-white flex items-center justify-center font-bold text-sm shrink-0">
                  <User className="w-5 h-5" />
                </div>
                <div className="min-w-0">
                  <p className="font-bold text-sm text-stay-text truncate">{room.landlordName}</p>
                  <span className="text-[11px] text-emerald-600 font-medium">Chủ trọ Roomi</span>
                </div>
              </div>

              {/* Phone Action */}
              <div className="space-y-2">
                <a
                  href={`tel:${room.landlordPhone.replace(/\D/g, '')}`}
                  className="w-full flex items-center justify-center gap-2 py-3 px-4 rounded-xl text-sm font-bold bg-stay-primary text-white hover:bg-stay-primary-hover transition-colors shadow-xs"
                >
                  <Phone className="w-4 h-4" />
                  <span>Gọi ngay: {room.landlordPhone}</span>
                </a>

                <button
                  type="button"
                  onClick={handleCopyPhone}
                  className="w-full flex items-center justify-center gap-1.5 py-2.5 px-3 rounded-xl  font-semibold border border-stay-border bg-stay-card-bg text-stay-text hover:bg-stay-bg-app transition-colors cursor-pointer"
                >
                  <Copy className="w-3.5 h-3.5" />
                  <span>{copied ? 'Đã sao chép' : 'Sao chép số điện thoại'}</span>
                </button>
              </div>

              {/* Cost Summary Box */}
              <div className="pt-3 border-t border-stay-border space-y-2 ">
                <span className="font-bold text-stay-text block">Chi phí hàng tháng:</span>
                <div className="flex justify-between text-stay-text-secondary">
                  <span>Tiền phòng:</span>
                  <span className="font-semibold text-stay-text">{room.priceDisplay}</span>
                </div>
                <div className="flex justify-between text-stay-text-secondary">
                  <span>Tiền cọc:</span>
                  <span className="font-semibold text-stay-text">{room.deposit}</span>
                </div>
                <div className="flex justify-between text-stay-text-secondary">
                  <span>Internet:</span>
                  <span className="font-semibold text-stay-text">{room.internet}</span>
                </div>
                <div className="flex justify-between text-stay-text-secondary">
                  <span>Điện / Nước:</span>
                  <span className="font-semibold text-stay-text">Theo đồng hồ thực tế</span>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
};
