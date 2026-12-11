import { useQuery } from '@tanstack/react-query';
import { reportService } from '@/shared/services/reportService';
import { reportKeys } from '../queryKeys';

export const useSearchReportTargetUsers = (keyword: string, enabled: boolean = true) => {
  const query = useQuery({
    queryKey: reportKeys.searchUsers(keyword),
    queryFn: () => reportService.searchTargetUsers(keyword, 0, 20),
    enabled,
  });

  return {
    pageInfo: query.data,
    isLoading: query.isLoading,
    isError: query.isError,
    error: query.error,
    refetch: query.refetch,
  };
};

export const usePublicUserProfile = (userId?: string | number) => {
  const query = useQuery({
    queryKey: reportKeys.publicUserProfile(userId || ''),
    queryFn: () => reportService.getPublicUserProfile(userId!),
    enabled: Boolean(userId),
  });

  return {
    profileData: query.data,
    isLoading: query.isLoading,
    isError: query.isError,
    error: query.error,
    refetch: query.refetch,
  };
};
