import React, { useState, useEffect } from 'react';
import { useParams, useNavigate, Link } from 'react-router-dom';
import { Avatar, message } from 'antd';
import { ArrowLeft, Calendar, Copy, Flag, MapPin, MessageSquare, Phone } from 'lucide-react';
import { BadWarningBadge, Button, Skeleton } from '@/shared/components';
import { VerifiedLandlordBadge } from '@/shared/components/VerifiedLandlordBadge';
import { RoomCard } from '@/features/room/components/RoomCard';
import { ReportLandlordModal } from '@/features/room/components/ReportLandlordModal';
import { useAuthStore } from '@/stores/useAuthStore';
import { useFloatingChatStore } from '@/stores/useFloatingChatStore';
import { publicLandlordService, PublicLandlord } from '../services/publicLandlordService';
import { publicRoomService } from '@/features/room/services/publicRoomService';
import { Room } from '@/shared/types/landlord';

const formatJoinedMonth = (iso?: string): string | null => {
  if (!iso) return null;
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) return null;
  const month = String(date.getMonth() + 1).padStart(2, '0');
  return `${month}/${date.getFullYear()}`;
};

export const LandlordProfilePage: React.FC = () => {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const { isAuthenticated, user } = useAuthStore();

  const [landlord, setLandlord] = useState<PublicLandlord | null>(null);
  const [rooms, setRooms] = useState<Room[]>([]);
  const [loading, setLoading] = useState(true);
  const [copied, setCopied] = useState(false);
  const [reportModalOpen, setReportModalOpen] = useState(false);

  useEffect(() => {
    let active = true;
    const fetchProfile = async () => {
      if (!id) {
        setLoading(false);
        return;
      }
      setLoading(true);
      try {
        const [profileRes, roomsRes] = await Promise.all([
          publicLandlordService.getLandlordProfile(id),
          publicRoomService.searchRooms({ landlordId: id, page: 0, size: 24 }),
        ]);
        if (active) {
          setLandlord(profileRes);
          setRooms(roomsRes.items || []);
        }
      } catch {
        if (active) {
          setLandlord(null);
          setRooms([]);
        }
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    };
    fetchProfile();
    return () => {
      active = false;
    };
  }, [id]);

  const handleCopyPhone = async () => {
    if (!landlord?.phone) return;
    try {
      await navigator.clipboard.writeText(landlord.phone);
      setCopied(true);
      message.success('Đã sao chép số điện thoại');
      window.setTimeout(() => setCopied(false), 2000);
    } catch {
      message.error('Không thể sao chép số điện thoại');
    }
  };

  const handleOpenReport = () => {
    if (!isAuthenticated) {
      message.info('Vui lòng đăng nhập để gửi phản ánh chủ trọ');
      navigate('/login');
      return;
    }
    setReportModalOpen(true);
  };

  const handleStartChat = async () => {
    if (!landlord) return;
    if (!isAuthenticated) {
      message.info('Vui lòng đăng nhập để nhắn tin với chủ trọ');
      navigate('/login');
      return;
    }
    await useFloatingChatStore.getState().openDirectChat(Number(landlord.id));
  };

  if (loading) {
    return (
      <div className="min-h-[85vh] bg-stay-bg-app py-6 px-4 sm:px-6 lg:px-8">
        <div className="max-w-6xl mx-auto space-y-6">
          <div className="bg-stay-card-bg rounded-2xl border border-stay-border p-6 space-y-5">
            <div className="flex items-center gap-4">
              <Skeleton className="w-18 h-18 rounded-full shrink-0" />
              <div className="space-y-2.5 flex-1">
                <Skeleton className="h-6 w-1/3 rounded" />
                <Skeleton className="h-4 w-1/2 rounded" />
              </div>
            </div>
            <div className="grid grid-cols-3 gap-4 pt-4 border-t border-stay-border-subtle">
              <Skeleton className="h-10 rounded" />
              <Skeleton className="h-10 rounded" />
              <Skeleton className="h-10 rounded" />
            </div>
          </div>
        </div>
      </div>
    );
  }

  if (!landlord) {
    return (
      <div className="min-h-[85vh] bg-stay-bg-app py-16 px-4 flex items-center justify-center">
        <div className="bg-stay-card-bg rounded-xl border border-stay-border p-8 text-center max-w-md space-y-4">
          <h2 className="text-lg font-semibold text-stay-text m-0">
            Không tìm thấy hồ sơ chủ trọ
          </h2>
          <p className="text-[14px] text-stay-text-secondary m-0">
            Tài khoản chủ trọ này không tồn tại hoặc hiện không còn hoạt động công khai.
          </p>
          <Button variant="primary" size="sm" onClick={() => navigate('/landlords')}>
            Quay lại danh sách chủ trọ
          </Button>
        </div>
      </div>
    );
  }

  const joinedLabel = formatJoinedMonth(landlord.joinedAt);
  const canReportLandlord = Number(user?.id) !== Number(landlord.id);

  return (
    <div className="min-h-[85vh] bg-stay-bg-app py-6 px-4 sm:px-6 lg:px-8">
      <div className="max-w-6xl mx-auto space-y-6">
        <Link
          to="/landlords"
          className="inline-flex items-center gap-1.5 text-[14px] text-stay-text-secondary hover:text-stay-primary transition-colors"
        >
          <ArrowLeft className="w-4 h-4" />
          <span>Danh sách chủ trọ</span>
        </Link>

        {/* Master Card Hồ sơ chủ trọ */}
        <section className="bg-stay-card-bg rounded-2xl border border-stay-border p-5 sm:p-7 space-y-6 shadow-xs">
          {landlord.hasBadWarning && (
            <BadWarningBadge
              hasWarning={landlord.hasBadWarning}
              warningCount={landlord.warningCount}
              warningNote={landlord.warningNote}
              variant="banner"
            />
          )}
          <div className="flex flex-col lg:flex-row lg:items-start justify-between gap-5">
            <div className="flex flex-col sm:flex-row items-start gap-4 min-w-0">
              <Avatar
                src={landlord.avatarUrl}
                size={72}
                className="bg-stay-primary-subtle text-stay-primary text-2xl font-semibold shrink-0"
              >
                {landlord.fullName?.charAt(0)?.toUpperCase() || 'C'}
              </Avatar>

              <div className="min-w-0 space-y-2">
                <div className="flex flex-wrap items-center gap-2.5">
                  <h1 className="text-xl sm:text-2xl font-semibold text-stay-text m-0">
                    {landlord.fullName}
                  </h1>
                  {landlord.verified && <VerifiedLandlordBadge size="md" showText />}
                  <BadWarningBadge
                    hasWarning={landlord.hasBadWarning}
                    warningCount={landlord.warningCount}
                    warningNote={landlord.warningNote}
                  />
                </div>

                <div className="flex flex-wrap items-center gap-x-5 gap-y-1.5 text-[13px] text-stay-text-secondary">
                  {joinedLabel && (
                    <span className="inline-flex items-center gap-1.5">
                      <Calendar className="w-3.5 h-3.5 text-stay-text-muted" />
                      Tham gia từ {joinedLabel}
                    </span>
                  )}
                  {landlord.areas && landlord.areas.length > 0 && (
                    <span className="inline-flex items-center gap-1.5">
                      <MapPin className="w-3.5 h-3.5 text-stay-text-muted shrink-0" />
                      <span>Khu vực: {landlord.areas.join(', ')}</span>
                    </span>
                  )}
                </div>

                {landlord.bio?.trim() && (
                  <p className="text-[14px] text-stay-text leading-relaxed max-w-2xl whitespace-pre-line pt-1 mb-0">
                    {landlord.bio.trim()}
                  </p>
                )}
              </div>
            </div>

            {/* Liên hệ & Báo xấu */}
            <div className="flex flex-wrap items-center gap-2.5 shrink-0">
              {landlord.phone && (
                <>
                  <a
                    href={`tel:${landlord.phone.replace(/\D/g, '')}`}
                    className="h-9 px-4 rounded-lg text-[14px] font-medium bg-stay-primary hover:bg-stay-primary-hover text-white transition-colors inline-flex items-center gap-1.5"
                  >
                    <Phone className="w-4 h-4" />
                    <span className="tabular-nums">{landlord.phone}</span>
                  </a>
                  <button
                    type="button"
                    onClick={handleCopyPhone}
                    className="h-9 px-3.5 rounded-lg text-[14px] font-medium border border-stay-border bg-stay-card-bg text-stay-text hover:bg-stay-bg-app transition-colors inline-flex items-center gap-1.5 cursor-pointer"
                  >
                    <Copy className="w-3.5 h-3.5" />
                    <span>{copied ? 'Đã sao chép' : 'Sao chép SĐT'}</span>
                  </button>
                </>
              )}

              {canReportLandlord && (
                <button
                  type="button"
                  onClick={handleStartChat}
                  className="h-9 px-3.5 rounded-lg text-[14px] font-medium border border-stay-primary bg-stay-primary-subtle/50 text-stay-primary hover:bg-stay-primary-subtle transition-colors inline-flex items-center gap-1.5 cursor-pointer"
                >
                  <MessageSquare className="w-4 h-4" />
                  <span>Nhắn tin</span>
                </button>
              )}

              {canReportLandlord && (
                <button
                  type="button"
                  onClick={handleOpenReport}
                  className="h-9 px-3 rounded-lg text-[13px] font-medium text-stay-text-secondary hover:text-red-500 hover:bg-stay-bg-app transition-colors inline-flex items-center gap-1.5 cursor-pointer"
                >
                  <Flag className="w-3.5 h-3.5" />
                  <span>Báo xấu</span>
                </button>
              )}
            </div>
          </div>

          {/* Key metrics strip */}
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-4 sm:gap-0 sm:divide-x sm:divide-stay-border-subtle pt-5 border-t border-stay-border-subtle">
            <div className="sm:pr-6">
              <p className="text-xs text-stay-text-secondary m-0">Phòng đang cho thuê</p>
              <p className="text-lg font-semibold text-stay-text mt-0.5 mb-0 tabular-nums">
                {landlord.availableRoomsCount} phòng
              </p>
            </div>
            <div className="sm:px-6">
              <p className="text-xs text-stay-text-secondary m-0">Khu nhà quản lý</p>
              <p className="text-lg font-semibold text-stay-text mt-0.5 mb-0 tabular-nums">
                {landlord.buildingCount} khu nhà
              </p>
            </div>
            <div className="sm:pl-6">
              <p className="text-xs text-stay-text-secondary m-0">Trạng thái tài khoản</p>
              <p className="text-lg font-semibold text-stay-text mt-0.5 mb-0">
                {landlord.verified ? 'Đã xác minh danh tính' : 'Đang hoạt động'}
              </p>
            </div>
          </div>
        </section>

        {/* Danh sách phòng đang cho thuê */}
        <section className="space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="text-lg font-semibold text-stay-text m-0">
              Phòng đang cho thuê ({rooms.length})
            </h2>
          </div>

          {rooms.length > 0 ? (
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-5">
              {rooms.map((room) => (
                <RoomCard key={room.id} room={room} />
              ))}
            </div>
          ) : (
            <div className="bg-stay-card-bg border border-stay-border rounded-xl py-12 px-4 text-center">
              <p className="text-[14px] text-stay-text-secondary m-0">
                Chủ trọ hiện chưa có phòng trống nào đang mở cho thuê.
              </p>
            </div>
          )}
        </section>
      </div>

      {canReportLandlord && (
        <ReportLandlordModal
          open={reportModalOpen}
          onCancel={() => setReportModalOpen(false)}
          landlordId={landlord.id}
          landlordName={landlord.fullName}
          landlordPhone={landlord.phone}
        />
      )}
    </div>
  );
};
