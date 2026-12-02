# Contract Clone Versioning & Public Amendment History Implementation Plan

> **For agentic workers:** Thực hiện tuần tự theo từng Task. Mỗi bước hoàn thành cần đánh dấu `[x]` và kiểm tra build (`mvn test-compile` + `npm run build`).

**Goal:** Triển khai cơ chế **Điều chỉnh / Gia hạn hợp đồng đang thuê bằng Clone phiên bản (Contract Versioning)**: chủ trọ tạo điều chỉnh $\to$ **áp dụng ngay lập tức** (bản cũ chuyển `SUPERSEDED`, bản mới thành `ACTIVE`), **tự động gửi thông báo** tới khách thuê, và lưu trữ **lịch sử phiên bản công khai minh bạch** qua từng lần thay đổi.

**Architecture:**
- **Mô hình chuỗi phiên bản phẳng (`root_contract_id` + `parent_contract_id` + `version`)**:
  - Hợp đồng ban đầu: `version = 1`, `root_contract_id = id`, `parent_contract_id = null`, `status = ACTIVE`.
  - Khi chủ trọ bấm **"Điều chỉnh / Gia hạn"** trên hợp đồng `ACTIVE` (đổi giá thuê, thời hạn, tiền cọc, ngày thu, điều khoản, thêm/bớt/đổi đơn giá dịch vụ):
    1. Chuyển hợp đồng hiện tại sang trạng thái **`SUPERSEDED` (Đã thay thế)** — toàn bộ hóa đơn, khiếu nại trước đó vẫn gắn nguyên vẹn với bản cũ.
    2. **Clone** thành một bản `Contract` mới (`version = maxVersion + 1`, `root_contract_id = rootId`, `parent_contract_id = oldContract.id`, `status = ACTIVE`, kèm `amendment_reason`).
    3. **Clone toàn bộ `ContractTenant`** (Đại diện + thành viên) từ bản cũ sang bản mới.
    4. **Clone / cập nhật `ContractService`**: Các dịch vụ giữ lại tự động kế thừa `lastIndex` công tơ mới nhất từ bản cũ để kỳ hóa đơn sau không bị lệch chỉ số; cho phép sửa `appliedUnitPrice`, thêm dịch vụ mới hoặc bỏ dịch vụ cũ.
    5. **Tự động gửi `Notification` (`NotificationType.CONTRACT`)** tới tất cả khách thuê đã liên kết tài khoản (`LINKED`) trong phòng để thông báo về phiên bản hợp đồng mới và lý do điều chỉnh.
  - Truy vấn lịch sử công khai khi đổi $n$ lần: `WHERE root_contract_id = :rootId OR id = :rootId ORDER BY COALESCE(version, 1) ASC, id ASC`.

**Tech Stack:** Spring Boot 3.4, Java 21 LTS, PostgreSQL / JPA, React 19, TypeScript, Tailwind CSS v4 (Semantic Tokens), Ant Design, TanStack React Query v5.

## Global Constraints
- Tuân thủ Quy tắc 0 trong `AGENTS.md`: Không code thừa, loại bỏ hoàn toàn `ContractUpdateRequest` / `updateContract` sửa đè trực tiếp, không adapter chắp vá.
- Đồng bộ 100% enum `ContractStatus`: `ACTIVE`, `SUPERSEDED`, `TERMINATED` giữa BE, DB và FE (`StatusBadge`, `enumUtils`, Types, Filter).
- Toàn bộ API dùng `ResponseEntity<T>` / `ResponseEntity<Void>` (không bọc `ResponseData`), service tự lấy user qua `SecurityUtils.getCurrentUserId()`.
- Frontend tuân thủ 100% Semantic Theme Tokens (`bg-stay-card-bg`, `bg-stay-bg-app`, `text-stay-text`, `border-stay-border`, `bg-stay-primary`...), tách riêng hooks Query và Mutation có `onError`.

## Review Focus (Các điểm cần Human duyệt)
1. **Enum `ContractStatus`**: Chỉ dùng 3 trạng thái gọn gàng: `ACTIVE`, `SUPERSEDED`, `TERMINATED` (không có luồng duyệt/từ chối từ phía khách thuê).
2. **Áp dụng ngay & Thông báo**: Khi chủ trọ lưu điều chỉnh $\to$ bản mới kích hoạt `ACTIVE` ngay, bản cũ chuyển `SUPERSEDED`, hệ thống gửi `Notification` kèm chi tiết thay đổi (giá thuê cũ $\to$ mới, thời hạn, lý do) cho các khách thuê đã liên kết tài khoản (`LINKED`).
3. **Kế thừa chỉ số công tơ (`lastIndex`)**: Các dịch vụ `METER_INDEX` giữ lại từ hợp đồng cũ mặc định kế thừa nguyên vẹn `lastIndex` hiện tại sang bản mới để hóa đơn kỳ tiếp theo tính tiếp chính xác.
4. **Dọn sạch working tree BE đang làm dở ở nháp trước**: Gỡ bỏ `PENDING_APPROVAL`, `REJECTED`, `rejectionReason`, `respondedAt`, `respondedBy`, `cancelAmendment`, `approveAmendment`, `rejectAmendment`, `ContractRejectAmendmentRequest` và guard thừa ở `LandlordTenantServiceImpl` để code sạch tuyệt đối theo phương án này.

