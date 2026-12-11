# Thiết Kế Biểu Đồ Lớp Chi Tiết — Module Quản Lý Hợp Đồng Của Chủ Trọ (Landlord Contract Management)

> **Hệ thống**: Roomi — Quản lý nhà trọ & ghép người ở ghép  
> **Phạm vi nghiệp vụ (UC 18 – UC 21)**: Xem & lọc danh sách hợp đồng, Xem chi tiết & lịch sử các phiên bản hợp đồng, Tạo hợp đồng thuê phòng mới, Điều chỉnh giá / gia hạn hợp đồng (tạo phiên bản clone mới), Xem trước & Thanh lý hợp đồng trả phòng (lập hóa đơn quyết toán và đối soát tiền cọc), Gỡ/thêm thành viên trong ngữ cảnh hợp đồng.  
> **Nguồn kiểm chứng**: Đọc trực tiếp từ mã nguồn thực tế Backend (Spring Boot / Java 21) và Frontend (React 19 / TypeScript).  
> **File PlantUML kèm theo**: [class_diagram_landlord_contract_management.puml](file:///E:/DoAnTotNgiep/Doc/class_diagram_landlord_contract_management.puml)

---

## 1. Kiến trúc tổng thể & Các lớp tham gia

### 1.1. Tầng Giao diện Frontend (React Pages, Modals & API Service)

Các thành phần giao diện được biểu diễn đúng bản chất **View / Page / Modal / Component** của màn hình quản lý hợp đồng (không tách thành các lớp interface TypeScript hay hook/hàm nền tảng JS). Thuộc tính của mỗi lớp là **dữ liệu hiển thị** và **các ô input nhập liệu** trên màn hình; phương thức là **các hàm xử lý sự kiện (`handle...`)** và **lời gọi API** qua `landlordService`:

1. **Các lớp View / Page / Modal** (`frontend/src/features/landlord/pages/contracts/`):
   - `ContractListPage` (`ContractListPage.tsx`, route `/landlord/contracts`): Trang chính quản lý danh sách hợp đồng (`contracts`, `selectedContract`), trạng thái phân trang/lọc (`page`, `size`, `statusFilter`, `keyword`), trạng thái đóng/mở 4 modal (`createModalOpen`, `amendModalOpen`, `terminateModalOpen`, `detailModalOpen`), cùng các hàm xử lý `handleOpenDetail`, `handleOpenAmend`, `handleOpenTerminate`, `handleCreateSubmit`, `handleAmendSubmit`, `handleTerminateSubmit`.
   - `ContractFilter` (`components/ContractFilter.tsx`): Thanh lọc gồm ô nhập từ khóa (`keywordInput`), dropdown lọc trạng thái (`statusSelect`: `ALL`, `ACTIVE`, `SUPERSEDED`, `TERMINATED`), nút *Đặt lại* (`handleReset`) và nút *Tạo hợp đồng* (`onOpenCreate`).
   - `ContractTable` (`components/ContractTable.tsx`): Bảng hiển thị danh sách hợp đồng (`contractRows`: phòng, tòa nhà, đại diện, SĐT, thời hạn, tiền thuê, tiền cọc, trạng thái), `pagination`, `isLoading`, hàm `renderStatus` và các callback `onPageChange`, `onOpenDetail`, `onOpenAmend`, `onOpenTerminate` (2 nút điều chỉnh giá và thanh lý chỉ hiện khi `status === 'ACTIVE'`).
   - `CreateContractModal` (`components/CreateContractModal.tsx`): Modal tạo hợp đồng với các ô input: chọn phòng trống (`roomIdSelect`), chọn đại diện (`representativeTenantIdSelect`), chọn danh sách khách ở (`tenantIdsSelect`, hiển thị `maxCapacityDisplay`), ngày bắt đầu/kết thúc (`startDateInput`, `endDateInput` kèm chọn nhanh `+3/+6/+12 tháng` qua `handleQuickDuration` & `calculateEndDate`), ngày thu tiền (`paymentCycleDayInput`), tiền thuê/cọc (`rentPriceInput`, `depositAmountInput`), dịch vụ áp dụng (`serviceIdsSelect`, `servicePricesInput`, `meterReadingsInput`), điều khoản (`termsAndConditionsInput`), và hàm `handleFinish()` gửi API tạo mới.
   - `AmendContractModal` (`components/AmendContractModal.tsx`): Modal điều chỉnh giá hợp đồng, hiển thị tiền cọc/thời hạn/chu kỳ thu/giá cũ, các ô input gồm lý do điều chỉnh (`amendmentReasonInput`), giá thuê mới (`rentPriceInput`), bảng sửa đơn giá dịch vụ (`serviceRowsTable`), điều khoản (`termsAndConditionsInput`), cùng hàm `handleUpdateServiceRow` và `handleFinish()` gửi API clone phiên bản mới.
   - `ContractDetailModal` (`components/ContractDetailModal.tsx`): Modal xem chi tiết, hiển thị tổng quan hợp đồng (`contractOverviewDisplay`), kết quả thanh lý khi đã `TERMINATED` (`terminationSettlementDisplay`), bảng thành viên (`tenantsTable` kèm hàm `handleRemoveTenant(tenantId)` chuyển thành viên không phải đại diện ra khỏi hợp đồng `ACTIVE`), bảng dịch vụ (`servicesTable`), điều khoản (`termsAndConditionsDisplay`) và lịch sử phiên bản (`versionHistoryTimeline`).
   - `TerminateContractModal` (`components/TerminateContractModal.tsx`): Modal thanh lý hợp đồng, hiển thị cảnh báo hóa đơn chưa hoàn tất (`blockingInvoicesAlert`, `monthlyInvoiceNotice`), tóm tắt hợp đồng (`contractSummaryDisplay`), bảng nhập chỉ số/số lượng dịch vụ kỳ thanh lý (`dynamicServicesTable`), bảng nhập phụ thu & giảm trừ (`adjustmentsTable`), ô ghi chú (`noteInput`), tổng kết đối soát tiền cọc (`settlementSummaryDisplay`), checkbox `alreadyRefundedCheckbox` và radio `refundPaymentMethodRadio`, cùng các hàm `handleServiceChange`, `handleRemoveService`, `handleRestoreService`, `handleAddAdjustment`, `handleAdjustmentChange`, `handleRemoveAdjustment`, `handleConfirm()`.

2. **Service gọi API** (`frontend/src/shared/services/landlordService.ts`):
   - `landlordService`: Cầu nối trực tiếp từ các Page/Modal tới Backend REST API (đính kèm Bearer JWT), gồm các hàm `getContracts`, `getContractById`, `getContractHistory`, `createContract`, `amendContract`, `getTerminationPreview`, `terminateContract`, `removeTenantFromContract`, và các hàm lấy dữ liệu chọn cho form tạo hợp đồng (`getRooms`, `getRoomById`, `getTenants`, `getServices`).

---

### 1.2. Tầng Backend (Spring Boot / Java 21)

1. **REST Controller** (`com.doan.core.business.controller.landlord.LandlordContractController`):
   - Đường dẫn gốc `/api/v1/landlord/contracts`, bảo vệ bởi `@PreAuthorize("hasAnyRole('LANDLORD', 'ADMIN')")`.
   - Inject cả `ContractService` (xử lý toàn bộ nghiệp vụ hợp đồng) và `TenantService` (xử lý 2 endpoint `POST/DELETE /{contractId}/tenants/{tenantId}`).

2. **Service Layer**:
   - `ContractService` & `ContractServiceImpl` (`@Service`, `@Transactional`): Inject 10 Repository (`ContractRepository`, `ContractServiceRepository`, `RoomRepository`, `TenantRepository`, `UserRepository`, `UtilityServiceRepository`, `ContractTenantRepository`, `TenantLinkInvitationRepository`, `RoommatePostRepository`, `NotificationRepository`) cùng `InvoiceService`.
   - Giao tiếp sang `InvoiceService` cho 3 tác vụ: `findTerminationInvoice(contractId)` (khi xem chi tiết HĐ `TERMINATED`), `getUnfinishedInvoices(rootContractId)` & `hasMonthlyInvoice(rootContractId, period)` (khi preview thanh lý), và `createTerminationInvoice(contract, request)` (khi thanh lý).

3. **DTOs, Repositories, Entities & Enums**:
   - Request DTOs: `ContractFilterRequest` (kế thừa `PagingRequest`), `ContractCreateRequest`, `ContractServiceItemRequest`, `ContractAmendRequest` (+ `AmendServiceItem`), `ContractTerminateRequest` (dùng `CreateInvoiceRequest.InvoiceItemRequest` & `InvoiceAdjustmentRequest`).
   - Response DTOs: `ContractResponse` (+ `ContractServiceResponse`), `ContractRoomInfo`, `TenantSummary`, `TerminationPreviewResponse` (+ `BlockingInvoiceItem`), `InvoiceResponse` (+ `InvoiceItemResponse`), `ContractBrief`, `RoomBrief`, `PageResponse<T>`.
   - Entities kế thừa `BaseEntity`: `Contract`, `ContractTenant`, `Room`, `Building`, `Tenant`, `UtilityService`, `User`, `Invoice`, `RoommatePost`, `Notification`.
   - Entities độc lập (không kế thừa `BaseEntity`): `ContractService` (`id`, `createdAt`), `TenantLinkInvitation` (`id`, `createdAt`, `respondedAt`).
   - Enums: `ContractStatus` (`ACTIVE`, `SUPERSEDED`, `TERMINATED`), `RoomStatus`, `BillingMethod`, `InvoiceStatus`, `InvoiceType`, `InvoiceItemType`, `AdjustmentType`, `InvitationStatus`, `TenantLinkStatus`, `NotificationType`, `RoommatePostStatus`.

---

## 2. Mô tả chi tiết từng nghiệp vụ & luồng xử lý

### 2.1. Xem danh sách, chi tiết & lịch sử phiên bản hợp đồng (UC 18)
1. `ContractListPage` gọi `useContracts({ page, size, status, keyword })` → `GET /api/v1/landlord/contracts` → `ContractServiceImpl.getContracts(filter)` lọc qua `contractRepository.filterContracts(landlordId, buildingId, status, kw, pageable)` (JOIN FETCH `room`, `building`, `contractTenants`, `tenant`) và map sang `PageResponse<ContractResponse>`.
2. Khi mở `ContractDetailModal`, Frontend gọi song song:
   - `GET /api/v1/landlord/contracts/{id}` → `getContractById()`: ngoài `ContractResponse.fromEntity()`, nếu hợp đồng đang ở trạng thái `TERMINATED`, backend gọi thêm `invoiceService.findTerminationInvoice(contract.getId())` gắn vào `terminationInvoice`.
   - `GET /api/v1/landlord/contracts/{id}/history` → `getContractHistory()`: lấy toàn bộ chuỗi lịch sử cùng `rootContractId` theo thứ tự `version ASC, id ASC` (`contractRepository.findHistoryByRootId`).

### 2.2. Tạo hợp đồng thuê phòng mới (UC 19)
1. **Frontend**: `CreateContractModal` thu thập `roomId`, `representativeTenantId`, `tenantIds`, `startDate`, `endDate`, `rentPrice`, `depositAmount`, `paymentCycleDay`, `termsAndConditions` và danh sách `services` (`serviceId`, `initialIndex`, `appliedUnitPrice`) → gọi `POST /api/v1/landlord/contracts`.
2. **Backend (`ContractServiceImpl.createContract`)**:
   - Kiểm tra `endDate != null && endDate.isAfter(startDate)` (lỗi → `INVALID_CONTRACT_DATES`).
   - Tìm phòng thuộc chủ trọ (`roomRepository.findByIdAndBuildingLandlordId`), kiểm tra `room.getStatus() == RoomStatus.AVAILABLE` (nếu không → `ROOM_NOT_AVAILABLE`).
   - `resolveResidentIds` & `validateAndGetTenants`: tách rõ **người thực tế cư trú (`tenantIds`)** và **người đại diện (`representativeTenantId`)** (đại diện có thể chỉ đứng tên, không ở trong phòng). Kiểm tra `residentIds.size() <= room.getMaxCapacity()` và toàn bộ khách thuê phải thuộc quyền quản lý của chủ trọ (`tenantRepository.findAllByIdsAndLandlordId`).
   - Lưu `Contract` mới với `status = ContractStatus.ACTIVE`, `version = 1`, sau đó cập nhật `rootContractId = savedContract.getId()`.
   - `linkTenantsToContract`: tạo các bản ghi `ContractTenant` đánh dấu chính xác cờ `isRepresentative` và `isResident`.
   - `attachServicesToContract`: truy vấn batch các `UtilityService` của chủ trọ (`findAllByIdInAndLandlordId`), lưu snapshot `ContractService` (`serviceName`, `unit`, `appliedUnitPrice`, `billingMethod`, `lastIndex`).
   - `updateRoomOccupancy`: chuyển `room.status = RoomStatus.OCCUPIED` và `room.currentOccupancy = residentIds.size()`.
   - `notifyTenantsForCreation`: gửi `Notification(CONTRACT)` cho các khách thuê đã `LINKED` tài khoản.

### 2.3. Điều chỉnh / gia hạn hợp đồng — Clone phiên bản mới (UC 20)
1. **Frontend**: `AmendContractModal` gửi `POST /api/v1/landlord/contracts/{id}/amend` với `ContractAmendRequest` (`startDate`, `endDate`, `rentPrice`, `termsAndConditions`, `amendmentReason`, `services`).
2. **Backend (`ContractServiceImpl.amendContract`)**:
   - Tìm hợp đồng theo `findByIdAndLandlordIdWithDetails`, yêu cầu `status == ContractStatus.ACTIVE`.
   - Kiểm tra ngày kết thúc mới sau ngày bắt đầu mới (`newStartDate` mặc định `LocalDate.now()` nếu null).
   - Tính `nextVersion = max(version trong history) + 1`.
   - Chuyển bản hợp đồng hiện tại sang `ContractStatus.SUPERSEDED` (bảo toàn nguyên vẹn lịch sử và hóa đơn cũ).
   - Tạo bản hợp đồng mới (`ACTIVE`) kế thừa `room`, `landlord`, `depositAmount`, `paymentCycleDay`, `rootContractId`, gắn `parentContractId = activeContract.getId()`, `version = nextVersion`, `amendmentReason`.
   - `cloneTenantsForAmendment`: nhân bản toàn bộ `ContractTenant` (giữ nguyên `isRepresentative`, `isResident`) sang bản mới.
   - `cloneServicesForAmendment`: nếu `requestedServices == null` thì giữ nguyên toàn bộ dịch vụ cũ; nếu có danh sách truyền lên thì đối chiếu `contractServiceId`/`serviceId` để giữ hoặc thêm mới dịch vụ, cập nhật `appliedUnitPrice` mới và kế thừa `lastIndex` cũ cho dịch vụ `METER_INDEX`.
   - Chuyển toàn bộ `TenantLinkInvitation` đang `PENDING` của hợp đồng cũ sang trỏ vào hợp đồng mới (`savedClone`).
   - `notifyTenantsForAmendment`: gửi thông báo thay đổi giá/phiên bản mới tới các khách thuê đã `LINKED`.

### 2.4. Xem trước & Thanh lý hợp đồng trả phòng (UC 21)
1. **Xem trước thanh lý (`getTerminationPreview`)**:
   - Frontend mở `TerminateContractModal` → gọi `GET /api/v1/landlord/contracts/{id}/termination-preview`.
   - Backend kiểm tra hợp đồng phải đang `ACTIVE`, gọi `invoiceService.getUnfinishedInvoices(rootContractId)` để lấy các hóa đơn chưa hoàn tất (gồm `DRAFT`, chưa thanh toán hoặc còn nợ) → `canTerminate = blockingItems.isEmpty()`, kiểm tra `hasMonthlyInvoice` của tháng hiện tại, đếm `residentCount` (`countByContractIdAndIsResidentTrue`) và trả danh sách `services` (kèm `lastIndex`).
2. **Thực hiện thanh lý (`terminateContract`)**:
   - Frontend gửi `POST /api/v1/landlord/contracts/{id}/terminate` với `ContractTerminateRequest` (`items`, `adjustments`, `alreadyRefunded`, `refundPaymentMethod`, `note`).
   - Backend kiểm tra hợp đồng đang `ACTIVE`, ủy quyền `invoiceService.createTerminationInvoice(contract, request)` để lập hóa đơn loại `TERMINATION` (chỉ tính dịch vụ + phụ thu/giảm trừ, cấn trừ tiền cọc và tính `refundAmount`).
   - Cập nhật hợp đồng: `depositRefundAmount = refundAmount`, `terminatedAt = Instant.now()`, `status = ContractStatus.TERMINATED`.
   - Trả phòng về trạng thái trống: `room.status = RoomStatus.AVAILABLE`, `room.currentOccupancy = 0`.
   - Tìm các bài đăng tìm bạn ở ghép đang mở gắn với phòng (`roommatePostRepository.findByRoomIdAndStatus(roomId, RoommatePostStatus.OPEN)`) và tự động đóng lại (`RoommatePostStatus.CLOSED`).
   - Gửi `Notification(CONTRACT)` thông báo kết quả thanh lý và đối soát tiền cọc (hoàn trả dư hay cần đóng thêm) tới các khách thuê đã `LINKED`.

---

## 3. Phân tích các mối quan hệ chính trong Biểu đồ lớp

- **Kế thừa (`<|--`)**: `BaseEntity` là lớp cha của `Contract`, `ContractTenant`, `Room`, `Building`, `Tenant`, `UtilityService`, `User`, `Invoice`, `RoommatePost`, `Notification`. Riêng `ContractService` và `TenantLinkInvitation` là entity không kế thừa `BaseEntity`. `ContractFilterRequest` kế thừa `PagingRequest`.
- **Hiện thực hóa (`<|..`)**: `ContractServiceImpl` triển khai interface `ContractService`.
- **Thành phần (`*--`)**:
  - Frontend: `ContractListPage` chứa `ContractFilter`, `ContractTable`, `CreateContractModal`, `AmendContractModal`, `ContractDetailModal`, `TerminateContractModal`.
  - Backend Entity: `Contract "1" *-- "0..*" ContractService` và `Contract "1" *-- "0..*" ContractTenant` (`cascade = ALL, orphanRemoval = true`).
  - Backend DTO: `ContractCreateRequest`, `ContractAmendRequest`, `ContractTerminateRequest`, `ContractResponse`, `TerminationPreviewResponse` chứa các danh sách/object con bằng quan hệ composition.
- **Liên kết (`-->`)**:
  - `Contract` nối `Room (1)`, `User landlord (1)`, và tự liên kết chuỗi phiên bản (`parentContractId`, `rootContractId`).
  - `ContractTenant` làm bảng trung gian nối `Contract (1)` ↔ `Tenant (1)` kèm thuộc tính `isRepresentative`, `isResident`.
  - `ContractService` nối `Contract (1)` và tham chiếu tùy chọn `UtilityService (0..1)` để snapshot tên, đơn vị, đơn giá, phương pháp tính.
  - `Invoice` liên kết `0..* --> 1` với `Contract`; `TenantLinkInvitation` có `0..1` tới `Contract`; `RoommatePost` có `0..1` tới `Room`.
- **Phụ thuộc (`..>`)**: Luồng gọi trực tiếp từ các lớp View/Page/Modal → `landlordService` (HTTP REST + JWT) → `LandlordContractController` → `ContractServiceImpl` (cùng `InvoiceService` / `TenantService`) → Repositories → Entities/DTOs/Enums.

---

## 4. Mã nguồn PlantUML

Đã lưu tại [class_diagram_landlord_contract_management.puml](file:///E:/DoAnTotNgiep/Doc/class_diagram_landlord_contract_management.puml). Có thể preview trực tiếp trong VS Code bằng extension PlantUML (`Alt + D`) hoặc paste lên [plantuml.com](https://www.plantuml.com/plantuml/uml).
