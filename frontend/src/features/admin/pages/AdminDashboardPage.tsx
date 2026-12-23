import React from 'react';
import { useAdminAnalytics } from '@/shared/hooks';
import {
  Card,
  Button,
  Table,
  Skeleton,
} from '@/shared/components';
import {
  Users,
  Building2,
  Sparkles,
  TrendingUp,
  MapPin,
  FileSpreadsheet,
  CheckCircle,
  Home,
} from 'lucide-react';
import { message } from 'antd';

export const AdminDashboardPage: React.FC = () => {
  const { analytics, isLoading, refetch } = useAdminAnalytics();

  const handleExport = () => {
    if (!analytics) return;

    const escapeCsv = (value: string | number) => {
      const str = String(value ?? '');
      return /[",\n]/.test(str) ? `"${str.replace(/"/g, '""')}"` : str;
    };

    const lines: string[] = [
      'BÁO CÁO THỐNG KÊ TOÀN SÀN ROOMI',
      `Ngày xuất,${new Date().toLocaleDateString('vi-VN')}`,
      '',
      'CHỈ SỐ TỔNG QUAN,GIÁ TRỊ',
      `Tổng người dùng,${analytics.totalUsers}`,
      `Người dùng mới tháng này,${analytics.newUsersThisMonth}`,
      `Tổng tòa nhà / khu trọ,${analytics.totalBuildings}`,
      `Chủ nhà đã xác thực,${analytics.totalLandlords}`,
      `Tổng bài đăng ở ghép,${analytics.totalRoommatePosts}`,
      `Bài đăng mới tháng này,${analytics.newPostsThisMonth}`,
      `Tỷ lệ ghép thành công (%),${analytics.successfulMatchRate}`,
      `Số nhóm chốt thành công,${analytics.successfulGroupsCount}`,
      '',
      'TĂNG TRƯỞNG THEO THÁNG,NGƯỜI DÙNG MỚI,GHÉP PHÒNG THÀNH CÔNG',
      ...(analytics.monthlyGrowthTrend || []).map(
        (m: { month: string; users: number; successfulMatches: number }) =>
          `${escapeCsv(m.month)},${m.users},${m.successfulMatches}`,
      ),
      '',
      'KHU VỰC NHU CẦU CAO,THÀNH PHỐ,SỐ BÀI ĐĂNG,THỊ PHẦN (%)',
      ...(analytics.topAreas || []).map(
        (a: { district: string; city: string; postCount: number; percentage: number }) =>
          `${escapeCsv(a.district)},${escapeCsv(a.city)},${a.postCount},${a.percentage}`,
      ),
    ];

    const blob = new Blob(['\uFEFF' + lines.join('\n')], {
      type: 'text/csv;charset=utf-8;',
    });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = `roomi-admin-report-${new Date().toISOString().slice(0, 10)}.csv`;
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
    URL.revokeObjectURL(url);

    message.success('Đã xuất file báo cáo CSV thành công!');
  };

  if (isLoading || !analytics) {
    return (
      <div className="space-y-6">
        <Skeleton active paragraph={{ rows: 10 }} />
      </div>
    );
  }

  const topAreaColumns = [
    {
      title: 'Khu vực / Quận Huyện',
      dataIndex: 'district',
      key: 'district',
      render: (val: string, r: any) => (
        <span className="font-bold text-stay-text flex items-center gap-1.5">
          <MapPin className="w-4 h-4 text-stay-primary" />
          {val}, {r.city}
        </span>
      ),
    },
    {
      title: 'Số lượng bài đăng',
      dataIndex: 'postCount',
      key: 'postCount',
      render: (val: number) => <span className="font-semibold text-stay-primary">{val} bài</span>,
    },
    {
      title: 'Thị phần nhu cầu',
      dataIndex: 'percentage',
      key: 'percentage',
      render: (val: number) => (
        <div className="flex items-center gap-2">
          <div className="w-24 h-2 rounded-full bg-stay-bg overflow-hidden border border-stay-border">
            <div
              style={{ width: `${val}%` }}
              className="h-full bg-stay-primary rounded-full"
            />
          </div>
          <span className="text-sm font-semibold text-stay-text">{val}%</span>
        </div>
      ),
    },
  ];

  return (
    <div className="space-y-8">
      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-xl sm:text-2xl font-semibold text-stay-text">
            Thống Kê & Phân Tích Toàn Sàn
          </h1>
          <p className="text-sm text-stay-text-secondary mt-1">
            Theo dõi tốc độ tăng trưởng người dùng, hiệu quả ghép phòng và các khu vực có nhu cầu cao.
          </p>
        </div>

        <div className="flex items-center gap-2">
          <Button variant="outline" onClick={() => refetch()}>
            Làm mới
          </Button>
          <Button
            variant="primary"
            icon={<FileSpreadsheet className="w-4 h-4" />}
            onClick={handleExport}
            className="font-medium"
          >
            Xuất Báo Cáo
          </Button>
        </div>
      </div>

      {/* KPI Cards Grid */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        {/* Total Users */}
        <div className="p-5 rounded-xl bg-stay-card-bg border border-stay-border">
          <div className="flex items-center justify-between mb-3">
            <span className="text-sm font-medium text-stay-text-secondary">
              Tổng người dùng
            </span>
            <Users className="w-5 h-5 text-stay-primary" />
          </div>
          <p className="text-2xl font-bold text-stay-text">
            {analytics.totalUsers.toLocaleString()}
          </p>
          <p className="text-xs text-stay-text-secondary mt-2 flex items-center gap-1">
            <TrendingUp className="w-3.5 h-3.5 text-stay-primary" /> +{analytics.newUsersThisMonth} đăng ký tháng này
          </p>
        </div>

        {/* Total Buildings */}
        <div className="p-5 rounded-xl bg-stay-card-bg border border-stay-border">
          <div className="flex items-center justify-between mb-3">
            <span className="text-sm font-medium text-stay-text-secondary">
              Tòa nhà / Khu trọ
            </span>
            <Building2 className="w-5 h-5 text-stay-primary" />
          </div>
          <p className="text-2xl font-bold text-stay-text">
            {analytics.totalBuildings}
          </p>
          <p className="text-xs text-stay-text-secondary mt-2">
            Từ {analytics.totalLandlords} chủ nhà đã xác thực
          </p>
        </div>

        {/* Roommate Posts */}
        <div className="p-5 rounded-xl bg-stay-card-bg border border-stay-border">
          <div className="flex items-center justify-between mb-3">
            <span className="text-sm font-medium text-stay-text-secondary">
              Bài đăng ở ghép
            </span>
            <Home className="w-5 h-5 text-stay-primary" />
          </div>
          <p className="text-2xl font-bold text-stay-text">
            {analytics.totalRoommatePosts}
          </p>
          <p className="text-xs text-stay-text-secondary mt-2">
            +{analytics.newPostsThisMonth} bài đăng mới tháng này
          </p>
        </div>

        {/* Matching Rate */}
        <div className="p-5 rounded-xl bg-stay-card-bg border border-stay-border">
          <div className="flex items-center justify-between mb-3">
            <span className="text-sm font-medium text-stay-text-secondary">
              Tỷ lệ ghép thành công
            </span>
            <Sparkles className="w-5 h-5 text-stay-primary" />
          </div>
          <p className="text-2xl font-bold text-stay-text">
            {analytics.successfulMatchRate}%
          </p>
          <p className="text-xs text-stay-text-secondary mt-2 flex items-center gap-1">
            <CheckCircle className="w-3.5 h-3.5 text-stay-primary" /> {analytics.successfulGroupsCount} nhóm đã chốt thành công
          </p>
        </div>
      </div>

      {/* Growth Trend Bar Chart */}
      <div className="p-6 rounded-xl bg-stay-card-bg border border-stay-border space-y-4">
        <h2 className="text-base font-semibold text-stay-text flex items-center gap-2">
          <TrendingUp className="w-5 h-5 text-stay-primary" />
          Xu Hướng Tăng Trưởng Toàn Sàn (6 Tháng Gần Nhất)
        </h2>

        <div className="h-64 flex items-end justify-between gap-4 sm:gap-6 pt-4 px-2 sm:px-4 border-b border-stay-border">
          {(() => {
            const trendItems = analytics.monthlyGrowthTrend || [];
            const maxTrend = Math.max(
              1,
              ...trendItems.flatMap((i: any) => [Number(i.users) || 0, Number(i.successfulMatches) || 0])
            );
            return trendItems.map((item: any) => {
              const users = Number(item.users) || 0;
              const matches = Number(item.successfulMatches) || 0;
              const userHeight = users > 0 ? Math.max(8, Math.round((users / maxTrend) * 100)) : 2;
              const matchHeight = matches > 0 ? Math.max(8, Math.round((matches / maxTrend) * 100)) : 2;
              return (
                <div key={item.month} className="flex-1 h-full flex flex-col items-center justify-end gap-1.5 group">
                  <div className="text-xs font-medium text-stay-text-secondary tabular-nums text-center">
                    {users} / {matches}
                  </div>
                  <div className="flex-1 flex items-end gap-1.5 w-full justify-center min-h-0">
                    <div
                      style={{ height: `${userHeight}%` }}
                      className={`w-5 rounded-t-lg transition-all cursor-pointer ${
                        users > 0 ? 'bg-stay-primary group-hover:brightness-110' : 'bg-stay-border'
                      }`}
                      title={`Người dùng mới: ${users}`}
                    />
                    <div
                      style={{ height: `${matchHeight}%` }}
                      className={`w-5 rounded-t-lg transition-all cursor-pointer ${
                        matches > 0 ? 'bg-emerald-500/80 group-hover:brightness-110' : 'bg-stay-border'
                      }`}
                      title={`Ghép thành công: ${matches}`}
                    />
                  </div>
                  <span className="text-sm font-semibold text-stay-text pb-1">{item.month}</span>
                </div>
              );
            });
          })()}
        </div>

        <div className="flex items-center justify-center gap-6 text-sm text-stay-text-secondary pt-2">
          <div className="flex items-center gap-2">
            <span className="w-3 h-3 rounded-sm bg-stay-primary" />
            <span>Người dùng mới</span>
          </div>
          <div className="flex items-center gap-2">
            <span className="w-3 h-3 rounded-sm bg-emerald-500/80" />
            <span>Ghép phòng thành công</span>
          </div>
        </div>
      </div>

      {/* Top Demand Areas Table */}
      <Card>
        <div className="p-6 border-b border-stay-border flex items-center justify-between">
          <div>
            <h3 className="text-base font-bold text-stay-text flex items-center gap-2">
              <MapPin className="w-5 h-5 text-stay-primary" />
              Khu Vực Có Nhu Cầu Tìm Phòng & Ở Ghép Cao Nhất
            </h3>
            <p className="text-sm text-stay-text-secondary mt-0.5">
              Dữ liệu phân tích dựa trên lượng tìm kiếm và bài đăng của sinh viên và người đi làm.
            </p>
          </div>
        </div>

        <div className="p-6">
          <Table
            dataSource={analytics.topAreas}
            columns={topAreaColumns}
            rowKey="district"
            pagination={false}
            className="overflow-x-auto"
          />
        </div>
      </Card>
    </div>
  );
};