---

### Task 1: Database Schema, Entity & Enum
**Files:**
- Modify: `backend/src/main/java/com/doan/core/business/enums/ContractStatus.java`
- Modify: `backend/src/main/java/com/doan/core/business/entity/Contract.java`
- Modify: `backend/src/main/resources/schema.sql`
- Create/Update: `backend/src/main/resources/db/migration/V6__add_contract_versioning.sql`
- Modify: `backend/src/main/java/com/doan/core/business/repository/ContractRepository.java`

- [ ] **Step 1:** `ContractStatus` gồm `ACTIVE`, `SUPERSEDED`, `TERMINATED`.
- [ ] **Step 2:** `Contract.java` thêm 4 cột: `rootContractId`, `parentContractId`, `version` (`columnDefinition = "INTEGER DEFAULT 1"`), `amendmentReason`.
- [ ] **Step 3:** Đồng bộ `schema.sql` và `V6__add_contract_versioning.sql` (kèm backfill `root_contract_id = id, version = 1` cho các bản ghi cũ).
- [ ] **Step 4:** `ContractRepository` bổ sung `findHistoryByRootId(Long rootId)` và `findByIdWithDetails(Long id)`.

---

### Task 2: Backend DTOs, Services & Controllers (Landlord + Tenant)
**Files:**
- Create/Update: `backend/src/main/java/com/doan/core/business/dto/landlord/contract/ContractAmendRequest.java`
- Delete: `backend/src/main/java/com/doan/core/business/dto/landlord/contract/ContractUpdateRequest.java`
- Delete: `backend/src/main/java/com/doan/core/business/dto/tenant/ContractRejectAmendmentRequest.java` (dọn từ bản nháp trước)
- Modify: `backend/src/main/java/com/doan/core/business/dto/landlord/contract/ContractResponse.java`
- Modify: `backend/src/main/java/com/doan/core/business/dto/tenant/TenantContractResponse.java`
- Modify: `backend/src/main/java/com/doan/core/business/service/LandlordContractService.java`
- Modify: `backend/src/main/java/com/doan/core/business/service/impl/LandlordContractServiceImpl.java`
- Modify: `backend/src/main/java/com/doan/core/business/controller/landlord/LandlordContractController.java`
- Modify: `backend/src/main/java/com/doan/core/business/service/TenantContractService.java`
- Modify: `backend/src/main/java/com/doan/core/business/service/impl/TenantContractServiceImpl.java`
- Modify: `backend/src/main/java/com/doan/core/business/controller/tenant/TenantContractController.java`
- Restore/Clean: `backend/src/main/java/com/doan/core/business/service/impl/LandlordTenantServiceImpl.java` (gỡ bỏ guard `PENDING_APPROVAL` từ bản nháp trước)

**Endpoints:**
- Landlord:
  - `POST /api/v1/landlord/contracts/{id}/amend` -> Clone tạo bản mới `ACTIVE`, chuyển bản cũ sang `SUPERSEDED`, gửi thông báo tới khách thuê
  - `GET /api/v1/landlord/contracts/{id}/history` -> Lấy timeline toàn bộ phiên bản của hợp đồng
- Tenant:
  - `GET /api/v1/tenant/contracts/{id}/history` -> Lấy timeline toàn bộ phiên bản để người thuê xem lịch sử công khai

- [ ] **Step 1:** Hoàn thiện `ContractAmendRequest` (cho phép sửa `startDate`, `endDate`, `rentPrice`, `depositAmount`, `paymentCycleDay`, `termsAndConditions`, bắt buộc `amendmentReason`, và `services`).
- [ ] **Step 2:** Cập nhật `ContractResponse` và `TenantContractResponse` thêm `rootContractId`, `parentContractId`, `version`, `amendmentReason`, `createdAt`.
- [ ] **Step 3:** Triển khai `amendContract` (áp dụng ngay + clone tenants + clone/update services + notify linked tenants) và `getContractHistory` trong `LandlordContractServiceImpl`; cập nhật `createContract` gán `rootContractId = id, version = 1` và `terminateContract` chỉ cho thanh lý bản `ACTIVE`.
- [ ] **Step 4:** Triển khai `getMyContractHistory` trong `TenantContractServiceImpl` (dùng chung helper `mapToTenantContractResponse`).
- [ ] **Step 5:** Dọn sạch code nháp `PENDING_APPROVAL` / `REJECTED` và chạy `mvn test-compile -DskipTests` xác nhận 0 lỗi.

---

