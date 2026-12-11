# Tài liệu Tham chiếu Hệ thống theo Luồng Frontend → API → Backend (Roomi / SeekRoom)

> Tài liệu đi từ **từng Trang / Modal Frontend**, liệt kê **các API mà trang đó gọi**, kèm **Tham số đầu vào, Đầu ra, Controller, Service và Luồng xử lý đại khái**.  
> **Mẹo sử dụng**: Mở **Markdown Preview** (`Ctrl + Shift + V`) và nhấn trực tiếp vào tên file/hàm bất kỳ để mở mã nguồn tương ứng.

---

## Mục lục

- [Phần 1: Tổng quan Cơ chế Gọi API, JWT & Chuẩn Dữ liệu](#phần-1-tổng-quan-cơ-chế-gọi-api-jwt--chuẩn-dữ-liệu)
- [Phần 2: Bản đồ Trang Frontend → Chi tiết API, Controller, Service & Luồng xử lý](#phần-2-bản-đồ-trang-frontend--chi-tiết-api-controller-service--luồng-xử-lý)
  - [2.1 Thành phần Toàn cục (App, Axios Interceptor, Header, Notification, Chat Dock)](#21-thành-phần-toàn-cục)
  - [2.2 Các Trang Công khai (`MainLayout`)](#22-các-trang-công-khai)
  - [2.3 Các Trang Xác thực (`AuthLayout`) & Trang Chung (Authenticated)](#23-các-trang-xác-thực--trang-chung)
  - [2.4 Tenant Portal (`TenantLayout`)](#24-tenant-portal)
  - [2.5 Landlord Portal (`LandlordLayout`)](#25-landlord-portal)
  - [2.6 Admin Portal (`AdminLayout`)](#26-admin-portal)
- [Phần 3: Các API Hệ thống Khác (KYC + AI Service, Endpoint chưa gắn Route FE, Scheduler & Bên thứ 3)](#phần-3-các-api-hệ-thống-khác)
- [Phần 4: Phụ lục (Enums Chuẩn, Bảng Mã Lỗi & Lưu ý Kỹ thuật)](#phần-4-phụ-lục)

---

## Phần 1: Tổng quan Cơ chế Gọi API, JWT & Chuẩn Dữ liệu

### 1.1 Luồng Request & Xác thực
- **Frontend HTTP Client**: [api.ts](../frontend/src/shared/services/api.ts) (cấu hình từ [env.ts](../frontend/src/configs/env.ts), `withCredentials: true`, timeout `30000ms`) tự động gắn `Authorization: Bearer <token>` từ [token.ts](../frontend/src/shared/utils/token.ts).
- **Bảo vệ Route FE**: [AppRoutes.tsx](../frontend/src/routes/AppRoutes.tsx) và [ProtectedRoute.tsx](../frontend/src/routes/ProtectedRoute.tsx) điều hướng về `/login` nếu chưa đăng nhập, hoặc điều hướng về `/admin`, `/landlord`, `/` nếu sai vai trò.
- **Bảo mật Backend**: [ApplicationSecurityConfig.java](../backend/src/main/java/com/doan/core/common/config/ApplicationSecurityConfig.java), [SecurityConstants.java](../backend/src/main/java/com/doan/core/common/constant/SecurityConstants.java), [JwtAuthenticationFilter.java](../backend/src/main/java/com/doan/core/common/security/JwtAuthenticationFilter.java), [SecurityUtils.java](../backend/src/main/java/com/doan/core/common/security/SecurityUtils.java). Chính sách `STATELESS`, phân quyền qua `@PreAuthorize`.

### 1.2 Chuẩn Phân trang & Lỗi
- **Đầu vào phân trang** ([PagingRequest.java](../backend/src/main/java/com/doan/core/common/data/PagingRequest.java)): `page` (mặc định `0`), `size` (mặc định `10`), `sortBy` (`"createdAt"`), `sortDirection` (`"desc"`).
- **Đầu ra phân trang** ([PageResponse.java](../backend/src/main/java/com/doan/core/common/data/PageResponse.java)): `{ items, page, size, totalElements, totalPages, last }`.
- **Đầu ra lỗi** ([GlobalExceptionHandler.java](../backend/src/main/java/com/doan/core/common/exception/GlobalExceptionHandler.java), [ErrorResponse.java](../backend/src/main/java/com/doan/core/common/exception/ErrorResponse.java)): `{ code, message, errorDesc, errors, timestamp }` theo [ErrorCode.java](../backend/src/main/java/com/doan/core/common/exception/ErrorCode.java).

---

## Phần 2: Bản đồ Trang Frontend → Chi tiết API, Controller, Service & Luồng xử lý

### 2.1 Thành phần Toàn cục

#### 1. Khởi tạo ứng dụng — [App.tsx](../frontend/src/App.tsx)
- **`GET /api/v1/auth/me`** *(gọi khi mount nếu có token)*
  - **FE**: [`useAuthStore.fetchProfile()`](../frontend/src/stores/useAuthStore.ts) → [`authService.getMe()`](../frontend/src/shared/services/authService.ts)
  - **Đầu vào**: Bearer JWT header (không param). | **Đầu ra**: [UserDto.java](../backend/src/main/java/com/doan/core/business/dto/user/UserDto.java)
  - **Controller / Service**: [`AuthController.getMe()`](../backend/src/main/java/com/doan/core/business/controller/AuthController.java) → [`AuthServiceImpl.getMe()`](../backend/src/main/java/com/doan/core/business/service/impl/AuthServiceImpl.java)
  - **Luồng đại khái**: Giải mã `currentUserId` từ `SecurityContextHolder` → truy vấn [UserRepository](../backend/src/main/java/com/doan/core/business/repository/UserRepository.java) (404 `USER_NOT_FOUND`) → trả `UserDto`. Nếu lỗi, FE xóa token cục bộ.

#### 2. Tự động làm mới Token khi HTTP 401 — [api.ts](../frontend/src/shared/services/api.ts)
- **`POST /api/v1/auth/refresh-token`** *(Response Interceptor khi gặp 401)*
  - **Đầu vào**: Body `{ refreshToken }` + cookie `refreshToken` (`withCredentials: true`). | **Đầu ra**: [AuthResponse.java](../backend/src/main/java/com/doan/core/business/dto/auth/AuthResponse.java) (`accessToken`, `refreshToken`, `user`) + xoay vòng cookie HttpOnly.
  - **Controller / Service**: [`AuthController.refreshToken()`](../backend/src/main/java/com/doan/core/business/controller/AuthController.java) → [`AuthServiceImpl.refreshToken()`](../backend/src/main/java/com/doan/core/business/service/impl/AuthServiceImpl.java)
  - **Luồng đại khái**: FE gom các request 401 vào `failedQueue`. BE kiểm tra token trong [RefreshTokenRepository](../backend/src/main/java/com/doan/core/business/repository/RefreshTokenRepository.java) → nếu từng bị thu hồi (`revoked = true`), thu hồi toàn bộ phiên của user (`TOKEN_REUSE_DETECTED`) → kiểm tra hết hạn & trạng thái tài khoản → cấp Access Token mới & xoay vòng Refresh Token → FE retry các request chờ.

#### 3. Chuông Thông báo trên Header — [NotificationDropdown.tsx](../frontend/src/shared/components/ui/NotificationDropdown.tsx)
*(Hiển thị trên [MainLayout.tsx](../frontend/src/shared/layouts/MainLayout.tsx), [TenantLayout.tsx](../frontend/src/shared/layouts/TenantLayout.tsx), [LandlordLayout.tsx](../frontend/src/shared/layouts/LandlordLayout.tsx), [AdminLayout.tsx](../frontend/src/shared/layouts/AdminLayout.tsx) khi đã đăng nhập).*
- **FE Hook / Service**: [useNotifications.ts](../frontend/src/shared/hooks/common/useNotifications.ts) → [notificationService.ts](../frontend/src/shared/services/notificationService.ts)
1. **`GET /api/v1/notifications/recent`** *(poll mỗi 30s)*: Không param → `List<NotificationResponse>` ([NotificationResponse.java](../backend/src/main/java/com/doan/core/business/dto/notification/NotificationResponse.java)).
   - **BE**: [`NotificationController.getMyRecentNotifications()`](../backend/src/main/java/com/doan/core/business/controller/NotificationController.java) → [`NotificationServiceImpl.getMyRecentNotifications()`](../backend/src/main/java/com/doan/core/business/service/impl/NotificationServiceImpl.java) (lấy tối đa 20 thông báo chưa xóa mới nhất).
2. **`GET /api/v1/notifications/unread-count`** *(poll mỗi 30s)*: Không param → `Long`.
   - **BE**: [`NotificationController.getUnreadCount()`](../backend/src/main/java/com/doan/core/business/controller/NotificationController.java) → [`NotificationServiceImpl.getUnreadCount()`](../backend/src/main/java/com/doan/core/business/service/impl/NotificationServiceImpl.java) (đếm `isRead = false` & `deletedAt IS NULL`).
3. **`PATCH /api/v1/notifications/{id}/read`**: Path `id` → `200 OK`.
   - **BE**: [`NotificationController.markAsRead()`](../backend/src/main/java/com/doan/core/business/controller/NotificationController.java) → [`NotificationServiceImpl.markAsRead()`](../backend/src/main/java/com/doan/core/business/service/impl/NotificationServiceImpl.java) (kiểm tra đúng chủ sở hữu `FORBIDDEN`, đánh dấu `isRead = true`).
4. **`PATCH /api/v1/notifications/read-all`**: Không param → `200 OK`.
   - **BE**: [`NotificationController.markAllAsRead()`](../backend/src/main/java/com/doan/core/business/controller/NotificationController.java) → [`NotificationServiceImpl.markAllAsRead()`](../backend/src/main/java/com/doan/core/business/service/impl/NotificationServiceImpl.java) (cập nhật hàng loạt `isRead = true` theo `userId`).

#### 4. Đăng xuất trên Header / Sidebar — [RoomiHeader.tsx](../frontend/src/shared/components/RoomiHeader.tsx), [Header.tsx](../frontend/src/shared/components/Header.tsx), các Layout
- **`POST /api/v1/auth/logout`**
  - **FE**: [`useAuthStore.logout()`](../frontend/src/stores/useAuthStore.ts) → [`authService.logout()`](../frontend/src/shared/services/authService.ts)
  - **Đầu vào**: Body `{ refreshToken }` (nếu có). | **Đầu ra**: `200 OK` + xóa cookie `refreshToken` (`Max-Age=0`).
  - **BE**: [`AuthController.logout()`](../backend/src/main/java/com/doan/core/business/controller/AuthController.java) → [`AuthServiceImpl.logout()`](../backend/src/main/java/com/doan/core/business/service/impl/AuthServiceImpl.java) (đánh dấu `revoked = true` trên Refresh Token).

#### 5. Cửa sổ Chat Nhóm Ở ghép Nổi — [RoommateChatDock.tsx](../frontend/src/features/tenant/components/RoommateChatDock.tsx)
*(Mount trong [App.tsx](../frontend/src/App.tsx) khi đã đăng nhập và không ở `/login`, `/register`, `/forgot-password`, `/chat`).*
1. **`GET /api/v1/tenant/posts/my-posts`**
   - **FE**: [`useMyRoommatePosts`](../frontend/src/shared/hooks/tenant/useRoommatePosts.ts) → [`tenantService.getMyPosts()`](../frontend/src/shared/services/tenantService.ts)
   - **Đầu vào**: Query `{ page: 0, size: 50 }`. | **Đầu ra**: `PageResponse<RoommatePostResponse>` ([RoommatePostResponse.java](../backend/src/main/java/com/doan/core/business/dto/roommate/RoommatePostResponse.java)).
   - **BE**: [`TenantRoommateController.getMyPosts()`](../backend/src/main/java/com/doan/core/business/controller/tenant/TenantRoommateController.java) → [`RoommateServiceImpl.getMyPosts()`](../backend/src/main/java/com/doan/core/business/service/impl/RoommateServiceImpl.java) (lọc các nhóm user là tác giả hoặc thành viên `APPROVED`).
2. **`GET /api/v1/tenant/posts/{postId}/messages`**
   - **FE**: [`useRoommateChat`](../frontend/src/shared/hooks/tenant/useRoommateChat.ts) → [`tenantService.getGroupMessages()`](../frontend/src/shared/services/tenantService.ts)
   - **Đầu vào**: Path `postId`. | **Đầu ra**: `List<ChatMessageResponse>` ([ChatMessageResponse.java](../backend/src/main/java/com/doan/core/business/dto/roommate/ChatMessageResponse.java)).
   - **BE**: [`TenantRoommateController.getGroupMessages()`](../backend/src/main/java/com/doan/core/business/controller/tenant/TenantRoommateController.java) → [`RoommateGroupChatServiceImpl.getGroupMessages()`](../backend/src/main/java/com/doan/core/business/service/impl/RoommateGroupChatServiceImpl.java) (kiểm tra quyền thành viên nhóm, lấy lịch sử tin nhắn `createdAt ASC`).
3. **WebSocket STOMP `/ws` → `/app/roommate-group.send.{postId}`** *(và fallback **`POST /api/v1/tenant/posts/{postId}/messages`**)*
   - **FE**: [`useRoommateChat`](../frontend/src/shared/hooks/tenant/useRoommateChat.ts) subscribe `/topic/roommate-group.{postId}`; gửi payload `{ senderId, content }` qua STOMP (hoặc `{ content }` qua REST nếu WS chưa kết nối).
   - **Đầu ra**: Broadcast `ChatMessageResponse` tới `/topic/roommate-group.{postId}`.
   - **BE**: [`RoommateChatWebSocketController.handleGroupMessage()`](../backend/src/main/java/com/doan/core/business/controller/tenant/RoommateChatWebSocketController.java) / [`TenantRoommateController.sendGroupMessage()`](../backend/src/main/java/com/doan/core/business/controller/tenant/TenantRoommateController.java) → [`RoommateGroupChatServiceImpl.saveAndBroadcastMessage()`](../backend/src/main/java/com/doan/core/business/service/impl/RoommateGroupChatServiceImpl.java) (kiểm tra thành viên nhóm → lưu `RoommateChatMessage` → phát `SimpMessagingTemplate`).
4. **Các API Quản lý Nhóm trong Dock** *(chi tiết luồng BE xem thêm ở trang `/tenant/posts`)*:
   - `GET /api/v1/tenant/posts/{postId}/applications` ([`useApplications`](../frontend/src/shared/hooks/tenant/useApplications.ts))
   - `POST /api/v1/tenant/applications/{id}/approve`, `POST /api/v1/tenant/applications/{id}/reject` (`{ reason }`, mặc định `'Thói quen sinh hoạt chưa phù hợp với nhóm'`), `POST /api/v1/tenant/posts/{postId}/applications/{appId}/kick`
   - `POST /api/v1/tenant/posts/{id}/close`, `POST /api/v1/tenant/posts/{id}/reopen`, `POST /api/v1/tenant/posts/{id}/leave`

---

### 2.2 Các Trang Công khai (`MainLayout`)

#### 1. Trang chủ — Route `/` (`/home` redirect `/`) — [HomePage.tsx](../frontend/src/features/home/pages/HomePage.tsx)
*(Gọi đồng thời 3 API bằng `Promise.allSettled` khi mount).*
1. **`POST /api/v1/public/rooms/search`**
   - **FE**: [`publicRoomService.searchRooms()`](../frontend/src/features/room/services/publicRoomService.ts)
   - **Đầu vào**: `{ page: 0, size: 6, sortBy: 'id', sortDirection: 'desc' }`. | **Đầu ra**: `PageResponse<RoomResponse>` ([RoomResponse.java](../backend/src/main/java/com/doan/core/business/dto/room/RoomResponse.java)).
   - **BE**: [`RoomPublicController.searchRooms()`](../backend/src/main/java/com/doan/core/business/controller/RoomPublicController.java) → [`RoomServiceImpl.searchRooms()`](../backend/src/main/java/com/doan/core/business/service/impl/RoomServiceImpl.java) → [`RoomRepositoryImpl.searchPublicRooms()`](../backend/src/main/java/com/doan/core/business/repository/impl/RoomRepositoryImpl.java).
   - **Luồng đại khái**: Truy vấn Native SQL các phòng `AVAILABLE`, `is_public = true`, chủ trọ đang `ACTIVE` → phân trang theo `id DESC` → `LEFT JOIN FETCH` tòa nhà & chủ trọ → map `RoomResponse.publicView`.
2. **`GET /api/v1/tenant/posts/search`**
   - **FE**: [`tenantService.searchPosts()`](../frontend/src/shared/services/tenantService.ts)
   - **Đầu vào**: Query `{ page: 0, size: 3 }`. | **Đầu ra**: `PageResponse<RoommatePostResponse>`.
   - **BE**: [`TenantRoommateController.searchPosts()`](../backend/src/main/java/com/doan/core/business/controller/tenant/TenantRoommateController.java) → [`RoommateServiceImpl.searchPosts()`](../backend/src/main/java/com/doan/core/business/service/impl/RoommateServiceImpl.java) (lấy các bài tìm ở ghép `OPEN` mới nhất).
3. **`GET /api/v1/public/landlords`**
   - **FE**: [`publicLandlordService.searchLandlords()`](../frontend/src/features/landlords/services/publicLandlordService.ts)
   - **Đầu vào**: Query `{ page: 0, size: 4 }`. | **Đầu ra**: `PageResponse<PublicLandlordResponse>` ([PublicLandlordResponse.java](../backend/src/main/java/com/doan/core/business/dto/user/PublicLandlordResponse.java)).
   - **BE**: [`PublicLandlordController.searchLandlords()`](../backend/src/main/java/com/doan/core/business/controller/PublicLandlordController.java) → [`LandlordServiceImpl.searchLandlords()`](../backend/src/main/java/com/doan/core/business/service/impl/LandlordServiceImpl.java) (ưu tiên chủ trọ đã xác minh `landlordVerified DESC`, đếm phòng trống và khu vực hoạt động).

#### 2. Tìm kiếm Phòng trọ & Bản đồ — Route `/rooms` — [RoomSearchPage.tsx](../frontend/src/features/room/pages/RoomSearchPage.tsx)
- **`POST /api/v1/public/rooms/search`**
  - **FE**: [`publicRoomService.searchRooms()`](../frontend/src/features/room/services/publicRoomService.ts)
  - **Đầu vào** ([PublicRoomSearchRequest.java](../backend/src/main/java/com/doan/core/business/dto/room/PublicRoomSearchRequest.java)): `{ keyword?, district?, provinceId?, wardId?, minPrice?, maxPrice?, minArea?, maxArea?, amenities?, zones?: [{ latitude, longitude, radiusKm }], page, size, sortBy, sortDirection }`. Mặc định `page: 0`, `size: 12` (chế độ bản đồ ép `size: 1000`), `sortBy: 'id' | 'listedPrice' | 'area'`.
  - **Đầu ra**: `PageResponse<RoomResponse>`.
  - **BE**: [`RoomPublicController.searchRooms()`](../backend/src/main/java/com/doan/core/business/controller/RoomPublicController.java) → [`RoomServiceImpl.searchRooms()`](../backend/src/main/java/com/doan/core/business/service/impl/RoomServiceImpl.java) → [`RoomRepositoryImpl.searchPublicRooms()`](../backend/src/main/java/com/doan/core/business/repository/impl/RoomRepositoryImpl.java).
  - **Luồng đại khái**: Lọc động theo từ khóa, địa giới, giá/diện tích; mã hóa `amenities` thành bitmask qua [RoomAmenityConstants.java](../backend/src/main/java/com/doan/core/common/constant/RoomAmenityConstants.java) kiểm tra `(amenities_mask & :mask) = :mask`; nếu có `zones`, lọc khoảng cách Haversine trong bán kính các vòng tròn đã vẽ.

#### 3. Chi tiết Phòng trọ — Route `/rooms/:id` — [RoomDetailPage.tsx](../frontend/src/features/room/pages/RoomDetailPage.tsx)
1. **`GET /api/v1/public/rooms/{id}`** *(nếu `id` là số)* & fallback **`GET /api/v1/home/rooms`** *(nếu `id` không phải số hoặc lỗi)*
   - **FE**: [`authService.getPublicRoomDetail()`](../frontend/src/shared/services/authService.ts) / [`authService.getPublicRooms()`](../frontend/src/shared/services/authService.ts)
   - **Đầu vào**: Path `id`. | **Đầu ra**: [RoomResponse.java](../backend/src/main/java/com/doan/core/business/dto/room/RoomResponse.java) (hoặc `List<RoomResponse>`).
   - **BE**: [`RoomPublicController.getRoomDetail()`](../backend/src/main/java/com/doan/core/business/controller/RoomPublicController.java) → [`RoomServiceImpl.getRoomDetail()`](../backend/src/main/java/com/doan/core/business/service/impl/RoomServiceImpl.java) (kiểm tra `isPublic = true` và chủ trọ không bị khóa); fallback gọi [`HomeController.getPublicRooms()`](../backend/src/main/java/com/doan/core/business/controller/HomeController.java) → [`RoomRepository.findPublicRooms()`](../backend/src/main/java/com/doan/core/business/repository/RoomRepository.java).
2. **Qua Modal Báo xấu [ReportLandlordModal.tsx](../frontend/src/features/room/components/ReportLandlordModal.tsx)**:
   - **`POST /api/v1/files/upload-multiple`**: [`fileService.uploadMultipleImages()`](../frontend/src/shared/services/fileService.ts) gửi `FormData(files[], folder='reports')` → [`FileController.uploadMultipleFiles()`](../backend/src/main/java/com/doan/core/business/controller/FileController.java) → [`FileStorageServiceImpl.storeMultipleFiles()`](../backend/src/main/java/com/doan/core/business/service/impl/FileStorageServiceImpl.java) (kiểm tra ảnh <= 15MB, lưu `./uploads/reports/`).
   - **`POST /api/v1/reports`**: [`useCreateReport`](../frontend/src/shared/hooks/common/useCreateReport.ts) → [`reportService.createReport()`](../frontend/src/shared/services/reportService.ts) gửi `{ landlordId, roomId?, violationType, description, evidenceImages }` → [`ReportController.createReport()`](../backend/src/main/java/com/doan/core/business/controller/ReportController.java) → [`ReportServiceImpl.createReport()`](../backend/src/main/java/com/doan/core/business/service/impl/ReportServiceImpl.java) (chặn tự báo xấu, chặn đơn `PENDING` trùng, chụp snapshot phòng, sinh mã `BC000001`).

#### 4. Tìm bạn Ở ghép — Route `/roommates` — [RoommateSearchPage.tsx](../frontend/src/features/tenant/pages/search/RoommateSearchPage.tsx)
- **`GET /api/v1/tenant/posts/search`**
  - **FE**: [`useRoommatePosts()`](../frontend/src/shared/hooks/tenant/useRoommatePosts.ts) (không truyền param) → [`tenantService.searchPosts()`](../frontend/src/shared/services/tenantService.ts)
  - **Đầu vào**: Mặc định phân trang BE (`page=0, size=10`); FE lọc thêm trên `pageInfo.items`. | **Đầu ra**: `PageResponse<RoommatePostResponse>`.
  - **BE**: [`TenantRoommateController.searchPosts()`](../backend/src/main/java/com/doan/core/business/controller/tenant/TenantRoommateController.java) → [`RoommateServiceImpl.searchPosts()`](../backend/src/main/java/com/doan/core/business/service/impl/RoommateServiceImpl.java) (lọc bài `OPEN`, giải mã tiện ích phòng và dịch vụ JSON).

#### 5. Chi tiết Bài Tìm bạn Ở ghép — Route `/roommates/:id` — [RoommatePostDetailPage.tsx](../frontend/src/features/tenant/pages/post-detail/RoommatePostDetailPage.tsx)
1. **`GET /api/v1/tenant/posts/{id}`**
   - **FE**: [`useRoommatePostDetail(id)`](../frontend/src/shared/hooks/tenant/useRoommatePosts.ts) → [`tenantService.getPostById()`](../frontend/src/shared/services/tenantService.ts)
   - **BE**: [`TenantRoommateController.getPostById()`](../backend/src/main/java/com/doan/core/business/controller/tenant/TenantRoommateController.java) → [`RoommateServiceImpl.getPostById()`](../backend/src/main/java/com/doan/core/business/service/impl/RoommateServiceImpl.java) (trả bài đăng, danh sách thành viên đã duyệt và trạng thái ứng tuyển hiện tại nếu đã đăng nhập).
2. **`POST /api/v1/tenant/applications`** *(qua [ApplyRoommateModal.tsx](../frontend/src/features/tenant/pages/post-detail/components/ApplyRoommateModal.tsx))*
   - **FE**: [`useApplyToGroup()`](../frontend/src/shared/hooks/tenant/useApplications.ts) → [`tenantService.applyToGroup()`](../frontend/src/shared/services/tenantService.ts)
   - **Đầu vào**: `{ postId, introMessage, gender }` (mặc định `gender: user?.gender || 'MALE'`). | **Đầu ra**: [RoommateApplicationResponse.java](../backend/src/main/java/com/doan/core/business/dto/roommate/RoommateApplicationResponse.java).
   - **BE**: [`TenantRoommateController.applyToGroup()`](../backend/src/main/java/com/doan/core/business/controller/tenant/TenantRoommateController.java) → [`RoommateServiceImpl.applyToGroup()`](../backend/src/main/java/com/doan/core/business/service/impl/RoommateServiceImpl.java) (chặn bài đóng, chặn tự ứng tuyển, tự duyệt nếu `isAutoApprove = true` & đủ chỗ chuyển `COMPLETED`, cho phép nộp lại nếu từng `REJECTED`).
3. **`POST /api/v1/tenant/posts/{id}/leave`**
   - **FE**: [`useLeaveRoommatePost()`](../frontend/src/shared/hooks/tenant/useRoommatePosts.ts) → [`tenantService.leavePost()`](../frontend/src/shared/services/tenantService.ts)
   - **BE**: [`TenantRoommateController.leavePost()`](../backend/src/main/java/com/doan/core/business/controller/tenant/TenantRoommateController.java) → [`RoommateServiceImpl.leavePost()`](../backend/src/main/java/com/doan/core/business/service/impl/RoommateServiceImpl.java) (nếu là tác giả sẽ đóng bài; nếu là thành viên sẽ giảm `currentRoommates` và xóa đơn).

#### 6. Danh bạ & Hồ sơ Chủ trọ Công khai — Routes `/landlords` & `/landlords/:id`
1. **`/landlords`** — [LandlordDirectoryPage.tsx](../frontend/src/features/landlords/pages/LandlordDirectoryPage.tsx)
   - **`GET /api/v1/public/landlords`**: [`publicLandlordService.searchLandlords()`](../frontend/src/features/landlords/services/publicLandlordService.ts) truyền Query `{ keyword?, verifiedOnly?: true, page, size: 12 }` → [`PublicLandlordController.searchLandlords()`](../backend/src/main/java/com/doan/core/business/controller/PublicLandlordController.java) → [`LandlordServiceImpl.searchLandlords()`](../backend/src/main/java/com/doan/core/business/service/impl/LandlordServiceImpl.java) (lọc chủ trọ `ACTIVE`, đếm phòng công khai & khu vực hoạt động).
2. **`/landlords/:id`** — [LandlordProfilePage.tsx](../frontend/src/features/landlords/pages/LandlordProfilePage.tsx)
   - **`GET /api/v1/public/landlords/{id}`**: [`publicLandlordService.getLandlordProfile(id)`](../frontend/src/features/landlords/services/publicLandlordService.ts) → [`PublicLandlordController.getLandlordProfile()`](../backend/src/main/java/com/doan/core/business/controller/PublicLandlordController.java) → [`LandlordServiceImpl.getLandlordProfile()`](../backend/src/main/java/com/doan/core/business/service/impl/LandlordServiceImpl.java) (trả hồ sơ chủ trọ kèm danh sách phòng trống `AVAILABLE` & `APPROVED`).
   - Qua [ReportLandlordModal.tsx](../frontend/src/features/room/components/ReportLandlordModal.tsx): gọi `POST /api/v1/files/upload-multiple` (`folder='reports'`) & `POST /api/v1/reports` (`roomId: undefined`).

#### 7. Hồ sơ Thành viên Công khai — Route `/profile/:id` — [MemberProfilePage.tsx](../frontend/src/features/user/pages/MemberProfilePage.tsx)
- **`GET /api/v1/public/users/{id}/profile`**
  - **FE**: [`usePublicUserProfile(id)`](../frontend/src/shared/hooks/common/useViolationReports.ts) → [`reportService.getPublicUserProfile()`](../frontend/src/shared/services/reportService.ts)
  - **Đầu vào**: Path `id`. | **Đầu ra**: [PublicUserProfileResponse.java](../backend/src/main/java/com/doan/core/business/dto/report/PublicUserProfileResponse.java) (`user` ẩn thông tin nhạy cảm + `warningHistory`).
  - **BE**: [`PublicUserController.getPublicUserProfile()`](../backend/src/main/java/com/doan/core/business/controller/PublicUserController.java) → [`ReportServiceImpl.getPublicUserProfile()`](../backend/src/main/java/com/doan/core/business/service/impl/ReportServiceImpl.java) (lấy hồ sơ và lịch sử các án phạt `WARN_USER`, `HIDE_ROOM`, `BAN_USER` đã `RESOLVED`).

#### 8. Component Showcase — Route `/components` — [ComponentShowcase.tsx](../frontend/src/features/showcase/pages/ComponentShowcase.tsx)
- Minh họa [InfiniteSelect.tsx](../frontend/src/shared/components/ui/InfiniteSelect.tsx) gọi [`useRooms`](../frontend/src/shared/hooks/landlord/useRooms.ts) (`GET /api/v1/landlord/rooms`, `{ page, size: 10, keyword? }`) và [`useTenants`](../frontend/src/shared/hooks/landlord/useTenants.ts) (`GET /api/v1/landlord/tenants`, `{ page, size: 10, keyword? }`). *(Yêu cầu đăng nhập `ROLE_LANDLORD` hoặc `ROLE_ADMIN`, nếu không sẽ trả 401/403).*

---

### 2.3 Các Trang Xác thực (`AuthLayout`) & Trang Chung (Authenticated)

#### 1. Đăng nhập — Route `/login` — [LoginPage.tsx](../frontend/src/features/auth/pages/LoginPage.tsx)
- **`POST /api/v1/auth/login`**
  - **FE**: [`useAuthStore.login()`](../frontend/src/stores/useAuthStore.ts) → [`authService.login()`](../frontend/src/shared/services/authService.ts)
  - **Đầu vào**: [LoginRequest.java](../backend/src/main/java/com/doan/core/business/dto/auth/LoginRequest.java) (`{ username, password }`).
  - **Đầu ra**: [AuthResponse.java](../backend/src/main/java/com/doan/core/business/dto/auth/AuthResponse.java) (`accessToken`, `refreshToken`, `expiresIn`, `user`) + HttpOnly cookie `refreshToken`.
  - **BE**: [`AuthController.login()`](../backend/src/main/java/com/doan/core/business/controller/AuthController.java) → [`AuthServiceImpl.login()`](../backend/src/main/java/com/doan/core/business/service/impl/AuthServiceImpl.java) + [JwtTokenProvider.java](../backend/src/main/java/com/doan/core/common/security/JwtTokenProvider.java)
  - **Luồng đại khái**: Kiểm tra tài khoản tồn tại & không bị khóa (tự mở khóa nếu hết hạn khóa tạm) → đối chiếu mật khẩu BCrypt (sai >= 5 lần khóa 15 phút `ACCOUNT_TEMPORARILY_LOCKED`) → reset bộ đếm lỗi → cấp JWT Access Token → thu hồi Refresh Token cũ & lưu Refresh Token UUID mới.

#### 2. Đăng ký tài khoản — Route `/register` — [RegisterPage.tsx](../frontend/src/features/auth/pages/RegisterPage.tsx)
1. **`POST /api/v1/auth/otp/send-register`**
   - **FE**: [`authService.sendRegisterOtp()`](../frontend/src/shared/services/authService.ts)
   - **Đầu vào**: [SendOtpRequest.java](../backend/src/main/java/com/doan/core/business/dto/auth/SendOtpRequest.java) (`{ email }`). | **Đầu ra**: `200 OK`.
   - **BE**: [`AuthController.sendRegisterOtp()`](../backend/src/main/java/com/doan/core/business/controller/AuthController.java) → [`InMemoryOtpServiceImpl.sendRegistrationOtp()`](../backend/src/main/java/com/doan/core/business/service/impl/InMemoryOtpServiceImpl.java) → [`EmailServiceImpl.sendRegistrationOtp()`](../backend/src/main/java/com/doan/core/business/service/impl/EmailServiceImpl.java)
   - **Luồng đại khái**: Kiểm tra trùng email (409) → kiểm tra rate-limit 60 giây (429) → sinh OTP 6 số lưu RAM TTL 180 giây → gửi email HTML.
2. **`POST /api/v1/auth/register`**
   - **FE**: [`useAuthStore.register()`](../frontend/src/stores/useAuthStore.ts) → [`authService.register()`](../frontend/src/shared/services/authService.ts)
   - **Đầu vào**: [RegisterRequest.java](../backend/src/main/java/com/doan/core/business/dto/auth/RegisterRequest.java) (`{ username, password, fullName, email, phone, role, otpCode }`, mặc định `role: 'ROLE_TENANT'`). | **Đầu ra**: [UserDto.java](../backend/src/main/java/com/doan/core/business/dto/user/UserDto.java).
   - **BE**: [`AuthController.register()`](../backend/src/main/java/com/doan/core/business/controller/AuthController.java) → [`AuthServiceImpl.register()`](../backend/src/main/java/com/doan/core/business/service/impl/AuthServiceImpl.java)
   - **Luồng đại khái**: Kiểm tra trùng `username`/`email` (409) → xác thực OTP trong RAM (tối đa 5 lần sai) → chặn đăng ký `ROLE_ADMIN` (403) → mã hóa mật khẩu & lưu User `ACTIVE`.

#### 3. Quên mật khẩu — Route `/forgot-password` — [ForgotPasswordPage.tsx](../frontend/src/features/auth/pages/ForgotPasswordPage.tsx)
1. **`POST /api/v1/auth/forgot-password/send-otp`**: [`authService.sendForgotPasswordOtp()`](../frontend/src/shared/services/authService.ts) gửi `{ email }` → [`AuthController.sendForgotPasswordOtp()`](../backend/src/main/java/com/doan/core/business/controller/AuthController.java) → [`InMemoryOtpServiceImpl.sendForgotPasswordOtp()`](../backend/src/main/java/com/doan/core/business/service/impl/InMemoryOtpServiceImpl.java) → [`EmailServiceImpl.sendForgotPasswordOtp()`](../backend/src/main/java/com/doan/core/business/service/impl/EmailServiceImpl.java) (kiểm tra email tồn tại 404 → rate-limit 60s → lưu OTP key `FORGOT:<email>` & gửi mail).
2. **`POST /api/v1/auth/forgot-password/reset`**: [`authService.resetPassword()`](../frontend/src/shared/services/authService.ts) gửi [ResetPasswordRequest.java](../backend/src/main/java/com/doan/core/business/dto/auth/ResetPasswordRequest.java) (`{ email, otpCode, newPassword, confirmPassword }`) → [`AuthController.resetPassword()`](../backend/src/main/java/com/doan/core/business/controller/AuthController.java) → [`AuthServiceImpl.resetPassword()`](../backend/src/main/java/com/doan/core/business/service/impl/AuthServiceImpl.java) (khớp mật khẩu → xác thực OTP → cập nhật mật khẩu mã hóa → thu hồi toàn bộ Refresh Token).

#### 4. Danh sách người dùng — Route `/users` — [UserListPage.tsx](../frontend/src/features/user/pages/UserListPage.tsx)
- **`GET /api/v1/users`**
  - **FE**: [`authService.getUsers()`](../frontend/src/shared/services/authService.ts) truyền `{ page: 0, size: 20 }`. | **Đầu ra**: `PageResponse<UserDto>`.
  - **BE**: [`UserController.getUsers()`](../backend/src/main/java/com/doan/core/business/controller/UserController.java) (`@PreAuthorize("hasRole('ADMIN')")`) → [`UserServiceImpl.getUsers()`](../backend/src/main/java/com/doan/core/business/service/impl/UserServiceImpl.java) (lọc & phân trang từ `UserRepository`).

#### 5. Trang Chat (Mock) — Routes `/chat`, `/chat/:conversationId` — [ChatPage.tsx](../frontend/src/features/chat/pages/ChatPage.tsx)
- **Không gọi API Backend**: Chỉ dùng dữ liệu mock cục bộ trong [useChatStore.ts](../frontend/src/features/chat/useChatStore.ts) (`setTimeout`). Luồng chat thật dùng tại [RoommateChatDock.tsx](../frontend/src/features/tenant/components/RoommateChatDock.tsx).

#### 6. Hồ sơ cá nhân & Khảo sát 15 chiều — Routes `/tenant/profile`, `/landlord/profile`, `/admin/profile` — [ProfilePage.tsx](../frontend/src/features/user/pages/ProfilePage.tsx)
*(Route `/profile` tự động chuyển hướng theo role tới portal tương ứng).*
1. **`POST /api/v1/files/upload`** *(tải ảnh đại diện)*
   - **FE**: [`fileService.uploadImage()`](../frontend/src/shared/services/fileService.ts) gửi `FormData(file, folder='avatars')`. | **Đầu ra**: [FileUploadResponse.java](../backend/src/main/java/com/doan/core/business/dto/file/FileUploadResponse.java).
   - **BE**: [`FileController.uploadFile()`](../backend/src/main/java/com/doan/core/business/controller/FileController.java) → [`FileStorageServiceImpl.storeFile()`](../backend/src/main/java/com/doan/core/business/service/impl/FileStorageServiceImpl.java) (lưu ảnh vào `./uploads/avatars/`, trả URL `/uploads/avatars/...`).
2. **`PUT /api/v1/users/profile`** *(lưu thông tin cá nhân hoặc bài khảo sát lối sống)*
   - **FE**: [`useAuthStore.updateProfile()`](../frontend/src/stores/useAuthStore.ts) → [`authService.updateProfile()`](../frontend/src/shared/services/authService.ts) gửi [UpdateProfileRequest.java](../backend/src/main/java/com/doan/core/business/dto/user/UpdateProfileRequest.java) (`{ fullName, phone, dateOfBirth?, gender, genderPreference, smokes, hasPet, bio, avatarUrl? }`).
   - **BE**: [`UserController.updateProfile()`](../backend/src/main/java/com/doan/core/business/controller/UserController.java) → [`UserServiceImpl.updateProfile()`](../backend/src/main/java/com/doan/core/business/service/impl/UserServiceImpl.java) (cập nhật các trường non-null cho `currentUserId`, trả `UserDto`).
3. **`POST /api/v1/auth/change-password`**: [`useAuthStore.changePassword()`](../frontend/src/stores/useAuthStore.ts) gửi [ChangePasswordRequest.java](../backend/src/main/java/com/doan/core/business/dto/auth/ChangePasswordRequest.java) (`{ oldPassword, newPassword, confirmPassword }`) → [`AuthController.changePassword()`](../backend/src/main/java/com/doan/core/business/controller/AuthController.java) → [`AuthServiceImpl.changePassword()`](../backend/src/main/java/com/doan/core/business/service/impl/AuthServiceImpl.java) (kiểm tra mật khẩu cũ → lưu mật khẩu mới → thu hồi toàn bộ Refresh Token).
4. **`POST /api/v1/auth/logout-all`**: [`useAuthStore.logoutAll()`](../frontend/src/stores/useAuthStore.ts) (không body) → [`AuthController.logoutAll()`](../backend/src/main/java/com/doan/core/business/controller/AuthController.java) → [`AuthServiceImpl.logoutAll()`](../backend/src/main/java/com/doan/core/business/service/impl/AuthServiceImpl.java) (thu hồi toàn bộ phiên đăng nhập).

---

### 2.4 Tenant Portal (`TenantLayout` — `ROLE_TENANT`, `ROLE_ADMIN`)

*(Routes `/tenant`, `/tenant/my-room` redirect về `/tenant/contracts`; `/tenant/my-bills` redirect về `/tenant/bills`; `/tenant/create-post` redirect về `/tenant/posts?create=true`).*

#### 1. Hợp đồng của tôi & Liên kết phòng — Route `/tenant/contracts` — [TenantContractsPage.tsx](../frontend/src/features/tenant/pages/contracts/TenantContractsPage.tsx)
- **FE Hook / Service**: [useTenantContracts.ts](../frontend/src/shared/hooks/tenant/useTenantContracts.ts) → [tenantService.ts](../frontend/src/shared/services/tenantService.ts)
1. **`GET /api/v1/tenant/room-links/pending`**: Không param → [TenantRoomInvitationResponse.java](../backend/src/main/java/com/doan/core/business/dto/tenant/TenantRoomInvitationResponse.java).
   - **BE**: [`TenantContractController.getPendingRoomInvitation()`](../backend/src/main/java/com/doan/core/business/controller/tenant/TenantContractController.java) → [`ContractServiceImpl.getPendingRoomInvitation()`](../backend/src/main/java/com/doan/core/business/service/impl/ContractServiceImpl.java) (lấy lời mời gắn phòng `PENDING` đầu tiên của user).
2. **`GET /api/v1/tenant/contracts`**: Query `{ page: 0, size: 10, status?, keyword }` (`'ALL'` bị lược bỏ) → `PageResponse<TenantContractResponse>` ([TenantContractResponse.java](../backend/src/main/java/com/doan/core/business/dto/contract/TenantContractResponse.java)).
   - **BE**: [`TenantContractController.getMyContracts()`](../backend/src/main/java/com/doan/core/business/controller/tenant/TenantContractController.java) → [`ContractServiceImpl.getMyContracts()`](../backend/src/main/java/com/doan/core/business/service/impl/ContractServiceImpl.java) (lọc hợp đồng có `ContractTenant` thuộc `userId`, đính kèm `terminationInvoice` nếu `TERMINATED`).
3. **`POST /api/v1/tenant/room-links/{id}/accept`** & **`POST /api/v1/tenant/room-links/{id}/reject`** *(qua [RoomInvitationModal.tsx](../frontend/src/features/tenant/pages/contracts/components/RoomInvitationModal.tsx))*:
   - **Đầu vào**: Path `id`; `reject` gửi [TenantRejectRoomLinkRequest.java](../backend/src/main/java/com/doan/core/business/dto/tenant/TenantRejectRoomLinkRequest.java) (`{ reason }`).
   - **BE**: [`TenantContractController`](../backend/src/main/java/com/doan/core/business/controller/tenant/TenantContractController.java) → [`ContractServiceImpl.acceptRoomLink()`](../backend/src/main/java/com/doan/core/business/service/impl/ContractServiceImpl.java) / [`rejectRoomLink()`](../backend/src/main/java/com/doan/core/business/service/impl/ContractServiceImpl.java) (kiểm tra quyền sở hữu & `PENDING`, cập nhật trạng thái lời mời & `tenant.linkStatus = LINKED | REJECTED`).
4. **`GET /api/v1/tenant/contracts/{id}/history`** *(qua [TenantContractDetailModal.tsx](../frontend/src/features/tenant/pages/contracts/components/TenantContractDetailModal.tsx))*:
   - **BE**: [`TenantContractController.getMyContractHistory()`](../backend/src/main/java/com/doan/core/business/controller/tenant/TenantContractController.java) → [`ContractServiceImpl.getMyContractHistory()`](../backend/src/main/java/com/doan/core/business/service/impl/ContractServiceImpl.java) (lấy chuỗi phiên bản hợp đồng theo `rootContractId`).

#### 2. Hóa đơn của tôi — Route `/tenant/bills` — [TenantBillsPage.tsx](../frontend/src/features/tenant/pages/TenantBillsPage.tsx)
- **FE Hook / Service**: [useTenantInvoices.ts](../frontend/src/shared/hooks/tenant/useTenantInvoices.ts) → [tenantService.ts](../frontend/src/shared/services/tenantService.ts)
1. **`GET /api/v1/tenant/invoices`**: Query `{ page: 0, size: 10, status?, keyword?, sortBy: 'id', sortDirection: 'desc' }` → `PageResponse<InvoiceResponse>` ([InvoiceResponse.java](../backend/src/main/java/com/doan/core/business/dto/invoice/InvoiceResponse.java)).
   - **BE**: [`TenantInvoiceController.getMyInvoices()`](../backend/src/main/java/com/doan/core/business/controller/tenant/TenantInvoiceController.java) → [`InvoiceServiceImpl.getMyInvoices()`](../backend/src/main/java/com/doan/core/business/service/impl/InvoiceServiceImpl.java) (lấy hóa đơn khác `DRAFT` của các hợp đồng mà user đã `LINKED`).
2. **`POST /api/v1/tenant/invoices/{id}/confirm-transferred`**: Path `invoiceId` → `200 OK`.
   - **BE**: [`TenantInvoiceController.confirmTransferred()`](../backend/src/main/java/com/doan/core/business/controller/tenant/TenantInvoiceController.java) → [`InvoiceServiceImpl.confirmTransferred()`](../backend/src/main/java/com/doan/core/business/service/impl/InvoiceServiceImpl.java) (kiểm tra khách `LINKED`, chặn hóa đơn đã thanh toán/nháp/hủy/hoàn tiền, **tạo `Notification` nhắc chủ trọ đối soát**, không tự đổi trạng thái hóa đơn).

#### 3. Khiếu nại sự cố — Route `/tenant/complaints` — [MyComplaintsPage.tsx](../frontend/src/features/tenant/pages/complaints/MyComplaintsPage.tsx)
- **FE Hook / Service**: [useMyComplaints.ts](../frontend/src/shared/hooks/tenant/useMyComplaints.ts) → [tenantService.ts](../frontend/src/shared/services/tenantService.ts)
1. **`GET /api/v1/tenant/complaints`**: Query `{ page: 0, size: 10, keyword?, status?, severity? }` → `PageResponse<ComplaintResponse>` ([ComplaintResponse.java](../backend/src/main/java/com/doan/core/business/dto/complaint/ComplaintResponse.java)).
   - **BE**: [`TenantComplaintController.getMyComplaints()`](../backend/src/main/java/com/doan/core/business/controller/tenant/TenantComplaintController.java) → [`ComplaintServiceImpl.getMyComplaints()`](../backend/src/main/java/com/doan/core/business/service/impl/ComplaintServiceImpl.java).
2. **Qua Modal [CreateComplaintModal.tsx](../frontend/src/features/tenant/pages/complaints/components/CreateComplaintModal.tsx)**:
   - **`GET /api/v1/tenant/contracts`**: Query `{ status: 'ACTIVE', size: 50 }` (lấy danh sách hợp đồng đang hiệu lực để chọn phòng khiếu nại).
   - **`POST /api/v1/tenant/complaints`**: Body [TenantComplaintRequest.java](../backend/src/main/java/com/doan/core/business/dto/complaint/TenantComplaintRequest.java) (`{ contractId, type, title, content, urgency, images }`, mặc định `type: 'AIR_CONDITIONER'`, `urgency: 'MEDIUM'`).
   - **BE**: [`TenantComplaintController.createComplaint()`](../backend/src/main/java/com/doan/core/business/controller/tenant/TenantComplaintController.java) → [`ComplaintServiceImpl.createComplaint()`](../backend/src/main/java/com/doan/core/business/service/impl/ComplaintServiceImpl.java) (kiểm tra user đang ở hợp đồng `ACTIVE`, tạo `Complaint` trạng thái `PENDING`).

#### 4. Lịch sử Báo xấu Vi phạm — Routes `/tenant/reports` *(và `/landlord/reports`)* — [MyReportsPage.tsx](../frontend/src/features/tenant/pages/reports/MyReportsPage.tsx)
1. **`GET /api/v1/reports/my`**: [`useMyReports`](../frontend/src/shared/hooks/tenant/useMyReports.ts) → [`reportService.getMyReports()`](../frontend/src/shared/services/reportService.ts) truyền `{ page: 0, size: 10, keyword?, status?, violationType? }` (`'ALL'` bỏ qua) → [`ReportController.getMyReports()`](../backend/src/main/java/com/doan/core/business/controller/ReportController.java) → [`ReportServiceImpl.getMyReports()`](../backend/src/main/java/com/doan/core/business/service/impl/ReportServiceImpl.java).
2. **Qua Modal [CreateReportModal.tsx](../frontend/src/features/tenant/pages/reports/CreateReportModal.tsx)**:
   - **`GET /api/v1/reports/search-users`**: [`useSearchReportTargetUsers`](../frontend/src/shared/hooks/common/useViolationReports.ts) truyền `{ keyword, page: 0, size: 20 }` → [`ReportController.searchTargetUsers()`](../backend/src/main/java/com/doan/core/business/controller/ReportController.java) → [`ReportServiceImpl.searchReportableUsers()`](../backend/src/main/java/com/doan/core/business/service/impl/ReportServiceImpl.java) (tìm tài khoản mục tiêu, loại trừ Admin và chính mình).
   - **`POST /api/v1/files/upload-multiple`**: [`fileService.uploadMultipleImages()`](../frontend/src/shared/services/fileService.ts) (`folder='reports'`) tải ảnh bằng chứng.
   - **`POST /api/v1/reports`**: [`useCreateReport`](../frontend/src/shared/hooks/common/useCreateReport.ts) gửi `{ landlordId, violationType, description, evidenceImages }` (mặc định `violationType: 'DEPOSIT_FRAUD'`) → [`ReportController.createReport()`](../backend/src/main/java/com/doan/core/business/controller/ReportController.java) → [`ReportServiceImpl.createReport()`](../backend/src/main/java/com/doan/core/business/service/impl/ReportServiceImpl.java).

#### 5. Bài đăng Ở ghép của tôi — Route `/tenant/posts` — [MyRoommatePostsPage.tsx](../frontend/src/features/tenant/pages/my-posts/MyRoommatePostsPage.tsx)
- **FE Hooks / Service**: [useRoommatePosts.ts](../frontend/src/shared/hooks/tenant/useRoommatePosts.ts), [useApplications.ts](../frontend/src/shared/hooks/tenant/useApplications.ts) → [tenantService.ts](../frontend/src/shared/services/tenantService.ts)
- **BE**: [`TenantRoommateController`](../backend/src/main/java/com/doan/core/business/controller/tenant/TenantRoommateController.java) → [`RoommateServiceImpl`](../backend/src/main/java/com/doan/core/business/service/impl/RoommateServiceImpl.java) & [`RoommateGroupChatServiceImpl`](../backend/src/main/java/com/doan/core/business/service/impl/RoommateGroupChatServiceImpl.java)
1. **`GET /api/v1/tenant/posts/my-posts`**: Query `{ page: 0, size: 10, keyword?, status?, hasRoom? }` → trả bài do user đăng hoặc là thành viên `APPROVED`.
2. **`GET /api/v1/tenant/posts/{postId}/applications`**: Path `postId` → trả `List<RoommateApplicationResponse>` (chỉ tác giả hoặc thành viên `APPROVED` xem được).
3. **`POST /api/v1/tenant/applications/{id}/approve`**, **`POST /api/v1/tenant/applications/{id}/reject`** (`{ reason }`), **`POST /api/v1/tenant/posts/{postId}/applications/{appId}/kick`**: Duyệt (đủ người tự đóng bài `CLOSED`), từ chối, hoặc mời thành viên rời nhóm (đổi đơn sang `REJECTED` và giảm `currentRoommates`).
4. **`POST /api/v1/tenant/posts/{id}/close`**, **`/reopen`**, **`/renew`**, **`/leave`**: Đóng bài, mở lại bài, gia hạn thêm 30 ngày ([`RoommateGroupChatServiceImpl.renewPost()`](../backend/src/main/java/com/doan/core/business/service/impl/RoommateGroupChatServiceImpl.java)), hoặc rời nhóm.
5. **Qua Modal Đăng bài [CreatePostModal.tsx](../frontend/src/features/tenant/pages/my-posts/components/CreatePostModal.tsx)**:
   - **`GET /api/v1/tenant/contracts`**: Query `{ status: 'ACTIVE' }` (lấy phòng đang thuê của user để gắn vào bài đăng).
   - **Modal lồng [RoomSelectModal.tsx](../frontend/src/features/tenant/pages/my-posts/components/RoomSelectModal.tsx)**: Gọi `POST /api/v1/public/rooms/search` (`{ keyword?, district?, page, size: 6 }`) để chọn phòng công khai trên sàn.
   - **`POST /api/v1/files/upload-multiple`**: [`useUploadMultipleImages`](../frontend/src/shared/hooks/common/useFileUpload.ts) (`folder='roommate-posts'`).
   - **`POST /api/v1/tenant/posts`**: Body [RoommatePostRequest.java](../backend/src/main/java/com/doan/core/business/dto/roommate/RoommatePostRequest.java) (`{ title, description, postType, roomId, roomAddress?, totalRoomPrice?, district, city, sharePrice, imageUrls?, neededRoommates, genderPreference, isNoSmoking, isPetFriendly, isAutoApprove, latitude?, longitude?, radiusKm? }`) → [`RoommateServiceImpl.createPost()`](../backend/src/main/java/com/doan/core/business/service/impl/RoommateServiceImpl.java) (nếu có `roomId`, ưu tiên lấy giá/dịch vụ từ hợp đồng `ACTIVE` của user nếu có, mặc định hạn 30 ngày, `status = OPEN`).

---

### 2.5 Landlord Portal (`LandlordLayout` — `ROLE_LANDLORD`, `ROLE_ADMIN`)

*(Dịch vụ FE chính tại [landlordService.ts](../frontend/src/shared/services/landlordService.ts) và [landlordVerificationService.ts](../frontend/src/shared/services/landlordVerificationService.ts)).*

#### 1. Tổng quan Chủ trọ — Route `/landlord` — [LandlordDashboardPage.tsx](../frontend/src/features/landlord/pages/dashboard/LandlordDashboardPage.tsx)
- **`GET /api/v1/landlord/dashboard`**
  - **FE**: [`useLandlordDashboard()`](../frontend/src/shared/hooks/landlord/useLandlordDashboard.ts) → [`landlordService.getDashboardData()`](../frontend/src/shared/services/landlordService.ts) (không truyền param; BE hỗ trợ optional `billingPeriod` qua [LandlordDashboardFilterRequest.java](../backend/src/main/java/com/doan/core/business/dto/dashboard/LandlordDashboardFilterRequest.java), mặc định tháng hiện tại `MM/yyyy`).
  - **Đầu ra**: [LandlordDashboardResponse.java](../backend/src/main/java/com/doan/core/business/dto/dashboard/LandlordDashboardResponse.java) (`monthlyRevenue`, `occupancyRate`, `totalBuildings`, `totalRooms`, `occupiedRooms`, `availableRooms`, `maintenanceRooms`, `activeTenants`, `unpaidInvoicesCount`, `pendingComplaintsCount`, `revenueTrend` 6 tháng, `overdueDebts` tối đa 10 mục).
  - **BE**: [`LandlordDashboardController.getDashboard()`](../backend/src/main/java/com/doan/core/business/controller/landlord/LandlordDashboardController.java) → [`DashboardServiceImpl.getDashboardStats()`](../backend/src/main/java/com/doan/core/business/service/impl/DashboardServiceImpl.java) (tổng hợp số liệu tòa nhà/phòng/khách/khiếu nại, doanh thu 6 tháng và danh sách hóa đơn quá hạn).

#### 2. Xác minh Chủ trọ — Route `/landlord/verification` — [LandlordVerificationPage.tsx](../frontend/src/features/landlord/pages/verification/LandlordVerificationPage.tsx)
- **BE**: [`LandlordVerificationController`](../backend/src/main/java/com/doan/core/business/controller/landlord/LandlordVerificationController.java) (`@PreAuthorize("isAuthenticated()")`) → [`LandlordVerificationServiceImpl`](../backend/src/main/java/com/doan/core/business/service/impl/LandlordVerificationServiceImpl.java) + [SecureStorageServiceImpl.java](../backend/src/main/java/com/doan/core/business/service/impl/SecureStorageServiceImpl.java)
1. **`GET /api/v1/landlord/verification/status`**: [`landlordVerificationService.getStatus()`](../frontend/src/shared/services/landlordVerificationService.ts) (không param) → [LandlordVerificationResponse.java](../backend/src/main/java/com/doan/core/business/dto/verification/LandlordVerificationResponse.java) (lấy hồ sơ mới nhất hoặc trạng thái từ `User`).
2. **`POST /api/v1/landlord/verification/submit`**: [`landlordVerificationService.submitVerification()`](../frontend/src/shared/services/landlordVerificationService.ts) gửi `FormData` (`verificationType`, optional `propertyAddress`, `documentNumber`, `notes`, `files[]`) → lưu từng file vào `uploads/secure/landlord_verifications`, tạo hồ sơ `PENDING` và cập nhật `user.landlordVerificationStatus = "PENDING"`.

#### 3. Quản lý Tòa nhà — Route `/landlord/buildings` — [BuildingListPage.tsx](../frontend/src/features/landlord/pages/buildings/BuildingListPage.tsx)
- **FE Hook**: [useBuildings.ts](../frontend/src/shared/hooks/landlord/useBuildings.ts) | **BE**: [`LandlordBuildingController`](../backend/src/main/java/com/doan/core/business/controller/landlord/LandlordBuildingController.java) → [`BuildingServiceImpl`](../backend/src/main/java/com/doan/core/business/service/impl/BuildingServiceImpl.java)
1. **`GET /api/v1/landlord/buildings`**: Query `{ page: 0, size: 10, keyword, floors?, sortBy?, sortDirection? }` ([BuildingFilterRequest.java](../backend/src/main/java/com/doan/core/business/dto/building/BuildingFilterRequest.java)) → `PageResponse<BuildingResponse>` ([BuildingResponse.java](../backend/src/main/java/com/doan/core/business/dto/building/BuildingResponse.java)).
   - **Luồng đại khái**: Lọc tòa nhà của `landlordId` theo từ khóa → đếm `totalRooms`, `occupiedRooms`, `availableRooms` cho từng tòa nhà.
2. **`POST /api/v1/landlord/buildings`** & **`PUT /api/v1/landlord/buildings/{id}`** *(qua [BuildingFormModal.tsx](../frontend/src/features/landlord/pages/buildings/components/BuildingFormModal.tsx))*:
   - **Đầu vào**: [BuildingRequest.java](../backend/src/main/java/com/doan/core/business/dto/building/BuildingRequest.java) (`{ name, provinceId, wardId, addressDetail, numFloors, generalRules, latitude, longitude }`).
   - **Luồng đại khái**: Kiểm tra hợp lệ `provinceId`/`wardId` qua [VietnamLocationConstants.java](../backend/src/main/java/com/doan/core/common/constant/VietnamLocationConstants.java); khi cập nhật (`PUT`) sẽ **tự động đồng bộ** địa chỉ & tọa độ xuống toàn bộ phòng con.
3. **`DELETE /api/v1/landlord/buildings/{id}`**: Chặn xóa nếu còn phòng `OCCUPIED` (`BUILDING_HAS_ACTIVE_ROOMS`), ngược lại xóa tòa nhà.

#### 4. Quản lý Phòng trọ — Route `/landlord/rooms` — [RoomListPage.tsx](../frontend/src/features/landlord/pages/rooms/RoomListPage.tsx)
- **FE Hook**: [useRooms.ts](../frontend/src/shared/hooks/landlord/useRooms.ts) | **BE**: [`LandlordRoomController`](../backend/src/main/java/com/doan/core/business/controller/landlord/LandlordRoomController.java) → [`RoomServiceImpl`](../backend/src/main/java/com/doan/core/business/service/impl/RoomServiceImpl.java), [`RoomRiskScoringServiceImpl`](../backend/src/main/java/com/doan/core/business/service/impl/RoomRiskScoringServiceImpl.java), [`RoomAuditLogServiceImpl`](../backend/src/main/java/com/doan/core/business/service/impl/RoomAuditLogServiceImpl.java)
1. **`GET /api/v1/landlord/buildings`**: Lấy danh sách tòa nhà cho bộ lọc (và `<Select.Infinite>` trong modal).
2. **`GET /api/v1/landlord/rooms`**: Query `{ page: 0, size: 10, search: keyword, buildingId?, status?, floor? }` ([RoomFilterRequest.java](../backend/src/main/java/com/doan/core/business/dto/room/RoomFilterRequest.java)) → `PageResponse<RoomResponse>` (giải mã `amenitiesMask` → `amenities` và tạo URL ảnh watermark).
3. **Qua Modal [RoomFormModal.tsx](../frontend/src/features/landlord/pages/rooms/components/RoomFormModal.tsx)**:
   - **`GET /api/v1/landlord/services`**: Lấy danh sách dịch vụ để gán vào phòng.
   - **`POST /api/v1/landlord/rooms/upload-images`**: `FormData(files[])` → trả `List<RoomImageUploadResponse>` ([RoomImageUploadResponse.java](../backend/src/main/java/com/doan/core/business/dto/room/RoomImageUploadResponse.java)). Tính dHash 64-bit qua [ImageHashUtil.java](../backend/src/main/java/com/doan/core/common/util/ImageHashUtil.java), lưu vào `uploads/secure/rooms`, so sánh Hamming distance `<= 8` với ảnh của chủ trọ khác để cảnh báo trùng bản quyền sớm.
   - **`POST /api/v1/landlord/rooms`** & **`PUT /api/v1/landlord/rooms/{id}`**: Body [RoomRequest.java](../backend/src/main/java/com/doan/core/business/dto/room/RoomRequest.java) (`buildingId`, `provinceId`, `wardId`, `addressDetail`, `name`, `floor: 1`, `area: 20`, `listedPrice`, `standardDeposit`, `maxCapacity`, `furnishingLevel`, `amenities`, `serviceIds`, `description`, `status`, `coverImageUrl`, `imageUrls`, `imageHashes`, `latitude`, `longitude`, `isPublic`).
   - **Luồng đại khái**: Kiểm tra trùng tên phòng (`ROOM_CODE_EXISTS`), kế thừa vị trí tòa nhà nếu thiếu, mã hóa tiện ích sang bitmask → chạy `evaluateRoomRisk()` (tối thiểu 3 ảnh nếu `isPublic`, quét nội dung bằng [ContentRiskDetector.java](../backend/src/main/java/com/doan/core/common/util/ContentRiskDetector.java), kiểm tra giá/cọc bất thường, kiểm tra dHash ăn cắp ảnh) → định tuyến trạng thái (`APPROVED`, `PENDING_REVIEW`, `REJECTED`, `LOCKED_STOLEN_IMAGES`) → lưu phòng, ảnh & `RoomAuditLog` (`CREATED`/`UPDATED`). Khi sửa (`PUT`), chặn nếu đang `LOCKED_STOLEN_IMAGES` hoặc đổi về `AVAILABLE` khi đang có hợp đồng `ACTIVE`.
4. **`DELETE /api/v1/landlord/rooms/{id}`**: Chặn xóa nếu phòng từng có hợp đồng hoặc báo xấu đang chờ/đã xử lý (`ROOM_HAS_HISTORY`).

#### 5. Cấu hình Dịch vụ Tiện ích — Route `/landlord/services` — [ServiceConfigPage.tsx](../frontend/src/features/landlord/pages/services/ServiceConfigPage.tsx)
- **FE Hook**: [useServices.ts](../frontend/src/shared/hooks/landlord/useServices.ts) | **BE**: [`LandlordUtilityServiceController`](../backend/src/main/java/com/doan/core/business/controller/landlord/LandlordUtilityServiceController.java) → [`UtilityServiceImpl`](../backend/src/main/java/com/doan/core/business/service/impl/UtilityServiceImpl.java)
1. **`GET /api/v1/landlord/services`**: Không param → `List<UtilityServiceResponse>` ([UtilityServiceResponse.java](../backend/src/main/java/com/doan/core/business/dto/service/UtilityServiceResponse.java)).
2. **`POST /api/v1/landlord/services`** & **`PUT /api/v1/landlord/services/{id}`** *(qua [ServiceFormModal.tsx](../frontend/src/features/landlord/pages/services/components/ServiceFormModal.tsx))*: Body [UtilityServiceRequest.java](../backend/src/main/java/com/doan/core/business/dto/service/UtilityServiceRequest.java) (`{ name, category, unit, unitPrice, billingMethod }`) → kiểm tra trùng tên theo chủ trọ (`SERVICE_ALREADY_EXISTS`), lưu DB.
3. **`DELETE /api/v1/landlord/services/{id}`**: Kiểm tra dịch vụ chưa áp dụng trong `ContractService` (`SERVICE_IN_USE`), sau đó xóa.

#### 6. Quản lý Khách thuê — Route `/landlord/tenants` — [TenantListPage.tsx](../frontend/src/features/landlord/pages/tenants/TenantListPage.tsx)
- **FE Hook**: [useTenants.ts](../frontend/src/shared/hooks/landlord/useTenants.ts) | **BE**: [`LandlordTenantController`](../backend/src/main/java/com/doan/core/business/controller/landlord/LandlordTenantController.java) → [`TenantServiceImpl`](../backend/src/main/java/com/doan/core/business/service/impl/TenantServiceImpl.java)
1. **`GET /api/v1/landlord/buildings`**: Lấy danh sách tòa nhà để lọc.
2. **`GET /api/v1/landlord/tenants`**: Query `{ page: 0, size: 10, keyword, buildingId?, roomId?, linkStatus? }` ([LandlordTenantFilterRequest.java](../backend/src/main/java/com/doan/core/business/dto/tenant/LandlordTenantFilterRequest.java)) → `PageResponse<TenantResponse>` ([TenantResponse.java](../backend/src/main/java/com/doan/core/business/dto/tenant/TenantResponse.java)).
3. **`POST /api/v1/landlord/tenants`** & **`PUT /api/v1/landlord/tenants/{id}`** *(qua [TenantFormModal.tsx](../frontend/src/features/landlord/pages/tenants/components/TenantFormModal.tsx) — modal này cũng gọi `GET /api/v1/landlord/contracts?status=ACTIVE&size=100`)*:
   - **Đầu vào**: [TenantRequest.java](../backend/src/main/java/com/doan/core/business/dto/tenant/TenantRequest.java) (`{ fullName, phone, idCardNumber, gender, dateOfBirth, hometown, contractId? }`).
   - **Luồng đại khái**: Kiểm tra trùng CCCD đang ở hợp đồng `ACTIVE` (`TENANT_ID_CARD_EXISTS`); khi tạo với `linkStatus = NOT_LINKED`, nếu có `contractId` sẽ tự gắn vào hợp đồng và tăng `currentOccupancy`.
4. **`DELETE /api/v1/landlord/tenants/{id}`**: Chặn xóa nếu đang ở hợp đồng `ACTIVE`; xóa lời mời liên kết & lịch sử `ContractTenant` rồi xóa `Tenant`.
5. **`POST /api/v1/landlord/tenants/{tenantId}/contracts/{contractId}`** *(qua [AssignContractModal.tsx](../frontend/src/features/landlord/pages/tenants/components/AssignContractModal.tsx) — gọi `GET /api/v1/landlord/contracts?status=ACTIVE&size=100`)* & **`DELETE /api/v1/landlord/contracts/{contractId}/tenants/{id}`** *(hoặc `/tenants/{id}/contract`)*: Thêm/gỡ khách thuê khỏi hợp đồng `ACTIVE`, kiểm tra sức chứa `maxCapacity` và chặn gỡ người đại diện (`TENANT_IS_REPRESENTATIVE`), cập nhật `room.currentOccupancy`.
6. **Liên kết tài khoản qua [TenantInviteModal.tsx](../frontend/src/features/landlord/pages/tenants/components/TenantInviteModal.tsx)**:
   - **`GET /api/v1/landlord/tenants/linkable-users`**: Query `{ keyword, page: 0, size: 8 }` → `PageResponse<LinkableUserResponse>` ([LinkableUserResponse.java](../backend/src/main/java/com/doan/core/business/dto/user/LinkableUserResponse.java)) (tìm user `ACTIVE`, role `TENANT`/`USER`, khác chủ trọ).
   - **`POST /api/v1/landlord/tenants/{tenantId}/invite-link`**: Body [TenantLinkInviteRequest.java](../backend/src/main/java/com/doan/core/business/dto/tenant/TenantLinkInviteRequest.java) (`{ userId }`) → tạo `TenantLinkInvitation` (`PENDING`), đặt `tenant.linkStatus = PENDING`, gửi `Notification` (`ROOM_LINK`).
   - **`DELETE /api/v1/landlord/tenants/{tenantId}/cancel-invitation`**: Hủy lời mời `PENDING` → `CANCELLED`, trả `tenant.linkStatus = NOT_LINKED`.

#### 7. Quản lý Hợp đồng — Route `/landlord/contracts` — [ContractListPage.tsx](../frontend/src/features/landlord/pages/contracts/ContractListPage.tsx)
- **FE Hook**: [useContracts.ts](../frontend/src/shared/hooks/landlord/useContracts.ts) | **BE**: [`LandlordContractController`](../backend/src/main/java/com/doan/core/business/controller/landlord/LandlordContractController.java) → [`ContractServiceImpl`](../backend/src/main/java/com/doan/core/business/service/impl/ContractServiceImpl.java)
1. **`GET /api/v1/landlord/contracts`**: Query `{ page: 0, size: 10, status?, keyword }` ([ContractFilterRequest.java](../backend/src/main/java/com/doan/core/business/dto/contract/ContractFilterRequest.java)) → `PageResponse<ContractResponse>` ([ContractResponse.java](../backend/src/main/java/com/doan/core/business/dto/contract/ContractResponse.java)).
2. **Qua Modal Tạo hợp đồng [CreateContractModal.tsx](../frontend/src/features/landlord/pages/contracts/components/CreateContractModal.tsx)**:
   - Gọi dữ liệu chọn: `GET /api/v1/landlord/services`, `GET /api/v1/landlord/rooms` (`{ status: 'AVAILABLE', page, size: 10, keyword? }`), `GET /api/v1/landlord/rooms/${roomId}`, `GET /api/v1/landlord/tenants` (`{ page, size: 10, keyword? }`).
   - **`POST /api/v1/landlord/contracts`**: Body [ContractCreateRequest.java](../backend/src/main/java/com/doan/core/business/dto/contract/ContractCreateRequest.java) (`{ roomId, representativeTenantId, tenantIds?, startDate, endDate, rentPrice, depositAmount, paymentCycleDay: 5, termsAndConditions, services }`).
   - **Luồng đại khái**: Kiểm tra `endDate > startDate`, phòng `AVAILABLE`, số người ở `<= maxCapacity` → tạo `Contract` (`version = 1`, `ACTIVE`, `rootContractId = id`) → gắn `ContractTenant` → **chỉ gắn dịch vụ trong `request.services` (không lấy từ phòng)** → chuyển phòng sang `OCCUPIED` và gửi thông báo cho khách `LINKED`.
3. **Qua Modal Điều chỉnh / Gia hạn [AmendContractModal.tsx](../frontend/src/features/landlord/pages/contracts/components/AmendContractModal.tsx)**:
   - **`GET /api/v1/landlord/contracts/{id}`**: Lấy chi tiết hợp đồng hiện tại.
   - **`POST /api/v1/landlord/contracts/{id}/amend`**: Body [ContractAmendRequest.java](../backend/src/main/java/com/doan/core/business/dto/contract/ContractAmendRequest.java) (`{ startDate, endDate, rentPrice, termsAndConditions, amendmentReason, services }`) → đánh dấu bản cũ `SUPERSEDED`, clone bản mới `version + 1` (`ACTIVE`), kế thừa `ContractTenant` & chỉ số công tơ `lastIndex`, chuyển lời mời `PENDING` sang bản mới và thông báo cho khách `LINKED`.
4. **Qua Modal Thanh lý [TerminateContractModal.tsx](../frontend/src/features/landlord/pages/contracts/components/TerminateContractModal.tsx)**:
   - **`GET /api/v1/landlord/contracts/{id}/termination-preview`**: Trả [TerminationPreviewResponse.java](../backend/src/main/java/com/doan/core/business/dto/contract/TerminationPreviewResponse.java) (kiểm tra các hóa đơn chưa xong qua [`InvoiceServiceImpl.getUnfinishedInvoices()`](../backend/src/main/java/com/doan/core/business/service/impl/InvoiceServiceImpl.java), trả dịch vụ để chốt công tơ).
   - **`POST /api/v1/landlord/contracts/{id}/terminate`**: Body [ContractTerminateRequest.java](../backend/src/main/java/com/doan/core/business/dto/contract/ContractTerminateRequest.java) (`{ items, adjustments, alreadyRefunded, refundPaymentMethod?, note? }`) → [`ContractServiceImpl.terminateContract()`](../backend/src/main/java/com/doan/core/business/service/impl/ContractServiceImpl.java) → [`InvoiceServiceImpl.createTerminationInvoice()`](../backend/src/main/java/com/doan/core/business/service/impl/InvoiceServiceImpl.java) (tạo hóa đơn `TERMINATION`, khấu trừ cọc → `REFUND`/`PENDING_REFUND`/`PAID`/`PARTIALLY_PAID`/`UNPAID`, đặt hợp đồng `TERMINATED`, trả phòng về `AVAILABLE`, đóng bài ở ghép `OPEN` của phòng, gửi thông báo).
5. **Qua Modal Chi tiết [ContractDetailModal.tsx](../frontend/src/features/landlord/pages/contracts/components/ContractDetailModal.tsx)**:
   - **`GET /api/v1/landlord/contracts/{id}`**, **`GET /api/v1/landlord/contracts/{id}/history`** (lịch sử phiên bản theo `rootContractId`), **`DELETE /api/v1/landlord/contracts/{contractId}/tenants/{id}`**.

#### 8. Quản lý Hóa đơn & Chốt điện nước — Route `/landlord/bills` — [BillListPage.tsx](../frontend/src/features/landlord/pages/bills/BillListPage.tsx)
- **FE Hook**: [useBills.ts](../frontend/src/shared/hooks/landlord/useBills.ts) | **BE**: [`LandlordInvoiceController`](../backend/src/main/java/com/doan/core/business/controller/landlord/LandlordInvoiceController.java) → [`InvoiceServiceImpl`](../backend/src/main/java/com/doan/core/business/service/impl/InvoiceServiceImpl.java) + [InvoiceCalculationHelper.java](../backend/src/main/java/com/doan/core/business/service/helper/InvoiceCalculationHelper.java)
1. **`GET /api/v1/landlord/invoices`**: Query `{ page: 0, size: 10, billingPeriod?, invoiceType?, status? }` ([InvoiceFilterRequest.java](../backend/src/main/java/com/doan/core/business/dto/invoice/InvoiceFilterRequest.java)) → `PageResponse<InvoiceResponse>` ([InvoiceResponse.java](../backend/src/main/java/com/doan/core/business/dto/invoice/InvoiceResponse.java)).
2. **Qua Modal Lập/Sửa hóa đơn [CreateBillModal.tsx](../frontend/src/features/landlord/pages/bills/components/CreateBillModal.tsx)**:
   - Lấy hợp đồng chọn: `GET /api/v1/landlord/contracts` (`{ status: 'ACTIVE', page, size: 10, keyword? }`) & `GET /api/v1/landlord/contracts/${selectedContractId}`.
   - **`POST /api/v1/landlord/invoices`** (`isDraft` = `true`/`false`): Body [CreateInvoiceRequest.java](../backend/src/main/java/com/doan/core/business/dto/invoice/CreateInvoiceRequest.java) (`{ contractId, billingPeriod, dueDate, isDraft, items, adjustments }`) → kiểm tra trùng kỳ trên `rootContractId`, tính tiền phòng + dịch vụ động theo `BillingMethod` (`METER_INDEX`, `FIXED_PER_PERSON`, `FIXED_PER_UNIT`, `FIXED_PER_ROOM`) + `SURCHARGE`/`DISCOUNT`, cập nhật `ContractService.lastIndex`, gửi thông báo nếu không nháp.
   - **`PUT /api/v1/landlord/invoices/{id}`**: Body [InvoiceUpdateRequest.java](../backend/src/main/java/com/doan/core/business/dto/invoice/InvoiceUpdateRequest.java) (`{ dueDate, items, adjustments }`) → không cho sửa hóa đơn đã thanh toán/thanh lý/hủy/hoàn tiền, giữ `previousIndex` cũ để tính lại, chặn `grandTotal < paidAmount`.
3. **`PUT /api/v1/landlord/invoices/{id}/publish`** *(từ bảng, [BillDetailModal.tsx](../frontend/src/features/landlord/pages/bills/components/BillDetailModal.tsx), hoặc [CreateBillModal.tsx](../frontend/src/features/landlord/pages/bills/components/CreateBillModal.tsx))*: Phát hành hóa đơn từ `DRAFT` → `UNPAID` và gửi thông báo cho khách.
4. **`POST /api/v1/landlord/invoices/{id}/cancel`** *(qua [CancelBillModal.tsx](../frontend/src/features/landlord/pages/bills/components/CancelBillModal.tsx))*: Body [InvoiceCancelRequest.java](../backend/src/main/java/com/doan/core/business/dto/invoice/InvoiceCancelRequest.java) (`{ cancelReason }`) → đặt `CANCELLED` và rollback `ContractService.lastIndex` về `previousIndex`.
5. **`POST /api/v1/landlord/invoices/{id}/payment`** *(qua [ConfirmPaymentModal.tsx](../frontend/src/features/landlord/pages/bills/components/ConfirmPaymentModal.tsx))*: Body [InvoicePaymentRequest.java](../backend/src/main/java/com/doan/core/business/dto/invoice/InvoicePaymentRequest.java) (`{ paymentAmount, paymentMethod: 'BANK_TRANSFER', paymentNote? }`) → cộng dồn `paidAmount`, đủ tổng tiền chuyển `PAID`, thiếu chuyển `PARTIALLY_PAID`.
6. **`POST /api/v1/landlord/invoices/{id}/confirm-refund`** *(từ bảng hoặc [BillDetailModal.tsx](../frontend/src/features/landlord/pages/bills/components/BillDetailModal.tsx))*: Body `{}` ([InvoiceRefundRequest.java](../backend/src/main/java/com/doan/core/business/dto/invoice/InvoiceRefundRequest.java)) → chuyển `PENDING_REFUND` → `REFUND` và gửi thông báo cho khách.

#### 9. Xử lý Khiếu nại — Route `/landlord/complaints` — [ComplaintListPage.tsx](../frontend/src/features/landlord/pages/complaints/ComplaintListPage.tsx)
- **FE Hook**: [useComplaints.ts](../frontend/src/shared/hooks/landlord/useComplaints.ts) | **BE**: [`LandlordComplaintController`](../backend/src/main/java/com/doan/core/business/controller/landlord/LandlordComplaintController.java) → [`ComplaintServiceImpl`](../backend/src/main/java/com/doan/core/business/service/impl/ComplaintServiceImpl.java)
1. **`GET /api/v1/landlord/complaints`**: Query `{ page: 0, size: 10, status? }` ([LandlordComplaintFilterRequest.java](../backend/src/main/java/com/doan/core/business/dto/complaint/LandlordComplaintFilterRequest.java)) → `PageResponse<ComplaintResponse>`.
2. **`PUT /api/v1/landlord/complaints/{id}/handle`** *(qua [ComplaintProgressModal.tsx](../frontend/src/features/landlord/pages/complaints/components/ComplaintProgressModal.tsx))*: Body [ComplaintHandleRequest.java](../backend/src/main/java/com/doan/core/business/dto/complaint/ComplaintHandleRequest.java) (`{ status, resolutionNote }`) → cập nhật trạng thái (`PROCESSING`/`RESOLVED`/`REJECTED`), ghi `resolvedAt` nếu `RESOLVED`, gửi `Notification` (`COMPLAINT`) cho khách thuê.

#### 10. Lịch sử Báo xấu (Chủ trọ) — Route `/landlord/reports`
- Dùng lại trang [MyReportsPage.tsx](../frontend/src/features/tenant/pages/reports/MyReportsPage.tsx) (xem chi tiết tại Mục 2.4 #4).

---

### 2.6 Admin Portal (`AdminLayout` — `ROLE_ADMIN`)

#### 1. Thống kê Toàn sàn — Route `/admin` — [AdminDashboardPage.tsx](../frontend/src/features/admin/pages/AdminDashboardPage.tsx)
- **`GET /api/admin/analytics`**
  - **FE**: [`useAdminAnalytics()`](../frontend/src/shared/hooks/admin/useAdminAnalytics.ts) → [`adminService.getAnalytics()`](../frontend/src/shared/services/adminService.ts) (không param).
  - **Đầu ra**: [AdminAnalyticsResponse.java](../backend/src/main/java/com/doan/core/business/dto/dashboard/AdminAnalyticsResponse.java) (`totalUsers`, `newUsersThisMonth`, `totalLandlords`, `totalTenants`, `totalBuildings`, `totalRoommatePosts`, `successfulMatchRate`, `successfulGroupsCount`, `topAreas` 6 khu vực, `monthlyGrowthTrend` 6 tháng).
  - **BE**: [`AdminAnalyticsController.getAnalytics()`](../backend/src/main/java/com/doan/core/business/controller/admin/AdminAnalyticsController.java) *(không qua Service; chạy trực tiếp Native SQL qua `EntityManager` trên `users`, `buildings`, `roommate_posts`, `roommate_applications`)*.

#### 2. Kiểm duyệt Tin đăng Phòng trọ — Route `/admin/rooms/moderation` — [AdminRoomModerationPage.tsx](../frontend/src/features/admin/pages/AdminRoomModerationPage.tsx)
- **FE Service**: [roomModerationService.ts](../frontend/src/shared/services/roomModerationService.ts) (gọi trực tiếp từ Page)
- **BE**: [`AdminRoomModerationController`](../backend/src/main/java/com/doan/core/business/controller/admin/AdminRoomModerationController.java) *(tiêm trực tiếp `RoomRepository`, `UserRepository`, [RoomAuditLogServiceImpl](../backend/src/main/java/com/doan/core/business/service/impl/RoomAuditLogServiceImpl.java))*
1. **`GET /api/v1/admin/rooms/moderation`**: FE không truyền param (BE hỗ trợ optional `moderationStatus`, `minRiskScore`) → `List<RoomResponse>` (sắp xếp `riskScore DESC, id DESC`).
2. **`GET /api/v1/admin/rooms/{roomId}/moderation-detail`**: Trả [RoomModerationDetailResponse.java](../backend/src/main/java/com/doan/core/business/dto/room/RoomModerationDetailResponse.java) (`room`, `riskEvaluation` parse từ JSON, `auditLogs` lịch sử thay đổi).
3. **`POST /api/v1/admin/rooms/{roomId}/approve`**: Đặt `moderationStatus = "APPROVED"`, `status = AVAILABLE`, `isPublic = true`, ghi log `MODERATION_APPROVED`.
4. **`POST /api/v1/admin/rooms/{roomId}/reject`**: Body `{ reason }` → đặt `moderationStatus = "REJECTED"`, `status = STOPPED`, `isPublic = false`, ghi log `MODERATION_REJECTED`.
5. **`POST /api/v1/admin/rooms/{roomId}/unlock`**: Mở khóa tin bị khóa bản quyền ảnh → đặt `APPROVED`, `AVAILABLE`, `isPublic = true`, ghi log `MODERATION_UNLOCKED`.

#### 3. Duyệt Hồ sơ Xác minh Chủ trọ — Route `/admin/verifications` — [AdminVerificationsPage.tsx](../frontend/src/features/admin/pages/AdminVerificationsPage.tsx)
- **FE Service**: [landlordVerificationService.ts](../frontend/src/shared/services/landlordVerificationService.ts) (gọi trực tiếp từ Page)
- **BE**: [`AdminVerificationController`](../backend/src/main/java/com/doan/core/business/controller/admin/AdminVerificationController.java) → [`LandlordVerificationServiceImpl`](../backend/src/main/java/com/doan/core/business/service/impl/LandlordVerificationServiceImpl.java)
1. **`GET /api/v1/admin/verifications/overview`**: Không param → [LandlordVerificationOverviewStats.java](../backend/src/main/java/com/doan/core/business/dto/verification/LandlordVerificationOverviewStats.java) (`total`, `pending`, `verified`, `rejected`).
2. **`GET /api/v1/admin/verifications`**: Query `{ status?, search, page, size: 10 }` → `PageResponse<LandlordVerificationResponse>`.
3. **`POST /api/v1/admin/verifications/{id}/approve`**: Đặt hồ sơ `VERIFIED` và bật `user.landlordVerified = true`.
4. **`POST /api/v1/admin/verifications/{id}/reject`**: Body [LandlordVerificationRejectRequest.java](../backend/src/main/java/com/doan/core/business/dto/verification/LandlordVerificationRejectRequest.java) (`{ reason }`) → đặt `REJECTED` và lưu `landlordRejectionReason` lên `User`.

#### 4. Quản lý Tài khoản — Route `/admin/users` — [AdminUsersPage.tsx](../frontend/src/features/admin/pages/AdminUsersPage.tsx)
- **FE Hook / Service**: [useAdminUsers.ts](../frontend/src/shared/hooks/admin/useAdminUsers.ts) → [adminService.ts](../frontend/src/shared/services/adminService.ts)
- **BE**: [`AdminUserController`](../backend/src/main/java/com/doan/core/business/controller/admin/AdminUserController.java) → [`UserServiceImpl`](../backend/src/main/java/com/doan/core/business/service/impl/UserServiceImpl.java)
1. **`GET /api/admin/users`**: Query `{ page: 0, size: 10, keyword, role?, status? }` ([UserFilterRequest.java](../backend/src/main/java/com/doan/core/business/dto/user/UserFilterRequest.java)) → `PageResponse<UserDto>`.
2. **`POST /api/admin/users`**: Body [CreateAdminUserRequest.java](../backend/src/main/java/com/doan/core/business/dto/user/CreateAdminUserRequest.java) (`{ username, password, fullName, email, phone, role: 'ROLE_USER', enabled: true }`) → kiểm tra trùng username/email/SĐT, lưu User.
3. **`PUT /api/admin/users/{id}`**: Body [UpdateAdminUserRequest.java](../backend/src/main/java/com/doan/core/business/dto/user/UpdateAdminUserRequest.java) (`{ fullName, email, phone, role }`) → cập nhật có kiểm tra trùng email/SĐT.
4. **`POST /api/admin/users/{id}/toggle-lock`**: Body [ToggleLockUserRequest.java](../backend/src/main/java/com/doan/core/business/dto/user/ToggleLockUserRequest.java) (`{ locked, reason, duration }`, mặc định `duration: 'PERMANENT'`) → chặn tự khóa chính mình; khi khóa sẽ thu hồi Refresh Token & ẩn toàn bộ phòng của chủ trọ; khi mở khóa sẽ reset `failedLoginAttempts = 0`.

#### 5. Xử lý Báo xấu & Tranh chấp — Route `/admin/reports` — [AdminReportsPage.tsx](../frontend/src/features/admin/pages/AdminReportsPage.tsx)
- **FE Hook / Service**: [useReports.ts](../frontend/src/shared/hooks/admin/useReports.ts) → [adminService.ts](../frontend/src/shared/services/adminService.ts)
- **BE**: [`AdminReportController`](../backend/src/main/java/com/doan/core/business/controller/admin/AdminReportController.java) → [`ReportServiceImpl`](../backend/src/main/java/com/doan/core/business/service/impl/ReportServiceImpl.java)
1. **`GET /api/admin/reports`**: Query `{ page: 0, size: 10, keyword, status?, violationType? }` (`'ALL'`/chuỗi rỗng bị lược bỏ) → `PageResponse<ReportResponse>`.
2. **`POST /api/admin/reports/{id}/enforce`**: Body [EnforceReportRequest.java](../backend/src/main/java/com/doan/core/business/dto/report/EnforceReportRequest.java) (`{ action: 'DISMISS'|'WARN_USER'|'HIDE_ROOM'|'BAN_USER', conclusionNote }`).
   - **Luồng đại khái**: Kiểm tra đơn `PENDING` (`REPORT_ALREADY_HANDLED`). `DISMISS`: đóng đơn `REJECTED`; `WARN_USER`: tăng `warningCount` & bật cờ cảnh báo xấu; `HIDE_ROOM`: ẩn phòng + ghi `RoomAuditLog` + cảnh báo chủ trọ; `BAN_USER`: khóa vĩnh viễn chủ trọ, thu hồi token, ẩn toàn bộ phòng & tự xử lý các đơn `PENDING` khác cùng chủ trọ; đồng thời gửi `Notification` cho các bên liên quan.

---

## Phần 3: Các API Hệ thống Khác

### 3.1 API KYC & Python AI Service (Hiện chưa có màn hình FE gọi trực tiếp)
- **Backend [`KycController`](../backend/src/main/java/com/doan/core/business/controller/KycController.java) (`@PreAuthorize("isAuthenticated()")`) → [`KycServiceImpl`](../backend/src/main/java/com/doan/core/business/service/impl/KycServiceImpl.java) → [KycAiServiceClient.java](../backend/src/main/java/com/doan/core/business/service/KycAiServiceClient.java)**:
  - `POST /api/v1/secure/kyc/upload-bundle`: Upload đủ 3 ảnh (`frontCard`, `backCard`, `selfie`) + `idCardNumber` vào `uploads/secure/kyc`, kiểm tra trùng CCCD.
  - `POST /api/v1/secure/kyc/verify-ai`: Nhận `frontCard`, `backCard?`, `faceFile`, `livenessScore?` → gọi AI `/api/ai/kyc/verify` → đánh giá 3 tầng (`< 0.40` `AUTO_APPROVED`; `0.40..0.55` kiểm tra `livenessScore >= 70.0`; `> 0.55` từ chối) → nếu đạt bật `user.idCardVerified = true`, lưu `faceEmbedding` 512 chiều & thông tin CCCD.
  - `POST /api/v1/secure/kyc/scan-qr`: Nhận `frontCard` → gọi AI `/api/ai/kyc/scan-qr` → trả [QrCccdInfo.java](../backend/src/main/java/com/doan/core/business/dto/kyc/QrCccdInfo.java).
  - `POST /api/v1/secure/kyc/upload`, `GET /my-documents`, `GET /user/{userId}`, `GET /view/{fileKey}`, `GET /download/{fileKey}`, `DELETE /{documentType}`: Quản lý tài liệu KYC bảo mật (chỉ chính chủ, `ROLE_ADMIN`, hoặc chủ trọ đang quản lý tenant được xem).
- **Python AI Service (FastAPI :8001)** — [app.py](../AI_Service/app.py), [qr_scanner.py](../AI_Service/services/qr_scanner.py), [face_verifier.py](../AI_Service/services/face_verifier.py):
  - `GET /health`: Kiểm tra trạng thái sống của dịch vụ AI KYC.
  - `POST /api/ai/kyc/scan-qr`: Đọc QR trên CCCD đa tầng (ảnh gốc, crop góc trên phải `1.5x..3.0x`, CLAHE, Unsharp Masking, xoay góc) bằng WeChatQR & ZXing-C++ rồi parse theo chuẩn `|`.
  - `POST /api/ai/kyc/verify`: Quét QR + cắt ảnh chân dung CCCD + chọn khung hình nét nhất nếu là video (`cv2.Laplacian`) + so khớp khuôn mặt `DeepFace` (`ArcFace` + `retinaface`).

### 3.2 Các Endpoint Backend & FE Wrapper Khác Chưa Gắn Lên Route/Trang
- **Public Image Watermark** (`<img src="...">` lấy trực tiếp từ URL BE trả về):
  - `GET /api/v1/public/rooms/images/file/{fileKey}/watermarked` & `GET /api/v1/public/rooms/images/{id}/watermarked` ([`PublicRoomImageController`](../backend/src/main/java/com/doan/core/business/controller/PublicRoomImageController.java) + [ImageWatermarkUtil.java](../backend/src/main/java/com/doan/core/common/util/ImageWatermarkUtil.java)): Đọc ảnh từ kho bảo mật hoặc URL ngoài, đóng dấu watermark chéo `"STAYCONNECT.VN"` & trả JPEG.
- **Endpoint có sẵn nhưng chưa gọi từ Page FE**:
  - `GET /api/v1/public/amenities` ([`AmenityPublicController`](../backend/src/main/java/com/doan/core/business/controller/AmenityPublicController.java); FE wrapper [`amenityService`](../frontend/src/shared/services/amenityService.ts) / [useAmenities.ts](../frontend/src/shared/hooks/common/useAmenities.ts) chưa dùng, FE đang đọc [roomAmenities.ts](../frontend/src/shared/constants/roomAmenities.ts)).
  - `GET /api/v1/home/stats` ([`HomeController`](../backend/src/main/java/com/doan/core/business/controller/HomeController.java); FE [`authService.getHomeStats`](../frontend/src/shared/services/authService.ts)).
  - `GET /api/v1/notifications` ([`NotificationController`](../backend/src/main/java/com/doan/core/business/controller/NotificationController.java); FE [`notificationService.getMyNotifications`](../frontend/src/shared/services/notificationService.ts)).
  - `GET /api/v1/users/{id}` ([`UserController`](../backend/src/main/java/com/doan/core/business/controller/UserController.java)), `GET /api/admin/users/{id}`, `GET /api/admin/reports/{id}`, `GET /api/v1/admin/verifications/{id}`, `GET /api/v1/admin/rooms/{id}/audit-logs`.
  - `GET /api/v1/landlord/buildings/{id}`, `GET /api/v1/landlord/services/{id}`, `GET /api/v1/landlord/tenants/{id}`, `GET /api/v1/landlord/tenants/{id}/contracts`, `GET /api/v1/landlord/invoices/{id}`, `GET /api/v1/landlord/complaints/{id}`.
  - `GET /api/v1/landlord/verification/document/{fileKey}`, `GET /api/v1/landlord/verification/download/{fileKey}`, `GET /api/v1/admin/verifications/document/{fileKey}`.
  - `GET /api/v1/tenant/complaints/{id}`, `PUT/POST /api/v1/tenant/posts/{id}/lock`, `/complete` (và các component chưa gắn route: [PostExpiryBadge.tsx](../frontend/src/features/tenant/components/PostExpiryBadge.tsx), [RoommateGroupChatDrawer.tsx](../frontend/src/features/tenant/components/RoommateGroupChatDrawer.tsx), [ReportPostModal.tsx](../frontend/src/features/tenant/pages/post-detail/components/ReportPostModal.tsx)).

### 3.3 Background Schedulers & API Bên thứ 3
- **Schedulers** (`@EnableScheduling` trong [CoreApplication.java](../backend/src/main/java/com/doan/core/CoreApplication.java)):
  1. [`RoommatePostScheduler.autoCloseExpiredPosts()`](../backend/src/main/java/com/doan/core/business/scheduler/RoommatePostScheduler.java) (01:00 hằng ngày): Đóng các bài tìm ở ghép `OPEN` đã quá hạn `expiresAt`.
  2. [`RefreshTokenCleanupTask.purgeOldTokens()`](../backend/src/main/java/com/doan/core/common/task/RefreshTokenCleanupTask.java) (03:00 hằng ngày): Dọn dẹp Refresh Token hết hạn hoặc đã thu hồi quá 7 ngày.
- **API Geocoding ngoài hệ thống** ([locationGeocode.ts](../frontend/src/shared/utils/locationGeocode.ts), dùng tại [BuildingFormModal.tsx](../frontend/src/features/landlord/pages/buildings/components/BuildingFormModal.tsx), [RoomLocationSection.tsx](../frontend/src/shared/components/ui/RoomLocationSection.tsx), [LocationPickerModal.tsx](../frontend/src/shared/components/ui/LocationPickerModal.tsx)): `bigdatacloud.net` / `photon.komoot.io` / `nominatim.openstreetmap.org`.

---

## Phần 4: Phụ lục

### 4.1 Bảng Enum Chuẩn Hệ thống
| Enum | Các giá trị chuẩn | File định nghĩa |
| :--- | :--- | :--- |
| `Role` | `ROLE_ADMIN`, `ROLE_LANDLORD`, `ROLE_TENANT`, `ROLE_USER` | [Role.java](../backend/src/main/java/com/doan/core/business/entity/Role.java) |
| `UserStatus` | `ACTIVE`, `LOCKED` | [UserStatus.java](../backend/src/main/java/com/doan/core/business/enums/UserStatus.java) |
| `RoomStatus` | `AVAILABLE`, `OCCUPIED`, `UNDER_MAINTENANCE`, `STOPPED` | [RoomStatus.java](../backend/src/main/java/com/doan/core/business/enums/RoomStatus.java) |
| `BillingMethod` | `METER_INDEX`, `FIXED_PER_ROOM`, `FIXED_PER_PERSON`, `FIXED_PER_UNIT` | [BillingMethod.java](../backend/src/main/java/com/doan/core/business/enums/BillingMethod.java) |
| `ContractStatus` | `ACTIVE`, `SUPERSEDED`, `TERMINATED` | [ContractStatus.java](../backend/src/main/java/com/doan/core/business/enums/ContractStatus.java) |
| `InvoiceStatus` | `DRAFT`, `UNPAID`, `PARTIALLY_PAID`, `PAID`, `OVERDUE`, `CANCELLED`, `PENDING_REFUND`, `REFUND` | [InvoiceStatus.java](../backend/src/main/java/com/doan/core/business/enums/InvoiceStatus.java) |
| `InvoiceType` | `MONTHLY`, `TERMINATION` | [InvoiceType.java](../backend/src/main/java/com/doan/core/business/enums/InvoiceType.java) |
| `ComplaintStatus` | `PENDING`, `PROCESSING`, `RESOLVED`, `REJECTED` | [ComplaintStatus.java](../backend/src/main/java/com/doan/core/business/enums/ComplaintStatus.java) |
| `ComplaintSeverity` | `LOW`, `MEDIUM`, `HIGH`, `URGENT` | [ComplaintSeverity.java](../backend/src/main/java/com/doan/core/business/enums/ComplaintSeverity.java) |
| `RoommatePostStatus` | `OPEN`, `COMPLETED`, `CLOSED` | [RoommatePostStatus.java](../backend/src/main/java/com/doan/core/business/enums/RoommatePostStatus.java) |
| `RoommatePostType` | `HAS_ROOM`, `SEARCHING_ROOM` | [RoommatePostType.java](../backend/src/main/java/com/doan/core/business/enums/RoommatePostType.java) |
| `GenderPreference` | `ANY`, `MALE_ONLY`, `FEMALE_ONLY` | [GenderPreference.java](../backend/src/main/java/com/doan/core/business/enums/GenderPreference.java) |
| `ReportStatus` / `ReportEnforceAction` | `PENDING`, `RESOLVED`, `REJECTED` / `DISMISS`, `WARN_USER`, `HIDE_ROOM`, `BAN_USER` | [ReportStatus.java](../backend/src/main/java/com/doan/core/business/enums/ReportStatus.java), [ReportEnforceAction.java](../backend/src/main/java/com/doan/core/business/enums/ReportEnforceAction.java) |

### 4.2 Bảng Mã Lỗi Nghiệp vụ ([ErrorCode.java](../backend/src/main/java/com/doan/core/common/exception/ErrorCode.java))
- **Hệ thống**: `400` (`BAD_REQUEST`), `401` (`UNAUTHORIZED`), `403` (`FORBIDDEN`), `404` (`NOT_FOUND`), `409` (`CONFLICT`), `429` (`TOO_MANY_REQUESTS`), `500` (`INTERNAL_SERVER_ERROR`).
- **Auth (`AUTH_001..AUTH_018`)**: Trùng username/email, sai mật khẩu, bị khóa (`AUTH_005`), hết hạn/sai/tái sử dụng Refresh Token (`AUTH_008..010`), OTP sai/hết hạn/rate-limit/vượt 5 lần (`AUTH_013..017`), khóa tạm 15 phút (`AUTH_018`).
- **Tòa nhà, Phòng, Dịch vụ (`BLD_*`, `ROOM_*`, `SRV_*`)**: Tòa nhà đang có phòng ở (`BLD_003`), trùng tên phòng (`ROOM_002`), phòng không trống (`ROOM_003`), đang có hợp đồng (`ROOM_004`), có lịch sử/báo xấu (`ROOM_005`), thiếu tối thiểu 3 ảnh (`ROOM_006`), ảnh trùng bản quyền (`ROOM_007`), nội dung rủi ro cao (`ROOM_008`), khóa kiểm duyệt (`ROOM_009`), dịch vụ đang dùng (`SRV_003`).
- **Khách thuê, Hợp đồng, Hóa đơn (`TNT_*`, `CTR_*`, `INV_*`)**: Trùng CCCD đang thuê (`TNT_002`), đại diện không thể gỡ (`TNT_003`), đã liên kết (`TNT_004`), vượt sức chứa (`ROOM_006`), ngày hợp đồng sai (`CTR_004`), hóa đơn đã thanh toán (`INV_002`), trùng kỳ (`INV_003`), chỉ số mới nhỏ hơn cũ (`INV_004`).
- **KYC, Xác minh, Báo xấu (`KYC_*`, `LANDLORD_*`, `RPT_*`)**: Thiếu đủ 3 ảnh KYC (`KYC_003`), trùng CCCD (`KYC_004`), chưa xác minh chủ trọ (`LANDLORD_001`), tự báo xấu (`RPT_003`), trùng đơn `PENDING` (`RPT_004`).

### 4.3 Lưu ý Kỹ thuật Quan trọng
1. **Giao dịch khi phát hiện rủi ro phòng ([`RoomServiceImpl.createRoom()`](../backend/src/main/java/com/doan/core/business/service/impl/RoomServiceImpl.java))**: Phương thức dùng `@Transactional` nhưng không có `noRollbackFor = BaseException.class`, nên khi ném `ROOM_STOLEN_IMAGES_DETECTED` hoặc `ROOM_CONTENT_RISK_REJECTED`, Spring sẽ rollback giao dịch lưu `Room`/`RoomAuditLog`.
2. **Phân quyền [`LandlordVerificationController`](../backend/src/main/java/com/doan/core/business/controller/landlord/LandlordVerificationController.java)**: Dùng `@PreAuthorize("isAuthenticated()")` thay vì `hasAnyRole('LANDLORD', 'ADMIN')`; quyền xem/tải tài liệu được kiểm tra theo chính chủ hoặc `ROLE_ADMIN`.
3. **Alias `kickMember` không truyền `postId`**: Endpoint `/api/v1/tenant/applications/{applicationId}/kick` gán `targetPostId = applicationId` khi `postId == null` (FE luôn gọi đúng đường dẫn đầy đủ `/posts/${postId}/applications/${applicationId}/kick`).
4. **Module Chat `/chat`**: [ChatPage.tsx](../frontend/src/features/chat/pages/ChatPage.tsx) dùng mock store cục bộ; chat thời gian thực thật hoạt động ở [RoommateChatDock.tsx](../frontend/src/features/tenant/components/RoommateChatDock.tsx).
