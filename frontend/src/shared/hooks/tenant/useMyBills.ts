import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { message } from 'antd';
import { tenantService } from '@/shared/services/tenantService';
import { tenantKeys } from '../queryKeys';
import { TenantInvoiceFilterParams } from '@/shared/types/tenant';

export const useMyBills = (params?: TenantInvoiceFilterParams) => {
  const billsQuery = useQuery({
    queryKey: tenantKeys.billList(params),
    queryFn: () => tenantService.getMyBills(params),
  });

  return {
    pageInfo: billsQuery.data,
    isLoading: billsQuery.isLoading,
    isError: billsQuery.isError,
    error: billsQuery.error,
    refetch: billsQuery.refetch,
  };
};

export const useConfirmPaymentTransferred = () => {
  const queryClient = useQueryClient();

  const confirmTransferredMutation = useMutation({
    mutationFn: (billId: string | number) => tenantService.confirmPaymentTransferred(billId),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: tenantKeys.myBills() });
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
