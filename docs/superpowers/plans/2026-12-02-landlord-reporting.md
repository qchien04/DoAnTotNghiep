# Landlord Reporting (Báo xấu chủ trọ) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Xây dựng chức năng báo xấu chủ trọ (kèm chọn phòng tham chiếu tùy chọn + tải ảnh bằng chứng) từ trang chi tiết phòng và màn hình Admin tiếp nhận/duyệt đơn với giao diện tối giản, đồng bộ.

**Architecture:** Toàn bộ tố cáo quy về thực thể `LandlordReport` (`reports`) gắn bắt buộc vào `landlord_id` và tùy chọn `room_id` (kèm `room_snapshot` JSON để giữ dấu vết nếu chủ trọ sửa/xóa phòng). Backend dùng Spring Boot JPA + REST (`/api/v1/reports` cho người dùng gửi đơn, `/api/admin/reports` cho Admin lọc phân trang, xem chi tiết, và thi hành chế tài), tái sử dụng `/api/v1/files/upload-multiple` cho ảnh bằng chứng. Frontend bổ sung `ReportLandlordModal` tại `RoomDetailPage` và hoàn thiện `AdminReportsPage` theo layout tối giản đồng bộ với `AdminUsersPage`.

**Tech Stack:** Java 21, Spring Boot 3, PostgreSQL (`ddl-auto: update` + `schema.sql`), JUnit 5 + Mockito, React 19, TypeScript, Ant Design, Tailwind CSS, TanStack Query.

---

## Global Constraints

- **Chỉ báo xấu Chủ trọ**: `landlordId` bắt buộc; `roomId` là tùy chọn (`nullable`). Không làm luồng báo xấu bài viết ở ghép.
- **UI tối giản, đồng bộ, tuyệt đối không "AI slop"**:
  - Không đặt badge/pill trang trí phía trên `<h1>`.
  - Không thêm gradient banner, thẻ KPI thừa, hoặc nội dung text giả/hardcode sẵn vào form xử lý của Admin.
  - Dùng đúng component chuẩn trong `@/shared/components` (`Table`, `Modal`, `Input`, `Select`, `Button`, `Tag`, `StatusBadge`), bảng màu `stay-*` (`--stay-text`, `--stay-text-secondary`, `--stay-border`, `--stay-card-bg`), bo góc `rounded-[8px]` / `rounded-xl`, đồng bộ trực tiếp với `AdminUsersPage.tsx` và `RoomDetailPage.tsx`.
- **1 bộ enum chuẩn hóa** xuyên suốt DB, Backend, Frontend:
  - `ReportViolationType`: `DEPOSIT_FRAUD`, `FAKE_INFO`, `HARASSMENT`, `OTHER`
  - `ReportStatus`: `PENDING`, `RESOLVED`, `REJECTED` (bỏ hoàn toàn `MEDIATING`)
  - `ReportEnforceAction`: `DISMISS`, `WARN_USER`, `HIDE_ROOM`, `BAN_USER` (bỏ `RESOLVED_MEDIATION`; `HIDE_ROOM` chỉ áp dụng khi đơn có `roomId`)

## Review Focus

1. **Tự tố cáo / tố cáo nhầm admin / spam trùng đơn**: Chặn `reporterId == landlordId`, chặn báo cáo tài khoản không phải chủ phòng/người dùng hợp lệ, và chặn cùng `reporterId` gửi đơn mới khi đang có đơn `PENDING` với cùng `landlordId`.
2. **Chủ trọ xóa phòng khi đang bị tố cáo**: Chặn `LandlordRoomServiceImpl.deleteRoom(roomId)` nếu phòng đang được tham chiếu bởi báo cáo `PENDING` hoặc đã bị `HIDE_ROOM` / `BAN_USER`, tránh mất liên kết và giữ `room_snapshot` nguyên vẹn cho Admin đối chiếu.
3. **Chủ trọ sửa thông tin phòng trước khi Admin xem**: `room_snapshot` lưu cứng tại thời điểm gửi báo cáo để Admin luôn thấy tên phòng, giá niêm yết, địa chỉ lúc bị tố cáo.
4. **Hành động `HIDE_ROOM` trên đơn không có `roomId`**: Backend validate bắt buộc `report.getRoom() != null` mới cho chọn `HIDE_ROOM` (nếu thiếu trả `BAD_REQUEST`), Frontend chỉ hiện option `HIDE_ROOM` khi đơn có phòng liên quan.
5. **Chưa đăng nhập mà bấm nút Báo xấu trên trang phòng công khai**: Chặn ở UI với thông báo đăng nhập trước khi mở modal, đồng thời Backend bảo vệ `POST /api/v1/reports` bằng `@PreAuthorize("isAuthenticated()")`.

