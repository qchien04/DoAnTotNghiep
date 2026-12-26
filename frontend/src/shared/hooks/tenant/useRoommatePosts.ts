import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { message } from 'antd';
import { tenantService } from '@/shared/services/tenantService';
import { tenantKeys } from '../queryKeys';
import {
  CreateRoommatePostDto,
  UpdateRoommatePostDto,
  PostSearchParams,
  TenantMyRoommatePostFilterParams,
} from '@/shared/types/tenant';

export const useRoommatePosts = (searchParams?: PostSearchParams) => {
  const searchQuery = useQuery({
    queryKey: tenantKeys.postSearch(searchParams),
    queryFn: () => tenantService.searchPosts(searchParams),
  });

  return {
    pageInfo: searchQuery.data,
    isLoading: searchQuery.isLoading,
    isError: searchQuery.isError,
    error: searchQuery.error,
    refetch: searchQuery.refetch,
  };
};

export const useMyRoommatePosts = (
  params?: TenantMyRoommatePostFilterParams,
  enabled: boolean = true
) => {
  const myPostsQuery = useQuery({
    queryKey: tenantKeys.myPostList(params),
    queryFn: () => tenantService.getMyPosts(params),
    enabled,
  });

  return {
    pageInfo: myPostsQuery.data,
    isLoading: myPostsQuery.isLoading,
    isError: myPostsQuery.isError,
    error: myPostsQuery.error,
    refetch: myPostsQuery.refetch,
  };
};

export const useRoommatePostDetail = (id?: string | number | null) => {
  const query = useQuery({
    queryKey: tenantKeys.postDetail(id ? String(id) : ''),
    queryFn: () => (id ? tenantService.getPostById(id) : Promise.reject('No id')),
    enabled: Boolean(id),
  });

  return {
    post: query.data,
    isLoading: query.isLoading,
    isError: query.isError,
    error: query.error,
    refetch: query.refetch,
  };
};

export const useCreatePost = () => {
  const queryClient = useQueryClient();

  const mutation = useMutation({
    mutationFn: (dto: CreateRoommatePostDto) => tenantService.createPost(dto),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: tenantKeys.posts() });
      queryClient.invalidateQueries({ queryKey: tenantKeys.myPosts() });
      message.success('Đăng tin tìm bạn ở ghép thành công!');
    },
    onError: (err: any) => {
      message.error(err?.response?.data?.message || err?.message || 'Không thể tạo bài đăng tìm bạn');
    },
  });

  return {
    createPost: mutation.mutateAsync,
    isCreating: mutation.isPending,
  };
};


export const useUpdateRoommatePost = () => {
  const queryClient = useQueryClient();

  const mutation = useMutation({
    mutationFn: ({ id, dto }: { id: string | number; dto: UpdateRoommatePostDto }) =>
      tenantService.updatePost(id, dto),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: tenantKeys.posts() });
      queryClient.invalidateQueries({ queryKey: tenantKeys.myPosts() });
      message.success('Cập nhật bài đăng thành công!');
    },
    onError: (err: any) => {
      message.error(err?.response?.data?.message || err?.message || 'Không thể cập nhật bài đăng');
    },
  });

  return {
    updatePost: mutation.mutateAsync,
    isUpdating: mutation.isPending,
  };
};

export const useCloseRoommatePost = () => {
  const queryClient = useQueryClient();

  const mutation = useMutation({
    mutationFn: (id: string | number) => tenantService.closePost(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: tenantKeys.posts() });
      queryClient.invalidateQueries({ queryKey: tenantKeys.myPosts() });
      message.success('Đã đóng bài đăng tìm bạn ở ghép!');
    },
    onError: (err: any) => {
      message.error(err?.response?.data?.message || err?.message || 'Không thể đóng bài đăng');
    },
  });

  return {
    closePost: mutation.mutateAsync,
    isClosing: mutation.isPending,
  };
};

export const useReopenRoommatePost = () => {
  const queryClient = useQueryClient();

  const mutation = useMutation({
    mutationFn: (id: string | number) => tenantService.reopenPost(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: tenantKeys.posts() });
      queryClient.invalidateQueries({ queryKey: tenantKeys.myPosts() });
      message.success('Đã mở lại bài đăng tìm bạn ở ghép thành công!');
    },
    onError: (err: any) => {
      message.error(err?.response?.data?.message || err?.message || 'Không thể mở lại bài đăng');
    },
  });

  return {
    reopenPost: mutation.mutateAsync,
    isReopening: mutation.isPending,
  };
};

export const useCompleteRoommatePost = () => {
  const queryClient = useQueryClient();

  const mutation = useMutation({
    mutationFn: (id: string | number) => tenantService.completePost(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: tenantKeys.posts() });
      queryClient.invalidateQueries({ queryKey: tenantKeys.myPosts() });
      message.success('Đã hoàn tất tìm bạn ở ghép!');
    },
    onError: (err: any) => {
      message.error(err?.response?.data?.message || err?.message || 'Không thể hoàn tất / chốt bài đăng');
    },
  });

  return {
    completePost: mutation.mutateAsync,
    isCompleting: mutation.isPending,
  };
};

export const useRenewRoommatePost = () => {
  const queryClient = useQueryClient();

  const mutation = useMutation({
    mutationFn: (id: string | number) => tenantService.renewPost(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: tenantKeys.posts() });
      queryClient.invalidateQueries({ queryKey: tenantKeys.myPosts() });
      message.success('Đã gia hạn tin đăng (tối đa 30 ngày kể từ hôm nay)!');
    },
    onError: (err: any) => {
      message.error(err?.response?.data?.message || err?.message || 'Không thể gia hạn tin đăng');
    },
  });

  return {
    renewPost: mutation.mutateAsync,
    isRenewing: mutation.isPending,
  };
};

export const useLeaveRoommatePost = () => {
  const queryClient = useQueryClient();

  const mutation = useMutation({
    mutationFn: (id: string | number) => tenantService.leavePost(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: tenantKeys.posts() });
      queryClient.invalidateQueries({ queryKey: tenantKeys.myPosts() });
      message.success('Đã rời khỏi nhóm ở ghép thành công!');
    },
    onError: (err: any) => {
      message.error(err?.response?.data?.message || err?.message || 'Không thể rời khỏi nhóm');
    },
  });

  return {
    leavePost: mutation.mutateAsync,
    isLeaving: mutation.isPending,
  };
};
