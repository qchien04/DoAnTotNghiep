import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { message } from 'antd';
import { adminService } from '@/shared/services/adminService';
import { adminKeys } from '../queryKeys';
import { AdminReportFilterParams, EnforceReportDto } from '@/shared/types/admin';

export const useReports = (params?: AdminReportFilterParams) => {
  const reportsQuery = useQuery({
    queryKey: adminKeys.reportList(params),
    queryFn: () => adminService.getDisputeReports(params),
  });

  return {
    pageInfo: reportsQuery.data,
    reports: reportsQuery.data?.items ?? [],
    isLoading: reportsQuery.isLoading,
    isError: reportsQuery.isError,
    error: reportsQuery.error,
    refetch: reportsQuery.refetch,
  };
};

export const useEnforceReportAction = () => {
  const queryClient = useQueryClient();

  const mutation = useMutation({
    mutationFn: ({ id, dto }: { id: number | string; dto: EnforceReportDto }) =>
      adminService.enforceReportAction(id, dto),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: adminKeys.reports() });
      queryClient.invalidateQueries({ queryKey: adminKeys.users() });
      message.success('Đã xử lý đơn báo xấu thành công!');
    },
    onError: (err: any) => {
      message.error(err?.response?.data?.message || err?.message || 'Không thể xử lý đơn báo xấu');
    },
  });

  return {
    enforceReportAction: mutation.mutateAsync,
    isEnforcing: mutation.isPending,
  };
};
