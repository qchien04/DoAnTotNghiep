import { create } from 'zustand';
import { Client, StompSubscription } from '@stomp/stompjs';
import { message } from 'antd';
import { ChatMessage, Conversation, MessageType } from '@/shared/types/chat';
import { conversationService } from '@/shared/services/conversationService';
import { fileService } from '@/shared/services/fileService';

export const formatMessagePreview = (
  msg?: ChatMessage,
  currentUserId?: number | string
): string => {
  if (!msg) return '';
  const body = msg.type === 'IMAGE' ? '[Hình ảnh]' : msg.content;
  const isOwn = currentUserId !== undefined && Number(msg.sender?.id) === Number(currentUserId);
  return isOwn ? `Bạn: ${body}` : body;
};

export const formatChatTime = (iso?: string): string => {
  if (!iso) return '';
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) return '';
  const now = new Date();
  const isSameDay =
    date.getDate() === now.getDate() &&
    date.getMonth() === now.getMonth() &&
    date.getFullYear() === now.getFullYear();

  if (isSameDay) {
    return date.toLocaleTimeString('vi-VN', { hour: '2-digit', minute: '2-digit' });
  }
  return date.toLocaleDateString('vi-VN', { day: '2-digit', month: '2-digit' });
};

interface ChatState {
  conversations: Conversation[];
  activeConversationId: number | null;
  messages: Record<number, ChatMessage[]>;
  isLoadingConversations: boolean;
  isLoadingMessages: boolean;
  isSending: boolean;
  isConnected: boolean;

  loadConversations: () => Promise<Conversation[]>;
  openDirectConversation: (targetUserId: number) => Promise<Conversation | null>;
  openRoommateGroupConversation: (postId: string | number) => Promise<Conversation | null>;
  setActiveConversation: (id: number | null) => Promise<void>;
  sendMessage: (text: string, type?: MessageType) => Promise<boolean>;
  sendImages: (files: File[]) => Promise<boolean>;
  connectWebSocket: (userId: number, token?: string | null) => void;
  disconnectWebSocket: () => void;
}

let stompClient: Client | null = null;
let userSubscription: StompSubscription | null = null;
let activeRoomSubscription: StompSubscription | null = null;
let currentSubscribedConvId: number | null = null;
let connectedUserId: number | null = null;

const syncActiveConversationSubscription = (
  convId: number | null,
  onMessage: (msg: ChatMessage) => void
) => {
  if (activeRoomSubscription) {
    activeRoomSubscription.unsubscribe();
    activeRoomSubscription = null;
    currentSubscribedConvId = null;
  }

  if (!stompClient || !stompClient.connected || !convId) {
    return;
  }

  currentSubscribedConvId = convId;
  activeRoomSubscription = stompClient.subscribe(`/topic/chat.${convId}`, (frame) => {
    try {
      const msg: ChatMessage = JSON.parse(frame.body);
      onMessage(msg);
    } catch (err) {
      console.error('[Chat] Error parsing room message:', err);
    }
  });
};

