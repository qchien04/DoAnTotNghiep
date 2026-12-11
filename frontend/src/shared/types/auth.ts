export type Role = 'ROLE_ADMIN' | 'ROLE_LANDLORD' | 'ROLE_TENANT' | 'ROLE_USER' | 'ROLE_STUDENT' | 'ROLE_TEACHER';

export type Gender = 'MALE' | 'FEMALE' | 'OTHER';
export type GenderPreference = 'MALE_ONLY' | 'FEMALE_ONLY' | 'ANY';
export type UserStatus = 'ACTIVE' | 'INACTIVE' | 'BANNED';

export interface User {
  id: number;
  userCode?: string;
  username: string;
  fullName: string;
  email: string;
  phone?: string;
  avatarUrl?: string;
  idCardNumber?: string;
  dateOfBirth?: string;
  gender?: Gender | string;
  genderPreference?: GenderPreference | string;
  smokes?: boolean;
  hasPet?: boolean;
  bio?: string;
  role: Role;
  status?: UserStatus | string;
  enabled: boolean;
  landlordVerified?: boolean;
  landlordVerificationStatus?: 'UNVERIFIED' | 'PENDING' | 'VERIFIED' | 'REJECTED';
  landlordRejectionReason?: string | null;
  landlordVerifiedAt?: string | null;
  hasBadWarning?: boolean;
  warningCount?: number;
  warningNote?: string | null;
  createdAt?: string;
}

export interface LoginPayload {
  username: string;
  password: string;
}

export interface RegisterPayload {
  username: string;
  password: string;
  fullName: string;
  email: string;
  phone?: string;
  role?: Role;
  otpCode: string;
}

export interface RefreshTokenPayload {
  refreshToken: string;
}

export interface ChangePasswordPayload {
  oldPassword: string;
  newPassword: string;
  confirmPassword: string;
}

export interface ResetPasswordPayload {
  email: string;
  otpCode: string;
  newPassword: string;
  confirmPassword: string;
}

export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresIn: number;
  user: User;
}

export interface HomeStats {
  projectTitle: string;
  description: string;
  studentName: string;
  studentId: string;
  instructorName: string;
  systemStatus: string;
  totalUsers: number;
  features: Record<string, string>;
}
