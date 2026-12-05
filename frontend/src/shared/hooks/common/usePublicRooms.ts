import { useQuery } from '@tanstack/react-query';
import { publicRoomService, PublicRoomSearchRequest } from '@/features/room/services/publicRoomService';
import { publicRoomKeys } from '../queryKeys';

export const usePublicRooms = (params: PublicRoomSearchRequest, enabled: boolean = true) => {
  const query = useQuery({
    queryKey: publicRoomKeys.search(params),
    queryFn: () => publicRoomService.searchRooms(params),
    enabled,
  });

  return {
    pageInfo: query.data,
    isLoading: query.isLoading,
    isFetching: query.isFetching,
    refetch: query.refetch,
  };
};
