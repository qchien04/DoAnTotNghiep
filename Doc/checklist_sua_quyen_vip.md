# Checklist rà soát & sửa tài liệu `QUYEN_VIP.docx`

- **Tài liệu kiểm tra**: `C:\Users\tqchi\Downloads\QUYEN_VIP.docx`
- **Nguồn đối chiếu**: Source code backend/frontend, `backend/src/main/resources/schema.sql`, `backend/src/main/resources/roomi_erd.ddl`
- **Lưu ý**: File này dùng để theo dõi tiến độ chỉnh sửa Word theo đúng thứ tự từng chương/mục trong tài liệu.

---

## Phần mở đầu (Trang bìa – Phân công – Danh mục)

- [ ] **Bảng `PHÂN CÔNG NHIỆM VỤ NHÓM THỰC HIỆN`**: Điền đầy đủ nội dung cột `Công việc / Nhiệm vụ` và `Thời hạn hoàn thành` (hiện đang để trống `.../2026`).
- [ ] **Danh mục bảng & Danh mục hình vẽ**: Bấm `Update Field` cập nhật lại số trang và tiêu đề sau khi sửa Chương 3–4 (lưu ý `Bảng 4.14`, `Bảng 4.24`, `Hình 3.12`).

---

## Chương 1. Tổng quan về đề tài

- [ ] **Mục 1.3 (Mục tiêu) – Xác minh chủ trọ**: Sửa ý *"chưa qua xác minh thì không được đăng tin"* vì trong `RoomServiceImpl.createRoom` hiện không chặn chủ trọ chưa `VERIFIED` tạo phòng.
- [ ] **Mục 1.3 (Mục tiêu) – Hồ sơ lối sống**: Bỏ chi tiết *"giờ ngủ, mức ồn, nấu ăn, khách..."* (các bảng lifestyle survey đã xóa); trên `User` và `RoommatePost` hiện chỉ còn `genderPreference`, `smokes` / `isNoSmoking`, `hasPet` / `isPetFriendly`.

---

## Chương 2. Cơ sở lý thuyết và công nghệ

- [ ] **Mục 2.2.2 (Động cơ chấm điểm rủi ro đa tiêu chí)**:
  - [ ] Bổ sung luật **Phát hiện số điện thoại (`+25 điểm`)** (đang có trong `RoomRiskScoringServiceImpl`).
  - [ ] Sửa điều kiện *"Tiền cọc cao bất thường (+20 điểm)"* từ *"lớn hơn giá thuê niêm yết"* thành **`deposit > listedPrice * 3`** (lớn hơn 3 lần giá thuê niêm yết, khớp code và khớp `BR-05`).
- [ ] **Mục 2.2.4 (Giao tiếp thời gian thực STOMP over WebSocket và Tác vụ tự động hóa)**:
  - [ ] Bổ sung tác vụ định kỳ chuyển hóa đơn quá hạn sang `OVERDUE` (`InvoiceOverdueScheduler`) bên cạnh tác vụ đóng bài ở ghép quá hạn (`RoommatePostScheduler`).
  - [ ] Cập nhật phần STOMP sang hệ thống chat hợp nhất (chat 1-1 `DIRECT` và nhóm `ROOMMATE_GROUP`, hỗ trợ tin nhắn `TEXT` và `IMAGE`).

---

## Chương 3. Phân tích hệ thống

- [ ] **Mục 3.1 – Bảng 3.1 (`FR-13`)**: Sửa *"4 chế tài xử lý vi phạm"* thành **3 chế tài** (`DISMISS`, `WARN_USER`, `BAN_USER` theo `ReportEnforceAction`).
- [ ] **Mục 3.3 – Bảng 3.3 (Quy tắc nghiệp vụ)**:
  - [ ] **`BR-05`**: Bổ sung luật phát hiện số điện thoại (`+25 điểm`).
  - [ ] **`BR-10`**: Bỏ ý *"kế thừa ... lời mời chờ xác nhận"* (`TenantLinkInvitation` đã tách khỏi hợp đồng).
  - [ ] **Thiếu `BR-15`, `BR-16`**: Bảng 3.3 mới đánh tới `BR-14` nhưng `Bảng 3.5` tham chiếu `BR-15`, còn `Bảng 3.9` và `Bảng 3.10` tham chiếu `BR-16` -> bổ sung `BR-15`, `BR-16` vào Bảng 3.3 hoặc chỉnh lại mã tham chiếu.
