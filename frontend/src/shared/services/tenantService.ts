import apiClient from './api';
import { PageResponse } from '@/shared/types/api';
import {
  RoommatePost,
  UpdateRoommatePostDto,
  PostSearchParams,
  TenantMyRoommatePostFilterParams,
  TenantContractFilterParams,
  TenantInvoiceFilterParams,
  TenantComplaintFilterParams,
  CreateRoommatePostDto,
  RoommateApplication,
  ApplyRoommateDto,
  TenantLinkPendingResponse,
  CreateTenantComplaintDto,
} from '@/shared/types/tenant';
import { InvoiceResponse, Complaint, RentalContract } from '@/shared/types/landlord';

export const tenantService = {
  // 1. Bài đăng ở ghép (UC 30 - 35, 40)
  searchPosts: async (params?: PostSearchParams): Promise<PageResponse<RoommatePost>> => {
    const res = await apiClient.get<PageResponse<RoommatePost>>('/api/v1/tenant/posts/search', { params });
    return res.data;
  },

  getMyPosts: async (params?: TenantMyRoommatePostFilterParams): Promise<PageResponse<RoommatePost>> => {
    const res = await apiClient.get<PageResponse<RoommatePost>>('/api/v1/tenant/posts/my-posts', { params });
    return res.data;
  },

  getPostById: async (id: string | number): Promise<RoommatePost> => {
    const res = await apiClient.get<RoommatePost>(`/api/v1/tenant/posts/${id}`);
    return res.data;
  },

  createPost: async (dto: CreateRoommatePostDto): Promise<RoommatePost> => {
    const res = await apiClient.post<RoommatePost>('/api/v1/tenant/posts', dto);
    return res.data;
  },

  updatePost: async (id: string | number, dto: UpdateRoommatePostDto): Promise<RoommatePost> => {
    const res = await apiClient.put<RoommatePost>(`/api/v1/tenant/posts/${id}`, dto);
    return res.data;
  },

  closePost: async (id: string | number): Promise<void> => {
    await apiClient.post<void>(`/api/v1/tenant/posts/${id}/close`);
  },

  completePost: async (id: string | number): Promise<void> => {
    await apiClient.post<void>(`/api/v1/tenant/posts/${id}/complete`);
  },

  reopenPost: async (id: string | number): Promise<void> => {
    await apiClient.post<void>(`/api/v1/tenant/posts/${id}/reopen`);
  },

  // 2. Ứng tuyển & Quản lý nhóm (UC 36 - 39)
  applyToGroup: async (dto: ApplyRoommateDto): Promise<RoommateApplication> => {
    const res = await apiClient.post<RoommateApplication>('/api/v1/tenant/applications', dto);
    return res.data;
  },

  getApplicationsByPostId: async (postId: string | number): Promise<RoommateApplication[]> => {
    const res = await apiClient.get<RoommateApplication[]>(`/api/v1/tenant/posts/${postId}/applications`);
    return res.data;
  },

  approveApplication: async (applicationId: string | number): Promise<void> => {
    await apiClient.post<void>(
      `/api/v1/tenant/applications/${applicationId}/approve`
    );
  },

  rejectApplication: async (applicationId: string | number, reason?: string): Promise<void> => {
    await apiClient.post<void>(
      `/api/v1/tenant/applications/${applicationId}/reject`,
      { reason }
    );
  },

  kickMember: async (postId: string | number, applicationId: string | number): Promise<void> => {
    await apiClient.post<void>(
      `/api/v1/tenant/posts/${postId}/applications/${applicationId}/kick`
    );
  },

  renewPost: async (postId: string | number): Promise<void> => {
    await apiClient.post<void>(`/api/v1/tenant/posts/${postId}/renew`);
  },

  leavePost: async (postId: string | number): Promise<void> => {
    await apiClient.post<void>(`/api/v1/tenant/posts/${postId}/leave`);
  },

  // 3. Liên kết tài khoản & Hợp đồng của tôi (UC 41 - 42)
  acceptTenantLink: async (invitationId: string | number): Promise<void> => {
    await apiClient.post<void>(`/api/v1/tenant/link-invitations/${invitationId}/accept`);
  },

  rejectTenantLink: async (invitationId: string | number, reason?: string): Promise<void> => {
    await apiClient.post<void>(`/api/v1/tenant/link-invitations/${invitationId}/reject`, { reason });
  },

  getPendingTenantLink: async (): Promise<TenantLinkPendingResponse> => {
    const res = await apiClient.get<TenantLinkPendingResponse>('/api/v1/tenant/link-invitations/pending');
    return res.data;
  },

  getMyContracts: async (params?: TenantContractFilterParams): Promise<PageResponse<RentalContract>> => {
    const res = await apiClient.get<PageResponse<RentalContract>>('/api/v1/tenant/contracts', {
      params: {
        ...params,
        status: params?.status === 'ALL' ? undefined : params?.status,
      },
    });
    return res.data;
  },

  getMyContractHistory: async (id: string | number): Promise<RentalContract[]> => {
    const res = await apiClient.get<RentalContract[]>(`/api/v1/tenant/contracts/${id}/history`);
    return res.data;
  },

  // 4. Hóa đơn (UC 43 - 44)
  getMyInvoices: async (params?: TenantInvoiceFilterParams): Promise<PageResponse<InvoiceResponse>> => {
    const res = await apiClient.get<PageResponse<InvoiceResponse>>('/api/v1/tenant/invoices', { params });
    return res.data;
  },

  confirmInvoiceTransferred: async (invoiceId: string | number): Promise<void> => {
    await apiClient.post<void>(`/api/v1/tenant/invoices/${invoiceId}/confirm-transferred`);
  },

  // 5. Báo hỏng sự cố (UC 45 - 46)
  getMyComplaints: async (params?: TenantComplaintFilterParams): Promise<PageResponse<Complaint>> => {
    const res = await apiClient.get<PageResponse<Complaint>>('/api/v1/tenant/complaints', { params });
    return res.data;
  },

  getComplaintById: async (id: string | number): Promise<Complaint> => {
    const res = await apiClient.get<Complaint>(`/api/v1/tenant/complaints/${id}`);
    return res.data;
  },

  submitComplaint: async (dto: CreateTenantComplaintDto): Promise<Complaint> => {
    const res = await apiClient.post<Complaint>('/api/v1/tenant/complaints', dto);
    return res.data;
  },

  deleteComplaint: async (id: string | number): Promise<void> => {
    await apiClient.delete<void>(`/api/v1/tenant/complaints/${id}`);
  },
};
