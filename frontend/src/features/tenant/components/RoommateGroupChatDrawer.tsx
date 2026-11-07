import React, { useState, useEffect, useRef } from 'react';
import { Drawer, Input, Button, Avatar, Spin, Tooltip, Popconfirm } from 'antd';
import { Send, Users, Wifi, WifiOff, MessageSquare, LogOut, Lock } from 'lucide-react';
import { useRoommateChat } from '@/shared/hooks/tenant/useRoommateChat';
import { useLeaveRoommatePost } from '@/shared/hooks';
import { useAuthStore } from '@/stores/useAuthStore';

interface RoommateGroupChatDrawerProps {
  isOpen: boolean;
  onClose: () => void;
  postId?: string | number;
  postTitle?: string;
}

export const RoommateGroupChatDrawer: React.FC<RoommateGroupChatDrawerProps> = ({
  isOpen,
  onClose,
  postId,
  postTitle = 'Nhóm tìm ở ghép',
}) => {
  const { user } = useAuthStore();
  const [inputText, setInputText] = useState('');
  const messagesEndRef = useRef<HTMLDivElement>(null);

  const { leavePost, isLeaving } = useLeaveRoommatePost();

  const handleLeave = async () => {
    if (!postId) return;
    try {
      await leavePost(postId);
      onClose();
    } catch {
      // Handled in mutation hook
    }
  };

  const {
    messages,
    isLoading,
    isError,
    isConnected,
    isSending,
    sendMessage,
  } = useRoommateChat({ postId, enabled: isOpen });

  // Tự động cuộn xuống tin nhắn mới nhất khi có tin nhắn mới hoặc khi mở drawer
  useEffect(() => {
    if (isOpen) {
      messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
    }
  }, [messages, isOpen]);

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

  const formatMessageTime = (dateStr: string) => {
    try {
      const date = new Date(dateStr);
      return date.toLocaleTimeString('vi-VN', { hour: '2-digit', minute: '2-digit' });
    } catch {
      return '';
    }
  };

  return (
    <Drawer
      open={isOpen}
      onClose={onClose}
      width={460}
      title={
        <div className="flex items-center justify-between pr-2">
          <div className="flex items-center gap-2.5 min-w-0">
            <div className="w-8 h-8 rounded-full bg-stay-primary-subtle text-stay-primary flex items-center justify-center shrink-0">
              <Users size={16} />
            </div>
            <div className="min-w-0">
              <h4 className="text-sm font-semibold text-stay-text truncate max-w-[240px]">
                {postTitle}
              </h4>
              <div className="flex items-center gap-1.5 text-xs text-stay-text-muted">
                {isConnected ? (
                  <>
                    <span className="w-2 h-2 rounded-full bg-emerald-500 animate-pulse" />
                    <span className="text-emerald-600 dark:text-emerald-400 font-medium">Trực tuyến</span>
                  </>
                ) : (
                  <>
                    <span className="w-2 h-2 rounded-full bg-amber-400" />
                    <span>Đang kết nối...</span>
                  </>
                )}
              </div>
            </div>
          </div>
          <div className="flex items-center gap-2">
            <Tooltip title={isConnected ? 'Đang kết nối WebSocket trực tiếp' : 'Đang thử kết nối lại'}>
              <div className="text-stay-text-muted">
                {isConnected ? <Wifi size={16} className="text-emerald-500" /> : <WifiOff size={16} className="text-amber-500" />}
              </div>
            </Tooltip>

            {postId && (
              <Popconfirm
                title="Rời khỏi nhóm ở ghép?"
                description="Bạn sẽ không còn là thành viên và mất quyền truy cập vào kênh chat này."
                okText="Rời nhóm"
                cancelText="Hủy"
                okButtonProps={{ danger: true, loading: isLeaving }}
                onConfirm={handleLeave}
              >
                <Tooltip title="Rời khỏi nhóm ở ghép">
                  <Button
                    type="text"
                    size="small"
                    icon={<LogOut size={15} className="text-rose-500" />}
                    className="hover:bg-rose-50 dark:hover:bg-rose-950/40 rounded-lg h-7 w-7 flex items-center justify-center p-0 cursor-pointer"
                  />
                </Tooltip>
              </Popconfirm>
            )}
          </div>
        </div>
      }
      styles={{
        body: {
          padding: 0,
          display: 'flex',
          flexDirection: 'column',
          height: '100%',
          backgroundColor: 'var(--color-stay-bg-app, #f8fafc)',
        },
      }}
    >
      {/* VÙNG DANH SÁCH TIN NHẮN */}
      <div className="flex-1 overflow-y-auto p-4 space-y-3.5">
        {isLoading ? (
          <div className="h-full flex items-center justify-center">
            <Spin tip="Đang tải lịch sử tin nhắn..." />
          </div>
        ) : isError ? (
          <div className="h-full flex flex-col items-center justify-center text-center p-6 text-stay-text-muted">
            <div className="w-12 h-12 rounded-full bg-rose-500/10 border border-rose-500/20 flex items-center justify-center mb-3">
              <Lock size={20} className="text-rose-500" />
            </div>
            <p className="text-sm font-semibold text-stay-text">Chưa thể truy cập phòng chat</p>
            <p className="text-xs text-stay-text-secondary mt-1.5 max-w-[280px] leading-relaxed">
              Bạn chưa phải thành viên chính thức của nhóm ở ghép này (hoặc hồ sơ đang chờ xét duyệt). Chỉ chủ bài và các thành viên đã được duyệt mới có quyền gửi và nhận tin nhắn.
            </p>
          </div>
        ) : messages.length === 0 ? (
          <div className="h-full flex flex-col items-center justify-center text-center p-6 text-stay-text-muted">
            <div className="w-12 h-12 rounded-full bg-stay-bg-app border border-stay-border flex items-center justify-center mb-3">
              <MessageSquare size={20} className="text-stay-text-muted" />
            </div>
            <p className="text-sm font-medium text-stay-text">Chưa có tin nhắn nào</p>
            <p className="text-xs text-stay-text-muted mt-1 max-w-[220px]">
              Chào mừng bạn đến với nhóm ở ghép! Hãy gửi lời chào đầu tiên để cùng trao đổi.
            </p>
          </div>
        ) : (
          messages.map((msg) => {
            const isMe = String(msg.senderId) === String(user?.id);

            return (
              <div
                key={msg.id}
                className={`flex gap-2.5 ${isMe ? 'justify-end' : 'justify-start'}`}
              >
                {!isMe && (
                  <Avatar
                    src={msg.senderAvatar}
                    className="shrink-0 bg-stay-primary/10 text-stay-primary border border-stay-border text-xs font-semibold"
                  >
                    {msg.senderName?.charAt(0)?.toUpperCase() || 'U'}
                  </Avatar>
                )}

                <div className={`max-w-[78%] flex flex-col ${isMe ? 'items-end' : 'items-start'}`}>
                  {!isMe && (
                    <span className="text-[11px] font-medium text-stay-text-secondary mb-1 px-1">
                      {msg.senderName}
                    </span>
                  )}

                  <div
                    className={`px-3.5 py-2.5 rounded-2xl text-sm leading-relaxed break-words shadow-2xs ${
                      isMe
                        ? 'bg-stay-primary text-white rounded-tr-xs'
                        : 'bg-stay-card-bg text-stay-text border border-stay-border rounded-tl-xs'
                    }`}
                  >
                    {msg.content}
                  </div>

                  <span className="text-[10px] text-stay-text-muted mt-1 px-1">
                    {formatMessageTime(msg.createdAt)}
                  </span>
                </div>
              </div>
            );
          })
        )}
        <div ref={messagesEndRef} />
      </div>

      {/* VÙNG NHẬP TIN NHẮN */}
      <div className="p-3 bg-stay-card-bg border-t border-stay-border">
        <div className="flex items-end gap-2">
          <Input.TextArea
            value={inputText}
            onChange={(e) => setInputText(e.target.value)}
            onKeyDown={handleKeyDown}
            placeholder="Nhập tin nhắn... (Enter để gửi, Shift+Enter xuống dòng)"
            autoSize={{ minRows: 1, maxRows: 4 }}
            className="rounded-xl! text-sm! border-stay-border! focus:border-stay-primary! py-2! px-3!"
            disabled={isSending || isError}
          />
          <Button
            type="primary"
            icon={<Send size={15} />}
            loading={isSending}
            disabled={!inputText.trim() || isError}
            onClick={handleSend}
            className="rounded-xl! h-[38px]! w-[38px]! flex! items-center! justify-center! bg-stay-primary! text-white! hover:bg-stay-primary-hover! shrink-0 shadow-xs"
          />
        </div>
      </div>
    </Drawer>
  );
};