---

## File Structure

### Database & Backend (`E:\DoAnTotNgiep\backend`)
- Modify: `src/main/resources/schema.sql` — thêm `DROP TABLE IF EXISTS reports CASCADE;` và DDL bảng `reports` + index.
- Create: `src/main/java/com/doan/core/business/enums/ReportViolationType.java`
- Create: `src/main/java/com/doan/core/business/enums/ReportStatus.java`
- Create: `src/main/java/com/doan/core/business/enums/ReportEnforceAction.java`
- Create: `src/main/java/com/doan/core/business/entity/LandlordReport.java` (map bảng `reports`)
- Create: `src/main/java/com/doan/core/business/repository/LandlordReportRepository.java`
- Modify: `src/main/java/com/doan/core/common/exception/ErrorCode.java` — thêm mã lỗi `REPORT_NOT_FOUND`, `REPORT_ALREADY_HANDLED`, `REPORT_SELF_FORBIDDEN`, `REPORT_DUPLICATE_PENDING`
- Create: `src/main/java/com/doan/core/business/dto/report/CreateReportRequest.java`
- Create: `src/main/java/com/doan/core/business/dto/report/EnforceReportRequest.java`
- Create: `src/main/java/com/doan/core/business/dto/report/ReportResponse.java`
- Create: `src/main/java/com/doan/core/business/service/LandlordReportService.java`
- Create: `src/main/java/com/doan/core/business/service/impl/LandlordReportServiceImpl.java`
- Modify: `src/main/java/com/doan/core/business/service/impl/LandlordRoomServiceImpl.java:572-586` — chặn xóa phòng nếu đang có report `PENDING` hoặc đã bị xử lý `HIDE_ROOM`/`BAN_USER`
- Modify: `src/main/java/com/doan/core/business/repository/impl/RoomRepositoryImpl.java:29-31` — đảm bảo phòng công khai loại trừ chủ trọ có `status = 'LOCKED'`
- Create: `src/main/java/com/doan/core/business/controller/ReportController.java` (`/api/v1/reports`)
- Create: `src/main/java/com/doan/core/business/controller/admin/AdminReportController.java` (`/api/admin/reports`, `/api/v1/admin/reports`)
- Test: `src/test/java/com/doan/core/business/service/LandlordReportServiceTest.java`

### Frontend (`E:\DoAnTotNgiep\frontend`)
- Modify: `src/features/room/types/roomSearch.ts:12-34` — thêm `landlordId?: number` vào `PublicRoomItem`
- Modify: `src/shared/types/admin.ts:50-77` — cập nhật `DisputeReportType`, `DisputeReportStatus`, `DisputeReport`, `EnforceReportDto`, `AdminReportFilterParams`
- Create: `src/shared/services/reportService.ts` — gọi `POST /api/v1/reports`
- Modify: `src/shared/services/adminService.ts:41-56` — cập nhật `getDisputeReports(params)` trả `PageResponse<DisputeReport>`, `getReportById`, `enforceReportAction`
- Modify: `src/shared/hooks/queryKeys.ts:60-69` — bổ sung `reportList(params)`
- Modify: `src/shared/hooks/admin/useReports.ts` — cập nhật `useReports(params)` hỗ trợ lọc & phân trang + `useCreateReport()` (hoặc hook riêng `useCreateReport` tại `shared/hooks/useReports.ts`)
- Create: `src/features/room/components/ReportLandlordModal.tsx` — modal gửi báo xấu chủ trọ (tùy chọn đính kèm phòng đang xem, loại vi phạm, mô tả, upload tối đa 5 ảnh bằng chứng)
- Modify: `src/features/room/pages/RoomDetailPage.tsx:70-74, 300-335` — map `landlordId` + thêm nút tối giản "Báo xấu chủ trọ" trong thẻ *"Liên hệ chủ nhà"* + gắn `ReportLandlordModal`
- Modify: `src/features/admin/pages/AdminReportsPage.tsx` — làm sạch AI slop, thêm thanh filter + bảng phân trang + modal xem ảnh bằng chứng / snapshot phòng / chọn biện pháp xử lý

---

### Task 1: Schema, Enums, Entity, Repository & ErrorCode

