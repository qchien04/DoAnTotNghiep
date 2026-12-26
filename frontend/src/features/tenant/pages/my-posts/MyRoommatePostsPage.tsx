import React, { useState, useEffect } from 'react';
import { useSearchParams, Link } from 'react-router-dom';
import {
  useMyRoommatePosts,
  useCloseRoommatePost,
  useCompleteRoommatePost,
  useReopenRoommatePost,
  useRenewRoommatePost,
  useLeaveRoommatePost,
  useApplications,
  useApproveApplication,
  useRejectApplication,
  useKickMember,
} from '@/shared/hooks';
import { useAuthStore } from '@/stores/useAuthStore';
import { Table, StatusBadge, Button, Input } from '@/shared/components';
import { Select, Modal, Popconfirm, Tooltip } from 'antd';
import {
  Plus,
  Search,
  Users,
  CheckCircle2,
  XCircle,
  RotateCcw,
  MessageSquare,
  LogOut,
} from 'lucide-react';
import { RoommatePost, RoommatePostStatus, RoommateApplication } from '@/shared/types/tenant';
import { formatCurrency } from '@/shared/utils';
import { useFloatingChatStore } from '@/stores/useFloatingChatStore';
import { ApplicantDrawer } from './components/ApplicantDrawer';
import { ReviewApplicantModal } from './components/ReviewApplicantModal';
import { RejectApplicantModal } from './components/RejectApplicantModal';
import { CreatePostModal } from './components/CreatePostModal';
import { confirmApplicantApproval } from './utils/roommateApprovalConfirm';

const getExpiryMeta = (expiresAt?: string) => {
  if (!expiresAt) {
    return { label: '—', toneClass: 'text-stay-text-muted' };
  }
  const expiryTime = new Date(expiresAt).getTime();
  if (Number.isNaN(expiryTime)) {
    return { label: '—', toneClass: 'text-stay-text-muted' };
  }
  const diffMs = expiryTime - Date.now();
  if (diffMs <= 0) {
    return { label: 'Đã hết hạn', toneClass: 'text-rose-600 dark:text-rose-400 font-medium' };
  }
  const diffHours = Math.floor(diffMs / (1000 * 60 * 60));
  const diffDays = Math.ceil(diffHours / 24);
  if (diffDays <= 5) {
    return {
      label: diffHours < 24 ? `Còn ${Math.max(1, diffHours)} giờ` : `Còn ${diffDays} ngày`,
      toneClass: 'text-amber-600 dark:text-amber-400 font-medium',
    };
  }
  return { label: `Còn ${diffDays} ngày`, toneClass: 'text-stay-text-secondary' };
};

