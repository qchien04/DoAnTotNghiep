import { PagingParams } from '@/shared/types/api';
import { Room, Tenant } from '@/shared/types/landlord';

/**
 * Định nghĩa kiểu dữ liệu cho Role: Người thuê (Tenant) - 17 Use Cases (UC 30 - 46)
 */

// 1. Bài đăng ở ghép (UC 30 - 35, 40)
export type RoommatePostStatus = 'OPEN' | 'COMPLETED' | 'CLOSED';

export interface RoommateMember {
  userId: number | string;
  fullName: string;
  avatarUrl?: string;
  isAuthor: boolean;
  joinedAt?: string;
}

export interface PostServiceItem {
  name: string;
  unitPrice: number;
  unit: string;
  billingMethod: 'METER_INDEX' | 'FIXED_PER_ROOM' | 'FIXED_PER_PERSON' | 'FIXED_PER_UNIT' | string;
}

export interface RoommatePost {
  id: string | number;
  title: string;
  author?: {
    id: number | string;
    fullName: string;
    avatarUrl?: string;
    phone?: string;
    email?: string;
  };
  room?: Room;
  areaName?: string;
  district?: string;
  city?: string;
  sharePrice: number;
  totalRoomPrice?: number;
  neededRoommates: number;
  currentRoommates: number;
  services?: PostServiceItem[];
  latitude?: number;
  longitude?: number;
  radiusKm?: number;
  genderPreference?: 'ANY' | 'MALE_ONLY' | 'FEMALE_ONLY';
  isNoSmoking?: boolean;
  isPetFriendly?: boolean;
  description: string;
  status: RoommatePostStatus;
  isAutoApprove?: boolean;
  postType?: 'HAS_ROOM' | 'SEARCHING_ROOM';
  imageUrls?: string[];
  expiresAt?: string;
  createdAt: string;
  updatedAt?: string;
  currentUserApplicationStatus?: ApplicationStatus;
  isMember?: boolean;
  pendingApplicantsCount?: number;
  rejectReason?: string;
  members?: RoommateMember[];
}

export interface ChatMessage {
  id: number;
  postId: number;
  senderId: number;
  senderName: string;
  senderAvatar?: string;
  content: string;
  createdAt: string;
}

export interface CreateRoommatePostDto {
  title: string;
  description?: string;
  postType?: 'HAS_ROOM' | 'SEARCHING_ROOM';
  roomId?: number | string | null;
  roomAddress?: string;
  district?: string;
  city?: string;
  sharePrice: number;
  totalRoomPrice?: number;
  neededRoommates: number;
  latitude?: number;
  longitude?: number;
  radiusKm?: number;
  imageUrls?: string[];
  genderPreference?: 'ANY' | 'MALE_ONLY' | 'FEMALE_ONLY';
  isNoSmoking?: boolean;
  isPetFriendly?: boolean;
  isAutoApprove?: boolean;
}

export interface UpdateRoommatePostDto {
  title?: string;
  sharePrice?: number;
  description?: string;
}

export interface PostSearchParams extends PagingParams {
  keyword?: string;
  district?: string;
  hasRoom?: boolean;
  minPrice?: number;
  maxPrice?: number;
  genderPreference?: 'MALE_ONLY' | 'FEMALE_ONLY' | 'ANY';
  noSmoking?: boolean;
}

export interface TenantMyRoommatePostFilterParams extends PagingParams {
  status?: RoommatePostStatus | 'ALL' | string;
  keyword?: string;
  hasRoom?: boolean;
}

export interface TenantContractFilterParams extends PagingParams {
  keyword?: string;
  status?: 'ACTIVE' | 'TERMINATED' | 'ALL' | string;
}

export interface TenantInvoiceFilterParams extends PagingParams {
  keyword?: string;
  billingPeriod?: string;
  status?: string;
}

export interface TenantComplaintFilterParams extends PagingParams {
  keyword?: string;
  status?: string;
  severity?: string;
}

export interface TenantRejectRoomLinkDto {
  reason?: string;
}

