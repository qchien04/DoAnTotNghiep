import React, { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { Avatar } from 'antd';
import { ArrowLeft, Calendar, Users } from 'lucide-react';
import { Button, Skeleton } from '@/shared/components';
import { RoommatePostCard } from '../components/RoommatePostCard';
import { publicTenantService, PublicTenant } from '../services/publicTenantService';

const formatJoinedMonth = (iso?: string): string | null => {
  if (!iso) return null;
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) return null;
  const month = String(date.getMonth() + 1).padStart(2, '0');
  return `${month}/${date.getFullYear()}`;
};

const getGenderLabel = (gender?: PublicTenant['gender']): string => {
  if (gender === 'MALE') return 'Nam';
  if (gender === 'FEMALE') return 'Nữ';
  if (gender === 'OTHER') return 'Khác';
  return 'Chưa cập nhật';
};

const getPreferenceLabel = (pref?: PublicTenant['genderPreference']): string => {
  if (pref === 'MALE_ONLY') return 'Ưu tiên bạn nam';
  if (pref === 'FEMALE_ONLY') return 'Ưu tiên bạn nữ';
  return 'Không yêu cầu giới tính';
};

export const TenantPublicProfilePage: React.FC = () => {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();

  const [tenant, setTenant] = useState<PublicTenant | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    let active = true;
    const fetchProfile = async () => {
      if (!id) {
        setLoading(false);
        return;
      }
      setLoading(true);
      try {
        const data = await publicTenantService.getTenantProfile(id);
        if (active) {
          setTenant(data);
        }
      } catch {
        if (active) {
          setTenant(null);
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

  if (!tenant) {
    return (
      <div className="min-h-[85vh] bg-stay-bg-app py-16 px-4 flex items-center justify-center">
        <div className="bg-stay-card-bg rounded-xl border border-stay-border p-8 text-center max-w-md space-y-4">
          <h2 className="text-lg font-semibold text-stay-text m-0">
            Không tìm thấy hồ sơ người thuê
          </h2>
          <p className="text-[14px] text-stay-text-secondary m-0">
            Tài khoản người thuê này không tồn tại hoặc hiện không còn hoạt động công khai.
          </p>
          <Button variant="primary" size="sm" onClick={() => navigate('/roommates')}>
            Quay lại tìm bạn ở ghép
          </Button>
        </div>
      </div>
    );
  }

  const joinedLabel = formatJoinedMonth(tenant.joinedAt);
  const posts = tenant.posts || [];
  const habitSummary = [
    tenant.smokes ? 'Có hút thuốc' : 'Không hút thuốc',
    tenant.hasPet ? 'Có nuôi thú cưng' : 'Không nuôi thú cưng',
  ].join(' · ');

  return (
    <div className="min-h-[85vh] bg-stay-bg-app py-6 px-4 sm:px-6 lg:px-8">
      <div className="max-w-6xl mx-auto space-y-6">
        <Link
          to="/roommates"
          className="inline-flex items-center gap-1.5 text-[14px] text-stay-text-secondary hover:text-stay-primary transition-colors"
        >
          <ArrowLeft className="w-4 h-4" />
          <span>Tìm bạn ở ghép</span>
        </Link>

        {/* Master Card Hồ sơ công khai người thuê */}
        <section className="bg-stay-card-bg rounded-2xl border border-stay-border p-5 sm:p-7 space-y-6 shadow-xs">
          <div className="flex flex-col sm:flex-row items-start gap-4 min-w-0">
            <Avatar
              src={tenant.avatarUrl}
              size={72}
              className="bg-stay-primary-subtle text-stay-primary text-2xl font-semibold shrink-0"
            >
              {tenant.fullName?.charAt(0)?.toUpperCase() || 'U'}
            </Avatar>

            <div className="min-w-0 space-y-2">
              <div className="flex flex-wrap items-center gap-2.5">
                <h1 className="text-xl sm:text-2xl font-semibold text-stay-text m-0">
                  {tenant.fullName}
                </h1>
                <span className="inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-medium bg-stay-primary-subtle text-stay-primary">
                  Người thuê
                </span>
              </div>

              <div className="flex flex-wrap items-center gap-x-5 gap-y-1.5 text-[13px] text-stay-text-secondary">
                {joinedLabel && (
                  <span className="inline-flex items-center gap-1.5">
                    <Calendar className="w-3.5 h-3.5 text-stay-text-muted" />
                    Tham gia từ {joinedLabel}
                  </span>
                )}
                <span className="inline-flex items-center gap-1.5">
                  <Users className="w-3.5 h-3.5 text-stay-text-muted shrink-0" />
                  <span>{getPreferenceLabel(tenant.genderPreference)}</span>
                </span>
              </div>

              {tenant.bio?.trim() && (
                <p className="text-[14px] text-stay-text leading-relaxed max-w-2xl whitespace-pre-line pt-1 mb-0">
                  {tenant.bio.trim()}
                </p>
              )}
            </div>
          </div>

          {/* Key metrics strip */}
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-4 sm:gap-0 sm:divide-x sm:divide-stay-border-subtle pt-5 border-t border-stay-border-subtle">
            <div className="sm:pr-6">
              <p className="text-xs text-stay-text-secondary m-0">Tin tìm bạn đang mở</p>
              <p className="text-lg font-semibold text-stay-text mt-0.5 mb-0 tabular-nums">
                {tenant.openPostsCount} bài đăng
              </p>
            </div>
            <div className="sm:px-6">
              <p className="text-xs text-stay-text-secondary m-0">Giới tính</p>
              <p className="text-lg font-semibold text-stay-text mt-0.5 mb-0">
                {getGenderLabel(tenant.gender)}
              </p>
            </div>
            <div className="sm:pl-6">
              <p className="text-xs text-stay-text-secondary m-0">Thói quen sinh hoạt</p>
              <p className="text-lg font-semibold text-stay-text mt-0.5 mb-0">
                {habitSummary}
              </p>
            </div>
          </div>
        </section>

        {/* Danh sách bài đăng tìm bạn ở ghép đang mở */}
        <section className="space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="text-lg font-semibold text-stay-text m-0">
              Bài đăng tìm bạn ở ghép ({posts.length})
            </h2>
          </div>

          {posts.length > 0 ? (
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-5">
              {posts.map((post) => (
                <RoommatePostCard key={post.id} post={post} />
              ))}
            </div>
          ) : (
            <div className="bg-stay-card-bg border border-stay-border rounded-xl py-12 px-4 text-center">
              <p className="text-[14px] text-stay-text-secondary m-0">
                Người thuê này hiện chưa có bài đăng tìm bạn ở ghép nào đang mở.
              </p>
            </div>
          )}
        </section>
      </div>
    </div>
  );
};
