# TÀI LIỆU MÃ NGUỒN – PHÂN HỆ XÁC THỰC, XÁC MINH CHỦ TRỌ, KIỂM DUYỆT TIN ĐĂNG & BÁO CÁO VI PHẠM

Tài liệu này ánh xạ chi tiết từng Use Case (**UC01, UC03, UC04, UC05, UC06, UC07, UC19**) vào mã nguồn thực tế của hệ thống **Roomi** ở cả hai phía **Backend (Spring Boot 3 + Java 21)**, **Database (PostgreSQL / H2)** và **Frontend (React 19 + TypeScript + Vite)**.

---

## 1. Kiến trúc tổng thể và Bản đồ ánh xạ mã nguồn

Hệ thống được tổ chức theo kiến trúc phân lớp rõ ràng:
- **Backend**: `Controller` (REST API + Swagger + `@PreAuthorize`) $\to$ `Service` (`@Transactional`, logic nghiệp vụ) $\to$ `Repository` (Spring Data JPA) $\to$ `Entity` & `Enum`, hỗ trợ bởi các lớp tiện ích (`ContentRiskDetector`, `ImageHashUtil`, `ImageWatermarkUtil`, `SecureStorageServiceImpl`) và bảng mã lỗi tập trung (`ErrorCode`).
- **Frontend**: `AppRoutes` $\to$ `Page / Modal Component` $\to$ `Custom Hooks (TanStack Query)` / `Zustand Store` $\to$ `Service (Axios apiClient)` $\to$ `TypeScript Types`.

### Bảng ánh xạ tổng quan 7 Use Case

| UC | Backend Controller | Backend Service & Util | Database Tables | Frontend Route & Components |
| :--- | :--- | :--- | :--- | :--- |
| **UC01** | `AuthController` | `AuthServiceImpl`, `InMemoryOtpServiceImpl`, `EmailServiceImpl` | `users` | `/register` $\to$ `RegisterPage.tsx`, `useAuthStore.ts`, `authService.ts` |
| **UC03** | `LandlordVerificationController` | `LandlordVerificationServiceImpl`, `SecureStorageServiceImpl` | `landlord_verifications`, `landlord_verification_documents`, `users` | `/landlord/verification` $\to$ `LandlordVerificationPage.tsx`, `landlordVerificationService.ts` |
| **UC04** | `AdminVerificationController` | `LandlordVerificationServiceImpl`, `SecureStorageServiceImpl` | `landlord_verifications`, `landlord_verification_documents`, `users` | `/admin/verifications` $\to$ `AdminVerificationsPage.tsx`, `landlordVerificationService.ts` |
| **UC05** | `LandlordRoomController`, `PublicRoomImageController` | `RoomServiceImpl`, `RoomAuditLogServiceImpl`, `SecureStorageServiceImpl`, `ImageHashUtil`, `ImageWatermarkUtil` | `rooms`, `room_images`, `room_audit_logs`, `room_services` | `/landlord/rooms` $\to$ `RoomListPage.tsx`, `RoomFormModal.tsx`, `landlordService.ts` |
| **UC06** | *(Kích hoạt nội bộ từ `RoomServiceImpl`)* | `RoomRiskScoringServiceImpl`, `ContentRiskDetector`, `ImageHashUtil` | `rooms`, `room_images`, `room_audit_logs` | *(Hiển thị cảnh báo trùng ảnh sớm trong `RoomFormModal.tsx` & thông báo lỗi API)* |
| **UC07** | `AdminRoomModerationController` | `RoomAuditLogServiceImpl`, `RoomRepository` | `rooms`, `room_audit_logs` | `/admin/rooms/moderation` $\to$ `AdminRoomModerationPage.tsx`, `roomModerationService.ts` |
| **UC19** | `ReportController`, `AdminReportController`, `FileController` | `ReportServiceImpl`, `RoomAuditLogServiceImpl` | `reports`, `rooms`, `users`, `notifications`, `refresh_tokens` | `/rooms/:id` (`ReportLandlordModal.tsx`), `/tenant/reports` & `/landlord/reports` (`MyReportsPage.tsx`, `CreateReportModal.tsx`), `/admin/reports` (`AdminReportsPage.tsx`), `reportService.ts`, `adminService.ts` |

---

## 2. Chi tiết mã nguồn theo từng nhóm chức năng

### 2.1. UC01 – Đăng ký và xác thực OTP

#### a) Backend
- **Controller**: [AuthController.java](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/backend/src/main/java/com/doan/core/business/controller/AuthController.java) (`@RequestMapping("/api/v1/auth")`)
  - `POST /api/v1/auth/otp/send-register` (`sendRegisterOtp`): Nhận `SendOtpRequest` (`email` hợp lệ `@Email`, `@NotBlank`), gọi `otpService.sendRegistrationOtp(request.getEmail())`.
  - `POST /api/v1/auth/register` (`register`): Nhận `RegisterRequest` (`username`, `password`, `fullName`, `email`, `phone`, `role`, `otpCode`), gọi `authService.register(request)` và trả về `UserDto`.
