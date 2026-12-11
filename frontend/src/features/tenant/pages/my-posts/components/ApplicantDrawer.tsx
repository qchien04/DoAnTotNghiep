import React, { useMemo } from 'react';
import { Drawer, Table, Button, Empty, Popconfirm, Tabs } from 'antd';
import { Link } from 'react-router-dom';
import {
  ExternalLink,
  CheckCircle2,
  XCircle,
  Users,
  UserX,
  UserCheck,
  RotateCcw,
  MessageSquare,
} from 'lucide-react';
import { BadWarningBadge, StatusBadge } from '@/shared/components';
import { RoommatePost, RoommateApplication } from '@/shared/types/tenant';
import { getRoommateApplicationStatusLabel } from '@/shared/utils';
import { useAuthStore } from '@/stores/useAuthStore';
import { buildGroupMembers, splitApplications } from '../utils/roommateGroupUtils';

interface ApplicantDrawerProps {
  open: boolean;
  onClose: () => void;
  post: RoommatePost | null;
  applications: RoommateApplication[];
  isLoading?: boolean;
  onOpenReview: (app: RoommateApplication) => void;
  onKickMember?: (app: RoommateApplication) => void;
  onCompletePost?: () => void;
  onClosePost?: () => void;
  onReopenPost?: () => void;
  onOpenChat?: (post: RoommatePost) => void;
}

