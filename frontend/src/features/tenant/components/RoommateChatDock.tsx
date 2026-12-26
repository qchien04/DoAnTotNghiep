import React, { useEffect, useMemo, useRef, useState } from 'react';
import { Link, useLocation } from 'react-router-dom';
import { Avatar, Input, Popconfirm, Spin, Tooltip } from 'antd';
import {
  ArrowLeft,
  Check,
  CheckCircle2,
  ChevronRight,
  LogOut,
  MessageSquare,
  RotateCcw,
  Search,
  Send,
  UserPlus,
  UserX,
  Users,
  X,
  XCircle,
} from 'lucide-react';
import { useAuthStore } from '@/stores/useAuthStore';
import { useFloatingChatStore } from '@/stores/useFloatingChatStore';
import { formatChatTime, formatMessagePreview, useChatStore } from '@/features/chat/useChatStore';
import {
  ChatImageUploadButton,
  ChatMessageBubble,
  extractPastedImageFiles,
} from '@/features/chat/components/ChatMessageBubble';
import {
  useApplications,
  useApproveApplication,
  useCloseRoommatePost,
  useCompleteRoommatePost,
  useCreateTenant,
  useKickMember,
  useLeaveRoommatePost,
  useMyRoommatePosts,
  useRejectApplication,
  useReopenRoommatePost,
} from '@/shared/hooks';
import { CreateTenantDto, LinkableUser } from '@/shared/types/landlord';
import { TenantFormModal } from '@/features/landlord/pages/tenants/components/TenantFormModal';
import { RoommateApplication } from '@/shared/types/tenant';
import { ReviewApplicantModal } from '@/features/tenant/pages/my-posts/components/ReviewApplicantModal';
import { RejectApplicantModal } from '@/features/tenant/pages/my-posts/components/RejectApplicantModal';
import { buildGroupMembers, splitApplications } from '@/features/tenant/pages/my-posts/utils/roommateGroupUtils';
import { confirmApplicantApproval } from '@/features/tenant/pages/my-posts/utils/roommateApprovalConfirm';

const HIDDEN_PATHS = ['/login', '/register', '/forgot-password', '/tenant/chat', '/landlord/chat', '/admin/chat'];

