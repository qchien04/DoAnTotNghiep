# Đặc tả lớp — Module Quản lý Hóa đơn (Invoice Management)

Đặc tả danh sách lớp và từng hàm chính trong sơ đồ lớp class_diagram_invoice_management.puml (nhóm Invoice + InvoiceItem, DTO đầu vào/ra cùng cụm được gộp gọn).

| Lớp / Nhóm lớp | Hàm | Mô tả chức năng |
|---|---|---|
| **LandlordInvoiceController (Controller)** | `getInvoices()` | Lấy danh sách hóa đơn theo bộ lọc phân trang của chủ trọ. |
|  | `getPendingBillingContracts()` | Lấy danh sách hợp đồng hiệu lực chưa lập hóa đơn trong kỳ. |
|  | `getInvoiceById()` | Xem chi tiết một hóa đơn theo ID. |
|  | `createInvoice()` | Lập hóa đơn định kỳ (lưu nháp hoặc phát hành chính thức). |
|  | `updateInvoice()` | Cập nhật thông tin, chỉ số công tơ và phụ thu/giảm trừ hóa đơn. |
|  | `publishInvoice()` | Ban hành hóa đơn từ trạng thái lưu nháp sang chưa thanh toán. |
|  | `cancelInvoice()` | Hủy hóa đơn chưa thu tiền và ghi nhận lý do. |
|  | `confirmPayment()` | Xác nhận thu tiền hóa đơn từ khách thuê. |
|  | `confirmRefund()` | Xác nhận đã hoàn trả tiền cọc dư trên hóa đơn thanh lý. |
| **TenantInvoiceController (Controller)** | `getMyInvoices()` | Lấy danh sách hóa đơn tiền phòng của người thuê. |
|  | `confirmTransferred()` | Ghi nhận người thuê báo đã chuyển khoản thanh toán hóa đơn. |
| **InvoiceService (Service)** | `getInvoices()` | Lọc và phân trang danh sách hóa đơn của chủ trọ. |
|  | `getPendingBillingContracts()` | Xác định các hợp đồng đến kỳ chưa lập hóa đơn tháng. |
|  | `getInvoiceById()` | Truy xuất chi tiết hóa đơn kèm kiểm tra quyền sở hữu. |
|  | `createInvoice()` | Kiểm tra kỳ cước, tính tiền 4 phương thức, lưu hóa đơn và chốt lastIndex. |
|  | `updateInvoice()` | Kiểm tra không sửa lùi kỳ, tính lại tổng tiền và cập nhật dòng khoản mục. |
|  | `cancelInvoice()` | Hủy hóa đơn chưa thu tiền, hoàn trả lastIndex nếu là kỳ mới nhất. |
|  | `confirmPayment()` | Cộng dồn số tiền thực thu và tự chuyển PAID khi thu đủ. |
|  | `confirmRefund()` | Đánh dấu đã hoàn tiền cọc dư và gửi thông báo cho khách thuê. |
|  | `publishInvoice()` | Kiểm tra đủ chỉ số công tơ, chuyển UNPAID và gửi thông báo. |
|  | `getMyInvoices()` | Lọc và phân trang hóa đơn gắn với tài khoản người thuê. |
|  | `confirmTransferred()` | Kiểm tra trạng thái hợp lệ và gửi thông báo đã chuyển khoản tới chủ trọ. |
|  | `createTerminationInvoice()` | Lập hóa đơn thanh lý và tự động cấn trừ tiền cọc. |
|  | `getUnfinishedInvoices()` | Lấy danh sách hóa đơn chưa hoàn tất đang chặn điều chỉnh/thanh lý. |
|  | `hasMonthlyInvoice()` | Kiểm tra chuỗi hợp đồng đã lập hóa đơn định kỳ cho tháng hay chưa. |
| **InvoiceRepository (Repository)** | `findById()` | Tìm hóa đơn theo ID. |
|  | `findByIdAndContractLandlordId()` | Tìm hóa đơn thuộc quyền quản lý của chủ trọ. |
|  | `existsByContractRootContractIdAndBillingPeriodAndInvoiceTypeAndStatusNot()` | Kiểm tra trùng hóa đơn định kỳ chưa hủy trong cùng kỳ. |
|  | `existsLaterMonthlyInvoice()` | Kiểm tra chuỗi hợp đồng đã phát sinh hóa đơn kỳ mới hơn chưa. |
|  | `findByContractRootContractIdAndStatusInOrderByIdDesc()` | Lấy danh sách hóa đơn chưa hoàn tất của chuỗi hợp đồng. |
|  | `findBilledRootContractIds()` | Lấy danh sách chuỗi hợp đồng đã lập cước trong kỳ. |
|  | `filterInvoices()` | Tìm kiếm và lọc phân trang hóa đơn phía chủ trọ. |
|  | `filterTenantInvoices()` | Tìm kiếm và lọc phân trang hóa đơn phía người thuê. |
|  | `save()` | Lưu hoặc cập nhật thực thể hóa đơn. |
| **InvoiceItemRepository (Repository)** | `saveAll()` | Lưu danh sách dòng chi tiết khoản mục của hóa đơn. |
|  | `deleteByInvoiceId()` | Xóa các dòng khoản mục cũ khi cập nhật lại hóa đơn. |
| **ContractUtilityServiceRepository (Repository)** | `findByContractId()` | Lấy danh sách dịch vụ thỏa thuận theo hợp đồng. |
|  | `save()` | Cập nhật chỉ số công tơ gần nhất (lastIndex) của một dịch vụ. |
|  | `saveAll()` | Lưu danh sách dịch vụ thỏa thuận của hợp đồng. |
| **ContractRepository (Repository)** | `findActiveContractsWithDetailsByLandlordId()` | Lấy toàn bộ hợp đồng đang hiệu lực của chủ trọ để lọc lập cước. |
|  | `findByIdAndLandlordIdWithDetails()` | Tìm hợp đồng kèm dịch vụ và khách thuê theo quyền chủ trọ. |
| **ContractTenantRepository (Repository)** | `countByContractIdAndIsResidentTrue()` | Đếm số người đang thực tế cư trú trong hợp đồng. |
| **NotificationRepository (Repository)** | `save()` | Lưu một thông báo đơn gửi tới chủ trọ hoặc khách thuê. |
|  | `saveAll()` | Lưu hàng loạt thông báo gửi tới khách thuê. |
| **DTO (Nhóm Request lọc & đầu vào)** | `toPageable()` | InvoiceFilterRequest và TenantInvoiceFilterRequest cung cấp toPageable() phân trang; CreateInvoiceRequest, InvoiceUpdateRequest, InvoiceItemRequest, InvoiceAdjustmentRequest, InvoiceCancelRequest, InvoicePaymentRequest, InvoiceRefundRequest và ContractTerminateRequest đóng gói dữ liệu đầu vào. |
| **DTO (Nhóm Response đầu ra)** | `fromEntity(), publicView(), brief(), forContract()` | InvoiceResponse (+ InvoiceItemResponse) ánh xạ hóa đơn và dòng cước; RoomResponse trả thông tin phòng; PendingBillingContractResponse và BlockingInvoiceItem phục vụ lập cước và kiểm tra thanh lý. |
| **Entity (Cụm dữ liệu Hóa đơn)** | — | Invoice sở hữu danh sách InvoiceItem (Composition) và gắn với Contract (+ ContractUtilityService, ContractTenant) cùng Notification. |