- [ ] **Mục 3.4.2 (Đặc tả phân hệ Chủ trọ)**:
  - [ ] **Bảng 3.9 (Quản lý tòa nhà & dịch vụ)**: Ngoại lệ `6b` bổ sung điều kiện *"dịch vụ đang gắn mặc định vào phòng (`room_services`)"* và *"tòa nhà có phòng từng phát sinh hợp đồng cũ"* (`contracts.room_id`).
  - [ ] **Bảng 3.10 (Mời liên kết khách thuê)**: Sửa *"lời mời liên kết phòng"* thành *"lời mời liên kết tài khoản"*.
  - [ ] **Bảng 3.11 (Tạo hợp đồng)**: Bỏ kiểm tra *"vượt quá sức chứa của phòng"* (`maxCapacity`) ở bước 7 và ngoại lệ `7b` (`ContractServiceImpl.createContract` không còn chặn theo `maxCapacity`).
  - [ ] **Bảng 3.12 (Điều chỉnh hợp đồng)**: Bỏ ý *"kế thừa ... lời mời đang chờ"* ở hậu điều kiện; bổ sung kiểm tra chặn điều chỉnh khi hợp đồng vẫn còn hóa đơn đang hoạt động.
- [ ] **Mục 3.4.3 (Đặc tả phân hệ Người thuê, Ghép phòng)**:
  - [ ] **Bảng 3.15**: Sửa *"liên kết phòng/hợp đồng"* thành liên kết tài khoản khách thuê.
  - [ ] **Bảng 3.16**: Bổ sung mô tả hệ thống chat hợp nhất (hỗ trợ cả chat 1-1 `DIRECT` và gửi ảnh `IMAGE`).
- [ ] **Mục 3.5.1 (Sơ đồ Hoạt động)**:
  - [ ] **Mục `b) Quy trình Tạo hợp đồng` (`Hình 3.6`)**: Tiêu đề và caption ghi *"Tạo hợp đồng"*, nhưng đoạn văn mô tả lại nói về **Điều chỉnh và Thanh lý hợp đồng** -> sửa lại cho khớp tên và nội dung.
  - [ ] **Mục `c) Quy trình Gửi báo cáo vi phạm` (`Hình 3.7`)**: Sửa *"1 trong 4 chế tài xử lý"* thành **3 chế tài**.
- [ ] **Mục 3.5.2 (Sơ đồ Tuần tự)**:
  - [ ] **Tuần tự Tải ảnh, Đăng tin (`Hình 3.8`)**: Bước `2` sửa endpoint cũ `POST /api/files/upload-room-image` thành `POST /api/v1/landlord/rooms/upload-images` (hoặc `POST /api/v1/files/upload`).
  - [ ] **Tuần tự Tạo hợp đồng thuê phòng (`Hình 3.12`)**:
    - [ ] Sửa caption `Hình 3.12` (đang bị copy nhầm thành *"Sơ đồ tuần tự Thêm khách thuê vào hợp đồng"* giống `Hình 3.11`).
    - [ ] Bỏ bước `18` (`validateAndGetTenants()` kiểm tra sức chứa tối đa `maxCapacity`).
    - [ ] Sửa bước `48–53`: `ContractService` / `ContractServiceRepository` -> `ContractUtilityService` / `ContractUtilityServiceRepository`.
    - [ ] Sửa bước `61–67`: `notifyTenantsForCreation()` -> `notifyContractTenants()` (`saveAll`).
  - [ ] **Tuần tự Thanh lý hợp đồng (`Hình 3.13`)**: Xóa dòng text nháp `Thanh lý hợp đồng thuê phòng Sequence Diagram.png` ở trên caption.

---

## Chương 4. Thiết kế hệ thống

