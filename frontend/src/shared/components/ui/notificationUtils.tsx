import {
  AlertTriangle,
  Building2,
  DollarSign,
  FileSignature,
  ShieldAlert,
  Sparkles,
} from 'lucide-react';

export const formatRelativeTime = (dateStr?: string) => {
  if (!dateStr) return '';
  const date = new Date(dateStr);
  const now = new Date();
  const diffSec = Math.floor((now.getTime() - date.getTime()) / 1000);

  if (diffSec < 60) return 'Vừa xong';
  const diffMin = Math.floor(diffSec / 60);
  if (diffMin < 60) return `${diffMin} phút trước`;
  const diffHours = Math.floor(diffMin / 60);
  if (diffHours < 24) return `${diffHours} giờ trước`;
  const diffDays = Math.floor(diffHours / 24);
  if (diffDays < 7) return `${diffDays} ngày trước`;

  return date.toLocaleDateString('vi-VN', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
  });
};

export const resolveNotificationLink = (
  type: string,
  role?: string,
  relatedEntityType?: string
) => {
  const isLandlord = role === 'ROLE_LANDLORD';
  const isAdmin = role === 'ROLE_ADMIN';

  if (relatedEntityType === 'ROOM') {
    if (isAdmin) return '/admin/rooms/moderation';
    if (isLandlord) return '/landlord/rooms';
  }
  if (relatedEntityType === 'REPORT' && isAdmin) {
    return '/admin/reports';
  }

  switch (type) {
    case 'INVOICE':
      return isLandlord ? '/landlord/bills' : '/tenant/bills';
    case 'CONTRACT':
      return isLandlord ? '/landlord/contracts' : '/tenant/contracts';
    case 'COMPLAINT':
      return isLandlord ? '/landlord/complaints' : '/tenant/complaints';
    case 'ROOM_LINK':
      return '/tenant/contracts';
    case 'ROOMMATE':
      return isLandlord ? '/roommates' : '/tenant/posts';
    case 'SYSTEM':
    default:
      if (isAdmin) return '/admin';
      return isLandlord ? '/landlord' : '/tenant/contracts';
  }
};

export const resolveNotificationsPagePath = (role?: string) => {
  if (role === 'ROLE_ADMIN') return '/admin/notifications';
  if (role === 'ROLE_LANDLORD') return '/landlord/notifications';
  return '/tenant/notifications';
};

export const getNotificationIcon = (type: string, relatedEntityType?: string) => {
  if (relatedEntityType === 'ROOM') {
    return <Building2 className="w-4 h-4 text-indigo-500" />;
  }
  switch (type) {
    case 'COMPLAINT':
      return <AlertTriangle className="w-4 h-4 text-amber-500" />;
    case 'INVOICE':
      return <DollarSign className="w-4 h-4 text-emerald-500" />;
    case 'CONTRACT':
    case 'ROOM_LINK':
      return <FileSignature className="w-4 h-4 text-blue-500" />;
    case 'ROOMMATE':
      return <Sparkles className="w-4 h-4 text-purple-500" />;
    case 'SYSTEM':
    default:
      return <ShieldAlert className="w-4 h-4 text-slate-500" />;
  }
};

export const getNotificationIconBg = (type: string, relatedEntityType?: string) => {
  if (relatedEntityType === 'ROOM') {
    return 'bg-indigo-50 dark:bg-indigo-950/40 border-indigo-200 dark:border-indigo-900/50';
  }
  switch (type) {
    case 'COMPLAINT':
      return 'bg-amber-50 dark:bg-amber-950/40 border-amber-200 dark:border-amber-900/50';
    case 'INVOICE':
      return 'bg-emerald-50 dark:bg-emerald-950/40 border-emerald-200 dark:border-emerald-900/50';
    case 'CONTRACT':
    case 'ROOM_LINK':
      return 'bg-blue-50 dark:bg-blue-950/40 border-blue-200 dark:border-blue-900/50';
    case 'ROOMMATE':
      return 'bg-purple-50 dark:bg-purple-950/40 border-purple-200 dark:border-purple-900/50';
    case 'SYSTEM':
    default:
      return 'bg-slate-100 dark:bg-slate-800 border-slate-200 dark:border-slate-700';
  }
};

export const getNotificationTypeLabel = (type: string, relatedEntityType?: string) => {
  if (relatedEntityType === 'ROOM') return 'Kiểm duyệt phòng';
  switch (type) {
    case 'INVOICE':
      return 'Hóa đơn';
    case 'CONTRACT':
      return 'Hợp đồng';
    case 'COMPLAINT':
      return 'Khiếu nại';
    case 'ROOM_LINK':
      return 'Liên kết phòng';
    case 'ROOMMATE':
      return 'Ở ghép';
    case 'SYSTEM':
    default:
      return 'Hệ thống';
  }
};
