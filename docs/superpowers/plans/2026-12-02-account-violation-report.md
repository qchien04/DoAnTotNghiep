# Kế Hoạch Triển Khai Chức Năng Tố Cáo Tài Khoản & Cảnh Báo Xấu (`TASK-REPORT-01`)

> **Mục tiêu:** Cho phép cả **Chủ trọ (`ROLE_LANDLORD`)** và **Người dùng/Người thuê (`ROLE_TENANT`, `ROLE_USER`)** tại **Trang cá nhân** tìm kiếm tên tài khoản người bị tố cáo, nhập lời tố cáo và tải lên ảnh chứng minh để gửi tới **Admin**. Admin xem xét ảnh chứng minh và duyệt/từ chối tố cáo; sau khi duyệt, tài khoản bị tố cáo sẽ được gắn **Cảnh báo xấu** hiển thị công khai trên hệ thống.

**Tech Stack:** Spring Boot 3.4, Java 21 LTS, PostgreSQL / Spring Data JPA, React 19, TypeScript, Tailwind CSS v4 (Semantic Tokens), Ant Design, TanStack React Query v5.

---

## Global Constraints
- Tuân thủ Quy tắc 0 trong `AGENTS.md`: Không code thừa, không adapter chắp vá, đồng bộ Enum 100% giữa BE, FE và DB (`PENDING`, `APPROVED`, `REJECTED`).
- Strict OOP Composition: DTO trả về đối tượng liên kết lồng nhau (`UserDto reporter`, `UserDto targetUser`, `UserDto reviewedBy`), tránh bẻ phẳng rời rạc lặp lại khi biểu diễn thực thể người dùng.
- Toàn bộ API danh sách/tìm kiếm trả về `ResponseEntity<PageResponse<T>>`, sắp xếp & lọc trực tiếp tại Database qua `Pageable` + JPQL `WHERE`.
- Service tự lấy định danh người dùng đang đăng nhập qua `SecurityUtils.getCurrentUserId()`, không truyền thủ công từ Controller.
- Frontend dùng 100% Semantic Theme Tokens (`bg-stay-card-bg`, `bg-stay-bg-app`, `text-stay-text`, `border-stay-border`, `bg-stay-primary`...), tách riêng Query Hooks và Mutation Hooks có `onError` hiển thị `message.error(...)`.

---

## Task 1: Database Schema, Enums & Entities (`TASK-REPORT-01-DB`)

**Files:**
- Modify: `backend/src/main/java/com/doan/core/business/entity/User.java`
- Create: `backend/src/main/java/com/doan/core/business/enums/ViolationReportType.java`
- Create: `backend/src/main/java/com/doan/core/business/enums/ViolationReportStatus.java`
- Create: `backend/src/main/java/com/doan/core/business/enums/ViolationAdminAction.java`
- Create: `backend/src/main/java/com/doan/core/business/entity/ViolationReport.java`
- Create: `backend/src/main/java/com/doan/core/business/entity/ViolationReportEvidence.java`
- Create: `backend/src/main/java/com/doan/core/business/repository/ViolationReportRepository.java`
- Modify: `backend/src/main/java/com/doan/core/business/repository/UserRepository.java`
- Modify: `backend/src/main/resources/schema.sql`
- Modify: `backend/src/main/java/com/doan/core/common/exception/ErrorCode.java`

**Thiết kế dữ liệu:**
1. **`User.java` & bảng `users` trong `schema.sql`**:
   - `hasBadWarning` (`has_bad_warning BOOLEAN NOT NULL DEFAULT FALSE`)
   - `warningCount` (`warning_count INT NOT NULL DEFAULT 0`)
   - `warningNote` (`warning_note VARCHAR(500)`)