- **Service OTP**: [InMemoryOtpServiceImpl.java](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/backend/src/main/java/com/doan/core/business/service/impl/InMemoryOtpServiceImpl.java)
  - Lưu trữ trong `ConcurrentHashMap<String, OtpEntry> otpStorage` với cấu trúc `OtpEntry(otpCode, expiryTime, lastSentTime, AtomicInteger attemptCount)`.
  - Hằng số cấu hình: `OTP_EXPIRATION_SECONDS = 180` (3 phút), `RATE_LIMIT_SECONDS = 60` (60 giây), `MAX_ATTEMPTS = 5`.
  - `sendRegistrationOtp(String email)`: Kiểm tra `userRepository.existsByEmail(cleanEmail)` (ném `EMAIL_ALREADY_EXISTS`), kiểm tra rate-limit 60s (ném `OTP_RATE_LIMITED`), sinh 6 chữ số bằng `SecureRandom`, lưu vào `otpStorage` và gọi `emailService.sendRegistrationOtp(cleanEmail, otpCode)`.
  - `verifyRegistrationOtp(String email, String otpCode)`: Kiểm tra độ dài 6 ký tự, kiểm tra tồn tại & `isExpired()` (ném `OTP_EXPIRED`), tăng `attemptCount` (vượt 5 lần xóa key và ném `OTP_MAX_ATTEMPTS`), đối chiếu chuỗi OTP (sai ném `INVALID_OTP`), đúng thì gọi `otpStorage.remove(cleanEmail)` để đảm bảo chỉ dùng 1 lần.
  - `@Scheduled(fixedRate = 60000) evictExpiredOtps()`: Tự động thu hồi các OTP quá hạn khỏi RAM mỗi phút.
- **Service gửi Email**: [EmailServiceImpl.java](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/backend/src/main/java/com/doan/core/business/service/impl/EmailServiceImpl.java)
  - `sendRegistrationOtp(String toEmail, String otpCode)`: Gửi email HTML qua `JavaMailSender` (hoặc ghi log console nếu chưa cấu hình SMTP password trong môi trường dev).
- **Service Đăng ký**: [AuthServiceImpl.java](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/backend/src/main/java/com/doan/core/business/service/impl/AuthServiceImpl.java)
  - `register(RegisterRequest request)`: Kiểm tra trùng `username` (`USERNAME_ALREADY_EXISTS`), trùng `email` (`EMAIL_ALREADY_EXISTS`), gọi `otpService.verifyRegistrationOtp(...)`, chặn đăng ký `Role.ROLE_ADMIN` (ném `ErrorCode.FORBIDDEN`), mã hóa mật khẩu bằng `PasswordEncoder` (`BCryptPasswordEncoder` cấu hình tại [ApplicationSecurityConfig.java](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/backend/src/main/java/com/doan/core/common/config/ApplicationSecurityConfig.java)), khởi tạo `User` với `status = UserStatus.ACTIVE`, `enabled = true`, `failedLoginAttempts = 0`.
- **DTO & Entity**:
  - [SendOtpRequest.java](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/backend/src/main/java/com/doan/core/business/dto/auth/SendOtpRequest.java)
  - [RegisterRequest.java](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/backend/src/main/java/com/doan/core/business/dto/auth/RegisterRequest.java)
  - [User.java](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/backend/src/main/java/com/doan/core/business/entity/User.java) (bảng `users`).

#### b) Frontend
- **Route**: `/register` trong [AppRoutes.tsx](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/frontend/src/routes/AppRoutes.tsx) (layout `AuthLayout`).
- **Page**: [RegisterPage.tsx](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/frontend/src/features/auth/pages/RegisterPage.tsx)
  - Quản lý `formData` (`username`, `password`, `fullName`, `email`, `phone`, `role`, `otpCode`) và bộ đếm ngược `countdown` (60 giây).
  - `handleSendOtp()` gọi `authService.sendRegisterOtp(formData.email.trim())`.
  - `handleSubmit()` kiểm tra `otpCode.trim().length === 6` và gọi `register(formData)` từ `useAuthStore`, thành công điều hướng sang `/login`.
- **Service & Store**:
  - [authService.ts](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/frontend/src/shared/services/authService.ts): `sendRegisterOtp`, `register`.
  - [useAuthStore.ts](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/frontend/src/stores/useAuthStore.ts): action `register` cập nhật `isLoading` và `error`.

---

### 2.2. UC03 & UC04 – Xác minh chủ trọ (giấy tờ nhà) & Admin duyệt xác minh

