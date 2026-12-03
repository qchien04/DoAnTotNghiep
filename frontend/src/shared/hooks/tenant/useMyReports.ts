import { useQuery } from '@tanstack/react-query';
import { reportService, MyReportFilterParams } from '@/shared/services/reportService';
import { tenantKeys } from '../queryKeys';

export const useMyReports = (params?: MyReportFilterParams) => {
  const query = useQuery({
    queryKey: tenantKeys.myReportList(params),
    queryFn: () => reportService.getMyReports(params),
  });

  return {
    pageInfo: query.data,
    reports: query.data?.items ?? [],
    isLoading: query.isLoading,
    isError: query.isError,
    error: query.error,
    refetch: query.refetch,
  };
};
