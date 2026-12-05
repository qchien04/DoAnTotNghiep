import React, { useEffect, useMemo, useRef, useState } from 'react';
import { Link, useLocation } from 'react-router-dom';
import { Avatar, Input, Popconfirm, Spin } from 'antd';
import {
  ArrowLeft,
  Check,
  CheckCircle2,
  ChevronRight,
  Lock,
  LogOut,
  MessageSquare,
  RotateCcw,
  Search,
  Send,
  UserX,
  Users,
  X,
  XCircle,
} from 'lucide-react';
import { useAuthStore } from '@/stores/useAuthStore';
import { useFloatingChatStore } from '@/stores/useFloatingChatStore';
import {
  useApplications,
  useApproveApplication,
  useCloseRoommatePost,
  useCompleteRoommatePost,
  useKickMember,
  useLeaveRoommatePost,
  useMyRoommatePosts,
  useRejectApplication,
  useReopenRoommatePost,
  useRoommateChat,
} from '@/shared/hooks';
import { RoommateApplication } from '@/shared/types/tenant';
import { ReviewApplicantModal } from '@/features/tenant/pages/my-posts/components/ReviewApplicantModal';
import { RejectApplicantModal } from '@/features/tenant/pages/my-posts/components/RejectApplicantModal';
import { buildGroupMembers, splitApplications } from '@/features/tenant/pages/my-posts/utils/roommateGroupUtils';

const HIDDEN_PATHS = ['/login', '/register', '/forgot-password', '/chat'];

const formatTime = (iso?: string) => {
  if (!iso) return '';
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) return '';
  return date.toLocaleTimeString('vi-VN', { hour: '2-digit', minute: '2-digit' });
};

const formatGender = (gender?: string) => {
  if (gender === 'MALE') return 'Nam';
  if (gender === 'FEMALE') return 'Nữ';
  return null;
};

