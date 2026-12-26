import React, { useEffect, useState } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import {
  ArrowLeft,
  ShieldCheck,
  CheckCircle2,
  AlertTriangle,
  Calendar,
  User as UserIcon,
  Cigarette,
  PawPrint,
  Users,
  MessageSquare,
  UserPlus,
} from 'lucide-react';
import { Skeleton, Image, message } from 'antd';
import { useCreateTenant, usePublicUserProfile } from '@/shared/hooks';
import { useAuthStore } from '@/stores/useAuthStore';
import { useFloatingChatStore } from '@/stores/useFloatingChatStore';
import { BadWarningBadge, Tag, Badge } from '@/shared/components';
import { PublicWarningItem, DisputeReportType, ReportEnforceAction } from '@/shared/types/admin';
import { CreateTenantDto, LinkableUser, Room } from '@/shared/types/landlord';
import { TenantFormModal } from '@/features/landlord/pages/tenants/components/TenantFormModal';
import { RoommatePost } from '@/shared/types/tenant';
import { publicRoomService } from '@/features/room/services/publicRoomService';
import { tenantService } from '@/shared/services/tenantService';
import { RoomCard } from '@/features/room/components/RoomCard';
import { RoommatePostCard } from '@/features/tenant/components/RoommatePostCard';

const VIOLATION_TYPE_MAP: Record<
  DisputeReportType,
  { label: string; tag: 'rented' | 'pending' }
> = {
  DEPOSIT_FRAUD: { label: 'Lừa đảo tiền cọc', tag: 'rented' },
  FAKE_INFO: { label: 'Thông tin ảo / sai sự thật', tag: 'rented' },
  HARASSMENT: { label: 'Quấy rối / Đe dọa', tag: 'rented' },
  OTHER: { label: 'Vi phạm khác', tag: 'pending' },
};

const ACTION_BADGE_MAP: Partial<Record<ReportEnforceAction, string>> = {
  WARN_USER: 'Cảnh cáo xấu',
};

const formatGender = (g?: string) => {
  if (g === 'MALE') return 'Nam';
  if (g === 'FEMALE') return 'Nữ';
  return 'Chưa cập nhật';
};

const formatGenderPref = (pref?: string) => {
  if (pref === 'MALE_ONLY') return 'Chỉ ở với Nam';
  if (pref === 'FEMALE_ONLY') return 'Chỉ ở với Nữ';
  return 'Linh hoạt';
};

const getRoleLabel = (role?: string) => {
  if (role === 'ROLE_LANDLORD') return 'Chủ trọ';
  if (role === 'ROLE_TENANT') return 'Người thuê';
  return 'Thành viên Roomi';
};

