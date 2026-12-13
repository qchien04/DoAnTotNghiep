import { UserSummary } from '@/shared/types/landlord';

export type ConversationType = 'DIRECT' | 'ROOMMATE_GROUP';

export type MessageType = 'TEXT' | 'IMAGE';

export interface ChatUser extends UserSummary {
  role?: 'ROLE_TENANT' | 'ROLE_LANDLORD' | 'ROLE_ADMIN' | string;
}

export interface ChatMessage {
  id: number;
  conversationId: number;
  sender: ChatUser;
  type: MessageType;
  content: string;
  createdAt: string;
}

export interface Conversation {
  id: number;
  type: ConversationType;
  postId?: number;
  title: string;
  participant?: ChatUser;
  lastMessage?: ChatMessage;
  unreadCount: number;
  updatedAt: string;
}