export const useChatStore = create<ChatState>((set, get) => {
  const handleIncomingMessage = (incoming: ChatMessage) => {
    const convId = incoming.conversationId;
    const state = get();
    const isActive = state.activeConversationId === convId;
    const isOwn = connectedUserId !== null && Number(incoming.sender?.id) === Number(connectedUserId);

    const existingList = state.messages[convId] || [];
    const alreadyExists = existingList.some((m) => m.id === incoming.id);
    const nextList = alreadyExists ? existingList : [...existingList, incoming];

    const convExists = state.conversations.some((c) => c.id === convId);
    if (!convExists) {
      get().loadConversations();
    }

    const updatedConversations = state.conversations
      .map((c) =>
        c.id === convId
          ? {
              ...c,
              lastMessage: incoming,
              updatedAt: incoming.createdAt,
              unreadCount: isActive || isOwn ? 0 : c.unreadCount + (alreadyExists ? 0 : 1),
            }
          : c
      )
      .sort((a, b) => new Date(b.updatedAt).getTime() - new Date(a.updatedAt).getTime());

    set({
      messages: {
        ...state.messages,
        [convId]: nextList,
      },
      conversations: updatedConversations,
    });

    if (isActive && !isOwn) {
      conversationService.markAsRead(convId).catch(() => {});
    }
  };

  return {
    conversations: [],
    activeConversationId: null,
    messages: {},
    isLoadingConversations: false,
    isLoadingMessages: false,
    isSending: false,
    isConnected: false,

    loadConversations: async () => {
      set({ isLoadingConversations: true });
      try {
        const list = await conversationService.getConversations();
        set({ conversations: list, isLoadingConversations: false });
        return list;
      } catch (err) {
        console.error('[Chat] Failed to load conversations:', err);
        set({ isLoadingConversations: false });
        return [];
      }
    },

    openDirectConversation: async (targetUserId: number) => {
      try {
        const conv = await conversationService.openOrCreateDirect(targetUserId);
        set((state) => {
          const filtered = state.conversations.filter((c) => c.id !== conv.id);
          return {
            conversations: [conv, ...filtered],
            activeConversationId: conv.id,
          };
        });
        await get().setActiveConversation(conv.id);
        return conv;
      } catch (err) {
        console.error('[Chat] Failed to open direct conversation:', err);
        return null;
      }
    },

    openRoommateGroupConversation: async (postId: string | number) => {
      try {
        const conv = await conversationService.getOrOpenRoommateGroup(postId);
        set((state) => {
          const filtered = state.conversations.filter((c) => c.id !== conv.id);
          return {
            conversations: [conv, ...filtered],
            activeConversationId: conv.id,
          };
        });
        await get().setActiveConversation(conv.id);
        return conv;
      } catch (err) {
        console.error('[Chat] Failed to open roommate group conversation:', err);
        return null;
      }
    },

    setActiveConversation: async (id: number | null) => {
      if (!id) {
        syncActiveConversationSubscription(null, handleIncomingMessage);
        set({ activeConversationId: null, isLoadingMessages: false });
        return;
      }

      set({ activeConversationId: id, isLoadingMessages: true });
      if (currentSubscribedConvId !== id) {
        syncActiveConversationSubscription(id, handleIncomingMessage);
      }

      try {
        const list = await conversationService.getMessages(id);
        set((state) => ({
          messages: {
            ...state.messages,
            [id]: list,
          },
          conversations: state.conversations.map((c) =>
            c.id === id ? { ...c, unreadCount: 0 } : c
          ),
          isLoadingMessages: false,
        }));
      } catch (err) {
        console.error('[Chat] Failed to load messages:', err);
        set({ isLoadingMessages: false });
      }
    },

    sendMessage: async (text: string, type: MessageType = 'TEXT') => {
      const { activeConversationId } = get();
      const trimmed = text.trim();
      if (!activeConversationId || !trimmed) {
        return false;
      }

      set({ isSending: true });
      try {
        const saved = await conversationService.sendMessage(activeConversationId, trimmed, type);
        handleIncomingMessage(saved);
        set({ isSending: false });
        return true;
      } catch (err) {
        console.error('[Chat] Failed to send message:', err);
        set({ isSending: false });
        return false;
      }
    },

    sendImages: async (files: File[]) => {
      const { activeConversationId } = get();
      if (!activeConversationId || files.length === 0) {
        return false;
      }

      const validImages = files.filter((f) => {
        if (!f.type.startsWith('image/')) {
          message.warning(`Tệp "${f.name}" không phải hình ảnh hợp lệ.`);
          return false;
        }
        if (f.size > 15 * 1024 * 1024) {
          message.warning(`Ảnh "${f.name}" vượt quá giới hạn 15MB.`);
          return false;
        }
        return true;
      });

      if (validImages.length === 0) {
        return false;
      }

      set({ isSending: true });
      let sentAny = false;
      try {
        for (const file of validImages) {
          const url = await fileService.uploadImage(file, 'chat');
          if (!url) {
            throw new Error('Không nhận được đường dẫn ảnh');
          }
          const saved = await conversationService.sendMessage(activeConversationId, url, 'IMAGE');
          handleIncomingMessage(saved);
          sentAny = true;
        }
        return sentAny;
      } catch (err: any) {
        console.error('[Chat] Failed to send image:', err);
        message.error(err?.response?.data?.message || err?.message || 'Không thể gửi ảnh');
        return sentAny;
      } finally {
        set({ isSending: false });
      }
    },

    connectWebSocket: (userId: number, token?: string | null) => {
      if (!userId) return;
      if (stompClient && stompClient.active && connectedUserId === userId) {
        return;
      }

      if (stompClient && stompClient.active) {
        stompClient.deactivate();
      }

      connectedUserId = userId;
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
          set({ isConnected: true });
          if (userSubscription) {
            userSubscription.unsubscribe();
          }
          userSubscription = client.subscribe(`/topic/chat.user.${userId}`, (frame) => {
            try {
              const msg: ChatMessage = JSON.parse(frame.body);
              handleIncomingMessage(msg);
            } catch (err) {
              console.error('[Chat] Error parsing user message:', err);
            }
          });
          syncActiveConversationSubscription(get().activeConversationId, handleIncomingMessage);
        },
        onDisconnect: () => set({ isConnected: false }),
        onWebSocketClose: () => set({ isConnected: false }),
        onStompError: (frame) => {
          console.error('[Chat] STOMP error:', frame.headers['message']);
        },
      });

      client.activate();
      stompClient = client;
    },

    disconnectWebSocket: () => {
      if (userSubscription) {
        userSubscription.unsubscribe();
        userSubscription = null;
      }
      if (activeRoomSubscription) {
        activeRoomSubscription.unsubscribe();
        activeRoomSubscription = null;
      }
      currentSubscribedConvId = null;
      connectedUserId = null;
      if (stompClient && stompClient.active) {
        stompClient.deactivate();
      }
      stompClient = null;
      set({ isConnected: false });
    },
  };
});
