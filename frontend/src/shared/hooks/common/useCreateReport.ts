import { useMutation, useQueryClient } from '@tanstack/react-query';
import { message } from 'antd';
import { reportService, CreateReportPayload } from '@/shared/services/reportService';
import { tenantKeys } from '../queryKeys';

export const useCreateReport = () => {
  const queryClient = useQueryClient();

  const mutation = useMutation({
    mutationFn: (payload: CreateReportPayload) => reportService.createReport(payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: tenantKeys.myReports() });
      message.success('Đã gửi báo xấu tới quản trị viên.');
    },
    onError: (err: any) => {
      message.error(err?.response?.data?.message || err?.message || 'Không thể gửi báo xấu, vui lòng thử lại.');
    },
  });

  return {
    createReport: mutation.mutateAsync,
    isSubmitting: mutation.isPending,
  };
};
