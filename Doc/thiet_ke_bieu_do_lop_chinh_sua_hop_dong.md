# Thiết Kế Biểu Đồ Lớp Backend — Chức Năng Chỉnh Sửa Hợp Đồng (Amend Contract)

> **Hệ thống**: Roomi — Quản lý nhà trọ & ghép người ở ghép  
> **Phạm vi**: Kiến trúc Backend (`Spring Boot / Java 21`) cho chức năng **Chỉnh sửa / gia hạn hợp đồng (`UC 20` — `amendContract`)** — chuyển hợp đồng `ACTIVE` hiện tại sang `SUPERSEDED`, clone phiên bản mới (`version + 1`, giữ nguyên `rootContractId` và trỏ `parentContractId`), sao chép khách thuê, kế thừa hoặc cập nhật danh mục dịch vụ tiện ích (giữ lại chỉ số đồng hồ cũ), chuyển các lời mời liên kết đang `PENDING` sang phiên bản mới và tự động gửi thông báo tới các khách thuê đã liên kết.  
> **Quy ước biểu diễn**: Gom 1 cấp package (`controller`, `dto`, `service`, `repository`, `entity`), bỏ Frontend, Enum, `*ServiceImpl` và các lớp helper tĩnh thừa; lớp Service chỉ liệt kê phương thức thuộc luồng chỉnh sửa hợp đồng; quan hệ Controller ↔ Service, Service ↔ Repository, Repository ↔ Entity, Controller/Service ↔ DTO, DTO ↔ Entity đều dùng **Association (`--`)**; chỉ giữa DTO ↔ DTO và Entity ↔ Entity mới dùng **Composition (`*--`)** hoặc **Aggregation (`o--`)**; tuyệt đối không dùng đường nối mũi tên hay nét đứt.  
> **File PlantUML kèm theo**: [class_diagram_amend_contract.puml](file:///E:/DoAnTotNgiep/Doc/class_diagram_amend_contract.puml)

---

## 1. Các lớp tham gia

1. **Package `controller`**:
   - **`LandlordContractController`** ([LandlordContractController.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/controller/landlord/LandlordContractController.java)):
     - Thuộc tính: `contractService : ContractService`.
     - Phương thức: `amendContract(id: Long, request: ContractAmendRequest) : ResponseEntity<ContractResponse>` (`POST /api/v1/landlord/contracts/{id}/amend`).
2. **Package `dto`**:
   - **`ContractAmendRequest`** & **`AmendServiceItem`** ([ContractAmendRequest.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/dto/contract/ContractAmendRequest.java)): Dữ liệu điều chỉnh (`startDate`, `endDate`, `rentPrice`, `termsAndConditions`, `amendmentReason`, `services : List<AmendServiceItem>`).
   - **`ContractResponse`** & **`ContractServiceResponse`** ([ContractResponse.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/dto/contract/ContractResponse.java)), **`ContractRoomInfo`** ([ContractRoomInfo.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/dto/contract/ContractRoomInfo.java)), **`TenantSummary`** ([TenantSummary.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/dto/tenant/TenantSummary.java)): Phiên bản hợp đồng mới sau chỉnh sửa (`fromEntity(contract: Contract)`).
3. **Package `service`** *(chỉ liệt kê phương thức thuộc luồng chỉnh sửa hợp đồng)*:
   - **`ContractService`** ([ContractService.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/service/ContractService.java), cài đặt tại [ContractServiceImpl.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/service/impl/ContractServiceImpl.java)): `amendContract(contractId, request)`.
4. **Package `repository`**:
   - `ContractRepository` (`findByIdAndLandlordIdWithDetails`, `findHistoryByRootId`, `save`), `ContractTenantRepository` (`saveAll`), `ContractServiceRepository` (`saveAll`), `UtilityServiceRepository` (`findAllByIdInAndLandlordId`), `TenantLinkInvitationRepository` (`findByContractIdAndStatus`, `saveAll`), `NotificationRepository` (`save`).
5. **Package `entity`**:
   - `Contract` ([Contract.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/Contract.java)), `ContractTenant` ([ContractTenant.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/ContractTenant.java)), `ContractService` ([ContractService.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/ContractService.java)), `UtilityService` ([UtilityService.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/UtilityService.java)), `Tenant` ([Tenant.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/Tenant.java)), `TenantLinkInvitation` ([TenantLinkInvitation.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/TenantLinkInvitation.java)), `Room` ([Room.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/Room.java)), `Building` ([Building.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/Building.java)), `Notification` ([Notification.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/Notification.java)), `User` ([User.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/User.java)).

---

## 2. Luồng xử lý Chỉnh sửa hợp đồng chi tiết (`amendContract`)

1. **Xác thực hợp đồng & tính số phiên bản**:
   - Tìm hợp đồng thuộc chủ trọ qua `ContractRepository.findByIdAndLandlordIdWithDetails(contractId, landlordId)` và kiểm tra `status == ACTIVE`.
   - Kiểm tra ngày hợp lệ (`newEndDate > newStartDate`, mặc định `newStartDate = LocalDate.now()` nếu không truyền).
   - Truy vấn lịch sử các phiên bản theo `rootContractId` qua `ContractRepository.findHistoryByRootId(rootId)` để xác định `nextVersion = max(version) + 1`.
2. **Đánh dấu bản cũ & khởi tạo bản mới**:
   - Chuyển hợp đồng hiện tại sang `ContractStatus.SUPERSEDED` và lưu qua `ContractRepository.save(activeContract)`.
   - Khởi tạo bản `Contract` mới (`status = ACTIVE`, giữ `room`, `landlord`, `depositAmount`, `paymentCycleDay`, `rootContractId`, gắn `parentContractId = activeContract.getId()`, `version = nextVersion`, cập nhật `startDate`, `endDate`, `rentPrice`, `termsAndConditions`, `amendmentReason`) và lưu qua `ContractRepository.save(clonedContract)`.
3. **Clone khách thuê & cập nhật dịch vụ**:
   - Sao chép toàn bộ `ContractTenant` (`isRepresentative`, `isResident`) sang bản mới và lưu batch qua `ContractTenantRepository.saveAll()`.
   - Nếu `request.getServices() == null`: clone nguyên trạng danh sách `ContractService` cũ (kể cả `lastIndex`). Ngược lại, đối chiếu dịch vụ giữ lại theo `contractServiceId`/`serviceId` để kế thừa `lastIndex`, hoặc tra danh mục mới qua `UtilityServiceRepository.findAllByIdInAndLandlordId()`, rồi lưu batch qua `ContractServiceRepository.saveAll()`.
4. **Chuyển lời mời liên kết & gửi thông báo**:
   - Truy vấn các `TenantLinkInvitation` đang `PENDING` của hợp đồng cũ qua `TenantLinkInvitationRepository.findByContractIdAndStatus(activeContract.getId(), InvitationStatus.PENDING)`, trỏ `contract` sang bản mới và lưu qua `saveAll()`.
   - Duyệt danh sách khách thuê đã liên kết tài khoản (`linkStatus == LINKED && user != null`), khử trùng theo `userId`, tạo `Notification` (`NotificationType.CONTRACT`, nêu thay đổi giá thuê nếu có và lý do điều chỉnh) và lưu qua `NotificationRepository.save()`. Trả về `ContractResponse.fromEntity(savedClone)`.

---

## 3. Phân tích quan hệ trong Biểu đồ lớp

- **Association (`--`)**:
  - Giữa Controller ↔ Service (`LandlordContractController -- ContractService`), Controller ↔ DTOs (`ContractAmendRequest`, `ContractResponse`).
  - Giữa Service ↔ Repositories (`ContractService` ↔ `ContractRepository`, `ContractTenantRepository`, `ContractServiceRepository`, `UtilityServiceRepository`, `TenantLinkInvitationRepository`, `NotificationRepository`), Service ↔ DTOs/Entities.
  - Giữa Repository ↔ Entity tương ứng; DTO ↔ Entity (`ContractResponse -- Contract`, `ContractRoomInfo -- Room`, `TenantSummary -- ContractTenant`).
  - Giữa các Entity tham chiếu: `Contract -- Room` / `User`, `ContractTenant -- Tenant`, `ContractService -- UtilityService`, `TenantLinkInvitation -- Tenant` / `User` / `Contract`, `Tenant` / `UtilityService` / `Building` / `Room` / `Notification` ↔ `User`.
- **Composition (`*--`) & Aggregation (`o--`)** *(chỉ dùng giữa DTO ↔ DTO và Entity ↔ Entity)*:
  - DTO: `ContractAmendRequest *-- "0..*" AmendServiceItem : services`; `ContractResponse *-- "0..1" ContractRoomInfo : room`, `ContractResponse *-- "0..*" ContractServiceResponse : services`, `ContractResponse o-- "0..1" TenantSummary : representativeTenant`, `ContractResponse o-- "0..*" TenantSummary : tenants`.
  - Entity: `Contract "1" *-- "0..*" ContractService : contractServices`, `Contract "1" *-- "0..*" ContractTenant : contractTenants`; `Building "1" o-- "0..*" Room : rooms`.