#### a) Backend
- **Controller (Chủ trọ - UC03)**: [LandlordVerificationController.java](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/backend/src/main/java/com/doan/core/business/controller/landlord/LandlordVerificationController.java) (`@RequestMapping("/api/v1/landlord/verification")`, `@PreAuthorize("isAuthenticated()")`)
  - `POST /submit` (`consumes = multipart/form-data`): Nhận `verificationType` (`LandlordVerificationType`), `propertyAddress`, `documentNumber`, `notes`, và `@RequestPart("files") List<MultipartFile> files`. Trích xuất `SecurityUtils.getCurrentUserId()` gọi `verificationService.submitVerification(...)`.
  - `GET /status`: Gọi `verificationService.getVerificationStatus(currentUserId)`.
  - `GET /document/{fileKey}` & `GET /download/{fileKey}`: Truy xuất ảnh/tệp tài liệu từ kho lưu trữ an toàn với header `Cache-Control: private, no-cache, no-store, must-revalidate` và `X-Content-Type-Options: nosniff`.
- **Controller (Admin - UC04)**: [AdminVerificationController.java](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/backend/src/main/java/com/doan/core/business/controller/admin/AdminVerificationController.java) (`@RequestMapping("/api/v1/admin/verifications")`, `@PreAuthorize("hasRole('ADMIN')")`)
  - `GET /api/v1/admin/verifications`: Phân trang + lọc `status` (`PENDING`, `VERIFIED`, `REJECTED`), `search`, `page`, `size`.
  - `GET /api/v1/admin/verifications/overview`: Trả về `LandlordVerificationOverviewStats` (`total`, `pending`, `verified`, `rejected`).
  - `GET /api/v1/admin/verifications/{id}`: Xem chi tiết hồ sơ và danh sách link tài liệu.
  - `POST /api/v1/admin/verifications/{id}/approve`: Phê duyệt hồ sơ.
  - `POST /api/v1/admin/verifications/{id}/reject`: Từ chối hồ sơ với `LandlordVerificationRejectRequest` (`reason` bắt buộc).
  - `GET /api/v1/admin/verifications/document/{fileKey}`: Cho phép Admin xem trực tiếp ảnh giấy tờ trong vùng riêng tư.
