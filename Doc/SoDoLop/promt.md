Hãy vẽ Class Diagram Backend (PlantUML `@startuml`) cho module **[TÊN MODULE]** theo đúng mã nguồn Java thực tế và tạo cấu trúc thư mục đầu ra tại `Doc/SoDoLop/<ten_module>/` (gồm 1 file `.puml` và 1 file spec `.md` mô tả đơn giản), tuân thủ nghiêm ngặt các quy chuẩn sau:

1. **Cấu trúc thư mục & Đầu ra:**
   - Mỗi sơ đồ lớp tạo 1 thư mục riêng: `Doc/SoDoLop/<ten_module>/`.
   - Bên trong gồm đúng 2 file:
     - `class_diagram_<ten_module>.puml`: mã nguồn PlantUML biểu đồ lớp.
     - `spec_<ten_module>.md`: tài liệu spec đơn giản, ngắn gọn dùng để chèn vào báo cáo Word (gồm 1 đoạn giới thiệu ngắn, 1 bảng liệt kê tên lớp theo tầng kèm mô tả ngắn gọn vai trò từng lớp, và vài dòng tóm tắt các quan hệ chính).

2. **Phạm vi & Cấu trúc gói:**
   - Chỉ vẽ Backend, không vẽ Frontend.
   - Chỉ lấy các class/interface thực sự liên quan trong module **[TÊN MODULE]**, không thêm class thừa (bỏ `BaseEntity`, `PagingRequest`, `SecurityUtils`, `BaseException`, các lớp helper tĩnh). Nếu gọi sang module khác thì chỉ dừng ở giao diện `Service` và `DTO` trả về liên quan, không vẽ sâu vào nội bộ module kia.
   - Gom đúng 1 cấp `namespace` cho 5 tầng: `controller`, `dto`, `service`, `repository`, `entity` (dùng `skinparam packageStyle rectangle`).
   - Không vẽ khối `enum` (vẫn giữ nguyên kiểu dữ liệu enum trên thuộc tính).
   - Không dùng tên `*ServiceImpl`; chỉ dùng tên Service interface (`XService`), nhưng bên trong class Service phải liệt kê đầy đủ các thuộc tính dependency (`Repository` / `Service`) thuộc phạm vi module và đầy đủ phương thức công khai của module.
   - Không tự đặt alias giả (như `*Entity`); nếu trùng tên class giữa 2 tầng thì phân biệt bằng `namespace.ClassName` (ví dụ `service.ContractService` và `entity.ContractService`).
   - Không dùng stereotype `<<...>>`.

3. **Thuộc tính & Phương thức:**
   - Đọc trực tiếp từng file Java hiện tại trên đĩa để lấy chính xác và đầy đủ 100% thuộc tính (bao gồm thuộc tính kế thừa từ `BaseEntity` hoặc `PagingRequest` như `id`, `createdAt`, `updatedAt`, `page`, `size`, `sortBy`, `sortDirection`...), phương thức và đúng kiểu dữ liệu thực tế (`Double`, `BigDecimal`, `Long`, `LocalDate`, `Instant`...).
   - Chỉ ghi `- tênThuộcTính : KiểuDữLiệu`, tuyệt đối **không** gắn giá trị khởi tạo mặc định (`= 1`, `= 0`, `= ACTIVE`...).
   - Không dùng dòng `--` phân cách giữa thuộc tính và phương thức bên trong thân class/interface.
   - Kiểm tra xem trong phạm vi module có hàm/code nào dư thừa (không được gọi ở đâu) thì báo lại để xử lý đồng bộ trước khi hoàn thiện sơ đồ.

4. **Quy tắc đường nối:**
   - Tuyệt đối **cấm** dùng mũi tên (`-->`, `<--`, `..>`, `<..`, `<|..`, `<|--`, `--|>`) và **cấm** nét đứt (`..`). Chỉ dùng `--`, `*--`, `o--`.
   - **Không nối** `Repository ↔ Entity`, **không nối** `Controller ↔ DTO`, **không nối** `DTO ↔ Entity`.
   - Giữa các tầng khác nhau, **chỉ nối bằng Association (`--`)** theo đúng 4 cặp:
     - `Controller ↔ Service`
     - `Service ↔ Repository`
     - `Service ↔ Entity`: **chỉ nối khi `Service` trực tiếp khởi tạo `Entity` đó** (gọi `new` / `.builder()`), không nối các `Entity` chỉ đọc hoặc lấy tham chiếu.
     - `Service ↔ DTO`: chỉ nối với các DTO đầu vào/đầu ra chính (**Request cha, Response cha**) xuất hiện trong chữ ký phương thức của `Service` (các DTO con nối qua `DTO ↔ DTO`).
   - Trong cùng 1 tầng: được nối Association (`--`) cho `Service ↔ Service` và `DTO ↔ DTO` nếu có thuộc tính/thành phần tham chiếu lẫn nhau.
   - **Composition (`*--`)** và **Aggregation (`o--`)** **chỉ** dùng ở tầng Entity (`entity.*` với `entity.*`), bên cạnh Association (`--`) giữa các Entity với nhau.
   - Không ghi bội số (`1`, `0..1`, `0..*`) và không ghi nhãn chữ trên bất kỳ đường nối nào.

5. **Kiểm tra trước khi báo xong:**
   - Kiểm tra lại file `.puml` để chắc chắn không vi phạm bất kỳ ký hiệu cấm nào và khớp 100% với mã nguồn Java hiện tại.
