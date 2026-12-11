import { useMutation, useQueryClient } from '@tanstack/react-query';
import { message } from 'antd';
import { reportService, CreateReportPayload } from '@/shared/services/reportService';
import { adminKeys, tenantKeys } from '../queryKeys';

export const useCreateReport = () => {
  const queryClient = useQueryClient();

  const mutation = useMutation({
    mutationFn: (payload: CreateReportPayload) => reportService.createReport(payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: tenantKeys.myReports() });
      queryClient.invalidateQueries({ queryKey: adminKeys.reports() });
      message.success('Đã gửi tố cáo tới Quản trị viên!');
    },
    onError: (err: any) => {
      message.error(err?.response?.data?.message || err?.message || 'Không thể gửi tố cáo, vui lòng thử lại.');
    },
  });

  return {
    createReport: mutation.mutateAsync,
    isSubmitting: mutation.isPending,
  };
};
