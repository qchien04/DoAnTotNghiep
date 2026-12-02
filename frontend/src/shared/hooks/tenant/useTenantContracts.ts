import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { message } from 'antd';
import { tenantService } from '@/shared/services/tenantService';
import { tenantKeys } from '../queryKeys';
import { TenantContractFilterParams } from '@/shared/types/tenant';

export const usePendingRoomInvitation = () => {
  const query = useQuery({
    queryKey: tenantKeys.pendingInvitation(),
    queryFn: () => tenantService.getPendingRoomInvitation(),
  });

  return {
    invitationData: query.data,
    isLoading: query.isLoading,
    isError: query.isError,
    error: query.error,
    refetch: query.refetch,
  };
};

export const useTenantContracts = (params?: TenantContractFilterParams) => {
  const query = useQuery({
    queryKey: tenantKeys.contractList(params),
    queryFn: () => tenantService.getMyContracts(params),
  });

  return {
    pageInfo: query.data,
    isLoading: query.isLoading,
    isError: query.isError,
    error: query.error,
    refetch: query.refetch,
  };
};

export const useTenantContractHistory = (id?: string | number | null) => {
  const query = useQuery({
    queryKey: [...tenantKeys.contractDetail(id ? String(id) : ''), 'history'] as const,
    queryFn: () => tenantService.getMyContractHistory(id!),
    enabled: !!id,
  });

  return {
    history: query.data ?? [],
    isLoading: query.isLoading,
    isError: query.isError,
    error: query.error,
    refetch: query.refetch,
  };
};

export const useAcceptRoomLink = () => {
  const queryClient = useQueryClient();

  const mutation = useMutation({
    mutationFn: (invitationId: string | number) => tenantService.acceptRoomLink(invitationId),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: tenantKeys.pendingInvitation() });
      queryClient.invalidateQueries({ queryKey: tenantKeys.contracts() });
      message.success('Liên kết phòng thành công!');
    },
    onError: (err: any) => {
      message.error(err?.response?.data?.message || err?.message || 'Không thể liên kết phòng');
    },
  });

  return {
    acceptRoomLink: mutation.mutateAsync,
    isAccepting: mutation.isPending,
  };
};

export const useRejectRoomLink = () => {
  const queryClient = useQueryClient();

  const mutation = useMutation({
    mutationFn: ({ invitationId, reason }: { invitationId: string | number; reason?: string }) =>
      tenantService.rejectRoomLink(invitationId, reason),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: tenantKeys.pendingInvitation() });
      queryClient.invalidateQueries({ queryKey: tenantKeys.contracts() });
      message.success('Đã từ chối lời mời liên kết phòng!');
    },
    onError: (err: any) => {
      message.error(err?.response?.data?.message || err?.message || 'Không thể từ chối liên kết phòng');
    },
  });

  return {
    rejectRoomLink: mutation.mutateAsync,
    isRejecting: mutation.isPending,
  };
};
