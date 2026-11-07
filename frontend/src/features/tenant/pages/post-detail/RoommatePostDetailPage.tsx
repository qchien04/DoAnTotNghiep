import React, { useState } from 'react';
import { useParams, Link } from 'react-router-dom';
import { useRoommatePostDetail, useApplyToGroup, useLeaveRoommatePost } from '@/shared/hooks';
import { Skeleton } from '@/shared/components';
import {
  ArrowLeft,
  Share2,
  Flag,
  Users,
  ShieldAlert,
  MessageSquare,
  LogOut,
  Lock,
  Clock,
  XCircle,
  Building2,
  ExternalLink,
  Compass,
} from 'lucide-react';
import { message, Popconfirm, Tooltip, Avatar } from 'antd';
import { useAuthStore } from '@/stores/useAuthStore';
import { RoommateGroupChatDrawer } from '@/features/tenant/components/RoommateGroupChatDrawer';
import { PostHero } from './components/PostHero';
import { LifestyleInfoTable } from './components/LifestyleInfoTable';
import { ApplyRoommateModal } from './components/ApplyRoommateModal';
import { ReportPostModal } from './components/ReportPostModal';
import { PostServicesTable } from './components/PostServicesTable';
import { PostAreaCircleMap } from './components/PostAreaCircleMap';
import { PostLocationMap } from './components/PostLocationMap';

