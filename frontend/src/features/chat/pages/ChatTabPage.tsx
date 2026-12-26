import React, { useEffect, useMemo, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import { Avatar, Spin } from 'antd';
import { ArrowLeft, MessageSquare, Search, Send, UserPlus, Users } from 'lucide-react';
import { formatChatTime, formatMessagePreview, useChatStore } from '../useChatStore';
import {
  ChatImageUploadButton,
  ChatMessageBubble,
  extractPastedImageFiles,
} from '../components/ChatMessageBubble';
import { useAuthStore } from '@/stores/useAuthStore';
import { useCreateTenant } from '@/shared/hooks';
import { CreateTenantDto, LinkableUser } from '@/shared/types/landlord';
import { TenantFormModal } from '@/features/landlord/pages/tenants/components/TenantFormModal';

export const ChatTabPage: React.FC = () => {
  const { user, token } = useAuthStore();
  const {
    conversations,
    activeConversationId,
    messages,
    isLoadingConversations,
    isLoadingMessages,
    isSending,
    loadConversations,
    setActiveConversation,
    sendMessage,
    sendImages,
    connectWebSocket,
  } = useChatStore();

  const [inputText, setInputText] = useState('');
  const [typeFilter, setTypeFilter] = useState<'ALL' | 'DIRECT' | 'ROOMMATE_GROUP'>('ALL');
  const [searchQuery, setSearchQuery] = useState('');
  const [isMobileThreadOpen, setIsMobileThreadOpen] = useState(false);
  const [addTenantModalOpen, setAddTenantModalOpen] = useState(false);
  const { createTenant, isCreating } = useCreateTenant();

  const messagesEndRef = useRef<HTMLDivElement>(null);
  const inputRef = useRef<HTMLInputElement>(null);

  useEffect(() => {
    if (!user?.id) return;
    connectWebSocket(Number(user.id), token);
    loadConversations().then((list) => {
      if (list.length > 0 && !useChatStore.getState().activeConversationId) {
        setActiveConversation(list[0].id);
      }
    });
  }, [user?.id, token, connectWebSocket, loadConversations, setActiveConversation]);

  const activeConversation = useMemo(
    () => conversations.find((c) => c.id === activeConversationId) || null,
    [conversations, activeConversationId]
  );

  const currentMessages = activeConversationId ? messages[activeConversationId] || [] : [];

  useEffect(() => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [currentMessages.length, activeConversationId]);

  const filteredConversations = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return conversations.filter((conv) => {
      if (typeFilter !== 'ALL' && conv.type !== typeFilter) return false;
      if (!q) return true;
      const title = (conv.title || '').toLowerCase();
      const partnerName = (conv.participant?.fullName || '').toLowerCase();
      return title.includes(q) || partnerName.includes(q);
    });
  }, [conversations, typeFilter, searchQuery]);

  const handleSelectConversation = (convId: number) => {
    setIsMobileThreadOpen(true);
    setActiveConversation(convId);
  };

  const handleSend = async () => {
    const trimmed = inputText.trim();
    if (!trimmed || isSending || !activeConversation) return;

    const ok = await sendMessage(trimmed);
    if (ok) {
      setInputText('');
      inputRef.current?.focus();
    }
  };

  const handleKeyDown = (e: React.KeyboardEvent<HTMLInputElement>) => {
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault();
      handleSend();
    }
  };

  const isGroup = activeConversation?.type === 'ROOMMATE_GROUP';
  const partner = activeConversation?.participant;
  const canAddTenant =
    user?.role === 'ROLE_LANDLORD' &&
    !isGroup &&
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

  const handleCreateTenantFromChat = async (values: CreateTenantDto) => {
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
    <div className="h-[calc(100vh-6.75rem)] bg-stay-card-bg border border-stay-border rounded-2xl flex overflow-hidden">
      {/* Cột trái: Danh sách cuộc hội thoại */}
      <div
        className={`w-full md:w-80 border-r border-stay-border flex flex-col shrink-0 ${
          isMobileThreadOpen ? 'hidden md:flex' : 'flex'
        }`}
      >
        <div className="p-4 border-b border-stay-border space-y-3">
          <div className="relative">
            <Search className="w-4 h-4 text-stay-text-muted absolute left-3 top-1/2 -translate-y-1/2" />
            <input
              type="text"
              placeholder="Tìm cuộc trò chuyện..."
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              className="w-full pl-9 pr-3 py-2 rounded-xl border border-stay-border bg-stay-bg-app text-stay-text placeholder:text-stay-text-muted text-sm focus:outline-none focus:border-stay-primary transition"
            />
          </div>

          <div className="flex items-center gap-1.5 text-xs">
            {[
              { key: 'ALL', label: 'Tất cả' },
              { key: 'DIRECT', label: 'Cá nhân 1-1' },
              { key: 'ROOMMATE_GROUP', label: 'Nhóm ở ghép' },
            ].map((tab) => (
              <button
                key={tab.key}
                type="button"
                onClick={() => setTypeFilter(tab.key as 'ALL' | 'DIRECT' | 'ROOMMATE_GROUP')}
                className={`px-2.5 py-1.5 rounded-lg font-medium transition-colors cursor-pointer whitespace-nowrap ${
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
            <div className="p-8 text-center text-sm text-stay-text-secondary">
              Chưa có cuộc trò chuyện nào.
            </div>
          ) : (
            filteredConversations.map((conv) => {
              const isSelected = conv.id === activeConversationId;
              const hasUnread = conv.unreadCount > 0;
              const isGroupItem = conv.type === 'ROOMMATE_GROUP';
              const displayName = conv.participant?.fullName || conv.title;

              return (
                <button
                  key={conv.id}
                  type="button"
                  onClick={() => handleSelectConversation(conv.id)}
                  className={`w-full text-left p-4 flex items-center gap-3 transition-colors cursor-pointer ${
                    isSelected
                      ? 'bg-stay-primary-subtle border-l-4 border-stay-primary'
                      : 'hover:bg-stay-bg-app bg-stay-card-bg'
                  }`}
                >
                  {isGroupItem ? (
                    <div className="w-10 h-10 rounded-full bg-stay-bg-app border border-stay-border flex items-center justify-center text-stay-primary shrink-0">
                      <Users className="w-4 h-4" />
                    </div>
                  ) : (
                    <Avatar
                      src={conv.participant?.avatarUrl}
                      size={40}
                      className="bg-stay-primary-subtle text-stay-primary font-semibold shrink-0"
                    >
                      {displayName.charAt(0).toUpperCase()}
                    </Avatar>
                  )}

                  <div className="min-w-0 flex-1 space-y-1">
                    <div className="flex items-center justify-between gap-2">
                      <span className="text-sm font-semibold text-stay-text truncate">
                        {displayName}
                      </span>
                      <span className="text-xs text-stay-text-muted shrink-0">
                        {formatChatTime(conv.updatedAt)}
                      </span>
                    </div>

                    <div className="flex items-center justify-between gap-2">
                      <p
                        className={`text-xs truncate m-0 ${
                          hasUnread ? 'font-semibold text-stay-text' : 'text-stay-text-secondary'
                        }`}
                      >
                        {conv.lastMessage
                          ? formatMessagePreview(conv.lastMessage, user?.id)
                          : isGroupItem
                            ? 'Nhóm trò chuyện ở ghép'
                            : 'Bắt đầu cuộc trò chuyện'}
                      </p>
                      {hasUnread && (
                        <span className="min-w-5 h-5 px-1.5 rounded-full text-xs font-semibold bg-stay-primary text-white flex items-center justify-center shrink-0 tabular-nums">
                          {conv.unreadCount}
                        </span>
                      )}
                    </div>
                  </div>
                </button>
              );
            })
          )}
        </div>
      </div>

      {/* Cột phải: Khung hội thoại */}
      {activeConversation ? (
        <div
          className={`flex-1 flex flex-col bg-stay-bg-app overflow-hidden ${
            isMobileThreadOpen ? 'flex' : 'hidden md:flex'
          }`}
        >
          <div className="px-5 py-3.5 bg-stay-card-bg border-b border-stay-border flex items-center gap-3 shrink-0">
            <button
              type="button"
              onClick={() => setIsMobileThreadOpen(false)}
              className="p-1.5 rounded-lg text-stay-text md:hidden hover:bg-stay-bg-app cursor-pointer"
              aria-label="Quay lại danh sách"
            >
              <ArrowLeft className="w-4 h-4" />
            </button>

            {isGroup ? (
              <div className="w-10 h-10 rounded-full bg-stay-bg-app border border-stay-border flex items-center justify-center text-stay-primary shrink-0">
                <Users className="w-5 h-5" />
              </div>
            ) : (
              <Avatar
                src={partner?.avatarUrl}
                size={40}
                className="bg-stay-primary-subtle text-stay-primary font-semibold shrink-0"
              >
                {(partner?.fullName || activeConversation.title).charAt(0).toUpperCase()}
              </Avatar>
            )}

            <div className="min-w-0 flex-1">
              <Link
                to={
                  isGroup && activeConversation.postId
                    ? `/roommates/${activeConversation.postId}`
                    : partnerProfileUrl
                }
                className="font-semibold text-sm text-stay-text hover:text-stay-primary truncate block transition-colors"
              >
                {isGroup ? activeConversation.title : partner?.fullName || activeConversation.title}
              </Link>
              <p className="text-xs text-stay-text-secondary m-0">
                {isGroup
                  ? 'Nhóm ở ghép'
                  : partner?.role === 'ROLE_LANDLORD'
                    ? 'Chủ trọ'
                    : partner?.role === 'ROLE_ADMIN'
                      ? 'Quản trị viên'
                      : 'Người thuê'}
              </p>
            </div>

            {canAddTenant && (
              <button
                type="button"
                onClick={() => setAddTenantModalOpen(true)}
                className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl border border-stay-primary bg-stay-primary-subtle/50 text-stay-primary hover:bg-stay-primary-subtle text-xs sm:text-sm font-medium transition-colors cursor-pointer shrink-0"
              >
                <UserPlus className="w-4 h-4" />
                <span>Thêm khách thuê</span>
              </button>
            )}
          </div>

          <div className="flex-1 p-5 overflow-y-auto space-y-4">
            {isLoadingMessages && currentMessages.length === 0 ? (
              <div className="h-full flex items-center justify-center">
                <Spin size="small" />
              </div>
            ) : currentMessages.length === 0 ? (
              <div className="h-full flex items-center justify-center text-sm text-stay-text-secondary">
                Chưa có tin nhắn nào. Hãy gửi lời chào để bắt đầu cuộc trò chuyện.
              </div>
            ) : (
              currentMessages.map((msg) => {
                const isOwn = Number(msg.sender?.id) === Number(user?.id);
                return (
                  <div
                    key={msg.id}
                    className={`flex items-end gap-2.5 ${isOwn ? 'justify-end' : 'justify-start'}`}
                  >
                    {!isOwn && (
                      <Avatar
                        src={msg.sender?.avatarUrl}
                        size={32}
                        className="bg-stay-primary-subtle text-stay-primary text-xs font-semibold shrink-0 mb-1"
                      >
                        {(msg.sender?.fullName || 'U').charAt(0).toUpperCase()}
                      </Avatar>
                    )}

                    <div className={`max-w-md space-y-1 flex flex-col ${isOwn ? 'items-end' : 'items-start'}`}>
                      {!isOwn && isGroup && (
                        <span className="text-xs text-stay-text-secondary px-1">
                          {msg.sender?.fullName}
                        </span>
                      )}

                      <ChatMessageBubble msg={msg} isOwn={isOwn} variant="page" />

                      <span className="text-xs text-stay-text-muted px-1">
                        {formatChatTime(msg.createdAt)}
                      </span>
                    </div>
                  </div>
                );
              })
            )}
            <div ref={messagesEndRef} />
          </div>

          <div className="p-4 bg-stay-card-bg border-t border-stay-border">
            <div className="flex items-center gap-2">
              <ChatImageUploadButton
                disabled={!activeConversation}
                loading={isSending}
                onSelectFiles={sendImages}
                className="w-10 h-10 bg-stay-bg-app"
              />

              <input
                ref={inputRef}
                type="text"
                placeholder="Nhập tin nhắn..."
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
                className="flex-1 px-4 py-2.5 rounded-xl border border-stay-border bg-stay-bg-app text-stay-text placeholder:text-stay-text-muted text-sm focus:outline-none focus:border-stay-primary transition"
              />

              <button
                type="button"
                onClick={handleSend}
                disabled={!inputText.trim() || isSending}
                className="px-4 py-2.5 rounded-xl bg-stay-primary hover:bg-stay-primary-hover text-white font-medium text-sm flex items-center gap-1.5 transition disabled:opacity-40 disabled:cursor-not-allowed cursor-pointer"
              >
                <Send className="w-4 h-4" />
                <span className="hidden sm:inline">Gửi</span>
              </button>
            </div>
          </div>
        </div>
      ) : (
        <div className="flex-1 hidden md:flex items-center justify-center p-8 text-center bg-stay-bg-app">
          <div className="space-y-2">
            <MessageSquare className="w-8 h-8 text-stay-text-muted mx-auto" />
            <p className="text-sm font-medium text-stay-text m-0">Chọn một cuộc trò chuyện</p>
          </div>
        </div>
      )}
      <TenantFormModal
        open={addTenantModalOpen}
        editingTenant={null}
        confirmLoading={isCreating}
        initialLinkUser={initialLinkUser}
        onCancel={() => setAddTenantModalOpen(false)}
        onSubmit={handleCreateTenantFromChat}
      />
    </div>
  );
};
