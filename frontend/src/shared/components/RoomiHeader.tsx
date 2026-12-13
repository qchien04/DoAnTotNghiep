import React, { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { Dropdown, Drawer } from 'antd';
import type { MenuProps } from 'antd';
import { RoomiLogo } from './RoomiLogo';
import {
  Compass,
  Users,
  UserSearch,
  Menu,
  User,
  LogOut,
  Building2,
  Shield,
  PlusCircle,
  Home,
  ChevronDown,
  MessageSquare,
} from 'lucide-react';
import { useAuthStore } from '@/stores/useAuthStore';
import { useFloatingChatStore } from '@/stores/useFloatingChatStore';
import { ThemeSwitcher } from './ThemeSwitcher';
import { NotificationDropdown } from './ui/NotificationDropdown';

export const RoomiHeader: React.FC = () => {
  const [drawerOpen, setDrawerOpen] = useState(false);
  const location = useLocation();
  const navigate = useNavigate();
  const { isAuthenticated, user, logout } = useAuthStore();

  const role = user?.role;

  // Cấu hình thông tin portal phù hợp với vai trò
  const adminMeta = (() => {
    if (!isAuthenticated) {
      return {
        label: 'Kênh quản lý',
        path: '/login',
        icon: Building2,
        active: false,
      };
    }
    if (role === 'ROLE_ADMIN') {
      return {
        label: 'Quản trị hệ thống',
        path: '/admin',
        icon: Shield,
        active: location.pathname.startsWith('/admin'),
      };
    }
    if (role === 'ROLE_LANDLORD') {
      return {
        label: 'Kênh chủ trọ',
        path: '/landlord',
        icon: Building2,
        active: location.pathname.startsWith('/landlord'),
      };
    }
    if (role === 'ROLE_TENANT') {
      return {
        label: 'Cổng người thuê',
        path: '/tenant',
        icon: Home,
        active: location.pathname.startsWith('/tenant'),
      };
    }
    return {
      label: 'Kênh quản lý',
      path: '/login',
      icon: Building2,
      active: false,
    };
  })();

  const isRoomActive = location.pathname.startsWith('/rooms');
  const isRoommateActive = location.pathname.startsWith('/roommates');
  const isLandlordDirectoryActive = location.pathname.startsWith('/landlords');

  const handleAdminNavigate = () => {
    navigate(adminMeta.path);
  };

  const userMenuItems: MenuProps['items'] = [
    {
      key: 'user-info',
      label: (
        <div className="px-1 py-1 min-w-[160px]">
          <p className="text-sm font-semibold text-stay-text truncate">
            {user?.fullName || user?.username || 'Người dùng'}
          </p>
          <p className="text-xs text-stay-text-secondary truncate">
            {user?.email || ''}
          </p>
          <span className="inline-block mt-1 px-1.5 py-0.5 text-xs font-medium rounded bg-stay-primary-subtle text-stay-primary">
            {role === 'ROLE_ADMIN'
              ? 'Quản trị viên'
              : role === 'ROLE_LANDLORD'
                ? 'Chủ trọ'
                : 'Người thuê'}
          </span>
        </div>
      ),
      disabled: true,
    },
    { type: 'divider' },
    {
      key: 'profile',
      icon: <User className="w-3.5 h-3.5 text-stay-text-secondary" />,
      label: <Link to="/profile">Hồ sơ cá nhân</Link>,
    },
    {
      key: 'chat',
      icon: <MessageSquare className="w-3.5 h-3.5 text-stay-text-secondary" />,
      label: 'Tin nhắn',
      onClick: () => useFloatingChatStore.getState().openList(),
    },
    { type: 'divider' },
    {
      key: 'logout',
      icon: <LogOut className="w-3.5 h-3.5 text-rose-500" />,
      danger: true,
      label: 'Đăng xuất',
      onClick: () => logout(),
    },
  ];

  return (
    <header className="sticky top-0 z-40 w-full bg-stay-card-bg/95 backdrop-blur-md border-b border-stay-border transition-colors">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 h-16 flex items-center justify-between">
        {/* Left: Brand Logo */}
        <div className="flex items-center gap-6 lg:gap-8">
          <Link to="/" className="flex items-center select-none shrink-0">
            <RoomiLogo size="md" />
          </Link>

          {/* Center Navigation - Exactly 3 Items: Tìm phòng, Bài đăng ở ghép, Trang quản trị */}
          <nav className="hidden md:flex items-center gap-1">
            {/* 1. Nút Tìm phòng */}
            <Link
              to="/rooms"
              className={`flex items-center gap-1.5 px-3.5 py-2 text-sm font-medium rounded-xl transition-colors ${isRoomActive
                ? 'text-stay-primary bg-stay-primary-subtle font-semibold'
                : 'text-stay-text hover:text-stay-primary hover:bg-stay-bg-app'
                }`}
            >
              <Compass className="w-4 h-4 shrink-0" />
              <span>Tìm phòng</span>
            </Link>

            {/* 2. Nút Bài đăng ở ghép */}
            <Link
              to="/roommates"
              className={`flex items-center gap-1.5 px-3.5 py-2 text-sm font-medium rounded-xl transition-colors ${isRoommateActive
                ? 'text-stay-primary bg-stay-primary-subtle font-semibold'
                : 'text-stay-text hover:text-stay-primary hover:bg-stay-bg-app'
                }`}
            >
              <Users className="w-4 h-4 shrink-0" />
              <span>Bài đăng ở ghép</span>
            </Link>

            {/* 3. Nút Tìm chủ trọ */}
            <Link
              to="/landlords"
              className={`flex items-center gap-1.5 px-3.5 py-2 text-sm font-medium rounded-xl transition-colors ${isLandlordDirectoryActive
                ? 'text-stay-primary bg-stay-primary-subtle font-semibold'
                : 'text-stay-text hover:text-stay-primary hover:bg-stay-bg-app'
                }`}
            >
              <UserSearch className="w-4 h-4 shrink-0" />
              <span>Tìm chủ trọ</span>
            </Link>

            {/* 3. Nút Quản lý theo vai trò */}
            <button
              type="button"
              onClick={handleAdminNavigate}
              className={`flex items-center gap-1.5 px-3.5 py-2 text-sm font-medium rounded-xl transition-colors cursor-pointer ${adminMeta.active
                ? 'text-stay-primary bg-stay-primary-subtle font-semibold'
                : 'text-stay-text hover:text-stay-primary hover:bg-stay-bg-app'
                }`}
            >
              <adminMeta.icon className="w-4 h-4 shrink-0" />
              <span>{adminMeta.label}</span>
            </button>

            {isAuthenticated && (
              <button
                type="button"
                onClick={() => {
                  setDrawerOpen(false);
                  useFloatingChatStore.getState().openList();
                }}
                className="w-full flex items-center gap-2 px-3 py-2.5 rounded-xl text-sm font-medium text-stay-text hover:bg-stay-bg-app transition-colors text-left cursor-pointer"
              >
                <MessageSquare className="w-4 h-4 shrink-0" />
                <span>Tin nhắn</span>
              </button>
            )}
          </nav>
        </div>

        {/* Right: Nút Đăng tin + Theme Switcher & Auth Info */}
        <div className="hidden sm:flex items-center gap-3">
          {/* Nút Đăng tin ngữ cảnh */}
          {role === 'ROLE_LANDLORD' && (
            <button
              onClick={() => navigate('/landlord/rooms?create=true')}
              className="inline-flex items-center gap-1.5 px-3.5 py-1.5 rounded-xl text-sm font-semibold bg-stay-primary hover:bg-stay-primary-hover text-white transition-colors shadow-xs cursor-pointer"
            >
              <PlusCircle className="w-4 h-4" />
              <span>Đăng phòng</span>
            </button>
          )}

          {role === 'ROLE_TENANT' && (
            <button
              onClick={() => navigate('/tenant/posts?create=true')}
              className="inline-flex items-center gap-1.5 px-3.5 py-1.5 rounded-xl text-sm font-semibold bg-stay-primary hover:bg-stay-primary-hover text-white transition-colors shadow-xs cursor-pointer"
            >
              <PlusCircle className="w-4 h-4" />
              <span>Đăng tin ở ghép</span>
            </button>
          )}

          {!isAuthenticated && (
            <Dropdown
              menu={{
                items: [
                  {
                    key: 'landlord-post',
                    icon: <Building2 className="w-4 h-4 text-stay-primary" />,
                    label: (
                      <div className="py-1">
                        <p className="font-semibold text-stay-text text-sm">Chủ trọ đăng phòng cho thuê</p>
                        <p className="text-xs text-stay-text-secondary">Đăng phòng trọ, chung cư mini tìm khách thuê</p>
                      </div>
                    ),
                    onClick: () => navigate('/login', { state: { from: { pathname: '/landlord/rooms?create=true' } } }),
                  },
                  {
                    key: 'tenant-post',
                    icon: <Users className="w-4 h-4 text-emerald-500" />,
                    label: (
                      <div className="py-1">
                        <p className="font-semibold text-stay-text text-sm">Người thuê đăng tin ở ghép</p>
                        <p className="text-xs text-stay-text-secondary">Tìm bạn cùng phòng, ghép nhóm thuê trọ</p>
                      </div>
                    ),
                    onClick: () => navigate('/login', { state: { from: { pathname: '/tenant/posts?create=true' } } }),
                  },
                ],
              }}
              trigger={['click']}
              placement="bottomRight"
            >
              <button className="inline-flex items-center gap-1.5 px-3.5 py-1.5 rounded-xl text-sm font-semibold bg-stay-primary hover:bg-stay-primary-hover text-white transition-colors shadow-xs cursor-pointer">
                <PlusCircle className="w-4 h-4" />
                <span>Đăng tin</span>
                <ChevronDown className="w-3.5 h-3.5 opacity-80" />
              </button>
            </Dropdown>
          )}

          <ThemeSwitcher />

          {isAuthenticated && user ? (
            <>
              <NotificationDropdown />
              <Dropdown menu={{ items: userMenuItems }} trigger={['click']} placement="bottomRight">
                <div className="flex items-center gap-2 cursor-pointer py-1.5 px-2 rounded-xl border border-stay-border hover:bg-stay-bg-app transition-colors">
                  <div className="w-7 h-7 rounded-lg bg-stay-primary text-white flex items-center justify-center font-bold select-none">
                    {(user.fullName || user.username || 'U').charAt(0).toUpperCase()}
                  </div>
                  <span className="font-semibold text-stay-text max-w-[120px] truncate">
                    {user.fullName || user.username}
                  </span>
                </div>
              </Dropdown>
            </>
          ) : (
            <Link
              to="/login"
              className="px-4 py-2 text-sm font-semibold rounded-xl bg-stay-primary hover:bg-stay-primary-hover text-white transition-colors shadow-xs"
            >
              Đăng nhập
            </Link>
          )}
        </div>

        {/* Mobile menu toggle */}
        <div className="flex sm:hidden items-center gap-2">
          <ThemeSwitcher compact />
          <button
            type="button"
            onClick={() => setDrawerOpen(true)}
            className="p-2 rounded-xl text-stay-text hover:bg-stay-bg-app transition-colors cursor-pointer"
            aria-label="Mở menu"
          >
            <Menu className="w-5 h-5" />
          </button>
        </div>
      </div>

      {/* Mobile Drawer (Tối giản) */}
      <Drawer
        title={<RoomiLogo size="sm" />}
        placement="right"
        open={drawerOpen}
        onClose={() => setDrawerOpen(false)}
        width={260}
        styles={{
          body: { backgroundColor: 'var(--stay-card-bg)', color: 'var(--stay-text)' },
          header: {
            backgroundColor: 'var(--stay-card-bg)',
            color: 'var(--stay-text)',
            borderBottom: '1px solid var(--stay-border)',
          },
        }}
      >
        <div className="space-y-4">
          {isAuthenticated && user && (
            <div className="p-3 rounded-xl bg-stay-bg-app border border-stay-border">
              <p className="text-sm font-semibold text-stay-text truncate">
                {user.fullName || user.username}
              </p>
              <p className="text-xs text-stay-text-secondary truncate">{user.email}</p>
            </div>
          )}

          <div className="space-y-1">
            <Link
              to="/rooms"
              onClick={() => setDrawerOpen(false)}
              className={`flex items-center gap-2 px-3 py-2.5 rounded-xl text-sm font-medium transition-colors ${isRoomActive
                ? 'bg-stay-primary-subtle text-stay-primary font-semibold'
                : 'text-stay-text hover:bg-stay-bg-app'
                }`}
            >
              <Compass className="w-4 h-4 shrink-0" />
              <span>Tìm phòng</span>
            </Link>

            <Link
              to="/roommates"
              onClick={() => setDrawerOpen(false)}
              className={`flex items-center gap-2 px-3 py-2.5 rounded-xl text-sm font-medium transition-colors ${isRoommateActive
                ? 'bg-stay-primary-subtle text-stay-primary font-semibold'
                : 'text-stay-text hover:bg-stay-bg-app'
                }`}
            >
              <Users className="w-4 h-4 shrink-0" />
              <span>Bài đăng ở ghép</span>
            </Link>

            <Link
              to="/landlords"
              onClick={() => setDrawerOpen(false)}
              className={`flex items-center gap-2 px-3 py-2.5 rounded-xl text-sm font-medium transition-colors ${isLandlordDirectoryActive
                ? 'bg-stay-primary-subtle text-stay-primary font-semibold'
                : 'text-stay-text hover:bg-stay-bg-app'
                }`}
            >
              <UserSearch className="w-4 h-4 shrink-0" />
              <span>Tìm chủ trọ</span>
            </Link>

            <button
              type="button"
              onClick={() => {
                setDrawerOpen(false);
                handleAdminNavigate();
              }}
              className={`w-full flex items-center gap-2 px-3 py-2.5 rounded-xl text-sm font-medium transition-colors text-left cursor-pointer ${adminMeta.active
                ? 'bg-stay-primary-subtle text-stay-primary font-semibold'
                : 'text-stay-text hover:bg-stay-bg-app'
                }`}
            >
              <adminMeta.icon className="w-4 h-4 shrink-0" />
              <span>{adminMeta.label}</span>
            </button>

            {isAuthenticated && (
              <button
                type="button"
                onClick={() => {
                  setDrawerOpen(false);
                  useFloatingChatStore.getState().openList();
                }}
                className="w-full flex items-center gap-2 px-3 py-2.5 rounded-xl text-sm font-medium text-stay-text hover:bg-stay-bg-app transition-colors text-left cursor-pointer"
              >
                <MessageSquare className="w-4 h-4 shrink-0" />
                <span>Tin nhắn</span>
              </button>
            )}
          </div>

          {/* Quick Post CTA in Mobile Drawer */}
          <div className="pt-2 border-t border-stay-border">
            {role === 'ROLE_LANDLORD' && (
              <button
                type="button"
                onClick={() => {
                  setDrawerOpen(false);
                  navigate('/landlord/rooms?create=true');
                }}
                className="w-full flex items-center justify-center gap-2 py-2 px-3 rounded-xl text-sm font-semibold bg-stay-primary text-white hover:bg-stay-primary-hover transition-colors cursor-pointer"
              >
                <PlusCircle className="w-4 h-4" />
                <span>Đăng phòng cho thuê</span>
              </button>
            )}
            {role === 'ROLE_TENANT' && (
              <button
                type="button"
                onClick={() => {
                  setDrawerOpen(false);
                  navigate('/tenant/posts?create=true');
                }}
                className="w-full flex items-center justify-center gap-2 py-2 px-3 rounded-xl text-sm font-semibold bg-stay-primary text-white hover:bg-stay-primary-hover transition-colors cursor-pointer"
              >
                <PlusCircle className="w-4 h-4" />
                <span>Đăng tin ở ghép</span>
              </button>
            )}
            {!isAuthenticated && (
              <div className="space-y-2">
                <button
                  type="button"
                  onClick={() => {
                    setDrawerOpen(false);
                    navigate('/login', { state: { from: { pathname: '/landlord/rooms?create=true' } } });
                  }}
                  className="w-full flex items-center justify-center gap-2 py-2 px-3 rounded-xl text-xs font-semibold bg-stay-primary text-white hover:bg-stay-primary-hover transition-colors cursor-pointer"
                >
                  <PlusCircle className="w-3.5 h-3.5" />
                  <span>Đăng phòng (Chủ trọ)</span>
                </button>
                <button
                  type="button"
                  onClick={() => {
                    setDrawerOpen(false);
                    navigate('/login', { state: { from: { pathname: '/tenant/posts?create=true' } } });
                  }}
                  className="w-full flex items-center justify-center gap-2 py-2 px-3 rounded-xl text-xs font-semibold border border-stay-border text-stay-text hover:bg-stay-bg-app transition-colors cursor-pointer"
                >
                  <Users className="w-3.5 h-3.5 text-emerald-500" />
                  <span>Đăng tin ở ghép (Người thuê)</span>
                </button>
              </div>
            )}
          </div>

          <div className="pt-4 border-t border-stay-border">
            {isAuthenticated ? (
              <button
                type="button"
                onClick={() => {
                  setDrawerOpen(false);
                  logout();
                }}
                className="w-full py-2 px-3 rounded-xl font-semibold text-rose-500 border border-stay-border hover:bg-stay-bg-app transition-colors cursor-pointer"
              >
                Đăng xuất
              </button>
            ) : (
              <Link
                to="/login"
                onClick={() => setDrawerOpen(false)}
                className="block text-center w-full py-2 px-3 rounded-xl font-semibold bg-stay-primary text-white hover:bg-stay-primary-hover transition-colors"
              >
                Đăng nhập
              </Link>
            )}
          </div>
        </div>
      </Drawer>
    </header>
  );
};