export interface TenantRejectApplicationDto {
  reason?: string;
}

// 2. Ứng tuyển & Quản lý nhóm ở ghép (UC 36 - 39)
export type ApplicationStatus = 'PENDING' | 'APPROVED' | 'REJECTED';

export interface RoommateApplication {
  id: string | number;
  postId: string | number;
  postTitle?: string;
  applicantId: string | number;
  applicantName: string;
  applicantPhone?: string;
  applicantAvatar?: string;
  introMessage?: string;
  gender?: 'MALE' | 'FEMALE' | 'OTHER' | string;
  isSmoking?: boolean;
  isPet?: boolean;
  status: ApplicationStatus;
  rejectReason?: string;
  createdAt: string;
}

export interface LifestyleOptionResponse {
  id: number;
  questionId: number;
  label: string;
  value: number;
  sortOrder: number;
}

export interface LifestyleQuestionResponse {
  id: number;
  code: string;
  label: string;
  category?: string;
  qType: string;
  isHard: boolean;
  weight: number;
  sortOrder: number;
  options: LifestyleOptionResponse[];
}

export interface ApplyRoommateDto {
  postId: string | number;
  introMessage: string;
  gender?: string;
  isSmoking?: boolean;
  isPet?: boolean;
}

// 3. Phòng của tôi & Lời mời liên kết (UC 41 - 42)
export interface RoomLinkInvitation {
  id: string;
  landlordName: string;
  landlordPhone: string;
  buildingName: string;
  roomName: string;
  address: string;
  monthlyRent: number;
  roleInRoom: 'REPRESENTATIVE' | 'MEMBER';
  inviteDate: string;
  status: 'PENDING' | 'ACCEPTED' | 'REJECTED';
}

export interface MyRoomDetails {
  hasLinkedRoom: boolean;
  hasPendingInvitation?: boolean;
  invitation?: RoomLinkInvitation;
  room?: {
    id: string;
    name: string;
    buildingName: string;
    address: string;
    monthlyRent: number;
    deposit: number;
    area: number;
    roommates: {
      name: string;
      role: string;
      phone: string;
      avatar?: string;
    }[];
    amenities: string[];
    landlord: {
      name: string;
      phone: string;
      bankAccount?: {
        bankName: string;
        accountNumber: string;
        accountHolder: string;
      };
    };
  };
  contract?: {
    contractNumber: string;
    startDate: string;
    endDate: string;
    monthlyRent: number;
    depositAmount: number;
    paymentCycleDay?: number;
    services: {
      id?: number;
      serviceName: string;
      appliedUnitPrice: number;
      unit: string;
      billingMethod?: string;
      lastIndex?: number;
    }[];
  };
}

export interface TenantContractHistory {
  id: number;
  status: string; // ACTIVE, TERMINATED
  isCurrent: boolean;
  isRepresentative: boolean;
  startDate: string;
  endDate: string;
  monthlyRent: number;
  depositAmount: number;
  depositRefundAmount?: number | null;
  paymentCycleDay?: number;
  termsAndConditions?: string;
  pdfFileUrl?: string;
  roomId?: number;
  roomName?: string;
  buildingName?: string;
  buildingAddress?: string;
  roomArea?: number;
  landlordName?: string;
  landlordPhone?: string;
  representativeTenant?: Tenant;
  tenants?: Tenant[];
  services?: Array<{
    id?: number;
    serviceName: string;
    appliedUnitPrice: number;
    unit: string;
    billingMethod?: string;
    lastIndex?: number;
  }>;
}

// 4. Lịch sử hóa đơn
// (UC 43 - 44)

// 5. Báo hỏng sự cố của Người thuê (UC 45 - 46)
export interface CreateTenantComplaintDto {
  contractId: number | string;
  type: 'AIR_CONDITIONER' | 'ELECTRICITY' | 'WATER' | 'SECURITY' | 'OTHER' | string;
  title: string;
  content: string;
  urgency: 'LOW' | 'MEDIUM' | 'HIGH' | 'URGENT';
  images?: string[];
}
