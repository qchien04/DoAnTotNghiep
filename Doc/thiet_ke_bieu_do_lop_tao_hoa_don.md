# Thiết Kế Biểu Đồ Lớp Chi Tiết — Chức Năng Tạo Hóa Đơn (Invoice Creation)

> **Hệ thống**: Roomi — Quản lý nhà trọ & ghép người ở ghép  
> **Phạm vi nghiệp vụ (UC 23 & hỗ trợ bản nháp / ban hành)**: Lập hóa đơn định kỳ hàng tháng theo hợp đồng `ACTIVE` (tính tiền phòng, dịch vụ theo 4 `BillingMethod`, phụ thu/giảm trừ), lưu bản nháp (`DRAFT`), cập nhật/điều chỉnh hóa đơn nháp/chưa thu và ban hành chính thức (`UNPAID`) kèm thông báo cho khách thuê đại diện.  
> **Nguồn kiểm chứng**: Đọc trực tiếp từ mã nguồn thực tế Backend (Spring Boot / Java 21) và Frontend (React 19 / TypeScript).  
> **File PlantUML kèm theo**: [class_diagram_create_invoice.puml](file:///E:/DoAnTotNgiep/Doc/class_diagram_create_invoice.puml)

---

## 1. Các lớp tham gia (Frontend View/Modal & Backend)

### 1.1. Tầng Giao diện Frontend (`frontend/src/features/landlord/pages/bills/` & `landlordService.ts`)

1. **`BillListPage`** (`BillListPage.tsx`, route `/landlord/bills`):
   - Thuộc tính hiển thị & phân trang: `bills`, `viewingBill`, `editingBill`, `selectedBill`, `page`, `size`, `billingMonth`, `invoiceTypeFilter`, `statusFilter`, `createModalOpen`.
   - Hàm xử lý: `handleCreateSubmit(dto)`, `handleOpenEdit(bill)`, `handleUpdateSubmit(id, dto, alsoPublish)`, `handlePublishBill(bill)`.
2. **`BillFilter`** (`components/BillFilter.tsx`):
   - Các ô lọc: `billingMonthSelect` (kỳ cước), `invoiceTypeSelect` (`ALL`/`MONTHLY`/`TERMINATION`), `statusSelect` (trạng thái).
   - Hàm xử lý: `onBillingMonthChange`, `onInvoiceTypeFilterChange`, `onStatusFilterChange`, `handleReset`, `onOpenCreate`.
3. **`BillTable`** (`components/BillTable.tsx`):
   - Thông tin hiển thị trên bảng: `billRows` (phòng, tòa nhà, đại diện, kỳ cước, tổng tiền, còn nợ, hạn nộp, trạng thái), `pagination`, `isLoading`.
   - Hàm xử lý: `renderStatus`, `onPageChange`, `onOpenEdit` (nếu là `DRAFT`, hoặc hóa đơn chưa trả tiền và không phải thanh lý), `onPublish` (nếu là `DRAFT`).
4. **`CreateBillModal`** (`components/CreateBillModal.tsx` — kiêm Tạo hóa đơn mới, Lưu nháp, Sửa nháp & Ban hành):
   - Ô input & thông tin hiển thị:
     - `contractIdSelect`: dropdown tìm và chọn hợp đồng đang `ACTIVE`.
     - `billingPeriodInput`: ô nhập kỳ cước (`MM/YYYY`, mặc định tháng hiện tại).
     - `dueDateInput`: ô chọn hạn nộp tiền (mặc định +10 ngày).
     - `contractSummaryDisplay`: hiển thị phòng, khu trọ, đại diện, SĐT, thời hạn hợp đồng, tiền thuê phòng.
     - `dynamicServicesTable`: bảng dịch vụ hợp đồng (chỉ số cũ `previousIndex`, ô nhập chỉ số mới `currentIndex` hoặc số lượng `quantity`, thành tiền, nút bỏ bớt dịch vụ) + `removedServicesSelect` để khôi phục dịch vụ đã bỏ.
     - `adjustmentsTable`: bảng phụ thu (`SURCHARGE`) & giảm trừ (`DISCOUNT`) gồm loại, nguyên nhân/nội dung, số lượng, đơn vị, đơn giá, thành tiền.
     - `costSummaryDisplay`: tổng kết tiền phòng, tiền dịch vụ, phụ thu, giảm trừ, tổng tiền hóa đơn (`grandTotal`).
   - Hàm xử lý: `handleContractSelectChange`, `buildDefaultDynamicItem`, `handleServiceChange`, `handleRemoveService`, `handleRestoreService`, `handleAddAdjustment`, `handleAdjustmentChange`, `handleRemoveAdjustment`, `buildAdjustmentsPayload`, `validateMeterServicesIfFinalizing`, `handleCreateFinish(isDraft)`, `handleUpdateFinish(alsoPublish)`.
5. **`landlordService`** (`frontend/src/shared/services/landlordService.ts`):
   - Cầu nối REST API: `getInvoices`, `getInvoiceById`, `createInvoice`, `updateInvoice`, `publishInvoice`, `getContracts`, `getContractById`.

### 1.2. Tầng Backend (Spring Boot / Java 21)

1. **Controller**: `LandlordInvoiceController` (`/api/v1/landlord/invoices`, `@PreAuthorize("hasAnyRole('LANDLORD', 'ADMIN')")`), expose `POST ""` / `POST "/meter-reading"` (`createInvoice`), `PUT "/{id}"` (`updateInvoice`), `PUT "/{id}/publish"` (`publishInvoice`), `GET ""` (`getInvoices`), `GET "/{id}"` (`getInvoiceById`).
2. **Service & Helper**:
   - `InvoiceService` & `InvoiceServiceImpl`: xử lý nghiệp vụ lập hóa đơn định kỳ, cập nhật hóa đơn, ban hành bản nháp, gửi thông báo tới đại diện hợp đồng.
   - `InvoiceCalculationHelper`: thành phần dùng chung tính toán khoản mục dịch vụ theo 4 `BillingMethod` (`METER_INDEX`, `FIXED_PER_PERSON`, `FIXED_PER_UNIT`, `FIXED_PER_ROOM`) và cộng/trừ `SURCHARGE`/`DISCOUNT`.
   - Common: `SecurityUtils`, `BaseException`, `ErrorCode`.
3. **DTOs**:
   - Request: `CreateInvoiceRequest` (chứa `InvoiceItemRequest`, `InvoiceAdjustmentRequest`), `InvoiceUpdateRequest`, `InvoiceFilterRequest` (kế thừa `PagingRequest`).
   - Response: `InvoiceResponse` (chứa `ContractBrief`, `RoomBrief`, `TenantSummary`, `InvoiceItemResponse`), `PageResponse<T>`.
4. **Repositories**: `InvoiceRepository`, `InvoiceItemRepository`, `ContractRepository`, `ContractServiceRepository`, `ContractTenantRepository`, `NotificationRepository`.
5. **Entities & Enums**:
   - Entities kế thừa `BaseEntity`: `Invoice`, `Contract`, `ContractTenant`, `Tenant`, `Room`, `Building`, `User`, `Notification`.
   - Entities độc lập: `InvoiceItem`, `ContractService`.
   - Enums: `InvoiceStatus`, `InvoiceType`, `InvoiceItemType`, `AdjustmentType`, `BillingMethod`, `ContractStatus`, `NotificationType`, `TenantLinkStatus`.

---

## 2. Luồng nghiệp vụ Tạo hóa đơn chi tiết

1. **Chọn hợp đồng & nạp bảng dịch vụ trên giao diện**:
   - Chủ trọ bấm *Lập hóa đơn* ở `BillFilter` → `BillListPage` mở `CreateBillModal`.
   - Khi chọn hợp đồng `ACTIVE` trong `contractIdSelect`, modal gọi `landlordService.getContractById(contractId)` lấy chi tiết hợp đồng (tiền thuê, danh sách `ContractService` kèm `lastIndex`, danh sách khách cư trú `isResident`).
   - `buildDefaultDynamicItem()` tự tính số lượng mặc định: `METER_INDEX` đặt `previousIndex = lastIndex` và chờ nhập `currentIndex`; `FIXED_PER_PERSON` lấy theo số người thực tế cư trú (`tenantCount`); `FIXED_PER_ROOM` / `FIXED_PER_UNIT` mặc định `1`.
   - Chủ trọ có thể bỏ bớt dịch vụ không thu hoặc khôi phục lại qua `removedServicesSelect`, đồng thời thêm các khoản `SURCHARGE`/`DISCOUNT`.
   - Có 2 nút hành động: **Lưu bản nháp** (`handleCreateFinish(true)` → `isDraft = true`, cho phép chưa nhập chỉ số mới) hoặc **Lập hóa đơn** (`handleCreateFinish(false)` → `isDraft = false`, bắt buộc nhập đủ chỉ số công tơ).

2. **Xử lý ở Backend (`InvoiceServiceImpl.createInvoice`)**:
   - Lấy `landlordId = SecurityUtils.getCurrentUserId()`.
   - Tải hợp đồng qua `contractRepository.findByIdAndLandlordIdWithDetails(contractId, landlordId)`. Kiểm tra hợp đồng phải đang `ContractStatus.ACTIVE`.
   - Kiểm tra trùng kỳ cước trên toàn chuỗi phiên bản hợp đồng (`existsByContractRootContractIdAndBillingPeriodAndInvoiceTypeAndStatusNot(..., MONTHLY, CANCELLED)`) → nếu đã tồn tại ném `INVOICE_ALREADY_EXISTS`.
   - Kiểm tra `dueDate`: nếu phát hành chính thức (`!isDraft`), bắt buộc có `dueDate` và không ở quá khứ; nếu lưu nháp và chưa chọn `dueDate` thì mặc định `LocalDate.now().plusDays(10)`.
   - Thêm dòng cước đầu tiên `InvoiceItem` loại `ROOM_RENT` với giá thuê `contract.getRentPrice()`.
   - Gọi `invoiceCalculationHelper.appendServiceItems(...)`:
     - Kiểm tra không trùng `contractServiceId` và dịch vụ thuộc đúng hợp đồng.
     - Rẽ nhánh theo `BillingMethod`:
       - `METER_INDEX`: lấy `previousIndex` từ `cs.getLastIndex()`. Nếu có `currentIndex`: kiểm tra `currentIndex >= previousIndex` (sai ném `INVALID_METER_READING`), tính `qty = currentIndex - previousIndex`, và cập nhật `cs.setLastIndex(currentIndex)`. Nếu `currentIndex == null` thì chỉ cho phép khi `isDraft = true`.
       - `FIXED_PER_PERSON`: nếu request không truyền `quantity > 0`, tự đếm số người cư trú qua `contractTenantRepository.countByContractIdAndIsResidentTrue(contractId)`.
       - `FIXED_PER_UNIT`: lấy `quantity` từ request.
       - `FIXED_PER_ROOM` (hoặc mặc định): `qty = 1`.
     - Tính `amount = qty * cs.getAppliedUnitPrice()`, tạo `InvoiceItem(SERVICE)` và lưu cập nhật `lastIndex` xuống `ContractServiceRepository`.
   - Gọi `invoiceCalculationHelper.appendAdjustmentItems(...)`: tạo các `InvoiceItem` loại `SURCHARGE` (cộng) hoặc `DISCOUNT` (trừ).
   - Tính `totalAmount = Math.max(0L, rentPrice + servicesAmount + adjustmentTotal)`.
   - Lưu `Invoice` (`InvoiceType.MONTHLY`, status = `DRAFT` nếu nháp hoặc `UNPAID` nếu phát hành ngay) và lưu toàn bộ `InvoiceItem` qua `invoiceItemRepository.saveAll(items)`.
   - Nếu `!isDraft`: tìm người đại diện (`isRepresentative == true`), nếu đã liên kết tài khoản (`tenant.getUser() != null`) thì tạo `Notification` (`NotificationType.INVOICE`, `relatedEntityType = "INVOICE"`).
   - Map sang `InvoiceResponse.fromEntity(savedInvoice)` trả về Frontend.

3. **Sửa bản nháp & Ban hành (`updateInvoice` / `publishInvoice`)**:
   - Hóa đơn `DRAFT` (hoặc hóa đơn chưa trả tiền không phải thanh lý) có thể mở lại bằng `CreateBillModal` để sửa qua `PUT /api/v1/landlord/invoices/{id}`. Khi `updateInvoice` chạy, helper giữ lại `previousIndex` cũ trong `preservedPrevIndexMap` để tính lại đúng chỉ số mới nếu chủ trọ sửa tăng/giảm công tơ.
   - Bấm *Lưu & Ban hành* hoặc *Ban hành hóa đơn* sẽ gọi `PUT /api/v1/landlord/invoices/{id}/publish`: kiểm tra các dịch vụ `METER_INDEX` đã chốt đủ `currentIndex >= previousIndex`, chuyển status từ `DRAFT` sang `UNPAID` và gửi thông báo cho khách thuê đại diện.

---

## 3. Phân tích các mối quan hệ trong Biểu đồ lớp

- **Generalization / Realization (`<|--`, `<|..`)**: `BaseEntity` là lớp cha của `Invoice`, `Contract`, `ContractTenant`, `Tenant`, `Room`, `Building`, `User`, `Notification`; `PagingRequest` là lớp cha của `InvoiceFilterRequest`; `InvoiceServiceImpl` triển khai interface `InvoiceService`.
- **Composition (`*--`)**: `BillListPage` chứa `BillFilter`, `BillTable`, `CreateBillModal`; `Invoice` sở hữu `0..* InvoiceItem`; `Contract` sở hữu `0..* ContractService` và `0..* ContractTenant`; `CreateInvoiceRequest`/`InvoiceUpdateRequest`/`InvoiceResponse` chứa các danh sách item/summary con.
- **Aggregation (`o--`)**: `LandlordInvoiceController` giữ `InvoiceService`; `InvoiceServiceImpl` giữ các Repository & `InvoiceCalculationHelper`; `InvoiceCalculationHelper` giữ `ContractServiceRepository` & `ContractTenantRepository`; `BaseException` giữ `ErrorCode`.
- **Association (`--`)**: Kết nối giữa View → `landlordService` → `LandlordInvoiceController`, controller/service với DTO, `Invoice` ↔ `Contract`, `InvoiceItem` ↔ `ContractService`, `Notification` ↔ `User`, và các lớp sử dụng Enum.
