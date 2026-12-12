# Thiết Kế Biểu Đồ Lớp Backend — Chức Năng Tạo Phòng Trọ (Create Room)

> **Hệ thống**: Roomi — Quản lý nhà trọ & ghép người ở ghép  
> **Phạm vi**: Kiến trúc Backend (`Spring Boot / Java 21`) cho chức năng **Tạo phòng trọ mới (`UC 06`)** kèm tải ảnh bảo mật & đối soát trùng lặp dHash, chấm điểm rủi ro tự động và ghi nhật ký khởi tạo phòng (`RoomAuditLog`).  
> **Quy ước biểu diễn**: Gom 1 cấp package (`controller`, `dto`, `service`, `repository`, `entity`), bỏ Frontend, Enum, `*ServiceImpl` và các lớp helper tĩnh thừa; lớp Service chỉ liệt kê phương thức; quan hệ Controller ↔ Service, Service ↔ Service, Service ↔ Repository, Repository ↔ Entity đều dùng **Association (`--`)**; chỉ giữa Entity ↔ Entity và DTO ↔ DTO mới dùng **Composition (`*--`)** hoặc **Aggregation (`o--`)**; tuyệt đối không dùng đường nối mũi tên hay nét đứt.  
> **File PlantUML kèm theo**: [class_diagram_create_room.puml](file:///E:/DoAnTotNgiep/Doc/class_diagram_create_room.puml)

---

## 1. Các lớp tham gia

1. **Package `controller`**:
   - **`LandlordRoomController`** ([LandlordRoomController.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/controller/landlord/LandlordRoomController.java)):
     - Thuộc tính: `roomService : RoomService`.
     - Phương thức: `createRoom(request: RoomRequest) : ResponseEntity<RoomResponse>`, `uploadImages(files: MultipartFile[]) : ResponseEntity<List<RoomImageUploadResponse>>`.
2. **Package `dto`**:
   - **`RoomRequest`** ([RoomRequest.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/dto/room/RoomRequest.java)): `buildingId : Long`, `provinceId : Integer`, `wardId : Integer`, `addressDetail : String`, `name : String`, `floor : Integer`, `area : BigDecimal`, `listedPrice : Long`, `standardDeposit : Long`, `maxCapacity : Integer`, `furnishingLevel : String`, `amenities : List<String>`, `serviceIds : List<Long>`, `description : String`, `status : RoomStatus`, `coverImageUrl : String`, `imageUrls : List<String>`, `imageHashes : List<String>`, `latitude : Double`, `longitude : Double`, `isPublic : Boolean`.
   - **`RoomResponse`** ([RoomResponse.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/dto/room/RoomResponse.java)): Đầy đủ các thuộc tính phản hồi (`id`, `buildingId`, `buildingName`, `name`, `floor`, `area`, `listedPrice`, `standardDeposit`, `maxCapacity`, `currentOccupancy`, `furnishingLevel`, `amenities`, `services : List<UtilityServiceResponse>`, `description`, `status`, `provinceId`, `wardId`, `province`, `ward`, `addressDetail`, `fullAddress`, `coverImageUrl`, `imageUrls`, `watermarkedImageUrls`, `latitude`, `longitude`, `landlord : UserSummary`, `createdAt`, `amenitiesMask`, `serviceIds`, `isPublic`, `riskScore`, `riskEvaluationDetails`, `moderationStatus`, `moderationReason`, `moderatedAt`, `moderatedByName`) và `fromEntity(room: Room) : RoomResponse`.
   - **`RoomImageUploadResponse`** ([RoomImageUploadResponse.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/dto/room/RoomImageUploadResponse.java)): `fileKey`, `originalFilename`, `storagePath`, `watermarkedUrl`, `imageHash`, `duplicateWithOtherLandlord`, `duplicateWarningMessage`.
   - **`StoredFileInfo`** ([StoredFileInfo.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/dto/storage/StoredFileInfo.java)): `fileKey`, `originalFilename`, `storedFilename`, `storagePath`, `contentType`, `fileSize`.
   - **`RoomRiskEvaluationResult`** ([RoomRiskEvaluationResult.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/dto/room/RoomRiskEvaluationResult.java)) & **`RuleViolationDetail`**: `totalRiskScore`, `moderationAction`, `roomStatus`, `isPublic`, `moderationReason`, `hasStolenImages`, `stolenFromRoomInfo`, `triggeredRules : List<RuleViolationDetail>`, `contentDetection : DetectionResult`.
   - **`UtilityServiceResponse`** ([UtilityServiceResponse.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/dto/service/UtilityServiceResponse.java)) & **`UserSummary`** ([UserSummary.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/dto/user/UserSummary.java)).
3. **Package `service`** *(chỉ liệt kê phương thức thuộc luồng tạo phòng)*:
   - **`RoomService`** ([RoomService.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/service/RoomService.java), cài đặt tại [RoomServiceImpl.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/service/impl/RoomServiceImpl.java)): `createRoom(request: RoomRequest) : RoomResponse`, `uploadRoomImages(landlordId: Long, files: MultipartFile[]) : List<RoomImageUploadResponse>`.
   - **`RoomRiskScoringService`** ([RoomRiskScoringService.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/service/RoomRiskScoringService.java)): `evaluateRoomRisk(landlordId: Long, currentRoomId: Long, request: RoomRequest) : RoomRiskEvaluationResult`.
   - **`RoomAuditLogService`** ([RoomAuditLogService.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/service/RoomAuditLogService.java)): `logAction(room: Room, actor: User, action: String, oldStatus: String, newStatus: String, oldModerationStatus: String, newModerationStatus: String, riskScore: Integer, reason: String, changedSummary: String) : void`.
   - **`SecureStorageService`** ([SecureStorageService.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/service/SecureStorageService.java)): `storeSecureFile(file: MultipartFile, subFolder: String) : StoredFileInfo`.
4. **Package `repository`**:
   - **`RoomRepository`**: `existsByBuildingIdAndName(buildingId: Long, name: String) : boolean`, `existsByBuildingIsNullAndLandlordIdAndName(landlordId: Long, name: String) : boolean`, `save(room: Room) : Room`.
   - **`BuildingRepository`**: `findByIdAndLandlordId(id: Long, landlordId: Long) : Optional<Building>`.
   - **`UtilityServiceRepository`**: `findAllByIdInAndLandlordId(ids: Collection<Long>, landlordId: Long) : List<UtilityService>`.
   - **`RoomImageRepository`**: `findImagesOfOtherLandlords(landlordId: Long) : List<RoomImage>`.
   - **`RoomAuditLogRepository`**: `save(log: RoomAuditLog) : RoomAuditLog`.
   - **`UserRepository`**: `findById(id: Long) : Optional<User>`.
5. **Package `entity`**:
   - **`Room`** ([Room.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/Room.java)), **`RoomImage`** ([RoomImage.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/RoomImage.java)), **`RoomAuditLog`** ([RoomAuditLog.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/RoomAuditLog.java)), **`Building`** ([Building.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/Building.java)), **`UtilityService`** ([UtilityService.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/UtilityService.java)), **`User`** ([User.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/User.java)).

---

## 2. Luồng xử lý Tạo phòng chi tiết

1. **Tải ảnh phòng (`POST /api/v1/landlord/rooms/upload-images`)**:
   - `LandlordRoomController.uploadImages()` gọi `RoomService.uploadRoomImages(landlordId, files)`.
   - Tính perceptual hash dHash 64-bit cho từng ảnh, lưu file bảo mật qua `SecureStorageService.storeSecureFile(file, "rooms")` trả về `StoredFileInfo`, đối chiếu khoảng cách Hamming với danh sách ảnh của chủ trọ khác từ `RoomImageRepository.findImagesOfOtherLandlords(landlordId)` và trả về `List<RoomImageUploadResponse>`.
2. **Tạo phòng mới (`POST /api/v1/landlord/rooms`)**:
   - `RoomService.createRoom(request)` kiểm tra dữ liệu đầu vào (`name`, `listedPrice`, `standardDeposit`, `maxCapacity`, `area`), nạp `User` chủ trọ qua `UserRepository.findById()`.
   - Nếu có `buildingId`, tìm `Building` qua `BuildingRepository.findByIdAndLandlordId()`, kiểm tra trùng tên bằng `RoomRepository.existsByBuildingIdAndName()` và tự kế thừa địa chỉ/tọa độ nếu chưa truyền; nếu phòng độc lập, kiểm tra trùng tên bằng `RoomRepository.existsByBuildingIsNullAndLandlordIdAndName()`.
   - Mã hóa danh sách tiện nghi vào `amenitiesMask`, nạp `List<UtilityService>` qua `UtilityServiceRepository.findAllByIdInAndLandlordId()`.
   - Gọi `RoomRiskScoringService.evaluateRoomRisk(landlordId, null, request)` để chấm điểm rủi ro (`riskScore`, `moderationStatus`, `roomStatus`, `isPublic`) và đối soát ảnh trùng.
   - Tạo `Room` kèm danh sách `RoomImage`, lưu qua `RoomRepository.save(room)`, gọi `RoomAuditLogService.logAction(..., "CREATED", ...)` lưu `RoomAuditLog` qua `RoomAuditLogRepository.save()`, và trả về `RoomResponse.fromEntity(saved)`.

---

## 3. Phân tích quan hệ trong Biểu đồ lớp

- **Association (`--`)**:
  - Giữa Controller ↔ Service (`LandlordRoomController -- RoomService`), Controller ↔ DTOs.
  - Giữa Service ↔ Service (`RoomService` ↔ `RoomRiskScoringService`, `SecureStorageService`, `RoomAuditLogService`), Service ↔ Repositories, Service ↔ DTOs.
  - Giữa Repository ↔ Entity tương ứng, và DTO ↔ Entity (`RoomResponse -- Room`, `UtilityServiceResponse -- UtilityService`, `UserSummary -- User`).
  - Giữa các Entity tham chiếu đơn: `Building` / `UtilityService` / `Room` ↔ `User`, `RoomAuditLog` ↔ `Room` / `User`.
- **Composition (`*--`)** *(chỉ dùng giữa DTO ↔ DTO và Entity ↔ Entity)*:
  - DTO: `RoomResponse *-- "0..*" UtilityServiceResponse`, `RoomResponse *-- "0..1" UserSummary`, `RoomRiskEvaluationResult *-- "0..*" RuleViolationDetail`.
  - Entity: `Room "1" *-- "0..*" RoomImage : images`.
- **Aggregation (`o--`)** *(chỉ dùng giữa Entity ↔ Entity)*:
  - `Building "1" o-- "0..*" Room : rooms`.
  - `Room "0..*" o-- "0..*" UtilityService : services`.
