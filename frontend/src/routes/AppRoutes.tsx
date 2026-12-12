import React from 'react';
import { Routes, Route, Navigate } from 'react-router-dom';
import { MainLayout, AuthLayout, LandlordLayout, AdminLayout, TenantLayout } from '@/shared/layouts';
import { ProtectedRoute } from './ProtectedRoute';
import { useAuthStore } from '@/stores/useAuthStore';

// Component điều hướng Profile thông minh vào Dashboard tương ứng theo quyền
const ProfileRedirect: React.FC = () => {
  const { user } = useAuthStore();
  if (user?.role === 'ROLE_LANDLORD') {
    return <Navigate to="/landlord/profile" replace />;
  }
  if (user?.role === 'ROLE_ADMIN') {
    return <Navigate to="/admin/profile" replace />;
  }
  return <Navigate to="/tenant/profile" replace />;
};

// Home & Room & Showcase & Auth
import { RoomSearchPage } from '@/features/room/pages/RoomSearchPage';
import { RoomDetailPage } from '@/features/room/pages/RoomDetailPage';
import { HomePage } from '@/features/home/pages/HomePage';
import { LandlordDirectoryPage } from '@/features/landlords/pages/LandlordDirectoryPage';
import { LandlordProfilePage } from '@/features/landlords/pages/LandlordProfilePage';
import { LoginPage } from '@/features/auth/pages/LoginPage';
import { RegisterPage } from '@/features/auth/pages/RegisterPage';
import { ForgotPasswordPage } from '@/features/auth/pages/ForgotPasswordPage';
import { UserListPage } from '@/features/user/pages/UserListPage';
import { ProfilePage } from '@/features/user/pages/ProfilePage';
import { MemberProfilePage } from '@/features/user/pages/MemberProfilePage';
import { ComponentShowcase } from '@/features/showcase/pages/ComponentShowcase';


// Landlord Pages (UC 01 - 29)
import { LandlordDashboardPage } from '@/features/landlord/pages/LandlordDashboardPage';
import { BuildingListPage } from '@/features/landlord/pages/BuildingListPage';
import { RoomListPage } from '@/features/landlord/pages/RoomListPage';
import { ServiceConfigPage } from '@/features/landlord/pages/ServiceConfigPage';
import { TenantListPage } from '@/features/landlord/pages/TenantListPage';
import { ContractListPage } from '@/features/landlord/pages/ContractListPage';
import { BillListPage } from '@/features/landlord/pages/BillListPage';
import { ComplaintListPage } from '@/features/landlord/pages/ComplaintListPage';
import { LandlordVerificationPage } from '@/features/landlord/pages/verification/LandlordVerificationPage';

// Tenant Pages (UC 30 - 46)
import { RoommateSearchPage } from '@/features/tenant/pages/RoommateSearchPage';
import { CreateRoommatePostPage } from '@/features/tenant/pages/CreateRoommatePostPage';
import { MyRoommatePostsPage } from '@/features/tenant/pages/MyRoommatePostsPage';
import { RoommatePostDetailPage } from '@/features/tenant/pages/RoommatePostDetailPage';
import { TenantPublicProfilePage } from '@/features/tenant/pages/TenantPublicProfilePage';
import { TenantContractsPage } from '@/features/tenant';
import { MyComplaintsPage } from '@/features/tenant/pages/MyComplaintsPage';
import { MyReportsPage } from '@/features/tenant/pages/reports/MyReportsPage';
import { TenantBillsPage } from '@/features/tenant/pages/TenantBillsPage';

// Admin Pages (UC 47 - 57)
import { AdminDashboardPage } from '@/features/admin/pages/AdminDashboardPage';
import { AdminUsersPage } from '@/features/admin/pages/AdminUsersPage';
import { AdminReportsPage } from '@/features/admin/pages/AdminReportsPage';
import { AdminVerificationsPage } from '@/features/admin/pages/AdminVerificationsPage';
import { AdminRoomModerationPage } from '@/features/admin/pages/AdminRoomModerationPage';

// Chat Feature
import { ChatPage } from '@/features/chat/pages/ChatPage';

