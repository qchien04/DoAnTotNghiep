# Thiết Kế Biểu Đồ Lớp Chi Tiết — Module Quản Lý Bài Đăng & Nhóm Ở Ghép

> **Hệ thống**: Roomi — Quản lý nhà trọ & ghép người ở ghép  
> **Phạm vi nghiệp vụ**: Toàn bộ chức năng quản lý tin đăng ở ghép của người thuê (trưởng nhóm và thành viên đã được duyệt): xem/lọc danh sách bài đăng của tôi, theo dõi thời hạn & gia hạn +30 ngày, tự động đóng bài quá hạn, chuyển trạng thái bài đăng (`OPEN` / `COMPLETED` / `CLOSED`), duyệt/từ chối đơn ứng tuyển, kick thành viên, rời nhóm và trò chuyện nhóm theo thời gian thực (REST + STOMP WebSocket). *(Lưu ý: Vai trò Admin không có module quản lý bài đăng ở ghép trong mã nguồn).*  
> **File PlantUML kèm theo**: [class_diagram_manage_roommate_posts.puml](file:///E:/DoAnTotNgiep/Doc/class_diagram_manage_roommate_posts.puml)

---

## 1. Các lớp tham gia

### 1.1. Tầng Giao diện Frontend (`frontend/src/features/tenant/`)

Tuân thủ quy ước thiết kế: chỉ biểu diễn các **Pages, Drawers & Modals** thực tế; không tách hook, TS type hay service JS thành class riêng. Thuộc tính là thông tin hiển thị và ô nhập liệu; phương thức là các hàm `handle...` / `on...` và action gọi API.

1. **`MyRoommatePostsPage`** ([MyRoommatePostsPage.tsx](file:///E:/DoAnTotNgiep/frontend/src/features/tenant/pages/my-posts/MyRoommatePostsPage.tsx), route `/tenant/posts`):
   - **Hiển thị & bộ lọc**: `postsDisplay` (bảng bài đăng, giá share, tiến độ `currentRoommates / (neededRoommates + 1)`, thời hạn còn lại, trạng thái), `searchKeywordInput` (tìm theo tiêu đề, khu vực), `statusFilterSelect` (`ALL` / `OPEN` / `COMPLETED` / `CLOSED`), `hasRoomFilterSelect` (`ALL` / `HAS_ROOM` / `NO_ROOM`), `page`, `size`, `selectedPost`, `applications`, `selectedApplicant`, các cờ mở drawer/modal (`createModalOpen`, `drawerOpen`, `reviewModalOpen`, `rejectModalOpen`) và `rejectReasonInput`.
   - **Hàm xử lý**: `handleOpenChat`, `handleOpenApplications`, `handleOpenReview`, `handleApprove`, `handleReject`, `handleKickMember`, `handleCompletePost`, `handleClosePost`, `handleReopenPost`, `renewPost`, `handleLeaveGroup`.
2. **`ApplicantDrawer`** ([ApplicantDrawer.tsx](file:///E:/DoAnTotNgiep/frontend/src/features/tenant/pages/my-posts/components/ApplicantDrawer.tsx)):
   - Ngăn kéo bên phải hiển thị 2 tab: `pendingApplicationsTable` (đơn chờ duyệt) và `groupMembersTable` (trưởng nhóm + thành viên đã `APPROVED`), kèm nút chuyển sang chat (`onOpenChat`), hoàn thành (`onCompletePost`), đóng (`onClosePost`), mở lại (`onReopenPost`), xem hồ sơ (`onOpenReview`) và mời rời nhóm (`onKickMember`).
3. **`ReviewApplicantModal`** ([ReviewApplicantModal.tsx](file:///E:/DoAnTotNgiep/frontend/src/features/tenant/pages/my-posts/components/ReviewApplicantModal.tsx)) & **`RejectApplicantModal`** ([RejectApplicantModal.tsx](file:///E:/DoAnTotNgiep/frontend/src/features/tenant/pages/my-posts/components/RejectApplicantModal.tsx)):
   - `ReviewApplicantModal`: Hiển thị hồ sơ ứng viên (`applicant`), cảnh báo `isGroupFullWarning` khi `currentRoommates >= neededRoommates + 1`, hỗ trợ `onApprove` và `onOpenReject`.
   - `RejectApplicantModal`: Nhập lý do từ chối (`reasonInput`) qua `onReasonChange` và xác nhận qua `onConfirm`.
4. **`RoommateGroupChatDrawer`** ([RoommateGroupChatDrawer.tsx](file:///E:/DoAnTotNgiep/frontend/src/features/tenant/components/RoommateGroupChatDrawer.tsx)):
   - Ngăn kéo trò chuyện nhóm theo `postId`, hiển thị `postTitleDisplay`, `messagesList`, trạng thái kết nối WebSocket (`isConnected`), ô nhập `inputTextArea` và các thao tác `handleSend`, `handleKeyDown`, `handleLeave`.
5. **`RoommateChatDock`** ([RoommateChatDock.tsx](file:///E:/DoAnTotNgiep/frontend/src/features/tenant/components/RoommateChatDock.tsx)):
   - Cửa sổ nổi đa năng góc phải màn hình gồm 2 phần: danh sách nhóm ở ghép đang tham gia (lọc bằng `roomQueryInput`) và cửa sổ nhóm chat đang chọn (`activeTab` chuyển giữa `'chat'` và `'manage'`). Tích hợp đầy đủ cả chat real-time (`handleSend`, `handleKeyDown`) lẫn thao tác quản lý nhanh (`handleQuickApprove`, `handleConfirmReject`, `handleKick`, `handleCompletePost`, `handleTogglePostStatus`, `handleLeave`) thông qua `ReviewApplicantModal` và `RejectApplicantModal`.
6. **`CreatePostModal`** ([CreatePostModal.tsx](file:///E:/DoAnTotNgiep/frontend/src/features/tenant/pages/my-posts/components/CreatePostModal.tsx)):
   - Modal tạo bài đăng được mở trực tiếp từ nút **Đăng tin tìm bạn** trên `MyRoommatePostsPage`.

### 1.2. Tầng Backend (Spring Boot / Java 21)

1. **Controllers** (`com.doan.core.business.controller.tenant`):
   - **`TenantRoommateController`** ([TenantRoommateController.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/controller/tenant/TenantRoommateController.java)): Cung cấp các REST endpoint dưới `/api/v1/tenant` cho quản lý tin đăng (`getMyPosts`, `getPostById`, `closePost`, `reopenPost`, `lockGroup`, `renewPost`, `leavePost`), quản lý đơn & thành viên (`getPostApplications`, `approveApplication`, `rejectApplication`, `kickMember`), và chat REST (`getGroupMessages`, `sendGroupMessage`).
   - **`RoommateChatWebSocketController`** ([RoommateChatWebSocketController.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/controller/tenant/RoommateChatWebSocketController.java)): Lắng nghe `@MessageMapping("/roommate-group.send.{postId}")` qua STOMP, kiểm tra `senderId` và `content` rồi gọi `RoommateGroupChatServiceImpl.saveAndBroadcastMessage`.
2. **Services, Scheduler & Common**:
   - **`RoommateServiceImpl`** ([RoommateServiceImpl.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/service/impl/RoommateServiceImpl.java)): Xử lý lọc tin của tôi (`getMyPosts`), chi tiết bài (`getPostById`), đóng (`closePost`), mở lại (`reopenPost`), khóa nhóm/hoàn thành (`lockGroup`), lấy danh sách đơn (`getPostApplications`), duyệt (`approveApplication`), từ chối (`rejectApplication`), rời nhóm (`leavePost`), mời rời nhóm (`kickMember`), cùng các hàm nội bộ `findPostOrThrow`, `findApplicationOrThrow`, `verifyAuthor`, `enrichWithUserContext`.
   - **`RoommateGroupChatServiceImpl`** ([RoommateGroupChatServiceImpl.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/service/impl/RoommateGroupChatServiceImpl.java)): Kiểm tra quyền thành viên nhóm (`isMemberOfGroup`: là tác giả hoặc có đơn `APPROVED`), lấy lịch sử tin nhắn (`getGroupMessages`), lưu & phát broadcast WebSocket tới `/topic/roommate-group.{postId}` (`saveAndBroadcastMessage`), và gia hạn tin đăng thêm 30 ngày (`renewPost`).
   - **`RoommatePostScheduler`** ([RoommatePostScheduler.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/scheduler/RoommatePostScheduler.java)): Chạy định kỳ mỗi ngày lúc `01:00` (`@Scheduled(cron = "0 0 1 * * ?")`) qua `autoCloseExpiredPosts()` để tự động đóng các bài đăng `OPEN` có `expiresAt < now`.
   - **`SimpMessagingTemplate`**, **`SecurityUtils`**, **`BaseException`**, **`ErrorCode`**.
3. **DTOs** (`com.doan.core.business.dto.roommate`):
   - Input: `TenantMyRoommatePostFilterRequest` (kế thừa `PagingRequest`), `TenantRejectApplicationRequest`, `SendChatMessageRequest`.
   - Output: `RoommatePostResponse` (kèm `UserSummary`, `PostRoomInfo`, `PostServiceDto`, `RoommateMemberDto`), `RoommateApplicationResponse`, `ChatMessageResponse`, `PageResponse<T>`.
4. **Repositories** (`com.doan.core.business.repository`):
   - `RoommatePostRepository`, `RoommateApplicationRepository`, `RoommateChatMessageRepository`, `UserRepository`.
5. **Entities & Enums** (`com.doan.core.business.entity` & `enums`):
   - Entities kế thừa `BaseEntity`: `RoommatePost`, `RoommateApplication`, `RoommateChatMessage`, `User`, `Room`.
   - Entity phụ thuộc: `RoommatePostImage`.
   - Enums: `RoommatePostType` (`HAS_ROOM`, `SEARCHING_ROOM`), `RoommatePostStatus` (`OPEN`, `COMPLETED`, `CLOSED`), `RoommateApplicationStatus` (`PENDING`, `APPROVED`, `REJECTED`), `GenderPreference`, `Gender`, `BillingMethod`, `RoomStatus`.

---

## 2. Luồng nghiệp vụ quản lý chi tiết

1. **Lọc & hiển thị bài đăng của tôi (`GET /api/v1/tenant/posts/my-posts`)**:
   - `MyRoommatePostsPage` gửi `page`, `size`, `keyword`, `status`, `hasRoom` tới `TenantRoommateController.getMyPosts()`.
   - `RoommateServiceImpl.getMyPosts()` gọi `RoommatePostRepository.filterUserPosts(...)` để trả về cả bài user là **tác giả** lẫn bài user đã được duyệt **`APPROVED`** (thành viên nhóm), đồng thời `enrichWithUserContext()` bổ sung thông tin thành viên và trạng thái ứng tuyển.
2. **Quản lý vòng đời & thời hạn bài đăng**:
   - **Đóng tin (`closePost`)**, **Hoàn thành / Khóa nhóm (`lockGroup`)**, **Mở lại (`reopenPost`)**: Chỉ tác giả (`verifyAuthor`) được phép thay đổi trạng thái `RoommatePostStatus` giữa `OPEN`, `COMPLETED` và `CLOSED`. Riêng khi mở lại bài gắn phòng (`room != null`), hệ thống kiểm tra qua `ContractRepository`: nếu tác giả không còn hợp đồng `ACTIVE` mà hợp đồng đã bị thanh lý (`TERMINATED`) sau khi tạo bài hoặc phòng không còn `AVAILABLE`, sẽ từ chối mở lại.
   - **Gia hạn +30 ngày (`POST /api/v1/tenant/posts/{id}/renew`)**: `RoommateGroupChatServiceImpl.renewPost()` kiểm tra tác giả, cộng thêm 30 ngày vào `expiresAt` (tính từ `currentExpiry` nếu còn hạn hoặc từ `now` nếu đã quá hạn) và tự chuyển lại `OPEN` nếu bài đang `CLOSED` (áp dụng cùng kiểm tra điều kiện phòng/hợp đồng như `reopenPost`).
   - **Tự động đóng hết hạn**: `RoommatePostScheduler.autoCloseExpiredPosts()` quét các bài `OPEN` có `expiresAt < now` bằng `findByStatusAndExpiresAtBefore(...)`, set `CLOSED` và `saveAll(...)`.
3. **Quản lý đơn ứng tuyển & thành viên nhóm**:
   - `getPostApplications(id)` lấy toàn bộ đơn của bài đăng; Frontend (`ApplicantDrawer` / `RoommateChatDock`) tách thành 2 tab **Đơn chờ duyệt** (`PENDING`) và **Thành viên nhóm** (tác giả + các đơn `APPROVED`).
   - `approveApplication(id)`: Kiểm tra sức chứa nhóm (`currentRoommates < neededRoommates + 1`), chuyển đơn sang `APPROVED` và tăng `currentRoommates`.
   - `rejectApplication(id, request)`: Chuyển đơn sang `REJECTED` kèm lý do `rejectReason`.
   - `kickMember(postId, applicationId)`: Chủ bài loại thành viên đã duyệt khỏi nhóm, cập nhật đơn và giảm `currentRoommates`.
   - `leavePost(postId)`: Chủ bài rời sẽ đóng bài đăng; thành viên rời sẽ giảm `currentRoommates` và xóa bản ghi đơn ứng tuyển.
4. **Trò chuyện nhóm Real-time**:
   - Khi mở chat từ `MyRoommatePostsPage`, `ApplicantDrawer` hoặc `RoommateChatDock`, Frontend gọi `GET /api/v1/tenant/posts/{id}/messages` để nạp lịch sử.
   - `RoommateGroupChatServiceImpl.isMemberOfGroup()` xác thực user phải là tác giả hoặc có đơn `APPROVED`.
   - Khi gửi tin qua STOMP (`/app/roommate-group.send.{postId}` → `RoommateChatWebSocketController.handleGroupMessage`) hoặc REST (`POST /api/v1/tenant/posts/{id}/messages`), `saveAndBroadcastMessage()` lưu `RoommateChatMessage` và phát `ChatMessageResponse` qua `SimpMessagingTemplate.convertAndSend("/topic/roommate-group." + postId, response)`.

---

## 3. Quan hệ trong Biểu đồ lớp

- **Generalization (`<|--`)**: `BaseEntity` là lớp cha của `RoommatePost`, `RoommateApplication`, `RoommateChatMessage`, `User`, `Room`; `PagingRequest` là lớp cha của `TenantMyRoommatePostFilterRequest`.
- **Composition (`*--`)**: `MyRoommatePostsPage` chứa `ApplicantDrawer` và `CreatePostModal`; `RoommatePost` sở hữu `RoommatePostImage`; `RoommatePostResponse` lồng `UserSummary`, `PostRoomInfo`, `PostServiceDto`, `RoommateMemberDto`; `RoommateApplicationResponse` lồng `UserSummary`.
- **Aggregation (`o--`)**: `MyRoommatePostsPage` và `RoommateChatDock` tái sử dụng `ReviewApplicantModal` và `RejectApplicantModal`; `TenantRoommateController` giữ `RoommateServiceImpl` và `RoommateGroupChatServiceImpl`; `RoommateChatWebSocketController` giữ `RoommateGroupChatServiceImpl`; `RoommateServiceImpl`, `RoommateGroupChatServiceImpl` và `RoommatePostScheduler` giữ các Repository tương ứng và `SimpMessagingTemplate`; `BaseException` giữ `ErrorCode`.
- **Association (`--`)**: Kết nối liền không mũi tên giữa các lớp View ↔ `TenantRoommateController` / `RoommateChatWebSocketController`, Controller/Service ↔ DTOs, Entities ↔ Entities (`RoommatePost` ↔ `User` / `Room`, `RoommateApplication` ↔ `RoommatePost` / `User`, `RoommateChatMessage` ↔ `RoommatePost` / `User`) và các Enum.