export const MyRoommatePostsPage: React.FC = () => {
  const { user } = useAuthStore();
  const [searchParams, setSearchParams] = useSearchParams();

  const [page, setPage] = useState(0);
  const [size, setSize] = useState(10);
  const [statusFilter, setStatusFilter] = useState<RoommatePostStatus | 'ALL'>('ALL');
  const [hasRoomFilter, setHasRoomFilter] = useState<'ALL' | 'HAS_ROOM' | 'NO_ROOM'>('ALL');
  const [searchKeyword, setSearchKeyword] = useState('');

  const { pageInfo, isLoading, refetch } = useMyRoommatePosts({
    page,
    size,
    keyword: searchKeyword || undefined,
    status: statusFilter === 'ALL' ? undefined : statusFilter,
    hasRoom: hasRoomFilter === 'ALL' ? undefined : hasRoomFilter === 'HAS_ROOM',
  });

  const { closePost } = useCloseRoommatePost();
  const { completePost } = useCompleteRoommatePost();
  const { reopenPost } = useReopenRoommatePost();
  const { renewPost, isRenewing } = useRenewRoommatePost();
  const { leavePost } = useLeaveRoommatePost();

  const [createModalOpen, setCreateModalOpen] = useState(false);

  useEffect(() => {
    if (searchParams.get('create') === 'true') {
      setCreateModalOpen(true);
      searchParams.delete('create');
      setSearchParams(searchParams, { replace: true });
    }
  }, [searchParams, setSearchParams]);

  const [selectedPost, setSelectedPost] = useState<RoommatePost | null>(null);
  const [drawerOpen, setDrawerOpen] = useState(false);

  const {
    applications,
    refetch: refetchApps,
    isLoading: isAppsLoading,
  } = useApplications(selectedPost?.id ? String(selectedPost.id) : '');

  const { approveApplication } = useApproveApplication();
  const { rejectApplication } = useRejectApplication();
  const { kickMember } = useKickMember();

  const [reviewModalOpen, setReviewModalOpen] = useState(false);
  const [selectedApplicant, setSelectedApplicant] = useState<RoommateApplication | null>(null);

  const [rejectModalOpen, setRejectModalOpen] = useState(false);
  const [rejectReason, setRejectReason] = useState('Thói quen sinh hoạt chưa phù hợp với nhóm');

  const openFloatingChat = useFloatingChatStore((s) => s.openChat);

  const handleOpenChat = (post: RoommatePost) => {
    openFloatingChat(post.id, post.title);
  };

  const handleOpenApplications = (post: RoommatePost) => {
    setSelectedPost(post);
    setDrawerOpen(true);
  };

  const handleOpenReview = (app: RoommateApplication) => {
    setSelectedApplicant(app);
    setReviewModalOpen(true);
  };

  const handleApprove = () => {
    if (!selectedApplicant) return;
    confirmApplicantApproval(selectedPost, selectedApplicant, async () => {
      try {
        await approveApplication(selectedApplicant.id);
        setReviewModalOpen(false);
        refetchApps?.();
        refetch?.();
      } catch {
        // Handled in mutation hook
      }
    });
  };

  const handleReject = async () => {
    if (!selectedApplicant) return;
    try {
      await rejectApplication({ applicationId: selectedApplicant.id, reason: rejectReason });
      setRejectModalOpen(false);
      setReviewModalOpen(false);
      refetchApps?.();
    } catch {
      // Handled in mutation hook
    }
  };

  const handleKickMember = async (app: RoommateApplication) => {
    if (!selectedPost) return;
    try {
      await kickMember({ postId: selectedPost.id, applicationId: app.id });
      refetchApps?.();
      refetch?.();
    } catch {
      // Handled in mutation hook
    }
  };

  const handleCompletePost = async (id: string) => {
    Modal.confirm({
      title: 'Xác nhận hoàn thành bài đăng ở ghép?',
      content: 'Bài đăng sẽ chuyển sang trạng thái Hoàn thành và ngừng nhận đơn ứng tuyển mới.',
      okText: 'Hoàn thành',
      cancelText: 'Hủy',
      onOk: async () => {
        try {
          await completePost(id);
          if (selectedPost && String(selectedPost.id) === String(id)) {
            setSelectedPost({ ...selectedPost, status: 'COMPLETED' });
          }
          refetch?.();
        } catch {
          // Handled in mutation hook
        }
      },
    });
  };

  const handleClosePost = async (id: string) => {
    Modal.confirm({
      title: 'Xác nhận đóng bài đăng tìm bạn?',
      content: 'Bài đăng sẽ ngừng hiển thị công khai và không nhận thêm đơn mới.',
      okText: 'Đóng bài',
      okType: 'danger',
      cancelText: 'Hủy',
      onOk: async () => {
        try {
          await closePost(id);
          if (selectedPost && String(selectedPost.id) === String(id)) {
            setSelectedPost({ ...selectedPost, status: 'CLOSED' });
          }
          refetch?.();
        } catch {
          // Handled in mutation hook
        }
      },
    });
  };

  const handleReopenPost = async (id: string) => {
    Modal.confirm({
      title: 'Mở lại bài đăng tìm bạn?',
      content: 'Bài đăng sẽ hiển thị công khai trở lại và tiếp tục nhận đơn ứng tuyển.',
      okText: 'Mở lại bài đăng',
      cancelText: 'Hủy',
      onOk: async () => {
        try {
          await reopenPost(id);
          if (selectedPost && String(selectedPost.id) === String(id)) {
            setSelectedPost({ ...selectedPost, status: 'OPEN' });
          }
          refetch?.();
        } catch {
          // Handled in mutation hook
        }
      },
    });
  };

  const handleLeaveGroup = (r: RoommatePost) => {
    Modal.confirm({
      title: 'Rời khỏi nhóm ở ghép?',
      content: `Xác nhận rút tên khỏi nhóm ở ghép "${r.title}"?`,
      okText: 'Rời nhóm',
      okType: 'danger',
      cancelText: 'Hủy',
      onOk: async () => {
        try {
          await leavePost(r.id);
          refetch?.();
        } catch {
          // Handled in mutation hook
        }
      },
    });
  };

  const columns = [
    {
      title: 'STT',
      key: 'stt',
      width: 60,
      render: (_: any, __: any, index: number) => (
        <span className="text-[14px] text-stay-text-secondary font-medium">
          {index + 1}
        </span>
      ),
    },
    {
      title: 'Bài đăng',
      key: 'title',
      render: (_: any, r: RoommatePost) => {
        const isAuthor = Boolean(user?.id && r.author?.id && String(r.author.id) === String(user.id));
        const isHasRoom = r.postType === 'HAS_ROOM' || Boolean(r.room);
        const locationText = r.areaName || r.district || r.room?.addressDetail || 'Chưa rõ khu vực';

        return (
          <div className="space-y-0.5 max-w-[360px]">
            <Link
              to={`/roommates/${r.id}`}
              target="_blank"
              className="text-[14px] font-medium text-stay-text hover:text-stay-primary transition-colors line-clamp-1 block"
            >
              {r.title}
            </Link>
            <p className="text-xs text-stay-text-secondary truncate m-0">
              {isHasRoom ? 'Đã có phòng' : 'Tìm cùng thuê'} · {locationText} ·{' '}
              <span className={isAuthor ? 'text-stay-text font-medium' : ''}>
                {isAuthor ? 'Trưởng nhóm' : 'Thành viên'}
              </span>
            </p>
          </div>
        );
      },
    },
    {
      title: 'Giá share',
      dataIndex: 'sharePrice',
      key: 'sharePrice',
      width: 135,
      align: 'right' as const,
      render: (price: number) => (
        <span className="text-[14px] font-semibold text-stay-text tabular-nums">
          {formatCurrency(price)}
        </span>
      ),
    },
    {
      title: 'Nhóm & Đơn',
      key: 'progress',
      width: 155,
      render: (_: any, r: RoommatePost) => {
        const isAuthor = Boolean(user?.id && r.author?.id && String(r.author.id) === String(user.id));
        const pendingCount = r.pendingApplicantsCount ?? 0;

        return (
          <div className="space-y-0.5">
            <span className="text-[14px] text-stay-text tabular-nums block">
              {r.currentRoommates} / {r.neededRoommates + 1} người
            </span>
            <button
              type="button"
              onClick={() => handleOpenApplications(r)}
              className={`text-xs transition-colors cursor-pointer bg-transparent border-0 p-0 text-left ${isAuthor && pendingCount > 0
                  ? 'text-stay-primary font-medium hover:underline'
                  : 'text-stay-text-secondary hover:text-stay-primary'
                }`}
            >
              {isAuthor
                ? pendingCount > 0
                  ? `${pendingCount} đơn chờ duyệt`
                  : 'Quản lý nhóm'
                : 'Xem thành viên'}
            </button>
          </div>
        );
      },
    },
    {
      title: 'Thời hạn',
      key: 'expiry',
      width: 150,
      render: (_: any, r: RoommatePost) => {
        const isAuthor = Boolean(user?.id && r.author?.id && String(r.author.id) === String(user.id));
        const meta = getExpiryMeta(r.expiresAt);

        return (
          <div className="space-y-0.5">
            <span className={`text-[13px] block ${meta.toneClass}`}>{meta.label}</span>
            {isAuthor && r.expiresAt && (
              <Popconfirm
                title="Gia hạn tin đăng"
                description="Đặt lại thời hạn hiển thị tối đa 30 ngày kể từ hôm nay?"
                okText="Gia hạn"
                cancelText="Hủy"
                okButtonProps={{ loading: isRenewing, className: 'bg-stay-primary! text-white!' }}
                onConfirm={() => renewPost(r.id)}
              >
                <button
                  type="button"
                  className="text-xs text-stay-primary hover:underline bg-transparent border-0 p-0 cursor-pointer"
                >
                  + Gia hạn
                </button>
              </Popconfirm>
            )}
          </div>
        );
      },
    },
    {
      title: 'Trạng thái',
      dataIndex: 'status',
      key: 'status',
      width: 130,
      render: (st: RoommatePostStatus) => <StatusBadge status={st} />,
    },
    {
      title: 'Thao tác',
      key: 'action',
      width: 120,
      fixed: 'right' as const,
      render: (_: any, r: RoommatePost) => {
        const isAuthor = Boolean(user?.id && r.author?.id && String(r.author.id) === String(user.id));
        const isOpen = r.status === 'OPEN';

        return (
          <div className="flex items-center justify-start gap-1.5">
            <Tooltip title="Trò chuyện nhóm">
              <button
                type="button"
                className="stay-action-btn"
                onClick={() => handleOpenChat(r)}
              >
                <MessageSquare className="w-4 h-4" />
              </button>
            </Tooltip>

            <Tooltip title={isAuthor ? 'Đơn ứng tuyển & Thành viên' : 'Thành viên nhóm'}>
              <button
                type="button"
                className="stay-action-btn"
                onClick={() => handleOpenApplications(r)}
              >
                <Users className="w-4 h-4" />
              </button>
            </Tooltip>

            {isAuthor ? (
              isOpen ? (
                <>
                  <Tooltip title="Hoàn thành bài đăng">
                    <button
                      type="button"
                      className="stay-action-btn text-emerald-600 hover:bg-emerald-50"
                      onClick={() => handleCompletePost(String(r.id))}
                    >
                      <CheckCircle2 className="w-4 h-4" />
                    </button>
                  </Tooltip>
                  <Tooltip title="Đóng bài đăng">
                    <button
                      type="button"
                      className="stay-action-btn text-rose-600 hover:bg-rose-50"
                      onClick={() => handleClosePost(String(r.id))}
                    >
                      <XCircle className="w-4 h-4" />
                    </button>
                  </Tooltip>
                </>
              ) : (
                <Tooltip title="Mở lại bài đăng">
                  <button
                    type="button"
                    className="stay-action-btn text-stay-primary hover:bg-stay-primary-subtle"
                    onClick={() => handleReopenPost(String(r.id))}
                  >
                    <RotateCcw className="w-4 h-4" />
                  </button>
                </Tooltip>
              )
            ) : (
              <Tooltip title="Rời khỏi nhóm">
                <button
                  type="button"
                  className="stay-action-btn text-rose-600 hover:bg-rose-50"
                  onClick={() => handleLeaveGroup(r)}
                >
                  <LogOut className="w-4 h-4" />
                </button>
              </Tooltip>
            )}
          </div>
        );
      },
    },
  ];

  return (
    <div className="flex-1 flex flex-col min-h-0 space-y-3.5">
      {/* Filter Bar */}
      <div className="bg-stay-card-bg p-4 rounded-xl border border-[#D7D7DB] dark:border-slate-700 shadow-none flex flex-wrap items-center gap-3">
        <Input
          placeholder="Tìm theo tiêu đề, khu vực..."
          prefix={<Search className="w-4 h-4 text-[#8C8C8C]" />}
          value={searchKeyword}
          onChange={(e) => {
            setSearchKeyword(e.target.value);
            setPage(0);
          }}
          allowClear
          className="w-full sm:w-[300px] h-[40px] rounded-[8px]"
        />

        <Select
          value={statusFilter}
          onChange={(val) => {
            setStatusFilter(val as RoommatePostStatus | 'ALL');
            setPage(0);
          }}
          className="w-full sm:w-[180px] h-[40px] rounded-[8px]"
          options={[
            { value: 'ALL', label: 'Tất cả trạng thái' },
            { value: 'OPEN', label: 'Đang tìm bạn' },
            { value: 'COMPLETED', label: 'Hoàn thành' },
            { value: 'CLOSED', label: 'Đã đóng bài' },
          ]}
        />

        <Select
          value={hasRoomFilter}
          onChange={(val) => {
            setHasRoomFilter(val as 'ALL' | 'HAS_ROOM' | 'NO_ROOM');
            setPage(0);
          }}
          className="w-full sm:w-[180px] h-[40px] rounded-[8px]"
          options={[
            { value: 'ALL', label: 'Tất cả loại tin' },
            { value: 'HAS_ROOM', label: 'Đã có phòng' },
            { value: 'NO_ROOM', label: 'Tìm cùng thuê' },
          ]}
        />

        <Button
          icon={<RotateCcw className="w-4 h-4 text-stay-text-secondary" />}
          onClick={() => {
            setSearchKeyword('');
            setStatusFilter('ALL');
            setHasRoomFilter('ALL');
            setPage(0);
          }}
          className="h-[40px] rounded-[8px] border-[#D7D7DB] dark:border-stay-border text-stay-text hover:text-stay-primary font-medium"
        >
          Đặt lại
        </Button>

        <Button
          type="primary"
          icon={<Plus className="w-4 h-4" />}
          onClick={() => setCreateModalOpen(true)}
          className="ml-auto bg-stay-primary hover:bg-stay-primary-hover h-[40px] px-4 font-medium"
        >
          Đăng tin tìm bạn
        </Button>
      </div>

      {/* Posts Table */}
      <Table<RoommatePost>
        columns={columns}
        dataSource={pageInfo?.items ?? []}
        rowKey="id"
        loading={isLoading}
        scroll={{ x: 'max-content' }}
        className="overflow-x-auto"
        pagination={{
          current: (pageInfo?.page ?? 0) + 1,
          pageSize: pageInfo?.size ?? 10,
          total: pageInfo?.totalElements ?? 0,
          showSizeChanger: true,
          pageSizeOptions: ['10', '20', '50'],
          showTotal: (total) => `Tổng ${total} bài đăng`,
          onChange: (p, s) => {
            setPage(p - 1);
            setSize(s);
          },
        }}
      />

      {/* Drawer xem đơn ứng tuyển */}
      <ApplicantDrawer
        open={drawerOpen}
        onClose={() => setDrawerOpen(false)}
        post={selectedPost}
        applications={applications}
        isLoading={isAppsLoading}
        onOpenReview={handleOpenReview}
        onKickMember={handleKickMember}
        onCompletePost={() => selectedPost && handleCompletePost(String(selectedPost.id))}
        onClosePost={() => selectedPost && handleClosePost(String(selectedPost.id))}
        onReopenPost={() => selectedPost && handleReopenPost(String(selectedPost.id))}
        onOpenChat={(p) => handleOpenChat(p)}
      />

      {/* Modal đăng tin */}
      <CreatePostModal
        open={createModalOpen}
        onCancel={() => setCreateModalOpen(false)}
        onSuccess={() => {
          setCreateModalOpen(false);
          refetch?.();
        }}
      />

      {/* Modals duyệt & từ chối đơn */}
      <ReviewApplicantModal
        open={reviewModalOpen}
        onCancel={() => setReviewModalOpen(false)}
        applicant={selectedApplicant}
        post={selectedPost}
        onApprove={handleApprove}
        onOpenReject={() => setRejectModalOpen(true)}
      />

      <RejectApplicantModal
        open={rejectModalOpen}
        onCancel={() => setRejectModalOpen(false)}
        reason={rejectReason}
        onReasonChange={setRejectReason}
        onConfirm={handleReject}
      />
    </div>
  );
};
