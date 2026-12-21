# Đặc tả lớp — Module Quản lý Hợp đồng (Contract Management)

Đặc tả danh sách lớp và từng hàm chính trong sơ đồ lớp class_diagram_contract_management.puml (các thực thể và DTO con cùng cụm được gộp chung gọn theo tầng).

| Lớp / Nhóm lớp | Hàm | Mô tả chức năng |
|---|---|---|
| **LandlordContractController (Controller)** | `getContracts()` | Lấy danh sách hợp đồng theo bộ lọc phân trang của chủ trọ. |
|  | `getContractById()` | Xem thông tin chi tiết một hợp đồng theo ID. |
|  | `getContractHistory()` | Xem lịch sử các phiên bản của hợp đồng. |
|  | `createContract()` | Tiếp nhận yêu cầu tạo hợp đồng thuê phòng mới. |
|  | `amendContract()` | Tiếp nhận yêu cầu điều chỉnh và tạo phiên bản hợp đồng mới. |
|  | `getTerminationPreview()` | Xem trước tiền cọc, hóa đơn tồn và dịch vụ trước khi thanh lý. |
|  | `terminateContract()` | Xác nhận thanh lý hợp đồng, quyết toán cọc và trả phòng. |
|  | `removeTenantFromContract()` | Gỡ khách thuê thành viên ra khỏi hợp đồng hiệu lực. |
|  | `addTenantToContract()` | Bổ sung khách thuê thành viên vào hợp đồng hiệu lực. |
| **TenantContractController (Controller)** | `getMyContracts()` | Lấy danh sách hợp đồng mà người thuê đang tham gia. |
|  | `getMyContractHistory()` | Xem lịch sử các phiên bản hợp đồng của người thuê. |
| **ContractService (Service)** | `getContracts()` | Lọc và phân trang danh sách hợp đồng của chủ trọ. |
|  | `getContractById()` | Truy xuất chi tiết hợp đồng theo quyền sở hữu chủ trọ. |
|  | `getContractHistory()` | Lấy chuỗi lịch sử phiên bản hợp đồng theo rootContractId. |
|  | `createContract()` | Kiểm tra phòng trống, tạo hợp đồng v1, gắn khách/dịch vụ và đổi trạng thái phòng. |
|  | `amendContract()` | Kiểm tra không còn hóa đơn tồn, đóng băng bản cũ (REPLACED) và clone bản mới. |
|  | `getTerminationPreview()` | Kiểm tra hóa đơn tồn đọng và tổng hợp thông số thanh lý. |
|  | `terminateContract()` | Chốt công tơ cuối, gọi lập hóa đơn thanh lý, trả phòng và đóng bài ở ghép. |
|  | `getMyContracts()` | Lọc và phân trang hợp đồng gắn với tài khoản người thuê. |
|  | `getMyContractHistory()` | Kiểm tra quyền tham gia và trả về chuỗi phiên bản hợp đồng của người thuê. |
| **TenantService (Service)** | `removeTenantFromContract()` | Gỡ liên kết khách thuê (không phải đại diện) khỏi hợp đồng. |
|  | `addTenantToContract()` | Thêm hồ sơ khách thuê vào hợp đồng đang hiệu lực. |
| **InvoiceService (Service)** | `createTerminationInvoice()` | Lập hóa đơn thanh lý và tự động cấn trừ tiền cọc. |
|  | `getUnfinishedInvoices()` | Lấy danh sách hóa đơn chưa hoàn tất đang chặn điều chỉnh/thanh lý. |
|  | `hasMonthlyInvoice()` | Kiểm tra chuỗi hợp đồng đã lập hóa đơn định kỳ cho tháng hay chưa. |
| **ContractRepository (Repository)** | `findByIdAndLandlordId()` | Tìm hợp đồng theo ID và chủ trọ. |
|  | `findByIdAndLandlordIdWithDetails()` | Tìm hợp đồng kèm dịch vụ và khách thuê theo quyền chủ trọ. |
|  | `findByIdWithDetails()` | Tìm hợp đồng kèm toàn bộ thông tin liên kết. |
|  | `findHistoryByRootId()` | Lấy tất cả phiên bản hợp đồng theo rootContractId. |
|  | `existsByRoomIdAndStatus()` | Kiểm tra phòng có hợp đồng ở trạng thái chỉ định hay không. |
|  | `filterContracts()` | Tìm kiếm và lọc phân trang hợp đồng phía chủ trọ. |
|  | `filterTenantContracts()` | Tìm kiếm và lọc phân trang hợp đồng phía người thuê. |
|  | `save()` | Lưu hoặc cập nhật bản ghi hợp đồng. |
| **ContractTenantRepository (Repository)** | `saveAll()` | Lưu danh sách thành viên gắn với hợp đồng. |
|  | `countByContractIdAndIsResidentTrue()` | Đếm số người đang thực tế cư trú trong hợp đồng. |
| **ContractUtilityServiceRepository (Repository)** | `saveAll()` | Lưu danh sách dịch vụ thỏa thuận của hợp đồng. |
| **RoomRepository (Repository)** | `findByIdAndBuildingLandlordId()` | Tìm phòng trọ thuộc quyền quản lý của chủ trọ. |
|  | `save()` | Cập nhật trạng thái và số người ở của phòng trọ. |
| **TenantRepository (Repository)** | `findAllByIdsAndLandlordId()` | Lấy danh sách hồ sơ khách thuê hợp lệ theo ID. |
| **UtilityServiceRepository (Repository)** | `findAllByIdInAndLandlordId()` | Lấy danh sách dịch vụ tiện ích hợp lệ của chủ trọ. |
| **UserRepository (Repository)** | `getReferenceById()` | Lấy tham chiếu thực thể người dùng theo ID. |
| **RoommatePostRepository (Repository)** | `findByRoomIdAndStatus()` | Tìm các bài đăng ở ghép đang mở gắn với phòng. |
|  | `saveAll()` | Lưu hàng loạt bài ở ghép khi tự động đóng lúc trả phòng. |
| **NotificationRepository (Repository)** | `saveAll()` | Lưu hàng loạt thông báo gửi tới khách thuê. |
| **DTO (Nhóm Request lọc & đầu vào)** | `toPageable()` | ContractFilterRequest, TenantContractFilterRequest cung cấp toPageable() phân trang; cụm ContractCreateRequest (+ ContractServiceItemRequest), ContractAmendRequest, ContractTerminateRequest (+ InvoiceItemRequest, InvoiceAdjustmentRequest) nhận dữ liệu tạo/sửa/thanh lý. |
| **DTO (Nhóm Response đầu ra)** | `fromEntity(), publicView(), brief(), forContract()` | Ánh xạ từ Entity sang ContractResponse (+ Service, Tenant), TerminationPreviewResponse (+ BlockingInvoiceItem), InvoiceResponse (+ InvoiceItemResponse), RoomResponse, UtilityServiceResponse, TenantResponse và UserSummary. |
| **Entity (Cụm dữ liệu Hợp đồng)** | — | Contract sở hữu ContractTenant và ContractUtilityService; liên kết tới Room (+ Building, UtilityService), Tenant, RoommatePost, Notification và User (getFailedLoginAttempts, getHasBadWarning, getWarningCount). |