export const ApplicantDrawer: React.FC<ApplicantDrawerProps> = ({
  open,
  onClose,
  post,
  applications,
  isLoading,
  onOpenReview,
  onKickMember,
  onCompletePost,
  onClosePost,
  onReopenPost,
  onOpenChat,
}) => {
  const { user } = useAuthStore();

  const { pendingApplications, approvedMembers } = useMemo(
    () => splitApplications(applications),
    [applications]
  );

  const groupMemberList = useMemo(
    () => buildGroupMembers(post, approvedMembers),
    [post, approvedMembers]
  );

  if (!post) return null;

  const isAuthor = Boolean(user?.id && post.author?.id && String(post.author.id) === String(user.id));
  const isOpen = post.status === 'OPEN';
  const isGroupFull = post.currentRoommates >= post.neededRoommates + 1;

  // Cột cho bảng Đơn chờ duyệt
  const applicantColumns = [
    {
      title: 'Mã đơn',
      dataIndex: 'id',
      key: 'id',
      width: 75,
      render: (id: any) => <span className="text-sm font-medium text-stay-text">#{id}</span>,
    },
    {
      title: 'Ứng viên',
      key: 'applicant',
      render: (_: any, r: RoommateApplication) => {
        const name = r.applicant?.fullName || 'Ứng viên';
        return (
          <div className="flex items-center gap-2.5">
            <img
              src={r.applicant?.avatarUrl || 'https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=100'}
              alt={name}
              className="w-8 h-8 rounded-full object-cover border border-stay-border shrink-0"
            />
            <div className="min-w-0">
              <div className="flex items-center gap-1.5 flex-wrap">
                {r.applicant?.id ? (
                  <Link
                    to={`/profile/${r.applicant.id}`}
                    className="font-semibold text-stay-text hover:text-stay-primary transition-colors text-sm truncate"
                  >
                    {name}
                  </Link>
                ) : (
                  <span className="font-semibold text-stay-text text-sm truncate">{name}</span>
                )}
                <BadWarningBadge
                  hasWarning={r.applicant?.hasBadWarning}
                  warningCount={r.applicant?.warningCount}
                  warningNote={r.applicant?.warningNote}
                />
                <span className="text-[11px] px-1.5 py-0.2 rounded bg-stay-bg-app border border-stay-border text-stay-text-muted">
                  {r.gender === 'MALE' ? 'Nam' : r.gender === 'FEMALE' ? 'Nữ' : 'Khác'}
                </span>
              </div>
            </div>
          </div>
        );
      },
    },
    {
      title: 'Thói quen',
      key: 'habits',
      width: 190,
      render: (_: any, r: RoommateApplication) => (
        <span className="text-xs text-stay-text-secondary">
          {r.isSmoking ? 'Có hút thuốc' : 'Không hút thuốc'} ·{' '}
          {r.isPet ? 'Nuôi thú cưng' : 'Không thú cưng'}
        </span>
      ),
    },
    {
      title: 'Số điện thoại',
      key: 'applicantPhone',
      width: 120,
      render: (_: any, r: RoommateApplication) => (
        <span className="text-stay-text font-medium text-xs">{r.applicant?.phone || '—'}</span>
      ),
    },
    {
      title: 'Ngày nộp',
      dataIndex: 'createdAt',
      key: 'createdAt',
      width: 95,
      render: (d: string) => (
        <span className="text-stay-text-secondary text-xs">
          {d ? new Date(d).toLocaleDateString('vi-VN') : 'Mới'}
        </span>
      ),
    },
    {
      title: 'Trạng thái',
      dataIndex: 'status',
      key: 'status',
      width: 110,
      render: (st: string) => (
        <StatusBadge
          status={st}
          label={getRoommateApplicationStatusLabel(st)}
        />
      ),
    },
    {
      title: 'Thao tác',
      key: 'action',
      width: 100,
      align: 'right' as const,
      render: (_: any, r: RoommateApplication) => {
        if (!isOpen) {
          return <span className="text-gray-400 text-xs">—</span>;
        }
        return (
          <Button
            type="primary"
            size="small"
            onClick={() => onOpenReview(r)}
            className="bg-stay-primary hover:bg-stay-primary-hover text-white rounded text-xs"
          >
            Duyệt đơn
          </Button>
        );
      },
    },
  ];

  // Cột cho bảng Thành viên nhóm
  const memberColumns = [
    {
      title: 'Thành viên',
      key: 'name',
      render: (_: any, r: any) => (
        <div className="flex items-center gap-2.5">
          <img
            src={r.avatar || 'https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=100'}
            alt={r.name}
            className="w-8 h-8 rounded-full object-cover border border-stay-border shrink-0"
          />
          <div className="min-w-0">
            <div className="flex items-center gap-1.5 flex-wrap">
              {r.userId ? (
                <Link
                  to={`/profile/${r.userId}`}
                  className="font-semibold text-stay-text hover:text-stay-primary transition-colors text-sm truncate"
                >
                  {r.name}
                </Link>
              ) : (
                <span className="font-semibold text-stay-text text-sm truncate block">{r.name}</span>
              )}
              <BadWarningBadge
                hasWarning={r.hasBadWarning}
                warningCount={r.warningCount}
                warningNote={r.warningNote}
              />
            </div>
            {r.gender && (
              <span className="text-[11px] text-stay-text-muted">
                {r.gender === 'MALE' ? 'Nam' : r.gender === 'FEMALE' ? 'Nữ' : 'Khác'}
              </span>
            )}
          </div>
        </div>
      ),
    },
    {
      title: 'Số điện thoại',
      dataIndex: 'phone',
      key: 'phone',
      width: 130,
      render: (phone: string) => (
        <span className="text-stay-text font-medium text-xs">{phone || '—'}</span>
      ),
    },
    {
      title: 'Ngày tham gia',
      dataIndex: 'joinedAt',
      key: 'joinedAt',
      width: 120,
      render: (d: string) => (
        <span className="text-stay-text-secondary text-xs">
          {d ? new Date(d).toLocaleDateString('vi-VN') : '—'}
        </span>
      ),
    },
    {
      title: 'Vai trò',
      key: 'role',
      width: 120,
      render: (_: any, r: any) => (
        <span className={`text-xs ${r.isAuthor ? 'font-medium text-stay-primary' : 'text-stay-text-secondary'}`}>
          {r.isAuthor ? 'Trưởng nhóm' : 'Thành viên'}
        </span>
      ),
    },
    {
      title: 'Thao tác',
      key: 'action',
      width: 100,
      align: 'right' as const,
      render: (_: any, r: any) => {
        if (!isAuthor || r.isAuthor) {
          return <span className="text-stay-text-muted text-xs">—</span>;
        }
        return (
          <Popconfirm
            title="Mời ra khỏi nhóm?"
            description={`Xác nhận mời ${r.name} ra khỏi nhóm? Trạng thái bài đăng vẫn giữ nguyên theo quyết định của bạn.`}
            okText="Đồng ý"
            cancelText="Hủy"
            okButtonProps={{ danger: true }}
            onConfirm={() => r.rawApplication && onKickMember?.(r.rawApplication)}
          >
            <Button
              danger
              size="small"
              icon={<UserX size={13} />}
              className="rounded text-xs"
            >
              Kick ra
            </Button>
          </Popconfirm>
        );
      },
    },
  ];

  return (
    <Drawer
      open={open}
      onClose={onClose}
      width={960}
      title={
        <div className="flex items-center gap-2 text-base font-semibold text-stay-text">
          <Users className="w-4 h-4 text-stay-primary" />
          <span>{isAuthor ? 'Quản lý đơn ứng tuyển & Thành viên nhóm' : 'Danh sách thành viên nhóm ở ghép'}</span>
        </div>
      }
      extra={
        <Link
          to={`/roommates/${post.id}`}
          target="_blank"
          className="inline-flex items-center gap-1 text-xs text-stay-primary hover:underline"
        >
          <span>Xem bài</span>
          <ExternalLink className="w-3 h-3" />
        </Link>
      }
      footer={
        <div className="flex items-center justify-between">
          <div className="text-xs text-stay-text-muted">
            Trạng thái:{' '}
            <span className="font-semibold text-stay-text">
              {post.status === 'OPEN'
                ? 'Đang mở tìm người'
                : post.status === 'COMPLETED'
                  ? 'Hoàn thành'
                  : 'Đã đóng'}
            </span>
          </div>
          <div className="flex items-center gap-2">
            {onOpenChat && (
              <Button
                icon={<MessageSquare className="w-3.5 h-3.5" />}
                onClick={() => onOpenChat(post)}
                className="rounded text-xs text-stay-primary border-stay-primary/30 bg-stay-primary-subtle hover:bg-stay-primary hover:text-white"
              >
                Trò chuyện nhóm
              </Button>
            )}
            {isAuthor && isOpen && onCompletePost && (
              <Button
                type="primary"
                icon={<CheckCircle2 className="w-3.5 h-3.5" />}
                onClick={onCompletePost}
                className="bg-emerald-600 hover:bg-emerald-700 text-white rounded text-xs border-0"
              >
                Hoàn thành
              </Button>
            )}
            {isAuthor && isOpen && onClosePost && (
              <Button
                danger
                icon={<XCircle className="w-3.5 h-3.5" />}
                onClick={onClosePost}
                className="rounded text-xs"
              >
                Đóng bài đăng
              </Button>
            )}
            {isAuthor && !isOpen && onReopenPost && (
              <Button
                type="primary"
                icon={<RotateCcw className="w-3.5 h-3.5" />}
                onClick={onReopenPost}
                className="bg-stay-primary hover:bg-stay-primary-hover text-white rounded text-xs"
              >
                Mở lại bài đăng
              </Button>
            )}
          </div>
        </div>
      }
    >
      <div className="space-y-3.5">
        {!isOpen && (
          <div className="p-3 rounded-lg bg-stay-bg-app border border-stay-border text-stay-text-secondary text-xs flex items-center gap-2">
            <XCircle className="w-4 h-4 shrink-0 text-stay-text-muted" />
            <span>
              {post.status === 'COMPLETED'
                ? 'Bài đăng đã hoàn thành'
                : 'Bài đăng đang đóng'}{' '}
              — ngừng nhận đơn mới và tạm khóa duyệt đơn. Nếu muốn nhận thêm người, chủ bài đăng chủ động mở lại bài.
            </span>
          </div>
        )}

        {isOpen && isGroupFull && (
          <div className="p-2.5 rounded-lg bg-amber-500/10 border border-amber-500/30 text-amber-700 dark:text-amber-400 text-xs flex items-center gap-2">
            <span>
              Nhóm đã đủ {post.currentRoommates}/{post.neededRoommates + 1} người. Cần mời bớt thành viên ra trước khi duyệt thêm.
            </span>
          </div>
        )}

        {/* Tab switch giữa Đơn chờ duyệt và Thành viên nhóm */}
        <Tabs
          defaultActiveKey={isAuthor ? 'pending' : 'members'}
          items={[
            ...(isAuthor
              ? [
                  {
                    key: 'pending',
                    label: (
                      <span className="flex items-center gap-1.5 font-medium">
                        <Users className="w-3.5 h-3.5" />
                        Đơn chờ duyệt
                        {pendingApplications.length > 0 && (
                          <span className="px-1.5 py-0.2 rounded-full text-[11px] bg-stay-primary text-white font-semibold">
                            {pendingApplications.length}
                          </span>
                        )}
                      </span>
                    ),
                    children: (
                      <div className="pt-1">
                        {pendingApplications.length === 0 ? (
                          <div className="py-12 border border-dashed border-stay-border rounded-lg bg-stay-bg-app/40">
                            <Empty
                              image={Empty.PRESENTED_IMAGE_SIMPLE}
                              description="Không có đơn ứng tuyển nào đang chờ duyệt"
                            />
                          </div>
                        ) : (
                          <Table
                            dataSource={pendingApplications}
                            columns={applicantColumns}
                            rowKey="id"
                            loading={isLoading}
                            pagination={false}
                            size="middle"
                            className="border border-stay-border rounded-lg overflow-hidden"
                          />
                        )}
                      </div>
                    ),
                  },
                ]
              : []),
            {
              key: 'members',
              label: (
                <span className="flex items-center gap-1.5 font-medium">
                  <UserCheck className="w-3.5 h-3.5" />
                  Thành viên nhóm ({groupMemberList.length}/{post.neededRoommates + 1})
                </span>
              ),
              children: (
                <div className="pt-1">
                  <Table
                    dataSource={groupMemberList}
                    columns={memberColumns}
                    rowKey="id"
                    pagination={false}
                    size="middle"
                    className="border border-stay-border rounded-lg overflow-hidden"
                  />
                </div>
              ),
            },
          ]}
        />
      </div>
    </Drawer>
  );
};

