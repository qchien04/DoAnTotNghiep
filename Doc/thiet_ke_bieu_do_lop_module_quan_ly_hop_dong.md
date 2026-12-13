# Thiết Kế Biểu Đồ Lớp Backend — Module Quản Lý Hợp Đồng (Contract Management)

> **Hệ thống**: Roomi — Quản lý nhà trọ & ghép người ở ghép  
> **Phạm vi**: Toàn bộ **Module Quản lý Hợp đồng** phía Backend (`Spring Boot / Java 21`), bao gồm các nghiệp vụ phía Chủ trọ (`UC 18 - UC 21`: danh sách/chi tiết/lịch sử hợp đồng, tạo hợp đồng mới, điều chỉnh/gia hạn phiên bản, xem trước & thanh lý hợp đồng, thêm/gỡ khách thuê trong hợp đồng) và phía Người thuê (`UC 16`: xem hợp đồng của tôi, xem lịch sử phiên bản, kiểm tra & phản hồi lời mời liên kết phòng). Giao tiếp sang module Hóa đơn được dừng ở giao diện `InvoiceService` và `InvoiceResponse`.  
> **Quy ước biểu diễn**: Gom 1 cấp namespace (`controller`, `dto`, `service`, `repository`, `entity`), bỏ Frontend, Enum, `*ServiceImpl`, `BaseEntity` và lớp helper tĩnh; chỉ ghi tên thuộc tính và kiểu dữ liệu (không gắn giá trị khởi tạo mặc định); các Service giữ đầy đủ thuộc tính dependency (`Repository` / `Service`) thuộc phạm vi module; quan hệ giữa các lớp mặc định dùng **Association (`--`)**, chỉ ở tầng Entity mới dùng **Composition (`*--`)** hoặc **Aggregation (`o--`)**; không ghi bội số (`0..1`, `0..*`), không ghi chữ trên đường nối, tuyệt đối không dùng mũi tên hay nét đứt.  
> **File PlantUML kèm theo**: [class_diagram_contract_module.puml](file:///E:/DoAnTotNgiep/Doc/class_diagram_contract_module.puml)

---

## 1. Thành phần trong Module

### 1.1. Tầng `controller`
1. **`LandlordContractController`** ([LandlordContractController.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/controller/landlord/LandlordContractController.java)):
   - Thuộc tính: `contractService : ContractService`, `tenantService : TenantService`.
   - API quản lý hợp đồng chủ trọ: `getContracts`, `getContractById`, `getContractHistory`, `createContract`, `amendContract`, `getTerminationPreview`, `terminateContract`, `removeTenantFromContract`, `addTenantToContract`.
2. **`TenantContractController`** ([TenantContractController.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/controller/tenant/TenantContractController.java)):
   - Thuộc tính: `contractService : ContractService`.
   - API hợp đồng & liên kết phòng người thuê: `getMyContracts`, `getMyContractHistory`, `getPendingRoomInvitation`, `acceptRoomLink`, `rejectRoomLink`.

### 1.2. Tầng `dto`
- **Nhóm Chủ trọ**: `ContractFilterRequest` (gồm đầy đủ 4 trường phân trang kế thừa từ `PagingRequest`: `page`, `size`, `sortBy`, `sortDirection`), `ContractCreateRequest`, `ContractServiceItemRequest`, `ContractAmendRequest` (+ `AmendServiceItem`), `ContractTerminateRequest` (+ `InvoiceItemRequest`, `InvoiceAdjustmentRequest`), `TerminationPreviewResponse` (+ `BlockingInvoiceItem`), `ContractResponse` (+ `ContractServiceResponse`), `ContractRoomInfo`, `InvoiceResponse` (+ `InvoiceItemResponse`, `ContractBrief`, `RoomBrief`), `TenantSummary`.
- **Nhóm Người thuê**: `TenantContractFilterRequest` (gồm đủ 4 trường phân trang kế thừa từ `PagingRequest`), `TenantContractResponse`, `TenantContractServiceDto`, `TenantRoomInvitationResponse` (+ `RoomLinkInvitationDto`), `TenantRejectRoomLinkRequest`, `UserSummary`.

### 1.3. Tầng `service`
1. **`ContractService`** ([ContractService.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/service/ContractService.java), cài đặt tại [ContractServiceImpl.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/service/impl/ContractServiceImpl.java)): Điều phối toàn bộ vòng đời hợp đồng (tạo mới, tra cứu, điều chỉnh phiên bản, xem trước & thanh lý) và luồng hợp đồng/lời mời liên kết phòng phía người thuê.
2. **`TenantService`** ([TenantService.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/service/TenantService.java), cài đặt tại [TenantServiceImpl.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/service/impl/TenantServiceImpl.java)): Đảm nhiệm hai thao tác gắn/gỡ thành viên hợp đồng (`addTenantToContract`, `removeTenantFromContract`).
3. **`InvoiceService`** ([InvoiceService.java](file:///E:/DoAnTotNgiep/backend/src/main/java/com/doan/core/business/service/InvoiceService.java)): Dịch vụ liên kết sang module Hóa đơn cho xem trước điều kiện thanh lý (`getUnfinishedInvoices`, `hasMonthlyInvoice`), lập hóa đơn thanh lý (`createTerminationInvoice`) và lấy hóa đơn thanh lý kèm hợp đồng (`findTerminationInvoice`).

> **Ghi chú tinh giản**: Biểu đồ chỉ giữ phương thức public của `ContractService`, bỏ hàm private `mapToTenantContractResponse`, bỏ `Room.images`/`RoommatePost.images`/`RoommatePost.addImage` (thuộc nghiệp vụ ảnh ngoài module Hợp đồng) và `User.getFailedLoginAttempts` (thuộc luồng đăng nhập).

### 1.4. Tầng `repository`
- `ContractRepository`, `ContractTenantRepository`, `ContractServiceRepository`, `RoomRepository`, `TenantRepository`, `UtilityServiceRepository`, `UserRepository`, `TenantLinkInvitationRepository`, `RoommatePostRepository`, `NotificationRepository`.

### 1.5. Tầng `entity`
- `Contract`, `ContractTenant`, `ContractService`, `UtilityService`, `Tenant`, `TenantLinkInvitation`, `Room` (`latitude`/`longitude` dùng `Double`, `area` dùng `BigDecimal`), `Building` (`latitude`/`longitude` dùng `Double`), `RoommatePost`, `Notification`, `User`.

---

## 2. Nhóm chức năng chính trong Module

1. **Tra cứu & lịch sử hợp đồng (`getContracts`, `getContractById`, `getContractHistory`, `getMyContracts`, `getMyContractHistory`)**: Phân trang danh sách hợp đồng theo chủ trọ hoặc người thuê, đối chiếu toàn bộ chuỗi phiên bản theo `rootContractId`, và gắn `terminationInvoice` khi hợp đồng ở trạng thái `TERMINATED`.
2. **Tạo hợp đồng mới (`createContract`)**: Kiểm tra phòng `AVAILABLE`, xác thực tập khách thuê cư trú & người đại diện, khởi tạo `Contract` (`ACTIVE`, `version = 1`), tạo `ContractTenant` và snapshot `ContractService`, chuyển phòng sang `OCCUPIED` và gửi `Notification` cho khách thuê đã liên kết.
3. **Điều chỉnh / gia hạn hợp đồng (`amendContract`)**: Chuyển bản hiện tại sang `SUPERSEDED`, tạo bản clone `ACTIVE` mới (`version + 1`, giữ `rootContractId`, gán `parentContractId`), sao chép `ContractTenant`, kế thừa hoặc cập nhật `ContractService` (giữ `lastIndex`), chuyển các `TenantLinkInvitation` đang `PENDING` sang bản mới và thông báo cho khách thuê.
4. **Xem trước & thanh lý hợp đồng (`getTerminationPreview`, `terminateContract`)**: Kiểm tra hóa đơn chưa hoàn tất và hóa đơn tháng hiện tại qua `InvoiceService`; khi thanh lý thì lập hóa đơn thanh lý cấn trừ cọc qua `InvoiceService.createTerminationInvoice`, cập nhật hợp đồng sang `TERMINATED`, trả phòng về `AVAILABLE` (`currentOccupancy = 0`), đóng `RoommatePost` đang `OPEN` và gửi thông báo kết quả thanh lý.
5. **Quản lý thành viên & liên kết phòng (`addTenantToContract`, `removeTenantFromContract`, `getPendingRoomInvitation`, `acceptRoomLink`, `rejectRoomLink`)**: Thêm hoặc gỡ thành viên không phải đại diện khỏi hợp đồng `ACTIVE`; phía người thuê xem và chấp nhận/từ chối `TenantLinkInvitation` để cập nhật `Tenant.linkStatus`.

---

## 3. Phân tích quan hệ trong Biểu đồ lớp

- **Association (`--`)**:
  - `controller.* -- service.*`, `controller.* -- dto.*`
  - `service.* -- service.*`, `service.* -- repository.*`, `service.* -- dto.*`, `service.InvoiceService -- entity.Contract`
  - `repository.* -- entity.*`, `dto.* -- entity.*`, và toàn bộ quan hệ lồng ghép giữa `dto.* -- dto.*`.
  - Tham chiếu giữa các Entity: `Contract -- Room` / `User`, `ContractTenant -- Tenant`, `ContractService -- UtilityService`, `TenantLinkInvitation -- Tenant` / `User` / `Contract`, `RoommatePost -- Room` / `User`, `Room -- User` / `UtilityService`, `UtilityService` / `Tenant` / `Building` / `Notification` ↔ `User`, `User -- User`.
- **Composition (`*--`) & Aggregation (`o--`)** *(chỉ dùng ở tầng Entity)*:
  - `Contract *-- ContractService`, `Contract *-- ContractTenant`
  - `Building o-- Room`