export const MemberProfilePage: React.FC = () => {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const { isAuthenticated, user: currentUser } = useAuthStore();
  const { profileData, isLoading, isError } = usePublicUserProfile(id);
  const [rooms, setRooms] = useState<Room[]>([]);
  const [posts, setPosts] = useState<RoommatePost[]>([]);
  const [loadingRelated, setLoadingRelated] = useState(false);
  const [addTenantModalOpen, setAddTenantModalOpen] = useState(false);
  const { createTenant, isCreating } = useCreateTenant();

  const profileUser = profileData?.user;
  useEffect(() => {
    if (!profileUser?.id) return;
    let active = true;
    setLoadingRelated(true);
    const loadByRole = async () => {
      try {
        if (profileUser.role === 'ROLE_LANDLORD') {
          const res = await publicRoomService.searchRooms({
            landlordId: profileUser.id,
            page: 0,
            size: 12,
          });
          if (active) {
            setRooms(res.items || []);
            setPosts([]);
          }
        } else {
          const res = await tenantService.searchPosts({
            authorId: profileUser.id,
            page: 0,
            size: 12,
          });
          if (active) {
            setPosts(res.items || []);
            setRooms([]);
          }
        }
      } catch {
        if (active) {
          setRooms([]);
          setPosts([]);
        }
      } finally {
        if (active) {
          setLoadingRelated(false);
        }
      }
    };
    loadByRole();
    return () => {
      active = false;
    };
  }, [profileUser?.id, profileUser?.role]);

  const handleStartChat = async (targetId: number) => {
    if (!isAuthenticated) {
      message.info('Vui lòng đăng nhập để nhắn tin.');
      navigate('/login');
      return;
    }
    await useFloatingChatStore.getState().openDirectChat(targetId);
  };

  const initialLinkUser: LinkableUser | null =
    profileUser &&
    currentUser?.role === 'ROLE_LANDLORD' &&
    profileUser.role !== 'ROLE_LANDLORD' &&
    profileUser.role !== 'ROLE_ADMIN'
      ? {
          id: profileUser.id,
          fullName: profileUser.fullName || 'Người thuê',
          username: profileUser.username || '',
          email: profileUser.email,
          avatarUrl: profileUser.avatarUrl,
        }
      : null;

  const handleCreateTenantFromProfile = async (values: CreateTenantDto) => {
    try {
      await createTenant(values);
      setAddTenantModalOpen(false);
    } catch {
      // Handled in mutation hook
    }
  };

  const handleBack = () => {
    if (window.history.length > 1) {
      navigate(-1);
    } else {
      navigate('/roommates');
    }
  };

  if (isLoading) {
    return (
      <div className="min-h-[80vh] bg-stay-bg py-6 px-4 sm:px-6 lg:px-8">
        <div className="max-w-4xl mx-auto space-y-5">
          <Skeleton active avatar paragraph={{ rows: 6 }} />
          <Skeleton active paragraph={{ rows: 5 }} />
        </div>
      </div>
    );
  }

  if (isError || !profileData?.user) {
    return (
      <div className="min-h-[80vh] bg-stay-bg py-12 px-4 sm:px-6 lg:px-8">
        <div className="max-w-2xl mx-auto bg-stay-card-bg border border-stay-border rounded-2xl p-8 text-center space-y-4">
          <p className="text-base font-semibold text-stay-text m-0">
            Không tìm thấy thông tin trang cá nhân thành viên này.
          </p>
          <button
            type="button"
            onClick={handleBack}
            className="inline-flex items-center gap-1.5 px-4 py-2 rounded-xl bg-stay-primary text-white text-sm font-semibold cursor-pointer"
          >
            <ArrowLeft className="w-4 h-4" />
            <span>Quay lại</span>
          </button>
        </div>
      </div>
    );
  }

  const { user, warningHistory = [] } = profileData;

  return (
    <div className="min-h-[85vh] bg-stay-bg py-6 px-4 sm:px-6 lg:px-8">
      <div className="max-w-4xl mx-auto space-y-5">
        {/* Back navigation */}
        <div>
          <button
            type="button"
            onClick={handleBack}
            className="inline-flex items-center gap-1.5 font-semibold text-sm text-stay-text-secondary hover:text-stay-primary transition-colors cursor-pointer"
          >
            <ArrowLeft className="w-4 h-4" />
            <span>Quay lại</span>
          </button>
        </div>

        {/* Banner cảnh báo xấu nếu tài khoản bị gắn cờ */}
        {user.hasBadWarning && (
          <BadWarningBadge
            hasWarning={user.hasBadWarning}
            warningCount={user.warningCount}
            warningNote={user.warningNote}
            variant="banner"
          />
        )}

        {/* Thẻ hồ sơ thành viên */}
        <div className="bg-stay-card-bg rounded-2xl border border-stay-border p-6 sm:p-8 space-y-6 shadow-xs">
          <div className="flex flex-col sm:flex-row sm:items-center gap-5 pb-6 border-b border-stay-border">
            <div className="w-20 h-20 sm:w-24 sm:h-24 rounded-full overflow-hidden border border-stay-border bg-stay-bg-app flex items-center justify-center shrink-0">
              {user.avatarUrl ? (
                <img
                  src={user.avatarUrl}
                  alt={user.fullName}
                  className="w-full h-full object-cover"
                />
              ) : (
                <span className="text-2xl font-bold text-stay-primary">
                  {(user.fullName || user.username || 'U').charAt(0).toUpperCase()}
                </span>
              )}
            </div>

            <div className="min-w-0 flex-1 space-y-2">
              <div className="flex items-center gap-2 flex-wrap">
                <h1 className="text-xl sm:text-2xl font-bold text-stay-text m-0">
                  {user.fullName}
                </h1>
                <span className="text-xs text-stay-text-secondary">@{user.username}</span>
                <Badge variant="outline">{getRoleLabel(user.role)}</Badge>
                <BadWarningBadge
                  hasWarning={user.hasBadWarning}
                  warningCount={user.warningCount}
                  warningNote={user.warningNote}
                />
              </div>

              {user.landlordVerified && (
                <div className="flex items-center gap-2 flex-wrap">
                  <span className="inline-flex items-center gap-1 text-xs font-medium px-2.5 py-0.5 rounded-full bg-stay-primary-subtle text-stay-primary border border-stay-primary/20">
                    <CheckCircle2 className="w-3.5 h-3.5" />
                    <span>Chủ trọ đã xác minh</span>
                  </span>
                </div>
              )}

              <p className="text-sm text-stay-text-secondary m-0 leading-relaxed">
                {user.bio || 'Thành viên chưa cập nhật lời giới thiệu bản thân.'}
              </p>
            </div>

            {Number(currentUser?.id) !== Number(user.id) && (
              <div className="flex items-center gap-2 shrink-0 flex-wrap">
                {currentUser?.role === 'ROLE_LANDLORD' &&
                  user.role !== 'ROLE_LANDLORD' &&
                  user.role !== 'ROLE_ADMIN' && (
                    <button
                      type="button"
                      onClick={() => setAddTenantModalOpen(true)}
                      className="inline-flex items-center gap-1.5 px-4 py-2 rounded-xl bg-stay-primary hover:bg-stay-primary-hover text-white text-sm font-medium transition-colors cursor-pointer"
                    >
                      <UserPlus className="w-4 h-4" />
                      <span>Thêm khách thuê</span>
                    </button>
                  )}

                <button
                  type="button"
                  onClick={() => handleStartChat(Number(user.id))}
                  className="inline-flex items-center gap-1.5 px-4 py-2 rounded-xl border border-stay-primary bg-stay-primary-subtle/50 text-stay-primary hover:bg-stay-primary-subtle text-sm font-medium transition-colors cursor-pointer"
                >
                  <MessageSquare className="w-4 h-4" />
                  <span>Nhắn tin</span>
                </button>
              </div>
            )}
          </div>

          {/* Thông tin sinh hoạt & cá nhân công khai */}
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4 text-sm">
            <div className="p-3 rounded-xl bg-stay-bg-app border border-stay-border flex items-center gap-2.5">
              <UserIcon className="w-4 h-4 text-stay-primary shrink-0" />
              <div>
                <span className="text-xs text-stay-text-secondary block">Giới tính</span>
                <span className="font-semibold text-stay-text">{formatGender(user.gender)}</span>
              </div>
            </div>

            <div className="p-3 rounded-xl bg-stay-bg-app border border-stay-border flex items-center gap-2.5">
              <Users className="w-4 h-4 text-stay-primary shrink-0" />
              <div>
                <span className="text-xs text-stay-text-secondary block">Mong muốn bạn ở ghép</span>
                <span className="font-semibold text-stay-text">
                  {formatGenderPref(user.genderPreference)}
                </span>
              </div>
            </div>

            <div className="p-3 rounded-xl bg-stay-bg-app border border-stay-border flex items-center gap-2.5">
              <Cigarette className="w-4 h-4 text-stay-primary shrink-0" />
              <div>
                <span className="text-xs text-stay-text-secondary block">Hút thuốc</span>
                <span className="font-semibold text-stay-text">
                  {user.smokes ? 'Có hút thuốc' : 'Không hút thuốc'}
                </span>
              </div>
            </div>

            <div className="p-3 rounded-xl bg-stay-bg-app border border-stay-border flex items-center gap-2.5">
              <PawPrint className="w-4 h-4 text-stay-primary shrink-0" />
              <div>
                <span className="text-xs text-stay-text-secondary block">Thú cưng</span>
                <span className="font-semibold text-stay-text">
                  {user.hasPet ? 'Có nuôi thú cưng' : 'Không nuôi thú cưng'}
                </span>
              </div>
            </div>

            <div className="p-3 rounded-xl bg-stay-bg-app border border-stay-border flex items-center gap-2.5">
              <Calendar className="w-4 h-4 text-stay-primary shrink-0" />
              <div>
                <span className="text-xs text-stay-text-secondary block">Tham gia từ</span>
                <span className="font-semibold text-stay-text">
                  {user.createdAt
                    ? new Date(user.createdAt).toLocaleDateString('vi-VN')
                    : '—'}
                </span>
              </div>
            </div>
          </div>
        </div>

        {/* LỊCH SỬ CẢNH BÁO XẤU */}
        <div className="bg-stay-card-bg rounded-2xl border border-stay-border p-6 sm:p-8 space-y-4 shadow-xs">
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2 pb-3 border-b border-stay-border">
            <div className="flex items-center gap-2">
              <AlertTriangle
                className={`w-5 h-5 shrink-0 ${warningHistory.length > 0 ? 'text-rose-500' : 'text-stay-secondary'
                  }`}
              />
              <h2 className="text-base sm:text-lg font-bold text-stay-text m-0">
                Lịch sử cảnh báo xấu
              </h2>
            </div>
            <span className="text-xs font-semibold text-stay-text-secondary">
              {warningHistory.length > 0
                ? `${warningHistory.length} lần vi phạm đã được Admin xác minh`
                : '0 cảnh báo vi phạm'}
            </span>
          </div>

          {warningHistory.length === 0 ? (
            <div className="p-5 rounded-xl bg-stay-secondary-subtle border border-stay-secondary/25 flex items-center gap-3 text-stay-secondary">
              <ShieldCheck className="w-5 h-5 shrink-0" />
              <p className="text-sm font-medium m-0">
                Tài khoản này chưa ghi nhận lịch sử cảnh báo xấu hoặc đơn tố cáo vi phạm nào được duyệt.
              </p>
            </div>
          ) : (
            <div className="space-y-4">
              {warningHistory.map((item: PublicWarningItem) => {
                const typeMeta = VIOLATION_TYPE_MAP[item.violationType] || {
                  label: item.violationType,
                  tag: 'pending' as const,
                };
                const actionText = item.adminAction ? ACTION_BADGE_MAP[item.adminAction] : null;

                return (
                  <div
                    key={item.id}
                    className="p-4 rounded-xl bg-rose-500/5 border border-rose-500/25 space-y-3"
                  >
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <div className="flex items-center gap-2 flex-wrap">
                        <span className="text-xs font-bold px-2 py-0.5 rounded bg-rose-500/15 text-rose-700 dark:text-rose-300">
                          {item.code}
                        </span>
                        <Tag status={typeMeta.tag}>{typeMeta.label}</Tag>
                        {actionText && (
                          <span className="text-xs font-semibold px-2 py-0.5 rounded bg-stay-primary-subtle text-stay-primary">
                            {actionText}
                          </span>
                        )}
                      </div>
                      <span className="text-xs text-stay-text-secondary">
                        Duyệt ngày:{' '}
                        {item.handledAt
                          ? new Date(item.handledAt).toLocaleString('vi-VN')
                          : new Date(item.createdAt).toLocaleString('vi-VN')}
                      </span>
                    </div>

                    <div className="space-y-1.5 text-sm">
                      <div>
                        <span className="text-xs font-semibold text-stay-text-secondary block">
                          Nội dung tố cáo đã xác minh:
                        </span>
                        <p className="text-stay-text m-0 leading-relaxed whitespace-pre-line">
                          {item.description}
                        </p>
                      </div>

                      {item.conclusionNote && (
                        <div className="p-3 rounded-lg bg-stay-card-bg border border-stay-border">
                          <span className="text-xs font-semibold text-rose-600 dark:text-rose-400 block mb-0.5">
                            Kết luận của Quản trị viên:
                          </span>
                          <p className="text-xs sm:text-sm text-stay-text m-0">
                            {item.conclusionNote}
                          </p>
                        </div>
                      )}
                    </div>

                    {item.evidenceImages && item.evidenceImages.length > 0 && (
                      <div className="space-y-1.5">
                        <span className="text-xs font-semibold text-stay-text-secondary block">
                          Bằng chứng đính kèm:
                        </span>
                        <Image.PreviewGroup>
                          <div className="flex items-center gap-2 flex-wrap">
                            {item.evidenceImages.map((imgUrl, idx) => (
                              <Image
                                key={idx}
                                src={imgUrl}
                                alt={`Bằng chứng ${item.code} - ${idx + 1}`}
                                width={72}
                                height={72}
                                className="rounded-lg object-cover border border-stay-border"
                              />
                            ))}
                          </div>
                        </Image.PreviewGroup>
                      </div>
                    )}
                  </div>
                );
              })}
            </div>
          )}
        </div>

        {/* Danh sách phòng (Chủ trọ) hoặc bài ở ghép đang mở (Người thuê) theo role */}
        {!loadingRelated && (
          <div className="bg-stay-card-bg rounded-2xl border border-stay-border p-6 sm:p-8 space-y-4 shadow-xs">
            {user.role === 'ROLE_LANDLORD' ? (
              <>
                <h2 className="text-base sm:text-lg font-bold text-stay-text m-0">
                  Phòng đang cho thuê
                </h2>
                {rooms.length > 0 ? (
                  <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                    {rooms.map((room) => (
                      <RoomCard key={room.id} room={room} />
                    ))}
                  </div>
                ) : (
                  <p className="text-sm text-stay-text-secondary m-0">
                    Chủ trọ hiện chưa có phòng trống nào đang mở cho thuê.
                  </p>
                )}
              </>
            ) : (
              <>
                <h2 className="text-base sm:text-lg font-bold text-stay-text m-0">
                  Bài tìm bạn ở ghép đang mở
                </h2>
                {posts.length > 0 ? (
                  <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                    {posts.map((post) => (
                      <RoommatePostCard key={post.id} post={post} />
                    ))}
                  </div>
                ) : (
                  <p className="text-sm text-stay-text-secondary m-0">
                    Thành viên này hiện chưa có bài đăng tìm bạn ở ghép nào đang mở.
                  </p>
                )}
              </>
            )}
          </div>
        )}
      </div>

      <TenantFormModal
        open={addTenantModalOpen}
        editingTenant={null}
        confirmLoading={isCreating}
        initialLinkUser={initialLinkUser}
        initialGender={profileUser?.gender}
        onCancel={() => setAddTenantModalOpen(false)}
        onSubmit={handleCreateTenantFromProfile}
      />
    </div>
  );
};

export default MemberProfilePage;
