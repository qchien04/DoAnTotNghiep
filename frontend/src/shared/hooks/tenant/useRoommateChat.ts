import { useEffect, useRef, useState, useCallback } from 'react';
import { Client } from '@stomp/stompjs';
import { useQuery } from '@tanstack/react-query';
import { message as antMessage } from 'antd';
import { tenantService } from '@/shared/services/tenantService';
import { tenantKeys } from '../queryKeys';
import { ChatMessage } from '@/shared/types/tenant';
import { useAuthStore } from '@/stores/useAuthStore';

interface UseRoommateChatProps {
  postId?: string | number;
  enabled?: boolean;
}

export const useRoommateChat = ({ postId, enabled = true }: UseRoommateChatProps) => {
  const { user, token } = useAuthStore();
  const clientRef = useRef<Client | null>(null);
  const [isConnected, setIsConnected] = useState(false);
  const [isSending, setIsSending] = useState(false);
  const [realtimeMessages, setRealtimeMessages] = useState<ChatMessage[]>([]);

  // 1. Tải lịch sử tin nhắn từ Backend REST API
  const messagesQuery = useQuery({
    queryKey: tenantKeys.postMessages(postId || ''),
    queryFn: async () => {
      if (!postId) return [];
      const res = await tenantService.getGroupMessages(postId);
      return res || [];
    },
    enabled: Boolean(postId) && enabled,
  });

  // Reset tin nhắn tạm khi đổi phòng chat
  useEffect(() => {
    setRealtimeMessages([]);
  }, [postId]);

  // Đồng bộ tin nhắn ban đầu từ query
  useEffect(() => {
    if (messagesQuery.data) {
      setRealtimeMessages(messagesQuery.data);
    }
  }, [messagesQuery.data]);

  // 2. Thiết lập kết nối STOMP WebSocket
  useEffect(() => {
    if (!postId || !enabled) return;

    const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
    const host = window.location.host;
    const wsUrl = `${protocol}//${host}/ws`;

    const client = new Client({
      brokerURL: wsUrl,
      connectHeaders: token ? { Authorization: `Bearer ${token}` } : {},
      reconnectDelay: 5000,
      heartbeatIncoming: 4000,
      heartbeatOutgoing: 4000,
      onConnect: () => {
        setIsConnected(true);
        // Đăng ký nhận tin nhắn của nhóm
        client.subscribe(`/topic/roommate-group.${postId}`, (message) => {
          try {
            const newMsg: ChatMessage = JSON.parse(message.body);
            setRealtimeMessages((prev) => {
              if (prev.some((m) => m.id === newMsg.id)) return prev;
              return [...prev, newMsg];
            });
          } catch (err) {
            console.error('[RoommateChat] Error parsing message body:', err);
          }
        });
      },
      onDisconnect: () => {
        setIsConnected(false);
      },
      onStompError: (frame) => {
        console.error('[RoommateChat] Broker reported error: ' + frame.headers['message']);
        console.error('[RoommateChat] Additional details: ' + frame.body);
      },
      onWebSocketClose: () => {
        setIsConnected(false);
      },
    });

    client.activate();
    clientRef.current = client;

    return () => {
      if (client.active) {
        client.deactivate();
      }
      setIsConnected(false);
    };
  }, [postId, enabled]);

  // 3. Hàm gửi tin nhắn (STOMP với fallback REST)
  const sendMessage = useCallback(
    async (content: string) => {
      const text = content.trim();
      if (!text || !postId) return;

      setIsSending(true);
      try {
        if (clientRef.current && clientRef.current.connected) {
          clientRef.current.publish({
            destination: `/app/roommate-group.send.${postId}`,
            body: JSON.stringify({
              senderId: user?.id,
              content: text,
            }),
          });
        } else {
          // Fallback sang REST nếu WebSocket chưa kết nối kịp
          const res = await tenantService.sendGroupMessage(postId, text);
          if (res) {
            setRealtimeMessages((prev) => {
              if (prev.some((m) => m.id === res.id)) return prev;
              return [...prev, res];
            });
          }
        }
      } catch (err: any) {
        antMessage.error(err?.response?.data?.message || err?.message || 'Không thể gửi tin nhắn');
      } finally {
        setIsSending(false);
      }
    },
    [postId, user?.id]
  );

  return {
    messages: realtimeMessages,
    isLoading: messagesQuery.isLoading,
    isError: messagesQuery.isError,
    error: messagesQuery.error,
    isConnected,
    isSending,
    sendMessage,
    refetch: messagesQuery.refetch,
  };
};