2. **Enums**:
   - `ViolationReportType`: `DEPOSIT_FRAUD` (Lừa đảo tiền cọc), `FAKE_ROOM` (Phòng ảo / Thông tin giả), `DEPOSIT_DISPUTE` (Tranh chấp hoàn cọc), `HARASSMENT` (Quấy rối / Đe dọa), `OTHER` (Vi phạm khác).
   - `ViolationReportStatus`: `PENDING` (Chờ duyệt), `APPROVED` (Đã duyệt - Đã gắn cảnh báo xấu), `REJECTED` (Đã bác bỏ).
   - `ViolationAdminAction`: `WARN_USER` (Duyệt & gắn cảnh báo xấu), `WARN_AND_LOCK_USER` (Duyệt, gắn cảnh báo xấu & khóa tài khoản), `REJECT` (Bác bỏ tố cáo).
3. **Entity `ViolationReport` (bảng `violation_reports`) & `ViolationReportEvidence` (bảng `violation_report_evidences`)**:
   - `code` (`VARCHAR(30) UNIQUE NOT NULL`, sinh tự động dạng `TC00001`)
   - `reporter` (`@ManyToOne User`, `reporter_id NOT NULL`)
   - `targetUser` (`@ManyToOne User`, `target_user_id NOT NULL`)
   - `violationType` (`ViolationReportType`, `violation_type NOT NULL`)
   - `summary` (`TEXT NOT NULL`) — lời tố cáo chi tiết
   - `evidences` (`@OneToMany(mappedBy = "report", cascade = CascadeType.ALL, orphanRemoval = true) List<ViolationReportEvidence>`) — ảnh chứng minh
   - `status` (`ViolationReportStatus`, default `PENDING`)
   - `adminAction` (`ViolationAdminAction`, nullable)
   - `conclusionNote` (`TEXT`) — ghi chú kết luận từ Admin
   - `reviewedBy` (`@ManyToOne User`, `reviewed_by`)
   - `reviewedAt` (`LocalDateTime`)
4. **Repository**:
   - `UserRepository.searchReportableUsers(keyword, excludeUserId, pageable)`: tìm tài khoản `ROLE_LANDLORD`, `ROLE_TENANT`, `ROLE_USER` (loại trừ `ROLE_ADMIN` và `excludeUserId`) theo `username`, `fullName`, `email` dưới DB.
   - `ViolationReportRepository`:
     - `findMyReports(reporterId, status, pageable)` (JOIN FETCH `reporter`, `targetUser`, `reviewedBy`).
     - `filterAdminReports(status, violationType, keyword, pageable)` (JOIN FETCH + `countQuery` tách riêng dùng `COUNT(DISTINCT r)`).

---

## Task 2: Backend DTOs, Services & Controllers (`TASK-REPORT-01-BE`)

**Files:**
- Modify: `backend/src/main/java/com/doan/core/business/dto/response/UserDto.java` (thêm `hasBadWarning`, `warningCount`, `warningNote`)
- Modify: `backend/src/main/java/com/doan/core/business/dto/landlord/room/RoomResponse.java` (thêm `landlordHasBadWarning`, `landlordWarningCount`, `landlordWarningNote`)
- Create: `backend/src/main/java/com/doan/core/business/dto/report/CreateViolationReportRequest.java`
- Create: `backend/src/main/java/com/doan/core/business/dto/report/AdminReviewReportRequest.java`
- Create: `backend/src/main/java/com/doan/core/business/dto/report/ViolationReportFilterRequest.java`
- Create: `backend/src/main/java/com/doan/core/business/dto/report/ViolationReportResponse.java`
- Create: `backend/src/main/java/com/doan/core/business/service/ViolationReportService.java`
- Create: `backend/src/main/java/com/doan/core/business/service/impl/ViolationReportServiceImpl.java`
- Create: `backend/src/main/java/com/doan/core/business/controller/ViolationReportController.java`
- Create: `backend/src/main/java/com/doan/core/business/controller/admin/AdminReportController.java`

**Endpoints & Phân quyền (`@PreAuthorize`):**
1. **Actor (Landlord / Tenant / User)** — `@RequestMapping("/api/v1/reports")`, `@PreAuthorize("isAuthenticated()")`:
   - `GET /api/v1/reports/search-users?keyword=...&page=0&size=10` $\to$ Trả về `PageResponse<UserDto>` danh sách tài khoản có thể tố cáo (loại trừ bản thân và Admin).
   - `POST /api/v1/reports` $\to$ Gửi đơn tố cáo (`targetUserId`, `violationType`, `summary`, `evidenceImages` tối thiểu 1 ảnh). Tự chặn tố cáo chính mình hoặc tố cáo Admin; tạo `ViolationReport` trạng thái `PENDING`.
   - `GET /api/v1/reports/my-reports?status=...&page=0&size=10` $\to$ Trả về `PageResponse<ViolationReportResponse>` danh sách đơn tố cáo do bản thân đã gửi.