**Files:**
- Modify: `E:\DoAnTotNgiep\backend\src\main\resources\schema.sql`
- Create: `E:\DoAnTotNgiep\backend\src\main\java\com\doan\core\business\enums\ReportViolationType.java`
- Create: `E:\DoAnTotNgiep\backend\src\main\java\com\doan\core\business\enums\ReportStatus.java`
- Create: `E:\DoAnTotNgiep\backend\src\main\java\com\doan\core\business\enums\ReportEnforceAction.java`
- Create: `E:\DoAnTotNgiep\backend\src\main\java\com\doan\core\business\entity\LandlordReport.java`
- Create: `E:\DoAnTotNgiep\backend\src\main\java\com\doan\core\business\repository\LandlordReportRepository.java`
- Modify: `E:\DoAnTotNgiep\backend\src\main\java\com\doan\core\common\exception\ErrorCode.java`

**Interfaces:**
- Produces:
  - `LandlordReport` entity ánh xạ bảng `reports` (`code`, `reporter`, `landlord`, `room`, `roomSnapshot`, `violationType`, `description`, `evidenceImages`, `status`, `adminAction`, `conclusionNote`, `handledBy`, `handledAt`)
  - `LandlordReportRepository`: `existsByReporterIdAndLandlordIdAndStatus(...)`, `existsByRoomIdAndStatus(...)`, `existsByRoomIdAndAdminActionIn(...)`, `countByLandlordId(...)`, `countByLandlordIdAndStatus(...)`, `findByLandlordIdAndStatus(...)`, `filterReports(status, violationType, keyword, pageable)`

- [ ] **Step 1:** Tạo 3 enum `ReportViolationType`, `ReportStatus`, `ReportEnforceAction`.
- [ ] **Step 2:** Thêm các `ErrorCode` cho report (`REPORT_NOT_FOUND`, `REPORT_ALREADY_HANDLED`, `REPORT_SELF_FORBIDDEN`, `REPORT_DUPLICATE_PENDING`).
- [ ] **Step 3:** Tạo entity `LandlordReport` kế thừa `BaseEntity` và repository `LandlordReportRepository` với query lọc phân trang + đếm lịch sử theo chủ trọ/phòng.
- [ ] **Step 4:** Cập nhật `schema.sql` thêm DDL bảng `reports`, constraint `CHECK` cho enum và index.
- [ ] **Step 5:** Chạy biên dịch để kiểm tra entity/repository hợp lệ:
  Run: `cd E:\DoAnTotNgiep\backend && mvn -q -DskipTests test-compile`
  Expected: `BUILD SUCCESS`

---

### Task 2: DTOs, Service nghiệp vụ báo xấu & Bảo vệ dữ liệu phòng/công khai

**Files:**
- Create: `E:\DoAnTotNgiep\backend\src\main\java\com\doan\core\business\dto\report\CreateReportRequest.java`
- Create: `E:\DoAnTotNgiep\backend\src\main\java\com\doan\core\business\dto\report\EnforceReportRequest.java`
- Create: `E:\DoAnTotNgiep\backend\src\main\java\com\doan\core\business\dto\report\ReportResponse.java`
- Create: `E:\DoAnTotNgiep\backend\src\main\java\com\doan\core\business\service\LandlordReportService.java`
- Create: `E:\DoAnTotNgiep\backend\src\main\java\com\doan\core\business\service\impl\LandlordReportServiceImpl.java`
- Modify: `E:\DoAnTotNgiep\backend\src\main\java\com\doan\core\business\service\impl\LandlordRoomServiceImpl.java:572-586`
- Modify: `E:\DoAnTotNgiep\backend\src\main\java\com\doan\core\business\repository\impl\RoomRepositoryImpl.java:29-31`
- Test: `E:\DoAnTotNgiep\backend\src\test\java\com\doan\core\business\service\LandlordReportServiceTest.java`

**Interfaces:**
- Consumes: `LandlordReportRepository`, `RoomRepository`, `UserRepository`, `RefreshTokenRepository`, `NotificationRepository`, `RoomAuditLogService`, `ObjectMapper`
- Produces:
  - `ReportResponse createReport(CreateReportRequest request)`
  - `PageResponse<ReportResponse> getAdminReports(ReportStatus status, ReportViolationType violationType, String keyword, int page, int size)`
  - `ReportResponse getAdminReportById(Long id)`
  - `ReportResponse enforceReport(Long id, EnforceReportRequest request)`

