import apiClient from './api';
import { AuthResponse, LoginPayload, RegisterPayload, User } from '@/shared/types/auth';

export const authService = {
  login: async (payload: LoginPayload): Promise<AuthResponse> => {
    const res = await apiClient.post<AuthResponse>('/api/v1/auth/login', payload);
    return res.data;
  },

  sendRegisterOtp: async (email: string): Promise<void> => {
    await apiClient.post<void>('/api/v1/auth/otp/send-register', { email });
  },

  register: async (payload: RegisterPayload): Promise<User> => {
    const res = await apiClient.post<User>('/api/v1/auth/register', payload);
    return res.data;
  },

  refreshToken: async (refreshToken: string): Promise<AuthResponse> => {
    const res = await apiClient.post<AuthResponse>('/api/v1/auth/refresh-token', { refreshToken });
    return res.data;
  },

  logout: async (refreshToken?: string | null): Promise<void> => {
    await apiClient.post<void>('/api/v1/auth/logout', { refreshToken });
  },

  logoutAll: async (): Promise<void> => {
    await apiClient.post<void>('/api/v1/auth/logout-all');
  },

  changePassword: async (data: {
    oldPassword: string;
    newPassword: string;
    confirmPassword: string;
  }): Promise<void> => {
    await apiClient.post<void>('/api/v1/auth/change-password', data);
  },

  sendForgotPasswordOtp: async (email: string): Promise<void> => {
    await apiClient.post<void>('/api/v1/auth/forgot-password/send-otp', { email });
  },

  resetPassword: async (data: {
    email: string;
    otpCode: string;
    newPassword: string;
    confirmPassword: string;
  }): Promise<void> => {
    await apiClient.post<void>('/api/v1/auth/forgot-password/reset', data);
  },

  getMe: async (): Promise<User> => {
    const res = await apiClient.get<User>('/api/v1/auth/me');
    return res.data;
  },

  updateProfile: async (data: {
    fullName?: string;
    phone?: string;
    dateOfBirth?: string;
    gender?: string;
    genderPreference?: string;
    smokes?: boolean;
    hasPet?: boolean;
    bio?: string;
    avatarUrl?: string;
  }): Promise<User> => {
    const res = await apiClient.put<User>('/api/v1/users/profile', data);
    return res.data;
  },
};