export const RoommateChatDock: React.FC = () => {
  const location = useLocation();
  const { isAuthenticated, user } = useAuthStore();
  const {
    isListOpen,
    activePostId,
    activePostTitle,
    activeTab,
    toggleList,
    closeList,
    openChat,
    setActiveTab,
    closeChat,
    reset,
  } = useFloatingChatStore();

  const [roomQuery, setRoomQuery] = useState('');
  const [inputText, setInputText] = useState('');
  const messagesEndRef = useRef<HTMLDivElement>(null);

  // State duyệt / từ chối ứng viên
  const [reviewApplicant, setReviewApplicant] = useState<RoommateApplication | null>(null);
  const [reviewModalOpen, setReviewModalOpen] = useState(false);
  const [rejectModalOpen, setRejectModalOpen] = useState(false);
  const [rejectReason, setRejectReason] = useState('Thói quen sinh hoạt chưa phù hợp với nhóm');

  const isHiddenRoute = HIDDEN_PATHS.some((p) => location.pathname.startsWith(p));
  const shouldEnable = isAuthenticated && !isHiddenRoute;

  useEffect(() => {
    if (!isAuthenticated) {
      reset();
    }
  }, [isAuthenticated, reset]);

  const {
    pageInfo,
    isLoading: isPostsLoading,
    refetch: refetchMyPosts,
  } = useMyRoommatePosts({ page: 0, size: 50 }, shouldEnable);
  const myPosts = pageInfo?.items ?? [];

  const activePost = useMemo(
    () => myPosts.find((p) => String(p.id) === String(activePostId)) || null,
    [myPosts, activePostId]
  );

  const isAuthor = Boolean(
    user?.id && activePost?.author?.id && String(activePost.author.id) === String(user.id)
  );
  const isPostOpen = activePost?.status === 'OPEN';
  const isGroupFull = Boolean(
    activePost && activePost.currentRoommates >= activePost.neededRoommates + 1
  );

  const filteredPosts = useMemo(() => {
    const q = roomQuery.trim().toLowerCase();
    if (!q) return myPosts;
    return myPosts.filter((p) => {
      const title = (p.title || '').toLowerCase();
      const area = (p.areaName || p.district || '').toLowerCase();
      return title.includes(q) || area.includes(q);
    });
  }, [myPosts, roomQuery]);

  // Real-time chat cho phòng đang chọn
  const {
    messages,
    isLoading: isMessagesLoading,
    isError: isMessagesError,
    isConnected,
    isSending,
    sendMessage,
  } = useRoommateChat({
    postId: activePostId ?? undefined,
    enabled: shouldEnable && Boolean(activePostId),
  });

  // Quản lý thành viên & đơn ứng tuyển cho phòng đang chọn
  const {
    applications,
    isLoading: isAppsLoading,
    refetch: refetchApps,
  } = useApplications(shouldEnable && activePostId ? String(activePostId) : '');

  const { approveApplication, isApproving } = useApproveApplication();
  const { rejectApplication } = useRejectApplication();
  const { kickMember, isKicking } = useKickMember();
  const { closePost } = useCloseRoommatePost();
  const { completePost } = useCompleteRoommatePost();
  const { reopenPost } = useReopenRoommatePost();
  const { leavePost, isLeaving } = useLeaveRoommatePost();

  const { pendingApplications, approvedMembers } = useMemo(
    () => splitApplications(applications),
    [applications]
  );

  const groupMembers = useMemo(
    () => buildGroupMembers(activePost, approvedMembers),
    [activePost, approvedMembers]
  );

  useEffect(() => {
    setInputText('');
  }, [activePostId]);

  useEffect(() => {
    if (activePostId && activeTab === 'chat') {
      messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
    }
  }, [messages, activePostId, activeTab]);

  if (!shouldEnable) {
    return null;
  }

  const totalPendingCount = myPosts.reduce(
    (sum, p) => sum + Number(p.pendingApplicantsCount || 0),
    0
  );

  const handleSend = async () => {
    if (!inputText.trim() || isSending) return;
    const text = inputText;
    setInputText('');
    await sendMessage(text);
  };

  const handleKeyDown = (e: React.KeyboardEvent<HTMLTextAreaElement>) => {
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault();
      handleSend();
    }
  };

  const handleQuickApprove = async (app: RoommateApplication) => {
    try {
      await approveApplication(app.id);
      setReviewModalOpen(false);
      refetchApps();
      refetchMyPosts();
    } catch {
      // Handled in mutation hook
    }
  };

  const handleConfirmReject = async () => {
    if (!reviewApplicant) return;
    try {
      await rejectApplication({ applicationId: reviewApplicant.id, reason: rejectReason });
      setRejectModalOpen(false);
      setReviewModalOpen(false);
      refetchApps();
      refetchMyPosts();
    } catch {
      // Handled in mutation hook
    }
  };

  const handleKick = async (app: RoommateApplication) => {
    if (!activePostId) return;
    try {
      await kickMember({ postId: activePostId, applicationId: app.id });
      refetchApps();
      refetchMyPosts();
    } catch {
      // Handled in mutation hook
    }
  };

  const handleCompletePost = async () => {
    if (!activePost) return;
    try {
      await completePost(activePost.id);
      refetchMyPosts();
    } catch {
      // Handled in mutation hook
    }
  };

  const handleTogglePostStatus = async () => {
    if (!activePost) return;
    try {
      if (activePost.status === 'OPEN') {
        await closePost(activePost.id);
      } else {
        await reopenPost(activePost.id);
      }
      refetchMyPosts();
    } catch {
      // Handled in mutation hook
    }
  };

  const handleLeave = async () => {
    if (!activePostId) return;
    try {
      await leavePost(activePostId);
      closeChat();
      refetchMyPosts();
    } catch {
      // Handled in mutation hook
    }
  };

  const pendingBadgeCount = isAuthor ? pendingApplications.length : 0;

  return (
    <>
      {(isListOpen || activePostId != null) && (
        <div className="fixed bottom-20 right-4 sm:right-5 z-50 flex items-end gap-3 pointer-events-none">
          {/* CỬA SỔ CHAT & QUẢN LÝ NHÓM BÊN CẠNH */}
          {activePostId != null && (
            <div className="pointer-events-auto w-[calc(100vw-2rem)] sm:w-[376px] h-[490px] max-h-[calc(100vh-6.5rem)] bg-stay-card-bg border border-stay-border rounded-2xl shadow-xl flex flex-col overflow-hidden">
              {/* Header */}
              <div className="px-3.5 pt-2.5 pb-2 border-b border-stay-border bg-stay-card-bg space-y-2">
                <div className="flex items-center justify-between gap-2">
                  <div className="flex items-center gap-2 min-w-0">
                    {isListOpen && (
                      <button
                        type="button"
                        onClick={closeChat}
                        className="sm:hidden p-1 rounded-lg text-stay-text-secondary hover:bg-stay-bg-app cursor-pointer"
                        aria-label="Quay lại danh sách"
                      >
                        <ArrowLeft className="w-4 h-4" />
                      </button>
                    )}
                    <div className="min-w-0">
                      <Link
                        to={`/roommates/${activePostId}`}
                        className="text-[13px] font-semibold text-stay-text hover:text-stay-primary truncate block transition-colors"
                      >
                        {activePost?.title || activePostTitle || 'Nhóm ở ghép'}
                      </Link>
                      <span className="inline-flex items-center gap-1.5 text-[11px] text-stay-text-secondary">
                        <span
                          className={`w-1.5 h-1.5 rounded-full ${isConnected ? 'bg-emerald-500' : 'bg-amber-400'
                            }`}
                        />
                        <span>
                          {isConnected ? 'Trực tuyến' : 'Đang kết nối...'}
                          {activePost
                            ? ` · ${activePost.currentRoommates}/${activePost.neededRoommates + 1} người`
                            : ''}
                        </span>
                      </span>
                    </div>
                  </div>

                  <button
                    type="button"
                    onClick={closeChat}
                    className="p-1.5 rounded-lg text-stay-text-muted hover:text-stay-text hover:bg-stay-bg-app transition-colors cursor-pointer shrink-0"
                    aria-label="Đóng cửa sổ chat"
                  >
                    <X className="w-4 h-4" />
                  </button>
                </div>

                {/* Thanh chuyển tab Trò chuyện / Thành viên & Duyệt */}
                <div className="grid grid-cols-2 gap-1 p-0.5 rounded-lg bg-stay-bg-app border border-stay-border-subtle text-xs">
                  <button
                    type="button"
                    onClick={() => setActiveTab('chat')}
                    className={`h-7 rounded-md font-medium inline-flex items-center justify-center gap-1.5 transition-colors cursor-pointer ${activeTab === 'chat'
                      ? 'bg-stay-card-bg text-stay-text shadow-2xs'
                      : 'text-stay-text-secondary hover:text-stay-text'
                      }`}
                  >
                    <MessageSquare className="w-3.5 h-3.5" />
                    <span>Trò chuyện</span>
                  </button>
                  <button
                    type="button"
                    onClick={() => setActiveTab('manage')}
                    className={`h-7 rounded-md font-medium inline-flex items-center justify-center gap-1.5 transition-colors cursor-pointer ${activeTab === 'manage'
                      ? 'bg-stay-card-bg text-stay-text shadow-2xs'
                      : 'text-stay-text-secondary hover:text-stay-text'
                      }`}
                  >
                    <Users className="w-3.5 h-3.5" />
                    <span>{isAuthor ? 'Thành viên & Đơn' : 'Thành viên'}</span>
                    {pendingBadgeCount > 0 && (
                      <span className="min-w-[16px] h-4 px-1 rounded-full bg-stay-primary text-white text-[10px] font-semibold inline-flex items-center justify-center tabular-nums">
                        {pendingBadgeCount}
                      </span>
                    )}
                  </button>
                </div>
              </div>

              {activeTab === 'chat' ? (
                <>
                  {/* Nội dung tin nhắn */}
                  <div className="flex-1 overflow-y-auto p-3.5 space-y-3 bg-stay-bg-app/70">
                    {isMessagesLoading ? (
                      <div className="h-full flex items-center justify-center">
                        <Spin size="small" />
                      </div>
                    ) : isMessagesError ? (
                      <div className="h-full flex flex-col items-center justify-center text-center px-5">
                        <Lock className="w-6 h-6 text-rose-500 mb-2" />
                        <p className="text-xs font-medium text-stay-text m-0">
                          Chưa thể truy cập phòng chat này
                        </p>
                        <p className="text-[11px] text-stay-text-secondary mt-1 m-0">
                          Chỉ trưởng nhóm và thành viên đã duyệt mới có thể nhắn tin.
                        </p>
                      </div>
                    ) : messages.length === 0 ? (
                      <div className="h-full flex flex-col items-center justify-center text-center px-5">
                        <p className="text-xs font-medium text-stay-text m-0">Chưa có tin nhắn nào</p>
                        <p className="text-[11px] text-stay-text-secondary mt-1 m-0">
                          Gửi lời chào để bắt đầu trao đổi với nhóm.
                        </p>
                      </div>
                    ) : (
                      messages.map((msg) => {
                        const isMe = String(msg.senderId) === String(user?.id);
                        return (
                          <div
                            key={msg.id}
                            className={`flex gap-2 ${isMe ? 'justify-end' : 'justify-start'}`}
                          >
                            {!isMe && (
                              <Avatar
                                src={msg.senderAvatar}
                                size={26}
                                className="shrink-0 bg-stay-primary-subtle text-stay-primary text-[11px] font-medium mt-0.5"
                              >
                                {msg.senderName?.charAt(0)?.toUpperCase() || 'U'}
                              </Avatar>
                            )}

                            <div
                              className={`max-w-[78%] flex flex-col ${isMe ? 'items-end' : 'items-start'
                                }`}
                            >
                              {!isMe && (
                                <span className="text-[11px] text-stay-text-secondary mb-0.5 px-1">
                                  {msg.senderName}
                                </span>
                              )}
                              <div
                                className={`px-3 py-2 rounded-2xl text-[13px] leading-relaxed break-words ${isMe
                                  ? 'bg-stay-primary text-white rounded-tr-xs'
                                  : 'bg-stay-card-bg text-stay-text border border-stay-border rounded-tl-xs'
                                  }`}
                              >
                                {msg.content}
                              </div>
                              <span className="text-[10px] text-stay-text-muted mt-0.5 px-1">
                                {formatTime(msg.createdAt)}
                              </span>
                            </div>
                          </div>
                        );
                      })
                    )}
                    <div ref={messagesEndRef} />
                  </div>

                  {/* Ô nhập tin nhắn */}
                  <div className="p-2.5 bg-stay-card-bg border-t border-stay-border flex items-end gap-2">
                    <Input.TextArea
                      value={inputText}
                      onChange={(e) => setInputText(e.target.value)}
                      onKeyDown={handleKeyDown}
                      placeholder="Nhập tin nhắn..."
                      autoSize={{ minRows: 1, maxRows: 3 }}
                      disabled={isSending || isMessagesError}
                      className="rounded-xl! text-[13px]! py-1.5! px-3! border-stay-border!"
                    />
                    <button
                      type="button"
                      onClick={handleSend}
                      disabled={!inputText.trim() || isSending || isMessagesError}
                      className="h-9 w-9 rounded-xl bg-stay-primary hover:bg-stay-primary-hover disabled:opacity-45 text-white flex items-center justify-center shrink-0 transition-colors cursor-pointer"
                      aria-label="Gửi tin nhắn"
                    >
                      <Send className="w-4 h-4" />
                    </button>
                  </div>
                </>
              ) : (
                /* TAB QUẢN LÝ THÀNH VIÊN & DUYỆT ĐƠN */
                <>
                  <div className="flex-1 overflow-y-auto p-3.5 space-y-4 bg-stay-bg-app/50">
                    {isAppsLoading ? (
                      <div className="h-full flex items-center justify-center">
                        <Spin size="small" />
                      </div>
                    ) : (
                      <>
                        {activePost && !isPostOpen && (
                          <div className="p-2.5 rounded-lg bg-stay-card-bg border border-stay-border text-xs text-stay-text-secondary">
                            {activePost.status === 'COMPLETED'
                              ? 'Bài đăng đã hoàn thành'
                              : 'Bài đăng đang đóng'}{' '}
                            — tạm ngừng nhận đơn mới và duyệt thêm thành viên.
                          </div>
                        )}

                        {isAuthor && isPostOpen && isGroupFull && (
                          <div className="p-2.5 rounded-lg bg-amber-500/10 border border-amber-500/30 text-xs text-amber-700 dark:text-amber-400">
                            Nhóm đã đủ {activePost?.currentRoommates}/
                            {(activePost?.neededRoommates ?? 0) + 1} người. Cần mời bớt thành viên
                            trước khi duyệt thêm.
                          </div>
                        )}

                        {/* Đơn chờ duyệt (chỉ cho Trưởng nhóm) */}
                        {isAuthor && (
                          <div className="space-y-2">
                            <div className="flex items-center justify-between">
                              <span className="text-xs font-semibold uppercase tracking-wider text-stay-text-secondary">
                                Đơn chờ duyệt ({pendingApplications.length})
                              </span>
                            </div>

                            {pendingApplications.length === 0 ? (
                              <div className="p-3 rounded-xl bg-stay-card-bg border border-stay-border text-xs text-stay-text-secondary">
                                Không có đơn ứng tuyển nào đang chờ duyệt.
                              </div>
                            ) : (
                              <div className="space-y-2">
                                {pendingApplications.map((app) => {
                                  const genderText = formatGender(app.gender);
                                  const habits = [
                                    genderText,
                                    app.isSmoking ? 'Hút thuốc' : 'Không hút thuốc',
                                    app.isPet ? 'Nuôi thú cưng' : 'Không thú cưng',
                                  ]
                                    .filter(Boolean)
                                    .join(' · ');

                                  return (
                                    <div
                                      key={app.id}
                                      className="p-3 rounded-xl bg-stay-card-bg border border-stay-border space-y-2"
                                    >
                                      <div className="flex items-start justify-between gap-2">
                                        <div className="flex items-center gap-2.5 min-w-0">
                                          <Avatar
                                            src={app.applicant?.avatarUrl}
                                            size={32}
                                            className="bg-stay-primary-subtle text-stay-primary text-xs shrink-0"
                                          >
                                            {app.applicant?.fullName?.charAt(0)?.toUpperCase() ||
                                              'U'}
                                          </Avatar>
                                          <div className="min-w-0">
                                            <p className="text-[13px] font-medium text-stay-text truncate m-0">
                                              {app.applicant?.fullName || `Ứng viên #${app.id}`}
                                            </p>
                                            <p className="text-[11px] text-stay-text-secondary truncate m-0">
                                              {app.applicant?.phone || 'Chưa có SĐT'}
                                            </p>
                                          </div>
                                        </div>

                                        <button
                                          type="button"
                                          onClick={() => {
                                            setReviewApplicant(app);
                                            setReviewModalOpen(true);
                                          }}
                                          className="text-xs text-stay-primary hover:underline bg-transparent border-0 p-0 cursor-pointer shrink-0"
                                        >
                                          Hồ sơ
                                        </button>
                                      </div>

                                      <p className="text-[11px] text-stay-text-muted m-0">{habits}</p>

                                      {app.introMessage && (
                                        <p className="text-xs text-stay-text-secondary line-clamp-2 m-0">
                                          “{app.introMessage}”
                                        </p>
                                      )}

                                      {isPostOpen && (
                                        <div className="flex items-center justify-end gap-2 pt-1.5 border-t border-stay-border-subtle">
                                          <button
                                            type="button"
                                            onClick={() => {
                                              setReviewApplicant(app);
                                              setRejectModalOpen(true);
                                            }}
                                            className="h-7 px-2.5 rounded-lg border border-stay-border text-xs text-rose-600 hover:bg-rose-50 dark:hover:bg-rose-950/30 transition-colors cursor-pointer"
                                          >
                                            Từ chối
                                          </button>
                                          <button
                                            type="button"
                                            disabled={isGroupFull || isApproving}
                                            onClick={() => handleQuickApprove(app)}
                                            className="h-7 px-2.5 rounded-lg bg-stay-primary hover:bg-stay-primary-hover disabled:opacity-45 text-white text-xs font-medium inline-flex items-center gap-1 transition-colors cursor-pointer"
                                          >
                                            <Check className="w-3.5 h-3.5" />
                                            <span>Duyệt vào nhóm</span>
                                          </button>
                                        </div>
                                      )}
                                    </div>
                                  );
                                })}
                              </div>
                            )}
                          </div>
                        )}

                        {/* Thành viên nhóm */}
                        <div className="space-y-2">
                          <span className="text-xs font-semibold uppercase tracking-wider text-stay-text-secondary block">
                            Thành viên ({groupMembers.length}/
                            {(activePost?.neededRoommates ?? 0) + 1})
                          </span>

                          <div className="bg-stay-card-bg border border-stay-border rounded-xl divide-y divide-stay-border-subtle">
                            {groupMembers.map((member) => (
                              <div
                                key={member.id}
                                className="px-3 py-2.5 flex items-center justify-between gap-2"
                              >
                                <div className="flex items-center gap-2.5 min-w-0">
                                  <Avatar
                                    src={member.avatar}
                                    size={30}
                                    className="bg-stay-primary-subtle text-stay-primary text-xs shrink-0"
                                  >
                                    {member.name.charAt(0).toUpperCase()}
                                  </Avatar>
                                  <div className="min-w-0">
                                    <div className="flex items-center gap-1.5">
                                      <p className="text-[13px] font-medium text-stay-text truncate m-0">
                                        {member.name}
                                      </p>
                                      {member.isAuthor && (
                                        <span className="text-[11px] text-stay-primary font-medium shrink-0">
                                          · Trưởng nhóm
                                        </span>
                                      )}
                                    </div>
                                    <p className="text-[11px] text-stay-text-secondary m-0">
                                      {member.phone || '—'}
                                    </p>
                                  </div>
                                </div>

                                {isAuthor && !member.isAuthor && member.rawApplication && (
                                  <Popconfirm
                                    title="Mời ra khỏi nhóm?"
                                    description={`Xác nhận mời ${member.name} ra khỏi nhóm ở ghép? Trạng thái bài đăng sẽ giữ nguyên.`}
                                    okText="Đồng ý"
                                    cancelText="Hủy"
                                    okButtonProps={{ danger: true, loading: isKicking }}
                                    onConfirm={() =>
                                      member.rawApplication && handleKick(member.rawApplication)
                                    }
                                  >
                                    <button
                                      type="button"
                                      className="p-1.5 rounded-lg text-stay-text-muted hover:text-rose-600 hover:bg-rose-50 dark:hover:bg-rose-950/30 transition-colors cursor-pointer shrink-0"
                                      title="Mời ra khỏi nhóm"
                                    >
                                      <UserX className="w-3.5 h-3.5" />
                                    </button>
                                  </Popconfirm>
                                )}
                              </div>
                            ))}
                          </div>
                        </div>
                      </>
                    )}
                  </div>

                  {/* Footer trạng thái bài / Rời nhóm */}
                  {activePost && (
                    <div className="px-3.5 py-2.5 bg-stay-card-bg border-t border-stay-border flex items-center justify-between gap-2 text-xs">
                      <span className="text-stay-text-secondary">
                        Trạng thái:{' '}
                        <strong className="text-stay-text">
                          {isPostOpen
                            ? 'Đang tìm'
                            : activePost.status === 'COMPLETED'
                              ? 'Hoàn thành'
                              : 'Đã đóng'}
                        </strong>
                      </span>

                      {isAuthor ? (
                        isPostOpen ? (
                          <div className="flex items-center gap-1.5">
                            <Popconfirm
                              title="Hoàn thành bài đăng?"
                              description="Bài đăng sẽ chuyển sang Hoàn thành và ngừng nhận đơn mới."
                              okText="Hoàn thành"
                              cancelText="Hủy"
                              onConfirm={handleCompletePost}
                            >
                              <button
                                type="button"
                                className="h-7 px-2 rounded-lg border border-emerald-600/30 text-xs font-medium text-emerald-700 dark:text-emerald-400 hover:bg-emerald-50 dark:hover:bg-emerald-950/30 inline-flex items-center gap-1 transition-colors cursor-pointer"
                              >
                                <CheckCircle2 className="w-3.5 h-3.5" />
                                <span>Hoàn thành</span>
                              </button>
                            </Popconfirm>
                            <Popconfirm
                              title="Đóng bài đăng?"
                              description="Bài đăng sẽ ngừng hiển thị và không nhận thêm đơn mới."
                              okText="Đóng bài"
                              cancelText="Hủy"
                              okButtonProps={{ danger: true }}
                              onConfirm={handleTogglePostStatus}
                            >
                              <button
                                type="button"
                                className="h-7 px-2 rounded-lg border border-stay-border text-xs font-medium text-rose-600 hover:bg-rose-50 dark:hover:bg-rose-950/30 inline-flex items-center gap-1 transition-colors cursor-pointer"
                              >
                                <XCircle className="w-3.5 h-3.5" />
                                <span>Đóng bài</span>
                              </button>
                            </Popconfirm>
                          </div>
                        ) : (
                          <Popconfirm
                            title="Mở lại bài đăng?"
                            description="Bài đăng sẽ mở lại công khai để nhận đơn mới."
                            okText="Mở lại"
                            cancelText="Hủy"
                            onConfirm={handleTogglePostStatus}
                          >
                            <button
                              type="button"
                              className="h-7 px-2.5 rounded-lg border border-stay-primary/40 text-xs font-medium text-stay-primary hover:bg-stay-primary-subtle inline-flex items-center gap-1 transition-colors cursor-pointer"
                            >
                              <RotateCcw className="w-3.5 h-3.5" />
                              <span>Mở lại</span>
                            </button>
                          </Popconfirm>
                        )
                      ) : (
                        <Popconfirm
                          title="Rời khỏi nhóm ở ghép?"
                          description="Bạn sẽ không còn truy cập kênh chat của nhóm này."
                          okText="Rời nhóm"
                          cancelText="Hủy"
                          okButtonProps={{ danger: true, loading: isLeaving }}
                          onConfirm={handleLeave}
                        >
                          <button
                            type="button"
                            className="h-7 px-2.5 rounded-lg border border-stay-border text-xs font-medium text-rose-600 hover:bg-rose-50 dark:hover:bg-rose-950/30 inline-flex items-center gap-1 transition-colors cursor-pointer"
                          >
                            <LogOut className="w-3.5 h-3.5" />
                            <span>Rời nhóm</span>
                          </button>
                        </Popconfirm>
                      )}
                    </div>
                  )}
                </>
              )}
            </div>
          )}

          {/* DANH SÁCH PHÒNG CHAT Ở GHÉP */}
          {isListOpen && (
            <div
              className={`pointer-events-auto w-[calc(100vw-2rem)] sm:w-[310px] h-[440px] max-h-[calc(100vh-6.5rem)] bg-stay-card-bg border border-stay-border rounded-2xl shadow-xl flex-col overflow-hidden ${activePostId != null ? 'hidden sm:flex' : 'flex'
                }`}
            >
              <div className="px-4 py-3 border-b border-stay-border flex items-center justify-between gap-2">
                <span className="text-[14px] font-semibold text-stay-text truncate">
                  Nhóm chat ở ghép
                </span>
                <div className="flex items-center gap-2 shrink-0">
                  <button
                    type="button"
                    onClick={closeList}
                    className="p-1 rounded-lg text-stay-text-muted hover:text-stay-text hover:bg-stay-bg-app transition-colors cursor-pointer"
                    aria-label="Đóng danh sách phòng chat"
                  >
                    <X className="w-4 h-4" />
                  </button>
                </div>
              </div>

              <div className="p-2.5 border-b border-stay-border-subtle">
                <Input
                  value={roomQuery}
                  onChange={(e) => setRoomQuery(e.target.value)}
                  placeholder="Tìm phòng chat..."
                  prefix={<Search className="w-3.5 h-3.5 text-stay-text-muted" />}
                  allowClear
                  size="small"
                  className="h-8 rounded-lg text-xs"
                />
              </div>

              <div className="flex-1 overflow-y-auto divide-y divide-stay-border-subtle">
                {isPostsLoading ? (
                  <div className="h-full flex items-center justify-center">
                    <Spin size="small" />
                  </div>
                ) : filteredPosts.length === 0 ? (
                  <div className="h-full flex flex-col items-center justify-center text-center px-5 space-y-2">
                    <p className="text-xs text-stay-text-secondary m-0">
                      {myPosts.length === 0
                        ? 'Bạn chưa có nhóm chat ở ghép nào.'
                        : 'Không tìm thấy phòng chat phù hợp.'}
                    </p>
                    {myPosts.length === 0 && (
                      <Link
                        to="/roommates"
                        onClick={closeList}
                        className="text-xs font-medium text-stay-primary hover:underline"
                      >
                        Tìm bạn ở ghép
                      </Link>
                    )}
                  </div>
                ) : (
                  filteredPosts.map((post) => {
                    const isSelected = String(activePostId) === String(post.id);
                    const isPostAuthor =
                      Boolean(user?.id && post.author?.id) &&
                      String(post.author?.id) === String(user?.id);
                    const area = post.areaName || post.district || 'Chưa rõ khu vực';
                    const pendingCount = Number(post.pendingApplicantsCount || 0);

                    return (
                      <button
                        key={post.id}
                        type="button"
                        onClick={() => openChat(post.id, post.title)}
                        className={`w-full text-left px-3.5 py-3 flex items-center gap-3 transition-colors cursor-pointer ${isSelected
                          ? 'bg-stay-primary-subtle'
                          : 'hover:bg-stay-bg-app bg-stay-card-bg'
                          }`}
                      >
                        <div className="relative w-9 h-9 rounded-full bg-stay-bg-app border border-stay-border flex items-center justify-center text-stay-text-secondary shrink-0">
                          <Users className="w-4 h-4" />
                          {isPostAuthor && pendingCount > 0 && (
                            <span className="absolute -top-1 -right-1 min-w-[16px] h-4 px-1 rounded-full bg-stay-primary text-white text-[10px] font-semibold flex items-center justify-center tabular-nums">
                              {pendingCount}
                            </span>
                          )}
                        </div>

                        <div className="min-w-0 flex-1">
                          <p
                            className={`text-[13px] font-medium truncate m-0 ${isSelected ? 'text-stay-primary' : 'text-stay-text'
                              }`}
                          >
                            {post.title}
                          </p>
                          <p className="text-[11px] text-stay-text-secondary truncate mt-0.5 mb-0">
                            {post.currentRoommates}/{post.neededRoommates + 1} người · {area}
                            {isPostAuthor && pendingCount > 0 ? ` · ${pendingCount} đơn chờ` : ''}
                          </p>
                        </div>

                        <ChevronRight className="w-4 h-4 text-stay-text-muted shrink-0" />
                      </button>
                    );
                  })
                )}
              </div>
            </div>
          )}
        </div>
      )}

      {/* CỤC MỞ CHAT Ở GÓC PHẢI DƯỚI */}
      <button
        type="button"
        onClick={toggleList}
        aria-label="Mở danh sách phòng chat ở ghép"
        className="fixed bottom-5 right-4 sm:right-5 z-50 h-12 w-12 rounded-full bg-stay-primary hover:bg-stay-primary-hover text-white shadow-lg flex items-center justify-center transition-colors cursor-pointer"
      >
        {isListOpen ? <X className="w-5 h-5" /> : <MessageSquare className="w-5 h-5" />}
        {!isListOpen && (totalPendingCount > 0 || myPosts.length > 0) && (
          <span
            className={`absolute -top-1 -right-1 min-w-[20px] h-5 px-1 rounded-full text-[11px] font-semibold flex items-center justify-center tabular-nums shadow-xs ${totalPendingCount > 0
              ? 'bg-rose-500 text-white'
              : 'bg-stay-card-bg text-stay-primary border border-stay-border'
              }`}
          >
            {totalPendingCount > 0
              ? totalPendingCount > 9
                ? '9+'
                : totalPendingCount
              : myPosts.length > 9
                ? '9+'
                : myPosts.length}
          </span>
        )}
      </button>

      {/* Modal xem chi tiết hồ sơ ứng viên & từ chối */}
      <ReviewApplicantModal
        open={reviewModalOpen}
        onCancel={() => setReviewModalOpen(false)}
        applicant={reviewApplicant}
        post={activePost}
        onApprove={() => reviewApplicant && handleQuickApprove(reviewApplicant)}
        onOpenReject={() => setRejectModalOpen(true)}
      />

      <RejectApplicantModal
        open={rejectModalOpen}
        onCancel={() => setRejectModalOpen(false)}
        reason={rejectReason}
        onReasonChange={setRejectReason}
        onConfirm={handleConfirmReject}
      />
    </>
  );
};
