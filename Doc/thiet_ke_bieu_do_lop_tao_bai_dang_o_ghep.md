# Thiết Kế Biểu Đồ Lớp Backend — Chức Năng Tạo Bài Đăng Ở Ghép (Create Roommate Post)

> **Hệ thống**: Roomi — Quản lý nhà trọ & ghép người ở ghép  
> **Phạm vi**: Kiến trúc Backend (`Spring Boot / Java 21`) cho chức năng **Tạo bài đăng tìm bạn ở ghép (`createPost`)** — hỗ trợ liên kết phòng đang thuê (theo hợp đồng `ACTIVE`), phòng trên sàn (`Room`), hoặc tìm quanh khu vực bản đồ (mặc định Hà Nội `21.0285, 105.8048`, bán kính `3.0 km`), kèm snapshot dịch vụ và lưu album ảnh `RoommatePostImage`.  
> **Quy ước biểu diễn**: Gom 1 cấp package (`controller`, `dto`, `service`, `repository`, `entity`), bỏ Frontend, Enum, `*ServiceImpl` và các lớp helper tĩnh thừa; lớp Service chỉ liệt kê phương thức; quan hệ Controller ↔ Service, Service ↔ Repository, Repository ↔ Entity, Controller/Service ↔ DTO, DTO ↔ Entity đều dùng **Association (`--`)**; chỉ giữa DTO ↔ DTO và Entity ↔ Entity mới dùng **Composition (`*--`)** hoặc **Aggregation (`o--`)**; tuyệt đối không dùng đường nối mũi tên hay nét đứt.  
> **File PlantUML kèm theo**: [class_diagram_create_roommate_post.puml](file:///E:/DoAnTotNgiep/Doc/class_diagram_create_roommate_post.puml)

---

## 1. Các lớp tham gia

1. **Package `controller`**:
   - **`TenantRoommateController`** ([TenantRoommateController.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/controller/tenant/TenantRoommateController.java)):
     - Thuộc tính: `roommateService : RoommateService`.
     - Phương thức: `createPost(request: RoommatePostRequest) : ResponseEntity<RoommatePostResponse>` (`POST /api/v1/tenant/posts`).
2. **Package `dto`**:
   - **`RoommatePostRequest`** ([RoommatePostRequest.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/dto/roommate/RoommatePostRequest.java)): `title`, `description`, `postType`, `roomId`, `roomAddress`, `district`, `city`, `sharePrice`, `totalRoomPrice`, `neededRoommates`, `latitude`, `longitude`, `radiusKm`, `genderPreference`, `isNoSmoking`, `isPetFriendly`, `isAutoApprove`, `imageUrls`.
   - **`RoommatePostResponse`** ([RoommatePostResponse.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/dto/roommate/RoommatePostResponse.java)) kèm **`PostRoomInfo`**, **`PostServiceDto`** ([PostServiceDto.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/dto/roommate/PostServiceDto.java)) và **`UserSummary`** ([UserSummary.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/dto/user/UserSummary.java)).
3. **Package `service`** *(chỉ liệt kê phương thức thuộc luồng tạo bài đăng)*:
   - **`RoommateService`** ([RoommateService.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/service/RoommateService.java), cài đặt tại [RoommateServiceImpl.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/service/impl/RoommateServiceImpl.java)): `createPost(request: RoommatePostRequest) : RoommatePostResponse` cùng 2 hàm nội bộ `buildServiceSnapshots(activeContract, room)` và `serializeServices(roomId, serviceDtos)`.
4. **Package `repository`**:
   - `RoommatePostRepository` (`save`), `UserRepository` (`findById`), `RoomRepository` (`findById`), `ContractRepository` (`findActiveContractByUserIdAndRoomId`).
5. **Package `entity`**:
   - `RoommatePost` ([RoommatePost.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/RoommatePost.java)), `RoommatePostImage` ([RoommatePostImage.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/RoommatePostImage.java)), `User` ([User.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/User.java)), `Room` ([Room.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/Room.java)), `RoomImage` ([RoomImage.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/RoomImage.java)), `Building` ([Building.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/Building.java)), `UtilityService` ([UtilityService.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/UtilityService.java)), `Contract` ([Contract.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/Contract.java)), `ContractService` ([ContractService.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/ContractService.java)).

---

## 2. Luồng xử lý Tạo bài đăng ở ghép (`createPost`)

1. **Xác định người đăng**: Lấy `userId` hiện tại và nạp `User` qua `UserRepository.findById(userId)`.
2. **Xử lý theo nguồn phòng (`roomId != null` vs tìm quanh khu vực)**:
   - **Có liên kết phòng (`roomId != null`)**:
     - Tìm `Room` qua `RoomRepository.findById(roomId)`.
     - Tra hợp đồng đang hiệu lực gắn với user qua `ContractRepository.findActiveContractByUserIdAndRoomId(userId, TenantLinkStatus.LINKED, room.getId())`.
     - Gọi `buildServiceSnapshots(activeContract, room)` để lấy bảng giá dịch vụ ưu tiên từ `Contract.contractServices` (nếu có hợp đồng) hoặc fallback sang `Room.services`, sau đó tuần tự hóa thành JSON bằng `serializeServices(...)`.
     - Lấy `totalRoomPrice` từ `activeContract.getRentPrice()` hoặc fallback `room.getListedPrice()`. Nếu chưa có `roomAddress` / tọa độ thì kế thừa từ `Room` hoặc `Building`.
   - **Không có `roomId` (`null`)**: Nếu thiếu tọa độ/bán kính, dùng mặc định `latitude = 21.0285`, `longitude = 105.8048`, `radiusKm = 3.0`.
3. **Kiểm tra chi phí, khởi tạo & lưu bài đăng**:
   - Kiểm tra `sharePrice <= totalRoomPrice` (nếu vượt ném lỗi `BAD_REQUEST`).
   - Xác định `postType`: nếu có `room` → `HAS_ROOM`, ngược lại dùng `request.getPostType()` hoặc mặc định `SEARCHING_ROOM`.
   - Khởi tạo `RoommatePost` (`currentRoommates = 1`, `status = OPEN`, `expiresAt = now().plusDays(30)`), thêm các `RoommatePostImage` qua `post.addImage(url, order++)` (cascade lưu cùng bài đăng), lưu qua `RoommatePostRepository.save(post)` và trả về `RoommatePostResponse.fromEntity(saved)`.

---

## 3. Phân tích quan hệ trong Biểu đồ lớp

- **Association (`--`)**:
  - Giữa Controller ↔ Service (`TenantRoommateController -- RoommateService`), Controller ↔ DTOs.
  - Giữa Service ↔ Repositories (`RoommateService` ↔ `RoommatePostRepository`, `UserRepository`, `RoomRepository`, `ContractRepository`), Service ↔ DTOs.
  - Giữa Repository ↔ Entity tương ứng, DTO ↔ Entity (`RoommatePostResponse -- RoommatePost`, `PostRoomInfo -- Room`, `UserSummary -- User`).
  - Giữa các Entity tham chiếu: `RoommatePost -- User` / `Room`, `Contract -- Room` / `User`, `ContractService -- UtilityService`, `Building` / `Room` / `UtilityService` ↔ `User`.
- **Composition (`*--`)** *(chỉ dùng giữa DTO ↔ DTO và Entity ↔ Entity)*:
  - DTO: `RoommatePostResponse` lồng `UserSummary`, `PostRoomInfo`, `0..* PostServiceDto`.
  - Entity: `RoommatePost "1" *-- "0..*" RoommatePostImage`, `Room "1" *-- "0..*" RoomImage`, `Contract "1" *-- "0..*" ContractService`.
- **Aggregation (`o--`)** *(chỉ dùng giữa Entity ↔ Entity)*:
  - `Building "1" o-- "0..*" Room : rooms`, `Room "0..*" o-- "0..*" UtilityService : services`.
