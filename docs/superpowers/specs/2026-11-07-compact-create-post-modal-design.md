# Design Specification: Tinh Gọn Modal Đăng Tin Tìm Bạn Ở Ghép (CreatePostModal)

- **Ngày tạo**: 07/11/2026
- **Tác giả / Phụ trách**: Antigravity Assistant & Roomi Team
- **Trạng thái**: Đã triển khai hoàn tất (Completed)

---

## 1. Mục Đích & Bối Cảnh (Intent & Why)
Modal tạo bài đăng tìm bạn ở ghép (`CreatePostModal.tsx`) trên giao diện người thuê (Tenant) trước đây có kích thước lớn và xếp chồng dọc phân mảnh, người dùng phải cuộn chuột dài lê thê.

Mục tiêu: Chuyển đổi form tạo bài đăng từ Modal cửa sổ nổi sang **Drawer trượt từ phải (chiều rộng 680px, chiều cao 100vh)** giúp giao diện cực kỳ thoáng đãng, tận dụng tối đa chiều cao màn hình, không bị gò bó hay cảm giác "chi chít", đồng thời tích hợp cơ chế tự động nhận diện cả Tỉnh/Thành phố và Quận/Huyện.

---

## 2. Mục Tiêu, Phi Mục Tiêu & Chống Mục Tiêu (Goals, Non-Goals, Anti-Goals)

### Goals
- Sử dụng **Ant Design `<Drawer>`** với:
  - Chiều rộng `680px` rộng rãi, tận dụng toàn bộ chiều cao màn hình (`100vh`).
  - Footer cố định ở đáy (Nút Hủy bỏ & Nút Xác nhận đăng bài luôn sẵn sàng nhấn).
- Cơ chế tự động điền (Auto-fill):
  - Khi chọn phòng trên sàn hoặc phòng đang thuê: tự động trích xuất và điền Tỉnh/TP (`city`), Quận/Huyện (`district`), Địa chỉ (`roomAddress`), và Giá phòng (`totalRoomPrice`).
  - Thẻ phòng hiển thị dạng tóm tắt thanh lịch kèm nhãn tỉnh/quận, không vẽ các ô input trùng lặp.
- Loại trừ tương hỗ Bản đồ vs Quận huyện khi chưa có phòng:
  - Chọn theo Bản đồ: Kéo tâm vòng tròn tự động detect và điền Quận/Huyện, khóa chọn tay.
  - Chọn theo Quận/Huyện: Dropdown mở chọn, ẩn bản đồ để tối giản.
- Tuân thủ 100% Theme Semantic Tokens của Roomi.

### Non-Goals
- Không thay đổi logic gửi API hoặc payload request (`createPost(payload)`).
- Không làm thay đổi Modal chọn phòng trên sàn (`RoomSelectModal.tsx`).

### Anti-Goals
- Tuyệt đối không xóa bỏ bất kỳ trường dữ liệu hoặc tính năng nghiệp vụ nào (vẫn đầy đủ 3 nguồn phòng, dịch vụ đi kèm, bản đồ bán kính, tự động duyệt).
- Không dùng màu hardcode (`bg-white`, `border-slate-200`) làm hỏng dark mode/theme switching.

---

## 3. Các Phương Án Đã Cân Nhắc (Approaches)

1. **Phương án 1 (ĐÃ CHỌN)**: Tinh gọn trực diện (Compact Form Flow).
   - Chuyển 3 nút nguồn phòng thành `Segmented`.
   - Render phòng & dịch vụ dạng banner + pill tags.
   - Tối ưu spacing, chiều cao bản đồ và bố cục input.
   - *Ưu điểm*: Trực quan, giữ luồng form liền mạch, không làm người dùng bỡ ngỡ.

2. **Phương án 2 (Đã loại)**: Bố cục 2 cột (Side-by-Side).
   - *Lý do loại*: Modal ngang 2 cột có thể gây chật chội khi mở bản đồ hoặc xem chi tiết phòng.

---

## 4. Chi Tiết Thực Hiện Cụ Thể (Implementation Details)

### 4.1. Cấu hình Modal
- `width={740}` (thay vì 840).
- Giảm padding body và khoảng cách `space-y-3.5` (thay vì `space-y-5`).

### 4.2. Thanh chọn nguồn phòng (Segmented)
- Sử dụng Ant Design `<Segmented block />` với 3 options kèm icon Lucide:
  - `MY_ROOM`: Phòng đang thuê
  - `PLATFORM_ROOM`: Phòng trên sàn
  - `NO_ROOM`: Chưa có phòng

### 4.3. Banner phòng đã chọn & Dịch vụ
- Banner thu gọn: Header hiển thị icon phòng, tên phòng, địa chỉ rút gọn, giá tiền và nút "Đổi phòng" (nếu là phòng sàn).
- Dịch vụ đi kèm: Gom vào flex-wrap container với các pill badge:
  `[Tên dịch vụ: Giá đ/đơn vị]`

### 4.4. Khu vực bản đồ (NO_ROOM) & Cơ chế Loại trừ Tương hỗ
- Bổ sung tùy chọn phương thức xác định khu vực (`areaSelectMode`: `'MAP' | 'DISTRICT'`):
  - **Chế độ Bản đồ (`'MAP'`)**:
    - Hiển thị `SearchAreaMapPicker height={220}`.
    - Cho phép kéo thả tâm và chọn bán kính.
    - **Tự động nhận diện & Auto-fill quận huyện**: Dựa vào tọa độ tâm vòng tròn `(latitude, longitude)`, tự động tính khoảng cách tới các quận Hà Nội (`DISTRICT_CENTROIDS`) và tự điền quận gần nhất vào Form.
    - Khóa chọn tay: Dropdown Quận/Huyện ở trạng thái `disabled={true}` kèm nhãn "Tự động nhận diện từ bản đồ".
  - **Chế độ Quận/Huyện (`'DISTRICT'`)**:
    - Mở Dropdown Quận/Huyện để người dùng tự chọn.
    - Ẩn hoàn toàn bản đồ (hoặc vô hiệu hóa tương tác), giúp modal cực kỳ gọn gàng.
    - Khi người dùng chọn quận, tự động đồng bộ tọa độ tâm `mapArea` về trung tâm quận đó.
- Ô "Khu vực tìm trọ" (`roomAddress`) và "Quận / Huyện" (`district`) xếp ngang gọn gàng.

---

## 5. Kế Hoạch Xác Minh (Verification)
1. Kiểm tra build Frontend: `npm run build` trong `frontend` không phát sinh lỗi TypeScript.
2. Kiểm tra trực quan trên trình duyệt (thông qua `npm run dev` đang chạy):
   - Chuyển đổi giữa 3 tab nguồn phòng hoạt động mượt mà.
   - Khi chọn `NO_ROOM`: kiểm tra tương hỗ giữa chế độ Bản đồ và Quận/Huyện (kéo tâm bản đồ -> tự fill quận huyện; chọn quận huyện -> khóa bản đồ).
   - Form validation hoạt động chuẩn xác khi bấm đăng tin.
   - Thử nghiệm trên cả Light Mode và Dark Mode.
