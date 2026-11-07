import React, { useState, useEffect } from 'react';
import { useSearchParams, Link } from 'react-router-dom';
import {
  useMyRoommatePosts,
  useCloseRoommatePost,
  useReopenRoommatePost,
  useLeaveRoommatePost,
  useApplications,
  useApproveApplication,
  useRejectApplication,
  useKickMember,
} from '@/shared/hooks';
import { useAuthStore } from '@/stores/useAuthStore';
import { Table, StatusBadge } from '@/shared/components';
import {
  Button,
  Input,
  Select,
  Modal,
  Tooltip,
} from 'antd';
import {
  Plus,
  Search,
  Users,
  MapPin,
  ExternalLink,
  XCircle,
  RotateCcw,
  MessageSquare,
  LogOut,
} from 'lucide-react';
import { RoommatePost, RoommatePostStatus, RoommateApplication } from '@/shared/types/tenant';
import { formatCurrency } from '@/shared/utils';
import { PostExpiryBadge } from '@/features/tenant/components/PostExpiryBadge';
import { RoommateGroupChatDrawer } from '@/features/tenant/components/RoommateGroupChatDrawer';
import { ApplicantDrawer } from './components/ApplicantDrawer';
import { ReviewApplicantModal } from './components/ReviewApplicantModal';
import { RejectApplicantModal } from './components/RejectApplicantModal';
import { CreatePostModal } from './components/CreatePostModal';

