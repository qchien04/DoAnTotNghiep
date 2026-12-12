# Thiết Kế Biểu Đồ Lớp Chi Tiết — Module Quản Lý Hóa Đơn (Chủ Trọ & Người Thuê)

> **Hệ thống**: Roomi — Quản lý nhà trọ & ghép người ở ghép  
> **Phạm vi nghiệp vụ**: Toàn bộ vòng đời quản lý hóa đơn cho **Chủ trọ** (`UC 22 – UC 26` + hoàn cọc thanh lý) và **Người thuê** (`UC 17`): lọc & tìm kiếm hóa đơn, xem chi tiết chiết tính khoản mục, lập/sửa bản nháp (`DRAFT`), ban hành hóa đơn (`UNPAID`), hủy hóa đơn kèm hoàn trả chỉ số công tơ (`CANCELLED`), xác nhận thu tiền một phần/toàn phần (`PARTIALLY_PAID` / `PAID`), xác nhận hoàn trả tiền cọc dư (`PENDING_REFUND` → `REFUND`), và báo đã chuyển khoản từ phía khách thuê.  
> **File PlantUML kèm theo**: [class_diagram_manage_invoices.puml](file:///E:/DoAnTotNgiep/Doc/class_diagram_manage_invoices.puml)

---

## 1. Các lớp tham gia

### 1.1. Tầng Giao diện Frontend (`frontend/src/features/`)

Tuân thủ quy ước thiết kế: chỉ biểu diễn các **Pages, Filters, Tables & Modals** thực tế; không tách TS type, hook hay JS service thành class riêng.

#### Phía Chủ trọ (`frontend/src/features/landlord/pages/bills/`):
1. **`BillListPage`** ([BillListPage.tsx](file:///E:/DoAnTotNgiep/frontend/src/features/landlord/pages/bills/BillListPage.tsx), route `/landlord/bills`):
   - **Trạng thái & phân trang**: `page`, `size`, `billingMonth`, `invoiceTypeFilter`, `statusFilter`, `createModalOpen`, `editingBill`, `detailModalOpen`, `viewingBill`, `paymentModalOpen`, `selectedBill`, `cancelModalOpen`, `cancelReason`.
   - **Hàm xử lý**: `handleCreateSubmit`, `handleOpenEdit`, `handleUpdateSubmit`, `handlePublishBill`, `handleOpenDetail`, `handleOpenPayment`, `handlePaymentSubmit`, `handleOpenCancel`, `handleCancelSubmit`, `handleConfirmRefund`.
2. **`BillFilter`** ([BillFilter.tsx](file:///E:/DoAnTotNgiep/frontend/src/features/landlord/pages/bills/components/BillFilter.tsx)):
   - Bộ lọc `billingMonthSelect`, `invoiceTypeSelect`, `statusSelect`, nút đặt lại `handleReset` và nút `onOpenCreate`.
3. **`BillTable`** ([BillTable.tsx](file:///E:/DoAnTotNgiep/frontend/src/features/landlord/pages/bills/components/BillTable.tsx)):
   - Hiển thị danh sách hóa đơn kèm số tiền còn nợ / tiền cần hoàn / đã hoàn và các nút thao tác theo trạng thái (`onOpenDetail`, `onOpenEdit`, `onPublish`, `onOpenPayment`, `onOpenCancel`, `onConfirmRefund`).
4. **`BillDetailModal`** ([BillDetailModal.tsx](file:///E:/DoAnTotNgiep/frontend/src/features/landlord/pages/bills/components/BillDetailModal.tsx)):
   - Modal dùng chung cho cả Chủ trọ và Người thuê (`isTenantView`): tách `roomRentCost`, `serviceItems`, `adjustmentItems` từ `bill.items`; hỗ trợ các hành động ngữ cảnh như `onOpenEdit`, `onPublish`, `onOpenPayment`, `onConfirmRefund` (Chủ trọ) hoặc `onConfirmTransferred` (Người thuê).
5. **`ConfirmPaymentModal`** ([ConfirmPaymentModal.tsx](file:///E:/DoAnTotNgiep/frontend/src/features/landlord/pages/bills/components/ConfirmPaymentModal.tsx)):
   - Nhập số tiền thực nhận (`paymentAmountInput`), hình thức thanh toán (`paymentMethodRadio`: `BANK_TRANSFER` / `CASH`), ghi chú (`paymentNoteInput`) và xác nhận qua `handleFinish` → `onSubmit`.
6. **`CancelBillModal`** ([CancelBillModal.tsx](file:///E:/DoAnTotNgiep/frontend/src/features/landlord/pages/bills/components/CancelBillModal.tsx)):
   - Nhập `cancelReasonInput` và xác nhận hủy hóa đơn (`onSubmit`).
7. **`CreateBillModal`** ([CreateBillModal.tsx](file:///E:/DoAnTotNgiep/frontend/src/features/landlord/pages/bills/components/CreateBillModal.tsx)):
   - Mở khi tạo mới hóa đơn hoặc chỉnh sửa hóa đơn `DRAFT` / hóa đơn chưa thu tiền (`UNPAID` / `OVERDUE`, không phải `TERMINATION`).

#### Phía Người thuê (`frontend/src/features/tenant/pages/`):
8. **`TenantBillsPage`** ([TenantBillsPage.tsx](file:///E:/DoAnTotNgiep/frontend/src/features/tenant/pages/TenantBillsPage.tsx)):
   - Ô tìm kiếm `searchKeywordInput` (mã HĐ, tháng, phòng), bộ lọc `statusFilterSelect`, sắp xếp `sortBySelect`, bảng `billsTableDisplay`, modal chi tiết `BillDetailModal` cùng các hàm `handleOpenDetail`, `handleConfirmDirect`.

### 1.2. Tầng Backend (Spring Boot / Java 21)

1. **Controllers**:
   - **`LandlordInvoiceController`** ([LandlordInvoiceController.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/controller/landlord/LandlordInvoiceController.java)): `/api/v1/landlord/invoices` — expose `getInvoices`, `getInvoiceById`, `createInvoice`, `updateInvoice`, `publishInvoice`, `cancelInvoice`, `confirmPayment`, `confirmRefund`.
   - **`TenantInvoiceController`** ([TenantInvoiceController.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/controller/tenant/TenantInvoiceController.java)): `/api/v1/tenant/invoices` — expose `getMyInvoices`, `confirmTransferred`.
2. **Service**:
   - **`InvoiceServiceImpl`** ([InvoiceServiceImpl.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/service/impl/InvoiceServiceImpl.java)): Toàn bộ nghiệp vụ quản lý hóa đơn chủ trọ & người thuê (`getInvoices`, `getInvoiceById`, `createInvoice`, `updateInvoice`, `publishInvoice`, `cancelInvoice`, `confirmPayment`, `confirmRefund`, `getMyInvoices`, `confirmTransferred`, cùng các phương thức nội bộ `appendServiceItems`, `appendAdjustmentItems`).
   - Common: `SecurityUtils`, `BaseException`, `ErrorCode`.
3. **DTOs** (`com.doan.core.business.dto`):
   - Filter/Input: `InvoiceFilterRequest` và `TenantInvoiceFilterRequest` (kế thừa `PagingRequest`), `CreateInvoiceRequest`, `InvoiceUpdateRequest`, `InvoiceCancelRequest`, `InvoicePaymentRequest`, `InvoiceRefundRequest`.
   - Output: `InvoiceResponse` (kèm `ContractBrief`, `RoomBrief`, `TenantSummary`, `InvoiceItemResponse`), `PageResponse<T>`.
4. **Repositories**: `InvoiceRepository`, `InvoiceItemRepository`, `ContractServiceRepository`, `ContractRepository`, `ContractTenantRepository`, `NotificationRepository`.
5. **Entities & Enums**:
   - Kế thừa `BaseEntity`: `Invoice`, `Contract`, `ContractTenant`, `Tenant`, `Room`, `Building`, `User`, `Notification`.
   - Độc lập: `InvoiceItem`, `ContractService`.
   - Enums: `InvoiceStatus`, `InvoiceType`, `InvoiceItemType`, `BillingMethod`, `ContractStatus`, `TenantLinkStatus`, `NotificationType`.

---

## 2. Luồng nghiệp vụ quản lý hóa đơn

1. **Tra cứu & lọc danh sách**:
   - **Chủ trọ (`GET /api/v1/landlord/invoices`)**: `InvoiceRepository.filterInvoices(...)` lọc theo `landlordId`, `buildingId`, `billingPeriod`, `invoiceType`, `status`, `keyword` (hỗ trợ tìm tên phòng, tòa nhà, khách thuê, SĐT, mã `INV<id>`) có phân trang `Page<Invoice>`.
   - **Người thuê (`GET /api/v1/tenant/invoices`)**: `InvoiceRepository.filterTenantInvoices(...)` chỉ trả về các hóa đơn khác `DRAFT` thuộc hợp đồng có khách thuê đang ở trạng thái `LINKED` khớp `userId`.
2. **Sửa & Ban hành bản nháp (`updateInvoice` / `publishInvoice`)**:
   - Không cho phép sửa hóa đơn `TERMINATION`, `PAID`, `PENDING_REFUND`, `REFUND`, hoặc `CANCELLED`. Nếu đang `OVERDUE` mà gia hạn `dueDate >= now`, tự động đưa về `UNPAID`.
   - `publishInvoice`: Kiểm tra tất cả dịch vụ `METER_INDEX` đã chốt `currentIndex >= previousIndex`, chuyển từ `DRAFT` → `UNPAID` và lưu `Notification` gửi khách thuê đại diện.
3. **Hủy hóa đơn (`POST /api/v1/landlord/invoices/{id}/cancel`)**:
   - Không cho hủy hóa đơn thanh lý (`TERMINATION`, `PENDING_REFUND`, `REFUND`), hóa đơn đã `PAID` hoặc đã `CANCELLED`; bắt buộc có `cancelReason`.
   - Đổi trạng thái sang `CANCELLED`, lưu lý do, đồng thời duyệt qua các `InvoiceItem` có `BillingMethod.METER_INDEX`: nếu `cs.getLastIndex()` vẫn khớp `item.getCurrentIndex()` thì **hoàn trả `lastIndex` về `item.getPreviousIndex()`** để kỳ sau chốt lại không bị nhảy số.
4. **Xác nhận thu tiền (`POST /api/v1/landlord/invoices/{id}/payment`)**:
   - Chặn thu tiền trên `PAID`, `DRAFT`, `CANCELLED`, `PENDING_REFUND`, `REFUND`.
   - Kiểm tra `0 < paymentAmount <= remaining` (`totalAmount - paidAmount`), cộng dồn `paidAmount`: nếu đủ `totalAmount` thì chuyển `PAID` và ghi `paidAt`, ngược lại chuyển `PARTIALLY_PAID`.
5. **Xác nhận hoàn cọc thanh lý (`POST /api/v1/landlord/invoices/{id}/confirm-refund`)**:
   - Chỉ áp dụng cho hóa đơn `PENDING_REFUND`: chuyển sang `REFUND`, lưu `paymentMethod`, `paymentNote`, `paidAt`, và bắn `Notification` cho toàn bộ khách thuê `LINKED` trong hợp đồng.
6. **Khách thuê báo đã chuyển khoản (`POST /api/v1/tenant/invoices/{id}/confirm-transferred`)**:
   - Xác thực user là thành viên `LINKED` của hợp đồng, hóa đơn không ở trạng thái `PAID`/`DRAFT`/`CANCELLED`/`PENDING_REFUND`/`REFUND`, sau đó tạo `Notification` nhắc chủ trọ kiểm tra tài khoản và gạch nợ.

---

## 3. Quan hệ trong Biểu đồ lớp

- **Generalization (`<|--`)**: `BaseEntity` là lớp cha của `Invoice`, `Contract`, `ContractTenant`, `Tenant`, `Room`, `Building`, `User`, `Notification`; `PagingRequest` là lớp cha của `InvoiceFilterRequest` và `TenantInvoiceFilterRequest`.
- **Composition (`*--`)**: `BillListPage` chứa `BillFilter`, `BillTable`, `CreateBillModal`, `ConfirmPaymentModal`, `CancelBillModal`; `Invoice` sở hữu `0..* InvoiceItem`; `Contract` sở hữu `0..* ContractService` và `0..* ContractTenant`; `InvoiceResponse` lồng `ContractBrief`, `RoomBrief`, `TenantSummary`, `InvoiceItemResponse`.
- **Aggregation (`o--`)**: `BillListPage` và `TenantBillsPage` cùng tái sử dụng `BillDetailModal`; `LandlordInvoiceController` và `TenantInvoiceController` giữ `InvoiceServiceImpl`; `InvoiceServiceImpl` giữ các Repository (`InvoiceRepository`, `InvoiceItemRepository`, `ContractServiceRepository`, `ContractRepository`, `ContractTenantRepository`, `NotificationRepository`); `BaseException` giữ `ErrorCode`.
- **Association (`--`)**: Kết nối nét liền không mũi tên giữa View ↔ Controller, Controller/Service ↔ DTO, `Invoice` ↔ `Contract`, `InvoiceItem` ↔ `ContractService`, `Notification` ↔ `User`, và sử dụng các Enum.
