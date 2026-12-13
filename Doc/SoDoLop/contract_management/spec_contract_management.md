có Mô tả Biểu đồ Lớp — Module Quản lý Hợp đồng

Biểu đồ lớp mô tả kiến trúc Backend của Module Quản lý Hợp đồng (bao gồm nghiệp vụ phía Chủ trọ và Người thuê) theo cấu trúc 5 tầng: `controller`, `dto`, `service`, `repository` và `entity`.

## 1. Bảng mô tả các lớp

| Tầng | Tên lớp / Interface | Mô tả vai trò |
|---|---|---|
| Controller | `LandlordContractController` | Tiếp nhận các yêu cầu API quản lý hợp đồng từ phía chủ trọ (tra cứu, xem chi tiết/lịch sử, tạo mới, điều chỉnh phiên bản, thanh lý và thêm/gỡ khách thuê). |
| Controller | `TenantContractController` | Tiếp nhận các yêu cầu API từ phía người thuê (xem danh sách hợp đồng, lịch sử phiên bản và phản hồi lời mời liên kết phòng). |
| DTO | `ContractFilterRequest` | Chứa các tham số lọc và phân trang danh sách hợp đồng cho chủ trọ (`buildingId`, `tenantId`, `status`, `keyword`, `page`, `size`, `sortBy`, `sortDirection`). |
| DTO | `ContractCreateRequest` | Chứa dữ liệu đầu vào để tạo hợp đồng thuê phòng mới (phòng, người đại diện, danh sách khách ở, thời hạn, giá thuê, tiền cọc, điều khoản, dịch vụ). |
| DTO | `ContractServiceItemRequest` | Mô tả thông tin từng dịch vụ tiện ích đăng ký ban đầu trong hợp đồng kèm đơn giá thỏa thuận và chỉ số bàn giao. |
| DTO | `ContractAmendRequest` | Chứa dữ liệu điều chỉnh hoặc gia hạn hợp đồng để sinh phiên bản mới (thời hạn mới, giá thuê, điều khoản, lý do điều chỉnh, dịch vụ). |
| DTO | `AmendServiceItem` | Mô tả từng dịch vụ giữ lại hoặc bổ sung mới khi điều chỉnh hợp đồng. |
| DTO | `ContractTerminateRequest` | Chứa dữ liệu chốt dịch vụ kỳ cuối, khoản phát sinh và trạng thái hoàn trả tiền cọc khi thanh lý hợp đồng. |
| DTO | `InvoiceItemRequest` | Mô tả chỉ số đồng hồ mới hoặc số lượng sử dụng của dịch vụ khi lập hóa đơn thanh lý. |
| DTO | `InvoiceAdjustmentRequest` | Mô tả các khoản phụ thu hoặc giảm trừ phát sinh khi thanh lý hợp đồng. |
| DTO | `TerminationPreviewResponse` | Trả về thông tin xem trước điều kiện thanh lý hợp đồng (tiền cọc, hóa đơn chưa hoàn tất, số người cư trú và danh sách dịch vụ). |
| DTO | `BlockingInvoiceItem` | Chứa thông tin tóm tắt của từng hóa đơn chưa hoàn tất đang chặn thao tác thanh lý hợp đồng. |
| DTO | `ContractResponse` | Chứa thông tin chi tiết hợp đồng dùng chung cho cả chủ trọ và người thuê (phòng, chủ trọ, thành viên thuê, dịch vụ, phiên bản). |
| DTO | `ContractServiceResponse` | Chứa thông tin dịch vụ thỏa thuận gắn trong dữ liệu phản hồi hợp đồng và dữ liệu xem trước thanh lý. |
| DTO | `ContractTenantResponse` | Chứa thông tin khách thuê trong hợp đồng kèm vai trò người đại diện và cờ cư trú thực tế. |
| DTO | `TenantContractFilterRequest` | Chứa tham số tìm kiếm, lọc trạng thái và phân trang danh sách hợp đồng phía người thuê. |
| DTO | `TenantRoomInvitationResponse` | Trả về trạng thái có lời mời liên kết phòng đang chờ hay không kèm dữ liệu lời mời chi tiết. |
| DTO | `RoomLinkInvitationDto` | Chứa thông tin chi tiết lời mời liên kết phòng (chủ trọ, phòng, tòa nhà, địa chỉ, vai trò, ngày mời, trạng thái). |
| DTO | `TenantRejectRoomLinkRequest` | Chứa lý do người thuê từ chối lời mời liên kết phòng. |
| DTO | `RoomResponse` | Chứa thông tin phòng trọ dùng chung (bao gồm view rút gọn cho hợp đồng và hóa đơn). |
| DTO | `UtilityServiceResponse` | Chứa thông tin dịch vụ tiện ích gắn kèm trong thông tin phòng. |
| DTO | `TenantResponse` | Chứa thông tin hồ sơ khách thuê gắn trong chi tiết thành viên hợp đồng. |
| DTO | `UserSummary` | Chứa thông tin cơ bản và liên hệ của người dùng/chủ trọ. |
| DTO | `InvoiceResponse` | Chứa thông tin hóa đơn thanh lý trả về sau khi kết thúc hợp đồng. |
| DTO | `InvoiceItemResponse` | Chứa chi tiết từng dòng dịch vụ, phụ thu hoặc giảm trừ trong hóa đơn thanh lý. |
| Service | `ContractService` | Xử lý các nghiệp vụ vòng đời hợp đồng (tìm kiếm, tạo mới, điều chỉnh phiên bản, xem trước/thanh lý hợp đồng và tra cứu hợp đồng phía người thuê). |
| Service | `TenantService` | Xử lý thao tác thêm hoặc gỡ khách thuê thành viên khỏi hợp đồng và xử lý lời mời liên kết phòng của người thuê. |
| Service | `InvoiceService` | Giao diện liên kết sang module Hóa đơn để kiểm tra hóa đơn tồn và lập hóa đơn thanh lý. |
| Repository | `ContractRepository` | Truy vấn, lọc phân trang, lấy lịch sử phiên bản và lưu trữ dữ liệu bảng hợp đồng (`contracts`). |
| Repository | `ContractTenantRepository` | Thao tác và đếm số lượng liên kết giữa hợp đồng và khách thuê (`contract_tenants`). |
| Repository | `ContractUtilityServiceRepository` | Lưu danh sách dịch vụ thỏa thuận của hợp đồng (`contract_services`). |
| Repository | `RoomRepository` | Truy vấn và cập nhật trạng thái, số người đang ở của phòng trọ (`rooms`). |
| Repository | `TenantRepository` | Truy vấn và cập nhật trạng thái liên kết tài khoản của khách thuê (`tenants`). |
| Repository | `UtilityServiceRepository` | Truy vấn danh mục dịch vụ tiện ích của chủ trọ (`services`). |
| Repository | `UserRepository` | Lấy tham chiếu thực thể người dùng chủ trọ (`users`). |
| Repository | `TenantLinkInvitationRepository` | Truy vấn và cập nhật trạng thái lời mời liên kết phòng (`tenant_link_invitations`). |
| Repository | `RoommatePostRepository` | Tìm và đóng các bài đăng tìm bạn ở ghép đang mở khi phòng được trả (`roommate_posts`). |
| Repository | `NotificationRepository` | Tạo và lưu thông báo gửi tới khách thuê khi có thay đổi hợp đồng (`notifications`). |
| Entity | `Contract` | Thực thể lưu thông tin hợp đồng thuê phòng, thời hạn, giá thuê, tiền cọc, chuỗi phiên bản và trạng thái hiệu lực. |
| Entity | `ContractTenant` | Thực thể trung gian lưu mối quan hệ giữa hợp đồng và khách thuê (vai trò đại diện, cư trú thực tế). |
| Entity | `ContractUtilityService` | Thực thể lưu bản sao dịch vụ tiện ích áp dụng riêng cho từng hợp đồng cùng chỉ số chốt gần nhất. |
| Entity | `UtilityService` | Thực thể danh mục dịch vụ tiện ích chuẩn của chủ trọ. |
| Entity | `Tenant` | Thực thể hồ sơ khách thuê và trạng thái liên kết với tài khoản hệ thống. |
| Entity | `TenantLinkInvitation` | Thực thể lời mời liên kết tài khoản khách thuê vào hợp đồng thuê phòng. |
| Entity | `Room` | Thực thể phòng trọ lưu thông tin cơ bản, sức chứa, số người ở hiện tại và trạng thái cho thuê. |
| Entity | `Building` | Thực thể tòa nhà / khu trọ quản lý tập các phòng thuộc sở hữu của chủ trọ. |
| Entity | `RoommatePost` | Thực thể bài đăng tìm người ở ghép gắn với phòng trọ. |
| Entity | `Notification` | Thực thể thông báo hệ thống gửi đến người dùng. |
| Entity | `User` | Thực thể tài khoản người dùng trong hệ thống (chủ trọ, khách thuê, quản trị viên). |

## 2. Tóm tắt quan hệ trong sơ đồ

- **Quan hệ kết hợp (`Association`)**: Nối giữa `controller` – `service`, `service` – `repository`, `service` – `entity`, `service` – `dto`, cùng các kết nối nội tầng giữa `service` – `service`, `dto` – `dto` và tham chiếu chéo giữa các `entity` (không nối trực tiếp `repository` – `entity`, `controller` – `dto` hay `dto` – `entity`).
- **Quan hệ thành phần (`Composition`)**: `Contract` sở hữu danh sách `ContractUtilityService` và `ContractTenant`.
- **Quan hệ tập hợp (`Aggregation`)**: `Building` chứa tập hợp các `Room`.