### Task 3: Frontend Types, Services, Hooks & Status Mapping
**Files:**
- Modify: `frontend/src/shared/types/landlord.ts`
- Modify: `frontend/src/shared/types/tenant.ts`
- Modify: `frontend/src/shared/utils/enumUtils.ts`
- Modify: `frontend/src/shared/components/ui/StatusBadge.tsx`
- Modify: `frontend/src/shared/services/landlordService.ts`
- Modify: `frontend/src/shared/services/tenantService.ts`
- Modify: `frontend/src/shared/hooks/landlord/useContracts.ts`
- Modify: `frontend/src/shared/hooks/tenant/useTenantContracts.ts`

- [ ] **Step 1:** Đồng bộ `ContractStatus` (`ACTIVE | SUPERSEDED | TERMINATED`), `RentalContract`, `TenantContractResponse`, thay `UpdateContractDto` bằng `AmendContractDto` & `AmendContractServiceItem`.
- [ ] **Step 2:** Cập nhật `getContractStatusLabel` và `StatusBadge` thêm `SUPERSEDED` (`Đã thay thế`).
- [ ] **Step 3:** Cập nhật `landlordService` (`amendContract`, `getContractHistory`) và `tenantService` (`getMyContractHistory`).
- [ ] **Step 4:** Cập nhật `useContracts.ts` (`useContractHistory`, `useAmendContract`, bỏ `useUpdateContract`) và `useTenantContracts.ts` (`useTenantContractHistory`).

---

### Task 4: Frontend Landlord UI — Form Điều chỉnh/Gia hạn & Timeline Lịch sử công khai
**Files:**
- Create: `frontend/src/features/landlord/pages/contracts/components/AmendContractModal.tsx`
- Modify: `frontend/src/features/landlord/pages/contracts/components/ContractFilter.tsx`
- Modify: `frontend/src/features/landlord/pages/contracts/components/ContractTable.tsx`
- Modify: `frontend/src/features/landlord/pages/contracts/components/ContractDetailModal.tsx`
- Modify: `frontend/src/features/landlord/pages/contracts/ContractListPage.tsx`

- [ ] **Step 1:** Tạo `AmendContractModal`: Pre-fill giá trị từ hợp đồng `ACTIVE`, hiển thị giá thuê cũ để đối chiếu, cho sửa giá thuê, ngày áp dụng, ngày kết thúc, tiền cọc, ngày thu, điều khoản, quản lý dịch vụ (sửa đơn giá, giữ nguyên chỉ số cũ, thêm mới từ danh mục dịch vụ của chủ trọ, hoặc gỡ dịch vụ) và bắt buộc nhập `amendmentReason`.
- [ ] **Step 2:** Cập nhật `ContractFilter` & `ContractTable`: Thêm filter `SUPERSEDED` (Đã thay thế), hiển thị badge phiên bản `v{version}`, thêm nút **"Điều chỉnh / Gia hạn"** trên hợp đồng `ACTIVE`.
- [ ] **Step 3:** Cập nhật `ContractDetailModal`: Hiển thị phiên bản + `amendmentReason`, nút **"Điều chỉnh / Gia hạn"** cho bản `ACTIVE`, và **Timeline "Lịch sử phiên bản công khai"** (`v1 -> v2 -> v3...`) hiển thị trực quan các điểm thay đổi (giá thuê cũ $\to$ mới, thời hạn, tiền cọc, dịch vụ thay đổi/thêm/bớt, ngày áp dụng, lý do).

---

### Task 5: Frontend Tenant UI — Lịch sử phiên bản & Đối chiếu thay đổi công khai
**Files:**
- Modify: `frontend/src/features/tenant/pages/contracts/TenantContractsPage.tsx`
- Modify: `frontend/src/features/tenant/pages/contracts/components/TenantContractDetailModal.tsx`

- [ ] **Step 1:** Cập nhật `TenantContractsPage`: Thêm filter `SUPERSEDED` (Đã thay thế), hiển thị badge phiên bản `v{version}` cạnh mã `#HD{id}`.
- [ ] **Step 2:** Cập nhật `TenantContractDetailModal`: Hiển thị phiên bản + lý do điều chỉnh (nếu `version > 1`) và **Timeline "Lịch sử phiên bản công khai"** (`useTenantContractHistory`) hiển thị rõ từng lần chủ trọ điều chỉnh hợp đồng (giá thuê cũ $\to$ mới, dịch vụ thay đổi, thời hạn, lý do, thời điểm cập nhật) để người thuê theo dõi minh bạch.

---

### Task 6: Verification
- [ ] **Step 1:** Chạy `cd backend && mvn test-compile -DskipTests` -> `BUILD SUCCESS`.
- [ ] **Step 2:** Chạy `cd frontend && npm run build` -> `0` lỗi TypeScript & build thành công.
- [ ] **Step 3:** Cập nhật `docs/tasks/TASK_LEDGER.md` và đối chiếu kiểm tra lại toàn bộ quy tắc trong `AGENTS.md`.
