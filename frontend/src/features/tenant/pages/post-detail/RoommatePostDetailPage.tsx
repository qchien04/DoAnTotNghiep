import React, { useState, useEffect } from 'react';
import { useParams, Link } from 'react-router-dom';
import { useRoommatePostDetail, useApplyToGroup, useLeaveRoommatePost } from '@/shared/hooks';
import { BadWarningBadge, Skeleton } from '@/shared/components';
import {
  MapPin,
  MessageSquare,
  LogOut,
  XCircle,
  ExternalLink,
  Home,
} from 'lucide-react';
import { Avatar, Image, Popconfirm } from 'antd';
import { useAuthStore } from '@/stores/useAuthStore';
import { useFloatingChatStore } from '@/stores/useFloatingChatStore';
import { getRoommatePostStatusLabel } from '@/shared/utils';
import { ApplyRoommateModal } from './components/ApplyRoommateModal';
import { PostAreaCircleMap } from './components/PostAreaCircleMap';
import { PostLocationMap } from './components/PostLocationMap';

const DEFAULT_POST_IMG =
  'https://images.unsplash.com/photo-1522708323590-d24dbb6b0267?w=800&auto=format&fit=crop&q=80';

const formatCurrency = (amount?: number | null) => {
  if (amount === undefined || amount === null || Number.isNaN(Number(amount))) return 'Thỏa thuận';
  return `${Number(amount).toLocaleString('vi-VN')} đ`;
};

