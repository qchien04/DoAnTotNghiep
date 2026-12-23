/**
 * Quản lý tập trung toàn bộ TanStack Query Keys cho hệ thống
 */

export const landlordKeys = {
  all: ['landlord'] as const,
  buildings: () => [...landlordKeys.all, 'buildings'] as const,
  buildingList: (params?: any) => [...landlordKeys.buildings(), 'list', params] as const,
  buildingDetail: (id: string | number) => [...landlordKeys.buildings(), 'detail', String(id)] as const,

  rooms: () => [...landlordKeys.all, 'rooms'] as const,
  roomList: (params?: any) => [...landlordKeys.rooms(), 'list', params] as const,
  roomDetail: (id: string | number) => [...landlordKeys.rooms(), 'detail', String(id)] as const,

  services: () => [...landlordKeys.all, 'services'] as const,

  tenants: () => [...landlordKeys.all, 'tenants'] as const,
  tenantList: (params?: any) => [...landlordKeys.tenants(), 'list', params] as const,
  tenantDetail: (id: string | number) => [...landlordKeys.tenants(), 'detail', String(id)] as const,
  tenantContracts: (id: string | number) => [...landlordKeys.tenants(), 'contracts', String(id)] as const,
  linkableUsers: (keyword: string) => [...landlordKeys.tenants(), 'linkable-users', keyword] as const,

  contracts: () => [...landlordKeys.all, 'contracts'] as const,
  contractList: (params?: any) => [...landlordKeys.contracts(), 'list', params] as const,
  contractDetail: (id: string | number) => [...landlordKeys.contracts(), 'detail', String(id)] as const,

  bills: () => [...landlordKeys.all, 'bills'] as const,
  billList: (params?: any) => [...landlordKeys.bills(), 'list', params] as const,

  complaints: () => [...landlordKeys.all, 'complaints'] as const,
  complaintList: (params?: any) => [...landlordKeys.complaints(), 'list', params] as const,
  complaintDetail: (id: string | number) => [...landlordKeys.complaints(), 'detail', String(id)] as const,

  dashboard: () => [...landlordKeys.all, 'dashboard'] as const,
};

export const tenantKeys = {
  all: ['tenant'] as const,
  posts: () => [...tenantKeys.all, 'posts'] as const,
  postSearch: (params?: any) => [...tenantKeys.posts(), 'search', params] as const,
  myPosts: () => [...tenantKeys.posts(), 'my-posts'] as const,
  myPostList: (params?: any) => [...tenantKeys.myPosts(), 'list', params] as const,
  postDetail: (id: string | number) => [...tenantKeys.posts(), 'detail', String(id)] as const,
  postMessages: (postId: string | number) => [...tenantKeys.posts(), 'messages', String(postId)] as const,

  applications: () => [...tenantKeys.all, 'applications'] as const,
  postApplications: (postId: string | number) => [...tenantKeys.applications(), 'post', String(postId)] as const,

  pendingInvitation: () => [...tenantKeys.all, 'link-invitations', 'pending'] as const,
  contracts: () => [...tenantKeys.all, 'contracts'] as const,
  contractList: (params?: any) => [...tenantKeys.contracts(), 'list', params] as const,
  contractDetail: (id: string | number) => [...tenantKeys.contracts(), 'detail', String(id)] as const,

  invoices: () => [...tenantKeys.all, 'invoices'] as const,
  invoiceList: (params?: any) => [...tenantKeys.invoices(), 'list', params] as const,

  myComplaints: () => [...tenantKeys.all, 'complaints'] as const,
  complaintList: (params?: any) => [...tenantKeys.myComplaints(), 'list', params] as const,
  complaintDetail: (id: string | number) => [...tenantKeys.myComplaints(), 'detail', String(id)] as const,

  myReports: () => [...tenantKeys.all, 'reports'] as const,
  myReportList: (params?: any) => [...tenantKeys.myReports(), 'list', params] as const,
};

export const adminKeys = {
  all: ['admin'] as const,
  users: () => [...adminKeys.all, 'users'] as const,
  userList: (params?: any) => [...adminKeys.users(), 'list', params] as const,
  userDetail: (id: string | number) => [...adminKeys.users(), 'detail', String(id)] as const,

  reports: () => [...adminKeys.all, 'reports'] as const,
  reportList: (params?: any) => [...adminKeys.reports(), 'list', params] as const,
  reportDetail: (id: string | number) => [...adminKeys.reports(), 'detail', String(id)] as const,
  analytics: () => [...adminKeys.all, 'analytics'] as const,
};

export const amenityKeys = {
  all: ['amenities'] as const,
  publicList: () => [...amenityKeys.all, 'public'] as const,
};

export const publicRoomKeys = {
  all: ['public-rooms'] as const,
  search: (params?: any) => [...publicRoomKeys.all, 'search', params] as const,
};

export const notificationKeys = {
  all: ['notifications'] as const,
  recent: () => [...notificationKeys.all, 'recent'] as const,
  unreadCount: () => [...notificationKeys.all, 'unread-count'] as const,
  list: (params: Record<string, unknown>) => [...notificationKeys.all, 'list', params] as const,
};

export const reportKeys = {
  all: ['reports'] as const,
  searchUsers: (keyword: string) => [...reportKeys.all, 'search-users', keyword] as const,
  publicUserProfile: (userId: string | number) => [...reportKeys.all, 'public-profile', String(userId)] as const,
};

