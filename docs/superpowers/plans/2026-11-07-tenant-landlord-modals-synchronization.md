# Kế Hoạch Đồng Bộ Hóa Modal Hợp Đồng & Hóa Đơn Giữa Tenant và Landlord

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Chuẩn hóa toàn diện Modal Hóa đơn và Modal Hợp đồng ở vai trò Người thuê (Tenant) để hoàn toàn nhất quán về thiết kế (920px/960px), các khối thông tin (tóm tắt, bảng chi phí, danh sách khách thuê, dịch vụ, điều khoản) và hành động tương tác so với vai trò Chủ trọ (Landlord).

**Architecture:** 
1. Mở rộng `BillDetailModal.tsx` để hỗ trợ chế độ xem của Tenant (`isTenantView`, hành động "Báo đã chuyển khoản", "In hóa đơn").
2. Xây dựng `TenantContractDetailModal.tsx` theo chuẩn giao diện 920px của Landlord `ContractDetailModal.tsx` (4 section: Điều khoản & Phòng trọ, Bảng khách thuê, Bảng dịch vụ tiện ích, Quy định & Điều khoản).
3. Bổ sung `paymentCycleDay`, `representativeTenant`, `tenants` vào `TenantContractHistoryResponse` ở Backend để dữ liệu hợp đồng bên Tenant phong phú và chính xác 100%.

**Tech Stack:** Spring Boot 3 / Java 21, React 19, TypeScript, Ant Design, Tailwind CSS v4, Lucide Icons.

---

## Global Constraints
- Tuân thủ Quy tắc 0 (Zero Redundancy, Zero Patchwork, Strict OOP Composition, Zero Dead Code).
- Sử dụng đầy đủ semantic color tokens (`bg-stay-bg-app`, `bg-stay-card-bg`, `text-stay-text`, `border-stay-border`, `stay-action-btn`). Tuyệt đối không dùng class màu fix cứng.
- Không phá vỡ luồng hiện tại của Landlord hay Tenant.

---

## Các Nhiệm Vụ Triển Khai (Tasks)

### Task 1: Cập nhật Backend DTO & Service để trả về đầy đủ thông tin hợp đồng cho Tenant
**Files:**
- Modify: `backend/src/main/java/com/doan/core/business/dto/tenant/TenantContractHistoryResponse.java`
- Modify: `backend/src/main/java/com/doan/core/business/service/impl/TenantRoomServiceImpl.java`

- [ ] **Step 1:** Thêm các trường `paymentCycleDay`, `representativeTenant`, `tenants` (dùng `TenantResponse` từ Landlord DTO) vào `TenantContractHistoryResponse`.
- [ ] **Step 2:** Trong `TenantRoomServiceImpl.getMyContracts`, trích xuất `contract.getPaymentCycleDay()`, `contract.getContractTenants()` thành danh sách `TenantResponse` (bao gồm đại diện và các thành viên phòng) nạp vào DTO response.
- [ ] **Step 3:** Chạy `mvn test-compile` tại `backend/` để kiểm tra biên dịch đạt `BUILD SUCCESS`.

---

### Task 2: Đồng bộ Modal Chi Tiết Hóa Đơn (`BillDetailModal`)
**Files:**
- Modify: `frontend/src/features/landlord/pages/bills/components/BillDetailModal.tsx`
- Modify: `frontend/src/features/tenant/pages/TenantBillsPage.tsx`

- [ ] **Step 1:** Mở rộng `BillDetailModalProps` với `isTenantView?: boolean`, `onConfirmTransferred?: (bill: InvoiceResponse) => void`, `isConfirmingTransferred?: boolean`.
- [ ] **Step 2:** Trong footer của `BillDetailModal`, khi `isTenantView` kích hoạt:
  - Giữ nút "In hóa đơn" (`window.print()`) và nút "Đóng".
  - Nếu hóa đơn chưa thanh toán (`status !== 'PAID' && status !== 'CANCELLED'`), hiển thị nút "Báo đã chuyển khoản" với trạng thái `loading={isConfirmingTransferred}`.
  - Ẩn các nút hành động của chủ trọ ("Xác nhận thu tiền", "Ban hành hóa đơn").
- [ ] **Step 3:** Trong `TenantBillsPage.tsx`, thay thế khối `Modal` 580px bằng `<BillDetailModal open={detailModalOpen} bill={selectedBill} onCancel={() => setDetailModalOpen(false)} isTenantView onConfirmTransferred={(b) => handleConfirmDirect(b.id)} isConfirmingTransferred={isConfirming} />`.

---

### Task 3: Xây dựng & Tích hợp Modal Chi Tiết Hợp Đồng Chuẩn 920px cho Tenant
**Files:**
- Modify: `frontend/src/shared/types/tenant.ts`
- Create: `frontend/src/features/tenant/pages/my-room/components/TenantContractDetailModal.tsx`
- Modify: `frontend/src/features/tenant/pages/my-room/components/ContractHistoryList.tsx`
- Modify: `frontend/src/features/tenant/pages/my-room/components/ContractInfoCard.tsx`
- Modify: `frontend/src/features/tenant/pages/my-room/index.ts`

- [ ] **Step 1:** Cập nhật `TenantContractHistory` trong `src/shared/types/tenant.ts` với `paymentCycleDay?: number`, `tenants?: Tenant[]`, `representativeTenant?: Tenant`.
- [ ] **Step 2:** Tạo component `TenantContractDetailModal.tsx` với kích thước 920px, cấu trúc 4 section đồng nhất với `ContractDetailModal.tsx` của Landlord:
  - Header: Icon `FileText`, mã hợp đồng, trạng thái (Badge).
  - Section 1: Thông tin phòng thuê, chủ trọ, liên hệ, thời hạn thuê, giá thuê, tiền cọc, chu kỳ thanh toán.
  - Section 2: Bảng danh sách khách thuê / bạn cùng phòng đang ở (STT, Họ tên, SĐT, CCCD, Quê quán, Vai trò).
  - Section 3: Bảng dịch vụ tiện ích thỏa thuận (STT, Tên dịch vụ, Đơn giá áp dụng, Hình thức tính, Chỉ số bắt đầu).
  - Section 4: Điều khoản & Quy định hợp đồng.
  - Footer: Nút "In / Tải PDF" và nút "Đóng".
- [ ] **Step 3:** Thay thế modal 620px trong `ContractHistoryList.tsx` bằng `TenantContractDetailModal`.
- [ ] **Step 4:** Thêm nút "Xem chi tiết hợp đồng" trong `ContractInfoCard.tsx` (tab Phòng & hợp đồng hiện tại) để mở `TenantContractDetailModal`.
- [ ] **Step 5:** Export `TenantContractDetailModal` trong `my-room/index.ts`.

---

### Task 4: Kiểm tra và Xác minh toàn diện
**Commands:**
- [ ] **Step 1:** `mvn test-compile` tại `backend` (yêu cầu BUILD SUCCESS).
- [ ] **Step 2:** `npm run build` tại `frontend` (yêu cầu 0 lỗi TypeScript).
