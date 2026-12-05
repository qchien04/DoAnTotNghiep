# Thiết Kế Biểu Đồ Lớp Chi Tiết — Module Quản Lý Khách Thuê Của Chủ Trọ (Landlord Tenant Management)

> **Hệ thống**: Roomi — Quản lý nhà trọ & ghép người ở ghép  
> **Phạm vi nghiệp vụ (UC 13 – UC 17)**: Xem & lọc danh sách khách thuê, Xem chi tiết & lịch sử hợp đồng, Thêm mới hồ sơ khách thuê, Cập nhật hồ sơ, Xóa hồ sơ, Thêm khách thuê vào hợp đồng / Gỡ khách thuê khỏi hợp đồng, Tìm kiếm tài khoản & Mời / Hủy lời mời liên kết tài khoản.  
> **Nguồn kiểm chứng**: Đọc trực tiếp từ mã nguồn thực tế Backend (Spring Boot / Java 21) và Frontend (React 19 / TypeScript).  
> **File PlantUML kèm theo**: [class_diagram_landlord_tenant_management.puml](file:///E:/DoAnTotNgiep/Doc/class_diagram_landlord_tenant_management.puml)

---

## 1. Kiến trúc tổng thể & Các lớp tham gia

Module được tổ chức theo mô hình **Fullstack nhiều tầng**, tách biệt rõ giữa **Tầng giao diện React/TypeScript (không phải lớp Java)**, **Ranh giới giao tiếp HTTP/REST API**, và **Backend Spring Boot 4 tầng**:

```text
[React View / Modal Components] ──(gọi)──▶ [TanStack Query Hooks] ──(gọi)──▶ [landlordService + apiClient (Axios)]
                                                                                      │
                                                                      HTTP REST (JSON + JWT Bearer)
                                                                                      ▼
[LandlordTenantController / LandlordContractController] ──▶ [TenantService / TenantServiceImpl] ──▶ [Repositories (JPA)] ──▶ [Entities (PostgreSQL)]
```

### 1.1. Tầng Giao diện Frontend (React 19 + TypeScript — View / Component / Hook / Service)

Các thành phần này là **React Functional Components, Custom Hooks, TypeScript Service objects và TypeScript Interfaces**, không phải class Java:

1. **Views & Modal Components** (`frontend/src/features/landlord/pages/tenants/`):
   - `TenantListPage` (`TenantListPage.tsx`, route `/landlord/tenants`): View chính đóng vai trò container điều phối state bộ lọc (`page`, `size`, `keyword`, `buildingId`), state đóng/mở 4 modal và gọi toàn bộ query/mutation hooks.
   - `TenantFilter` (`components/TenantFilter.tsx`): Thành phần thanh tìm kiếm từ khóa, dropdown chọn tòa nhà (`buildings`), nút đặt lại bộ lọc và nút mở modal thêm khách thuê.
   - `TenantTable` (`components/TenantTable.tsx`): Bảng phân trang hiển thị khách thuê, cột phòng đang thuê (có tooltip nếu ở nhiều phòng ACTIVE), trạng thái liên kết (`StatusBadge`), cùng các nút thao tác trên từng dòng (Xem chi tiết, Mời liên kết, Hủy lời mời, Chỉnh sửa, Xóa hồ sơ). *Lưu ý từ code: thao tác thêm vào/gỡ khỏi hợp đồng không hiển thị nút ở bảng mà đặt trong `TenantDetailModal`.*
   - `TenantFormModal` (`components/TenantFormModal.tsx`): Modal form dùng chung cho **Thêm mới** và **Cập nhật** khách thuê (`fullName`, `phone`, `idCardNumber`, `hometown`, `gender`, `dateOfBirth`). Khi mở ở chế độ sửa, gọi thêm `useTenantDetail(id)` để đồng bộ dữ liệu chi tiết mới nhất vào Ant Design `Form`.
   - `TenantDetailModal` (`components/TenantDetailModal.tsx`): Modal hiển thị thông tin cá nhân, email tài khoản liên kết (nếu có), trạng thái liên kết và bảng lịch sử các hợp đồng (`contracts`), kèm nút **+ Thêm vào hợp đồng** và nút **Chuyển khách ra khỏi phòng** (ẩn/chặn nếu `isRepresentative === true` hoặc hợp đồng không còn `ACTIVE`).
   - `AssignContractModal` (`components/AssignContractModal.tsx`): Modal thêm khách thuê vào một hợp đồng `ACTIVE`. Tự gọi `useContracts({ status: 'ACTIVE', size: 100 })`, lọc bỏ các hợp đồng khách đã tham gia, hiển thị thông tin phòng, người đại diện, sức chứa hiện tại và gán vai trò mặc định là `Thành viên`.
   - `TenantInviteModal` (`components/TenantInviteModal.tsx`): Modal mời liên kết tài khoản. Tự điền sẵn SĐT khách thuê vào ô tìm kiếm khi mở, debounce 250ms rồi gọi `useSearchLinkableUsers(debouncedKeyword, open)` để chọn một `LinkableUser` và gửi lời mời.

2. **Custom Hooks (TanStack Query)** (`frontend/src/shared/hooks/landlord/useTenants.ts`, `useBuildings.ts`, `useContracts.ts`, `queryKeys.ts`):
   - `useTenants`, `useTenantDetail`: Query lấy danh sách phân trang và chi tiết một khách thuê.
   - `useCreateTenant`, `useUpdateTenant`, `useDeleteTenant`: Mutation thêm/sửa/xóa hồ sơ khách thuê, tự `invalidateQueries` cache `tenants` (và `rooms` khi thêm/xóa) + hiện toast `message.success/error`.
   - `useAddTenantToContract`, `useRemoveTenantFromContract`: Mutation gán/gỡ khách thuê khỏi hợp đồng, tự invalidate cache `tenants`, `contracts`, `rooms`.
   - `useSearchLinkableUsers`, `useInviteTenantLink`, `useCancelTenantInvitation`: Query tìm tài khoản có thể liên kết và Mutation gửi/hủy lời mời.
   - Hooks phụ trợ từ module khác: `useBuildings` (đổ dropdown lọc tòa nhà ở `TenantFilter`), `useContracts` (đổ dropdown hợp đồng `ACTIVE` ở `AssignContractModal`).
   - `landlordKeys`: Tập trung các query key (`tenants()`, `tenantList()`, `tenantDetail()`, `linkableUsers()`, `contracts()`, `rooms()`, `buildings()`).

3. **Service & HTTP Client** (`frontend/src/shared/services/landlordService.ts`, `api.ts`):
   - `landlordService`: Object cung cấp các hàm bất đồng bộ gọi REST API qua `apiClient`.
   - `apiClient`: Instance Axios cấu hình `baseURL`, `timeout = 30000`, `withCredentials = true`, có interceptor tự gắn header `Authorization: Bearer <token>` và tự động gọi `/api/v1/auth/refresh-token` khi gặp HTTP `401`.

4. **TypeScript Models / Types** (`frontend/src/shared/types/landlord.ts`, `api.ts`):
   - `Tenant`, `TenantContractSummary`, `LinkableUser`, `UserSummary`, `CreateTenantDto`, `UpdateTenantDto`, `TenantFilterParams`, `TenantLinkStatus`, `Building`, `RentalContract`, `PageResponse<T>`, `PagingParams`.

---

### 1.2. Tầng Backend (Spring Boot / Java 21)

1. **REST Controllers** (`com.doan.core.business.controller.landlord`):
   - `LandlordTenantController` (`/api/v1/landlord/tenants`, `@PreAuthorize("hasAnyRole('LANDLORD', 'ADMIN')")`): Tiếp nhận toàn bộ 11 request về khách thuê, validate `@Valid` trên body, và ủy quyền sang `TenantService`.
   - `LandlordContractController` (`/api/v1/landlord/contracts`): Ngoài các API quản lý hợp đồng, controller này cũng inject `TenantService` và expose 2 endpoint theo ngữ cảnh hợp đồng: `POST /{contractId}/tenants/{tenantId}` và `DELETE /{contractId}/tenants/{tenantId}`. Đây chính là endpoint `landlordService.removeTenantFromContract(id, contractId)` gọi khi có `contractId`.

2. **Service Layer** (`com.doan.core.business.service` & `service.impl`):
   - `TenantService` (Interface) & `TenantServiceImpl` (`@Service`, `@Transactional`): Chứa toàn bộ logic nghiệp vụ, kiểm tra quyền sở hữu theo `landlordId` lấy từ `SecurityUtils.getCurrentUserId()`, kiểm tra ràng buộc CCCD, ràng buộc hợp đồng, vai trò đại diện và tạo lời mời/thông báo.

3. **DTOs** (`com.doan.core.business.dto.*` & `com.doan.core.common.data`):
   - Request: `LandlordTenantFilterRequest` (kế thừa `PagingRequest`), `TenantRequest`, `TenantLinkInviteRequest`.
   - Response: `TenantResponse` + inner static class `TenantResponse.TenantContractSummaryResponse`, `LinkableUserResponse`, `UserSummary`, `PageResponse<T>`.

4. **Repositories** (`com.doan.core.business.repository`):
   - `TenantRepository`, `ContractTenantRepository`, `ContractRepository`, `UserRepository`, `TenantLinkInvitationRepository`, `NotificationRepository`.

5. **Domain Entities & Enums** (`com.doan.core.business.entity` & `enums`):
   - Entities kế thừa `BaseEntity`: `Tenant`, `ContractTenant`, `Contract`, `Room`, `Building`, `User`, `Notification`.
   - Entity độc lập (không kế thừa `BaseEntity`): `TenantLinkInvitation`.
   - Enums: `TenantLinkStatus`, `InvitationStatus`, `ContractStatus`, `Gender`, `Role`, `UserStatus`, `NotificationType`, `RoomStatus`.

6. **Common / Infrastructure** (`com.doan.core.common`):
   - `SecurityUtils`, `UserPrincipal`, `BaseException`, `ErrorCode`.

---

## 2. Mô tả chi tiết từng nghiệp vụ & luồng dữ liệu

### 2.1. Xem danh sách, tìm kiếm, lọc và xem chi tiết (UC 13)
1. **Frontend**: `TenantListPage` dùng `useBuildings()` lấy danh sách tòa nhà cho `TenantFilter`, và dùng `useTenants({ page, size, keyword, buildingId })` gọi `landlordService.getTenants(...)` → `GET /api/v1/landlord/tenants`.
2. **Backend**: `LandlordTenantController.getTenants()` nhận `LandlordTenantFilterRequest`, gọi `TenantServiceImpl.searchTenants()`. Service lấy `landlordId` từ JWT (`SecurityUtils.getCurrentUserId()`), chuẩn hóa từ khóa (`getResolvedKeyword()`), tạo `Pageable` (`toPageable()`), gọi `tenantRepository.filterTenants(landlordId, buildingId, roomId, keyword, pageable)` với JPQL `LEFT JOIN` qua `ContractTenant → Contract → Room → Building`. Kết quả được map qua `TenantResponse.fromEntity()` (tự sắp xếp danh sách hợp đồng đưa `ACTIVE` lên đầu, trích `currentContract` và `isRepresentative`) rồi đóng gói trong `PageResponse.from(...)`.
3. **Xem chi tiết / Hợp đồng**: Khi mở `TenantDetailModal` hoặc `TenantFormModal` (chế độ sửa), `useTenantDetail(id)` gọi `GET /api/v1/landlord/tenants/{id}`. Backend còn có `GET /api/v1/landlord/tenants/{id}/contracts` trả về danh sách `TenantContractSummaryResponse`.

### 2.2. Thêm mới khách thuê (UC 14)
1. **Frontend**: Nhấn nút *Thêm khách thuê* trên `TenantFilter` → `TenantListPage.handleOpenCreate()` mở `TenantFormModal` (`editingTenant = null`). Khi submit, form validate các trường bắt buộc (`fullName`, `phone`, `idCardNumber`) và gọi `useCreateTenant().createTenant(dto)` → `POST /api/v1/landlord/tenants`.
2. **Backend**: `TenantServiceImpl.addTenant(request)`:
   - Lấy `landlordId = SecurityUtils.getCurrentUserId()`, tìm `User landlord` qua `userRepository.findById(landlordId)`.
   - Kiểm tra trùng số CCCD trong các hợp đồng đang hiệu lực của cùng chủ trọ bằng `tenantRepository.existsActiveByLandlordIdAndIdCardNumber(landlordId, idCardNumber.trim())`. Nếu trùng → ném `BaseException(ErrorCode.TENANT_ID_CARD_EXISTS)` (`TNT_002`, HTTP 409).
   - Tạo entity `Tenant` gắn `landlord`, các thông tin cá nhân và `linkStatus = TenantLinkStatus.NOT_LINKED`, lưu qua `tenantRepository.save(tenant)` và trả về `TenantResponse`.
   - *Lưu ý thực tế từ code*: `addTenant` chỉ tạo hồ sơ `Tenant` độc lập cho chủ trọ, chưa tự động gán vào phòng hay hợp đồng nào lúc tạo.

### 2.3. Cập nhật thông tin khách thuê (UC 15)
1. **Frontend**: Nhấn nút sửa ở `TenantTable` hoặc nút *Chỉnh sửa* trong `TenantDetailModal` → `TenantListPage.handleOpenEdit(tnt)` mở `TenantFormModal`. Modal vừa fill ngay dữ liệu từ `editingTenant`, vừa gọi `useTenantDetail(id)` để đồng bộ bản ghi mới nhất qua `syncedDetailRef`. Submit gọi `useUpdateTenant().updateTenant({ id, dto })` → `PUT /api/v1/landlord/tenants/{id}`.
2. **Backend**: `TenantServiceImpl.updateTenant(tenantId, request)`:
   - Tìm `Tenant` theo `tenantRepository.findByIdAndLandlordId(tenantId, landlordId)` (không có → `TENANT_NOT_FOUND`).
   - Nếu `idCardNumber` thay đổi (so sánh `equalsIgnoreCase`), gọi `tenantRepository.existsActiveByLandlordIdAndIdCardNumberAndIdNot(landlordId, idCardNumber.trim(), tenantId)`; trùng → ném `TENANT_ID_CARD_EXISTS`.
   - Cập nhật `fullName`, `phone`, `idCardNumber`, `gender` (nếu khác null), `dateOfBirth`, `hometown` và `save()`.

### 2.4. Xóa hồ sơ khách thuê khỏi hệ thống (UC 16)
1. **Frontend**: Nhấn nút xóa trên `TenantTable`, xác nhận `Popconfirm` ("Xóa vĩnh viễn") → `handleDelete(id)` gọi `useDeleteTenant().deleteTenant(id)` → `DELETE /api/v1/landlord/tenants/{id}`.
2. **Backend**: `TenantServiceImpl.deleteTenant(tenantId)`:
   - Xác thực quyền sở hữu bằng `findByIdAndLandlordId`.
   - Kiểm tra `contractTenantRepository.findByTenantId(tenantId)`: nếu danh sách **không rỗng** (khách đã từng hoặc đang nằm trong bất kỳ hợp đồng nào, kể cả đã thanh lý) → chặn bằng `BaseException(ErrorCode.BAD_REQUEST, ...)`.
   - Xóa toàn bộ bản ghi lời mời liên kết của khách thuê qua `invitationRepository.findByTenantId(tenantId)` → `deleteAll(invitations)`.
   - Xóa vĩnh viễn entity qua `tenantRepository.delete(tenant)`.

### 2.5. Thêm khách thuê vào hợp đồng & Xóa khách thuê khỏi hợp đồng (UC 16b)
1. **Thêm vào hợp đồng**:
   - **Frontend**: Trong `TenantDetailModal`, nhấn *+ Thêm vào hợp đồng* → mở `AssignContractModal`. Modal gọi `useContracts({ status: 'ACTIVE', size: 100 })`, lọc bỏ các hợp đồng `ACTIVE` mà khách đã tham gia (`existingActiveContractIds`), hiển thị phòng + giá thuê + người đại diện + số người đang ở/tối đa (`currentOccupancy / maxCapacity`). Xác nhận gọi `useAddTenantToContract().addTenantToContract(tenantId, contractId)` → `POST /api/v1/landlord/tenants/{tenantId}/contracts/{contractId}` (hoặc endpoint tương đương bên `LandlordContractController`: `POST /api/v1/landlord/contracts/{contractId}/tenants/{tenantId}`).
   - **Backend**: `TenantServiceImpl.addTenantToContract(tenantId, contractId)`:
     - Tìm `Tenant` (`findByIdAndLandlordId`) và `Contract` (`contractRepository.findByIdAndLandlordId`).
     - Kiểm tra `contract.getStatus() == ContractStatus.ACTIVE` (nếu không → `CONTRACT_ALREADY_TERMINATED`).
     - Kiểm tra `contractTenantRepository.existsByContractIdAndTenantId(contractId, tenantId)` (nếu đã có → `TENANT_ALREADY_IN_CONTRACT`).
     - Tạo mới `ContractTenant` với `isRepresentative = false`, `isResident = true` và `save()`.
2. **Xóa / chuyển khách thuê ra khỏi hợp đồng**:
   - **Frontend**: Trong bảng hợp đồng của `TenantDetailModal`, chỉ những hợp đồng `ACTIVE` mà khách **không phải đại diện** (`!c.isRepresentative`) mới hiện nút *Chuyển khách ra khỏi phòng này* (`LogOut`). Xác nhận `Popconfirm` gọi `useRemoveTenantFromContract().removeTenantFromContract(tenantId, contractId)`. Vì có `contractId`, `landlordService` gọi `DELETE /api/v1/landlord/contracts/{contractId}/tenants/{tenantId}` (đi qua `LandlordContractController.removeTenantFromContract`); nếu không truyền `contractId`, service gọi `DELETE /api/v1/landlord/tenants/{tenantId}/contract` (đi qua `LandlordTenantController.removeTenantFromContract`).
   - **Backend**: `TenantServiceImpl.removeTenantFromContract(tenantId, contractId)`:
     - Tìm `Tenant` thuộc `landlordId`.
     - Nếu có `contractId`: tìm `ContractTenant` theo `findByContractIdAndTenantId(contractId, tenantId)`. Nếu `contractId == null`: tìm `findActiveByTenantId(tenantId)` — bắt buộc phải có đúng 1 hợp đồng `ACTIVE` (0 hoặc >1 sẽ ném `BAD_REQUEST`).
     - Nếu `Boolean.TRUE.equals(ct.getIsRepresentative())` → ném `BaseException(ErrorCode.TENANT_IS_REPRESENTATIVE)`.
     - Kiểm tra `contract.getStatus() == ContractStatus.ACTIVE`.
     - Gọi `contractTenantRepository.delete(ct)` để gỡ liên kết khỏi hợp đồng nhưng **giữ nguyên hồ sơ `Tenant`**.

### 2.6. Liên kết tài khoản người dùng (UC 17)
1. **Tìm kiếm tài khoản có thể liên kết**:
   - **Frontend**: Trong `TenantInviteModal`, người dùng nhập từ khóa (mặc định điền sẵn `tenant.phone`), debounce 250ms, gọi `useSearchLinkableUsers(debouncedKeyword, open)` → `GET /api/v1/landlord/tenants/linkable-users`.
   - **Backend**: `TenantServiceImpl.searchLinkableUsers(keyword, page, size)` giới hạn `size` trong `[1, 20]`, trả trang rỗng nếu `keyword` trống, hoặc gọi `userRepository.searchLinkableUsers(trimmed, landlordId, pageable)` (lọc `status = ACTIVE`, `enabled = true`, `role IN (ROLE_TENANT, ROLE_USER)`, `id <> landlordId`, khớp `fullName/username/email/phone`) và map sang `LinkableUserResponse`.
2. **Gửi lời mời liên kết**:
   - **Frontend**: Chọn một `LinkableUser`, nhấn *Gửi lời mời* → `useInviteTenantLink().inviteTenantLink({ tenantId, userId })` → `POST /api/v1/landlord/tenants/{id}/invite-link` với body `{ userId }`.
   - **Backend**: `TenantServiceImpl.inviteUserLink(tenantId, request)`:
     - Kiểm tra `tenant.getLinkStatus() != TenantLinkStatus.LINKED` (nếu đã liên kết → `TENANT_ALREADY_LINKED`).
     - Kiểm tra `targetUser` tồn tại, `ACTIVE`, `enabled == true`, và `role` là `ROLE_TENANT` hoặc `ROLE_USER`.
     - Tìm hợp đồng `ACTIVE` đầu tiên của khách thuê (nếu có) qua `contractTenantRepository.findActiveByTenantId(tenantId)` để gắn vào lời mời.
     - Lưu `TenantLinkInvitation` (`status = InvitationStatus.PENDING`, gắn `tenant`, `user = targetUser`, `contract = activeContract`, `invitedBy = landlord`).
     - Cập nhật `tenant.setLinkStatus(TenantLinkStatus.PENDING)` và `tenantRepository.save(tenant)`.
     - Tạo và lưu `Notification` (`notificationType = NotificationType.ROOM_LINK`, `relatedEntityType = "TENANT_INVITATION"`, `relatedEntityId = invitation.getId()`) để thông báo cho người dùng được mời.
3. **Hủy lời mời liên kết**:
   - **Frontend**: Với khách thuê có `linkStatus === 'PENDING'`, `TenantTable` hiển thị nút *Hủy lời mời liên kết* (`UserX`). Nhấn vào gọi `useCancelTenantInvitation().cancelInvitation(tenant.id)` → `DELETE /api/v1/landlord/tenants/{id}/cancel-invitation`.
   - **Backend**: `TenantServiceImpl.cancelInvitation(tenantId)`:
     - Kiểm tra `tenant.getLinkStatus() == TenantLinkStatus.PENDING`.
     - Duyệt các `TenantLinkInvitation` đang `PENDING` của `tenantId`, chuyển `status = InvitationStatus.CANCELLED` và set `respondedAt = Instant.now()`.
     - Đặt lại `tenant.setLinkStatus(TenantLinkStatus.NOT_LINKED)` và `tenant.setUser(null)`.
   - *(Ghi chú vòng đời)*: Phía người thuê sau đó có thể xác nhận/từ chối lời mời qua `TenantContractController` (`/api/v1/tenant/room-links/{id}/accept` hoặc `reject`), làm thay đổi `TenantLinkInvitation.status` sang `ACCEPTED`/`REJECTED` và `Tenant.linkStatus` sang `LINKED`/`REJECTED`.

---

## 3. Phân tích các mối quan hệ chính trong Biểu đồ lớp

1. **Kế thừa (Generalization `<|--`)**:
   - `Tenant`, `ContractTenant`, `Contract`, `Room`, `Building`, `User`, `Notification` đều kế thừa `BaseEntity` (nhận `id`, `createdAt`, `updatedAt`). Riêng `TenantLinkInvitation` **không** kế thừa `BaseEntity` mà tự khai báo `id`, `createdAt`, `respondedAt`.
   - `LandlordTenantFilterRequest` kế thừa `PagingRequest` và override `toPageable()`, `getResolvedKeyword()`.
2. **Hiện thực hóa (Realization `<|..`)**:
   - `TenantServiceImpl` triển khai toàn bộ interface `TenantService`.
   - `LandlordTenantController` và `LandlordContractController` triển khai/expose các endpoint thuộc ranh giới `LandlordTenantApiEndpoints`.
3. **Kết hợp mạnh / Thành phần (Composition `*--`)**:
   - **Frontend**: `TenantListPage` quản lý vòng đời và render 6 component con (`TenantFilter`, `TenantTable`, `TenantFormModal`, `TenantDetailModal`, `AssignContractModal`, `TenantInviteModal`).
   - **Backend Entity**: `Tenant "1" *-- "0..*" ContractTenant` (`cascade = ALL, orphanRemoval = true`); `Contract "1" *-- "0..*" ContractTenant`; `Building "1" *-- "0..*" Room`.
   - **Backend DTO**: `TenantResponse` sở hữu lồng nhau `0..1` `UserSummary`, `0..1` `currentContract` và `0..*` `contracts` (`TenantContractSummaryResponse`).
4. **Liên kết có hướng & Bản số (Association `-->`)**:
   - `Tenant "0..*" --> "1" User : landlord` (mỗi hồ sơ khách thuê thuộc quyền quản lý của một chủ trọ).
   - `Tenant "0..*" --> "0..1" User : user` (tài khoản hệ thống được liên kết, có thể null khi chưa liên kết).
   - `ContractTenant` làm thực thể trung gian (Association Class tách thành bảng `contract_tenants` với cặp unique `(contract_id, tenant_id)`), nối `Contract (1)` ↔ `ContractTenant (0..*)` ↔ `Tenant (1)` để lưu thêm thuộc tính `isRepresentative` và `isResident`.
   - `TenantLinkInvitation` liên kết tới `Tenant (1)`, `User user (1)`, `User invitedBy (1)` và `Contract (0..1)`.
   - `Notification` liên kết `0..* --> 1` tới `User` (người nhận thông báo).
5. **Phụ thuộc (Dependency `..>`)**:
   - `TenantListPage` và các modal phụ thuộc vào custom hooks (`useTenants.ts`, `useBuildings.ts`, `useContracts.ts`), hooks phụ thuộc `LandlordKeys` và `landlordService`, `landlordService` gọi `apiClient` vượt ranh giới HTTP/REST API tới `LandlordTenantController` và `LandlordContractController`.
   - `TenantServiceImpl` phụ thuộc `SecurityUtils` (lấy `landlordId`), `BaseException` + `ErrorCode` (ném lỗi nghiệp vụ), và dùng `TenantResponse.fromEntity` / `LinkableUserResponse.fromEntity` / `PageResponse.from` để chuyển đổi dữ liệu trả về.

---

## 4. Mã nguồn PlantUML đầy đủ

Toàn bộ mã nguồn PlantUML đã được lưu tại [class_diagram_landlord_tenant_management.puml](file:///E:/DoAnTotNgiep/Doc/class_diagram_landlord_tenant_management.puml) (có thể preview trực tiếp bằng extension PlantUML trên VS Code bằng `Alt + D` hoặc dán vào [plantuml.com](https://www.plantuml.com/plantuml/uml)).
