# Mô tả Biểu đồ Lớp — Module Quản lý Hóa đơn

Biểu đồ lớp mô tả kiến trúc Backend của Module Quản lý Hóa đơn (bao gồm nghiệp vụ lập, điều chỉnh, phát hành, hủy, thu tiền/hoàn cọc phía Chủ trọ và tra cứu, báo chuyển khoản phía Người thuê) theo cấu trúc 5 tầng: `controller`, `dto`, `service`, `repository` và `entity`.

## 1. Bảng mô tả các lớp

| Tầng | Tên lớp / Interface | Mô tả vai trò |
|---|---|---|
| Controller | `LandlordInvoiceController` | Tiếp nhận các yêu cầu API quản lý hóa đơn từ phía chủ trọ (tra cứu, lấy hợp đồng chờ lập hóa đơn, tạo nháp/chính thức, cập nhật, phát hành, hủy, xác nhận thu tiền và hoàn cọc). |
| Controller | `TenantInvoiceController` | Tiếp nhận các yêu cầu API từ phía người thuê (xem danh sách hóa đơn tiền phòng và xác nhận đã chuyển khoản). |
| DTO | `InvoiceFilterRequest` | Chứa các tham số lọc và phân trang danh sách hóa đơn cho chủ trọ (`buildingId`, `billingPeriod`, `invoiceType`, `status`, `keyword`, `page`, `size`, `sortBy`, `sortDirection`). |
| DTO | `TenantInvoiceFilterRequest` | Chứa các tham số tìm kiếm, lọc theo kỳ cước/trạng thái và phân trang danh sách hóa đơn phía người thuê. |
| DTO | `PendingBillingContractResponse` | Trả về thông tin các hợp đồng đang hiệu lực nhưng chưa lập hóa đơn tháng trong kỳ cước được chọn. |
| DTO | `CreateInvoiceRequest` | Chứa dữ liệu đầu vào để lập hóa đơn tiền phòng hàng tháng hoặc lưu bản nháp (`contractId`, `billingPeriod`, `dueDate`, `isDraft`, `note`, `items`, `adjustments`). |
| DTO | `InvoiceUpdateRequest` | Chứa dữ liệu cập nhật hạn nộp, ghi chú, chỉ số dịch vụ và các khoản phát sinh cho hóa đơn chưa thanh toán. |
| DTO | `InvoiceItemRequest` | Mô tả chỉ số công tơ mới hoặc số lượng sử dụng của từng dịch vụ hợp đồng khi lập/sửa hóa đơn. |
| DTO | `InvoiceAdjustmentRequest` | Mô tả các khoản phụ thu (`SURCHARGE`) hoặc giảm trừ (`DISCOUNT`) phát sinh trong hóa đơn. |
| DTO | `InvoiceCancelRequest` | Chứa lý do hủy hóa đơn lập sai. |
| DTO | `InvoicePaymentRequest` | Chứa số tiền thực thu và ghi chú khi chủ trọ xác nhận thanh toán hóa đơn. |
| DTO | `InvoiceRefundRequest` | Chứa ghi chú hoàn tiền khi chủ trọ xác nhận đã hoàn trả tiền cọc dư. |
| DTO | `ContractTerminateRequest` | Dữ liệu chốt dịch vụ kỳ cuối, phát sinh và cấn trừ tiền cọc do module Hợp đồng truyền sang để lập hóa đơn thanh lý. |
| DTO | `BlockingInvoiceItem` | Chứa thông tin tóm tắt các hóa đơn chưa hoàn tất đang chặn thao tác điều chỉnh/thanh lý hợp đồng. |
| DTO | `InvoiceResponse` | Chứa thông tin chi tiết hóa đơn trả về cho chủ trọ và người thuê (tiền phòng, dịch vụ, đã thu, còn nợ, hoàn cọc, trạng thái, danh sách khoản mục). |
| DTO | `InvoiceItemResponse` | Chứa chi tiết từng dòng tiền phòng, dịch vụ, phụ thu hoặc giảm trừ trong hóa đơn. |
| DTO | `RoomResponse` | Chứa thông tin tóm tắt phòng trọ và tòa nhà gắn với hóa đơn (`RoomResponse.brief`). |
| Service | `InvoiceService` | Xử lý toàn bộ nghiệp vụ vòng đời hóa đơn (tìm kiếm, lọc hợp đồng chờ lập hóa đơn, tính tiền dịch vụ theo công tơ/định mức, cập nhật, phát hành, hủy, thu tiền, hoàn cọc, thông báo thanh toán và hỗ trợ quyết toán thanh lý hợp đồng). |
| Repository | `InvoiceRepository` | Truy vấn, lọc phân trang, kiểm tra trùng kỳ/kỳ mới hơn và lưu trữ dữ liệu bảng hóa đơn (`invoices`). |
| Repository | `InvoiceItemRepository` | Lưu danh sách dòng chi tiết hóa đơn và xóa chi tiết cũ khi cập nhật hóa đơn (`invoice_items`). |
| Repository | `ContractUtilityServiceRepository` | Truy vấn và cập nhật chỉ số công tơ chốt gần nhất (`lastIndex`) của dịch vụ hợp đồng (`contract_services`). |
| Repository | `ContractRepository` | Truy vấn hợp đồng đang hiệu lực để lập hóa đơn mới hoặc lọc hợp đồng chờ lập hóa đơn (`contracts`). |
| Repository | `ContractTenantRepository` | Đếm số người cư trú thực tế trong hợp đồng phục vụ tính phí theo đầu người (`contract_tenants`). |
| Repository | `NotificationRepository` | Tạo và lưu thông báo gửi tới khách thuê hoặc chủ trọ khi phát hành, cập nhật, hủy, hoàn cọc hoặc báo chuyển khoản (`notifications`). |
| Entity | `Invoice` | Thực thể lưu thông tin hóa đơn, kỳ cước, hạn nộp, tổng tiền, số tiền đã thu, tiền cọc cấn trừ, tiền hoàn và trạng thái thanh toán. |
| Entity | `InvoiceItem` | Thực thể chi tiết từng khoản mục trong hóa đơn (tiền phòng, dịch vụ tiện ích kèm chỉ số cũ/mới, phụ thu, giảm trừ). |
| Entity | `Contract` | Thực thể hợp đồng thuê phòng gắn với hóa đơn và lưu thời hạn, giá thuê, tiền cọc. |
| Entity | `ContractUtilityService` | Thực thể lưu dịch vụ tiện ích áp dụng của hợp đồng cùng đơn giá thỏa thuận và chỉ số chốt gần nhất (`lastIndex`). |
| Entity | `ContractTenant` | Thực thể trung gian hợp đồng – khách thuê dùng để xác định người cư trú thực tế và người nhận thông báo hóa đơn. |
| Entity | `Notification` | Thực thể thông báo hệ thống phát sinh khi có biến động trạng thái hóa đơn. |

## 2. Tóm tắt quan hệ trong sơ đồ

- **Quan hệ kết hợp (`Association`)**: Nối giữa `controller` – `service`, `service` – `repository`, `service` – `entity` (chỉ nối khi `service` trực tiếp khởi tạo `Invoice`, `InvoiceItem`, `Notification`), `service` – `dto` (nối với các request/response chính ở chữ ký hàm), cùng kết nối nội tầng giữa `dto` – `dto` và tham chiếu giữa `Invoice` – `Contract`, `InvoiceItem` – `ContractUtilityService` (không nối trực tiếp `repository` – `entity`, `controller` – `dto` hay `dto` – `entity`).
- **Quan hệ thành phần (`Composition`)**: `Invoice` sở hữu danh sách `InvoiceItem`; `Contract` sở hữu danh sách `ContractUtilityService` và `ContractTenant`.