export const RoommatePostDetailPage: React.FC = () => {
  const { id } = useParams<{ id: string }>();
  const { post, isLoading } = useRoommatePostDetail(id);

  // Hook nộp đơn tham gia nhóm
  const { applyToGroup, isApplying } = useApplyToGroup();
  const { leavePost, isLeaving } = useLeaveRoommatePost();

  // Trạng thái modal
  const [applyModalOpen, setApplyModalOpen] = useState(false);
  const [hasApplied, setHasApplied] = useState(false);
  const [reportModalOpen, setReportModalOpen] = useState(false);
  const [chatDrawerOpen, setChatDrawerOpen] = useState(false);

  const { user } = useAuthStore();
  const isAuthor = Boolean(user?.id && post?.author?.id && String(post.author.id) === String(user.id));
  const applicationStatus = hasApplied ? 'PENDING' : post?.currentUserApplicationStatus;
  const isMember = Boolean(isAuthor || post?.isMember || applicationStatus === 'APPROVED');
  const isPending = applicationStatus === 'PENDING';
  const isRejected = applicationStatus === 'REJECTED';
  const isGroupFull = Boolean(post && post.currentRoommates >= post.neededRoommates + 1);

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
      // Handled in mutation hook
    }
  };

  const handleReportSubmit = () => {
    message.success('Đã gửi báo cáo vi phạm tới Ban Quản Trị thành công!');
    setReportModalOpen(false);
  };

  if (isLoading || !post) {
    return (
      <div className="max-w-6xl mx-auto px-4 py-10">
        <Skeleton active paragraph={{ rows: 10 }} />
      </div>
    );
  }

  const isHasRoom = post.postType === 'HAS_ROOM' || Boolean(post.room);
  const amenities = post.room?.amenities || [];

  return (
    <div className="min-h-[85vh] bg-stay-bg py-6 px-4 sm:px-6 lg:px-8">
      <div className="max-w-6xl mx-auto space-y-5">
        {/* Thanh điều hướng quay lại & Thao tác phụ */}
        <div className="flex items-center justify-between pb-2 border-b border-stay-border-subtle">
          <Link
            to="/roommates"
            className="inline-flex items-center gap-1.5  font-semibold text-stay-text-secondary hover:text-stay-primary transition-colors"
          >
            <ArrowLeft className="w-4 h-4" />
            <span>Quay lại danh sách tìm bạn</span>
          </Link>

          <div className="flex items-center gap-2">

            <button
              type="button"
              onClick={() => {
                navigator.clipboard?.writeText(window.location.href);
                message.success('Đã sao chép liên kết bài đăng!');
              }}
              className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg  font-medium border border-stay-border bg-stay-card-bg text-stay-text hover:text-stay-primary hover:border-stay-primary transition-colors cursor-pointer"
            >
              <Share2 className="w-3.5 h-3.5" />
              <span>Chia sẻ</span>
            </button>

            <button
              type="button"
              onClick={() => setReportModalOpen(true)}
              className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg  font-medium border border-stay-border bg-stay-card-bg text-rose-500 hover:bg-rose-500/10 transition-colors cursor-pointer"
            >
              <Flag className="w-3.5 h-3.5" />
              <span>Báo cáo</span>
            </button>
          </div>
        </div>

        {/* Bố cục 2 cột chính: Cột trái (Nội dung) & Cột phải (Chi phí & Hành động) */}
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
          {/* CỘT TRÁI: Nội dung chi tiết & Album & Lối sống */}
          <div className="lg:col-span-8 space-y-5">
            {/* 1. Header bài đăng, Album ảnh, Mô tả & Thói quen */}
            <div className="p-5 sm:p-6 rounded-2xl bg-stay-card-bg border border-stay-border shadow-xs space-y-4">
              <PostHero post={post} />

              {/* Mô tả chi tiết bài đăng */}
              <div className="pt-3 border-t border-stay-border-subtle space-y-1.5">
                <h3 className="text-sm font-bold text-stay-text m-0">
                  Mô tả bài đăng
                </h3>
                <div className="text-sm text-stay-text leading-relaxed whitespace-pre-line">
                  {post.description || 'Chưa có mô tả chi tiết cho bài đăng này.'}
                </div>
              </div>

              {/* Thói quen sinh hoạt */}
              <div className="pt-3 border-t border-stay-border-subtle">
                <LifestyleInfoTable post={post} />
              </div>
            </div>

            {/* 2. Thông tin phòng trọ hoặc Kế hoạch tìm phòng */}
            {isHasRoom ? (
              <div className="p-5 sm:p-6 rounded-2xl bg-stay-card-bg border border-stay-border shadow-xs space-y-4">
                <div className="flex items-center justify-between pb-2 border-b border-stay-border-subtle">
                  <h2 className="text-sm font-bold text-stay-text flex items-center gap-2 m-0">
                    <Building2 className="w-4 h-4 text-stay-primary" />
                    <span>Thông tin phòng trọ</span>
                  </h2>
                  {post.room && (
                    <Link
                      to={`/rooms/${post.room.id}`}
                      className="text-xs font-semibold text-stay-primary hover:underline flex items-center gap-1"
                    >
                      <span>Xem trên sàn</span>
                      <ExternalLink className="w-3.5 h-3.5" />
                    </Link>
                  )}
                </div>

                {/* Thông tin phòng & tòa nhà trong 1 element gọn gàng */}
                {post.room && (
                  <div className="text-sm text-stay-text space-y-1">
                    <p className="m-0">
                      <span className="text-stay-text-secondary">Phòng:</span> <strong>{post.room.name}</strong> - {post.room.buildingName || 'Phòng độc lập'} (Tầng {post.room.floor}, diện tích {post.room.area} m²)
                    </p>
                    <p className="m-0">
                      <span className="text-stay-text-secondary">Giá thuê niêm yết:</span> <strong>{post.room.listedPrice?.toLocaleString()} đ/tháng</strong>
                    </p>
                  </div>
                )}

                {/* Tiện nghi phòng trọ: liệt kê thẳng hàng đơn giản */}
                {amenities.length > 0 && (
                  <div className="text-sm text-stay-text pt-1">
                    <span className="text-stay-text-secondary font-medium">Tiện nghi: </span>
                    <span>{amenities.join(', ')}</span>
                  </div>
                )}

                {/* Bảng giá dịch vụ tiện ích */}
                {post.services && post.services.length > 0 && (
                  <PostServicesTable services={post.services} embedded />
                )}

                {/* Bản đồ vị trí phòng trọ */}
                <PostLocationMap
                  latitude={post.latitude || post.room?.latitude}
                  longitude={post.longitude || post.room?.longitude}
                  address={post.areaName || post.room?.addressDetail}
                  roomName={post.room ? `Phòng ${post.room.name}` : post.title}
                  embedded
                />
              </div>
            ) : (
              <div className="p-5 sm:p-6 rounded-2xl bg-stay-card-bg border border-stay-border shadow-xs space-y-4">
                <div className="flex items-center justify-between pb-2 border-b border-stay-border-subtle">
                  <h2 className="text-sm font-bold text-stay-text flex items-center gap-2 m-0">
                    <Compass className="w-4 h-4 text-emerald-600" />
                    <span>Kế hoạch tìm phòng</span>
                  </h2>
                  <span className="text-xs text-stay-text-muted">
                    Chưa chốt phòng cố định
                  </span>
                </div>

                <div className="text-sm text-stay-text space-y-1">
                  <p className="m-0">
                    <span className="text-stay-text-secondary">Khu vực tìm kiếm:</span> <strong>{post.areaName || post.district || 'Hà Nội'}</strong>
                  </p>
                  <p className="m-0">
                    <span className="text-stay-text-secondary">Ngân sách dự kiến:</span> <strong>{post.sharePrice?.toLocaleString()} đ/tháng/người</strong>
                  </p>
                  <p className="m-0">
                    <span className="text-stay-text-secondary">Quy mô nhóm:</span> <strong>{post.neededRoommates + 1} thành viên</strong>
                  </p>
                </div>

                <p className="text-xs text-stay-text-secondary leading-relaxed m-0">
                  * Nhóm chưa chốt phòng cụ thể, các thành viên sau khi tham gia sẽ cùng trao đổi và chọn phòng phù hợp.
                </p>

                {/* Bản đồ khoanh vùng tìm bạn quanh bán kính quét */}
                <PostAreaCircleMap
                  latitude={post.latitude}
                  longitude={post.longitude}
                  radiusKm={post.radiusKm}
                  areaName={post.areaName}
                  district={post.district}
                  embedded
                />
              </div>
            )}
          </div>

          {/* CỘT PHẢI: Sticky Sidebar Chi phí, Nút Ứng tuyển & Chủ phòng */}
          <div className="lg:col-span-4 space-y-4 lg:sticky lg:top-20">
            {/* Hộp chi phí & Hành động */}
            <div className="p-5 rounded-xl bg-stay-card-bg border border-stay-border shadow-xs space-y-4">
              <div>
                <span className="text-[11px] text-stay-text-muted uppercase tracking-wider block font-medium">
                  Chi phí chia sẻ dự kiến
                </span>
                <div className="flex items-baseline gap-1.5 mt-1">
                  <span className="text-2xl font-bold text-stay-primary">
                    {post.sharePrice.toLocaleString()} đ
                  </span>
                  <span className=" text-stay-text-secondary">/ người / tháng</span>
                </div>

                {post.totalRoomPrice && post.totalRoomPrice > 0 && (
                  <p className=" text-stay-text-muted mt-1">
                    Tổng tiền phòng: {post.totalRoomPrice.toLocaleString()} đ/tháng
                  </p>
                )}
              </div>

              {/* Tiến độ nhóm */}
              <div className="p-3 rounded-lg bg-stay-bg-app border border-stay-border space-y-2">
                <div className="flex items-center justify-between ">
                  <span className="text-stay-text-secondary flex items-center gap-1.5">
                    <Users className="w-3.5 h-3.5 text-stay-primary" />
                    <span>Tiến độ nhóm:</span>
                  </span>
                  <span className="font-bold text-stay-text">
                    {post.currentRoommates} / {post.neededRoommates + 1} người
                  </span>
                </div>
                <div className="w-full h-2 rounded-full bg-stay-card-bg border border-stay-border overflow-hidden">
                  <div
                    className="h-full bg-stay-primary rounded-full transition-all"
                    style={{
                      width: `${Math.min(
                        100,
                        (post.currentRoommates / (post.neededRoommates + 1)) * 100
                      )}%`,
                    }}
                  />
                </div>
              </div>

              {/* Nút hành động chính */}
              <div className="space-y-2.5">
                {isAuthor ? (
                  <div className="space-y-2">
                    <div className="p-2.5 rounded-xl bg-stay-bg-app border border-stay-border text-center text-xs text-stay-text-secondary font-medium">
                      👑 Bạn là chủ bài đăng này
                    </div>
                    {post.status !== 'OPEN' && (
                      <div className="p-2.5 rounded-xl bg-amber-500/10 border border-amber-500/30 text-center text-xs text-amber-700 dark:text-amber-400 font-medium">
                        Bài đăng này đang tạm đóng.
                      </div>
                    )}
                  </div>
                ) : isMember ? (
                  <div>

                  </div>
                ) : post.status !== 'OPEN' ? (
                  <div className="p-3.5 rounded-xl bg-amber-500/10 border border-amber-500/30 text-amber-800 dark:text-amber-400 text-xs space-y-1 text-center">
                    <div className="flex items-center justify-center gap-1.5 font-bold text-sm">
                      <Lock className="w-4 h-4 text-amber-600 shrink-0" />
                      <span>Bài đăng đã đóng</span>
                    </div>
                    <p className="text-stay-text-secondary">
                      Bài đăng này đã đóng. Hiện không nhận thêm đơn ứng tuyển.
                    </p>
                  </div>
                ) : isPending ? (
                  <div className="p-3 rounded-xl bg-amber-500/10 border border-amber-500/30 text-amber-800 dark:text-amber-400 text-xs space-y-1">
                    <div className="flex items-center gap-1.5 font-semibold">
                      <Clock className="w-4 h-4 text-amber-600 shrink-0" />
                      <span>Hồ sơ đang chờ duyệt</span>
                    </div>
                  </div>
                ) : isRejected ? (
                  <div className="space-y-2">
                    <div className="p-3 rounded-xl bg-rose-500/10 border border-rose-500/30 text-rose-700 dark:text-rose-400 text-xs space-y-1">
                      <span className="font-semibold block">Đơn ứng tuyển chưa được chấp thuận</span>
                      {post.rejectReason && (
                        <p className="text-[11px] italic">"{post.rejectReason}"</p>
                      )}
                    </div>
                    <button
                      type="button"
                      onClick={() => setApplyModalOpen(true)}
                      className="w-full h-10 rounded-xl text-xs font-semibold bg-stay-primary hover:bg-stay-primary-hover text-white transition-colors flex items-center justify-center gap-2 cursor-pointer shadow-xs"
                    >
                      <span>Nộp lại đơn ứng tuyển</span>
                    </button>
                  </div>
                ) : (
                  <div className="space-y-1.5">
                    <button
                      type="button"
                      onClick={() => setApplyModalOpen(true)}
                      className="w-full h-11 rounded-xl text-sm font-semibold bg-stay-primary hover:bg-stay-primary-hover text-white transition-colors flex items-center justify-center gap-2 cursor-pointer shadow-xs"
                    >
                      <span>Ứng tuyển vào nhóm ở ghép</span>
                    </button>
                    {isGroupFull && (
                      <p className="text-[11px] text-stay-text-muted text-center px-1">
                        * Nhóm hiện đã đủ người. Đơn của bạn sẽ được lưu ở trạng thái chờ duyệt.
                      </p>
                    )}
                  </div>
                )}

                {/* Nút mở Trò chuyện nhóm */}
                {isMember ? (
                  <button
                    type="button"
                    onClick={() => setChatDrawerOpen(true)}
                    className="w-full h-10 rounded-xl text-sm font-semibold border border-stay-primary/30 bg-stay-primary-subtle text-stay-primary hover:bg-stay-primary hover:text-white transition-all flex items-center justify-center gap-2 cursor-pointer shadow-2xs"
                  >
                    <MessageSquare className="w-4 h-4" />
                    <span>Trò chuyện nhóm ở ghép</span>
                  </button>
                ) : (
                  <Tooltip title={isPending ? 'Hồ sơ đang chờ duyệt. Chỉ thành viên chính thức mới được vào nhóm chat.' : 'Chỉ thành viên chính thức mới có thể vào phòng trò chuyện nhóm.'}>
                    <button
                      type="button"
                      disabled
                      className="w-full h-10 rounded-xl text-xs font-semibold border border-stay-border bg-stay-bg-app text-stay-text-muted transition-all flex items-center justify-center gap-2 cursor-not-allowed opacity-70"
                    >
                      <Lock className="w-3.5 h-3.5" />
                      <span>Trò chuyện nhóm (Chỉ dành cho thành viên)</span>
                    </button>
                  </Tooltip>
                )}

                {/* Nút Rời khỏi nhóm hoặc Hủy đơn */}
                {isAuthor ? (
                  <Popconfirm
                    title="Xác nhận đóng bài đăng ở ghép?"
                    description="Bạn là chủ bài đăng. Đóng bài đăng đồng nghĩa với việc kết thúc tìm kiếm và đóng nhóm."
                    okText="Xác nhận đóng"
                    cancelText="Hủy"
                    okButtonProps={{ danger: true, loading: isLeaving }}
                    onConfirm={async () => {
                      await leavePost(post.id);
                    }}
                  >
                    <button
                      type="button"
                      disabled={isLeaving}
                      className="w-full h-9 rounded-xl text-xs font-semibold border border-rose-200 dark:border-rose-900/60 bg-rose-50/50 dark:bg-rose-950/20 text-rose-600 dark:text-rose-400 hover:bg-rose-100/60 transition-all flex items-center justify-center gap-1.5 cursor-pointer mt-1"
                    >
                      <LogOut className="w-3.5 h-3.5" />
                      <span>Đóng bài đăng ở ghép</span>
                    </button>
                  </Popconfirm>
                ) : isMember ? (
                  <Popconfirm
                    title="Xác nhận rời khỏi nhóm ở ghép?"
                    description="Bạn sẽ rút khỏi nhóm và mất quyền truy cập vào kênh trò chuyện nhóm."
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
                      className="w-full h-9 rounded-xl text-xs font-semibold border border-rose-200 dark:border-rose-900/60 bg-rose-50/50 dark:bg-rose-950/20 text-rose-600 dark:text-rose-400 hover:bg-rose-100/60 transition-all flex items-center justify-center gap-1.5 cursor-pointer mt-1"
                    >
                      <LogOut className="w-3.5 h-3.5" />
                      <span>Rời khỏi nhóm ở ghép</span>
                    </button>
                  </Popconfirm>
                ) : isPending ? (
                  <Popconfirm
                    title="Xác nhận hủy đơn ứng tuyển?"
                    description="Bạn có chắc chắn muốn hủy đơn xin tham gia nhóm ở ghép này?"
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
                      className="w-full h-9 rounded-xl text-xs font-semibold border border-amber-300 dark:border-amber-900/60 bg-amber-50/50 dark:bg-amber-950/20 text-amber-700 dark:text-amber-400 hover:bg-amber-100/60 transition-all flex items-center justify-center gap-1.5 cursor-pointer mt-1"
                    >
                      <XCircle className="w-3.5 h-3.5" />
                      <span>Hủy đơn xin vào nhóm</span>
                    </button>
                  </Popconfirm>
                ) : null}
              </div>
            </div>

            {/* Danh sách thành viên chính thức của nhóm */}
            <div className="p-4 rounded-xl bg-stay-card-bg border border-stay-border space-y-3">
              <div className="flex items-center justify-between">
                <h3 className="font-bold text-sm text-stay-text flex items-center gap-2">
                  <Users className="w-4 h-4 text-stay-primary" />
                  <span>Thành viên nhóm</span>
                </h3>
              </div>

              <div className="space-y-2 pt-1">
                {post.members && post.members.length > 0 ? (
                  post.members.map((m) => (
                    <div
                      key={m.userId}
                      className="flex items-center justify-between p-2 rounded-lg bg-stay-bg-app border border-stay-border text-xs"
                    >
                      <div className="flex items-center gap-2.5 min-w-0">
                        <Avatar
                          src={m.avatarUrl}
                          className="bg-stay-primary/10 text-stay-primary text-xs font-bold shrink-0"
                        >
                          {m.fullName?.charAt(0)?.toUpperCase() || 'U'}
                        </Avatar>
                        <div className="min-w-0">
                          <span className="font-semibold text-stay-text truncate block">{m.fullName}</span>
                          <span className="text-[11px] text-stay-text-secondary">
                            {m.isAuthor ? 'Chủ bài đăng' : 'Thành viên chính thức'}
                          </span>
                        </div>
                      </div>
                    </div>
                  ))
                ) : (
                  <div className="text-xs text-stay-text-muted p-2">
                    Chưa có thành viên nào khác trong nhóm
                  </div>
                )}
              </div>
            </div>

            {/* Thông tin người đăng */}
            {/* <HostInfoCard post={post} /> */}

            {/* Lưu ý an toàn */}
            <div className="p-4 rounded-xl bg-stay-card-bg border border-stay-border space-y-2">
              <h3 className=" font-bold text-stay-text flex items-center gap-1.5">
                <ShieldAlert className="w-3.5 h-3.5 text-amber-500 shrink-0" />
                <span>Lưu ý an toàn khi ở ghép</span>
              </h3>
              <ul className="text-[11px] text-stay-text-secondary space-y-1.5 list-disc pl-4 leading-relaxed">
                <li>Gặp mặt trực tiếp và trao đổi kỹ thói quen sinh hoạt trước khi dọn vào.</li>
                <li>Thống nhất rõ ràng cách chia hóa đơn điện nước và quy định tiền cọc.</li>
              </ul>
            </div>
          </div>
        </div>

        {/* Modal Ứng tuyển & Báo cáo */}
        <ApplyRoommateModal
          open={applyModalOpen}
          onCancel={() => setApplyModalOpen(false)}
          onSubmit={handleApplySubmit}
          loading={isApplying}
        />

        <ReportPostModal
          open={reportModalOpen}
          onCancel={() => setReportModalOpen(false)}
          onSubmit={handleReportSubmit}
        />

        {/* Drawer Trò chuyện nhóm thời gian thực */}
        <RoommateGroupChatDrawer
          isOpen={chatDrawerOpen}
          onClose={() => setChatDrawerOpen(false)}
          postId={post.id}
          postTitle={post.title}
        />
      </div>
    </div>
  );
};
