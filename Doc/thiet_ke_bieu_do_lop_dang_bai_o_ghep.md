# Thiết Kế Biểu Đồ Lớp Chi Tiết — Module Đăng Bài & Quản Lý Nhóm Ở Ghép (Roommate Posting)

> **Hệ thống**: Roomi — Quản lý nhà trọ & ghép người ở ghép  
> **Phạm vi nghiệp vụ (UC 11 – UC 15 phía Người thuê)**: Đăng bài tìm bạn ở ghép từ 4 nguồn phòng (`MY_ROOM`, `PLATFORM_ROOM`, `UNLISTED_ROOM`, `NO_ROOM`), quản lý tin đăng của tôi (lọc, đóng, mở lại, hoàn thành, gia hạn +30 ngày, tự động đóng khi hết hạn), quản lý đơn ứng tuyển & thành viên nhóm (duyệt, từ chối, kick thành viên, rời nhóm, chat nhóm).  
> **Nguồn kiểm chứng**: Đọc trực tiếp từ mã nguồn thực tế Backend (Spring Boot / Java 21) và Frontend (React 19 / TypeScript).  
> **File PlantUML kèm theo**: [class_diagram_roommate_post_management.puml](file:///E:/DoAnTotNgiep/Doc/class_diagram_roommate_post_management.puml)

---

## 1. Các lớp tham gia

### 1.1. Tầng Giao diện Frontend (`frontend/src/features/tenant/pages/my-posts/`)

Các lớp biểu diễn đúng **Pages, Drawers & Modals** thực tế (không tách hook, service JS hay TS interface; thuộc tính là dữ liệu hiển thị + các ô input nhập liệu; phương thức là các hàm xử lý sự kiện & gọi API):

1. **`MyRoommatePostsPage`** (`MyRoommatePostsPage.tsx`, route `/tenant/posts`, `/tenant/create-post` redirect sang `/tenant/posts?create=true`):
   - Thuộc tính hiển thị & bộ lọc: `posts`, `applications`, `selectedPost`, `selectedApplicant`, `searchKeywordInput`, `statusFilterSelect`, `hasRoomFilterSelect`, `page`, `size`, `createModalOpen`, `drawerOpen`, `reviewModalOpen`, `rejectModalOpen`, `rejectReason`.
   - Hàm xử lý: `handleOpenChat`, `handleOpenApplications`, `handleOpenReview`, `handleApprove`, `handleReject`, `handleKickMember`, `handleCompletePost`, `handleClosePost`, `handleReopenPost`, `handleLeaveGroup`.
2. **`CreatePostModal`** (`components/CreatePostModal.tsx`):
   - Ô input & thông tin hiển thị: `postSource` (`MY_ROOM` / `PLATFORM_ROOM` / `UNLISTED_ROOM` / `NO_ROOM`), `titleInput`, `descriptionInput`, `budgetInput`, `roomPriceDisplay`, `neededRoommatesStepper` (1..5), `sharePriceDisplay` (`roomPrice / (neededRoommates + 1)`), `genderPreferenceGroup`, `isNoSmokingGroup`, `isPetFriendlyGroup`, `isAutoApproveSwitch`, `mapModalAreaPicker`, `uploadedImages`.
   - Hàm xử lý: `handleSelectSource`, `handlePickPlatformRoom`, `handleUploadFiles` (tối đa 8 ảnh), `handleNoRoomProvinceChange`, `handleNoRoomWardChange`, `confirmMapArea` (reverse geocode tọa độ), `handleOk`.
3. **`PostSourceSection`** (`components/PostSourceSection.tsx`):
   - Hiển thị 4 nút chọn nguồn phòng (`sourceButtons`), `contractSelect` (nếu có > 1 hợp đồng `ACTIVE`), `myRoomDisplay`, `selectedPlatformRoomDisplay`, `unlistedLocationInputs`, `noRoomProvinceSelect`, `noRoomWardSelect`, `roomAddressInput`.
4. **`RoomSelectModal`** (`components/RoomSelectModal.tsx`):
   - Modal chọn phòng công khai đang có trên sàn Roomi: `keywordInput`, `provinceSelect`, `wardSelect`, `roomsGrid`, `selectedRoomId`, `page`, `totalElements` cùng `handleSearch`, `onSelect`, `onCancel`.
5. **`ApplicantDrawer`** (`components/ApplicantDrawer.tsx`):
   - Ngăn kéo quản lý đơn ứng tuyển & thành viên nhóm: `post`, `pendingApplicationsTable`, `groupMembersTable`, và các hành động `onOpenReview`, `onKickMember`, `onCompletePost`, `onClosePost`, `onReopenPost`, `onOpenChat`.
6. **`ReviewApplicantModal`** (`components/ReviewApplicantModal.tsx`) & **`RejectApplicantModal`** (`components/RejectApplicantModal.tsx`):
   - Xem hồ sơ ứng viên (`applicantSummaryDisplay`, `isGroupFullWarning`), duyệt vào nhóm (`onApprove`) hoặc nhập lý do từ chối (`reasonInput`, `onConfirm`).

### 1.2. Tầng Backend (Spring Boot / Java 21)

1. **Controller**: `TenantRoommateController` (`/api/v1/tenant`), inject `RoommateServiceImpl` và `RoommateGroupChatServiceImpl`.
2. **Services & Scheduler**:
   - `RoommateServiceImpl`: Toàn bộ nghiệp vụ tìm kiếm, xem chi tiết, lọc tin của tôi, tạo bài đăng (`createPost`), đóng/mở/hoàn thành tin, nộp đơn (`applyToGroup`), xem đơn, duyệt (`approveApplication`), từ chối (`rejectApplication`), rời nhóm (`leavePost`), kick thành viên (`kickMember`).
   - `RoommateGroupChatServiceImpl`: Gia hạn tin đăng thêm 30 ngày (`renewPost`) và kiểm tra thành viên / lưu & broadcast chat nhóm.
   - `RoommatePostScheduler`: Job định kỳ `01:00` hằng ngày (`autoCloseExpiredPosts`) tự động đóng các bài đăng `OPEN` đã quá `expiresAt`.
   - Common: `SecurityUtils`, `BaseException`, `ErrorCode`, `ObjectMapper`.
3. **DTOs**:
   - Request: `TenantMyRoommatePostFilterRequest` và `RoommatePostSearchRequest` (đều kế thừa `PagingRequest`), `RoommatePostRequest`, `RoommateApplicationRequest`, `TenantRejectApplicationRequest`.
   - Response: `RoommatePostResponse` (chứa `PostRoomInfo`), `PostServiceDto`, `RoommateMemberDto`, `RoommateApplicationResponse`, `UserSummary`, `PageResponse<T>`.
4. **Repositories**: `RoommatePostRepository`, `RoommateApplicationRepository`, `UserRepository`, `RoomRepository`, `ContractRepository`, `RoommateChatMessageRepository`.
5. **Entities & Enums**:
   - Entities kế thừa `BaseEntity`: `RoommatePost`, `RoommateApplication`, `RoommateChatMessage`, `User`, `Room`, `Building`, `Contract`, `ContractTenant`, `Tenant`, `UtilityService`.
   - Entities độc lập: `RoommatePostImage`, `RoomImage`, `ContractService`.
   - Enums: `RoommatePostType`, `RoommatePostStatus`, `RoommateApplicationStatus`, `GenderPreference`, `Gender`, `BillingMethod`, `ContractStatus`, `TenantLinkStatus`, `RoomStatus`.

---

## 2. Luồng nghiệp vụ chính

### 2.1. Tạo bài đăng tìm bạn ở ghép (`createPost`)
1. Trên `CreatePostModal`, người dùng chọn 1 trong 4 nguồn phòng:
   - **`MY_ROOM` (Phòng đang thuê)**: Lấy từ hợp đồng `ACTIVE` có phòng của user. Backend tìm hợp đồng đang hiệu lực gắn với user (`contractRepository.findActiveContractByUserIdAndRoomId(userId, TenantLinkStatus.LINKED, roomId)`), snapshot dịch vụ từ `ContractService` (nếu có) hoặc fallback sang `Room.services`, lấy `totalRoomPrice = activeContract.getRentPrice()`.
   - **`PLATFORM_ROOM` (Phòng trên sàn)**: Chọn phòng từ `RoomSelectModal`, backend snapshot dịch vụ từ `Room.services` và lấy `totalRoomPrice = room.getListedPrice()`.
   - **`UNLISTED_ROOM` (Phòng ngoài sàn)**: Không truyền `roomId`, người dùng nhập ngân sách, chọn vị trí trên bản đồ và tải tối thiểu 1 ảnh phòng (`uploadedImages`, tối đa 8 ảnh) lưu vào `RoommatePostImage`.
   - **`NO_ROOM` (Chưa có phòng)**: Khoanh vùng khu vực & bán kính trên bản đồ (`latitude`, `longitude`, `radiusKm`, mặc định Hà Nội `21.0285, 105.8048`, `3.0 km` nếu không chọn).
2. `RoommateServiceImpl.createPost()` kiểm tra ràng buộc `sharePrice <= totalRoomPrice` (nếu vượt ném `BAD_REQUEST`), serialize danh sách `PostServiceDto` thành JSON vào `serviceDetails`, tự suy ra `postType` (`HAS_ROOM` nếu có `roomId`, ngược lại `SEARCHING_ROOM`), gán `status = OPEN`, `currentRoommates = 1`, `expiresAt = now() + 30 ngày`, lưu `RoommatePost` (cùng cascade `RoommatePostImage`) và trả về `RoommatePostResponse`.

### 2.2. Quản lý bài đăng, đơn ứng tuyển & thành viên nhóm
- **Xem tin của tôi (`getMyPosts`)**: Lọc cả tin user làm tác giả lẫn tin user là thành viên đã `APPROVED` (`filterUserPosts`), enrich thêm trạng thái ứng tuyển và quyền thành viên (`enrichWithUserContext`).
- **Đóng / Mở lại / Hoàn thành / Gia hạn**:
  - Chỉ tác giả mới có quyền `closePost` (`CLOSED`), `reopenPost` (`OPEN` + gia hạn `expiresAt` nếu hết hạn), `lockGroup` (`COMPLETED` — ngừng nhận đơn mới), và `renewPost` (+30 ngày, mở lại nếu đang `CLOSED`).
  - `RoommatePostScheduler.autoCloseExpiredPosts()` tự động chuyển các tin `OPEN` quá `expiresAt` sang `CLOSED`.
- **Ứng tuyển & Duyệt / Từ chối / Kick / Rời nhóm**:
  - `applyToGroup`: Chặn tự ứng tuyển hoặc bài không `OPEN`. Nếu `isAutoApprove == true` và nhóm chưa đầy (`currentRoommates < neededRoommates + 1`), tự duyệt `APPROVED` và tăng `currentRoommates`.
  - `approveApplication`: Kiểm tra còn chỗ (`currentRoommates < maxCapacity`); nếu đã đủ người ném `BAD_REQUEST` yêu cầu kick bớt thành viên cũ trước.
  - `rejectApplication`: Đổi trạng thái sang `REJECTED` kèm `rejectReason`.
  - `kickMember`: Chủ bài mời thành viên `APPROVED` rời nhóm (chuyển `REJECTED` + giảm `currentRoommates`).
  - `leavePost`: Nếu là tác giả → đóng bài (`CLOSED`); nếu là ứng viên/thành viên → giảm `currentRoommates` (nếu từng `APPROVED`) và xóa `RoommateApplication`.

---

## 3. Các mối quan hệ trong Biểu đồ lớp

- **Generalization (`<|--`)**: `BaseEntity` là lớp cha của `RoommatePost`, `RoommateApplication`, `RoommateChatMessage`, `User`, `Room`, `Building`, `Contract`, `ContractTenant`, `Tenant`, `UtilityService`; `PagingRequest` là lớp cha của `TenantMyRoommatePostFilterRequest` và `RoommatePostSearchRequest`.
- **Composition (`*--`)**: `MyRoommatePostsPage` chứa `CreatePostModal`, `ApplicantDrawer`, `ReviewApplicantModal`, `RejectApplicantModal`; `CreatePostModal` chứa `PostSourceSection`, `RoomSelectModal`; `RoommatePost` sở hữu `RoommatePostImage`; `Room` sở hữu `RoomImage`; `Contract` sở hữu `ContractService` & `ContractTenant`; `RoommatePostResponse` lồng `UserSummary`, `PostRoomInfo`, `PostServiceDto`, `RoommateMemberDto`.
- **Aggregation (`o--`)**: `TenantRoommateController` giữ `RoommateServiceImpl` & `RoommateGroupChatServiceImpl`; các Service & Scheduler giữ các Repository và `ObjectMapper`; `BaseException` giữ `ErrorCode`; `Room` giữ tập `UtilityService`.
- **Association (`--`)**: Kết nối View ↔ `TenantRoommateController`, Controller/Service ↔ DTOs, `RoommatePost` ↔ `User` / `Room`, `RoommateApplication` ↔ `RoommatePost` / `User`, `RoommateChatMessage` ↔ `RoommatePost` / `User`, và các Enum.