- [ ] **Step 1:** Viết unit tests trong `LandlordReportServiceTest.java` (using Mockito theo mẫu `RoomRiskScoringServiceTest`) cho các ca:
  - Tạo báo cáo thành công khi có `roomId` (lưu `roomSnapshot`) và khi `roomId == null`.
  - Tự báo cáo chính mình → ném `BaseException(ErrorCode.REPORT_SELF_FORBIDDEN)`.
  - Gửi trùng đơn `PENDING` cho cùng chủ trọ → ném `BaseException(ErrorCode.REPORT_DUPLICATE_PENDING)`.
  - Chọn `HIDE_ROOM` khi đơn không có `roomId` → ném `BaseException(ErrorCode.BAD_REQUEST)`.
  - Chọn `HIDE_ROOM` hợp lệ → set `room.isPublic = false`, `room.moderationStatus = "REJECTED"`, cập nhật trạng thái đơn `RESOLVED`.
  - Chọn `BAN_USER` → khóa `User` (`status = LOCKED`, `enabled = false`), thu hồi `refresh_tokens`, ẩn toàn bộ phòng của chủ trọ và đóng các đơn `PENDING` khác cùng `landlordId`.
- [ ] **Step 2:** Chạy test để xác nhận fail trước khi implement.
  Run: `cd E:\DoAnTotNgiep\backend && mvn -Dtest=LandlordReportServiceTest test`
- [ ] **Step 3:** Tạo DTOs (`CreateReportRequest`, `EnforceReportRequest`, `ReportResponse`) với Jakarta Validation (`@NotNull`, `@NotBlank`, `@Size`).
- [ ] **Step 4:** Implement `LandlordReportServiceImpl`:
  - `createReport`: kiểm tra `landlordId`, kiểm tra không tự tố cáo, kiểm tra trùng `PENDING`, nếu có `roomId` kiểm tra phòng thuộc đúng `landlordId` và serialize `roomSnapshot` JSON, lưu `evidenceImages` (tối đa 5 URL), sinh `code` dạng `BC` + ID, lưu đơn `PENDING`.
  - `enforceReport`: validate đơn còn `PENDING`, xử lý 4 nhánh `DISMISS` / `WARN_USER` / `HIDE_ROOM` / `BAN_USER`, tạo `Notification` (`NotificationType.SYSTEM`) thông báo kết quả.
- [ ] **Step 5:** Sửa `LandlordRoomServiceImpl.deleteRoom(roomId)` chặn xóa phòng nếu đang có báo cáo `PENDING` hoặc đã bị xử lý `HIDE_ROOM`/`BAN_USER`; cập nhật `RoomRepositoryImpl.searchPublicRooms` join `users` để không trả phòng của chủ trọ đang `LOCKED`.
- [ ] **Step 6:** Chạy lại unit tests và verify pass.
  Run: `cd E:\DoAnTotNgiep\backend && mvn -Dtest=LandlordReportServiceTest test`
  Expected: All tests PASS.

---

### Task 3: REST Controllers (User & Admin)

**Files:**
- Create: `E:\DoAnTotNgiep\backend\src\main\java\com\doan\core\business\controller\ReportController.java`
- Create: `E:\DoAnTotNgiep\backend\src\main\java\com\doan\core\business\controller\admin\AdminReportController.java`

**Interfaces:**
- Produces HTTP Endpoints:
  - `POST /api/v1/reports` (`@PreAuthorize("isAuthenticated()")`) → `ResponseEntity<ReportResponse>`
  - `GET /api/admin/reports` & `/api/v1/admin/reports` (`@PreAuthorize("hasRole('ADMIN')")`) → `ResponseEntity<PageResponse<ReportResponse>>`
  - `GET /api/admin/reports/{id}` & `/api/v1/admin/reports/{id}` (`@PreAuthorize("hasRole('ADMIN')")`) → `ResponseEntity<ReportResponse>`
  - `POST /api/admin/reports/{id}/enforce` & `/api/v1/admin/reports/{id}/enforce` (`@PreAuthorize("hasRole('ADMIN')")`) → `ResponseEntity<ReportResponse>`

- [ ] **Step 1:** Implement `ReportController` và `AdminReportController` đúng chuẩn Swagger `@Tag`, `@Operation`, `@SecurityRequirement(name = "BearerAuth")`.
- [ ] **Step 2:** Chạy build + test toàn bộ backend.
  Run: `cd E:\DoAnTotNgiep\backend && mvn -Dtest=LandlordReportServiceTest,RoomRiskScoringServiceTest,CoreApplicationTests test`
  Expected: `BUILD SUCCESS`, 0 failures.

