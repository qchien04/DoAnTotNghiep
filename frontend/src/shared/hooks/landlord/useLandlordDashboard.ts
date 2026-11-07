import { useQuery } from '@tanstack/react-query';
import { landlordService } from '@/shared/services/landlordService';
import { landlordKeys } from '../queryKeys';

export const useLandlordDashboard = () => {
  const query = useQuery({
    queryKey: landlordKeys.dashboard(),
    queryFn: () => landlordService.getDashboardData(),
  });

  return {
    dashboard: query.data,
    isLoading: query.isLoading,
    isError: query.isError,
    error: query.error,
    refetch: query.refetch,
  };
};
