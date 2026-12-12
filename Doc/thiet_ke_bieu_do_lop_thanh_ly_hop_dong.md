# Thiết Kế Biểu Đồ Lớp Backend — Chức Năng Thanh Lý Hợp Đồng (Terminate Contract)

> **Hệ thống**: Roomi — Quản lý nhà trọ & ghép người ở ghép  
> **Phạm vi**: Kiến trúc Backend (`Spring Boot / Java 21`) cho chức năng **Thanh lý hợp đồng (`terminateContract`)** — kiểm tra hợp đồng `ACTIVE` và điều kiện không còn hóa đơn chưa hoàn tất, tạo hóa đơn thanh lý (`InvoiceType.TERMINATION`) kèm khấu trừ tiền cọc và hoàn trả/thu thêm, cập nhật hợp đồng sang `TERMINATED`, giải phóng phòng về `AVAILABLE`, đóng các bài đăng tìm bạn ở ghép đang mở gắn với phòng và gửi thông báo cho khách thuê đã liên kết.  
> **Quy ước biểu diễn**: Gom 1 cấp package (`controller`, `dto`, `service`, `repository`, `entity`), bỏ Frontend, Enum, `*ServiceImpl` và các lớp helper tĩnh thừa; lớp Service chỉ liệt kê phương thức thuộc luồng thanh lý; quan hệ Controller ↔ Service, Service ↔ Service, Service ↔ Repository, Repository ↔ Entity, Controller/Service ↔ DTO, DTO ↔ Entity đều dùng **Association (`--`)**; chỉ giữa DTO ↔ DTO và Entity ↔ Entity mới dùng **Composition (`*--`)** hoặc **Aggregation (`o--`)**; tuyệt đối không dùng đường nối mũi tên hay nét đứt.  
> **File PlantUML kèm theo**: [class_diagram_terminate_contract.puml](file:///E:/DoAnTotNgiep/Doc/class_diagram_terminate_contract.puml)

---

## 1. Các lớp tham gia

1. **Package `controller`**:
   - **`LandlordContractController`** ([LandlordContractController.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/controller/landlord/LandlordContractController.java)):
     - Thuộc tính: `contractService : ContractService`.
     - Phương thức: `terminateContract(id: Long, request: ContractTerminateRequest) : ResponseEntity<InvoiceResponse>` (`POST /api/v1/landlord/contracts/{id}/terminate`).
2. **Package `dto`**:
   - **`ContractTerminateRequest`** ([ContractTerminateRequest.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/dto/contract/ContractTerminateRequest.java)): Dữ liệu chốt dịch vụ & phát sinh lúc thanh lý (`items : List<InvoiceItemRequest>`, `adjustments : List<InvoiceAdjustmentRequest>`, `alreadyRefunded`, `refundPaymentMethod`, `note`).
   - **`InvoiceItemRequest`** & **`InvoiceAdjustmentRequest`** (static nested class trong [CreateInvoiceRequest.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/dto/invoice/CreateInvoiceRequest.java)).
   - **`InvoiceResponse`** & **`InvoiceItemResponse`** ([InvoiceResponse.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/dto/invoice/InvoiceResponse.java)), **`ContractBrief`** ([ContractBrief.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/dto/contract/ContractBrief.java)), **`RoomBrief`** ([RoomBrief.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/dto/room/RoomBrief.java)), **`TenantSummary`** ([TenantSummary.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/dto/tenant/TenantSummary.java)): Hóa đơn thanh lý phản hồi (`fromEntity`).
3. **Package `service`** *(chỉ liệt kê phương thức thuộc luồng thanh lý hợp đồng)*:
   - **`ContractService`** ([ContractService.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/service/ContractService.java), cài đặt tại [ContractServiceImpl.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/service/impl/ContractServiceImpl.java)): `terminateContract`.
   - **`InvoiceService`** ([InvoiceService.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/service/InvoiceService.java), cài đặt tại [InvoiceServiceImpl.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/service/impl/InvoiceServiceImpl.java)): `createTerminationInvoice` cùng hai phương thức xử lý nội bộ `appendServiceItems`, `appendAdjustmentItems`.
4. **Package `repository`**:
   - `ContractRepository` (`findByIdAndLandlordIdWithDetails`, `save`), `ContractServiceRepository` (`findByContractId`), `ContractTenantRepository` (`countByContractIdAndIsResidentTrue`), `InvoiceRepository` (`findByContractRootContractIdAndStatusInOrderByIdDesc`, `save`), `InvoiceItemRepository` (`saveAll`), `RoomRepository` (`save`), `RoommatePostRepository` (`findByRoomIdAndStatus`, `saveAll`), `NotificationRepository` (`save`).
5. **Package `entity`**:
   - `Contract` ([Contract.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/Contract.java)), `ContractService` ([ContractService.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/ContractService.java)), `ContractTenant` ([ContractTenant.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/ContractTenant.java)), `Tenant` ([Tenant.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/Tenant.java)), `Invoice` ([Invoice.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/Invoice.java)), `InvoiceItem` ([InvoiceItem.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/InvoiceItem.java)), `Room` ([Room.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/Room.java)), `Building` ([Building.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/Building.java)), `RoommatePost` ([RoommatePost.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/RoommatePost.java)), `Notification` ([Notification.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/Notification.java)), `User` ([User.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/User.java)).

---

## 2. Luồng xử lý Thanh lý hợp đồng chi tiết (`terminateContract`)

1. **Xác thực hợp đồng & khởi tạo hóa đơn thanh lý (`InvoiceService.createTerminationInvoice`)**:
   - Tìm hợp đồng thuộc chủ trọ qua `ContractRepository.findByIdAndLandlordIdWithDetails(contractId, landlordId)` và kiểm tra `status == ACTIVE`.
   - Kiểm tra qua `InvoiceRepository.findByContractRootContractIdAndStatusInOrderByIdDesc(...)` xem còn hóa đơn chưa hoàn tất (`DRAFT`, `UNPAID`, `PARTIALLY_PAID`, `OVERDUE`) theo `rootContractId` không (nếu còn sẽ báo lỗi).
   - Chốt tiền dịch vụ kỳ cuối qua `appendServiceItems` (không tự cộng tiền thuê phòng `roomPrice = 0L`, sử dụng `ContractServiceRepository.findByContractId` và `ContractTenantRepository.countByContractIdAndIsResidentTrue`) và phụ thu/giảm trừ qua `appendAdjustmentItems`.
   - Khấu trừ tiền cọc (`deposit = contract.getDepositAmount()`, `paidAmount = min(deposit, totalAmount)`, `refundAmount = max(0, deposit - totalAmount)`) và xác định `InvoiceStatus`:
     - `deposit > totalAmount`: `REFUND` (nếu `alreadyRefunded == true`) hoặc `PENDING_REFUND`.
     - `deposit == totalAmount`: `PAID`.
     - `deposit < totalAmount`: `PARTIALLY_PAID` (nếu `deposit > 0`) hoặc `UNPAID`.
   - Lưu `Invoice` (`InvoiceType.TERMINATION`) qua `InvoiceRepository.save()` và danh sách `InvoiceItem` qua `InvoiceItemRepository.saveAll()`.
2. **Cập nhật hợp đồng, phòng & bài đăng ở ghép**:
   - Cập nhật `Contract`: `depositRefundAmount = refundAmount`, `terminatedAt = Instant.now()`, `status = TERMINATED`, lưu qua `ContractRepository.save()`.
   - Cập nhật `Room`: `status = AVAILABLE`, `currentOccupancy = 0`, lưu qua `RoomRepository.save()`.
   - Truy vấn các `RoommatePost` đang `OPEN` gắn với phòng qua `RoommatePostRepository.findByRoomIdAndStatus(roomId, RoommatePostStatus.OPEN)`, chuyển toàn bộ sang `CLOSED` và lưu qua `RoommatePostRepository.saveAll()`.
3. **Thông báo khách thuê & phản hồi**:
   - Lọc các khách thuê trong `contractTenants` có `linkStatus == LINKED` và `user != null`, tạo `Notification` (`NotificationType.CONTRACT`, `relatedEntityType = "CONTRACT"`) nêu rõ số tiền cọc hoàn trả hoặc cần đóng thêm, lưu qua `NotificationRepository.save()`. Trả về `InvoiceResponse`.

---

## 3. Phân tích quan hệ trong Biểu đồ lớp

- **Association (`--`)**:
  - Giữa Controller ↔ Service (`LandlordContractController -- ContractService`), Controller ↔ DTOs (`ContractTerminateRequest`, `InvoiceResponse`).
  - Giữa Service ↔ Service (`ContractService -- InvoiceService`), Service ↔ Repositories (`ContractService` với `ContractRepository`, `RoomRepository`, `RoommatePostRepository`, `NotificationRepository`; `InvoiceService` với `InvoiceRepository`, `InvoiceItemRepository`, `ContractServiceRepository`, `ContractTenantRepository`), Service ↔ DTOs/Entities.
  - Giữa Repository ↔ Entity tương ứng; DTO ↔ Entity (`InvoiceResponse -- Invoice`, `ContractBrief -- Contract`, `RoomBrief -- Room`, `TenantSummary -- ContractTenant`).
  - Giữa các Entity tham chiếu: `Contract -- Room` / `User`, `ContractTenant -- Tenant`, `Tenant -- User`, `Invoice -- Contract`, `InvoiceItem -- ContractService`, `Building -- User`, `Room -- User`, `RoommatePost -- Room` / `User`, `Notification -- User`.
- **Composition (`*--`) & Aggregation (`o--`)** *(chỉ dùng giữa DTO ↔ DTO và Entity ↔ Entity)*:
  - DTO: `ContractTerminateRequest *-- "0..*" InvoiceItemRequest` / `InvoiceAdjustmentRequest`; `InvoiceResponse *-- "0..1" ContractBrief` / `RoomBrief` / `"0..*" InvoiceItemResponse`, `InvoiceResponse o-- "0..1" TenantSummary`.
  - Entity: `Contract "1" *-- "0..*" ContractService`, `Contract "1" *-- "0..*" ContractTenant`; `Invoice "1" *-- "0..*" InvoiceItem`; `Building "1" o-- "0..*" Room`.