export const MyRoommatePostsPage: React.FC = () => {
  const { user } = useAuthStore();
  const [searchParams, setSearchParams] = useSearchParams();
  // Pagination & Filters
  const [page, setPage] = useState(0);
  const [size, setSize] = useState(10);
  const [activeTab, setActiveTab] = useState<RoommatePostStatus | 'ALL'>('ALL');
  const [hasRoomFilter, setHasRoomFilter] = useState<'ALL' | 'HAS_ROOM' | 'NO_ROOM'>('ALL');
  const [searchKeyword, setSearchKeyword] = useState('');

  const { pageInfo, isLoading, refetch } = useMyRoommatePosts({
    page,
    size,
    keyword: searchKeyword || undefined,
    status: activeTab === 'ALL' ? undefined : activeTab,
    hasRoom: hasRoomFilter === 'ALL' ? undefined : hasRoomFilter === 'HAS_ROOM',
  });

  const { closePost } = useCloseRoommatePost();
  const { reopenPost } = useReopenRoommatePost();
  const { leavePost } = useLeaveRoommatePost();

  // Create Modal State
  const [createModalOpen, setCreateModalOpen] = useState(false);

  // Auto open create modal if ?create=true
  useEffect(() => {
    if (searchParams.get('create') === 'true') {
      setCreateModalOpen(true);
      searchParams.delete('create');
      setSearchParams(searchParams, { replace: true });
    }
  }, [searchParams, setSearchParams]);

  // Drawer xem đơn ứng tuyển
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

  // Review modal state
  const [reviewModalOpen, setReviewModalOpen] = useState(false);
  const [selectedApplicant, setSelectedApplicant] = useState<RoommateApplication | null>(null);

  // Reject reason modal state
  const [rejectModalOpen, setRejectModalOpen] = useState(false);
  const [rejectReason, setRejectReason] = useState('Thói quen sinh hoạt chưa phù hợp với nhóm');

  // Realtime group chat drawer state
  const [chatDrawerOpen, setChatDrawerOpen] = useState(false);
  const [chatPost, setChatPost] = useState<RoommatePost | null>(null);

  const handleOpenChat = (post: RoommatePost) => {
    setChatPost(post);
    setChatDrawerOpen(true);
  };

  const handleOpenApplications = (post: RoommatePost) => {
    setSelectedPost(post);
    setDrawerOpen(true);
  };

  const handleOpenReview = (app: RoommateApplication) => {
    setSelectedApplicant(app);
    setReviewModalOpen(true);
  };

  const handleApprove = async () => {
    if (!selectedApplicant) return;
    await approveApplication(selectedApplicant.id);
    setReviewModalOpen(false);
    refetchApps?.();
    refetch?.();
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
      title: 'Tiêu đề bài đăng',
      key: 'title',
      render: (_: any, r: RoommatePost) => (
        <div className="space-y-0.5">
          <Link
            to={`/roommates/${r.id}`}
            target="_blank"
            className="text-[14px] font-medium text-stay-text hover:text-stay-primary transition-colors line-clamp-1 inline-flex items-center gap-1 group"
          >
            <span>{r.title}</span>
            <ExternalLink className="w-3 h-3 text-stay-text-muted group-hover:text-stay-primary shrink-0" />
          </Link>
          <div className="flex items-center gap-1 text-[12px] text-stay-text-muted">
            <MapPin className="w-3 h-3 shrink-0" />
            <span className="truncate">{r.areaName || r.district || r.room?.addressDetail}</span>
          </div>
        </div>
      ),
    },
    {
      title: 'Vai trò',
      key: 'role',
      width: 120,
      align: 'center' as const,
      render: (_: any, r: RoommatePost) => {
        const isAuthor = Boolean(user?.id && r.author?.id && String(r.author.id) === String(user.id));
        return isAuthor ? (
          <span className="inline-flex items-center px-2 py-0.5 rounded-full text-xs font-semibold bg-stay-primary-subtle text-stay-primary border border-stay-primary/20">
            Trưởng nhóm
          </span>
        ) : (
          <span className="inline-flex items-center px-2 py-0.5 rounded-full text-xs font-medium text-emerald-700 dark:text-emerald-400 bg-emerald-500/10 border border-emerald-500/20">
            Thành viên
          </span>
        );
      },
    },
    {
      title: 'Loại tin',
      key: 'roomType',
      width: 130,
      render: (_: any, r: RoommatePost) => {
        const isHasRoom = Boolean(r.room);
        return (
          <span className="text-[14px] text-stay-text-secondary">
            {isHasRoom ? 'Đã có phòng' : 'Tìm cùng thuê'}
          </span>
        );
      },
    },
    {
      title: 'Giá share',
      dataIndex: 'sharePrice',
      key: 'sharePrice',
      width: 140,
      align: 'right' as const,
      render: (price: number) => (
        <span className="text-[14px] font-semibold text-stay-text">
          {formatCurrency(price)}
        </span>
      ),
    },
    {
      title: 'Tiến độ ghép',
      key: 'progress',
      width: 130,
      align: 'center' as const,
      render: (_: any, r: RoommatePost) => (
        <span className="text-[14px] text-stay-text">
          {r.currentRoommates} / {r.neededRoommates + r.currentRoommates} người
        </span>
      ),
    },
    {
      title: 'Thành viên / Đơn',
      key: 'applications',
      width: 150,
      align: 'center' as const,
      render: (_: any, r: RoommatePost) => {
        const isAuthor = Boolean(user?.id && r.author?.id && String(r.author.id) === String(user.id));
        const count = r.pendingApplicantsCount ?? 0;
        return isAuthor ? (
          <Button
            size="small"
            onClick={() => handleOpenApplications(r)}
            className="h-[32px] rounded-[6px] border-stay-border hover:border-stay-primary hover:text-stay-primary text-stay-text"
          >
            <Users className="w-3.5 h-3.5 inline mr-1" />
            Xem đơn ({count})
          </Button>
        ) : (
          <Button
            size="small"
            onClick={() => handleOpenApplications(r)}
            className="h-[32px] rounded-[6px] border-emerald-500/30 text-emerald-700 dark:text-emerald-400 bg-emerald-500/10 hover:bg-emerald-500/20"
          >
            <Users className="w-3.5 h-3.5 inline mr-1" />
            Xem nhóm ({r.currentRoommates})
          </Button>
        );
      },
    },
    {
      title: 'Thời hạn',
      key: 'expiry',
      width: 170,
      render: (_: any, r: RoommatePost) => (
        <PostExpiryBadge expiresAt={r.expiresAt} postId={r.id} isAuthor={true} />
      ),
    },
    {
      title: 'Trạng thái',
      dataIndex: 'status',
      key: 'status',
      width: 120,
      align: 'center' as const,
      render: (st: RoommatePostStatus) => (
        <StatusBadge
          status={st === 'OPEN' ? 'OPEN' : 'CLOSED'}
          label={st === 'OPEN' ? 'Đang tìm' : 'Đã đóng'}
        />
      ),
    },
    {
      title: 'Thao tác',
      key: 'action',
      width: 130,
      fixed: 'right' as const,
      render: (_: any, r: RoommatePost) => {
        const isAuthor = Boolean(user?.id && r.author?.id && String(r.author.id) === String(user.id));
        const isOpen = r.status === 'OPEN';

        return (
          <div className="flex items-center justify-start gap-1.5">
            <Tooltip title="Trò chuyện nhóm ở ghép">
              <button
                type="button"
                className="stay-action-btn text-stay-primary hover:bg-stay-primary-subtle"
                onClick={() => handleOpenChat(r)}
              >
                <MessageSquare className="w-4 h-4" />
              </button>
            </Tooltip>

            <Tooltip title={isAuthor ? 'Xem đơn ứng tuyển & thành viên' : 'Xem danh sách thành viên'}>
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
                <Tooltip title="Đóng bài đăng">
                  <button
                    type="button"
                    className="stay-action-btn text-rose-600 hover:bg-rose-50"
                    onClick={() => handleClosePost(String(r.id))}
                  >
                    <XCircle className="w-4 h-4" />
                  </button>
                </Tooltip>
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
              <Tooltip title="Rời khỏi nhóm ở ghép">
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
      {/* Standard Filter Bar */}
      <div className="bg-stay-card-bg p-4 rounded-xl border border-[#D7D7DB] dark:border-slate-700 shadow-none flex flex-wrap items-center gap-3">
        <Input
          placeholder="Tìm theo tiêu đề, địa chỉ..."
          prefix={<Search className="w-4 h-4 text-[#8C8C8C]" />}
          value={searchKeyword}
          onChange={(e) => {
            setSearchKeyword(e.target.value);
            setPage(0);
          }}
          allowClear
          className="w-full sm:w-[320px] h-[40px] rounded-[8px]"
        />

        <Select
          value={activeTab}
          onChange={(val) => {
            setActiveTab(val as any);
            setPage(0);
          }}
          className="w-full sm:w-[200px] h-[40px] rounded-[8px]"
          options={[
            { value: 'ALL', label: 'Tất cả trạng thái' },
            { value: 'OPEN', label: 'Đang tìm bạn' },
            { value: 'CLOSED', label: 'Đã đóng bài' },
          ]}
        />

        <Select
          value={hasRoomFilter}
          onChange={(val) => {
            setHasRoomFilter(val as any);
            setPage(0);
          }}
          className="w-full sm:w-[200px] h-[40px] rounded-[8px]"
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
            setActiveTab('ALL');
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

      {/* Main Table */}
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

      {/* Drawer Trò chuyện nhóm */}
      <RoommateGroupChatDrawer
        isOpen={chatDrawerOpen}
        onClose={() => setChatDrawerOpen(false)}
        postId={chatPost?.id}
        postTitle={chatPost?.title}
      />
    </div>
  );
};
