Hãy vẽ Sequence Diagram (PlantUML `@startuml`) cho chức năng **[TÊN CHỨC NĂNG / UC]** theo đúng code thực tế (Frontend + Backend) và khớp với Design Class Diagram trong thư mục `Doc/`, tuân thủ nghiêm ngặt các quy chuẩn sau:

1. **Nguồn đối chiếu & Tính cân bằng (Balancing):**
   - Đọc trực tiếp code Frontend (Page, Modal, Hook) và Backend (Controller, ServiceImpl, Repository, Entity, DTO) + file `class_diagram_*.puml` tương ứng.
   - Tên message phải viết theo cú pháp lời gọi hàm **`dongTuCumDanhTu(thamSo)`** (`verb + NounPhrase` camelCase) và khớp 1-1 với `public operation` của lớp nhận trên Design Class Diagram. Không dùng văn phong mô tả dài dòng ("yêu cầu X tìm...", "đóng gói...").

2. **Phạm vi & Luồng chính:**
   - Chỉ vẽ **luồng chính (Happy Path)**, **bỏ toàn bộ `alt` và `opt`** rẽ nhánh ngoại lệ.
   - Bỏ qua bước tải dữ liệu danh mục/chi tiết ban đầu từ server lên form; bắt đầu từ lúc Actor bấm nút mở modal/trang → nhập dữ liệu → submit vào Backend → trả kết quả.

3. **Quy chuẩn Frontend (Boundary):**
   - Page chỉ mở Modal (`open(true)` → trả xác nhận → hiển thị biểu mẫu cho Actor).
   - Khi Actor bấm xác nhận trên Modal: Modal **tự gọi chính nó (self-call)** để validate và chuẩn bị payload (ví dụ `form.validateFields() & handleSubmit(payload)`), rồi **gọi API trực tiếp sang Controller** (không bounce ngược về Page).
   - Cuối luồng: Controller trả `200 OK (...)` thẳng về Modal → Modal hiển thị thông báo thành công & cập nhật danh sách cho Actor (không vẽ thêm bước `open(false)` / `setOpen(false)` quay lại Page).

4. **Quy chuẩn Message, Activation Bar & Trả về (Call–Return):**
   - **Không** vẽ anti-pattern `A gọi hàm X() -> B tự gọi lại chính hàm X()`.
   - **Trải phẳng activation bar trên `:Service`:** Không tách các hàm `private` helper thành `self-call` có `activate` lồng bậc nhiều tầng; chỉ dùng `self-call` đơn (không lồng `activate`) cho các bước kiểm tra điều kiện/quy tắc nội bộ (kiểm tra ngày, trạng thái, trích xuất ID...).
   - **Mọi lời gọi đồng bộ (`->`), `create` (`-->>`) và setter/cập nhật trên Entity đều phải có mũi tên Return (`-->`)** ghi rõ giá trị/biến trả về hoặc xác nhận thành công (ví dụ `đã gán ...`, `đã cập nhật ...`).

5. **Quy chuẩn Tạo mới (`create`), Đọc DB & Vòng lặp (`loop`):**
   - **Tạo đối tượng mới (ngoài vòng lặp):** Dùng `create participant` để **đặt hộp của đối tượng mới ở đúng độ cao lúc tạo**, với mũi tên nét đứt `-->>` `create(thamSo)` đi thẳng vào hộp đối tượng đó (theo chuẩn trang 9 & 16 của `7B`).
   - **Đối tượng xử lý trong `loop`:** Không đặt `create participant` bên trong `loop`; đặt lifeline trên hàng trên cùng theo ký pháp selector `ten[i]:ClassName` (ví dụ `item[i]:EntityName`) và dùng `-->> : create(thamSo)`.
   - **Đọc dữ liệu từ DB:** Repository trả trực tiếp đối tượng về Service bằng mũi tên Return (`-->`), **không** vẽ bước Repository gọi constructor của Entity; thực thể có sẵn lấy từ DB (nếu cần cập nhật) đặt sẵn lifeline trên hàng trên cùng.
   - **DTO trả về cuối luồng:** Chỉ gọi trực tiếp `fromEntity(...)` (hoặc hàm map tương ứng trong code) trên DTO phản hồi chính, **không** tách các bước gọi trung gian sang các DTO con bên trong.

6. **Định dạng PlantUML:**
   - Dùng `autonumber`, `skinparam style strictuml`, `skinparam sequenceMessageAlign center`.
   - Đảm bảo 100% cặp `activate` / `deactivate` cân bằng, không để dư thanh kích hoạt chưa đóng.