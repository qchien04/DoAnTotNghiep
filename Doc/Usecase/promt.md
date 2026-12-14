Hãy vẽ Sequence Diagram (PlantUML `@startuml`) cho chức năng **[TÊN CHỨC NĂNG / UC]** theo đúng code thực tế (Frontend + Backend) và khớp với Design Class Diagram trong thư mục `Doc/`, tuân thủ nghiêm ngặt các quy chuẩn sau:

1. **Nguồn đối chiếu & Tính cân bằng (Balancing):**
   - Đọc trực tiếp code Frontend (Page, Modal, Hook) và Backend (Controller, ServiceImpl, Repository, Entity, DTO) + file `class_diagram_*.puml` tương ứng.
   - Tên message phải viết theo cú pháp lời gọi hàm **`dongTuCumDanhTu(thamSo)`** (`verb + NounPhrase` camelCase) và khớp 1-1 với `public operation` của lớp nhận trên Design Class Diagram. Không dùng văn phong mô tả dài dòng ("yêu cầu X tìm...", "đóng gói...").

2. **Phạm vi & Luồng chính:**
   - Chỉ vẽ **luồng chính (Happy Path)**, **bỏ toàn bộ `alt` và `opt`** rẽ nhánh ngoại lệ.
   - Bỏ qua bước tải dữ liệu danh mục/chi tiết ban đầu từ server lên form; bắt đầu từ lúc Actor bấm nút mở modal/trang → nhập dữ liệu → submit vào Backend → trả kết quả.

3. **Quy chuẩn Frontend (Boundary):**
   - Gộp tầng giao diện thành **1 lifeline Boundary duy nhất** (ví dụ `:CreateContractModal`, `:CreateBillModal`, `:RoomFormModal`...), **không** tách `ListPage` ↔ `Modal` và **không** vẽ bước `self-call` validate trên `Modal` (theo chuẩn BCE trang 19 của `7B`).
   - Luồng giao diện: `Actor -> Modal` (nhập thông tin & bấm nút xác nhận) → `Modal -> Controller` (gọi API) → cuối luồng `Controller --> Modal` trả `200 OK (...)` → `Modal --> Actor` thông báo thành công & cập nhật danh sách.

4. **Quy chuẩn Message, Activation Bar, Khung `ref` & Trả về (Call–Return):**
   - **Không** vẽ anti-pattern `A gọi hàm X() -> B tự gọi lại chính hàm X()`.
   - **Trải phẳng activation bar trên `:Service`:** Không tách các hàm `private` helper thành `self-call` có `activate` lồng bậc nhiều tầng; chỉ dùng `self-call` đơn (không lồng `activate`) cho các bước kiểm tra điều kiện/quy tắc nội bộ (kiểm tra ngày, trạng thái, trích xuất ID...).
   - **Đóng gói Service ngoài (Sub-service):** Khi `:Service` chính gọi sang một `:Service` khác (ví dụ `ContractService` gọi `InvoiceService`, `RoomService` gọi `RoomRiskScoringService` / `RoomAuditLogService`, `RoommateService` gọi `ConversationService`), chỉ vẽ 1 cặp lời gọi – trả về tới `:Service` đó theo đúng `public operation` trên DCD; **không** vẽ bung các Repository, Entity hay DTO nội bộ bên trong Service được gọi sang.
   - **Đóng gói tương tác bằng khung `ref`:** Dùng khung `ref over ... : TenLuongCon` (theo chuẩn trang 14 & 24 của `7B`) cho các luồng phụ lặp lại / bước chuẩn bị trước khi submit / tác vụ gửi thông báo (`GuiThongBaoKhachThue`, `TaiVaKiemTraAnhPhongTro`, `TimVaChonPhongTrenSan`) nhằm giới hạn phạm vi sơ đồ chính.
   - **Mọi lời gọi đồng bộ (`->`), `create` (`-->>`) và setter/cập nhật trên Entity đều phải có mũi tên Return (`-->`)** ghi rõ giá trị/biến trả về hoặc xác nhận thành công (ví dụ `đã gán ...`, `đã cập nhật ...`).

5. **Quy chuẩn Tạo mới (`create`), Đọc DB & Vòng lặp (`loop`):**
   - **Tạo đối tượng mới (ngoài vòng lặp):** Dùng `create participant` để **đặt hộp của đối tượng mới ở đúng độ cao lúc tạo**, với mũi tên nét đứt `-->>` `create(thamSo)` đi thẳng vào hộp đối tượng đó (theo chuẩn trang 9 & 16 của `7B`).
   - **Đối tượng xử lý trong `loop`:** Không đặt `create participant` bên trong `loop`; đặt lifeline trên hàng trên cùng theo ký pháp selector `ten[i]:ClassName` (ví dụ `item[i]:EntityName`) và dùng `-->> : create(thamSo)`.
   - **Đọc dữ liệu từ DB:** Repository trả trực tiếp đối tượng về Service bằng mũi tên Return (`-->`), **không** vẽ bước Repository gọi constructor của Entity; thực thể có sẵn lấy từ DB (nếu cần cập nhật) đặt sẵn lifeline trên hàng trên cùng.
   - **DTO trả về cuối luồng:** Chỉ gọi trực tiếp `fromEntity(...)` (hoặc hàm map tương ứng trong code) trên DTO phản hồi chính, **không** tách các bước gọi trung gian sang các DTO con bên trong.

6. **Định dạng PlantUML:**
   - Dùng `autonumber`, `skinparam style strictuml`, `skinparam sequenceMessageAlign center`.
   - Đảm bảo 100% cặp `activate` / `deactivate` cân bằng, không để dư thanh kích hoạt chưa đóng.