export const AppRoutes: React.FC = () => {
  return (
    <Routes>
      {/* 1. Public / Main Website Layout */}
      <Route element={<MainLayout />}>
        <Route path="/" element={<HomePage />} />
        <Route path="/rooms" element={<RoomSearchPage />} />
        <Route path="/rooms/:id" element={<RoomDetailPage />} />
        <Route path="/home" element={<Navigate to="/" replace />} />
        <Route path="/components" element={<ComponentShowcase />} />

        {/* Roommate Search & Discovery (Public) */}
        <Route path="/roommates" element={<RoommateSearchPage />} />
        <Route path="/roommates/:id" element={<RoommatePostDetailPage />} />

        {/* Public Landlord Directory & Profile */}
        <Route path="/landlords" element={<LandlordDirectoryPage />} />
        <Route path="/landlords/:id" element={<LandlordProfilePage />} />
        <Route path="/profile/:id" element={<MemberProfilePage />} />
        <Route path="/tenants/:id" element={<TenantPublicProfilePage />} />

        {/* Redirects to Tenant Sidebar Portal */}
        <Route path="/roommates/create" element={<Navigate to="/tenant/create-post" replace />} />
        <Route path="/roommates/my-posts" element={<Navigate to="/tenant/posts" replace />} />

        {/* Protected Feature Routes */}
        <Route element={<ProtectedRoute />}>
          <Route path="/chat" element={<ChatPage />} />
          <Route path="/chat/:conversationId" element={<ChatPage />} />
          <Route path="/profile" element={<ProfileRedirect />} />
          <Route path="/users" element={<UserListPage />} />
        </Route>


      </Route>

      {/* 2. Tenant Management Layout (Sidebar UI) */}
      <Route element={<ProtectedRoute allowedRoles={['ROLE_TENANT', 'ROLE_ADMIN']} />}>
        <Route path="/tenant" element={<TenantLayout />}>
          <Route index element={<Navigate to="/tenant/contracts" replace />} />
          <Route path="contracts" element={<TenantContractsPage />} />
          <Route path="my-room" element={<Navigate to="/tenant/contracts" replace />} />
          <Route path="bills" element={<TenantBillsPage />} />
          <Route path="my-bills" element={<Navigate to="/tenant/bills" replace />} />
          <Route path="complaints" element={<MyComplaintsPage />} />
          <Route path="reports" element={<MyReportsPage />} />
          <Route path="posts" element={<MyRoommatePostsPage />} />
          <Route path="create-post" element={<CreateRoommatePostPage />} />
          <Route path="profile" element={<ProfilePage />} />
        </Route>
      </Route>

      {/* 3. Landlord Management Layout (UC 01 - 29) */}
      <Route element={<ProtectedRoute allowedRoles={['ROLE_LANDLORD', 'ROLE_ADMIN']} />}>
        <Route path="/landlord" element={<LandlordLayout />}>
          <Route index element={<LandlordDashboardPage />} />
          <Route path="verification" element={<LandlordVerificationPage />} />
          <Route path="buildings" element={<BuildingListPage />} />
          <Route path="rooms" element={<RoomListPage />} />
          <Route path="services" element={<ServiceConfigPage />} />
          <Route path="tenants" element={<TenantListPage />} />
          <Route path="contracts" element={<ContractListPage />} />
          <Route path="bills" element={<BillListPage />} />
          <Route path="complaints" element={<ComplaintListPage />} />
          <Route path="reports" element={<MyReportsPage />} />
          <Route path="profile" element={<ProfilePage />} />
        </Route>
      </Route>

      {/* 4. Admin Portal Layout (UC 47 - 57) */}
      <Route element={<ProtectedRoute allowedRoles={['ROLE_ADMIN']} />}>
        <Route path="/admin" element={<AdminLayout />}>
          <Route index element={<AdminDashboardPage />} />
          <Route path="rooms/moderation" element={<AdminRoomModerationPage />} />
          <Route path="verifications" element={<AdminVerificationsPage />} />
          <Route path="users" element={<AdminUsersPage />} />
          <Route path="reports" element={<AdminReportsPage />} />
          <Route path="profile" element={<ProfilePage />} />
        </Route>
      </Route>

      {/* 4. Auth Layout */}
      <Route element={<AuthLayout />}>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />
        <Route path="/forgot-password" element={<ForgotPasswordPage />} />
      </Route>

      {/* Catch-all */}
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
};