export const RoommatePostDetailPage: React.FC = () => {
  const { id } = useParams<{ id: string }>();
  const { post, isLoading } = useRoommatePostDetail(id);

  const { applyToGroup, isApplying } = useApplyToGroup();
  const { leavePost, isLeaving } = useLeaveRoommatePost();
  const { user } = useAuthStore();
  const openFloatingChat = useFloatingChatStore((s) => s.openChat);

  const [applyModalOpen, setApplyModalOpen] = useState(false);
  const [hasApplied, setHasApplied] = useState(false);
  const [activeImageIndex, setActiveImageIndex] = useState(0);

  useEffect(() => {
    setActiveImageIndex(0);
    setHasApplied(false);
  }, [id]);

  const handleApplySubmit = async (data: any) => {
    try {
      await applyToGroup({
        postId: id || '',
        introMessage: data.introMessage,
        gender: data.gender,
      });
      setHasApplied(true);
      setApplyModalOpen(false);
    } catch {
      // Lỗi đã được xử lý trong mutation hook
    }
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

  if (!post) {
    return (
      <div className="min-h-[75vh] bg-stay-bg-app flex items-center justify-center px-4">
        <div className="max-w-md w-full p-6 rounded-2xl bg-stay-card-bg border border-stay-border text-center space-y-3">
          <Home className="w-8 h-8 text-stay-text-muted mx-auto" />
          <h1 className="text-base font-semibold text-stay-text m-0">
            Không tìm thấy bài đăng ở ghép
          </h1>
          <p className="text-[14px] text-stay-text-secondary m-0">
            Bài đăng này có thể đã đóng hoặc không còn tồn tại.
          </p>
        </div>
      </div>
    );
  }

  const isAuthor = Boolean(user?.id && post.author?.id && String(post.author.id) === String(user.id));
  const applicationStatus = hasApplied ? 'PENDING' : post.currentUserApplicationStatus;
  const isMember = Boolean(isAuthor || post.isMember || applicationStatus === 'APPROVED');
  const isPending = applicationStatus === 'PENDING';
  const isRejected = applicationStatus === 'REJECTED';
  const isGroupFull = post.currentRoommates >= post.neededRoommates + 1;
  const isHasRoom = post.postType === 'HAS_ROOM' || Boolean(post.room);

  const images = post.imageUrls || [];
  const hasImages = images.length > 0;
  const currentImage = images[activeImageIndex] || images[0];

  const locationLabel =
    post.areaName ||
    [post.district, post.city].filter(Boolean).join(', ') ||
    post.room?.fullAddress ||
    post.room?.addressDetail ||
    'Chưa cập nhật khu vực';

  const genderText =
    post.genderPreference === 'MALE_ONLY'
      ? 'Chỉ nhận Nam'
      : post.genderPreference === 'FEMALE_ONLY'
        ? 'Chỉ nhận Nữ'
        : 'Không phân biệt giới tính';

  const amenities = post.amenities || [];

  // Bảng chi phí thống nhất
  const costRows: { label: string; value: string }[] = [
    {
      label: 'Chi phí dự kiến / người',
      value: `${formatCurrency(post.sharePrice)} / tháng`,
    },
  ];
  if (post.totalRoomPrice && post.totalRoomPrice > 0) {
    costRows.push({
      label: 'Tổng tiền phòng',
      value: `${formatCurrency(post.totalRoomPrice)} / tháng`,
    });
  }
  if (post.services && post.services.length > 0) {
    post.services.forEach((srv) => {
      costRows.push({
        label: srv.name,
        value: `${Number(srv.unitPrice || 0).toLocaleString('vi-VN')} đ / ${srv.unit || 'tháng'}`,
      });
    });
  }

  return (
    <div className="min-h-[85vh] bg-stay-bg-app py-6 px-4 sm:px-6 lg:px-8">
      <div className="max-w-6xl mx-auto">
        <div className="bg-stay-card-bg rounded-2xl border border-stay-border p-5 sm:p-8 space-y-8 shadow-xs">
          {/* TẦNG 1 (7 / 5 cân đối): Ảnh (hoặc Thông tin & Mô tả khi chưa có ảnh) bên trái · Chi phí & Hành động bên phải */}
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 lg:gap-8 items-start pb-8 border-b border-stay-border">
            <div className="lg:col-span-7 space-y-4">
              {hasImages ? (
                <div className="space-y-2.5">
                  <Image.PreviewGroup items={images}>
                    <div className="relative aspect-[16/10] w-full rounded-xl overflow-hidden border border-stay-border bg-stay-bg-app">
                      <Image
                        src={currentImage}
                        alt={post.title}
                        width="100%"
                        height="100%"
                        fallback={DEFAULT_POST_IMG}
                        className="w-full h-full object-cover"
                        style={{ width: '100%', height: '100%', objectFit: 'cover' }}
                      />
                      {images.length > 1 && (
                        <span className="pointer-events-none absolute bottom-3 right-3 px-2.5 py-1 rounded-md bg-black/60 text-white text-xs font-medium">
                          {activeImageIndex + 1} / {images.length}
                        </span>
                      )}
                    </div>
                  </Image.PreviewGroup>

                  {images.length > 1 && (
                    <div className="flex items-center gap-2 overflow-x-auto pb-0.5">
                      {images.map((img, idx) => (
                        <button
                          key={`${img}-${idx}`}
                          type="button"
                          onClick={() => setActiveImageIndex(idx)}
                          className={`w-16 h-12 rounded-lg overflow-hidden border shrink-0 transition-opacity cursor-pointer ${
                            activeImageIndex === idx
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
              ) : (
                <div className="space-y-5">
                  <div className="space-y-1.5">
                    <h1 className="text-xl sm:text-2xl font-semibold text-stay-text leading-snug m-0">
                      {post.title}
                    </h1>
                    <p className="text-[14px] text-stay-text-secondary flex items-start gap-1.5 m-0">
                      <MapPin className="w-4 h-4 text-stay-text-muted shrink-0 mt-0.5" />
                      <span>{locationLabel}</span>
                    </p>
                  </div>

                  <div>
                    <span className="text-xs font-semibold text-stay-text-secondary uppercase tracking-wider block mb-2">
                      Mô tả chi tiết
                    </span>
                    <p className="text-[14px] text-stay-text leading-relaxed whitespace-pre-line m-0">
                      {post.description || 'Chưa có mô tả chi tiết cho bài đăng này.'}
                    </p>
                  </div>
                </div>
              )}
            </div>

            {/* Cột phải (5 cols): Tiêu đề (khi có ảnh), Giá chia sẻ, Thông số & Hành động */}
            <div className="lg:col-span-5 flex flex-col space-y-5">
              {hasImages && (
                <div className="space-y-1.5">
                  <h1 className="text-xl sm:text-2xl font-semibold text-stay-text leading-snug m-0">
                    {post.title}
                  </h1>
                  <p className="text-[14px] text-stay-text-secondary flex items-start gap-1.5 m-0">
                    <MapPin className="w-4 h-4 text-stay-text-muted shrink-0 mt-0.5" />
                    <span>{locationLabel}</span>
                  </p>
                </div>
              )}

              {/* Chi phí chia sẻ */}
              <div className="flex items-baseline gap-1.5">
                <span className="text-2xl font-semibold text-stay-primary tabular-nums">
                  {formatCurrency(post.sharePrice)}
                </span>
                <span className="text-[14px] text-stay-text-secondary">/ người / tháng</span>
              </div>

              {/* Thông số bài đăng đồng bộ Key-Value */}
              <div className="grid grid-cols-2 gap-x-6 text-[14px]">
                <div className="flex items-center justify-between py-2 border-b border-stay-border-subtle">
                  <span className="text-stay-text-secondary">Hình thức</span>
                  <span className="text-stay-text font-medium">
                    {isHasRoom ? 'Đã có phòng' : 'Cùng tìm phòng'}
                  </span>
                </div>
                <div className="flex items-center justify-between py-2 border-b border-stay-border-subtle">
                  <span className="text-stay-text-secondary">Thành viên</span>
                  <span className="text-stay-text font-medium tabular-nums">
                    {post.currentRoommates} / {post.neededRoommates + 1} người
                  </span>
                </div>
                <div className="flex items-center justify-between py-2 border-b border-stay-border-subtle">
                  <span className="text-stay-text-secondary">Trạng thái</span>
                  <span className="text-stay-text font-medium">
                    {getRoommatePostStatusLabel(post.status)}
                  </span>
                </div>
                <div className="flex items-center justify-between py-2 border-b border-stay-border-subtle">
                  <span className="text-stay-text-secondary">Xét duyệt</span>
                  <span className="text-stay-text font-medium">
                    {post.isAutoApprove ? 'Tự động' : 'Chủ nhóm duyệt'}
                  </span>
                </div>
                {post.room && (
                  <div className="col-span-2 flex items-center justify-between py-2 border-b border-stay-border-subtle">
                    <span className="text-stay-text-secondary">Phòng liên kết</span>
                    <Link
                      to={`/rooms/${post.room.id}`}
                      className="text-stay-primary font-medium hover:underline inline-flex items-center gap-1"
                    >
                      <span>{post.room.name}</span>
                      <ExternalLink className="w-3.5 h-3.5" />
                    </Link>
                  </div>
                )}
              </div>

              {/* Chủ bài đăng */}
              {post.author && (
                <div className="flex items-center gap-3 pt-1">
                  <Link to={`/profile/${post.author.id}`} className="shrink-0">
                    <Avatar
                      src={post.author.avatarUrl}
                      size={38}
                      className="bg-stay-primary-subtle text-stay-primary font-medium"
                    >
                      {post.author.fullName?.charAt(0)?.toUpperCase() || 'U'}
                    </Avatar>
                  </Link>
                  <div className="min-w-0">
                    <div className="flex items-center gap-1.5 flex-wrap">
                      <Link
                        to={`/profile/${post.author.id}`}
                        className="text-[14px] font-medium text-stay-text hover:text-stay-primary transition-colors truncate"
                      >
                        {post.author.fullName}
                      </Link>
                      <BadWarningBadge
                        hasWarning={post.author.hasBadWarning}
                        warningCount={post.author.warningCount}
                        warningNote={post.author.warningNote}
                      />
                    </div>
                    <p className="text-xs text-stay-text-secondary m-0">Chủ bài đăng</p>
                  </div>
                </div>
              )}

              {/* Hành động tham gia / trò chuyện */}
              <div className="space-y-2.5">
                {!isAuthor && !isMember && post.status === 'OPEN' && !isPending && !isRejected && (
                  <>
                    <button
                      type="button"
                      onClick={() => setApplyModalOpen(true)}
                      className="w-full h-10 px-4 rounded-lg text-[14px] font-medium bg-stay-primary hover:bg-stay-primary-hover text-white transition-colors cursor-pointer"
                    >
                      Ứng tuyển vào nhóm ở ghép
                    </button>
                    {isGroupFull && (
                      <p className="text-xs text-stay-text-muted m-0">
                        Nhóm đã đủ số lượng, đơn của bạn sẽ được lưu ở trạng thái chờ.
                      </p>
                    )}
                  </>
                )}

                {!isAuthor && isRejected && (
                  <div className="space-y-2">
                    <p className="text-xs text-rose-600 m-0">
                      Đơn trước chưa được chấp nhận{post.rejectReason ? `: ${post.rejectReason}` : '.'}
                    </p>
                    {post.status === 'OPEN' && (
                      <button
                        type="button"
                        onClick={() => setApplyModalOpen(true)}
                        className="w-full h-10 px-4 rounded-lg text-[14px] font-medium bg-stay-primary hover:bg-stay-primary-hover text-white transition-colors cursor-pointer"
                      >
                        Nộp lại đơn ứng tuyển
                      </button>
                    )}
                  </div>
                )}

                {!isAuthor && isPending && (
                  <div className="flex items-center justify-between gap-3 p-3 rounded-lg bg-stay-bg-app border border-stay-border text-[14px]">
                    <span className="text-stay-text-secondary">Đơn ứng tuyển đang chờ duyệt</span>
                    <Popconfirm
                      title="Xác nhận hủy đơn ứng tuyển?"
                      okText="Hủy đơn"
                      cancelText="Đóng"
                      okButtonProps={{ danger: true, loading: isLeaving }}
                      onConfirm={async () => {
                        await leavePost(post.id);
                        setHasApplied(false);
                      }}
                    >
                      <button
                        type="button"
                        disabled={isLeaving}
                        className="text-xs font-medium text-rose-600 hover:underline inline-flex items-center gap-1 cursor-pointer shrink-0"
                      >
                        <XCircle className="w-3.5 h-3.5" />
                        <span>Hủy đơn</span>
                      </button>
                    </Popconfirm>
                  </div>
                )}

                {isMember && (
                  <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
                    <button
                      type="button"
                      onClick={() => openFloatingChat(post.id, post.title)}
                      className="h-10 px-4 rounded-lg text-[14px] font-medium bg-stay-primary hover:bg-stay-primary-hover text-white transition-colors flex items-center justify-center gap-1.5 cursor-pointer"
                    >
                      <MessageSquare className="w-4 h-4" />
                      <span>Trò chuyện nhóm</span>
                    </button>

                    {isAuthor ? (
                      post.status === 'OPEN' && (
                        <Popconfirm
                          title="Xác nhận đóng bài đăng ở ghép?"
                          okText="Đóng bài"
                          cancelText="Hủy"
                          okButtonProps={{ danger: true, loading: isLeaving }}
                          onConfirm={async () => {
                            await leavePost(post.id);
                          }}
                        >
                          <button
                            type="button"
                            disabled={isLeaving}
                            className="h-10 px-4 rounded-lg text-[14px] font-medium border border-stay-border bg-stay-card-bg text-rose-600 hover:bg-rose-500/10 transition-colors flex items-center justify-center gap-1.5 cursor-pointer"
                          >
                            <LogOut className="w-4 h-4" />
                            <span>Đóng bài đăng</span>
                          </button>
                        </Popconfirm>
                      )
                    ) : (
                      <Popconfirm
                        title="Xác nhận rời khỏi nhóm ở ghép?"
                        okText="Rời nhóm"
                        cancelText="Hủy"
                        okButtonProps={{ danger: true, loading: isLeaving }}
                        onConfirm={async () => {
                          await leavePost(post.id);
                          setHasApplied(false);
                        }}
                      >
                        <button
                          type="button"
                          disabled={isLeaving}
                          className="h-10 px-4 rounded-lg text-[14px] font-medium border border-stay-border bg-stay-card-bg text-rose-600 hover:bg-rose-500/10 transition-colors flex items-center justify-center gap-1.5 cursor-pointer"
                        >
                          <LogOut className="w-4 h-4" />
                          <span>Rời nhóm</span>
                        </button>
                      </Popconfirm>
                    )}
                  </div>
                )}
              </div>
            </div>
          </div>

          {/* TẦNG 2 (7 / 5 cân đối): Mô tả (nếu có ảnh), Yêu cầu sinh hoạt, Tiện nghi · Chi phí & Thành viên */}
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 lg:gap-8 items-start pb-8 border-b border-stay-border">
            {/* Cột trái (7 cols) */}
            <div className="lg:col-span-7 space-y-6">
              {hasImages && (
                <div>
                  <span className="text-xs font-semibold text-stay-text-secondary uppercase tracking-wider block mb-2.5">
                    Mô tả bài đăng
                  </span>
                  <p className="text-[14px] text-stay-text leading-relaxed whitespace-pre-line m-0">
                    {post.description || 'Chưa có mô tả chi tiết cho bài đăng này.'}
                  </p>
                </div>
              )}

              <div>
                <span className="text-xs font-semibold text-stay-text-secondary uppercase tracking-wider block mb-2">
                  Yêu cầu sinh hoạt
                </span>
                <div className="grid grid-cols-1 sm:grid-cols-3 gap-x-6 text-[14px]">
                  <div className="flex items-center justify-between sm:block py-2 border-b border-stay-border-subtle">
                    <span className="text-stay-text-secondary sm:text-xs sm:block">Giới tính</span>
                    <span className="text-stay-text font-medium">{genderText}</span>
                  </div>
                  <div className="flex items-center justify-between sm:block py-2 border-b border-stay-border-subtle">
                    <span className="text-stay-text-secondary sm:text-xs sm:block">Hút thuốc</span>
                    <span className="text-stay-text font-medium">
                      {post.isNoSmoking ? 'Không hút thuốc' : 'Có thể hút thuốc'}
                    </span>
                  </div>
                  <div className="flex items-center justify-between sm:block py-2 border-b border-stay-border-subtle">
                    <span className="text-stay-text-secondary sm:text-xs sm:block">Thú cưng</span>
                    <span className="text-stay-text font-medium">
                      {post.isPetFriendly ? 'Cho phép nuôi' : 'Không nuôi thú cưng'}
                    </span>
                  </div>
                </div>
              </div>

              {isHasRoom && post.room && (
                <div>
                  <span className="text-xs font-semibold text-stay-text-secondary uppercase tracking-wider block mb-2">
                    Thông tin phòng
                  </span>
                  <div className="grid grid-cols-2 sm:grid-cols-3 gap-x-6 text-[14px]">
                    <div className="flex items-center justify-between py-2 border-b border-stay-border-subtle">
                      <span className="text-stay-text-secondary">Diện tích</span>
                      <span className="text-stay-text font-medium">
                        {post.room.area ? `${post.room.area} m²` : '—'}
                      </span>
                    </div>
                    <div className="flex items-center justify-between py-2 border-b border-stay-border-subtle">
                      <span className="text-stay-text-secondary">Tầng</span>
                      <span className="text-stay-text font-medium">
                        {post.room.floor ? `Tầng ${post.room.floor}` : '—'}
                      </span>
                    </div>
                    <div className="col-span-2 sm:col-span-1 flex items-center justify-between py-2 border-b border-stay-border-subtle">
                      <span className="text-stay-text-secondary">Tòa nhà</span>
                      <span className="text-stay-text font-medium truncate">
                        {post.room.buildingName || 'Phòng độc lập'}
                      </span>
                    </div>
                  </div>
                </div>
              )}

              {amenities.length > 0 && (
                <div>
                  <span className="text-xs font-semibold text-stay-text-secondary uppercase tracking-wider block mb-3">
                    Tiện nghi phòng
                  </span>
                  <div className="flex flex-wrap gap-2">
                    {amenities.map((item, idx) => (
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

            {/* Cột phải (5 cols): Chi phí dịch vụ & Thành viên nhóm */}
            <div className="lg:col-span-5 space-y-6">
              <div>
                <span className="text-xs font-semibold text-stay-text-secondary uppercase tracking-wider block mb-2">
                  Chi phí & dịch vụ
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

              <div>
                <span className="text-xs font-semibold text-stay-text-secondary uppercase tracking-wider block mb-2">
                  Thành viên nhóm
                </span>
                {post.members && post.members.length > 0 ? (
                  <div>
                    {post.members.map((m) => (
                      <div
                        key={m.userId}
                        className="flex items-center justify-between gap-3 py-2.5 border-b border-stay-border-subtle text-[14px]"
                      >
                        <div className="flex items-center gap-2.5 min-w-0">
                          <Link to={`/profile/${m.userId}`} className="shrink-0">
                            <Avatar
                              src={m.avatarUrl}
                              size={30}
                              className="bg-stay-primary-subtle text-stay-primary text-xs font-medium"
                            >
                              {m.fullName?.charAt(0)?.toUpperCase() || 'U'}
                            </Avatar>
                          </Link>
                          <div className="flex items-center gap-1.5 flex-wrap min-w-0">
                            <Link
                              to={`/profile/${m.userId}`}
                              className="text-stay-text hover:text-stay-primary transition-colors font-medium truncate"
                            >
                              {m.fullName}
                            </Link>
                            <BadWarningBadge
                              hasWarning={m.hasBadWarning}
                              warningCount={m.warningCount}
                              warningNote={m.warningNote}
                            />
                          </div>
                        </div>
                        <span className="text-xs text-stay-text-secondary shrink-0">
                          {m.isAuthor ? 'Chủ bài đăng' : 'Thành viên'}
                        </span>
                      </div>
                    ))}
                  </div>
                ) : (
                  <p className="text-[14px] text-stay-text-muted m-0">
                    Chưa có thành viên nào khác trong nhóm.
                  </p>
                )}
              </div>
            </div>
          </div>

          {/* TẦNG 3 (Full width): Bản đồ */}
          <div>
            {isHasRoom ? (
              <PostLocationMap
                latitude={post.latitude}
                longitude={post.longitude}
                address={post.areaName || post.room?.fullAddress || post.room?.addressDetail}
                roomName={
                  post.room?.name
                    ? /^phòng\s/i.test(post.room.name.trim())
                      ? post.room.name.trim()
                      : `Phòng ${post.room.name.trim()}`
                    : post.title
                }
                headless
              />
            ) : (
              <PostAreaCircleMap
                latitude={post.latitude}
                longitude={post.longitude}
                radiusKm={post.radiusKm}
                areaName={post.areaName}
                district={post.district}
                headless
              />
            )}
          </div>
        </div>
      </div>

      <ApplyRoommateModal
        open={applyModalOpen}
        onCancel={() => setApplyModalOpen(false)}
        onSubmit={handleApplySubmit}
        loading={isApplying}
      />
    </div>
  );
};
