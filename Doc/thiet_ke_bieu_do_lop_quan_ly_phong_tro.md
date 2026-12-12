# Thiết Kế Biểu Đồ Lớp Backend — Module Quản Lý Phòng Trọ (Chủ Trọ)

> **Hệ thống**: Roomi — Quản lý nhà trọ & ghép người ở ghép  
> **Phạm vi**: Kiến trúc Backend (`Spring Boot / Java 21`) cho module Quản lý Phòng trọ của Chủ trọ (`UC 05 – UC 08`, tải ảnh & đối soát dHash, đánh giá rủi ro và ghi nhật ký kiểm duyệt) — biểu diễn theo lớp Controller → DTO → Service (chỉ giữ phương thức, bỏ `*ServiceImpl`) → Repository → Entity, bỏ Frontend và Enum theo yêu cầu vẽ tách riêng BE.  
> **File PlantUML kèm theo**: [class_diagram_manage_rooms.puml](file:///E:/DoAnTotNgiep/Doc/class_diagram_manage_rooms.puml)

---

## 1. Các lớp tham gia (Backend)

1. **Tầng Presentation (`com.doan.core.business.controller.landlord`)**:
   - **`LandlordRoomController`** ([LandlordRoomController.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/controller/landlord/LandlordRoomController.java)): Endpoint `/api/v1/landlord/rooms`, tiếp nhận yêu cầu REST (`getRooms`, `getRoomById`, `createRoom`, `uploadImages`, `updateRoom`, `deleteRoom`) và ủy quyền xử lý cho `RoomService`.
2. **Tầng DTO (`com.doan.core.business.dto`)**:
   - **`RoomFilterRequest`** ([RoomFilterRequest.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/dto/room/RoomFilterRequest.java)): Kế thừa `PagingRequest`, chứa điều kiện lọc `buildingId`, `floor`, `status`, `keyword`, `search`.
   - **`RoomRequest`** ([RoomRequest.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/dto/room/RoomRequest.java)): Payload tạo mới và cập nhật phòng (`buildingId`, `provinceId`, `wardId`, `addressDetail`, `name`, `floor`, `area`, `listedPrice`, `standardDeposit`, `maxCapacity`, `furnishingLevel`, `amenities`, `serviceIds`, `description`, `status`, `coverImageUrl`, `imageUrls`, `imageHashes`, `latitude`, `longitude`, `isPublic`).
   - **`RoomResponse`** ([RoomResponse.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/dto/room/RoomResponse.java)): Chứa `UtilityServiceResponse` và `UserSummary`; cung cấp `fromEntity()` và `publicView()`.
   - **`RoomImageUploadResponse`** ([RoomImageUploadResponse.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/dto/room/RoomImageUploadResponse.java)): Kết quả upload ảnh gồm `fileKey`, `watermarkedUrl`, `imageHash` (dHash) và cảnh báo trùng ảnh `duplicateWithOtherLandlord`.
   - **`RoomRiskEvaluationResult`** ([RoomRiskEvaluationResult.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/dto/room/RoomRiskEvaluationResult.java)) & **`RoomAuditLogResponse`** ([RoomAuditLogResponse.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/dto/room/RoomAuditLogResponse.java)) & **`PageResponse<T>`**.
3. **Tầng Service & Common (`com.doan.core.business.service` & `common`)**:
   - **`RoomService`** ([RoomService.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/service/RoomService.java), cài đặt tại [RoomServiceImpl.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/service/impl/RoomServiceImpl.java)): Xử lý trọn vẹn nghiệp vụ `getRooms`, `getRoomById`, `createRoom`, `updateRoom`, `uploadRoomImages`, `deleteRoom`.
   - **`RoomRiskScoringService`** ([RoomRiskScoringService.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/service/RoomRiskScoringService.java)): Chấm điểm rủi ro rule-based, kiểm tra số ảnh tối thiểu và đối soát trộm ảnh (`evaluateRoomRisk`).
   - **`RoomAuditLogService`** ([RoomAuditLogService.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/service/RoomAuditLogService.java)): Lưu vết lịch sử tạo/cập nhật/kiểm duyệt phòng (`logAction`, `getRoomAuditLogs`).
   - **`SecureStorageService`** ([SecureStorageService.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/service/SecureStorageService.java)): Lưu và đọc tệp ảnh phòng an toàn (`storeSecureFile`, `loadSecureFileAsResource`, `deleteSecureFile`).
   - Utilities & Exception: `RoomAmenityConstants`, `VietnamLocationConstants`, `SecurityUtils`, `BaseException`.
4. **Tầng Repository (`com.doan.core.business.repository`)**:
   - `RoomRepository`, `BuildingRepository`, `UtilityServiceRepository`, `RoomImageRepository`, `RoomAuditLogRepository`, `ContractRepository`, `UserRepository`.
5. **Tầng Entity (`com.doan.core.business.entity`)**:
   - Kế thừa `BaseEntity`: `Room` ([Room.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/Room.java)), `Building` ([Building.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/Building.java)), `UtilityService` ([UtilityService.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/UtilityService.java)), `User`.
   - Độc lập: `RoomImage` ([RoomImage.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/RoomImage.java)), `RoomAuditLog` ([RoomAuditLog.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/RoomAuditLog.java)).

---

## 2. Luồng nghiệp vụ chính

1. **Tìm kiếm & Xem chi tiết (`getRooms`, `getRoomById`)**: Lọc phòng của chủ trọ hiện tại (`SecurityUtils.getCurrentUserId()`) gồm cả phòng trong `Building` lẫn phòng độc lập theo `buildingId`, `floor`, `status`, `keyword` và trả về `PageResponse<RoomResponse>`.
2. **Upload ảnh & kiểm tra bản quyền (`uploadRoomImages`)**: Lưu file vào vùng bảo mật qua `SecureStorageService.storeSecureFile()`, tính perceptual dHash 64-bit, đối chiếu `RoomImage` của chủ trọ khác để trả về `watermarkedUrl` và cảnh báo trùng ảnh nếu khoảng cách Hamming nằm trong ngưỡng.
3. **Thêm mới & Cập nhật phòng (`createRoom`, `updateRoom`)**:
   - Kiểm tra tên phòng không trùng trong tòa nhà / tập phòng độc lập; tự điền địa chỉ, tỉnh/xã và tọa độ từ `Building` nếu có, kiểm tra hợp lệ qua `VietnamLocationConstants.validateLocation()`.
   - Mã hóa danh sách tiện nghi sang `amenitiesMask` qua `RoomAmenityConstants.encode()` và gắn danh sách `UtilityService`.
   - Đánh giá rủi ro qua `RoomRiskScoringService.evaluateRoomRisk()` (yêu cầu tối thiểu 3 ảnh nếu công khai, quét nội dung và dHash trộm ảnh), lưu `Room` + `RoomImage`, ghi `RoomAuditLog` qua `RoomAuditLogService.logAction()`.
   - Khi cập nhật: chặn sửa nếu `moderationStatus` là `LOCKED_STOLEN_IMAGES`, chặn chuyển về `AVAILABLE` nếu phòng đang có hợp đồng hiệu lực.
4. **Xóa phòng (`deleteRoom`)**: Chỉ cho xóa khi phòng chưa có lịch sử hợp đồng.

---

## 3. Quan hệ trong Biểu đồ lớp

- **Generalization (`<|--`)**: `BaseEntity` là lớp cha của `Room`, `Building`, `UtilityService`, `User`; `PagingRequest` là lớp cha của `RoomFilterRequest`.
- **Composition (`*--`)**: `Room` sở hữu `0..* RoomImage`; `RoomResponse` lồng `UtilityServiceResponse` và `UserSummary`.
- **Aggregation (`o--`)**: `LandlordRoomController` giữ `RoomService`; `RoomService`, `RoomRiskScoringService` và `RoomAuditLogService` giữ các Repository tương ứng cùng các Service phụ trợ (`RoomRiskScoringService`, `SecureStorageService`, `RoomAuditLogService`); `Building` chứa danh sách `Room`; `Room` liên kết danh sách `UtilityService`.
- **Association (`--`)**: Kết nối nét liền không mũi tên giữa Controller ↔ DTOs, Service ↔ DTOs / Helpers (`RoomAmenityConstants`, `VietnamLocationConstants`, `SecurityUtils`, `BaseException`), Repository ↔ Entity tương ứng, `Building` / `UtilityService` / `Room` ↔ `User`, và `RoomAuditLog` ↔ `Room` / `User`.