2. **Admin** — `@RequestMapping("/api/admin/reports")`, `@PreAuthorize("hasRole('ADMIN')")`:
   - `GET /api/admin/reports` (`ViolationReportFilterRequest` gồm `status`, `violationType`, `keyword`, `page`, `size`) $\to$ Trả về `PageResponse<ViolationReportResponse>`.
   - `GET /api/admin/reports/{id}` $\to$ Trả về chi tiết `ViolationReportResponse` kèm đầy đủ danh sách ảnh chứng minh.
   - `POST /api/admin/reports/{id}/review` $\to$ Admin xem xét duyệt (`WARN_USER` hoặc `WARN_AND_LOCK_USER`) hoặc từ chối (`REJECT`) kèm `conclusionNote`:
     - Nếu **Duyệt** (`WARN_USER` / `WARN_AND_LOCK_USER`): Chuyển trạng thái report thành `APPROVED`, cập nhật `targetUser`: `hasBadWarning = true`, `warningCount = warningCount + 1`, `warningNote = conclusionNote`. Nếu chọn `WARN_AND_LOCK_USER`, đặt `status = LOCKED`, `enabled = false`, `lockedReason = conclusionNote`. Gửi `Notification` (`NotificationType.SYSTEM`) tới cả người bị tố cáo và người tố cáo.
     - Nếu **Từ chối** (`REJECT`): Chuyển trạng thái report thành `REJECTED`, lưu `conclusionNote`, gửi `Notification` phản hồi cho người gửi tố cáo.

---

## Task 3: Frontend Types, Services & Hooks (`TASK-REPORT-01-FE` - Tầng Data)

**Files:**
- Modify: `frontend/src/shared/types/auth.ts` (bổ sung `hasBadWarning`, `warningCount`, `warningNote` vào `User`)
- Modify: `frontend/src/shared/types/landlord.ts` (bổ sung `landlordHasBadWarning`, `landlordWarningCount`, `landlordWarningNote` vào `Room`)
- Modify: `frontend/src/features/room/types/roomSearch.ts` (bổ sung `landlordHasBadWarning`, `landlordWarningCount`, `landlordWarningNote` vào `PublicRoomItem`)
- Create: `frontend/src/shared/types/report.ts` (types chuẩn `ViolationReportType`, `ViolationReportStatus`, `ViolationAdminAction`, `ViolationReportItem`, `CreateViolationReportDto`, `AdminReviewReportDto`, `ViolationReportFilterParams`)
- Modify: `frontend/src/shared/types/admin.ts` (tái sử dụng từ `report.ts`, xóa type mock cũ dư thừa)
- Create: `frontend/src/shared/services/reportService.ts`
- Modify: `frontend/src/shared/services/adminService.ts` (đồng bộ endpoint phân trang `/api/admin/reports` & `/review`)
- Modify: `frontend/src/shared/hooks/queryKeys.ts` (thêm `reportKeys`)
- Create: `frontend/src/shared/hooks/common/useViolationReports.ts` (`useSearchReportTargetUsers`, `useMyViolationReports`, `useCreateViolationReport` tách biệt rõ Query/Mutation kèm `onError`)
- Modify: `frontend/src/shared/hooks/admin/useReports.ts` (`useReports` phân trang, `useReviewReport` có `onError`)
- Modify: `frontend/src/shared/components/ui/StatusBadge.tsx` (thêm hỗ trợ/style nếu cần cho `APPROVED`, `REJECTED`, `PENDING`)

---

## Task 4: Frontend UI — Trang Cá Nhân, Admin Duyệt & Hiển Thị Cảnh Báo Xấu (`TASK-REPORT-01-FE` - Tầng Giao Diện)

