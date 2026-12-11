import React, { useState, useEffect, useCallback } from 'react';
import { Link } from 'react-router-dom';
import { Input, Select, Pagination, Empty } from 'antd';
import { Avatar } from 'antd';
import { Search, MapPin, Phone } from 'lucide-react';
import { VerifiedLandlordBadge } from '@/shared/components/VerifiedLandlordBadge';
import { BadWarningBadge } from '@/shared/components';
import { publicLandlordService, PublicLandlord } from '../services/publicLandlordService';

const PAGE_SIZE = 12;

const VERIFY_FILTER_OPTIONS = [
  { value: 'ALL', label: 'Tất cả chủ trọ' },
  { value: 'VERIFIED', label: 'Đã xác minh' },
];

const formatJoinedYear = (iso?: string): string | null => {
  if (!iso) return null;
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) return null;
  return String(date.getFullYear());
};

export const LandlordDirectoryPage: React.FC = () => {
  const [keyword, setKeyword] = useState('');
  const [debouncedKeyword, setDebouncedKeyword] = useState('');
  const [verifyFilter, setVerifyFilter] = useState<'ALL' | 'VERIFIED'>('ALL');
  const [page, setPage] = useState(0);

  const [landlords, setLandlords] = useState<PublicLandlord[]>([]);
  const [totalElements, setTotalElements] = useState(0);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const timer = window.setTimeout(() => {
      setDebouncedKeyword(keyword.trim());
      setPage(0);
    }, 300);
    return () => window.clearTimeout(timer);
  }, [keyword]);

  const fetchLandlords = useCallback(async () => {
    setLoading(true);
    try {
      const res = await publicLandlordService.searchLandlords({
        keyword: debouncedKeyword || undefined,
        verifiedOnly: verifyFilter === 'VERIFIED',
        page,
        size: PAGE_SIZE,
      });
      setLandlords(res.items || []);
      setTotalElements(res.totalElements || 0);
    } catch {
      setLandlords([]);
      setTotalElements(0);
    } finally {
      setLoading(false);
    }
  }, [debouncedKeyword, verifyFilter, page]);

  useEffect(() => {
    fetchLandlords();
  }, [fetchLandlords]);

  const handleFilterChange = (val: 'ALL' | 'VERIFIED') => {
    setVerifyFilter(val);
    setPage(0);
  };

  return (
    <div className="min-h-[85vh] bg-stay-bg-app py-6 px-4 sm:px-6 lg:px-8">
      <div className="max-w-6xl mx-auto space-y-6">
        {/* Header + Filter inline */}
        <div className="flex flex-col md:flex-row md:items-end justify-between gap-4 pb-5 border-b border-stay-border">
          <div>
            <h1 className="text-xl sm:text-2xl font-semibold text-stay-text m-0">
              Tìm chủ trọ
            </h1>
          </div>

          <div className="flex flex-col sm:flex-row items-stretch sm:items-center gap-2.5">
            <Input
              value={keyword}
              onChange={(e) => setKeyword(e.target.value)}
              placeholder="Tìm theo tên hoặc số điện thoại..."
              prefix={<Search className="w-4 h-4 text-stay-text-muted" />}
              allowClear
              className="h-9 sm:w-64"
            />
            <Select
              value={verifyFilter}
              onChange={handleFilterChange}
              options={VERIFY_FILTER_OPTIONS}
              className="h-9 sm:w-44"
            />
          </div>
        </div>

        {/* Grid danh sách chủ trọ */}
        {loading ? (
          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
            {Array.from({ length: 6 }).map((_, idx) => (
              <div
                key={idx}
                className="bg-stay-card-bg border border-stay-border rounded-xl p-5 animate-pulse space-y-4"
              >
                <div className="flex items-center gap-3.5">
                  <div className="w-12 h-12 rounded-full bg-stay-border-subtle shrink-0" />
                  <div className="flex-1 space-y-2">
                    <div className="h-4 w-2/3 bg-stay-border-subtle rounded" />
                    <div className="h-3 w-1/2 bg-stay-border-subtle rounded" />
                  </div>
                </div>
                <div className="h-3 w-full bg-stay-border-subtle rounded" />
                <div className="pt-3 border-t border-stay-border-subtle flex justify-between">
                  <div className="h-3 w-1/3 bg-stay-border-subtle rounded" />
                  <div className="h-3 w-1/4 bg-stay-border-subtle rounded" />
                </div>
              </div>
            ))}
          </div>
        ) : landlords.length === 0 ? (
          <div className="bg-stay-card-bg border border-stay-border rounded-xl py-14 px-4">
            <Empty
              description={
                <span className="text-stay-text-secondary text-[14px]">
                  Không tìm thấy chủ trọ phù hợp với điều kiện tìm kiếm.
                </span>
              }
            />
          </div>
        ) : (
          <>
            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
              {landlords.map((item) => {
                const joinedYear = formatJoinedYear(item.joinedAt);
                const firstArea = item.areas && item.areas.length > 0 ? item.areas[0] : null;

                return (
                  <Link
                    key={item.id}
                    to={`/landlords/${item.id}`}
                    className="group flex flex-col justify-between bg-stay-card-bg border border-stay-border hover:border-stay-primary/70 rounded-xl p-5 transition-colors"
                  >
                    <div>
                      <div className="flex items-start gap-3.5">
                        <Avatar
                          src={item.avatarUrl}
                          size={48}
                          className="bg-stay-primary-subtle text-stay-primary font-medium shrink-0"
                        >
                          {item.fullName?.charAt(0)?.toUpperCase() || 'C'}
                        </Avatar>

                        <div className="min-w-0 flex-1">
                          <div className="flex items-center gap-1.5 flex-wrap">
                            <h2 className="text-[15px] font-semibold text-stay-text group-hover:text-stay-primary transition-colors truncate m-0">
                              {item.fullName}
                            </h2>
                            {item.verified && (
                              <VerifiedLandlordBadge size="sm" showText={false} className="shrink-0" />
                            )}
                            <BadWarningBadge
                              hasWarning={item.hasBadWarning}
                              warningCount={item.warningCount}
                              warningNote={item.warningNote}
                            />
                          </div>

                          <div className="mt-1 flex items-center gap-2 text-[13px] text-stay-text-secondary">
                            {item.phone ? (
                              <span className="inline-flex items-center gap-1 tabular-nums">
                                <Phone className="w-3.5 h-3.5 text-stay-text-muted shrink-0" />
                                {item.phone}
                              </span>
                            ) : joinedYear ? (
                              <span>Tham gia từ {joinedYear}</span>
                            ) : (
                              <span>Chủ trọ</span>
                            )}
                          </div>
                        </div>
                      </div>

                      {item.bio?.trim() && (
                        <p className="mt-3 mb-0 text-[13px] text-stay-text-secondary line-clamp-2 leading-relaxed">
                          {item.bio.trim()}
                        </p>
                      )}
                    </div>

                    <div className="mt-4 pt-3.5 border-t border-stay-border-subtle flex items-center justify-between gap-3 text-[13px]">
                      <span className="text-stay-text font-medium whitespace-nowrap">
                        {item.availableRoomsCount} phòng trống
                        <span className="text-stay-text-muted font-normal">
                          {' '}· {item.buildingCount} khu nhà
                        </span>
                      </span>

                      {firstArea && (
                        <span className="inline-flex items-center gap-1 text-stay-text-muted truncate">
                          <MapPin className="w-3.5 h-3.5 shrink-0" />
                          <span className="truncate">{firstArea}</span>
                        </span>
                      )}
                    </div>
                  </Link>
                );
              })}
            </div>

            {totalElements > PAGE_SIZE && (
              <div className="flex justify-center pt-2">
                <Pagination
                  current={page + 1}
                  pageSize={PAGE_SIZE}
                  total={totalElements}
                  onChange={(nextPage) => setPage(nextPage - 1)}
                  showSizeChanger={false}
                />
              </div>
            )}
          </>
        )}
      </div>
    </div>
  );
};