- [ ] **Mục 4.2 (4.2.1 – 4.2.6 – Thiết kế lớp chi tiết)**:
  - [ ] Xóa tên file `.png` thô và link Google Drive ở trên các caption `Hình 4.1–4.6`.
  - [ ] Kiểm tra & xuất lại ảnh sơ đồ lớp `4.2.2–4.2.4`, `4.2.6` khớp tên `ContractUtilityService`, bỏ `contract_id` trong `TenantLinkInvitation`, bỏ `amount` trong `InvoiceItem`.
- [ ] **Mục 4.3 (Sơ đồ tuần tự chi tiết)**:
  - [ ] Xóa tên file `.png` thô và link Google Drive ở trên các caption `Hình 4.7–4.12`.
  - [ ] **4.3.2 (Tạo hợp đồng)**:
    - [ ] Sửa bước `33–38`: `ContractService` / `ContractServiceRepository` -> `ContractUtilityService` / `ContractUtilityServiceRepository`.
    - [ ] Sửa bước `43–46`: gộp vòng lặp `save(noti)` thành `notifyContractTenants()`.
  - [ ] **4.3.3 (Thay đổi hợp đồng)**:
    - [ ] Bổ sung bước kiểm tra `invoiceService.getUnfinishedInvoices(rootId)` chặn điều chỉnh khi còn hóa đơn đang hoạt động.
    - [ ] Sửa bước `32–37`: `ContractService` / `ContractServiceRepository` -> `ContractUtilityService` / `ContractUtilityServiceRepository`.
    - [ ] **Xóa bước `38–43`**: đoạn gọi `TenantLinkInvitationRepository.findByContractIdAndStatus(activeContract.id, PENDING)` và `inv.setContract(savedClone)` (đã bỏ hoàn toàn khỏi code).
  - [ ] **4.3.4 (Kết thúc hợp đồng)**:
    - [ ] Sửa lỗi dư khoảng trắng ở tiêu đề (`Kết thúc  hợp đồng`).
    - [ ] Sửa bước `17`: `ContractServiceRepository` -> `ContractUtilityServiceRepository`.
  - [ ] **4.3.6 (Tạo hóa đơn)**:
    - [ ] Bổ sung kiểm tra `billingPeriod` giao với khoảng `startDate..endDate` của hợp đồng và chặn lập lùi (`existsLaterMonthlyInvoice`).
    - [ ] Sửa bước `16, 24, 28`: bỏ phần lưu `thành tiền` (`amount`) trên `InvoiceItem` (chỉ có `quantity` và `unitPrice`, `amount` tính ở DTO).
    - [ ] Sửa bước `18, 22, 26`: `ContractServiceRepository` / `ContractService` -> `ContractUtilityServiceRepository` / `ContractUtilityService`.
    - [ ] Sửa bước `41`: đổi từ *"tìm khách thuê đại diện (`isRepresentative == true`)"* thành gửi thông báo cho **toàn bộ** khách thuê `LINKED` qua `notifyContractTenants`.
- [ ] **Mục 4.4 (Thiết kế cơ sở dữ liệu)**:
  - [ ] **4.4.1 (`Hình 4.13`)**: Xuất lại ảnh ERD từ `backend/src/main/resources/roomi_erd.ddl` (đủ 26 bảng) và thay vào `Hình 4.13`.
  - [ ] **4.4.2 (Đặc tả chi tiết bảng dữ liệu)** — đối chiếu `backend/src/main/resources/schema.sql`:
    - [ ] **Bảng 4.2 (`users`)**: Bổ sung cột `landlord_verified_by` (`FK -> users(id)`).
    - [ ] **Bảng 4.4 (`buildings`)**: Sửa kiểu `latitude`, `longitude` từ `NUMERIC(10,8) / NUMERIC(11,8)` sang `DOUBLE PRECISION`.
    - [ ] **Bảng 4.5 (`rooms`)**: Sửa kiểu `latitude`, `longitude` sang `DOUBLE PRECISION`; bỏ giá trị `UNDER_MAINTENANCE` trong `CHECK` của cột `status`.
    - [ ] **Bảng 4.10 (`tenants`)**: Bỏ giá trị `UNLINKED` trong `CHECK` của cột `link_status`.
    - [ ] **Bảng 4.14 (`tenant_link_invitations`)**: Sửa caption thành *"lời mời liên kết tài khoản khách thuê"*; xóa `contract_id` và `'EXPIRED'`; bổ sung `invited_by` (`FK -> users(id)`) và `updated_at`.
    - [ ] **Bảng 4.15 (`invoices`)**: Xóa cột `payment_method`; bổ sung cột `note TEXT`.
    - [ ] **Bảng 4.16 (`invoice_items`)**: Xóa cột `amount`; bổ sung `created_at` và `updated_at`.
    - [ ] **Bảng 4.24 (`roommate_chat_messages`)**: Xóa bảng cũ và thay bằng **3 bảng mới**: `conversations`, `conversation_participants`, `chat_messages`.
    - [ ] **Các bảng `refresh_tokens`, `room_images`, `room_audit_logs`, `contract_services`, `landlord_verification_documents`, `roommate_post_images`**: Bổ sung cột `updated_at`.
