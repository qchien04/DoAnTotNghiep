import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { message } from 'antd';
import { tenantService } from '@/shared/services/tenantService';
import { tenantKeys } from '../queryKeys';
import { TenantInvoiceFilterParams } from '@/shared/types/tenant';

export const useTenantInvoices = (params?: TenantInvoiceFilterParams) => {
  const query = useQuery({
    queryKey: tenantKeys.invoiceList(params),
    queryFn: () => tenantService.getMyInvoices(params),
  });

  return {
    pageInfo: query.data,
    isLoading: query.isLoading,
    isError: query.isError,
    error: query.error,
    refetch: query.refetch,
  };
};

export const useConfirmInvoiceTransferred = () => {
  const queryClient = useQueryClient();

  const confirmTransferredMutation = useMutation({
    mutationFn: (invoiceId: string | number) => tenantService.confirmInvoiceTransferred(invoiceId),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: tenantKeys.invoices() });
      message.success('Hệ thống đã ghi nhận thông báo chuyển khoản! Đang chờ chủ trọ xác nhận.');
    },
    onError: (err: any) => {
      message.error(err?.response?.data?.message || err?.message || 'Không thể xác nhận thanh toán');
    },
  });

  return {
    confirmTransferred: confirmTransferredMutation.mutateAsync,
    isConfirming: confirmTransferredMutation.isPending,
  };
};
