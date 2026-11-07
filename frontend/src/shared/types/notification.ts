export type NotificationType =
  | 'INVOICE'
  | 'CONTRACT'
  | 'COMPLAINT'
  | 'ROOMMATE'
  | 'ROOM_LINK'
  | 'SYSTEM';

export interface NotificationResponse {
  id: number;
  title: string;
  content: string;
  notificationType: NotificationType;
  relatedEntityType?: string;
  relatedEntityId?: number;
  isRead: boolean;
  createdAt: string;
}