---

### Task 4: Frontend Types, Services & TanStack Query Hooks

**Files:**
- Modify: `E:\DoAnTotNgiep\frontend\src\features\room\types\roomSearch.ts`
- Modify: `E:\DoAnTotNgiep\frontend\src\shared\types\admin.ts`
- Create: `E:\DoAnTotNgiep\frontend\src\shared\services\reportService.ts`
- Modify: `E:\DoAnTotNgiep\frontend\src\shared\services\adminService.ts`
- Modify: `E:\DoAnTotNgiep\frontend\src\shared\hooks\queryKeys.ts`
- Modify: `E:\DoAnTotNgiep\frontend\src\shared\hooks\admin\useReports.ts`
- Create: `E:\DoAnTotNgiep\frontend\src\shared\hooks\useCreateReport.ts` (export lại tại `shared/hooks/index.ts` nếu cần)

**Interfaces:**
- Produces:
  - `PublicRoomItem.landlordId?: number`
  - `DisputeReportType = 'DEPOSIT_FRAUD' | 'FAKE_INFO' | 'HARASSMENT' | 'OTHER'`
  - `DisputeReportStatus = 'PENDING' | 'RESOLVED' | 'REJECTED'`
  - `ReportEnforceAction = 'DISMISS' | 'WARN_USER' | 'HIDE_ROOM' | 'BAN_USER'`
  - `reportService.createReport(payload)`
  - `adminService.getDisputeReports(params?: AdminReportFilterParams): Promise<PageResponse<DisputeReport>>`
  - `useReports(params)`, `useEnforceReportAction()`, `useCreateReport()`

- [ ] **Step 1:** Cập nhật `roomSearch.ts` và `admin.ts` đồng bộ DTO với Backend (`landlordId`, `landlordName`, `landlordPhone`, `roomId`, `roomSnapshot`, `evidenceImages`, `adminAction`, `landlordReportCount`, `handledAt`).
- [ ] **Step 2:** Tạo `reportService.ts` gọi `POST /api/v1/reports` và cập nhật `adminService.ts` hỗ trợ query params phân trang/lọc cho `/api/admin/reports`.
- [ ] **Step 3:** Cập nhật `queryKeys.ts`, `useReports.ts`, và tạo `useCreateReport.ts` xử lý loading + thông báo lỗi rõ ràng từ backend (`err?.response?.data?.message`).

---

### Task 5: UI Người thuê — Nút & Modal Báo xấu trên RoomDetailPage

**Files:**
- Create: `E:\DoAnTotNgiep\frontend\src\features\room\components\ReportLandlordModal.tsx`
- Modify: `E:\DoAnTotNgiep\frontend\src\features\room\pages\RoomDetailPage.tsx`

**Design Rules (Tối giản, không AI slop):**
- Trên `RoomDetailPage.tsx`:
  - Map `landlordId: found.landlordId` trong `mapFoundToItem`.
  - Trong thẻ *"Liên hệ chủ nhà"*, bên dưới nút *"Sao chép số điện thoại"*, đặt 1 nút phụ tối giản `Báo xấu chủ trọ` (`Flag` `w-3.5 h-3.5`, style trung tính `border border-stay-border text-stay-text-secondary hover:text-red-600`, không màu mè thừa).
  - Nếu chưa đăng nhập (`!authService.isAuthenticated()` hoặc check token/user từ store) khi bấm → `message.info('Vui lòng đăng nhập để gửi báo xấu')` và chuyển `/login`.
- Trong `ReportLandlordModal.tsx`:
  - Tiêu đề gọn: `Báo xấu chủ trọ`.
  - Thông tin ngữ cảnh 1 khối phẳng nhẹ (`bg-stay-bg-app border border-stay-border rounded-xl p-3`):
    - Hiển thị **Chủ trọ:** `{landlordName}` (`{landlordPhone}`).
    - Checkbox gọn: `Đính kèm phòng đang xem ({roomTitle})` (mặc định checked; bỏ check thì `roomId = undefined`).
  - `Select`: Loại vi phạm (`DEPOSIT_FRAUD`, `FAKE_INFO`, `HARASSMENT`, `OTHER`).
  - `Input.TextArea`: Mô tả chi tiết (bắt buộc).
  - Upload ảnh bằng chứng: nút chọn tối đa 5 ảnh (JPG/PNG, <= 5MB/ảnh), gọi `fileService.uploadMultipleImages(files, 'reports')`, hiển thị danh sách thumbnail gọn có nút `X` xóa trước khi gửi.
  - Footer chuẩn 2 nút: `Hủy` (`variant="outline"`) + `Gửi báo cáo` (`variant="primary"`).

