import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { message } from 'antd';
import { landlordService } from '@/shared/services/landlordService';
import { landlordKeys } from '../queryKeys';
import { CreateTenantDto, UpdateTenantDto, TenantFilterParams } from '@/shared/types/landlord';

export const useTenants = (params?: TenantFilterParams) => {
  const listQuery = useQuery({
    queryKey: landlordKeys.tenantList(params),
    queryFn: () => landlordService.getTenants(params),
  });

  return {
    pageInfo: listQuery.data,
    isLoading: listQuery.isLoading,
    isError: listQuery.isError,
    error: listQuery.error,
    refetch: listQuery.refetch,
  };
};

export const useTenantDetail = (id?: string | number | null) => {
  const query = useQuery({
    queryKey: landlordKeys.tenantDetail(id ? String(id) : ''),
    queryFn: () => landlordService.getTenantById(id!),
    enabled: !!id,
  });

  return {
    tenant: query.data,
    isLoading: query.isLoading,
    isError: query.isError,
    error: query.error,
    refetch: query.refetch,
  };
};

export const useLandlordTenantContracts = (
  id?: string | number | null,
  enabled = true
) => {
  const query = useQuery({
    queryKey: landlordKeys.tenantContracts(id ? String(id) : ''),
    queryFn: () => landlordService.getTenantContracts(id!),
    enabled: Boolean(id) && enabled,
  });

  return {
    contracts: query.data ?? [],
    isLoading: query.isLoading,
    isError: query.isError,
    refetch: query.refetch,
  };
};

export const useCreateTenant = () => {
  const queryClient = useQueryClient();

  const mutation = useMutation({
    mutationFn: (dto: CreateTenantDto) => landlordService.createTenant(dto),
    onSuccess: (_data, variables) => {
      queryClient.invalidateQueries({ queryKey: landlordKeys.tenants() });
      queryClient.invalidateQueries({ queryKey: landlordKeys.rooms() });
      message.success(
        variables.linkUserId
          ? 'Thêm khách thuê và gửi lời mời liên kết thành công!'
          : 'Thêm khách thuê thành công!'
      );
    },
    onError: (err: any) => {
      message.error(err?.response?.data?.message || err?.message || 'Không thể thêm khách thuê');
    },
  });

  return {
    createTenant: mutation.mutateAsync,
    isCreating: mutation.isPending,
  };
};

export const useUpdateTenant = () => {
  const queryClient = useQueryClient();

  const mutation = useMutation({
    mutationFn: ({ id, dto }: { id: string | number; dto: UpdateTenantDto }) =>
      landlordService.updateTenant(id, dto),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: landlordKeys.tenants() });
      message.success('Cập nhật khách thuê thành công!');
    },
    onError: (err: any) => {
      message.error(err?.response?.data?.message || err?.message || 'Không thể cập nhật khách thuê');
    },
  });

  return {
    updateTenant: mutation.mutateAsync,
    isUpdating: mutation.isPending,
  };
};

export const useDeleteTenant = () => {
  const queryClient = useQueryClient();

  const mutation = useMutation({
    mutationFn: (id: string | number) => landlordService.deleteTenant(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: landlordKeys.tenants() });
      queryClient.invalidateQueries({ queryKey: landlordKeys.rooms() });
      message.success('Xóa hồ sơ khách thuê thành công!');
    },
    onError: (err: any) => {
      message.error(err?.response?.data?.message || err?.message || 'Không thể xóa khách thuê');
    },
  });

  return {
    deleteTenant: mutation.mutateAsync,
    isDeleting: mutation.isPending,
  };
};

export const useRemoveTenantFromContract = () => {
  const queryClient = useQueryClient();

  const mutation = useMutation({
    mutationFn: ({ id, contractId }: { id: string | number; contractId: string | number }) =>
      landlordService.removeTenantFromContract(id, contractId),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: landlordKeys.tenants() });
      queryClient.invalidateQueries({ queryKey: landlordKeys.contracts() });
      queryClient.invalidateQueries({ queryKey: landlordKeys.rooms() });
      message.success('Đã chuyển khách thuê ra khỏi phòng thành công!');
    },
    onError: (err: any) => {
      message.error(err?.response?.data?.message || err?.message || 'Không thể chuyển khách ra khỏi phòng');
    },
  });

  return {
    removeTenantFromContract: (id: string | number, contractId: string | number) =>
      mutation.mutateAsync({ id, contractId }),
    isRemovingFromContract: mutation.isPending,
  };
};

export const useAddTenantToContract = () => {
  const queryClient = useQueryClient();

  const mutation = useMutation({
    mutationFn: ({ tenantId, contractId }: { tenantId: string | number; contractId: string | number }) =>
      landlordService.addTenantToContract(tenantId, contractId),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: landlordKeys.tenants() });
      queryClient.invalidateQueries({ queryKey: landlordKeys.contracts() });
      queryClient.invalidateQueries({ queryKey: landlordKeys.rooms() });
      message.success('Đã thêm khách thuê vào hợp đồng thành công!');
    },
    onError: (err: any) => {
      message.error(err?.response?.data?.message || err?.message || 'Không thể thêm khách thuê vào hợp đồng');
    },
  });

  return {
    addTenantToContract: (tenantId: string | number, contractId: string | number) =>
      mutation.mutateAsync({ tenantId, contractId }),
    isAddingToContract: mutation.isPending,
  };
};

export const useSearchLinkableUsers = (keyword: string, enabled = true) => {
  const trimmed = keyword.trim();
  const query = useQuery({
    queryKey: landlordKeys.linkableUsers(trimmed),
    queryFn: () => landlordService.searchLinkableUsers(trimmed),
    enabled: enabled && trimmed.length > 0,
  });

  return {
    users: query.data?.items ?? [],
    isLoading: query.isFetching,
  };
};

export const useInviteTenantLink = () => {
  const queryClient = useQueryClient();

  const mutation = useMutation({
    mutationFn: ({
      tenantId,
      userId,
      searchKeyword,
    }: {
      tenantId: string | number;
      userId?: string | number;
      searchKeyword?: string;
    }) => landlordService.inviteTenantLink(tenantId, { userId, searchKeyword }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: landlordKeys.tenants() });
      message.success('Đã gửi lời mời liên kết tài khoản!');
    },
    onError: (err: any) => {
      message.error(err?.response?.data?.message || err?.message || 'Không thể gửi lời mời liên kết');
    },
  });

  return {
    inviteTenantLink: mutation.mutateAsync,
    isInviting: mutation.isPending,
  };
};

export const useCancelTenantInvitation = () => {
  const queryClient = useQueryClient();

  const mutation = useMutation({
    mutationFn: (tenantId: string | number) => landlordService.cancelTenantInvitation(tenantId),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: landlordKeys.tenants() });
      message.success('Đã hủy lời mời liên kết!');
    },
    onError: (err: any) => {
      message.error(err?.response?.data?.message || err?.message || 'Không thể hủy lời mời liên kết');
    },
  });

  return {
    cancelInvitation: mutation.mutateAsync,
    isCancellingInvite: mutation.isPending,
  };
};