export const RoommateChatDock: React.FC = () => {
  const location = useLocation();
  const { isAuthenticated, user, token } = useAuthStore();
  const {
    isListOpen,
    isWindowOpen,
    activeTab,
    draftText,
    toggleList,
    closeList,
    openConversation,
    setActiveTab,
    clearDraftText,
    closeChat,
    reset,
  } = useFloatingChatStore();

  const {
    conversations,
    activeConversationId,
    messages: messagesMap,
    isLoadingConversations,
    isLoadingMessages,
    isSending,
    loadConversations,
    sendMessage,
    sendImages,
    connectWebSocket,
    disconnectWebSocket,
  } = useChatStore();

  const [roomQuery, setRoomQuery] = useState('');
  const [typeFilter, setTypeFilter] = useState<'ALL' | 'DIRECT' | 'ROOMMATE_GROUP'>('ALL');
  const [inputText, setInputText] = useState('');
  const messagesEndRef = useRef<HTMLDivElement>(null);

  const [reviewApplicant, setReviewApplicant] = useState<RoommateApplication | null>(null);
  const [reviewModalOpen, setReviewModalOpen] = useState(false);
  const [rejectModalOpen, setRejectModalOpen] = useState(false);
  const [rejectReason, setRejectReason] = useState('Thói quen sinh hoạt chưa phù hợp với nhóm');
  const [addTenantModalOpen, setAddTenantModalOpen] = useState(false);
  const { createTenant, isCreating } = useCreateTenant();

  const isHiddenRoute = HIDDEN_PATHS.some((p) => location.pathname.startsWith(p));
  const shouldEnable = isAuthenticated && !isHiddenRoute;
  const isTenantRole = user?.role === 'ROLE_TENANT';

  useEffect(() => {
    if (!isAuthenticated) {
      reset();
      disconnectWebSocket();
    }
  }, [isAuthenticated, reset, disconnectWebSocket]);

  useEffect(() => {
    if (!shouldEnable || !user?.id) return;
    connectWebSocket(Number(user.id), token);
    loadConversations();
  }, [shouldEnable, user?.id, token, connectWebSocket, loadConversations]);

  const {
    pageInfo,
    refetch: refetchMyPosts,
  } = useMyRoommatePosts({ page: 0, size: 50 }, shouldEnable && isTenantRole);
  const myPosts = pageInfo?.items ?? [];

  const filteredConversations = useMemo(() => {
    const q = roomQuery.trim().toLowerCase();
    return conversations.filter((item) => {
      if (typeFilter !== 'ALL' && item.type !== typeFilter) return false;
      if (!q) return true;
      const title = (item.title || '').toLowerCase();
      const participantName = (item.participant?.fullName || '').toLowerCase();
      return title.includes(q) || participantName.includes(q);
    });
  }, [conversations, typeFilter, roomQuery]);

  const activeConversation = useMemo(
    () => conversations.find((c) => c.id === activeConversationId) || null,
    [conversations, activeConversationId]
  );

  const effectivePostId =
    activeConversation?.type === 'ROOMMATE_GROUP' ? activeConversation.postId : undefined;

  const activePost = useMemo(
    () => (effectivePostId ? myPosts.find((p) => String(p.id) === String(effectivePostId)) || null : null),
    [myPosts, effectivePostId]
  );

  const isAuthor = Boolean(
    user?.id && activePost?.author?.id && String(activePost.author.id) === String(user.id)
  );
  const isPostOpen = activePost?.status === 'OPEN';
  const isGroupFull = Boolean(
    activePost && activePost.currentRoommates >= activePost.neededRoommates + 1
  );

  const currentMessages = activeConversationId ? messagesMap[activeConversationId] || [] : [];

  const {
    applications,
    isLoading: isAppsLoading,
    refetch: refetchApps,
  } = useApplications(shouldEnable && effectivePostId ? String(effectivePostId) : '');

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
    if (draftText) {
      setInputText(draftText);
      clearDraftText();
    } else {
      setInputText('');
    }
  }, [activeConversationId, draftText, clearDraftText]);

  useEffect(() => {
    if (isWindowOpen && activeTab === 'chat') {
      messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
    }
  }, [currentMessages.length, isWindowOpen, activeTab, activeConversationId]);

  if (!shouldEnable) {
    return null;
  }

  const totalUnreadCount = conversations.reduce((sum, c) => sum + Number(c.unreadCount || 0), 0);
  const totalPendingCount = myPosts.reduce((sum, p) => sum + Number(p.pendingApplicantsCount || 0), 0);
  const badgeCount = totalUnreadCount + totalPendingCount;

  const handleSend = async () => {
    if (!inputText.trim() || isSending || !activeConversation) return;
    const ok = await sendMessage(inputText.trim());
    if (ok) {
      setInputText('');
    }
  };

  const handleKeyDown = (e: React.KeyboardEvent<HTMLTextAreaElement>) => {
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault();
      handleSend();
    }
  };

  const handleQuickApprove = (app: RoommateApplication) => {
    confirmApplicantApproval(activePost, app, async () => {
      try {
        await approveApplication(app.id);
        setReviewModalOpen(false);
        refetchApps();
        refetchMyPosts();
      } catch {
        // Handled in mutation hook
      }
    });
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
    if (!effectivePostId) return;
    try {
      await kickMember({ postId: effectivePostId, applicationId: app.id });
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
    if (!effectivePostId) return;
    try {
      await leavePost(effectivePostId);
      closeChat();
      refetchMyPosts();
      loadConversations();
    } catch {
      // Handled in mutation hook
    }
  };

  const pendingBadgeCount = isAuthor ? pendingApplications.length : 0;
  const isGroupConv = activeConversation?.type === 'ROOMMATE_GROUP';
  const partner = activeConversation?.participant;
  const canAddTenant =
    user?.role === 'ROLE_LANDLORD' &&
    !isGroupConv &&
    Boolean(partner?.id) &&
    partner?.role !== 'ROLE_LANDLORD' &&
    partner?.role !== 'ROLE_ADMIN';
  const initialLinkUser: LinkableUser | null =
    canAddTenant && partner
      ? {
          id: partner.id,
          fullName: partner.fullName || 'Người thuê',
          username: partner.username || '',
          email: partner.email,
          avatarUrl: partner.avatarUrl,
        }
      : null;

  const handleCreateTenantFromDock = async (values: CreateTenantDto) => {
    try {
      await createTenant(values);
      setAddTenantModalOpen(false);
    } catch {
      // Handled in mutation hook
    }
  };
  const partnerProfileUrl = partner
    ? partner.role === 'ROLE_LANDLORD'
      ? `/landlords/${partner.id}`
      : `/profile/${partner.id}`
    : '#';

  return (
    <>
      {(isListOpen || (isWindowOpen && activeConversation)) && (
        <div className="fixed bottom-20 right-4 sm:right-5 z-50 flex items-end gap-3 pointer-events-none">
          {/* Cửa sổ hội thoại đang mở */}
          {isWindowOpen && activeConversation && (
            <div className="pointer-events-auto w-[calc(100vw-2rem)] sm:w-[376px] h-[490px] max-h-[calc(100vh-6.5rem)] bg-stay-card-bg border border-stay-border rounded-2xl shadow-xl flex flex-col overflow-hidden">
              <div className="px-4 py-3 border-b border-stay-border bg-stay-card-bg space-y-2.5">
                <div className="flex items-center justify-between gap-2">
                  <div className="flex items-center gap-2.5 min-w-0">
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

                    {!isGroupConv && partner && (
                      <Avatar
                        src={partner.avatarUrl}
                        size={32}
                        className="bg-stay-primary-subtle text-stay-primary text-xs font-semibold shrink-0"
                      >
                        {(partner.fullName || activeConversation.title).charAt(0).toUpperCase()}
                      </Avatar>
                    )}

                    <div className="min-w-0">
                      <Link
                        to={isGroupConv && effectivePostId ? `/roommates/${effectivePostId}` : partnerProfileUrl}
                        className="text-sm font-semibold text-stay-text hover:text-stay-primary truncate block transition-colors"
                      >
                        {isGroupConv ? activeConversation.title : partner?.fullName || activeConversation.title}
                      </Link>
                      <span className="text-xs text-stay-text-secondary block">
                        {isGroupConv
                          ? `Nhóm ở ghép${activePost ? ` · ${activePost.currentRoommates}/${activePost.neededRoommates + 1} người` : ''}`
                          : partner?.role === 'ROLE_LANDLORD'
                            ? 'Chủ trọ'
                            : partner?.role === 'ROLE_ADMIN'
                              ? 'Quản trị viên'
                              : 'Người thuê'}
                      </span>
                    </div>
                  </div>

                  <div className="flex items-center gap-1 shrink-0">
                    {canAddTenant && (
                      <Tooltip title="Thêm làm khách thuê">
                        <button
                          type="button"
                          onClick={() => setAddTenantModalOpen(true)}
                          className="h-7 px-2 rounded-lg border border-stay-primary/40 bg-stay-primary-subtle/60 hover:bg-stay-primary-subtle text-stay-primary text-xs font-medium inline-flex items-center gap-1 transition-colors cursor-pointer"
                        >
                          <UserPlus className="w-3.5 h-3.5" />
                          <span>Thêm khách</span>
                        </button>
                      </Tooltip>
                    )}

                    <button
                      type="button"
                      onClick={closeChat}
                      className="p-1.5 rounded-lg text-stay-text-muted hover:text-stay-text hover:bg-stay-bg-app transition-colors cursor-pointer"
                      aria-label="Đóng cửa sổ chat"
                    >
                      <X className="w-4 h-4" />
                    </button>
                  </div>
                </div>

                {isGroupConv && activePost && (
                  <div className="grid grid-cols-2 gap-1 p-0.5 rounded-lg bg-stay-bg-app border border-stay-border-subtle text-xs">
                    <button
                      type="button"
                      onClick={() => setActiveTab('chat')}
                      className={`h-7 rounded-md font-medium inline-flex items-center justify-center gap-1.5 transition-colors cursor-pointer ${
                        activeTab === 'chat'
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
                      className={`h-7 rounded-md font-medium inline-flex items-center justify-center gap-1.5 transition-colors cursor-pointer ${
                        activeTab === 'manage'
                          ? 'bg-stay-card-bg text-stay-text shadow-2xs'
                          : 'text-stay-text-secondary hover:text-stay-text'
                      }`}
                    >
                      <Users className="w-3.5 h-3.5" />
                      <span>{isAuthor ? 'Thành viên & Đơn' : 'Thành viên'}</span>
                      {pendingBadgeCount > 0 && (
                        <span className="min-w-4 h-4 px-1 rounded-full bg-stay-primary text-white text-xs font-semibold inline-flex items-center justify-center tabular-nums">
                          {pendingBadgeCount}
                        </span>
                      )}
                    </button>
                  </div>
                )}
              </div>

              {activeTab === 'chat' || !isGroupConv || !activePost ? (
                <>
                  <div className="flex-1 overflow-y-auto p-3.5 space-y-3 bg-stay-bg-app">
                    {isLoadingMessages && currentMessages.length === 0 ? (
                      <div className="h-full flex items-center justify-center">
                        <Spin size="small" />
                      </div>
                    ) : currentMessages.length === 0 ? (
                      <div className="h-full flex items-center justify-center text-center px-5 text-xs text-stay-text-secondary">
                        Chưa có tin nhắn nào. Hãy gửi lời chào để bắt đầu cuộc trò chuyện.
                      </div>
                    ) : (
                      currentMessages.map((msg) => {
                        const isMe = String(msg.sender?.id) === String(user?.id);
                        return (
                          <div
                            key={msg.id}
                            className={`flex gap-2 ${isMe ? 'justify-end' : 'justify-start'}`}
                          >
                            {!isMe && (
                              <Avatar
                                src={msg.sender?.avatarUrl}
                                size={28}
                                className="shrink-0 bg-stay-primary-subtle text-stay-primary text-xs font-medium mt-0.5"
                              >
                                {msg.sender?.fullName?.charAt(0)?.toUpperCase() || 'U'}
                              </Avatar>
                            )}

                            <div className={`max-w-[78%] flex flex-col ${isMe ? 'items-end' : 'items-start'}`}>
                              {!isMe && isGroupConv && (
                                <span className="text-xs text-stay-text-secondary mb-0.5 px-1">
                                  {msg.sender?.fullName}
                                </span>
                              )}

                              <ChatMessageBubble msg={msg} isOwn={isMe} variant="dock" />
                              <span className="text-xs text-stay-text-muted mt-0.5 px-1">
                                {formatChatTime(msg.createdAt)}
                              </span>
                            </div>
                          </div>
                        );
                      })
                    )}
                    <div ref={messagesEndRef} />
                  </div>

                  <div className="p-3 bg-stay-card-bg border-t border-stay-border flex items-end gap-2">
                    <ChatImageUploadButton
                      disabled={!activeConversation}
                      loading={isSending}
                      onSelectFiles={sendImages}
                      className="h-9 w-9 bg-stay-card-bg"
                    />
                    <Input.TextArea
                      value={inputText}
                      onChange={(e) => setInputText(e.target.value)}
                      onKeyDown={handleKeyDown}
                      onPaste={(e) => {
                        const pastedImages = extractPastedImageFiles(e);
                        if (pastedImages.length > 0 && !isSending) {
                          e.preventDefault();
                          sendImages(pastedImages);
                        }
                      }}
                      placeholder="Nhập tin nhắn..."
                      autoSize={{ minRows: 1, maxRows: 3 }}
                      disabled={isSending}
                      className="rounded-xl! text-sm! py-1.5! px-3! border-stay-border!"
                    />
                    <button
                      type="button"
                      onClick={handleSend}
                      disabled={!inputText.trim() || isSending}
                      className="h-9 w-9 rounded-xl bg-stay-primary hover:bg-stay-primary-hover disabled:opacity-45 text-white flex items-center justify-center shrink-0 transition-colors cursor-pointer"
                      aria-label="Gửi tin nhắn"
                    >
                      <Send className="w-4 h-4" />
                    </button>
                  </div>
                </>
              ) : (
                <>
                  <div className="flex-1 overflow-y-auto p-3.5 space-y-4 bg-stay-bg-app">
                    {isAppsLoading ? (
                      <div className="h-full flex items-center justify-center">
                        <Spin size="small" />
                      </div>
                    ) : (
                      <>
                        {activePost && !isPostOpen && (
                          <div className="p-2.5 rounded-lg bg-stay-card-bg border border-stay-border text-xs text-stay-text-secondary">
                            {activePost.status === 'COMPLETED' ? 'Bài đăng đã hoàn thành' : 'Bài đăng đang đóng'} — tạm ngừng nhận đơn mới và duyệt thêm thành viên.
                          </div>
                        )}

                        {isAuthor && isPostOpen && isGroupFull && (
                          <div className="p-2.5 rounded-lg bg-stay-card-bg border border-stay-border text-xs text-stay-text-secondary">
                            Nhóm đã đủ {activePost?.currentRoommates}/{(activePost?.neededRoommates ?? 0) + 1} người. Cần mời bớt thành viên trước khi duyệt thêm.
                          </div>
                        )}

                        {isAuthor && (
                          <div className="space-y-2">
                            <span className="text-xs font-semibold uppercase tracking-wider text-stay-text-secondary block">
                              Đơn chờ duyệt
                            </span>

                            {pendingApplications.length === 0 ? (
                              <div className="p-3 rounded-xl bg-stay-card-bg border border-stay-border text-xs text-stay-text-secondary">
                                Không có đơn ứng tuyển nào đang chờ duyệt.
                              </div>
                            ) : (
                              <div className="space-y-2">
                                {pendingApplications.map((app) => (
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
                                          {app.applicant?.fullName?.charAt(0)?.toUpperCase() || 'U'}
                                        </Avatar>
                                        <div className="min-w-0">
                                          <p className="text-sm font-medium text-stay-text truncate m-0">
                                            {app.applicant?.fullName || `Ứng viên ${app.id}`}
                                          </p>
                                          <p className="text-xs text-stay-text-secondary truncate m-0">
                                            {app.applicant?.username ? `@${app.applicant.username}` : 'Ứng viên ở ghép'}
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
                                          className="h-7 px-2.5 rounded-lg border border-stay-border text-xs text-stay-text-secondary hover:bg-stay-bg-app transition-colors cursor-pointer"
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
                                ))}
                              </div>
                            )}
                          </div>
                        )}

                        <div className="space-y-2">
                          <span className="text-xs font-semibold uppercase tracking-wider text-stay-text-secondary block">
                            Thành viên ({groupMembers.length}/{(activePost?.neededRoommates ?? 0) + 1})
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
                                      <p className="text-sm font-medium text-stay-text truncate m-0">
                                        {member.name}
                                      </p>
                                      {member.isAuthor && (
                                        <span className="text-xs text-stay-primary font-medium shrink-0">
                                          · Trưởng nhóm
                                        </span>
                                      )}
                                    </div>
                                  </div>
                                </div>

                                {isAuthor && !member.isAuthor && member.rawApplication && (
                                  <Popconfirm
                                    title="Mời ra khỏi nhóm?"
                                    description={`Xác nhận mời ${member.name} ra khỏi nhóm ở ghép?`}
                                    okText="Đồng ý"
                                    cancelText="Hủy"
                                    okButtonProps={{ danger: true, loading: isKicking }}
                                    onConfirm={() =>
                                      member.rawApplication && handleKick(member.rawApplication)
                                    }
                                  >
                                    <button
                                      type="button"
                                      className="p-1.5 rounded-lg text-stay-text-muted hover:text-stay-text hover:bg-stay-bg-app transition-colors cursor-pointer shrink-0"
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
                                className="h-7 px-2 rounded-lg border border-stay-border text-xs font-medium text-stay-text hover:bg-stay-bg-app inline-flex items-center gap-1 transition-colors cursor-pointer"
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
                                className="h-7 px-2 rounded-lg border border-stay-border text-xs font-medium text-stay-text-secondary hover:bg-stay-bg-app inline-flex items-center gap-1 transition-colors cursor-pointer"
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
                            className="h-7 px-2.5 rounded-lg border border-stay-border text-xs font-medium text-stay-text-secondary hover:bg-stay-bg-app inline-flex items-center gap-1 transition-colors cursor-pointer"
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

          {/* Danh sách cuộc hội thoại */}
          {isListOpen && (
            <div
              className={`pointer-events-auto w-[calc(100vw-2rem)] sm:w-[320px] h-[460px] max-h-[calc(100vh-6.5rem)] bg-stay-card-bg border border-stay-border rounded-2xl shadow-xl flex-col overflow-hidden ${
                isWindowOpen && activeConversation ? 'hidden sm:flex' : 'flex'
              }`}
            >
              <div className="px-4 py-3 border-b border-stay-border flex items-center justify-between gap-2">
                <span className="text-sm font-semibold text-stay-text truncate">
                  Tin nhắn
                </span>
                <button
                  type="button"
                  onClick={closeList}
                  className="p-1 rounded-lg text-stay-text-muted hover:text-stay-text hover:bg-stay-bg-app transition-colors cursor-pointer"
                  aria-label="Đóng danh sách hội thoại"
                >
                  <X className="w-4 h-4" />
                </button>
              </div>

              <div className="p-2.5 border-b border-stay-border-subtle space-y-2">
                <Input
                  value={roomQuery}
                  onChange={(e) => setRoomQuery(e.target.value)}
                  placeholder="Tìm cuộc trò chuyện..."
                  prefix={<Search className="w-3.5 h-3.5 text-stay-text-muted" />}
                  allowClear
                  size="small"
                  className="h-8 rounded-lg text-xs"
                />
                <div className="flex items-center gap-1 text-xs">
                  {[
                    { key: 'ALL', label: 'Tất cả' },
                    { key: 'DIRECT', label: 'Cá nhân 1-1' },
                    { key: 'ROOMMATE_GROUP', label: 'Nhóm ở ghép' },
                  ].map((tab) => (
                    <button
                      key={tab.key}
                      type="button"
                      onClick={() => setTypeFilter(tab.key as 'ALL' | 'DIRECT' | 'ROOMMATE_GROUP')}
                      className={`px-2 py-1 rounded-md font-medium transition-colors cursor-pointer ${
                        typeFilter === tab.key
                          ? 'bg-stay-primary text-white'
                          : 'text-stay-text-secondary hover:bg-stay-bg-app'
                      }`}
                    >
                      {tab.label}
                    </button>
                  ))}
                </div>
              </div>

              <div className="flex-1 overflow-y-auto divide-y divide-stay-border-subtle">
                {isLoadingConversations && conversations.length === 0 ? (
                  <div className="h-full flex items-center justify-center">
                    <Spin size="small" />
                  </div>
                ) : filteredConversations.length === 0 ? (
                  <div className="h-full flex items-center justify-center text-center px-5 text-xs text-stay-text-secondary">
                    Chưa có cuộc trò chuyện nào.
                  </div>
                ) : (
                  filteredConversations.map((conv) => {
                    const isSelected = isWindowOpen && activeConversationId === conv.id;
                    const isGroup = conv.type === 'ROOMMATE_GROUP';
                    const displayName = conv.participant?.fullName || conv.title;
                    const hasUnread = conv.unreadCount > 0;

                    return (
                      <button
                        key={conv.id}
                        type="button"
                        onClick={() => openConversation(conv.id)}
                        className={`w-full text-left px-3.5 py-3 flex items-center gap-3 transition-colors cursor-pointer ${
                          isSelected
                            ? 'bg-stay-primary-subtle'
                            : 'hover:bg-stay-bg-app bg-stay-card-bg'
                        }`}
                      >
                        {isGroup ? (
                          <div className="w-9 h-9 rounded-full bg-stay-bg-app border border-stay-border flex items-center justify-center text-stay-primary shrink-0">
                            <Users className="w-4 h-4" />
                          </div>
                        ) : (
                          <Avatar
                            src={conv.participant?.avatarUrl}
                            size={36}
                            className="bg-stay-primary-subtle text-stay-primary text-xs font-semibold shrink-0"
                          >
                            {displayName.charAt(0).toUpperCase()}
                          </Avatar>
                        )}

                        <div className="min-w-0 flex-1">
                          <div className="flex items-center justify-between gap-1.5">
                            <p
                              className={`text-sm truncate m-0 ${
                                isSelected
                                  ? 'font-semibold text-stay-primary'
                                  : hasUnread
                                    ? 'font-semibold text-stay-text'
                                    : 'font-medium text-stay-text'
                              }`}
                            >
                              {displayName}
                            </p>
                            {conv.updatedAt && (
                              <span className="text-xs text-stay-text-muted shrink-0">
                                {formatChatTime(conv.updatedAt)}
                              </span>
                            )}
                          </div>

                          <div className="flex items-center justify-between gap-2 mt-0.5">
                            <p
                              className={`text-xs truncate m-0 ${
                                hasUnread ? 'font-medium text-stay-text' : 'text-stay-text-secondary'
                              }`}
                            >
                              {conv.lastMessage
                                ? formatMessagePreview(conv.lastMessage, user?.id)
                                : isGroup
                                  ? 'Nhóm trò chuyện ở ghép'
                                  : 'Bắt đầu trò chuyện'}
                            </p>
                            {hasUnread ? (
                              <span className="min-w-5 h-5 px-1.5 rounded-full bg-stay-primary text-white text-xs font-semibold flex items-center justify-center shrink-0 tabular-nums">
                                {conv.unreadCount > 9 ? '9+' : conv.unreadCount}
                              </span>
                            ) : (
                              <ChevronRight className="w-3.5 h-3.5 text-stay-text-muted shrink-0" />
                            )}
                          </div>
                        </div>
                      </button>
                    );
                  })
                )}
              </div>
            </div>
          )}
        </div>
      )}

      {/* Nút mở popup chat góc phải dưới */}
      <button
        type="button"
        onClick={toggleList}
        aria-label="Mở danh sách tin nhắn"
        className="fixed bottom-5 right-4 sm:right-5 z-50 h-12 w-12 rounded-full bg-stay-primary hover:bg-stay-primary-hover text-white shadow-lg flex items-center justify-center transition-colors cursor-pointer"
      >
        {isListOpen ? <X className="w-5 h-5" /> : <MessageSquare className="w-5 h-5" />}
        {!isListOpen && badgeCount > 0 && (
          <span className="absolute -top-1 -right-1 min-w-5 h-5 px-1 rounded-full bg-stay-card-bg text-stay-primary border border-stay-border text-xs font-semibold flex items-center justify-center tabular-nums shadow-xs">
            {badgeCount > 9 ? '9+' : badgeCount}
          </span>
        )}
      </button>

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

      <TenantFormModal
        open={addTenantModalOpen}
        editingTenant={null}
        confirmLoading={isCreating}
        initialLinkUser={initialLinkUser}
        onCancel={() => setAddTenantModalOpen(false)}
        onSubmit={handleCreateTenantFromDock}
      />
    </>
  );
};
