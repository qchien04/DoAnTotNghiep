import apiClient from './api';
import { ChatMessage, Conversation, MessageType } from '@/shared/types/chat';

export const conversationService = {
  getConversations: async (): Promise<Conversation[]> => {
    const res = await apiClient.get<Conversation[]>('/api/v1/conversations');
    return res.data || [];
  },

  openOrCreateDirect: async (targetUserId: number): Promise<Conversation> => {
    const res = await apiClient.post<Conversation>('/api/v1/conversations/direct', {
      targetUserId,
    });
    return res.data;
  },

  getOrOpenRoommateGroup: async (postId: string | number): Promise<Conversation> => {
    const res = await apiClient.get<Conversation>(
      `/api/v1/conversations/roommate-group/${postId}`
    );
    return res.data;
  },

  getMessages: async (conversationId: string | number): Promise<ChatMessage[]> => {
    const res = await apiClient.get<ChatMessage[]>(
      `/api/v1/conversations/${conversationId}/messages`
    );
    return res.data || [];
  },

  sendMessage: async (
    conversationId: string | number,
    content: string,
    type: MessageType = 'TEXT'
  ): Promise<ChatMessage> => {
    const res = await apiClient.post<ChatMessage>(
      `/api/v1/conversations/${conversationId}/messages`,
      { content, type }
    );
    return res.data;
  },

  markAsRead: async (conversationId: string | number): Promise<void> => {
    await apiClient.post(`/api/v1/conversations/${conversationId}/read`);
  },
};
