import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { message } from 'antd';
import { tenantService } from '@/shared/services/tenantService';
import { tenantKeys } from '../queryKeys';
import { CreateTenantComplaintDto, TenantComplaintFilterParams } from '@/shared/types/tenant';

export const useMyComplaints = (params?: TenantComplaintFilterParams) => {
  const complaintsQuery = useQuery({
    queryKey: tenantKeys.complaintList(params),
    queryFn: () => tenantService.getMyComplaints(params),
  });

  return {
    pageInfo: complaintsQuery.data,
    isLoading: complaintsQuery.isLoading,
    isError: complaintsQuery.isError,
    error: complaintsQuery.error,
    refetch: complaintsQuery.refetch,
  };
};

export const useMyComplaintDetail = (id?: string | number | null) => {
  const query = useQuery({
    queryKey: tenantKeys.complaintDetail(id ? String(id) : ''),
    queryFn: () => tenantService.getComplaintById(id!),
    enabled: !!id,
  });

  return {
    complaint: query.data,
    isLoading: query.isLoading,
    isError: query.isError,
    error: query.error,
    refetch: query.refetch,
  };
};

export const useSubmitComplaint = () => {
  const queryClient = useQueryClient();

  const submitMutation = useMutation({
    mutationFn: (dto: CreateTenantComplaintDto) => tenantService.submitComplaint(dto),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: tenantKeys.myComplaints() });
      message.success('Gửi phản ánh sự cố thành công! Chủ trọ sẽ nhận được thông báo để hẹn thợ.');
    },
    onError: (err: any) => {
      message.error(err?.response?.data?.message || err?.message || 'Không thể gửi khiếu nại báo hỏng');
    },
  });

  return {
    submitComplaint: submitMutation.mutateAsync,
    isSubmitting: submitMutation.isPending,
  };
};

export const useDeleteComplaint = () => {
  const queryClient = useQueryClient();

  const deleteMutation = useMutation({
    mutationFn: (id: string | number) => tenantService.deleteComplaint(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: tenantKeys.myComplaints() });
      message.success('Đã xóa báo hỏng thành công');
    },
    onError: (err: any) => {
      message.error(err?.response?.data?.message || err?.message || 'Không thể xóa báo hỏng');
    },
  });

  return {
    deleteComplaint: deleteMutation.mutateAsync,
    isDeleting: deleteMutation.isPending,
  };
};