- **Service & Lưu trữ**:
  - [LandlordVerificationServiceImpl.java](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/backend/src/main/java/com/doan/core/business/service/impl/LandlordVerificationServiceImpl.java):
    - `submitVerification`: Kiểm tra `files` không rỗng (`FILE_EMPTY`), tạo `LandlordVerification` (`PENDING`), lưu từng tệp qua `secureStorageService.storeSecureFile(file, "landlord_verifications")` thành `LandlordVerificationDocument`, cập nhật `User.landlordVerificationStatus = "PENDING"` và xóa `landlordRejectionReason`.
    - `loadDocumentForView`: Kiểm tra quyền truy cập — chỉ `ROLE_ADMIN` hoặc chính chủ sở hữu hồ sơ (`document.getVerification().getUser().getId().equals(requesterId)`), vi phạm ném `KYC_ACCESS_DENIED`.
    - `approveVerification`: Chuyển `verification.status = VERIFIED`, gán `verifiedAt`, `verifiedBy`; đồng thời cập nhật `User`: `landlordVerified = true`, `landlordVerificationStatus = "VERIFIED"`, `landlordVerifiedAt`, `landlordVerifiedBy`, `landlordRejectionReason = null`.
    - `rejectVerification`: Kiểm tra `reason` không rỗng, chuyển `verification.status = REJECTED`, cập nhật `User`: `landlordVerified = false`, `landlordVerificationStatus = "REJECTED"`, `landlordRejectionReason`.
  - [SecureStorageServiceImpl.java](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/backend/src/main/java/com/doan/core/business/service/impl/SecureStorageServiceImpl.java): Lưu tệp vào thư mục cấu hình `app.storage.secure-dir` (mặc định `uploads/secure`), kiểm tra dung lượng `<= 50MB`, phần mở rộng hợp lệ (`ALLOWED_EXTENSIONS`), chống Path Traversal (`..`, `/`, `\`) và tạo `fileKey = UUID.randomUUID().toString()`.
- **Repository, Entity & Enum**:
  - [LandlordVerificationRepository.java](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/backend/src/main/java/com/doan/core/business/repository/LandlordVerificationRepository.java): `findTopByUserIdOrderByCreatedAtDesc`, `searchVerifications` (JPQL lọc theo `status` và từ khóa trên `fullName`, `email`, `phone`, `propertyAddress`, `documentNumber`), `countByStatus`.
  - [LandlordVerification.java](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/backend/src/main/java/com/doan/core/business/entity/LandlordVerification.java) (bảng `landlord_verifications`).
  - [LandlordVerificationDocument.java](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/backend/src/main/java/com/doan/core/business/entity/LandlordVerificationDocument.java) (bảng `landlord_verification_documents`).
  - [LandlordVerificationType.java](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/backend/src/main/java/com/doan/core/business/entity/LandlordVerificationType.java) (`OWNERSHIP_CERTIFICATE`, `AUTHORIZATION_CONTRACT`).
  - [LandlordVerificationStatus.java](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/backend/src/main/java/com/doan/core/business/entity/LandlordVerificationStatus.java) (`UNVERIFIED`, `PENDING`, `VERIFIED`, `REJECTED`).

#### b) Frontend
- **Routes** ([AppRoutes.tsx](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/frontend/src/routes/AppRoutes.tsx)):
  - Chủ trọ: `/landlord/verification` $\to$ [LandlordVerificationPage.tsx](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/frontend/src/features/landlord/pages/verification/LandlordVerificationPage.tsx) (hiển thị theo trạng thái `VERIFIED`, `PENDING`, `REJECTED` / `UNVERIFIED`, kiểm tra file ảnh `< 15MB`, nộp form multipart và gọi `fetchProfile()` đồng bộ huy hiệu).
  - Admin: `/admin/verifications` $\to$ [AdminVerificationsPage.tsx](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/frontend/src/features/admin/pages/AdminVerificationsPage.tsx) (bảng phân trang, thẻ thống kê overview, modal xem chi tiết & preview ảnh giấy tờ, nút Phê duyệt / Từ chối kèm lý do).
- **Service**: [landlordVerificationService.ts](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/frontend/src/shared/services/landlordVerificationService.ts).

---

### 2.3. UC05, UC06 & UC07 – Đăng tin phòng trọ, Kiểm duyệt tự động & Admin duyệt tin

#### a) Backend
- **Controller (Chủ trọ - UC05)**: [LandlordRoomController.java](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/backend/src/main/java/com/doan/core/business/controller/landlord/LandlordRoomController.java) (`@RequestMapping("/api/v1/landlord/rooms")`, `@PreAuthorize("hasAnyRole('LANDLORD', 'ADMIN')")`)
  - `POST /api/v1/landlord/rooms/upload-images`: Nhận `MultipartFile[] files`, gọi `roomService.uploadRoomImages(landlordId, files)`.
  - `POST /api/v1/landlord/rooms`: Nhận `@Valid @RequestBody RoomRequest`, gọi `roomService.createRoom(request)`.
  - `PUT /api/v1/landlord/rooms/{id}`: Cập nhật phòng qua `roomService.updateRoom(id, request)`.
  - `DELETE /api/v1/landlord/rooms/{id}`: Xóa phòng qua `roomService.deleteRoom(id)`.
- **Controller ảnh công khai có Watermark**: [PublicRoomImageController.java](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/backend/src/main/java/com/doan/core/business/controller/PublicRoomImageController.java) (`@RequestMapping("/api/v1/public/rooms/images")`)
  - `GET /file/{fileKey}/watermarked` & `GET /{id}/watermarked`: Đọc ảnh gốc từ `secureStorageService`, gọi [ImageWatermarkUtil.java](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/backend/src/main/java/com/doan/core/common/util/ImageWatermarkUtil.java) (`applyWatermark(...)`) vẽ chữ chìm nghiêng `STAYCONNECT.VN` và huy hiệu góc dưới phải `StayConnect • Phòng Trọ Xác Minh`, trả về `image/jpeg`.
- **Service Phòng (UC05)**: [RoomServiceImpl.java](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/backend/src/main/java/com/doan/core/business/service/impl/RoomServiceImpl.java)
  - `uploadRoomImages(landlordId, files)`: Tính `ImageHashUtil.computeDHash(is)`, lưu file vào thư mục `rooms` qua `secureStorageService`, đối soát với `roomImageRepository.findImagesOfOtherLandlords(landlordId)` để đặt cờ cảnh báo sớm `duplicateWithOtherLandlord`, và trả về `watermarkedUrl` (`/api/v1/public/rooms/images/file/{fileKey}/watermarked`) cùng `imageHash`.
  - `createRoom(RoomRequest)`:
    - Kiểm tra dữ liệu đầu vào (`name`, `listedPrice > 0`, `standardDeposit >= 0`, `maxCapacity > 0`, `area > 0`), kiểm tra trùng tên phòng (`ROOM_CODE_EXISTS`), kiểm tra vị trí (`VietnamLocationConstants.validateLocation`), mã hóa tiện nghi (`RoomAmenityConstants.encode`), kế thừa địa chỉ/tọa độ từ `Building` nếu có.
    - Gọi `roomRiskScoringService.evaluateRoomRisk(landlordId, null, request)` (**kích hoạt UC06**).
    - Lưu `Room`, `RoomImage` (kèm `imageHash`, `fileKey`, `storagePath`) và gọi `roomAuditLogService.logAction(..., "CREATED", ...)`.
    - Nếu `riskResult.isHasStolenImages()` $\to$ ném `ErrorCode.ROOM_STOLEN_IMAGES_DETECTED` (HTTP 403); nếu `totalRiskScore > 60` $\to$ ném `ErrorCode.ROOM_CONTENT_RISK_REJECTED` (HTTP 400). *(Lưu ý: do `@Transactional`, cần lưu ý hành vi rollback/commit hoặc trạng thái trả về khi ném `BaseException` — hiện `createRoom` và `updateRoom` ném `BaseException` sau `save` và `logAction`).*
  - `updateRoom(roomId, RoomRequest)`: Chặn sửa nếu `LOCKED_STOLEN_IMAGES` (`ROOM_LOCKED_MODERATION`), chạy lại `evaluateRoomRisk`, ghi `RoomAuditLog` (`UPDATED`).
  - `deleteRoom(roomId)`: Chặn xóa nếu có hợp đồng (`ROOM_HAS_HISTORY`), đang có báo xấu `PENDING`, hoặc từng bị `HIDE_ROOM` / `BAN_USER`.
- **Service Kiểm duyệt tự động (UC06)**:
  - [RoomRiskScoringServiceImpl.java](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/backend/src/main/java/com/doan/core/business/service/impl/RoomRiskScoringServiceImpl.java) (`evaluateRoomRisk`):
    - Kiểm tra `wantsPublic` phải có `imageUrls.size() >= 3` (`ROOM_MIN_IMAGES_REQUIRED`).
    - Gọi `ContentRiskDetector.detect(combinedContent)` quét `name + description + addressDetail`:
      - SĐT (`PHONE_PATTERN`, `SPACED_PHONE_PATTERN`): `+25` điểm (`RISK_PHONE_DETECTED`).
      - Link MXH / chat ngoài (`SOCIAL_LINK_PATTERN`): `+30` điểm (`RISK_SOCIAL_LINK_DETECTED`).
      - Số TK ngân hàng (`BANK_ACCOUNT_PATTERN`) hoặc từ khóa cọc gấp (`SUSPICIOUS_DEPOSIT_KEYWORDS`): `+40` điểm (`RISK_BANK_PREPAY_DETECTED`).
    - Kiểm tra giá/cọc: giá `< 500_000` (`+30`, `RISK_PRICE_TOO_LOW`), cọc `> listedPrice * 3` (`+20`, `RISK_DEPOSIT_TOO_HIGH`), cọc `== 0` (`+10`, `RISK_ZERO_DEPOSIT`).
    - Đối soát `imageHashes` với `roomImageRepository.findImagesOfOtherLandlords(landlordId)` bằng `ImageHashUtil.calculateHammingDistance(...) <= 8` (`DUPLICATE_HAMMING_THRESHOLD`): nếu trùng $\to$ `VIOLATION_STOLEN_IMAGE` (`+100` điểm, `hasStolenImages = true`).
    - Phân luồng kết quả: `LOCKED_STOLEN_IMAGES` (trộm ảnh) / `REJECTED` (`> 60`) / `PENDING_REVIEW` (`30–60`) / `APPROVED` (`< 30`).
  - [ContentRiskDetector.java](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/backend/src/main/java/com/doan/core/common/util/ContentRiskDetector.java): Bộ biểu thức chính quy (Regex) và từ điển phát hiện rủi ro.
  - [ImageHashUtil.java](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/backend/src/main/java/com/doan/core/common/util/ImageHashUtil.java): Thuật toán dHash (resize ảnh `9x8`, chuyển mức xám, so sánh 64 cặp pixel ngang liền kề tạo chuỗi hex 16 ký tự và tính khoảng cách Hamming bằng `Long.bitCount(h1 ^ h2)`).
- **Controller & Service Kiểm duyệt Admin (UC07)**:
  - [AdminRoomModerationController.java](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/backend/src/main/java/com/doan/core/business/controller/admin/AdminRoomModerationController.java) (`@RequestMapping("/api/v1/admin/rooms")`, `@PreAuthorize("hasRole('ADMIN')")`)
    - `GET /moderation`: Lọc danh sách phòng theo `moderationStatus` và `minRiskScore` (`roomRepository.findModerationRooms`).
    - `GET /{id}/moderation-detail`: Trả về `RoomModerationDetailResponse` gồm `room`, `riskEvaluation` (giải mã JSON từ `room.riskEvaluationDetails`) và `auditLogs`.
    - `GET /{id}/audit-logs`: Trả về danh sách `RoomAuditLogResponse`.
    - `POST /{id}/approve`: Đặt `moderationStatus = "APPROVED"`, `status = RoomStatus.AVAILABLE`, `isPublic = true`, ghi log `MODERATION_APPROVED`.
    - `POST /{id}/reject`: Đặt `moderationStatus = "REJECTED"`, `status = RoomStatus.STOPPED`, `isPublic = false`, ghi log `MODERATION_REJECTED`.
    - `POST /{id}/unlock`: Mở khóa tin bị `LOCKED_STOLEN_IMAGES` về `APPROVED`, `AVAILABLE`, `isPublic = true`, ghi log `MODERATION_UNLOCKED`.
  - [RoomAuditLogServiceImpl.java](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/backend/src/main/java/com/doan/core/business/service/impl/RoomAuditLogServiceImpl.java): Ghi và truy vấn lịch sử `RoomAuditLog`.
- **Entity & DTO**:
  - [Room.java](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/backend/src/main/java/com/doan/core/business/entity/Room.java) (bảng `rooms`: `riskScore`, `riskEvaluationDetails`, `moderationStatus`, `moderationReason`, `moderatedAt`, `moderatedBy`, `isPublic`, `status`).
  - [RoomAuditLog.java](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/backend/src/main/java/com/doan/core/business/entity/RoomAuditLog.java) (bảng `room_audit_logs`).
  - [RoomRequest.java](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/backend/src/main/java/com/doan/core/business/dto/room/RoomRequest.java).

#### b) Frontend
- **Chủ trọ (UC05)**:
  - Route `/landlord/rooms` $\to$ [RoomListPage.tsx](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/frontend/src/features/landlord/pages/rooms/RoomListPage.tsx) (hiển thị banner khuyến khích xác minh nhận Tick xanh nếu `!isVerified`, gọi các hook `useRooms`, `useCreateRoom`, `useUpdateRoom`, `useDeleteRoom`).
  - Modal tạo/sửa phòng: [RoomFormModal.tsx](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/frontend/src/features/landlord/pages/rooms/components/RoomFormModal.tsx) (`handleFileUpload` gọi `landlordService.uploadRoomImages`, lưu `hashByUrl`, hiển thị cảnh báo nếu `duplicateWithOtherLandlord` và gửi kèm `imageUrls`, `imageHashes`, `amenities` khi submit).
  - Service: [landlordService.ts](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/frontend/src/shared/services/landlordService.ts).
- **Admin (UC07)**:
  - Route `/admin/rooms/moderation` $\to$ [AdminRoomModerationPage.tsx](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/frontend/src/features/admin/pages/AdminRoomModerationPage.tsx) (lọc trạng thái `PENDING_REVIEW`, `LOCKED_STOLEN_IMAGES`, `REJECTED`, `APPROVED`; hiển thị badge điểm rủi ro; modal chi tiết tách tab thông tin vi phạm + `Timeline` lịch sử `auditLogs`; thao tác Phê duyệt / Từ chối / Mở khóa).
  - Service: [roomModerationService.ts](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/frontend/src/shared/services/roomModerationService.ts).

---

### 2.4. UC19 – Gửi báo cáo vi phạm & Xử lý chế tài

#### a) Backend
- **Controller (Người dùng gửi & theo dõi)**: [ReportController.java](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/backend/src/main/java/com/doan/core/business/controller/ReportController.java) (`@RequestMapping("/api/v1/reports")`)
  - `GET /search-users`: Tìm kiếm tài khoản có thể tố cáo theo từ khóa (loại trừ chính mình và Admin).
  - `POST /`: Tiếp nhận `@Valid @RequestBody CreateReportRequest`, gọi `reportService.createReport(request)`.
  - `GET /my`: Lấy danh sách lịch sử đơn đã gửi có lọc (`status`, `violationType`, `keyword`) và phân trang (`PageResponse<ReportResponse>`).
- **Controller Upload ảnh bằng chứng**: [FileController.java](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/backend/src/main/java/com/doan/core/business/controller/FileController.java)
  - `POST /api/v1/files/upload-multiple` (`folder = "reports"`): Lưu ảnh bằng chứng tố cáo và trả về URL.
- **Controller (Admin xử lý báo cáo)**: [AdminReportController.java](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/backend/src/main/java/com/doan/core/business/controller/admin/AdminReportController.java) (`@RequestMapping({"/api/admin/reports", "/api/v1/admin/reports"})`, `@PreAuthorize("hasRole('ADMIN')")`)
  - `GET /`: Lọc danh sách đơn tố cáo toàn hệ thống có phân trang.
  - `GET /{id}`: Xem chi tiết đơn tố cáo.
  - `POST /{id}/enforce`: Thi hành biện pháp xử lý theo `EnforceReportRequest` (`action`, `conclusionNote`).
- **Service**: [ReportServiceImpl.java](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/backend/src/main/java/com/doan/core/business/service/impl/ReportServiceImpl.java)
  - `createReport(CreateReportRequest)`:
    - Kiểm tra `reporterId != landlordId` (`REPORT_SELF_FORBIDDEN`), `landlord.role != ROLE_ADMIN`, và không tồn tại đơn `PENDING` cùng `(reporterId, landlordId)` (`REPORT_DUPLICATE_PENDING`).
    - Nếu có `roomId`: xác minh phòng thuộc chủ trọ bị tố cáo và gọi `serializeRoomSnapshot(attachedRoom)` lưu snapshot JSON (`roomId`, `roomName`, `buildingName`, `listedPrice`, `standardDeposit`, `addressDetail`).
    - Làm sạch và giới hạn tối đa 5 `evidenceImages`, sinh mã báo cáo dạng `BC%06d` (sau khi lưu lần đầu để lấy `id`).
  - `enforceReport(id, EnforceReportRequest)`:
    - Chỉ xử lý khi `report.status == ReportStatus.PENDING` (`REPORT_ALREADY_HANDLED`).
    - 4 nhánh `switch (action)`:
      - `DISMISS`: Đặt `status = REJECTED`, thông báo cho người tố cáo.
      - `WARN_USER`: Gọi `applyBadWarning(target, note)` (`hasBadWarning = true`, tăng `warningCount`, lưu `warningNote`), đặt `status = RESOLVED`, thông báo cho chủ trọ và người tố cáo.
      - `HIDE_ROOM`: Yêu cầu `report.getRoom() != null`, gọi `hideSingleRoom` (đặt `isPublic = false`, `status = STOPPED`, `moderationStatus = "REJECTED"`, ghi `RoomAuditLog` với hành động `"REPORT_HIDE_ROOM"`), áp dụng `applyBadWarning` cho chủ trọ, đặt `status = RESOLVED`, gửi thông báo.
      - `BAN_USER`: Đặt chủ trọ `status = UserStatus.LOCKED`, `enabled = false`, `lockedReason = note`, `applyBadWarning`, thu hồi toàn bộ token qua `refreshTokenRepository.revokeAllByUserId(...)`, ẩn & dừng toàn bộ phòng qua `roomRepository.findAllByLandlordId(...)`, tự động đóng (`RESOLVED`) tất cả đơn `PENDING` khác của chủ trọ này và gửi thông báo cho tất cả người tố cáo liên quan.
- **Repository, Entity & Enum**:
  - [LandlordReportRepository.java](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/backend/src/main/java/com/doan/core/business/repository/LandlordReportRepository.java): `existsByReporterIdAndLandlordIdAndStatus`, `filterReports`, `filterMyReports`, `findDetailById`, `countByLandlordIds`.
  - [LandlordReport.java](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/backend/src/main/java/com/doan/core/business/entity/LandlordReport.java) (bảng `reports`).
  - [ReportViolationType.java](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/backend/src/main/java/com/doan/core/business/enums/ReportViolationType.java) (`DEPOSIT_FRAUD`, `FAKE_INFO`, `HARASSMENT`, `OTHER`).
  - [ReportStatus.java](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/backend/src/main/java/com/doan/core/business/enums/ReportStatus.java) (`PENDING`, `RESOLVED`, `REJECTED`).
  - [ReportEnforceAction.java](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/backend/src/main/java/com/doan/core/business/enums/ReportEnforceAction.java) (`DISMISS`, `WARN_USER`, `HIDE_ROOM`, `BAN_USER`).
  - [CreateReportRequest.java](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/backend/src/main/java/com/doan/core/business/dto/report/CreateReportRequest.java) & [EnforceReportRequest.java](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/backend/src/main/java/com/doan/core/business/dto/report/EnforceReportRequest.java).

#### b) Frontend
- **Gửi báo cáo từ chi tiết phòng**:
  - Trang [RoomDetailPage.tsx](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/frontend/src/features/room/pages/RoomDetailPage.tsx) nhúng [ReportLandlordModal.tsx](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/frontend/src/features/room/components/ReportLandlordModal.tsx) (tự điền `landlordId`, `landlordName`, tùy chọn checkbox đính kèm `roomId`, upload tối đa 5 ảnh qua `fileService.uploadMultipleImages(validFiles, 'reports')`, gọi hook `useCreateReport`).
- **Trang lịch sử báo cáo & Gửi báo cáo tìm kiếm tài khoản**:
  - Routes `/tenant/reports` và `/landlord/reports` $\to$ [MyReportsPage.tsx](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/frontend/src/features/tenant/pages/reports/MyReportsPage.tsx) kết hợp [CreateReportModal.tsx](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/frontend/src/features/tenant/pages/reports/CreateReportModal.tsx) (debounce 300ms tìm user qua `useSearchReportTargetUsers`, chọn loại vi phạm, upload ảnh, submit qua `useCreateReport`).
- **Trang xử lý báo cáo của Admin**:
  - Route `/admin/reports` $\to$ [AdminReportsPage.tsx](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/frontend/src/features/admin/pages/AdminReportsPage.tsx) (sử dụng `useReports` và `useEnforceReportAction`; cho phép chọn `DISMISS`, `WARN_USER`, `HIDE_ROOM` (chỉ hiện khi đơn có `room?.id`), `BAN_USER`).
- **Hooks & Services**:
  - [useCreateReport.ts](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/frontend/src/shared/hooks/common/useCreateReport.ts)
  - [reportService.ts](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/frontend/src/shared/services/reportService.ts)
  - [adminService.ts](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/frontend/src/shared/services/adminService.ts)

---

## 3. Phụ lục: Bảng mã lỗi nghiệp vụ và cấu trúc CSDL liên quan

### 3.1. Bảng mã lỗi tập trung ([ErrorCode.java](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/backend/src/main/java/com/doan/core/common/exception/ErrorCode.java))

| Mã lỗi | HTTP Status | Mô tả thông điệp hệ thống | UC liên quan |
| :--- | :---: | :--- | :--- |
| `AUTH_001` (`USERNAME_ALREADY_EXISTS`) | 409 | Tên đăng nhập đã tồn tại trong hệ thống | UC01 |
| `AUTH_002` (`EMAIL_ALREADY_EXISTS`) | 409 | Email này đã được sử dụng | UC01 |
| `AUTH_014` (`INVALID_OTP`) | 400 | Mã xác thực OTP không chính xác | UC01 |
| `AUTH_015` (`OTP_EXPIRED`) | 400 | Mã xác thực OTP đã hết hạn hoặc không tồn tại | UC01 |
| `AUTH_016` (`OTP_RATE_LIMITED`) | 429 | Vui lòng chờ ít nhất 60 giây trước khi yêu cầu gửi lại mã OTP | UC01 |
| `AUTH_017` (`OTP_MAX_ATTEMPTS`) | 400 | Đã nhập sai mã OTP quá 5 lần | UC01 |
| `KYC_001` (`KYC_DOCUMENT_NOT_FOUND`) | 404 | Không tìm thấy tệp tin giấy tờ xác minh | UC03, UC04 |
| `KYC_002` (`KYC_ACCESS_DENIED`) | 403 | Không có quyền truy cập vào tài liệu xác minh này | UC03, UC04 |
| `LANDLORD_002` (`LANDLORD_VERIFICATION_NOT_FOUND`) | 404 | Không tìm thấy hồ sơ xác minh chủ trọ | UC04 |
| `ROOM_002` (`ROOM_CODE_EXISTS`) | 409 | Tên phòng đã tồn tại trong tòa nhà / danh sách phòng độc lập | UC05 |
| `ROOM_006` (`ROOM_MIN_IMAGES_REQUIRED`) | 400 | Cần tải lên tối thiểu 3 ảnh thực tế của phòng trọ | UC05, UC06 |
| `ROOM_007` (`ROOM_STOLEN_IMAGES_DETECTED`) | 403 | Hình ảnh trùng khớp với tin đăng của chủ trọ khác, khóa vĩnh viễn | UC05, UC06 |
| `ROOM_008` (`ROOM_CONTENT_RISK_REJECTED`) | 400 | Nội dung chứa thông tin rủi ro cao (> 60đ), tin bị từ chối | UC05, UC06 |
| `ROOM_009` (`ROOM_LOCKED_MODERATION`) | 403 | Phòng đang bị khóa do vi phạm kiểm duyệt, không thể thao tác | UC05, UC07 |
| `RPT_001` (`REPORT_NOT_FOUND`) | 404 | Không tìm thấy hồ sơ báo xấu | UC19 |
| `RPT_002` (`REPORT_ALREADY_HANDLED`) | 400 | Báo cáo này đã được xử lý trước đó | UC19 |
| `RPT_003` (`REPORT_SELF_FORBIDDEN`) | 400 | Không thể tự báo xấu tài khoản của chính mình | UC19 |
| `RPT_004` (`REPORT_DUPLICATE_PENDING`) | 409 | Đã gửi báo xấu cho chủ trọ này và đang chờ xử lý | UC19 |

### 3.2. Các bảng dữ liệu chính trong [schema.sql](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/backend/src/main/resources/schema.sql)

- `users`: Lưu thông tin tài khoản, vai trò, trạng thái (`ACTIVE`, `LOCKED`, `INACTIVE`), trạng thái xác minh chủ trọ (`landlord_verified`, `landlord_verification_status`, `landlord_rejection_reason`, `landlord_verified_at`, `landlord_verified_by`) và thông tin cảnh báo vi phạm (`has_bad_warning`, `warning_count`, `warning_note`).
- `landlord_verifications` & `landlord_verification_documents`: Lưu hồ sơ giấy tờ pháp lý chủ trọ và khóa tệp (`file_key`, `storage_path`) trong vùng lưu trữ riêng tư.
- `rooms`, `room_images` & `room_audit_logs`: Lưu tin đăng phòng trọ, kết quả kiểm duyệt (`risk_score`, `risk_evaluation_details`, `moderation_status`, `moderation_reason`, `moderated_at`, `moderated_by`), mã băm ảnh (`image_hash`) và nhật ký kiểm toán mọi thay đổi/kiểm duyệt.
- `reports` & `notifications`: Lưu đơn báo cáo vi phạm (`code`, `room_snapshot`, `violation_type`, `evidence_images`, `status`, `admin_action`, `conclusion_note`, `handled_by`, `handled_at`) và thông báo đẩy tới các tài khoản liên quan.
