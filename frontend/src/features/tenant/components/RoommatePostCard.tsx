import React from 'react';
import { useNavigate } from 'react-router-dom';
import { Avatar } from 'antd';
import { BadWarningBadge } from '@/shared/components';
import { RoommatePost } from '@/shared/types/tenant';

export interface RoommatePostCardProps {
  post: RoommatePost;
  onClick?: (post: RoommatePost) => void;
}

const DEFAULT_ROOMMATE_IMAGE =
  'https://images.unsplash.com/photo-1522708323590-d24dbb6b0267?w=600&auto=format&fit=crop&q=80';

const formatSharePrice = (price?: number | null): string => {
  const num = Number(price || 0);
  if (num <= 0) return 'Thỏa thuận';
  if (num >= 1000000) {
    return `${(num / 1000000).toFixed(1).replace(/\.0$/, '')} tr/người`;
  }
  return `${num.toLocaleString('vi-VN')} đ/người`;
};

const formatDateShort = (iso?: string): string => {
  if (!iso) return 'Mới đăng';
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) return 'Mới đăng';
  return date.toLocaleDateString('vi-VN');
};

const getGenderLabel = (pref?: 'ANY' | 'MALE_ONLY' | 'FEMALE_ONLY'): string => {
  if (pref === 'MALE_ONLY') return 'Ưu tiên nam';
  if (pref === 'FEMALE_ONLY') return 'Ưu tiên nữ';
  return 'Nam / Nữ';
};

export const RoommatePostCard: React.FC<RoommatePostCardProps> = ({ post, onClick }) => {
  const navigate = useNavigate();

  const handleClick = () => {
    if (onClick) {
      onClick(post);
    } else {
      navigate(`/roommates/${post.id}`);
    }
  };

  const coverImg = post.imageUrls?.[0] || DEFAULT_ROOMMATE_IMAGE;
  const isHasRoom = post.postType === 'HAS_ROOM' || Boolean(post.room);
  const authorName = post.author?.fullName || 'Thành viên';

  const criteriaLine = [
    getGenderLabel(post.genderPreference),
    post.isNoSmoking ? 'Không hút thuốc' : null,
    post.isPetFriendly ? 'Nuôi thú cưng' : null,
  ]
    .filter(Boolean)
    .join(' · ');

  return (
    <article
      onClick={handleClick}
      className="group bg-stay-card-bg border border-stay-border hover:border-stay-primary/60 rounded-xl overflow-hidden transition-colors flex flex-col cursor-pointer"
    >
      {/* Ảnh bìa sạch, không đè badge/blur */}
      <div className="aspect-[16/10] w-full overflow-hidden bg-stay-bg-app border-b border-stay-border-subtle">
        <img
          src={coverImg}
          alt={post.title}
          className="w-full h-full object-cover group-hover:scale-[1.02] transition-transform duration-300"
          onError={(e) => {
            (e.target as HTMLImageElement).src = DEFAULT_ROOMMATE_IMAGE;
          }}
        />
      </div>

      {/* Nội dung */}
      <div className="p-4 flex-1 flex flex-col gap-1.5">
        {/* Giá chia sẻ + loại tin & số slot */}
        <div className="flex items-baseline justify-between gap-2">
          <span className="text-[16px] font-semibold text-stay-primary tabular-nums">
            {formatSharePrice(post.sharePrice)}
          </span>
          <span className="text-xs text-stay-text-secondary tabular-nums shrink-0">
            {isHasRoom ? 'Có phòng' : 'Tìm phòng'} · Cần {post.neededRoommates} bạn
          </span>
        </div>

        {/* Tiêu đề */}
        <h3 className="text-[15px] font-medium text-stay-text group-hover:text-stay-primary transition-colors line-clamp-2 leading-snug m-0">
          {post.title}
        </h3>

        {/* Khu vực */}
        <p className="text-[13px] text-stay-text-secondary line-clamp-1 m-0">
          {post.areaName || post.district || 'Chưa rõ khu vực'}
        </p>

        {/* Tiêu chí dạng text rõ ràng */}
        <p className="text-xs text-stay-text-muted line-clamp-1 mt-0.5 mb-0">
          {criteriaLine}
        </p>

        {/* Tác giả & ngày đăng */}
        <div className="mt-auto pt-3 border-t border-stay-border-subtle flex items-center justify-between gap-2 text-xs text-stay-text-secondary">
          <div
            className="flex items-center gap-2 min-w-0 hover:text-stay-primary transition-colors"
            onClick={(e) => {
              if (post.author?.id) {
                e.stopPropagation();
                navigate(`/profile/${post.author.id}`);
              }
            }}
          >
            <Avatar
              src={post.author?.avatarUrl}
              size={20}
              className="bg-stay-primary-subtle text-stay-primary text-[11px] font-medium shrink-0"
            >
              {authorName.charAt(0).toUpperCase()}
            </Avatar>
            <span className="truncate font-medium text-stay-text hover:text-stay-primary">{authorName}</span>
            <BadWarningBadge
              hasWarning={post.author?.hasBadWarning}
              warningCount={post.author?.warningCount}
              warningNote={post.author?.warningNote}
            />
          </div>
          <span className="text-stay-text-muted tabular-nums shrink-0">
            {formatDateShort(post.createdAt)}
          </span>
        </div>
      </div>
    </article>
  );
};