- [ ] **Step 1:** Tạo `ReportLandlordModal.tsx`.
- [ ] **Step 2:** Tích hợp nút `Báo xấu chủ trọ` và modal vào `RoomDetailPage.tsx`.

---

### Task 6: UI Admin — Hoàn thiện AdminReportsPage tối giản, đồng bộ AdminUsersPage

**Files:**
- Modify: `E:\DoAnTotNgiep\frontend\src\features\admin\pages\AdminReportsPage.tsx`

**Design Rules (Tối giản, đồng bộ `AdminUsersPage.tsx`):**
- Bỏ badge pill trang trí trên tiêu đề, bỏ câu `conclusionNote` hardcode sẵn, sửa lỗi ký tự thừa `f` ở dòng 41 cũ.
- Bố cục thống nhất với `AdminUsersPage.tsx`:
  1. Header đơn giản: `<h1>` `Quản lý tố cáo chủ trọ` (`text-xl sm:text-2xl font-semibold text-stay-text`) + mô tả 1 dòng (`text-sm text-stay-text-secondary`).
  2. Filter bar (`p-4 rounded-xl bg-stay-card-bg border border-[#D7D7DB] dark:border-slate-700 flex flex-wrap items-center gap-3`):
     - Ô tìm kiếm `keyword` (tên chủ trọ, người gửi, mã báo cáo)
     - `Select` trạng thái (`ALL`, `PENDING`, `RESOLVED`, `REJECTED`)
     - `Select` loại vi phạm (`ALL`, `DEPOSIT_FRAUD`, `FAKE_INFO`, `HARASSMENT`, `OTHER`)
     - Nút `Đặt lại`
  3. `Table` phân trang server-side (`PageResponse`):
     - Cột: `Mã / Thời gian`, `Chủ trọ bị tố cáo` (kèm dòng phụ tên phòng nếu có `roomSnapshot`), `Người báo cáo`, `Loại vi phạm` (`Tag`), `Mô tả` (`line-clamp-2` + số ảnh đính kèm), `Trạng thái` (`StatusBadge`), `Thao tác` (icon nút `Eye` / `Gavel` dùng `.stay-action-btn`).
  4. **Modal Chi tiết & Xử lý** (1 modal duy nhất, 2 cột thông tin gọn + nội dung + ảnh bằng chứng phóng to `Image.PreviewGroup` + form quyết định khi `PENDING` hoặc kết luận chỉ đọc khi đã xong):
     - Chỉ hiện option `HIDE_ROOM` ("Ẩn phòng liên quan khỏi sàn") nếu đơn có `roomId`.
     - Ô `Kết luận xử lý` để trống với placeholder rõ ràng.

- [ ] **Step 1:** Viết lại `AdminReportsPage.tsx` sạch sẽ, đúng pattern `AdminUsersPage.tsx`.
- [ ] **Step 2:** Chạy kiểm tra build frontend + TypeScript:
  Run: `cd E:\DoAnTotNgiep\frontend && npm run build`
  Expected: Vite build thành công, không lỗi TypeScript/JSX trong các file vừa sửa.

---

## Verification Plan (Sau khi triển khai)

1. **Backend**: `mvn test` (`LandlordReportServiceTest`, `RoomRiskScoringServiceTest`, `CoreApplicationTests`) → 100% pass.
2. **Frontend**: `npm run build` → `built in ...s`, 0 errors.
3. **Kiểm tra luồng E2E thực tế**:
   - Đăng nhập tenant → mở chi tiết phòng → bấm **Báo xấu chủ trọ** → thử giữ phòng & bỏ chọn phòng, đính kèm ảnh → gửi thành công; thử gửi lại lần 2 → báo lỗi chặn spam `PENDING`.
   - Chủ trọ thử xóa phòng đang bị tố cáo `PENDING` → bị chặn.
   - Đăng nhập Admin → vào `/admin/reports` → lọc theo trạng thái/từ khóa → mở modal xem ảnh bằng chứng & `roomSnapshot` → thử xử lý `HIDE_ROOM` / `BAN_USER` / `DISMISS` → kiểm tra phòng bị ẩn hoặc tài khoản chủ trọ bị khóa khớp DB.
