# Thiết Kế Biểu Đồ Lớp Backend — Chức Năng Tạo Hợp Đồng (Create Contract)

> **Hệ thống**: Roomi — Quản lý nhà trọ & ghép người ở ghép  
> **Phạm vi**: Kiến trúc Backend (`Spring Boot / Java 21`) cho chức năng **Tạo hợp đồng thuê phòng mới (`UC 19`)** — kiểm tra phòng `AVAILABLE`, xác thực người đại diện & khách thực tế cư trú, khởi tạo `Contract` (`ACTIVE`, `version = 1`), gán `ContractTenant`, gán dịch vụ thỏa thuận `ContractService`, cập nhật phòng sang `OCCUPIED` và gửi thông báo cho các khách thuê đã liên kết tài khoản.  
> **Quy ước biểu diễn**: Gom 1 cấp package (`controller`, `dto`, `service`, `repository`, `entity`), bỏ Frontend, Enum, `*ServiceImpl` và các lớp helper tĩnh thừa; lớp Service chỉ liệt kê phương thức; quan hệ Controller ↔ Service, Service ↔ Repository, Repository ↔ Entity, Controller/Service ↔ DTO, DTO ↔ Entity đều dùng **Association (`--`)**; chỉ giữa DTO ↔ DTO và Entity ↔ Entity mới dùng **Composition (`*--`)** hoặc **Aggregation (`o--`)**; tuyệt đối không dùng đường nối mũi tên hay nét đứt.  
> **File PlantUML kèm theo**: [class_diagram_create_contract.puml](file:///E:/DoAnTotNgiep/Doc/class_diagram_create_contract.puml)

---

## 1. Các lớp tham gia

1. **Package `controller`**:
   - **`LandlordContractController`** ([LandlordContractController.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/controller/landlord/LandlordContractController.java)):
     - Thuộc tính: `contractService : ContractService`.
     - Phương thức: `createContract(request: ContractCreateRequest) : ResponseEntity<ContractResponse>` (`POST /api/v1/landlord/contracts`).
2. **Package `dto`**:
   - **`ContractCreateRequest`** ([ContractCreateRequest.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/dto/contract/ContractCreateRequest.java)): `roomId`, `representativeTenantId`, `tenantIds`, `startDate`, `endDate`, `rentPrice`, `depositAmount`, `paymentCycleDay`, `termsAndConditions`, `services : List<ContractServiceItemRequest>`.
   - **`ContractServiceItemRequest`** ([ContractServiceItemRequest.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/dto/contract/ContractServiceItemRequest.java)): `serviceId`, `initialIndex`, `appliedUnitPrice`.
   - **`ContractResponse`** ([ContractResponse.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/dto/contract/ContractResponse.java)) & **`ContractServiceResponse`**: Thông tin hợp đồng phản hồi (`fromEntity(contract: Contract)`).
   - **`ContractRoomInfo`** ([ContractRoomInfo.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/dto/contract/ContractRoomInfo.java)): `fromEntity(room: Room)`.
   - **`TenantSummary`** ([TenantSummary.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/dto/tenant/TenantSummary.java)): `fromTenant(tenant: Tenant)` và `fromContractTenant(ct: ContractTenant)`.
3. **Package `service`** *(chỉ liệt kê phương thức thuộc luồng tạo hợp đồng)*:
   - **`ContractService`** ([ContractService.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/service/ContractService.java), cài đặt tại [ContractServiceImpl.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/service/impl/ContractServiceImpl.java)): `createContract(request)`.
4. **Package `repository`**:
   - `ContractRepository` (`save`), `ContractTenantRepository` (`saveAll`), `ContractServiceRepository` (`saveAll`), `RoomRepository` (`findByIdAndBuildingLandlordId`, `save`), `TenantRepository` (`findAllByIdsAndLandlordId`), `UtilityServiceRepository` (`findAllByIdInAndLandlordId`), `UserRepository` (`getReferenceById`), `NotificationRepository` (`save`).
5. **Package `entity`**:
   - `Contract` ([Contract.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/Contract.java)), `ContractTenant` ([ContractTenant.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/ContractTenant.java)), `ContractService` ([ContractService.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/ContractService.java)), `Room` ([Room.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/Room.java)), `Building` ([Building.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/Building.java)), `Tenant` ([Tenant.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/Tenant.java)), `UtilityService` ([UtilityService.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/UtilityService.java)), `User` ([User.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/User.java)), `Notification` ([Notification.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/Notification.java)).

---

## 2. Luồng xử lý Tạo hợp đồng chi tiết (`createContract`)

1. **Kiểm tra ngày & trạng thái phòng**:
   - Kiểm tra `endDate > startDate`.
   - Tìm phòng thuộc chủ trọ qua `RoomRepository.findByIdAndBuildingLandlordId(roomId, landlordId)`; bắt buộc phòng đang ở trạng thái `AVAILABLE`.
2. **Xác thực khách thuê**:
   - Xác định tập `residentIds` (khách thực tế cư trú trong phòng; nếu không truyền `tenantIds` thì lấy `representativeTenantId`).
   - Gộp `residentIds` và `representativeTenantId` thành `allTenantIds`, truy vấn batch qua `TenantRepository.findAllByIdsAndLandlordId(allTenantIds, landlordId)` để đảm bảo mọi khách thuê tồn tại và thuộc quyền quản lý của chủ trọ.
3. **Lưu hợp đồng & liên kết khách thuê**:
   - Tạo `Contract` (`status = ACTIVE`, `version = 1`, `landlord` lấy từ `UserRepository.getReferenceById(landlordId)`), lưu qua `ContractRepository.save()`, gán `rootContractId = savedContract.getId()` rồi lưu cập nhật.
   - Tạo danh sách `ContractTenant` đánh dấu rõ `isRepresentative` (đại diện) và `isResident` (người ở thực tế), lưu batch qua `ContractTenantRepository.saveAll()`.
4. **Gắn dịch vụ thỏa thuận**:
   - Chỉ gắn các dịch vụ có trong `request.getServices()` (không fallback sang dịch vụ mặc định của phòng).
   - Truy vấn batch từ `UtilityServiceRepository.findAllByIdInAndLandlordId()`, tạo snapshot `ContractService` (`serviceName`, `unit`, `appliedUnitPrice`, `billingMethod`, `lastIndex = initialIndex` cho dịch vụ `METER_INDEX`) và lưu qua `ContractServiceRepository.saveAll()`.
5. **Cập nhật phòng & gửi thông báo**:
   - Chuyển `Room` sang trạng thái `OCCUPIED`, cập nhật `currentOccupancy = residentIds.size()` và lưu qua `RoomRepository.save(room)`.
   - Duyệt danh sách khách thuê có tài khoản liên kết (`linkStatus == LINKED && user != null`), tạo `Notification` (`CONTRACT`) và lưu qua `NotificationRepository.save()`. Trả về `ContractResponse.fromEntity(savedContract)`.

---

## 3. Phân tích quan hệ trong Biểu đồ lớp

- **Association (`--`)**:
  - Giữa Controller ↔ Service (`LandlordContractController -- ContractService`), Controller ↔ DTOs.
  - Giữa Service ↔ Repositories (`ContractService` ↔ `ContractRepository`, `ContractTenantRepository`, `ContractServiceRepository`, `RoomRepository`, `TenantRepository`, `UtilityServiceRepository`, `UserRepository`, `NotificationRepository`), Service ↔ DTOs.
  - Giữa Repository ↔ Entity tương ứng, DTO ↔ Entity (`ContractResponse -- Contract`, `ContractRoomInfo -- Room`, `TenantSummary -- ContractTenant`).
  - Giữa các Entity tham chiếu: `Contract -- Room` / `User`, `ContractTenant -- Tenant`, `ContractService -- UtilityService`, `Tenant` / `UtilityService` / `Building` / `Room` / `Notification` ↔ `User`.
- **Composition (`*--`)** *(chỉ dùng giữa DTO ↔ DTO và Entity ↔ Entity)*:
  - DTO: `ContractCreateRequest *-- "0..*" ContractServiceItemRequest`; `ContractResponse` lồng `ContractRoomInfo`, `TenantSummary`, `0..* ContractServiceResponse`.
  - Entity: `Contract "1" *-- "0..*" ContractService`, `Contract "1" *-- "0..*" ContractTenant`.
- **Aggregation (`o--`)** *(chỉ dùng giữa Entity ↔ Entity)*:
  - `Building "1" o-- "0..*" Room : rooms`.
