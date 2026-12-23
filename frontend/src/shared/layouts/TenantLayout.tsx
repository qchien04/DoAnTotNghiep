import React, { useState } from 'react';
import { Outlet, Link, useLocation } from 'react-router-dom';
import {
  Home,
  Receipt,
  Wrench,
  Flag,
  Users,
  MessageSquare,
  LogOut,
  User,
} from 'lucide-react';
import { useAuthStore } from '@/stores/useAuthStore';
import {
  ThemeSwitcher,
  RoomiLogo,
  Sidebar,
  NotificationDropdown,
  type MenuItemType,
} from '@/shared/components';
import { Avatar, Dropdown } from 'antd';

export const TenantLayout: React.FC = () => {
  const [collapsed, setCollapsed] = useState(false);
  const location = useLocation();
  const { user, logout } = useAuthStore();

  const tenantMenuItems: MenuItemType[] = [
    {
      key: '/tenant/contracts',
      icon: <Home className="w-4 h-4 shrink-0" />,
      label: <Link to="/tenant/contracts">Hợp đồng thuê</Link>,
    },
    {
      key: '/tenant/bills',
      icon: <Receipt className="w-4 h-4 shrink-0" />,
      label: <Link to="/tenant/bills">Quản lý Hóa đơn</Link>,
    },
    {
      key: '/tenant/complaints',
      icon: <Wrench className="w-4 h-4 shrink-0" />,
      label: <Link to="/tenant/complaints">Khiếu nại & Báo hỏng</Link>,
    },
    {
      key: '/tenant/reports',
      icon: <Flag className="w-4 h-4 shrink-0" />,
      label: <Link to="/tenant/reports">Tố cáo vi phạm</Link>,
    },
    {
      key: '/tenant/posts',
      icon: <Users className="w-4 h-4 shrink-0" />,
      label: <Link to="/tenant/posts">Bài đăng ở ghép</Link>,
    },
    {
      key: '/tenant/chat',
      icon: <MessageSquare className="w-4 h-4 shrink-0" />,
      label: <Link to="/tenant/chat">Tin nhắn</Link>,
    },
    {
      key: '/tenant/profile',
      icon: <User className="w-4 h-4 shrink-0" />,
      label: <Link to="/tenant/profile">Hồ sơ cá nhân</Link>,
    },
  ];

  // Determine current active key
  const currentKey =
    tenantMenuItems.find(
      (item) =>
        item &&
        'key' in item &&
        typeof item.key === 'string' &&
        location.pathname.startsWith(item.key)
    )?.key as string || '/tenant/contracts';

  const getPageTitle = (path: string) => {
    if (path.startsWith('/tenant/contracts')) return 'Hợp đồng thuê phòng';
    if (path.startsWith('/tenant/bills')) return 'Hóa đơn tiền phòng';
    if (path.startsWith('/tenant/complaints')) return 'Khiếu nại & Báo hỏng';
    if (path.startsWith('/tenant/reports')) return 'Tố cáo vi phạm';
    if (path.startsWith('/tenant/posts') || path.startsWith('/tenant/my-posts')) return 'Bài đăng ở ghép của tôi';
    if (path.startsWith('/tenant/chat')) return 'Tin nhắn';
    if (path.startsWith('/tenant/notifications')) return 'Thông báo';
    if (path.startsWith('/tenant/profile')) return 'Hồ sơ cá nhân';
    return 'Không gian người thuê';
  };
  const pageTitle = getPageTitle(location.pathname);

  const userMenuItems = [
    {
      key: 'logout',
      icon: <LogOut className="w-4 h-4 text-red-500" />,
      label: <span className="text-red-500 font-medium">Đăng xuất</span>,
      onClick: () => logout(),
    },
  ];

  return (
    <div className="h-screen flex overflow-hidden bg-stay-bg-app text-stay-text">
      {/* Shared Sidebar */}
      <Sidebar
        collapsed={collapsed}
        onCollapse={setCollapsed}
        collapsible={true}
        width={260}
        collapsedWidth={80}
        menuItems={tenantMenuItems}
        selectedKey={currentKey}
        className="h-full shrink-0 z-30"
        header={
          !collapsed ? (
            <Link to="/" className="w-full flex items-center justify-center py-1">
              <RoomiLogo size="md" />
            </Link>
          ) : (
            <div className="w-full flex items-center justify-center py-1">
              <Home className="w-7 h-7 text-stay-primary" />
            </div>
          )
        }
      />

      {/* Main Content Area */}
      <div className="flex-1 flex flex-col min-w-0 h-full overflow-y-auto">
        {/* Topbar */}
        <header className="sticky top-0 z-20 h-16 shrink-0 bg-stay-card-bg/90 backdrop-blur border-b border-stay-border px-5 flex items-center justify-between transition-colors">
          <div className="flex items-center gap-2">
            <h1 className="text-base font-semibold text-stay-text">
              {pageTitle}
            </h1>
          </div>

          <div className="flex items-center gap-3">
            <ThemeSwitcher />

            <NotificationDropdown
              viewAllLink="/tenant/notifications"
              viewAllText="Xem tất cả thông báo"
            />

            <Dropdown menu={{ items: userMenuItems }} trigger={['click']} placement="bottomRight">
              <div className="flex items-center gap-2 cursor-pointer p-1.5 pl-2.5 rounded-xl border border-stay-border hover:bg-stay-bg-app transition-colors">
                <Avatar
                  size={32}
                  style={{ backgroundColor: 'var(--stay-primary)', color: '#fff' }}
                >
                  {(user?.fullName || user?.username || 'T').charAt(0).toUpperCase()}
                </Avatar>
                <div className="text-left hidden md:block leading-tight">
                  <p className="text-sm font-medium text-stay-text truncate max-w-[120px]">
                    {user?.fullName || user?.username || 'Người thuê'}
                  </p>
                  <p className="text-xs text-stay-primary font-medium">Người thuê</p>
                </div>
              </div>
            </Dropdown>
          </div>
        </header>

        {/* Page Outlet */}
        <main className="flex-1 px-5 py-4 w-full flex flex-col min-h-0">
          <Outlet />
        </main>
      </div>
    </div>
  );
};
