# Thiết Kế Biểu Đồ Lớp Backend — Chức Năng Tạo Hóa Đơn (Create Invoice)

> **Hệ thống**: Roomi — Quản lý nhà trọ & ghép người ở ghép  
> **Phạm vi**: Kiến trúc Backend (`Spring Boot / Java 21`) cho chức năng **Tạo hóa đơn định kỳ mới (`UC 23`)** (lưu bản nháp `DRAFT` hoặc phát hành ngay `UNPAID`, tính tiền phòng, dịch vụ theo `BillingMethod`, phụ thu/giảm trừ và gửi thông báo cho khách thuê đại diện).  
> **Quy ước biểu diễn**: Gom 1 cấp package (`controller`, `dto`, `service`, `repository`, `entity`), bỏ Frontend, Enum, `*ServiceImpl` và các lớp helper tĩnh thừa; lớp Service chỉ liệt kê phương thức; quan hệ Controller ↔ Service, Service ↔ Repository, Repository ↔ Entity, Controller/Service ↔ DTO, DTO ↔ Entity đều dùng **Association (`--`)**; chỉ giữa DTO ↔ DTO và Entity ↔ Entity mới dùng **Composition (`*--`)** hoặc **Aggregation (`o--`)**; tuyệt đối không dùng đường nối mũi tên hay nét đứt.  
> **File PlantUML kèm theo**: [class_diagram_create_invoice.puml](file:///E:/DoAnTotNgiep/Doc/class_diagram_create_invoice.puml)

---

## 1. Các lớp tham gia

1. **Package `controller`**:
   - **`LandlordInvoiceController`** ([LandlordInvoiceController.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/controller/landlord/LandlordInvoiceController.java)):
     - Thuộc tính: `invoiceService : InvoiceService`.
     - Phương thức: `createInvoice(request: CreateInvoiceRequest) : ResponseEntity<InvoiceResponse>`.
2. **Package `dto`**:
   - **`CreateInvoiceRequest`** ([CreateInvoiceRequest.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/dto/invoice/CreateInvoiceRequest.java)): `contractId : Long`, `billingPeriod : String`, `dueDate : LocalDate`, `isDraft : Boolean`, `items : List<InvoiceItemRequest>`, `adjustments : List<InvoiceAdjustmentRequest>`.
   - **`InvoiceItemRequest`**: `contractServiceId : Long`, `currentIndex : Integer`, `quantity : Integer`.
   - **`InvoiceAdjustmentRequest`**: `type : AdjustmentType`, `reason : String`, `quantity : Integer`, `unitPrice : Long`, `amount : Long`, `unit : String`, `note : String` và `getAmount() : Long`.
   - **`InvoiceResponse`** ([InvoiceResponse.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/dto/invoice/InvoiceResponse.java)): `id`, `contract : ContractBrief`, `room : RoomBrief`, `tenant : TenantSummary`, `billingPeriod`, `invoiceType`, `dueDate`, `roomPrice`, `servicesAmount`, `totalAmount`, `paidAmount`, `remainingAmount`, `depositApplied`, `refundAmount`, `status`, `paymentMethod`, `paidAt`, `cancelReason`, `paymentNote`, `items : List<InvoiceItemResponse>`, `createdAt` và `fromEntity(invoice: Invoice) : InvoiceResponse`.
   - **`InvoiceItemResponse`**, **`ContractBrief`** ([ContractBrief.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/dto/contract/ContractBrief.java)), **`RoomBrief`** ([RoomBrief.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/dto/room/RoomBrief.java)), **`TenantSummary`** ([TenantSummary.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/dto/tenant/TenantSummary.java)).
3. **Package `service`** *(chỉ liệt kê phương thức của luồng tạo hóa đơn)*:
   - **`InvoiceService`** ([InvoiceService.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/service/InvoiceService.java), cài đặt tại [InvoiceServiceImpl.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/service/impl/InvoiceServiceImpl.java)): `createInvoice(request: CreateInvoiceRequest) : InvoiceResponse` cùng 2 hàm nội bộ `appendServiceItems(...)` và `appendAdjustmentItems(...)`.
4. **Package `repository`**:
   - **`InvoiceRepository`**: `existsByContractRootContractIdAndBillingPeriodAndInvoiceTypeAndStatusNot(...) : boolean`, `save(invoice: Invoice) : Invoice`.
   - **`InvoiceItemRepository`**: `saveAll(items: Iterable<InvoiceItem>) : List<InvoiceItem>`.
   - **`ContractRepository`**: `findByIdAndLandlordIdWithDetails(id: Long, landlordId: Long) : Optional<Contract>`.
   - **`ContractServiceRepository`**: `findByContractId(contractId: Long) : List<ContractService>`, `saveAll(services: Iterable<ContractService>) : List<ContractService>`.
   - **`ContractTenantRepository`**: `countByContractIdAndIsResidentTrue(contractId: Long) : long`.
   - **`NotificationRepository`**: `save(notification: Notification) : Notification`.
5. **Package `entity`**:
   - **`Invoice`** ([Invoice.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/Invoice.java)), **`InvoiceItem`** ([InvoiceItem.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/InvoiceItem.java)), **`Contract`** ([Contract.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/Contract.java)), **`ContractService`** ([ContractService.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/ContractService.java)), **`ContractTenant`** ([ContractTenant.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/ContractTenant.java)), **`Tenant`** ([Tenant.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/Tenant.java)), **`Room`** ([Room.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/Room.java)), **`Building`** ([Building.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/Building.java)), **`User`** ([User.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/User.java)), **`Notification`** ([Notification.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/entity/Notification.java)).

---

## 2. Luồng xử lý Tạo hóa đơn chi tiết

1. **Tiếp nhận yêu cầu (`POST /api/v1/landlord/invoices` hoặc `/meter-reading`)**:
   - `LandlordInvoiceController.createInvoice(request)` gọi `InvoiceService.createInvoice(request)`.
2. **Kiểm tra hợp đồng & kỳ cước**:
   - Lấy `Contract` kèm chi tiết phòng, tòa nhà, khách thuê từ `ContractRepository.findByIdAndLandlordIdWithDetails(contractId, landlordId)` — yêu cầu hợp đồng đang `ACTIVE`.
   - Kiểm tra chưa tồn tại hóa đơn `MONTHLY` khác `CANCELLED` trên toàn chuỗi `rootContractId` cho `billingPeriod` qua `InvoiceRepository.existsByContractRootContractIdAndBillingPeriodAndInvoiceTypeAndStatusNot(...)`.
   - Kiểm tra hạn nộp tiền `dueDate`: nếu phát hành chính thức (`!isDraft`), bắt buộc có `dueDate >= now`; nếu lưu nháp (`isDraft = true`) và chưa chọn, tự đặt mặc định +10 ngày.
3. **Tính khoản mục tiền phòng, dịch vụ & phụ thu/giảm trừ**:
   - Tạo dòng cước `ROOM_RENT` từ `contract.getRentPrice()`.
   - Gọi `appendServiceItems(...)` ngay trong `InvoiceService`: lấy danh sách `ContractService` qua `ContractServiceRepository.findByContractId()`, rẽ nhánh theo `BillingMethod`:
     - `METER_INDEX`: đối chiếu `previousIndex = lastIndex` và `currentIndex` mới (`currentIndex >= previousIndex`); nếu hợp lệ thì cập nhật `lastIndex` và gom vào `updatedMeterServices` để lưu qua `ContractServiceRepository.saveAll()`. Nếu lưu nháp chưa nhập `currentIndex` thì tạm tính `qty = 0`.
     - `FIXED_PER_PERSON`: tự đếm số người cư trú qua `ContractTenantRepository.countByContractIdAndIsResidentTrue()` làm số lượng mặc định.
     - `FIXED_PER_UNIT` / `FIXED_PER_ROOM`: lấy `quantity` từ request hoặc mặc định `1`.
   - Gọi `appendAdjustmentItems(...)` để tính cộng `SURCHARGE` và trừ `DISCOUNT`.
4. **Lưu hóa đơn & gửi thông báo**:
   - Tính `totalAmount = Math.max(0L, rentPrice + servicesAmount + adjustmentTotal)`.
   - Lưu `Invoice` (`DRAFT` hoặc `UNPAID`) qua `InvoiceRepository.save()` và lưu danh sách `InvoiceItem` qua `InvoiceItemRepository.saveAll()`.
   - Nếu phát hành chính thức (`!isDraft`), tìm `ContractTenant` có `isRepresentative == true`; nếu `Tenant` đã có tài khoản `User`, tạo `Notification` và lưu qua `NotificationRepository.save()`. Trả về `InvoiceResponse.fromEntity(savedInvoice)`.

---

## 3. Phân tích quan hệ trong Biểu đồ lớp

- **Association (`--`)**:
  - Giữa Controller ↔ Service (`LandlordInvoiceController -- InvoiceService`), Controller ↔ DTOs.
  - Giữa Service ↔ Repositories, Service ↔ DTOs.
  - Giữa Repository ↔ Entity tương ứng, và DTO ↔ Entity (`InvoiceResponse -- Invoice`, `ContractBrief -- Contract`, `RoomBrief -- Room`, `TenantSummary -- ContractTenant`).
  - Giữa các Entity tham chiếu: `Invoice -- Contract`, `InvoiceItem -- ContractService`, `Contract -- Room` / `User`, `ContractTenant -- Tenant`, `Tenant -- User`, `Room -- User`, `Building -- User`, `Notification -- User`.
- **Composition (`*--`)** *(chỉ dùng giữa DTO ↔ DTO và Entity ↔ Entity)*:
  - DTO: `CreateInvoiceRequest` sở hữu `0..* InvoiceItemRequest` và `0..* InvoiceAdjustmentRequest`; `InvoiceResponse` lồng `ContractBrief`, `RoomBrief`, `TenantSummary`, `0..* InvoiceItemResponse`.
  - Entity: `Invoice` sở hữu `0..* InvoiceItem`; `Contract` sở hữu `0..* ContractService` và `0..* ContractTenant`.
- **Aggregation (`o--`)** *(chỉ dùng giữa Entity ↔ Entity)*:
  - `Building "1" o-- "0..*" Room : rooms`.
