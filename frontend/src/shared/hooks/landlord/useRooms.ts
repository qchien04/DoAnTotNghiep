import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { message } from 'antd';
import { landlordService } from '@/shared/services/landlordService';
import { landlordKeys, publicRoomKeys } from '../queryKeys';
import { CreateRoomDto, UpdateRoomDto, RoomFilterParams } from '@/shared/types/landlord';

export const useRooms = (params?: RoomFilterParams) => {
  const listQuery = useQuery({
    queryKey: landlordKeys.roomList(params),
    queryFn: () => landlordService.getRooms(params),
  });

  return {
    pageInfo: listQuery.data,
    isLoading: listQuery.isLoading,
    isError: listQuery.isError,
    error: listQuery.error,
    refetch: listQuery.refetch,
  };
};

export const useRoomDetail = (id?: string | number | null) => {
  const query = useQuery({
    queryKey: landlordKeys.roomDetail(id ? String(id) : ''),
    queryFn: () => landlordService.getRoomById(id!),
    enabled: !!id,
  });

  return {
    room: query.data,
    isLoading: query.isLoading,
    isError: query.isError,
    error: query.error,
    refetch: query.refetch,
  };
};

export const useCreateRoom = () => {
  const queryClient = useQueryClient();

  const mutation = useMutation({
    mutationFn: (dto: CreateRoomDto) => landlordService.createRoom(dto),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: landlordKeys.rooms() });
      queryClient.invalidateQueries({ queryKey: landlordKeys.buildings() });
      queryClient.invalidateQueries({ queryKey: landlordKeys.dashboard() });
      message.success('Thêm phòng trọ thành công!');
    },
    onError: (err: any) => {
      if ((err as { response?: { data?: { code?: string } } })?.response?.data?.code === 'ROOM_008') {
        queryClient.invalidateQueries({ queryKey: landlordKeys.rooms() });
        queryClient.invalidateQueries({ queryKey: landlordKeys.buildings() });
        queryClient.invalidateQueries({ queryKey: landlordKeys.dashboard() });
      }
      message.error(err?.response?.data?.message || err?.message || 'Không thể tạo phòng trọ');
    },
  });

  return {
    createRoom: mutation.mutateAsync,
    isCreating: mutation.isPending,
  };
};

export const useUpdateRoom = () => {
  const queryClient = useQueryClient();

  const mutation = useMutation({
    mutationFn: ({ id, dto }: { id: string | number; dto: UpdateRoomDto }) =>
      landlordService.updateRoom(id, dto),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: landlordKeys.rooms() });
      queryClient.invalidateQueries({ queryKey: landlordKeys.dashboard() });
      message.success('Cập nhật phòng trọ thành công!');
    },
    onError: (err: any) => {
      if ((err as { response?: { data?: { code?: string } } })?.response?.data?.code === 'ROOM_008') {
        queryClient.invalidateQueries({ queryKey: landlordKeys.rooms() });
        queryClient.invalidateQueries({ queryKey: landlordKeys.dashboard() });
      }
      message.error(err?.response?.data?.message || err?.message || 'Không thể cập nhật phòng trọ');
    },
  });

  return {
    updateRoom: mutation.mutateAsync,
    isUpdating: mutation.isPending,
  };
};

export const useDeleteRoom = () => {
  const queryClient = useQueryClient();

  const mutation = useMutation({
    mutationFn: (id: string | number) => landlordService.deleteRoom(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: landlordKeys.rooms() });
      queryClient.invalidateQueries({ queryKey: landlordKeys.buildings() });
      queryClient.invalidateQueries({ queryKey: landlordKeys.dashboard() });
      message.success('Xóa phòng trọ thành công!');
    },
    onError: (err: any) => {
      message.error(err?.response?.data?.message || err?.message || 'Không thể xóa phòng trọ');
    },
  });

  return {
    deleteRoom: mutation.mutateAsync,
    isDeleting: mutation.isPending,
  };
};

export const usePostRoom = () => {
  const queryClient = useQueryClient();

  const mutation = useMutation({
    mutationFn: (id: string | number) => landlordService.postRoom(id),
    onSuccess: (data) => {
      queryClient.invalidateQueries({ queryKey: landlordKeys.rooms() });
      queryClient.invalidateQueries({ queryKey: publicRoomKeys.all });
      if (data?.moderationStatus === 'PENDING_REVIEW') {
        message.warning('Phòng có dấu hiệu rủi ro, đã chuyển sang trạng thái chờ Admin duyệt.');
      } else {
        message.success('Đăng phòng thành công!');
      }
    },
    onError: (err: any) => {
      message.error(err?.response?.data?.message || err?.message || 'Không thể đăng phòng');
    },
  });

  return {
    postRoom: mutation.mutateAsync,
    isPosting: mutation.isPending,
  };
};