**Files:**
- Modify: `frontend/src/shared/layouts/LandlordLayout.tsx` (mở lại mục `"Hồ sơ cá nhân"` `/landlord/profile` trên sidebar để Chủ trọ truy cập trực tiếp)
- Create: `frontend/src/shared/components/ui/BadWarningBadge.tsx` (Component hiển thị nhãn **Cảnh báo xấu** thống nhất sáng/tối kèm Tooltip lý do & số lần bị tố cáo được duyệt)
- Create: `frontend/src/features/user/components/ViolationReportSection.tsx` (Khu vực gửi tố cáo & lịch sử tố cáo nhúng trong `ProfilePage.tsx`):
  - **Thanh tìm kiếm tài khoản bị tố cáo**: `Select` có `showSearch` + debounce gọi `useSearchReportTargetUsers`, hiển thị avatar, họ tên, `@username` và vai trò (Chủ trọ / Người thuê).
  - **Form tố cáo**: Chọn loại vi phạm, nhập lời tố cáo chi tiết, upload nhiều ảnh chứng minh qua `fileService.uploadMultipleImages(files, 'reports')` với xem trước ảnh và xóa ảnh.
  - **Lịch sử đơn tố cáo đã gửi**: Bảng phân trang hiển thị người bị tố cáo, nội dung, ảnh chứng minh thu nhỏ (click xem lớn), trạng thái (`Chờ duyệt` / `Đã duyệt` / `Đã bác bỏ`) và kết luận của Admin.
- Modify: `frontend/src/features/user/pages/ProfilePage.tsx`:
  - Nhúng `ViolationReportSection` vào trang cá nhân (áp dụng cho cả Chủ trọ tại `/landlord/profile` và Người dùng/Người thuê tại `/tenant/profile`).
  - Hiển thị Banner **Cảnh báo xấu** nổi bật trên đầu trang cá nhân nếu tài khoản đang đăng nhập có `user.hasBadWarning === true`.
- Modify: `frontend/src/features/admin/pages/AdminReportsPage.tsx`:
  - Bộ lọc trạng thái (`Tất cả`, `Chờ duyệt`, `Đã duyệt`, `Đã bác bỏ`), loại vi phạm và thanh tìm kiếm từ khóa.
  - Bảng danh sách phân trang server-side (`PageResponse`).
  - Modal xem chi tiết & duyệt tố cáo: Hiển thị đầy đủ thông tin Người tố cáo, Người bị tố cáo, lời tố cáo, **gallery ảnh chứng minh** (dùng AntD `Image.PreviewGroup` để Admin zoom/soi rõ chứng cứ), chọn quyết định (**Duyệt & Gắn cảnh báo xấu** / **Duyệt, Cảnh báo & Khóa tài khoản** / **Bác bỏ tố cáo**) và nhập ghi chú kết luận.
- Hiển thị **Cảnh báo xấu** (`BadWarningBadge`) cho tài khoản bị tố cáo tại các điểm hiển thị công khai & quản trị:
  - Modify: `frontend/src/features/room/components/RoomCard.tsx`
  - Modify: `frontend/src/features/room/pages/RoomDetailPage.tsx` (ánh xạ `landlordHasBadWarning`, `landlordWarningCount`, `landlordWarningNote` và hiển thị cảnh báo cạnh thông tin chủ trọ)
  - Modify: `frontend/src/features/tenant/pages/post-detail/components/HostInfoCard.tsx`
  - Modify: `frontend/src/features/tenant/pages/search/RoommateSearchPage.tsx` (hiển thị badge cạnh tên tác giả bài đăng nếu có cảnh báo xấu)
  - Modify: `frontend/src/features/admin/pages/AdminUsersPage.tsx` (hiển thị badge cảnh báo xấu trong bảng quản lý người dùng)

---

## Task 5: Verification & Ledger (`TASK-REPORT-01-TEST`)
- [ ] Chạy `cd backend && mvn test-compile` $\to$ `BUILD SUCCESS`.
- [ ] Chạy `cd frontend && npm run build` $\to$ `0` lỗi TypeScript & build thành công.
- [ ] Cập nhật `docs/tasks/TASK_LEDGER.md`.
