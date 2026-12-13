import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { message } from 'antd';
import { landlordService } from '@/shared/services/landlordService';
import { landlordKeys } from '../queryKeys';
import {
  CreateContractDto,
  AmendContractDto,
  TerminateContractDto,
  ContractFilterParams,
} from '@/shared/types/landlord';

export const useContracts = (
  params?: ContractFilterParams,
  options?: { enabled?: boolean }
) => {
  const listQuery = useQuery({
    queryKey: landlordKeys.contractList(params),
    queryFn: () => landlordService.getContracts(params),
    enabled: options?.enabled ?? true,
  });

  return {
    pageInfo: listQuery.data,
    isLoading: listQuery.isLoading,
    isError: listQuery.isError,
    error: listQuery.error,
    refetch: listQuery.refetch,
  };
};

/**
 * Hook lấy chi tiết một hợp đồng thuê (dùng React Query cache)
 */
export const useContractDetail = (id?: string | number | null) => {
  const query = useQuery({
    queryKey: landlordKeys.contractDetail(id ? String(id) : ''),
    queryFn: () => landlordService.getContractById(id!),
    enabled: !!id,
  });

  return {
    contract: query.data,
    isLoading: query.isLoading,
    isError: query.isError,
    error: query.error,
    refetch: query.refetch,
  };
};

export const useContractHistory = (id?: string | number | null) => {
  const query = useQuery({
    queryKey: [...landlordKeys.contractDetail(id ? String(id) : ''), 'history'] as const,
    queryFn: () => landlordService.getContractHistory(id!),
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

export const useCreateContract = () => {
  const queryClient = useQueryClient();

  const mutation = useMutation({
    mutationFn: (dto: CreateContractDto) => landlordService.createContract(dto),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: landlordKeys.contracts() });
      queryClient.invalidateQueries({ queryKey: landlordKeys.rooms() });
      queryClient.invalidateQueries({ queryKey: landlordKeys.buildings() });
      queryClient.invalidateQueries({ queryKey: landlordKeys.tenants() });
      queryClient.invalidateQueries({ queryKey: landlordKeys.dashboard() });
      message.success('Tạo hợp đồng thuê phòng thành công!');
    },
    onError: (err: any) => {
      message.error(err?.response?.data?.message || err?.message || 'Không thể tạo hợp đồng');
    },
  });

  return {
    createContract: mutation.mutateAsync,
    isCreating: mutation.isPending,
  };
};

export const useAmendContract = () => {
  const queryClient = useQueryClient();

  const mutation = useMutation({
    mutationFn: ({ id, dto }: { id: string | number; dto: AmendContractDto }) =>
      landlordService.amendContract(id, dto),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: landlordKeys.contracts() });
      queryClient.invalidateQueries({ queryKey: landlordKeys.tenants() });
      queryClient.invalidateQueries({ queryKey: landlordKeys.dashboard() });
      message.success('Đã cập nhật phiên bản hợp đồng mới và gửi thông báo tới khách thuê!');
    },
    onError: (err: any) => {
      message.error(err?.response?.data?.message || err?.message || 'Không thể điều chỉnh hợp đồng');
    },
  });

  return {
    amendContract: mutation.mutateAsync,
    isAmending: mutation.isPending,
  };
};

export const useTerminationPreview = (id?: string | number | null, enabled = true) => {
  const query = useQuery({
    queryKey: [...landlordKeys.contractDetail(id ? String(id) : ''), 'termination-preview'] as const,
    queryFn: () => landlordService.getTerminationPreview(id!),
    enabled: Boolean(id) && enabled,
  });

  return {
    preview: query.data,
    isLoading: query.isLoading,
    isError: query.isError,
    error: query.error,
    refetch: query.refetch,
  };
};

export const useTerminateContract = () => {
  const queryClient = useQueryClient();

  const mutation = useMutation({
    mutationFn: ({ id, dto }: { id: string | number; dto: TerminateContractDto }) =>
      landlordService.terminateContract(id, dto),
    onSuccess: (invoice) => {
      queryClient.invalidateQueries({ queryKey: landlordKeys.contracts() });
      queryClient.invalidateQueries({ queryKey: landlordKeys.rooms() });
      queryClient.invalidateQueries({ queryKey: landlordKeys.buildings() });
      queryClient.invalidateQueries({ queryKey: landlordKeys.tenants() });
      queryClient.invalidateQueries({ queryKey: landlordKeys.bills() });
      queryClient.invalidateQueries({ queryKey: landlordKeys.dashboard() });
      if (invoice.status === 'PENDING_REFUND') {
        message.success(
          `Thanh lý thành công! Đã tạo hóa đơn hoàn cọc #${invoice.id} (${(invoice.refundAmount ?? 0).toLocaleString()} VNĐ).`
        );
      } else if (invoice.status === 'REFUND') {
        message.success('Thanh lý hợp đồng và hoàn trả tiền cọc thành công!');
      } else if (invoice.status === 'PARTIALLY_PAID' || invoice.status === 'UNPAID') {
        message.success(
          `Thanh lý thành công! Khách cần thanh toán thêm ${(invoice.remainingAmount ?? 0).toLocaleString()} VNĐ qua hóa đơn #${invoice.id}.`
        );
      } else {
        message.success('Thanh lý hợp đồng thành công!');
      }
    },
    onError: (err: any) => {
      message.error(err?.response?.data?.message || err?.message || 'Không thể thanh lý hợp đồng');
    },
  });

  return {
    terminateContract: mutation.mutateAsync,
    isTerminating: mutation.isPending,
  };
};
