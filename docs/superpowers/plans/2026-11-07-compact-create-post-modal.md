# Tinh Gọn Modal Đăng Tin Tìm Bạn Ở Ghép (CreatePostModal) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Tinh gọn giao diện `CreatePostModal.tsx` giúp form đăng tin tìm bạn ở ghép gọn gàng, hạn chế tối đa cuộn chuột bằng cách chuyển đổi sang Ant Design `Segmented`, hiển thị chi tiết phòng/dịch vụ dạng banner tinh giản và gom nhóm các trường input khoa học.

**Architecture:** Refactor trực tiếp component `CreatePostModal.tsx` mà không thay đổi bất kỳ logic state hay schema request API nào; sử dụng `Segmented` của Ant Design, hiển thị dịch vụ dưới dạng pill badge co giãn và thu gọn chiều cao bản đồ `SearchAreaMapPicker`.

**Tech Stack:** React 19, TypeScript, Ant Design 5/6, Tailwind CSS v4 (Roomi Semantic Tokens), Lucide Icons.

**Spec:** `docs/superpowers/specs/2026-11-07-compact-create-post-modal-design.md`

## Global Constraints

- Tuân thủ nghiêm ngặt bảng token semantic Roomi: `bg-stay-bg-app`, `bg-stay-card-bg`, `text-stay-text`, `border-stay-border`, `bg-stay-primary`, v.v. Cấm dùng Tailwind fix cứng (`bg-white`, `border-slate-200`).
- Giữ nguyên 100% logic nghiệp vụ: `roomSource` ('MY_ROOM' | 'PLATFORM_ROOM' | 'NO_ROOM'), tự động điền form, và payload gửi đi trong `createPost(payload)`.
- Không làm ảnh hưởng `RoomSelectModal` hoặc các sub-components dùng chung (`SearchAreaMapPicker`).

## Review Focus

1. Chuyển đổi giữa 3 tùy chọn `roomSource` ('MY_ROOM', 'PLATFORM_ROOM', 'NO_ROOM') phải mượt mà, giữ đúng địa chỉ và giá phòng tương ứng.
2. Khi người dùng chưa có phòng thuê (`roomDetails?.room` rỗng), tab 'MY_ROOM' phải hiển thị cảnh báo Alert tinh gọn có nút điều hướng.
3. Khi chọn phòng từ sàn (`PLATFORM_ROOM`), nút "Đổi phòng" vẫn mở `RoomSelectModal` bình thường.
4. Trường bản đồ (`NO_ROOM`) có độ cao 220px, kéo thả tâm và chọn bán kính vẫn cập nhật state `mapArea`.
5. Form validation kiểm tra đầy đủ các trường bắt buộc (`title`, `roomAddress`, `district`, `sharePrice`, `totalRoomPrice`, `description`).

---

### Task 1: Tối ưu và Refactor Giao diện `CreatePostModal.tsx`

**Files:**
- Modify: `frontend/src/features/tenant/pages/my-posts/components/CreatePostModal.tsx`

**Interfaces:**
- Consumes: `Segmented` từ `antd`, `SearchAreaMapPicker`, `RoomSelectModal`, `useCreatePost`, `useMyRoom`.
- Produces: `<CreatePostModal open={open} onCancel={onCancel} onSuccess={onSuccess} />`.

- [x] **Step 1: Cập nhật imports và cấu hình Modal**
  - Import `Segmented` từ `antd`.
  - Thay đổi kích thước `width={740}` trên `<Modal>` và giảm max-height / padding: `max-h-[78vh] pr-1`.

- [x] **Step 2: Chuyển đổi lựa chọn nguồn phòng sang Ant Design `Segmented`**
  - Thay thế 3 thẻ button lớn bằng `<Segmented block value={roomSource} onChange={...} options={[...]} />`.
  - Giữ nguyên các icon `Home`, `Building2`, `Compass` đại diện cho 3 tùy chọn.

- [x] **Step 3: Thiết kế lại Banner phòng đã chọn & Dịch vụ đi kèm**
  - Dành cho `MY_ROOM`:
    - Banner gọn gàng: Tên phòng, Tag trạng thái, Tòa nhà, Địa chỉ (1 dòng kèm icon MapPin), và Giá phòng hợp đồng bên phải.
    - Dịch vụ hợp đồng: thay thế grid 2 cột bằng flex-wrap danh sách các pill badge nhỏ gọn `text-[11px]` (`srv.serviceName: {unitPrice} đ/{unit}`).
  - Dành cho `PLATFORM_ROOM`:
    - Banner gọn gàng có ảnh thumbnail 48x48, Tên phòng, Địa chỉ, Giá niêm yết và nút "Đổi phòng" nhỏ gọn.
    - Dịch vụ tiện ích: hiển thị dạng pill badge co giãn tương tự.
    - Trạng thái chưa chọn phòng: box viền đứt nét gọn gàng với nút "Tìm và chọn phòng".
  - Dành cho `NO_ROOM`:
    - Thêm cơ chế chọn phương thức xác định khu vực (`areaSelectMode`: `'MAP' | 'DISTRICT'`).
    - Nếu chọn `'MAP'`: hiển thị `SearchAreaMapPicker` (height 220px); khi tâm vòng tròn thay đổi, tự động tính khoảng cách tới các quận (`DISTRICT_CENTROIDS`) và auto-fill vào field `district`; khóa chọn tay dropdown `district` (`disabled={true}`).
    - Nếu chọn `'DISTRICT'`: mở dropdown `district` cho người dùng chọn tay; ẩn bản đồ để tối ưu độ gọn gàng; đồng thời cập nhật tâm `mapArea` tương ứng với quận được chọn.
    - 2 ô "Khu vực tìm trọ" và "Quận / Huyện" chia đôi 50/50.

- [x] **Step 4: Tinh gọn các trường Thông tin cơ bản, Chi phí & Tiêu chí**
  - Hàng 1: Tiêu đề bài đăng (`title`).
  - Hàng 2: Grid 3 cột: Giá share mỗi người, Tổng tiền phòng gốc, Số người cần tìm.
  - Hàng 3: Khung viền mỏng chứa Giới tính mong muốn, Hút thuốc lá, Nuôi thú cưng và Switch Tự động duyệt.
  - Hàng 4: Mô tả chi tiết phòng & mong muốn (`rows={2}`).

- [x] **Step 5: Kiểm tra biên dịch TypeScript**
  - Chạy `npm run build` trong thư mục `e:\DoAnTotNgiep\frontend`.
  - Đảm bảo 0 lỗi biên dịch.

---

### Task 2: Xác minh Trực quan & Nghiệp vụ trên Trình duyệt

**Files:**
- Test verification: Trình duyệt tại `http://localhost:5173` (đang có sẵn dev server).

- [x] **Step 1: Mở modal Đăng tin tìm bạn ở ghép**
  - Kiểm tra kích thước modal: thanh thoát 740px, không bị tràn màn hình, không bị cuộn dài lê thê.
- [x] **Step 2: Thao tác chuyển đổi `Segmented`**
  - Click giữa `Phòng đang thuê`, `Phòng trên sàn`, `Chưa có phòng`.
  - Xác nhận dữ liệu tự điền form chuẩn xác.
- [x] **Step 3: Kiểm tra chế độ Sáng / Tối**
  - Đảm bảo các màu nền `bg-stay-bg-app`, `bg-stay-card-bg`, chữ và viền hiển thị rõ nét trên cả nền tối và sáng.