- [ ] **Mục 4.5 (Thiết kế API)**:
  - [ ] **4.5.2 – Bảng 4.27 (API Chủ trọ)**: Mục Hợp đồng bổ sung `POST|DELETE /contracts/{contractId}/tenants/{tenantId}`; mục Hóa đơn bổ sung `GET /invoices/pending-contracts`.
  - [ ] **4.5.2 – Bảng 4.28 (API Người thuê)**:
    - [ ] Mục Liên kết tài khoản: sửa `/room-links/pending`, `/room-links/{id}/{accept,reject}`, DTO `TenantRejectRoomLinkRequest`, `TenantRoomInvitationResponse` thành `/api/v1/tenant/link-invitations/{pending, {id}/accept, {id}/reject}`, DTO `TenantLinkRejectRequest`, `TenantLinkInvitationResponse`.
    - [ ] Mục Chat: sửa `/posts/{id}/messages`, `SendChatMessageRequest` thành `/api/v1/conversations/...` (`ConversationController`), DTO `StartConversationRequest`, `SendMessageRequest`, `ConversationResponse`, `MessageResponse`.
  - [ ] **4.5.3 (WebSocket)**: Cập nhật từ cơ chế cũ (`/app/roommate-group.send.{postId}`, `/topic/roommate-group.{postId}`, `{ senderId, content }`, bảng `roommate_chat_messages`) sang `/topic/chat.{conversationId}` & `/topic/chat.user.{userId}`, dùng `SendMessageRequest` (`content`, `type: TEXT|IMAGE`) và lưu vào `conversations` / `chat_messages`.
- [ ] **Mục 4.6 (Sơ đồ triển khai)**:
  - [ ] **4.6.1 – Bảng 4.30**: Sửa *"Ánh xạ 24 thực thể ORM"* (cập nhật đúng `25` JPA Repository / 26 bảng CSDL).
  - [ ] **4.6.2 (Kiểm thử)**: Viết nội dung cho mục này (hiện đang trống hoàn toàn).
  - [ ] **4.6.3 (Cách triển khai)**: Sửa tên DB `roomi_db` -> `rental_room_management` (hoặc thống nhất theo cấu hình thực tế) và sửa `24 bảng, 43 khóa ngoại` -> **`26 bảng, 47 khóa ngoại`**.
  - [ ] **4.6.4 (Giao diện sản phẩm)**: Sửa lỗi chính tả `"Trang quảng lý phòng trọ"` trước `Hình 4.15` -> `"Trang quản lý phòng trọ"`.

---

## Kết luận và Tài liệu tham khảo

- [ ] **Kết luận – Mục 2 (Hạn chế và tồn tại)**: Sửa câu *"chưa có kịch bản kiểm thử toàn luồng"* vì hệ thống đã có 4 bộ API integration test toàn luồng (`ContractControllerApiTest`, `InvoiceControllerApiTest`, `UserBehaviorChaosApiTest`, `CrossModuleChaoticWorkflowApiTest` — 149 tests).
- [ ] **Danh mục Tài liệu tham khảo**: Sửa lỗi URL PostgreSQL `https:/www.postgresql.org/docs/16/` -> `https://www.postgresql.org/docs/16/`.
