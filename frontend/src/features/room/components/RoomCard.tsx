import React from 'react';
import { useNavigate } from 'react-router-dom';
import { Avatar } from 'antd';
import { Room } from '@/shared/types/landlord';
import { formatFullAddress } from '@/shared/constants/vietnamLocations';
import { VerifiedLandlordBadge } from '@/shared/components/VerifiedLandlordBadge';
import { BadWarningBadge } from '@/shared/components';

export interface RoomCardProps {
  room: Room;
  onViewDetail?: (id: number | string) => void;
}

const DEFAULT_ROOM_IMAGE =
  'https://images.unsplash.com/photo-1522771739844-6a9f6d5f14af?auto=format&fit=crop&w=800&q=80';

export const RoomCard: React.FC<RoomCardProps> = ({ room, onViewDetail }) => {
  const navigate = useNavigate();

  const handleCardClick = () => {
    if (onViewDetail) {
      onViewDetail(room.id);
    } else {
      navigate(`/rooms/${room.id}`);
    }
  };

  const coverImg =
    room.coverImageUrl ||
    (room.imageUrls && room.imageUrls.length > 0 ? room.imageUrls[0] : DEFAULT_ROOM_IMAGE);

  const priceNum = Number(room.listedPrice || 0);
  const priceDisplay =
    priceNum <= 0
      ? 'Thỏa thuận'
      : priceNum >= 1000000
        ? `${(priceNum / 1000000).toFixed(1).replace(/\.0$/, '')} tr/tháng`
        : `${priceNum.toLocaleString('vi-VN')} đ/tháng`;

  const addressText =
    formatFullAddress(room.addressDetail, room.wardId, room.provinceId) ||
    room.fullAddress ||
    room.addressDetail ||
    'Chưa cập nhật địa chỉ';

  const specs = [
    room.area ? `${room.area} m²` : null,
    room.floor != null ? `Tầng ${room.floor}` : null,
  ]
    .filter(Boolean)
    .join(' · ');

  const displayAmenities = room.amenities || [];
  const amenitiesLine =
    displayAmenities.length > 0
      ? `${displayAmenities.slice(0, 3).join(' · ')}${displayAmenities.length > 3 ? ` · +${displayAmenities.length - 3}` : ''}`
      : null;

  const landlordName = room.landlord?.fullName || 'Chủ trọ';

  return (
    <article
      onClick={handleCardClick}
      className="group bg-stay-card-bg border border-stay-border hover:border-stay-primary/60 rounded-xl overflow-hidden transition-colors flex flex-col cursor-pointer"
    >
      {/* Ảnh phòng sạch, không đè badge/blur */}
      <div className="aspect-[16/10] w-full overflow-hidden bg-stay-bg-app border-b border-stay-border-subtle">
        <img
          src={coverImg}
          alt={room.name}
          className="w-full h-full object-cover group-hover:scale-[1.02] transition-transform duration-300"
          onError={(e) => {
            (e.target as HTMLImageElement).src = DEFAULT_ROOM_IMAGE;
          }}
        />
      </div>

      {/* Nội dung thông tin */}
      <div className="p-4 flex-1 flex flex-col gap-1.5">
        {/* Giá + Thông số chính */}
        <div className="flex items-baseline justify-between gap-2">
          <span className="text-[16px] font-semibold text-stay-primary tabular-nums">
            {priceDisplay}
          </span>
          {specs && (
            <span className="text-xs text-stay-text-secondary tabular-nums shrink-0">
              {specs}
            </span>
          )}
        </div>

        {/* Tên phòng */}
        <h3 className="text-[15px] font-medium text-stay-text group-hover:text-stay-primary transition-colors line-clamp-1 m-0">
          {room.name}
          {room.buildingName ? ` · ${room.buildingName}` : ''}
        </h3>

        {/* Địa chỉ */}
        <p className="text-[13px] text-stay-text-secondary line-clamp-1 m-0">
          {addressText}
        </p>

        {/* Tiện nghi dạng text gọn */}
        {amenitiesLine && (
          <p className="text-xs text-stay-text-muted line-clamp-1 mt-0.5 mb-0">
            {amenitiesLine}
          </p>
        )}

        {/* Chủ trọ */}
        <div className="mt-auto pt-3 border-t border-stay-border-subtle flex items-center gap-2 text-xs text-stay-text-secondary">
          <Avatar
            src={room.landlord?.avatarUrl}
            size={20}
            className="bg-stay-primary-subtle text-stay-primary text-[11px] font-medium shrink-0"
          >
            {landlordName.charAt(0).toUpperCase()}
          </Avatar>
          <span className="truncate font-medium text-stay-text">{landlordName}</span>
          {room.landlord?.verified && (
            <VerifiedLandlordBadge size="sm" showText={false} className="shrink-0" />
          )}
          <BadWarningBadge
            hasWarning={room.landlord?.hasBadWarning}
            warningCount={room.landlord?.warningCount}
            warningNote={room.landlord?.warningNote}
          />
        </div>
      </div>
    </article>
  );
};

export default RoomCard;
