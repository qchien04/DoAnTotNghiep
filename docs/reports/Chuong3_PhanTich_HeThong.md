# CHƯƠNG 3: PHÂN TÍCH HỆ THỐNG

Chương này trình bày chi tiết kết quả phân tích hệ thống **Roomi** nhằm trả lời câu hỏi **"Hệ thống sẽ làm gì?"**, bao gồm: bảng yêu cầu chức năng và phi chức năng kèm cách đáp ứng trong thiết kế, hệ thống quy tắc nghiệp vụ, sơ đồ Use Case gắn trực tiếp với bảng đặc tả chi tiết ngay bên dưới từng sơ đồ, cùng bộ sơ đồ hành vi cho các nghiệp vụ cốt lõi.

---

## 3.1. Yêu cầu chức năng (Functional Requirements)

| Mã | Nhóm | Yêu cầu | Cách đáp ứng trong thiết kế |
| :--- | :--- | :--- | :--- |
| **FR-01** | Xác thực & Tài khoản | Cho phép khách vãng lai đăng ký tài khoản Khách thuê hoặc Chủ trọ bằng mã OTP 6 chữ số gửi qua email; chặn đăng ký tài khoản ADMIN từ cổng công khai. | Tách API gửi OTP và đăng ký; kiểm tra trùng email/tên đăng nhập, sinh mã OTP ngẫu nhiên lưu tạm trên RAM kèm thời hạn 180 giây, băm mật khẩu bằng BCrypt và từ chối vai trò quản trị. |
| **FR-02** | Xác thực & Tài khoản | Cho phép người dùng đăng nhập, tự động làm mới phiên khi hết hạn, đăng xuất phiên hiện tại hoặc đăng xuất khỏi toàn bộ thiết bị và khôi phục mật khẩu qua OTP. | Cấp phát cặp Access Token dạng JWT phi trạng thái và Refresh Token lưu CSDL kết hợp Cookie HttpOnly; áp dụng cơ chế xoay vòng và phát hiện tái sử dụng token để thu hồi toàn bộ phiên khi bất thường. |
| **FR-03** | Xác thực & Tài khoản | Cho phép người dùng xem, cập nhật hồ sơ cá nhân, thông tin ngân hàng nhận tiền và đổi mật khẩu. | Cung cấp màn hình hồ sơ cá nhân và API cập nhật an toàn; xác thực mật khẩu hiện tại trước khi băm và lưu mật khẩu mới. |
| **FR-04** | Thông báo & Tố cáo | Cho phép người dùng nhận thông báo nghiệp vụ theo ngữ cảnh, đánh dấu đã đọc, đồng thời gửi và theo dõi đơn báo cáo vi phạm chủ trọ kèm tối đa 5 ảnh bằng chứng. | Lưu bảng thông báo gắn thực thể liên quan; khi gửi tố cáo, hệ thống kiểm tra không tự tố cáo hoặc trùng đơn chờ xử lý, đồng thời chụp lại dữ liệu phòng tại thời điểm báo cáo để bảo toàn bằng chứng. |
| **FR-05** | Tìm kiếm công khai | Cho phép tìm kiếm phòng trọ công khai theo từ khóa, Tỉnh/Phường, khoảng giá/diện tích, tiện nghi và khoanh vùng đa bán kính trên bản đồ; xem ảnh phòng có đóng dấu bản quyền và hồ sơ uy tín chủ trọ. | Mã hóa 16 tiện nghi thành Bitmask và thực thi lọc bit AND kết hợp công thức Haversine ngay trong truy vấn SQL có phân trang; dùng Graphics2D vẽ Watermark động lên ảnh công khai và tải bản đồ qua Tile Server cục bộ. |
| **FR-06** | Tìm kiếm công khai | Cho phép tra cứu công khai danh sách tin tìm bạn ở ghép theo khu vực, mức giá chia sẻ, loại tin và thói quen sinh hoạt. | Cung cấp API tìm kiếm phân trang tại CSDL cho các bài đăng đang mở, tách biệt thông tin liên hệ chỉ hiển thị cho thành viên đã được duyệt. |
| **FR-07** | Hạ tầng & Kiểm duyệt | Cho phép chủ trọ nộp hồ sơ pháp lý xác minh quyền sở hữu hoặc ủy quyền nhà trọ và theo dõi trạng thái duyệt. | Lưu tệp minh chứng vào vùng lưu trữ riêng tư với mã khóa UUID chống truy cập trái phép và cập nhật luồng trạng thái hồ sơ xác minh của chủ trọ. |
| **FR-08** | Hạ tầng & Kiểm duyệt | Cung cấp Dashboard thống kê KPI vận hành cho chủ trọ; hỗ trợ quản lý Tòa nhà kèm tọa độ bản đồ và danh mục Dịch vụ tiện ích theo 4 phương thức tính phí. | Tổng hợp số liệu doanh thu, tỷ lệ lấp đầy, công nợ và hợp đồng sắp hết hạn ở tầng CSDL; chuẩn hóa dịch vụ theo 4 phương thức tính cước cố định hoặc theo chỉ số công tơ. |
| **FR-09** | Hạ tầng & Kiểm duyệt | Cho phép chủ trọ đăng, sửa, ẩn/hiện, xóa phòng trọ; tự động kiểm tra bản quyền ảnh và chấm điểm rủi ro tin đăng trước khi xuất bản. | Tính mã băm cảm nhận dHash 64-bit khi tải ảnh lên để đối soát khoảng cách Hamming với kho ảnh chủ trọ khác; chạy động cơ chấm điểm rủi ro văn bản và giá/cọc để tự động phân luồng kiểm duyệt và ghi nhật ký bất biến. |
| **FR-10** | Vận hành Chủ trọ | Cho phép quản lý hồ sơ khách thuê, tìm kiếm tài khoản để mời liên kết phòng, tạo hợp đồng mới, điều chỉnh phiên bản hợp đồng và thanh lý quyết toán cấn trừ cọc. | Hỗ trợ tạo hợp đồng chỉ gắn dịch vụ được chọn tường minh; khi điều chỉnh, đóng băng bản cũ sang trạng thái đã thay thế và sinh bản mới kế thừa khách thuê cùng chỉ số công tơ; khi thanh lý, tự động đối trừ tiền cọc và giải phóng phòng. |
| **FR-11** | Vận hành Chủ trọ | Cho phép lập hóa đơn định kỳ dạng nháp hoặc phát hành chính thức, điều chỉnh/hủy hóa đơn chưa thanh toán, xác nhận thu tiền/hoàn tiền và xử lý khiếu nại sự cố của khách. | Dùng bộ tính cước thống nhất theo phương thức dịch vụ để tính hóa đơn và cập nhật nối tiếp chỉ số công tơ; ghi nhận thanh toán từng phần hoặc toàn phần và gửi thông báo phản hồi khiếu nại tới khách thuê. |
| **FR-12** | Cổng Người thuê & Ở ghép | Cho phép người thuê phản hồi lời mời liên kết phòng, xem lịch sử phiên bản hợp đồng, xem hóa đơn và báo đã chuyển khoản, gửi khiếu nại sự cố, đăng tin ở ghép, duyệt ứng viên và chat nhóm thời gian thực. | Cung cấp luồng xác nhận liên kết phòng và báo chuyển khoản nhắc chủ trọ; kết nối STOMP over WebSocket có kiểm tra tư cách thành viên nhóm ở máy chủ và bộ lọc regex chặn số điện thoại, link mạng xã hội hoặc nội dung giục cọc ở giao diện. |
| **FR-13** | Quản trị hệ thống | Cho phép Quản trị viên xem thống kê toàn sàn, quản trị/khóa tài khoản người dùng, duyệt hồ sơ xác minh chủ trọ, kiểm duyệt phòng rủi ro và thi hành chế tài báo cáo vi phạm. | Bảo vệ toàn bộ API quản trị bằng phân quyền ADMIN; hiển thị chi tiết luật rủi ro, dòng thời gian lịch sử phòng và cho phép thi hành đồng bộ 4 chế tài xử lý vi phạm trong một giao dịch nguyên tử. |

---

## 3.2. Yêu cầu phi chức năng (Non-functional Requirements)

| Mã | Nhóm | Yêu cầu | Cách đáp ứng trong thiết kế |
| :--- | :--- | :--- | :--- |
| **NFR-01** | Bảo mật tài khoản | Mật khẩu người dùng không được lưu dạng văn bản thuần; phiên đăng nhập phải kiểm soát được nguy cơ đánh cắp token phát lại. | Băm mật khẩu một chiều bằng BCrypt; sử dụng Access Token JWT ký HMAC-SHA256 kết hợp Refresh Token Rotation và thu hồi toàn bộ phiên nếu phát hiện tái sử dụng token cũ. |
| **NFR-02** | Bảo mật OTP | Mã OTP phải khó dự đoán, chỉ dùng một lần, có thời hạn ngắn và chống tấn công gửi spam hoặc dò mã tự động. | Sinh mã 6 số bằng SecureRandom, lưu trong ConcurrentHashMap với TTL 180 giây, giới hạn tần suất gửi 60 giây/lần, khóa sau 5 lần nhập sai và tự động dọn bộ nhớ định kỳ mỗi 60 giây. |
| **NFR-03** | Bảo mật tài liệu | Ảnh giấy tờ pháp lý và ảnh gốc phòng trọ không được truy cập công khai trực tiếp qua đường dẫn tĩnh. | Cô lập tệp tại thư mục riêng tư ngoài web root, đổi tên thành UUID, kiểm tra chống Path Traversal và chỉ cấp luồng đọc cho ADMIN hoặc chủ sở hữu kèm header chống lưu cache. |
| **NFR-04** | Bảo vệ bản quyền ảnh | Ngăn chặn hành vi tải ảnh phòng của người khác để đăng tin giả mạo lừa đảo tiền cọc. | Đóng dấu bản quyền Watermark động bằng Graphics2D trên mọi ảnh công khai và đối soát trùng lặp ảnh giữa các chủ trọ qua thuật toán dHash 64-bit kết hợp khoảng cách Hamming. |
| **NFR-05** | Kiểm soát truy cập | Người dùng chỉ được phép thực hiện đúng chức năng theo vai trò và chỉ được thao tác trên dữ liệu thuộc quyền sở hữu của mình. | Áp dụng phân quyền hai lớp: kiểm tra vai trò và định danh từ SecurityContext ở Backend kết hợp bảo vệ tuyến trang ở Frontend, không tin cậy ID truyền từ Client. |
| **NFR-06** | Toàn vẹn giao dịch | Các nghiệp vụ cập nhật nhiều bảng dữ liệu cùng lúc không được phép rơi vào trạng thái ghi nửa chừng khi xảy ra lỗi. | Bọc toàn bộ các xử lý đa bảng trong giao dịch ACID ở tầng Service để tự động hoàn tác khi có ngoại lệ phát sinh. |
| **NFR-07** | Hiệu năng & Mở rộng | Tìm kiếm phòng trọ đa điều kiện và hiển thị bản đồ số phải phản hồi nhanh, không tải toàn bộ dữ liệu về bộ nhớ ứng dụng để lọc. | Thực thi lọc, sắp xếp và phân trang trực tiếp tại CSDL; tách biệt truy vấn đếm tổng bản ghi khi kết nối bảng; dùng phép toán bit AND cho tiện nghi, công thức Haversine cho bán kính bản đồ và Tile Server cục bộ cache-aside. |
| **NFR-08** | Truy vết & Kiểm toán | Mọi thay đổi quan trọng về phòng trọ, điều khoản hợp đồng và chứng cứ tố cáo phải được lưu vết bất biến phục vụ đối soát. | Lưu nhật ký kiểm toán phòng trọ theo thời gian, đóng băng các phiên bản hợp đồng cũ sang trạng thái đã thay thế và chụp lưu ngữ cảnh phòng tại thời điểm gửi báo cáo vi phạm. |

---

## 3.3. Quy tắc nghiệp vụ (Business Rules)

| Mã | Phân hệ | Quy tắc nghiệp vụ |
| :--- | :--- | :--- |
| **BR-01** | Tài khoản & OTP | Mỗi địa chỉ email và tên đăng nhập chỉ thuộc về một tài khoản duy nhất. Tự đăng ký công khai chỉ chấp nhận vai trò Khách thuê hoặc Chủ trọ, nghiêm cấm khởi tạo tài khoản ADMIN. |
| **BR-02** | OTP Email | Mã OTP có thời hạn 180 giây, khoảng cách tối thiểu giữa hai lần gửi cho cùng email là 60 giây, tối đa 5 lần nhập sai; vượt ngưỡng mã bị hủy và phải yêu cầu mã mới. |
| **BR-03** | Xác minh chủ trọ | Hồ sơ xác minh phải chọn loại giấy tờ sở hữu hoặc ủy quyền và đính kèm tối thiểu 1 ảnh hợp lệ. Quản trị viên từ chối bắt buộc nhập lý do; khi phê duyệt, hệ thống tự động cấp huy hiệu Chủ trọ đã xác minh. |
| **BR-04** | Tin đăng phòng | Tên phòng không trùng trong cùng tòa nhà hoặc cùng danh sách phòng độc lập của chủ trọ. Giá thuê và diện tích lớn hơn 0, tiền cọc không âm, sức chứa tối thiểu 1 người. Tin công khai bắt buộc có tối thiểu 3 ảnh thực tế. |
| **BR-05** | Chấm điểm rủi ro | Tổng điểm rủi ro cộng dồn theo trọng số: SĐT (+25), Liên kết mạng xã hội hoặc chat ngoài (+30), Số tài khoản hoặc cụm từ giục cọc (+40), Giá thuê dưới 500.000 VNĐ (+30), Tiền cọc lớn hơn 3 lần giá thuê (+20), Tiền cọc bằng 0 (+10). |
| **BR-06** | Bản quyền ảnh dHash | Đối soát mã dHash 64-bit với ảnh của các chủ trọ khác; nếu khoảng cách Hamming nhỏ hơn hoặc bằng 8, kết luận sao chép ảnh trái phép, gán 100 điểm rủi ro và khóa tin đăng. |
| **BR-07** | Phân luồng kiểm duyệt | Ưu tiên khóa bản quyền ảnh trước; nếu không vi phạm ảnh: điểm lớn hơn 60 tự động từ chối; điểm từ 30 đến 60 tạm ẩn chờ Quản trị viên xét duyệt; điểm dưới 30 tự động phê duyệt. Phòng bị khóa bản quyền bị chặn chỉnh sửa cho đến khi ADMIN mở khóa. |
| **BR-08** | Xóa phòng trọ | Không được xóa phòng nếu phòng đã từng phát sinh hợp đồng, đang có đơn tố cáo chờ xử lý hoặc từng bị xử lý ẩn phòng/khóa tài khoản. |
| **BR-09** | Hợp đồng & Dịch vụ | Một phòng tại một thời điểm chỉ có tối đa 1 hợp đồng đang hiệu lực. Khi tạo hợp đồng, chỉ gắn các dịch vụ được chủ trọ chọn tường minh, không tự ý sao chép toàn bộ dịch vụ từ phòng. |
| **BR-10** | Phiên bản hợp đồng | Chỉ được điều chỉnh từ hợp đồng đang hiệu lực; bản cũ chuyển sang trạng thái Đã thay thế và đóng băng, bản mới tăng số phiên bản, kế thừa khách thuê, lời mời chờ xác nhận và chỉ số công tơ gần nhất. |
| **BR-11** | Tính cước hóa đơn | Mỗi kỳ cước cho cùng chuỗi hợp đồng chỉ tồn tại tối đa 1 hóa đơn định kỳ chưa bị hủy. Dịch vụ tính theo công tơ bắt buộc chỉ số mới lớn hơn hoặc bằng chỉ số cũ và chỉ cập nhật chỉ số mới vào hợp đồng khi phát hành chính thức. |
| **BR-12** | Thanh lý hợp đồng | Chặn thanh lý nếu chuỗi hợp đồng vẫn còn hóa đơn chưa hoàn tất. Hóa đơn thanh lý tự động đối trừ tiền cọc: dư cọc chuyển trạng thái hoàn tiền, vừa đủ tự động tất toán, thiếu chuyển thanh toán một phần hoặc chờ thu thêm; đồng thời đưa phòng về Còn trống với số người ở bằng 0. |
| **BR-13** | Ở ghép & Chat nhóm | Chỉ tác giả bài đăng hoặc ứng viên đã được duyệt mới được tham gia nhóm chat. Khi số thành viên đạt tối đa, bài đăng tự đóng; tin quá hạn 30 ngày tự động đóng bởi tác vụ định kỳ. Tin nhắn chứa SĐT, link mạng xã hội, số tài khoản hoặc từ khóa giục cọc bị chặn trước khi phát. |
| **BR-14** | Báo cáo vi phạm | Không tự báo cáo chính mình, không báo cáo tài khoản ADMIN, không gửi trùng đơn chờ xử lý cho cùng chủ trọ, mỗi đơn tối đa 5 ảnh bằng chứng. Khi ADMIN khóa vĩnh viễn tài khoản chủ trọ, hệ thống thu hồi mọi phiên đăng nhập, ẩn toàn bộ phòng của chủ trọ và tự động đóng các đơn chờ xử lý liên quan. |

---

## 3.4. Sơ đồ Use Case và Đặc tả các Use Case quan trọng

### 3.4.1. Sơ đồ Use Case tổng quát toàn hệ thống

Hệ thống **Roomi** gồm 5 tác nhân người dùng có quan hệ kế thừa (`Guest` là tác nhân cơ sở; `User` kế thừa `Guest`; `Tenant`, `Landlord`, `Admin` kế thừa `User`) cùng 2 tác nhân hệ thống phụ trợ (`Email System`, `Auto Moderation Engine`).

```mermaid
flowchart LR
    Guest["Guest"]
    User["User"]
    Tenant["Tenant"]
    Landlord["Landlord"]
    Admin["Admin"]

    User -. "extends" .-> Guest
    Tenant -. "extends" .-> User
    Landlord -. "extends" .-> User
    Admin -. "extends" .-> User

    subgraph RoomiSystem["Roomi Boarding House & Roommate System"]
        direction TB
        subgraph SubAuth["1. Authentication & Account"]
            UC_G1(["Register with OTP"])
            UC_G2(["Login & Reset Password"])
            UC_U1(["Manage Profile & Password"])
            UC_U2(["View Notifications"])
            UC_U3(["Submit Violation Report"])
        end
        subgraph SubPublic["2. Public Search & Discovery"]
            UC_P1(["Search Public Rooms"])
            UC_P2(["View Room & Landlord Info"])
            UC_P3(["Search Roommate Posts"])
        end
        subgraph SubTenant["3. Tenant Portal & Roommate"]
            UC_T1(["Respond to Room Link"])
            UC_T2(["View Contracts & Invoices"])
            UC_T3(["Confirm Bank Transfer"])
            UC_T4(["Submit Complaints"])
            UC_T5(["Manage Roommate & Applications"])
            UC_T6(["Real-time Group Chat"])
        end
        subgraph SubLandlord["4. Landlord Operations"]
            UC_L1(["Submit Landlord Verification"])
            UC_L2(["View Landlord Dashboard"])
            UC_L3(["Manage Buildings & Services"])
            UC_L4(["Manage Rooms"])
            UC_L5(["Manage Tenants & Invitations"])
            UC_L6(["Manage Rental Contracts"])
            UC_L7(["Manage Invoices & Payments"])
            UC_L8(["Handle Tenant Complaints"])
        end
        subgraph SubAdmin["5. Administration & Moderation"]
            UC_A1(["View Platform Analytics"])
            UC_A2(["Manage Users"])
            UC_A3(["Review Landlord Verification"])
            UC_A4(["Moderate Risky Rooms"])
            UC_A5(["Handle Violation Reports"])
        end
    end

    EmailSys["Email System"]
    ModSys["Auto Moderation Engine"]

    Guest --> UC_G1
    Guest --> UC_G2
    Guest --> UC_P1
    Guest --> UC_P2
    Guest --> UC_P3

    User --> UC_U1
    User --> UC_U2
    User --> UC_U3

    Tenant --> UC_T1
    Tenant --> UC_T2
    Tenant --> UC_T3
    Tenant --> UC_T4
    Tenant --> UC_T5
    Tenant --> UC_T6

    Landlord --> UC_L1
    Landlord --> UC_L2
    Landlord --> UC_L3
    Landlord --> UC_L4
    Landlord --> UC_L5
    Landlord --> UC_L6
    Landlord --> UC_L7
    Landlord --> UC_L8

    Admin --> UC_A1
    Admin --> UC_A2
    Admin --> UC_A3
    Admin --> UC_A4
    Admin --> UC_A5

    UC_G1 --> EmailSys
    UC_G2 --> EmailSys
    UC_L4 --> ModSys
```

*Hình 3.1: Sơ đồ Use Case tổng quát toàn hệ thống Roomi*

**Hướng dẫn vẽ trên Visual Paradigm AI Diagram Generator (`Use Case Diagram`)**:
```text
Draw a clean, high-level Overview Use Case Diagram in English for "Roomi Boarding House Management & Roommate Matching System".

1. Actors & Generalization:
- Primary Actors (left side):
  * Guest (base actor)
  * User --|> Guest (Generalization)
  * Tenant --|> User (Generalization)
  * Landlord --|> User (Generalization)
  * Admin --|> User (Generalization)
- Secondary System Actors (right side):
  * Email System
  * Auto Moderation Engine

2. System Boundary: "Roomi System" containing 5 subsystems / packages with one concise Use Case per action:
- Package "Authentication & Account":
  * Register with OTP (Guest, connected to Email System)
  * Login & Reset Password (Guest, connected to Email System)
  * Manage Profile & Password (User)
  * View Notifications (User)
  * Submit Violation Report (User)
- Package "Public Search & Discovery":
  * Search Public Rooms (Guest)
  * View Room & Landlord Info (Guest)
  * Search Roommate Posts (Guest)
- Package "Tenant Portal & Roommate":
  * Respond to Room Link (Tenant)
  * View Contracts & Invoices (Tenant)
  * Confirm Bank Transfer (Tenant)
  * Submit Complaints (Tenant)
  * Manage Roommate & Applications (Tenant)
  * Real-time Group Chat (Tenant)
- Package "Landlord Operations":
  * Submit Landlord Verification (Landlord)
  * View Landlord Dashboard (Landlord)
  * Manage Buildings & Services (Landlord)
  * Manage Rooms (Landlord, connected to Auto Moderation Engine)
  * Manage Tenants & Invitations (Landlord)
  * Manage Rental Contracts (Landlord)
  * Manage Invoices & Payments (Landlord)
  * Handle Tenant Complaints (Landlord)
- Package "Administration & Moderation":
  * View Platform Analytics (Admin)
  * Manage Users (Admin)
  * Review Landlord Verification (Admin)
  * Moderate Risky Rooms (Admin)
  * Handle Violation Reports (Admin)
```

---

### 3.4.2. Sơ đồ Use Case và Đặc tả phân hệ Xác thực, Tìm kiếm công khai và Báo cáo vi phạm

```mermaid
flowchart LR
    Guest["Guest"]
    User["User"]
    Mail["Email System"]

    subgraph AuthPublicModule["Authentication, Public Search & Violation Report"]
        UC1(["Register with OTP"])
        UC1a(["Send OTP via Email"])
        UC2(["Login & Refresh Session"])
        UC3(["Reset Password via OTP"])
        UC4(["Manage Profile & Change Password"])
        UC5(["Search Public Rooms"])
        UC5a(["Filter by Map Radius & Bitmask Amenities"])
        UC6(["View Room Detail & Watermarked Images"])
        UC7(["View Landlord Profile & Trust Badges"])
        UC8(["Submit Violation Report"])
        UC8a(["Attach Evidence & Capture Room Snapshot"])
    end

    Guest --> UC1
    Guest --> UC2
    Guest --> UC3
    Guest --> UC5
    Guest --> UC6
    Guest --> UC7
    UC1 -. "include" .-> UC1a
    UC3 -. "include" .-> UC1a
    UC1a --> Mail
    UC5 -. "include" .-> UC5a

    User --> UC4
    User --> UC8
    UC8 -. "include" .-> UC8a
```

*Hình 3.2: Sơ đồ Use Case phân hệ Xác thực, Tìm kiếm công khai và Báo cáo vi phạm*

**Hướng dẫn vẽ trên Visual Paradigm AI Diagram Generator (`Use Case Diagram`)**:
```text
Draw a detailed Use Case Diagram in English for the "Authentication, Public Search & Violation Report" subsystem of Roomi.

Actors: Guest, User (inherits from Guest), Email System.

Use Cases and Relationships:
- Guest:
  * Register with OTP (<<include>> Send OTP via Email)
  * Login & Refresh Session
  * Reset Password via OTP (<<include>> Send OTP via Email)
  * Search Public Rooms (<<include>> Filter by Map Radius & Bitmask Amenities)
  * View Room Detail & Watermarked Images
  * View Landlord Profile & Trust Badges
- Email System interacts with Send OTP via Email.
- User:
  * Manage Profile & Change Password
  * View Notifications
  * Submit Violation Report (<<include>> Attach Evidence & Capture Room Snapshot)
```

#### Đặc tả chi tiết các Use Case trong phân hệ

##### 1. Chức năng đăng ký tài khoản và xác thực OTP

- **Use case**: Register with OTP (Đăng ký tài khoản và xác thực OTP)
- **Actor**: Khách vãng lai, Hệ thống Email
- **Tiền điều kiện**: Người dùng chưa đăng nhập; địa chỉ email và tên đăng nhập dự kiến chưa tồn tại trong hệ thống.
- **Hậu điều kiện**: Tài khoản mới được khởi tạo ở trạng thái Hoạt động, mật khẩu được mã hóa một chiều và mã OTP đã sử dụng bị xóa khỏi bộ nhớ tạm.
- **Kịch bản chính**:
  1. Khách vãng lai truy cập màn hình 'Đăng ký tài khoản' trên ứng dụng.
  2. Hệ thống hiển thị biểu mẫu đăng ký gồm các thành phần:
  - Vai trò đăng ký: Lựa chọn 'Người thuê trọ' hoặc 'Chủ trọ'.
  - Họ và tên: Ô nhập văn bản, ví dụ 'Nguyễn Minh Tuấn' (bắt buộc).
  - Tên đăng nhập: Ô nhập văn bản không dấu, ví dụ 'tuannm2026' (bắt buộc).
  - Số điện thoại: Ô nhập 10 chữ số, ví dụ '0912345678' (bắt buộc).
  - Email: Ô nhập địa chỉ email kèm nút 'Gửi mã OTP', ví dụ 'tuannm@gmail.com' (bắt buộc).
  - Mã xác thực OTP: Ô nhập 6 chữ số (bắt buộc).
  - Mật khẩu và Xác nhận mật khẩu: Ô nhập mật khẩu tối thiểu 6 ký tự.
  - Nút 'Đăng ký'.
  3. Người dùng điền thông tin cá nhân, nhập email 'tuannm@gmail.com' và bấm nút 'Gửi mã OTP'.
  4. Hệ thống kiểm tra email chưa tồn tại và khoảng cách từ lần gửi gần nhất đạt tối thiểu 60 giây; sinh mã OTP 6 chữ số ngẫu nhiên, lưu tạm trong bộ nhớ với thời hạn 180 giây và gửi email tới người dùng; giao diện hiển thị đồng hồ đếm ngược 60 giây.
  5. Người dùng kiểm tra hộp thư, nhập mã OTP 6 số nhận được và bấm nút 'Đăng ký'.
  6. Hệ thống kiểm tra tên đăng nhập và email chưa bị trùng, chặn tạo tài khoản quản trị ADMIN từ cổng công khai, đồng thời đối chiếu mã OTP hợp lệ, còn hạn 180 giây và chưa vượt quá 5 lần thử sai.
  7. Hệ thống băm mật khẩu, lưu tài khoản mới ở trạng thái Hoạt động, xóa mã OTP khỏi bộ nhớ tạm, thông báo 'Đăng ký tài khoản thành công!' và chuyển sang trang Đăng nhập.
- **Ngoại lệ**:
  - 4. Email đã tồn tại trên hệ thống, hệ thống từ chối gửi OTP và thông báo email đã được sử dụng.
  - 4. Người dùng bấm gửi lại OTP trước khi hết 60 giây chờ, hệ thống từ chối và yêu cầu chờ đủ 60 giây.
  - 6. Mã OTP sai hoặc hết hạn 180 giây: Hệ thống tăng bộ đếm lần thử; nếu nhập sai quá 5 lần sẽ hủy mã OTP và yêu cầu xin mã mới.
  - 6. Tên đăng nhập đã tồn tại hoặc cố tình gửi yêu cầu tạo tài khoản ADMIN, hệ thống từ chối tạo tài khoản.

##### 2. Chức năng tìm kiếm phòng trọ đa điều kiện và bản đồ bán kính

- **Use case**: Search Public Rooms (Tìm kiếm phòng trọ đa điều kiện theo bản đồ bán kính)
- **Actor**: Khách vãng lai, Người dùng
- **Tiền điều kiện**: Không yêu cầu đăng nhập; dữ liệu phòng trọ công khai đã được lưu trong hệ thống.
- **Hậu điều kiện**: Danh sách phòng trọ phù hợp được lọc, sắp xếp và phân trang trực tiếp tại cơ sở dữ liệu, hiển thị đồng bộ trên danh sách thẻ và bản đồ số.
- **Kịch bản chính**:
  1. Người dùng truy cập trang 'Tìm phòng trọ' từ thanh điều hướng.
  2. Hệ thống tải nền bản đồ số qua máy chủ bản đồ cục bộ và hiển thị giao diện tìm kiếm gồm:
  - Thanh tìm kiếm từ khóa theo tên phòng, tên tòa nhà hoặc địa chỉ chi tiết.
  - Bộ lọc hành chính và thuộc tính: Tỉnh/Thành phố, Phường/Xã, Khoảng giá thuê, Khoảng diện tích, danh sách 16 tiện nghi phòng.
  - Công cụ khoanh vùng bản đồ cho phép chấm nhiều tâm điểm và kéo bán kính tìm kiếm.
  - Tùy chọn sắp xếp và phân trang kết quả.
  3. Người dùng chọn Tỉnh/TP 'Thành phố Hà Nội', khoảng giá từ 2.500.000 đ đến 4.500.000 đ, chọn tiện nghi 'Điều hòa', 'Nóng lạnh', 'Vệ sinh khép kín' và khoanh 1 vùng bán kính 3.000m quanh ĐH Bách Khoa Hà Nội rồi bấm 'Tìm kiếm'.
  4. Hệ thống mã hóa danh sách tiện nghi thành giá trị Bitmask và thực thi truy vấn cơ sở dữ liệu lọc các phòng đang còn trống, hiển thị công khai, chủ trọ đang hoạt động, khớp toàn bộ tiện nghi bằng phép toán bit AND và thỏa mãn khoảng cách Haversine nhỏ hơn hoặc bằng 3.000m.
  5. Hệ thống giải mã tiện nghi thành tên tiếng Việt và hiển thị danh sách kết quả phân trang:

  | Mã phòng | Tên phòng & Tòa nhà | Khu vực | Diện tích | Giá thuê | Tiện nghi nổi bật | Xác minh chủ trọ |
  | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
  | #101 | Phòng 101 (Ánh Dương) | Cầu Giấy, Hà Nội | 25 m² | 3.500.000 đ | Điều hòa, Nóng lạnh, Vệ sinh khép kín | Đã xác minh |
  | #102 | Phòng 102 (Ánh Dương) | Cầu Giấy, Hà Nội | 28 m² | 3.800.000 đ | Điều hòa, Nóng lạnh, Ban công | Đã xác minh |
  | #205 | Phòng 205 (Độc lập) | Hai Bà Trưng, Hà Nội | 24 m² | 3.200.000 đ | Điều hòa, Nóng lạnh, Wi-Fi | Chưa xác minh |

  6. Người dùng bấm vào phòng bất kỳ để xem chi tiết thông tin, vị trí bản đồ và bộ ảnh đã được đóng dấu bản quyền.
- **Ngoại lệ**:
  - 3. Khoảng giá hoặc diện tích tối thiểu lớn hơn giá trị tối đa, hệ thống cảnh báo lỗi đầu vào và không gửi truy vấn.
  - 4. Không có phòng trọ nào thỏa mãn đồng thời các điều kiện lọc và vùng bán kính đã chọn, hệ thống hiển thị trạng thái trống kèm nút 'Đặt lại bộ lọc'.

##### 3. Chức năng gửi đơn báo cáo vi phạm chủ trọ

- **Use case**: Submit Violation Report (Gửi đơn báo cáo vi phạm chủ trọ)
- **Actor**: Người thuê, Chủ trọ
- **Tiền điều kiện**: Người gửi đã đăng nhập; tài khoản bị tố cáo tồn tại, không phải chính người gửi và không phải tài khoản ADMIN.
- **Hậu điều kiện**: Đơn tố cáo được lưu ở trạng thái Chờ xử lý kèm ảnh bằng chứng và bản chụp ngữ cảnh phòng tại thời điểm gửi.
- **Kịch bản chính**:
  1. Người dùng bấm 'Báo xấu chủ trọ' trên trang chi tiết phòng trọ hoặc bấm 'Gửi tố cáo vi phạm mới' tại trang Lịch sử báo cáo.
  2. Hệ thống hiển thị biểu mẫu tố cáo gồm: Đối tượng bị tố cáo, Phòng liên quan, Loại vi phạm (Lừa đảo đặt cọc, Thông tin sai sự thật, Quấy rối, Khác), Mô tả chi tiết và khu vực tải tối đa 5 ảnh bằng chứng.
  3. Người dùng chọn loại vi phạm 'Lừa đảo đặt cọc', nhập mô tả hành vi, đính kèm 2 ảnh chụp màn hình bằng chứng và bấm 'Gửi báo cáo'.
  4. Hệ thống kiểm tra người dùng không tự tố cáo chính mình, không tố cáo tài khoản ADMIN, không có đơn đang chờ xử lý khác đối với cùng chủ trọ, và phòng đính kèm thuộc quyền sở hữu của chủ trọ bị tố cáo.
  5. Hệ thống chụp lại dữ liệu phòng tại thời điểm gửi để bảo toàn bằng chứng, sinh mã đơn dạng BCxxxxxx và lưu đơn ở trạng thái Chờ xử lý.
- **Ngoại lệ**:
  - 3. Số lượng ảnh bằng chứng vượt quá 5 tệp, hệ thống cảnh báo vượt giới hạn tệp đính kèm.
  - 4. Người dùng tự báo cáo chính mình hoặc báo cáo tài khoản ADMIN, hệ thống từ chối.
  - 4. Người dùng đã gửi một đơn tố cáo chủ trọ này và đơn đó vẫn đang chờ xử lý, hệ thống chặn gửi trùng lặp.

---

### 3.4.3. Sơ đồ Use Case và Đặc tả phân hệ Chủ trọ

```mermaid
flowchart LR
    Landlord["Landlord"]
    ModSys["Auto Moderation Engine"]

    subgraph LandlordModule["Landlord Operations & Management Subsystem"]
        UC_V(["Submit Landlord Verification"])
        UC_D(["View Landlord Dashboard"])
        UC_B(["Manage Buildings"])
        UC_S(["Manage Utility Services"])
        UC_R(["Add & Update Room"])
        UC_R1(["Compute dHash & Apply Watermark"])
        UC_R2(["Evaluate Risk Score & Check Image Copyright"])
        UC_T(["Manage Tenants"])
        UC_TL(["Invite & Cancel Tenant User Link"])
        UC_C1(["Create Rental Contract"])
        UC_C2(["Amend Contract Version"])
        UC_C3(["Terminate Contract & Check-out"])
        UC_I1(["Create Monthly Invoice"])
        UC_I2(["Confirm Invoice Payment & Refund"])
        UC_CP(["Handle Tenant Complaints"])
    end

    Landlord --> UC_V
    Landlord --> UC_D
    Landlord --> UC_B
    Landlord --> UC_S
    Landlord --> UC_R
    UC_R -. "include" .-> UC_R1
    UC_R -. "include" .-> UC_R2
    UC_R2 --> ModSys

    Landlord --> UC_T
    UC_T -. "extend" .-> UC_TL
    Landlord --> UC_C1
    Landlord --> UC_C2
    Landlord --> UC_C3
    Landlord --> UC_I1
    Landlord --> UC_I2
    Landlord --> UC_CP
```

*Hình 3.3: Sơ đồ Use Case phân hệ Chủ trọ (Hạ tầng, Kiểm duyệt, Hợp đồng, Hóa đơn và Khiếu nại)*

**Hướng dẫn vẽ trên Visual Paradigm AI Diagram Generator (`Use Case Diagram`)**:
```text
Draw a Use Case Diagram in English for the "Landlord Operations & Management" subsystem of Roomi.

Actors: Landlord, Auto Moderation Engine.

Use Cases and Relationships:
- Landlord:
  * Submit Landlord Verification
  * View Landlord Dashboard
  * Manage Buildings (View, Add, Update, Delete)
  * Manage Utility Services
  * Add & Update Room (<<include>> Compute dHash & Apply Watermark; <<include>> Evaluate Risk Score & Check Image Copyright)
  * Manage Tenants (<<extend>> Invite & Cancel Tenant User Link)
  * Create Rental Contract
  * Amend Contract Version
  * Terminate Contract & Check-out
  * Create Monthly Invoice (<<extend>> Update / Cancel Invoice)
  * Confirm Invoice Payment & Refund
  * Handle Tenant Complaints
- Auto Moderation Engine interacts with Evaluate Risk Score & Check Image Copyright.
```

#### Đặc tả chi tiết các Use Case trong phân hệ

##### 4. Chức năng nộp hồ sơ xác minh giấy tờ nhà của chủ trọ

- **Use case**: Submit Landlord Verification (Nộp hồ sơ xác minh chủ trọ)
- **Actor**: Chủ trọ
- **Tiền điều kiện**: Người dùng đã đăng nhập với vai trò Chủ trọ; có ít nhất 1 ảnh giấy tờ pháp lý hợp lệ.
- **Hậu điều kiện**: Ảnh giấy tờ được lưu tại vùng lưu trữ riêng tư, hồ sơ xác minh được tạo ở trạng thái Chờ duyệt và tài khoản cập nhật trạng thái xác minh tương ứng.
- **Kịch bản chính**:
  1. Chủ trọ mở mục 'Xác minh chủ trọ' từ menu tài khoản hoặc thông báo nhắc xác minh.
  2. Hệ thống tải trạng thái xác minh gần nhất và hiển thị biểu mẫu nộp hồ sơ gồm:
  - Loại giấy tờ pháp lý: Giấy chứng nhận quyền sở hữu nhà/đất hoặc Hợp đồng ủy quyền quản lý/cho thuê.
  - Địa chỉ bất động sản: Ô nhập văn bản, ví dụ 'Số 12 Ngõ 80 Cầu Giấy, Hà Nội' (bắt buộc).
  - Số hiệu giấy tờ: Ô nhập mã giấy tờ, ví dụ 'CN-2026-00891' (bắt buộc).
  - Ghi chú bổ sung và khu vực tải lên tối thiểu 1 ảnh minh chứng.
  - Nút 'Gửi hồ sơ xác minh'.
  3. Chủ trọ chọn loại giấy tờ 'Giấy chứng nhận quyền sở hữu nhà/đất', điền địa chỉ bất động sản, số hiệu giấy tờ và tải lên 2 ảnh chụp giấy tờ.
  4. Chủ trọ bấm nút 'Gửi hồ sơ xác minh'.
  5. Hệ thống kiểm tra định dạng tệp, dung lượng và tính an toàn đường dẫn chống tấn công Path Traversal; lưu từng ảnh vào kho lưu trữ riêng tư với mã khóa UUID duy nhất.
  6. Hệ thống khởi tạo hồ sơ trạng thái Chờ duyệt, xóa lý do từ chối cũ nếu có, cập nhật trạng thái xác minh của chủ trọ và thông báo nộp hồ sơ thành công.
- **Ngoại lệ**:
  - 3. Tệp tải lên sai định dạng ảnh hoặc vượt quá dung lượng cho phép, hệ thống từ chối tiếp nhận tệp.
  - 4. Chủ trọ chưa đính kèm ảnh nào hoặc để trống thông tin bắt buộc, hệ thống chặn gửi và yêu cầu bổ sung tối thiểu 1 ảnh giấy tờ.

##### 5. Chức năng thêm phòng trọ mới và Kiểm duyệt tự động đa lớp

- **Use case**: Add Room & Auto Moderation (Thêm phòng trọ mới và Kiểm duyệt tự động)
- **Actor**: Chủ trọ, Bộ kiểm duyệt tự động
- **Tiền điều kiện**: Chủ trọ đã đăng nhập vào hệ thống với vai trò Chủ trọ.
- **Hậu điều kiện**: Phòng trọ mới, danh sách ảnh kèm mã băm dHash và Watermark, mặt nạ tiện nghi và nhật ký kiểm toán được lưu; tin đăng được phân luồng vào 1 trong 4 trạng thái kiểm duyệt.
- **Kịch bản chính**:
  1. Tại trang 'Quản lý phòng trọ', chủ trọ bấm nút 'Thêm phòng mới'.
  2. Hệ thống hiển thị biểu mẫu tạo phòng mới gồm các thành phần:
  - Tòa nhà trực thuộc: Chọn tòa nhà sở hữu để tự động kế thừa địa chỉ/tọa độ, hoặc chọn Phòng độc lập.
  - Tên phòng, Tầng, Diện tích, Giá thuê niêm yết, Tiền cọc tiêu chuẩn, Sức chứa tối đa, Mức độ nội thất.
  - Tiện nghi phòng: Danh sách tích chọn từ 16 tiện ích chuẩn hóa.
  - Khu vực tải ảnh phòng trọ: Yêu cầu tối thiểu 3 ảnh nếu bật hiển thị công khai.
  - Mô tả chi tiết phòng trọ và Nút bật/tắt hiển thị công khai.
  - Nút 'Hủy' và nút 'Tạo phòng'.
  3. Chủ trọ tải lên 3 ảnh thực tế của phòng. Ngay khi tải ảnh, hệ thống lưu ảnh gốc vào kho riêng tư, tính mã băm cảm nhận dHash 64-bit, gắn Watermark lên bản xem công khai và cảnh báo sớm nếu phát hiện ảnh trùng với chủ trọ khác.
  4. Chủ trọ chọn Tòa nhà Ánh Dương, nhập Tên phòng 'Phòng 302', Tầng 3, Diện tích 28 m², Giá thuê 3.900.000 đ, Tiền cọc 3.900.000 đ, Sức chứa 2 người, chọn tiện nghi 'Điều hòa', 'Nóng lạnh', 'Giường nệm', nhập mô tả hợp lệ và bấm 'Tạo phòng'.
  5. Hệ thống kiểm tra tên phòng không trùng trong cùng tòa nhà, giá thuê và diện tích lớn hơn 0, đủ tối thiểu 3 ảnh công khai và kích hoạt Bộ kiểm duyệt tự động:
  - Quét nội dung văn bản phát hiện SĐT (+25đ), liên kết mạng xã hội hoặc mời chat ngoài sàn (+30đ), số tài khoản ngân hàng hoặc từ khóa giục chuyển cọc (+40đ).
  - Kiểm tra bất thường giá thuê dưới 500.000 đ (+30đ), tiền cọc vượt quá 3 lần giá thuê (+20đ), hoặc tiền cọc bằng 0 (+10đ).
  - Tính khoảng cách Hamming giữa dHash các ảnh tải lên với kho ảnh của các chủ trọ khác.
  6. Tổng điểm rủi ro nhỏ hơn 30 và không trùng ảnh: Hệ thống tự động phê duyệt tin đăng, đặt trạng thái phòng Còn trống, lưu chi tiết đánh giá rủi ro dạng JSON, ghi nhật ký khởi tạo và bổ sung phòng vào danh sách:

  | Mã | Tên phòng & Tòa nhà | Diện tích | Giá thuê | Sức chứa | Trạng thái | Kiểm duyệt | Hiển thị |
  | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
  | #105 | Phòng 302 (Ánh Dương) | 28 m² | 3.900.000 đ | 2 người | Còn trống | Đã duyệt | Công khai |

- **Ngoại lệ**:
  - 4. Tên phòng 'Phòng 302' đã tồn tại trong Tòa nhà Ánh Dương hoặc tin công khai có ít hơn 3 ảnh, hệ thống từ chối và thông báo lỗi.
  - 5. Phát hiện có ảnh trùng khớp với chủ trọ khác với khoảng cách Hamming nhỏ hơn hoặc bằng 8: Hệ thống gán 100 điểm rủi ro, khóa tin đăng do vi phạm bản quyền ảnh, ẩn khỏi sàn và từ chối lưu thông công khai.
  - 5. Tổng điểm rủi ro lớn hơn 60: Hệ thống tự động từ chối tin đăng và thông báo rõ các quy tắc vi phạm.
  - 5. Tổng điểm rủi ro từ 30 đến 60: Hệ thống tạm ẩn tin ở trạng thái Chờ xét duyệt để chuyển Quản trị viên hậu kiểm.

##### 6. Chức năng quản lý tòa nhà và cấu hình dịch vụ tiện ích

- **Use case**: Manage Buildings & Utility Services (Quản lý tòa nhà và dịch vụ tiện ích)
- **Actor**: Chủ trọ
- **Tiền điều kiện**: Chủ trọ đã đăng nhập thành công với vai trò Chủ trọ.
- **Hậu điều kiện**: Danh mục tòa nhà và danh mục dịch vụ tiện ích kèm đơn giá, phương thức tính cước được tra cứu, thêm mới, cập nhật hoặc xóa an toàn.
- **Kịch bản chính**:
  1. Chủ trọ chọn mục 'Quản lý tòa nhà' hoặc 'Cấu hình dịch vụ' trên thanh điều hướng.
  2. Hệ thống hiển thị danh sách dữ liệu hiện có kèm thanh tìm kiếm, bộ lọc phân trang và nút thêm mới; ví dụ bảng danh mục dịch vụ tiện ích:

  | Mã | Tên dịch vụ | Đơn vị tính | Đơn giá (VNĐ) | Phương thức tính cước | Thao tác |
  | :--- | :--- | :--- | :--- | :--- | :--- |
  | #1 | Điện sinh hoạt | kWh | 3.800 đ | Theo chỉ số công tơ | Sửa / Xóa |
  | #2 | Nước sinh hoạt | m³ | 30.000 đ | Theo chỉ số công tơ | Sửa / Xóa |
  | #3 | Internet Wi-Fi | Phòng/Tháng | 100.000 đ | Cố định theo phòng | Sửa / Xóa |
  | #4 | Vệ sinh & Rác | Người/Tháng | 50.000 đ | Cố định theo đầu người | Sửa / Xóa |
  | #5 | Gửi xe máy | Xe/Tháng | 100.000 đ | Cố định theo đơn vị | Sửa / Xóa |

  3. Khi thêm hoặc sửa tòa nhà: Chủ trọ chọn vị trí trên bản đồ để tự động điền Tỉnh/TP và Phường/Xã, nhập tên tòa nhà, địa chỉ chi tiết, số tầng và nội quy chung rồi bấm 'Lưu'.
  4. Khi thêm hoặc sửa dịch vụ: Chủ trọ nhập tên dịch vụ, đơn vị tính, đơn giá lớn hơn hoặc bằng 0, chọn 1 trong 4 phương thức tính cước rồi bấm 'Lưu dịch vụ'.
  5. Hệ thống kiểm tra tính hợp lệ của dữ liệu, lưu thay đổi vào cơ sở dữ liệu và làm mới bảng danh sách.
- **Ngoại lệ**:
  - 3. Khi xóa tòa nhà nhưng bên trong vẫn còn phòng đang có khách thuê, hệ thống từ chối xóa và yêu cầu thanh lý hợp đồng trước.
  - 4. Khi xóa dịch vụ nhưng dịch vụ đang được áp dụng trong hợp đồng thuê còn hiệu lực, hệ thống chặn thao tác xóa để bảo toàn tính cước hóa đơn.

##### 7. Chức năng mời liên kết tài khoản khách thuê

- **Use case**: Invite & Cancel Tenant User Link (Mời liên kết và hủy lời mời tài khoản khách thuê)
- **Actor**: Chủ trọ, Khách thuê
- **Tiền điều kiện**: Chủ trọ đã đăng nhập; khách thuê đã có hồ sơ trên hệ thống chủ trọ và đã đăng ký tài khoản người dùng trên Roomi.
- **Hậu điều kiện**: Lời mời liên kết phòng ở trạng thái Chờ xác nhận được tạo và gửi thông báo tới tài khoản người thuê, hoặc bị hủy nếu chủ trọ thu hồi.
- **Kịch bản chính**:
  1. Tại bảng 'Quản lý khách thuê', chủ trọ tìm hồ sơ khách chưa liên kết tài khoản, ví dụ khách thuê Lê Văn Cường ở trạng thái 'Chưa liên kết', và bấm nút 'Liên kết tài khoản'.
  2. Hệ thống hiển thị biểu mẫu mời liên kết gồm ô nhập số điện thoại hoặc email tài khoản Roomi của khách thuê và nút 'Gửi lời mời'.
  3. Chủ trọ nhập số điện thoại '0905111333' và bấm nút 'Gửi lời mời'.
  4. Hệ thống tra cứu tài khoản người dùng khớp thông tin, xác nhận hồ sơ khách thuê chưa liên kết với tài khoản nào khác, tạo lời mời ở trạng thái Chờ xác nhận và gửi thông báo tới tài khoản khách thuê.
  5. Giao diện chuyển trạng thái liên kết của khách thuê sang 'Chờ xác nhận'.
  6. Trường hợp gửi nhầm hoặc muốn thu hồi: Chủ trọ bấm nút 'Hủy lời mời', hệ thống thu hồi lời mời đang chờ và đưa trạng thái khách thuê về 'Chưa liên kết'.
- **Ngoại lệ**:
  - 4. Không tìm thấy tài khoản người dùng nào khớp với số điện thoại hoặc email đã nhập, hệ thống thông báo khách thuê chưa có tài khoản.
  - 4. Khách thuê đã được liên kết với tài khoản khác hoặc đã có lời mời đang chờ, hệ thống từ chối tạo trùng lời mời.

##### 8. Chức năng tạo hợp đồng thuê phòng mới

- **Use case**: Create Rental Contract (Tạo hợp đồng thuê phòng mới)
- **Actor**: Chủ trọ, Khách thuê đại diện
- **Tiền điều kiện**: Phòng trọ được chọn đang ở trạng thái Còn trống và không có hợp đồng hiệu lực khác; khách thuê đại diện đã có hồ sơ.
- **Hậu điều kiện**: Hợp đồng mới được tạo ở trạng thái Đang hiệu lực với phiên bản v1, chỉ gắn các dịch vụ được chủ trọ chọn tường minh, phòng chuyển sang trạng thái Đang thuê.
- **Kịch bản chính**:
  1. Tại trang 'Quản lý hợp đồng', chủ trọ bấm nút 'Tạo hợp đồng mới'.
  2. Hệ thống hiển thị biểu mẫu tạo hợp đồng gồm các trường:
  - Chọn phòng trọ: Danh sách các phòng đang còn trống, tự động gợi ý giá thuê và tiền cọc tiêu chuẩn.
  - Chọn khách thuê đại diện và danh sách khách thuê thành viên phù hợp với sức chứa tối đa của phòng.
  - Thời hạn thuê: Ngày bắt đầu, ví dụ 01/10/2026, và Ngày kết thúc, ví dụ 30/09/2027.
  - Giá thuê chốt, Tiền đặt cọc, Ngày thu tiền định kỳ hàng tháng.
  - Danh sách dịch vụ hợp đồng: Chủ trọ tự chọn các dịch vụ áp dụng cho hợp đồng, nhập đơn giá áp dụng và chỉ số công tơ ban đầu cho các dịch vụ tính theo chỉ số.
  - Điều khoản thỏa thuận chung và nút 'Tạo hợp đồng'.
  3. Chủ trọ chọn Phòng 102, khách đại diện Phạm Minh Đức, thời hạn 12 tháng, giá thuê 3.800.000 đ, tiền cọc 3.800.000 đ, chọn 4 dịch vụ gồm Điện chỉ số đầu 1420, Nước chỉ số đầu 85, Internet, Vệ sinh và bấm 'Tạo hợp đồng'.
  4. Hệ thống kiểm tra phòng đang Còn trống, ngày kết thúc sau ngày bắt đầu, sức chứa hợp lệ; chỉ lưu đúng các dịch vụ có trong yêu cầu của chủ trọ.
  5. Hệ thống lưu hợp đồng ở trạng thái Đang hiệu lực với phiên bản v1, gán khách đại diện và thành viên vào hợp đồng, cập nhật phòng sang Đang thuê kèm số người hiện tại và hiển thị trên bảng hợp đồng:

  | Mã HĐ | Phòng & Tòa nhà | Khách đại diện | Giá thuê | Tiền cọc | Thời hạn | Phiên bản | Trạng thái |
  | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
  | #HĐ-2 | Phòng 102 (Ánh Dương) | Phạm Minh Đức | 3.800.000 đ | 3.800.000 đ | 01/10/2026 - 30/09/2027 | v1 | Đang hiệu lực |

- **Ngoại lệ**:
  - 4. Phòng trọ đã có hợp đồng hiệu lực hoặc đang bảo trì/ngừng sử dụng, hệ thống từ chối tạo hợp đồng mới.
  - 4. Ngày kết thúc hợp đồng nhỏ hơn hoặc bằng ngày bắt đầu, hệ thống từ chối và báo lỗi ngày hợp đồng không hợp lệ.

##### 9. Chức năng điều chỉnh điều khoản và gia hạn phiên bản hợp đồng

- **Use case**: Amend Contract Version (Điều chỉnh điều khoản / Gia hạn phiên bản hợp đồng)
- **Actor**: Chủ trọ, Khách thuê đại diện
- **Tiền điều kiện**: Hợp đồng đang ở trạng thái Đang hiệu lực; hai bên thống nhất thay đổi giá thuê, thời hạn hoặc dịch vụ.
- **Hậu điều kiện**: Phiên bản cũ chuyển sang Đã thay thế và đóng băng lịch sử hóa đơn; phiên bản mới ở trạng thái Đang hiệu lực được tạo kế thừa khách thuê, lời mời đang chờ và chỉ số công tơ gần nhất.
- **Kịch bản chính**:
  1. Tại danh sách hợp đồng, chủ trọ chọn hợp đồng đang hiệu lực, ví dụ #HĐ-2 của Phòng 102, và bấm nút 'Điều chỉnh / Gia hạn'.
  2. Hệ thống hiển thị biểu mẫu điều chỉnh phiên bản hợp đồng với thông tin hiện tại:
  - Ngày bắt đầu hiệu lực mới và Ngày kết thúc mới.
  - Giá thuê điều chỉnh và Điều khoản bổ sung.
  - Danh sách dịch vụ: Cho phép giữ nguyên hoặc điều chỉnh dịch vụ mà vẫn giữ nguyên chỉ số công tơ gần nhất của dịch vụ đang dùng.
  - Lý do điều chỉnh hợp đồng (bắt buộc).
  - Nút 'Áp dụng phiên bản mới'.
  3. Chủ trọ gia hạn ngày kết thúc sang 30/09/2028, giữ giá thuê 3.800.000 đ, nhập lý do 'Gia hạn hợp đồng thêm 12 tháng' và bấm 'Áp dụng phiên bản mới'.
  4. Hệ thống kiểm tra hợp đồng hiện tại đang ở trạng thái Đang hiệu lực và ngày kết thúc mới sau ngày bắt đầu mới.
  5. Hệ thống chuyển bản hợp đồng cũ sang trạng thái Đã thay thế mà không ghi đè dữ liệu cũ, đồng thời khởi tạo bản hợp đồng mới Đang hiệu lực gắn cùng mã hợp đồng gốc, trỏ về phiên bản tiền nhiệm và tăng số phiên bản lên v2.
  6. Hệ thống sao chép danh sách khách thuê, chuyển tiếp các lời mời liên kết phòng còn đang chờ sang bản mới, kế thừa chỉ số công tơ hiện tại của các dịch vụ và tự động gửi thông báo tới các khách thuê đã liên kết tài khoản.
- **Ngoại lệ**:
  - 4. Hợp đồng được chọn đã ở trạng thái Đã thay thế hoặc Đã thanh lý, hệ thống từ chối điều chỉnh.
  - 4. Ngày kết thúc mới nhỏ hơn hoặc bằng ngày bắt đầu mới, hệ thống báo lỗi ngày hợp đồng không hợp lệ.

##### 10. Chức năng thanh lý hợp đồng, quyết toán cấn trừ cọc và trả phòng

- **Use case**: Terminate Contract & Check-out (Thanh lý hợp đồng, quyết toán cấn trừ cọc và trả phòng)
- **Actor**: Chủ trọ, Khách thuê đại diện
- **Tiền điều kiện**: Hợp đồng đang ở trạng thái Đang hiệu lực; toàn bộ hóa đơn trước đó thuộc cùng chuỗi hợp đồng không còn ở trạng thái nháp, chưa thanh toán, thanh toán một phần hoặc quá hạn.
- **Hậu điều kiện**: Hợp đồng chuyển sang Đã thanh lý; sinh hóa đơn thanh lý đối trừ tiền cọc; phòng chuyển về Còn trống với số người ở bằng 0; khách thuê chuyển trạng thái đã rời đi.
- **Kịch bản chính**:
  1. Tại danh sách hợp đồng, chủ trọ bấm nút 'Thanh lý' tại hợp đồng #HĐ-4 của Phòng 202 với tiền cọc ban đầu là 3.500.000 đ.
  2. Hệ thống kiểm tra không còn hóa đơn tồn đọng trên chuỗi hợp đồng, hiển thị tiền cọc hiện có và danh sách các dịch vụ đang áp dụng, trong đó các dịch vụ tính theo công tơ hiển thị chỉ số cũ để nhập chỉ số chốt cuối kỳ.
  3. Chủ trọ nhập chỉ số chốt ngày trả phòng: Điện từ 1640 lên 1680 tiêu thụ 40 kWh thành tiền 152.000 đ; Nước từ 95 lên 98 tiêu thụ 3 m³ thành tiền 90.000 đ; thêm khoản phụ thu khấu trừ hư hỏng 250.000 đ và chọn phương án hoàn tiền cọc dư.
  4. Hệ thống tự động tính quyết toán:
  - Tổng cước thanh lý = 242.000 đ + 250.000 đ = 492.000 đ.
  - Tiền cọc áp dụng khấu trừ = 3.500.000 đ.
  - Số tiền chủ trọ cần hoàn trả khách = 3.500.000 - 492.000 = 3.008.000 đ.
  5. Chủ trọ bấm 'Xác nhận thanh lý hợp đồng'.
  6. Hệ thống sinh hóa đơn thanh lý ở trạng thái Chờ hoàn tiền hoặc Đã hoàn tiền tùy lựa chọn, chuyển hợp đồng sang Đã thanh lý, giải phóng khách thuê và hủy lời mời liên kết còn chờ, đưa Phòng 202 về trạng thái Còn trống với số người ở bằng 0 và gửi thông báo cho khách thuê.
- **Ngoại lệ**:
  - 2. Hợp đồng còn hóa đơn tháng ở trạng thái Nháp, Chờ thanh toán, Thanh toán một phần hoặc Quá hạn: Hệ thống chặn thanh lý và liệt kê danh sách hóa đơn cần xử lý trước.
  - 3. Chỉ số chốt cuối kỳ của dịch vụ công tơ nhỏ hơn chỉ số cũ, hệ thống báo lỗi chỉ số công tơ không hợp lệ.
  - 4. Tổng cước thanh lý vượt quá tiền cọc: Hệ thống ghi nhận đã khấu trừ hết tiền cọc và tạo hóa đơn thanh lý ở trạng thái Thanh toán một phần hoặc Chờ thanh toán để thu nốt phần chênh lệch.

##### 11. Chức năng ghi chỉ số công tơ, lập hóa đơn đa phương thức và xác nhận thu tiền

- **Use case**: Create Monthly Invoice & Confirm Payment (Lập hóa đơn định kỳ và Xác nhận thu tiền)
- **Actor**: Chủ trọ, Khách thuê
- **Tiền điều kiện**: Hợp đồng đang ở trạng thái Đang hiệu lực; kỳ cước tháng/năm chưa có hóa đơn định kỳ hiệu lực nào khác.
- **Hậu điều kiện**: Hóa đơn tháng được lưu kèm chi tiết khoản mục theo phương thức tính cước; cập nhật chỉ số mới vào hợp đồng khi phát hành chính thức; khi chủ trọ thu tiền, hóa đơn chuyển Thanh toán một phần hoặc Đã thanh toán.
- **Kịch bản chính**:
  1. Tại trang 'Quản lý hóa đơn', chủ trọ bấm nút 'Lập hóa đơn mới'.
  2. Chủ trọ chọn hợp đồng Phòng 102, kỳ cước 10/2026, hạn nộp 15/10/2026; hệ thống nạp giá thuê phòng 3.800.000 đ và danh sách dịch vụ thuộc hợp đồng.
  3. Chủ trọ nhập chỉ số mới cho các dịch vụ công tơ gồm Điện từ 1420 lên 1535 và Nước từ 85 lên 94, xác nhận số lượng cho các dịch vụ cố định theo phòng/theo người/theo đơn vị và nhập phụ thu hoặc giảm trừ nếu có. Hệ thống chiết tính bảng hóa đơn:

  | Khoản mục | Phương thức tính | Chỉ số cũ / SL | Chỉ số mới | Đơn giá | Thành tiền |
  | :--- | :--- | :--- | :--- | :--- | :--- |
  | Tiền thuê phòng P102 | Cố định tháng | 1 tháng | - | 3.800.000 đ | 3.800.000 đ |
  | Điện sinh hoạt | Theo chỉ số công tơ | 1420 | 1535 (115 kWh) | 3.800 đ | 437.000 đ |
  | Nước sinh hoạt | Theo chỉ số công tơ | 85 | 94 (9 m³) | 30.000 đ | 270.000 đ |
  | Internet Wi-Fi | Cố định theo phòng | 1 phòng | - | 100.000 đ | 100.000 đ |
  | Vệ sinh & Rác | Cố định theo người | 2 người | - | 50.000 đ | 100.000 đ |
  | TỔNG CỘNG HÓA ĐƠN |  |  |  |  | 4.707.000 đ |

  4. Chủ trọ bấm 'Phát hành hóa đơn' hoặc 'Lưu nháp'. Khi phát hành chính thức, hệ thống lưu hóa đơn ở trạng thái Chờ thanh toán, cập nhật chỉ số mới của Điện/Nước vào hợp đồng và gửi thông báo cước tới khách thuê đại diện.
  5. Sau khi khách thuê chuyển khoản và bấm xác nhận đã chuyển khoản, chủ trọ đối chiếu tài khoản, bấm nút 'Thu tiền' tại hóa đơn #HD-102, nhập số tiền thực nhận 4.707.000 đ, chọn hình thức 'Chuyển khoản' và xác nhận.
  6. Hệ thống cộng dồn số tiền đã thu bằng 4.707.000 đ, ghi nhận thời điểm thanh toán và chuyển trạng thái hóa đơn sang 'Đã thanh toán'.
- **Ngoại lệ**:
  - 3. Chỉ số mới của dịch vụ công tơ nhỏ hơn chỉ số cũ, ví dụ 1400 nhỏ hơn 1420, hệ thống từ chối và báo lỗi chỉ số không hợp lệ.
  - 4. Hợp đồng đã có hóa đơn định kỳ chưa hủy trong kỳ cước 10/2026, hệ thống từ chối tạo trùng hóa đơn.
  - 5. Khách thuê chỉ thanh toán một phần, ví dụ 2.000.000 đ: Hệ thống ghi nhận số tiền đã thu 2.000.000 đ và chuyển hóa đơn sang trạng thái Thanh toán một phần.

---

### 3.4.4. Sơ đồ Use Case và Đặc tả phân hệ Cổng Người thuê, Ghép phòng và Quản trị hệ thống

```mermaid
flowchart LR
    Tenant["Tenant"]
    Admin["Admin"]

    subgraph TenantAdminModule["Tenant Portal, Roommate & Administration Subsystem"]
        subgraph TenantOps["Tenant Portal & Roommate Matching"]
            UC_TL(["Respond to Room Link Invitation"])
            UC_TC(["View Contracts & Version History"])
            UC_TI(["View Invoices & Confirm Bank Transfer"])
            UC_TCP(["Submit & Track Complaints"])
            UC_RM1(["Create & Manage Roommate Posts"])
            UC_RM2(["Apply & Approve Roommate Members"])
            UC_RM3(["Real-time Group Chat & Content Filter"])
        end
        subgraph AdminOps["Administration & Moderation"]
            UC_AD(["View Platform Analytics Dashboard"])
            UC_AU(["Manage & Lock/Unlock Users"])
            UC_AV(["Review Landlord Verification"])
            UC_AM(["Moderate Risky Rooms & Unlock Images"])
            UC_AR(["Handle Violation Reports & Sanctions"])
        end
    end

    Tenant --> UC_TL
    Tenant --> UC_TC
    Tenant --> UC_TI
    Tenant --> UC_TCP
    Tenant --> UC_RM1
    Tenant --> UC_RM2
    Tenant --> UC_RM3

    Admin --> UC_AD
    Admin --> UC_AU
    Admin --> UC_AV
    Admin --> UC_AM
    Admin --> UC_AR
```

*Hình 3.4: Sơ đồ Use Case phân hệ Cổng Người thuê, Ghép phòng và Quản trị hệ thống*

**Hướng dẫn vẽ trên Visual Paradigm AI Diagram Generator (`Use Case Diagram`)**:
```text
Draw a Use Case Diagram in English for the "Tenant Portal, Roommate Matching & System Administration" subsystem of Roomi.

Actors: Tenant, Admin.

Use Cases:
1. Tenant:
   - Respond to Room Link Invitation (Accept / Reject)
   - View Contracts & Version History
   - View Invoices & Confirm Bank Transfer
   - Submit & Track Complaints
   - Create & Manage Roommate Posts (Close / Reopen / Lock Group)
   - Apply & Approve Roommate Members (Approve / Reject / Kick Member)
   - Real-time Group Chat via WebSocket (<<include>> Filter Out-of-Platform Transaction Content)
2. Admin:
   - View Platform Analytics Dashboard
   - Manage Users (View, Create, Update, Lock/Unlock Account)
   - Review Landlord Verification (Approve / Reject)
   - Moderate Risky Rooms (View Risk Breakdown & Audit Logs; Approve / Reject / Unlock Stolen Images)
   - Handle Violation Reports (Dismiss, Warn User, Hide Room, Ban User)
```

#### Đặc tả chi tiết các Use Case trong phân hệ

##### 12. Chức năng cổng Người thuê: Phản hồi liên kết, Báo chuyển khoản và Gửi khiếu nại

- **Use case**: Tenant Portal Operations (Phản hồi liên kết phòng, Báo chuyển khoản và Gửi khiếu nại)
- **Actor**: Người thuê
- **Tiền điều kiện**: Người thuê đã đăng nhập tài khoản Roomi.
- **Hậu điều kiện**: Tài khoản được liên kết vào phòng/hợp đồng khi chấp nhận lời mời; thông báo báo chuyển khoản được gửi tới chủ trọ; hoặc khiếu nại sự cố được lưu ở trạng thái Chờ xử lý.
- **Kịch bản chính**:
  1. Phản hồi lời mời liên kết phòng: Khi đăng nhập vào Cổng Người thuê, hệ thống kiểm tra lời mời đang chờ và hiển thị thông báo mời liên kết phòng từ chủ trọ. Người thuê bấm 'Chấp nhận' để kích hoạt liên kết tài khoản với hợp đồng và xem được toàn bộ lịch sử phiên bản hợp đồng/hóa đơn.
  2. Xem hóa đơn và Báo chuyển khoản: Người thuê mở trang 'Hóa đơn của tôi', xem chi tiết các khoản mục hóa đơn và sau khi chuyển khoản bấm nút 'Đã chuyển khoản'. Hệ thống gửi thông báo nhắc chủ trọ kiểm tra tài khoản và xác nhận thu tiền.
  3. Gửi khiếu nại sự cố: Người thuê mở trang 'Khiếu nại & Báo hỏng', chọn hợp đồng đang ở, loại sự cố như Điện nước/Thiết bị/An ninh, mức độ khẩn cấp, nhập tiêu đề, mô tả chi tiết và tải ảnh hiện trường rồi bấm 'Gửi khiếu nại'.
  4. Hệ thống lưu khiếu nại ở trạng thái Chờ xử lý, gửi thông báo tới chủ trọ và hiển thị tiến độ cập nhật để người thuê theo dõi.
- **Ngoại lệ**:
  - 1. Người thuê bấm 'Từ chối' lời mời liên kết kèm lý do: Hệ thống hủy lời mời và giữ nguyên trạng thái chưa liên kết.
  - 2. Hóa đơn đã ở trạng thái Đã thanh toán, Nháp hoặc Đã hủy: Hệ thống không cho phép thực hiện thao tác báo chuyển khoản.
  - 3. Người thuê không còn là thành viên liên kết hợp lệ của hợp đồng: Hệ thống từ chối quyền gửi khiếu nại hoặc xem hóa đơn.

##### 13. Chức năng đăng tin tìm bạn ở ghép, duyệt ứng viên và chat nhóm thời gian thực

- **Use case**: Roommate Matching & Group Chat (Tìm bạn ở ghép và Chat nhóm thời gian thực)
- **Actor**: Người thuê
- **Tiền điều kiện**: Người dùng đã đăng nhập; để nhắn tin hoặc xem lịch sử chat nhóm phải là tác giả bài đăng hoặc ứng viên đã được duyệt.
- **Hậu điều kiện**: Bài đăng và đơn ứng tuyển được cập nhật trạng thái; nhóm chat WebSocket đồng bộ lịch sử và phát tán tin nhắn thời gian thực tới các thành viên hợp lệ.
- **Kịch bản chính**:
  1. Đăng tin tìm bạn ở ghép: Chủ bài đăng mở trang 'Tạo tin ở ghép', chọn loại tin Đã có phòng hoặc Tìm phòng chung theo khu vực bản đồ, nhập tiêu đề, giá chia sẻ, số người cần tìm, yêu cầu giới tính/hút thuốc/thú cưng và bấm 'Đăng bài' với thời hạn mặc định 30 ngày.
  2. Ứng tuyển và Duyệt thành viên: Người tìm ghép mở chi tiết bài đăng, điền lời giới thiệu, giới tính và thói quen sinh hoạt để gửi đơn ứng tuyển. Chủ bài đăng xem danh sách ứng viên và bấm 'Duyệt'; hệ thống chuyển đơn thành Đã duyệt, tăng số thành viên hiện tại và tự đóng bài đăng nếu đã đủ số lượng tối đa.
  3. Chat nhóm thời gian thực: Các thành viên chính thức mở khung chat nhóm kết nối WebSocket theo kênh riêng của bài đăng.
  4. Khi thành viên gửi tin nhắn, bộ lọc ở giao diện quét kiểm tra nội dung an toàn; nếu hợp lệ, tin nhắn được gửi lên máy chủ xác thực tư cách thành viên nhóm, lưu bền vững vào cơ sở dữ liệu và phát tán tức thì tới tất cả thành viên đang trực tuyến.
- **Ngoại lệ**:
  - 2. Nhóm đã đủ số lượng thành viên tối đa: Hệ thống chặn duyệt thêm ứng viên mới cho đến khi chủ bài đăng mời thành viên khác rời nhóm.
  - 4. Tin nhắn chứa số điện thoại viết liền hoặc dãn cách, liên kết mạng xã hội ngoài sàn, số tài khoản ngân hàng hoặc từ khóa giục chuyển cọc: Bộ lọc chặn gửi tin nhắn và hiển thị cảnh báo an toàn giao dịch.
  - 4. Người dùng chưa được duyệt vào nhóm cố tình kết nối gửi tin nhắn: Máy chủ từ chối truy cập.

##### 14. Chức năng Admin phê duyệt xác minh chủ trọ và kiểm duyệt phòng rủi ro

- **Use case**: Admin Review Verification & Moderate Rooms (Admin duyệt xác minh chủ trọ và kiểm duyệt tin phòng)
- **Actor**: Quản trị viên
- **Tiền điều kiện**: Quản trị viên đã đăng nhập với quyền ADMIN.
- **Hậu điều kiện**: Hồ sơ xác minh chuyển Đã xác minh hoặc Từ chối kèm cập nhật huy hiệu chủ trọ; phòng trọ rủi ro chuyển Đã duyệt, Từ chối hoặc được Mở khóa kèm nhật ký kiểm duyệt.
- **Kịch bản chính**:
  1. Duyệt hồ sơ xác minh chủ trọ: Quản trị viên mở trang 'Phê duyệt Xác minh Chủ trọ', lọc các hồ sơ Chờ duyệt, mở chi tiết để kiểm tra ảnh giấy tờ nhà từ vùng lưu trữ riêng tư. Nếu hợp lệ, bấm 'Phê duyệt' để cấp huy hiệu Chủ trọ đã xác minh, hoặc bấm 'Từ chối' kèm lý do bắt buộc.
  2. Kiểm duyệt tin phòng trọ rủi ro: Quản trị viên mở trang 'Kiểm duyệt & Xử lý Rủi ro Phòng trọ', xem danh sách các phòng lọc theo trạng thái kiểm duyệt hoặc ngưỡng điểm rủi ro:

  | Mã phòng | Tên phòng | Chủ trọ | Điểm rủi ro | Trạng thái kiểm duyệt | Quy tắc vi phạm nổi bật | Thao tác |
  | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
  | #108 | Phòng trọ giá rẻ gần Bách Khoa | Nguyễn Văn X | 55 / 100 | Chờ xét duyệt | Phát hiện SĐT, Liên kết MXH | Xem & Duyệt |
  | #112 | Studio full đồ Cầu Giấy | Trần Thị Y | 100 / 100 | Khóa bản quyền ảnh | Trùng ảnh chủ trọ khác (Hamming = 2) | Xem & Mở khóa |

  3. Quản trị viên mở chi tiết phòng, đối chiếu bảng giải trình từng luật vi phạm và dòng thời gian lịch sử chỉnh sửa.
  4. Quản trị viên bấm 'Phê duyệt' để cho phép hiển thị công khai, hoặc 'Từ chối' kèm lý do để ngừng lưu thông, hoặc 'Mở khóa' đối với phòng bị khóa bản quyền ảnh sau khi xác minh chính chủ; hệ thống ghi nhận nhật ký kiểm toán bất biến.
- **Ngoại lệ**:
  - 1. Quản trị viên chọn từ chối hồ sơ xác minh nhưng bỏ trống lý do từ chối, hệ thống yêu cầu nhập lý do bắt buộc.
  - 4. Thao tác trên phòng không tồn tại hoặc không thuộc trạng thái hợp lệ để mở khóa, hệ thống từ chối và thông báo lỗi.

##### 15. Chức năng Admin thẩm định báo cáo vi phạm và thi hành chế tài

- **Use case**: Admin Handle Violation Report (Admin xử lý báo cáo vi phạm và thi hành chế tài)
- **Actor**: Quản trị viên
- **Tiền điều kiện**: Quản trị viên đăng nhập quyền ADMIN; đơn báo cáo đang ở trạng thái Chờ xử lý.
- **Hậu điều kiện**: Đơn chuyển sang Đã xử lý hoặc Từ chối; chế tài tương ứng được thực thi đồng bộ và thông báo được gửi tới các bên.
- **Kịch bản chính**:
  1. Quản trị viên mở trang 'Quản lý Báo cáo vi phạm', lọc danh sách các đơn đang ở trạng thái Chờ xử lý.
  2. Quản trị viên chọn một đơn tố cáo, ví dụ #BC000125, để xem chi tiết nội dung tố cáo, tối đa 5 ảnh bằng chứng, dữ liệu chụp phòng tại thời điểm gửi và tổng số đơn báo xấu liên quan tới chủ trọ đó.
  3. Quản trị viên chọn 1 trong 4 biện pháp xử lý và nhập ghi chú kết luận bắt buộc:
  - Bác bỏ đơn: Chuyển đơn sang trạng thái Từ chối.
  - Cảnh báo công khai: Gắn cảnh báo xấu lên tài khoản chủ trọ, tăng số lần cảnh báo và chuyển đơn sang Đã xử lý.
  - Ẩn phòng vi phạm: Ẩn và dừng lưu thông phòng trọ đính kèm đơn, chuyển đơn sang Đã xử lý.
  - Khóa tài khoản: Khóa vĩnh viễn tài khoản chủ trọ, thu hồi toàn bộ phiên đăng nhập, ẩn toàn bộ phòng của chủ trọ đó và tự động đóng các đơn chờ xử lý khác cùng nhắm vào chủ trọ này.
  4. Quản trị viên bấm 'Xác nhận xử lý'.
  5. Hệ thống thực thi giao dịch nguyên tử cập nhật đồng bộ tài khoản, phòng trọ, trạng thái đơn báo cáo và gửi thông báo kết quả tới cả người tố cáo lẫn chủ trọ bị xử lý.
- **Ngoại lệ**:
  - 3. Quản trị viên chọn chế tài Ẩn phòng trên một đơn tố cáo không có đính kèm phòng trọ, hệ thống chặn thao tác và báo lỗi.
  - 3. Đơn báo cáo đã được xử lý trước đó, hệ thống từ chối xử lý lại.
  - 3. Quản trị viên bỏ trống ghi chú kết luận xử lý, hệ thống yêu cầu nhập đầy đủ ghi chú trước khi lưu.

---

## 3.5. Sơ đồ Hoạt động, Tuần tự, Trạng thái và Giao tiếp cho các nghiệp vụ cốt lõi

### 3.5.1. Sơ đồ Hoạt động (Activity Diagram)

#### a) Quy trình Đăng ký tài khoản và Xác thực OTP
Luồng hoạt động thể hiện sự phối hợp giữa Người dùng, Giao diện ứng dụng, Máy chủ xử lý và Hệ thống Email qua các nhánh kiểm tra trùng email, giới hạn tần suất 60 giây, kiểm tra hạn sử dụng OTP 180 giây, giới hạn 5 lần thử sai và băm mật khẩu trước khi kích hoạt tài khoản.

```mermaid
flowchart TD
    Start(["Bắt đầu"]) --> InputInfo["Người dùng nhập thông tin đăng ký và Email"]
    InputInfo --> ReqOtp["Nhấn Gửi mã OTP"]
    ReqOtp --> CheckEmail{"Email đã tồn tại hoặc gửi < 60 giây?"}
    CheckEmail -- "Có" --> ErrOtp["Thông báo lỗi trùng Email hoặc chờ 60 giây"]
    ErrOtp --> InputInfo
    CheckEmail -- "Không" --> GenOtp["Sinh OTP 6 số, lưu RAM 180 giây và gửi Email"]
    GenOtp --> EnterOtp["Người dùng nhập mã OTP và nhấn Đăng ký"]
    EnterOtp --> CheckRole{"Vai trò là ADMIN?"}
    CheckRole -- "Có" --> ErrRole["Từ chối tạo tài khoản quản trị"]
    ErrRole --> EndFail(["Kết thúc thất bại"])
    CheckRole -- "Không" --> VerifyOtp{"OTP tồn tại, còn hạn, sai <= 5 lần và khớp?"}
    VerifyOtp -- "Không" --> IncAttempt["Tăng bộ đếm sai hoặc hủy OTP nếu quá hạn/sai 5 lần"]
    IncAttempt --> EnterOtp
    VerifyOtp -- "Có" --> DelOtp["Xóa OTP khỏi bộ nhớ tạm"]
    DelOtp --> CheckDup{"Username hoặc Email đã tồn tại?"}
    CheckDup -- "Có" --> ErrUser["Báo lỗi trùng tài khoản"]
    ErrUser --> EndFail
    CheckDup -- "Không" --> SaveUser["Băm mật khẩu BCrypt và lưu User Hoạt động"]
    SaveUser --> EndOk(["Đăng ký thành công"])
```

*Hình 3.5: Sơ đồ hoạt động quy trình Đăng ký tài khoản và Xác thực OTP*

**Hướng dẫn vẽ trên Visual Paradigm AI Diagram Generator (`Activity Diagram`)**:
```text
Vẽ Activity Diagram có phân chia Swimlanes cho quy trình "Đăng ký tài khoản và xác thực OTP qua Email" của hệ thống Roomi.

Các Swimlane gồm: Khách vãng lai, Hệ thống Roomi, Hệ thống Email.

Luồng hoạt động chi tiết:
1. Bắt đầu tại swimlane Khách vãng lai: Nhập thông tin đăng ký (họ tên, tên đăng nhập, email, SĐT, vai trò Người thuê hoặc Chủ trọ, mật khẩu) và nhấn "Gửi mã OTP".
2. Tại swimlane Hệ thống Roomi: Kiểm tra email đã tồn tại hoặc gửi lại dưới 60 giây.
   - Nhánh [Có]: Thông báo lỗi trùng email hoặc yêu cầu chờ 60 giây, quay lại bước nhập.
   - Nhánh [Hợp lệ]: Sinh mã OTP 6 chữ số ngẫu nhiên, lưu tạm trong bộ nhớ thời hạn 180 giây và gửi sang swimlane Hệ thống Email.
3. Tại swimlane Hệ thống Email: Gửi email chứa mã OTP tới người dùng.
4. Quay lại swimlane Khách vãng lai: Đếm ngược 60 giây; người dùng nhập mã OTP 6 số và nhấn "Đăng ký".
5. Tại swimlane Hệ thống Roomi: Kiểm tra vai trò có phải ADMIN không.
   - Nhánh [Là ADMIN]: Từ chối và Kết thúc thất bại.
   - Nhánh [Hợp lệ]: Kiểm tra OTP tồn tại, chưa quá 180 giây, sai tối đa 5 lần và khớp mã.
     * Nhánh [OTP sai/hết hạn]: Tăng bộ đếm sai; xóa mã nếu hết hạn hoặc sai quá 5 lần; quay lại bước nhập lại hoặc xin mã mới.
     * Nhánh [OTP đúng]: Xóa mã OTP khỏi RAM, kiểm tra trùng username/email, băm mật khẩu BCrypt, lưu tài khoản trạng thái Hoạt động và Kết thúc thành công.
```

#### b) Quy trình Đăng tin phòng trọ, Kiểm duyệt tự động và Admin hậu kiểm
Luồng hoạt động mô tả từ lúc Chủ trọ tải ảnh có tính mã băm dHash và gắn Watermark, gửi thông tin phòng đến bước Bộ kiểm duyệt tự động quét văn bản, giá/cọc và đối soát khoảng cách Hamming để phân 4 nhánh trạng thái, cùng luồng Quản trị viên hậu kiểm các tin chờ duyệt hoặc bị khóa bản quyền ảnh.

```mermaid
flowchart TD
    Start(["Chủ trọ mở biểu mẫu Đăng tin"]) --> UploadImg["Tải lên ảnh phòng trọ"]
    UploadImg --> CalcHash["Tính dHash 64-bit và lưu ảnh gốc vào kho riêng tư"]
    CalcHash --> CheckDupEarly{"dHash trùng ảnh chủ trọ khác?"}
    CheckDupEarly -- "Có" --> WarnEarly["Cảnh báo sớm trùng lặp bản quyền và gắn Watermark"]
    CheckDupEarly -- "Không" --> ReturnUrl["Trả URL ảnh đã gắn Watermark"]
    WarnEarly --> ReturnUrl
    ReturnUrl --> FillForm["Điền thông tin phòng, giá, cọc, tiện nghi, mô tả và Gửi"]
    FillForm --> ValidateBasic{"Hợp lệ dữ liệu và tối thiểu 3 ảnh công khai?"}
    ValidateBasic -- "Không" --> ErrBasic["Trả lỗi nhập liệu hoặc thiếu ảnh"]
    ErrBasic --> FillForm
    ValidateBasic -- "Có" --> RunMod["Chấm điểm rủi ro nội dung, giá/cọc và đối soát dHash"]
    RunMod --> IsStolen{"Trùng ảnh chủ trọ khác (Hamming <= 8)?"}
    IsStolen -- "Có" --> LockStolen["Gán 100 điểm, Khóa bản quyền ảnh, ẩn tin và ghi AuditLog"]
    LockStolen --> EndLocked(["Tin bị khóa bản quyền"])
    IsStolen -- "Không" --> CheckScore{"Tổng điểm rủi ro?"}
    CheckScore -- "Lớn hơn 60" --> AutoReject["Tự động Từ chối, ẩn tin và ghi AuditLog"]
    AutoReject --> EndRej(["Tin bị từ chối"])
    CheckScore -- "Dưới 30" --> AutoApprove["Tự động Phê duyệt, công khai tin và ghi AuditLog"]
    AutoApprove --> EndPub(["Tin hiển thị công khai"])
    CheckScore -- "Từ 30 đến 60" --> PendingRev["Tạm ẩn Chờ xét duyệt và ghi AuditLog"]
    PendingRev --> AdminQueue["Admin xem chi tiết luật rủi ro và lịch sử"]
    AdminQueue --> AdminDec{"Quyết định của Admin?"}
    AdminDec -- "Phê duyệt" --> SetApprove["Cập nhật Đã duyệt, công khai tin và ghi AuditLog"]
    AdminDec -- "Từ chối" --> SetReject["Cập nhật Từ chối, ngừng hiển thị và ghi AuditLog"]
    SetApprove --> EndPub
    SetReject --> EndRej
```

*Hình 3.6: Sơ đồ hoạt động quy trình Đăng tin phòng trọ, Kiểm duyệt tự động và Admin hậu kiểm*

**Hướng dẫn vẽ trên Visual Paradigm AI Diagram Generator (`Activity Diagram`)**:
```text
Vẽ Activity Diagram có phân chia Swimlanes cho quy trình "Đăng tin phòng trọ, Kiểm duyệt tự động và Admin hậu kiểm" của hệ thống Roomi.

Các Swimlane gồm: Chủ trọ, Hệ thống Kiểm duyệt tự động, Quản trị viên.

Luồng hoạt động chi tiết:
1. Swimlane Chủ trọ: Tải ảnh phòng trọ lên hệ thống.
2. Swimlane Hệ thống: Lưu ảnh gốc vào kho riêng tư, tính dHash 64-bit, gắn Watermark động và cảnh báo sớm nếu trùng dHash với chủ trọ khác.
3. Swimlane Chủ trọ: Nhập thông tin phòng, tiện nghi, giá, tiền cọc, mô tả và nhấn "Tạo phòng".
4. Swimlane Hệ thống: Kiểm tra dữ liệu hợp lệ và tối thiểu 3 ảnh nếu công khai; sau đó chạy Bộ chấm điểm rủi ro (nội dung +25/+30/+40, giá/cọc +30/+20/+10, đối soát dHash Hamming <= 8).
5. Decision Node kết quả kiểm duyệt:
   - Trùng ảnh chủ trọ khác: Khóa bản quyền ảnh (100 điểm), ngừng lưu thông, ghi nhật ký kiểm toán -> Kết thúc bị khóa.
   - Điểm > 60: Tự động từ chối, ẩn tin, ghi nhật ký -> Kết thúc từ chối.
   - Điểm < 30: Tự động phê duyệt, hiển thị công khai, ghi nhật ký -> Kết thúc công khai.
   - Điểm 30 đến 60: Đặt Chờ xét duyệt, tạm ẩn và chuyển sang swimlane Quản trị viên.
6. Swimlane Quản trị viên: Xem giải trình từng luật rủi ro và lịch sử chỉnh sửa; chọn Phê duyệt (hiển thị công khai) hoặc Từ chối kèm lý do (ngừng hiển thị) -> Kết thúc.
```

#### c) Quy trình Điều chỉnh phiên bản và Thanh lý quyết toán hợp đồng cấn trừ cọc
Luồng hoạt động mô tả hai kịch bản vòng đời quan trọng trên hợp đồng đang hiệu lực: điều chỉnh điều khoản tạo bản mới kế thừa khách thuê và chỉ số công tơ đồng thời đóng băng bản cũ; hoặc kiểm tra hóa đơn tồn đọng trước khi thanh lý, chốt công tơ cuối kỳ và tự động đối trừ tiền cọc để ra kết quả hoàn tiền hoặc thu thêm.

```mermaid
flowchart TD
    Start(["Chủ trọ chọn hợp đồng Đang hiệu lực"]) --> Action{"Chọn thao tác?"}
    Action -- "Điều chỉnh / Gia hạn" --> FillAmend["Nhập thời hạn mới, giá mới, dịch vụ và lý do"]
    FillAmend --> ValidDates{"Ngày kết thúc > Ngày bắt đầu?"}
    ValidDates -- "Không" --> ErrDates["Báo lỗi ngày hợp đồng không hợp lệ"]
    ErrDates --> FillAmend
    ValidDates -- "Có" --> FreezeOld["Chuyển bản cũ sang Đã thay thế"]
    FreezeOld --> CloneNew["Tạo bản mới Đang hiệu lực tăng version, kế thừa khách và chỉ số cũ"]
    CloneNew --> NotifyAmend["Gửi thông báo tới khách thuê"]
    NotifyAmend --> EndAmend(["Hoàn tất cập nhật phiên bản"])

    Action -- "Thanh lý trả phòng" --> CheckDebt{"Còn hóa đơn chưa hoàn tất?"}
    CheckDebt -- "Có" --> BlockTerm["Chặn thanh lý và liệt kê hóa đơn tồn đọng"]
    BlockTerm --> EndFail(["Dừng thanh lý"])
    CheckDebt -- "Không" --> InputClose["Nhập chỉ số chốt cuối kỳ và phụ thu/giảm trừ"]
    InputClose --> CalcSettle["Tính tổng cước thanh lý và đối trừ tiền cọc"]
    CalcSettle --> CompareDep{"So sánh Tiền cọc và Tổng cước?"}
    CompareDep -- "Cọc > Cước" --> StatusRef["Tạo hóa đơn Chờ hoàn tiền / Đã hoàn tiền"]
    CompareDep -- "Cọc = Cước" --> StatusPaid["Tạo hóa đơn Đã thanh toán"]
    CompareDep -- "Cọc < Cước" --> StatusDebt["Tạo hóa đơn Thanh toán một phần / Chờ thanh toán"]
    StatusRef --> ReleaseRoom["Chuyển HĐ sang Đã thanh lý, giải phóng phòng về Còn trống"]
    StatusPaid --> ReleaseRoom
    StatusDebt --> ReleaseRoom
    ReleaseRoom --> EndTerm(["Hoàn tất thanh lý"])
```

*Hình 3.7: Sơ đồ hoạt động quy trình Điều chỉnh phiên bản và Thanh lý hợp đồng*

**Hướng dẫn vẽ trên Visual Paradigm AI Diagram Generator (`Activity Diagram`)**:
```text
Vẽ Activity Diagram có phân chia Swimlanes cho quy trình "Điều chỉnh phiên bản và Thanh lý quyết toán hợp đồng" của hệ thống Roomi.

Các Swimlane gồm: Chủ trọ, Hệ thống Hợp đồng và Hóa đơn.

Luồng hoạt động chi tiết:
1. Bắt đầu tại swimlane Chủ trọ: Chọn một hợp đồng đang ở trạng thái Đang hiệu lực và chọn thao tác "Điều chỉnh / Gia hạn" hoặc "Thanh lý".
2. Nhánh [Điều chỉnh / Gia hạn]:
   - Chủ trọ nhập ngày kết thúc mới, giá mới, dịch vụ và lý do điều chỉnh.
   - Hệ thống kiểm tra ngày hợp lệ; nếu hợp lệ thì chuyển bản cũ sang trạng thái Đã thay thế (đóng băng), tạo bản mới Đang hiệu lực tăng số phiên bản, sao chép khách thuê, chuyển lời mời đang chờ và kế thừa chỉ số công tơ gần nhất, gửi thông báo tới khách thuê -> Kết thúc.
3. Nhánh [Thanh lý hợp đồng]:
   - Hệ thống kiểm tra chuỗi hợp đồng gốc còn hóa đơn Nháp, Chờ thanh toán, Thanh toán một phần hoặc Quá hạn hay không.
   - Nếu còn: Chặn thanh lý và liệt kê hóa đơn cần hoàn tất trước -> Kết thúc.
   - Nếu không còn: Chủ trọ nhập chỉ số chốt cuối kỳ cho dịch vụ công tơ và phụ thu/giảm trừ; Hệ thống tính tổng cước thanh lý và đối trừ tiền cọc:
     * Tiền cọc > Tổng cước -> Hóa đơn Chờ hoàn tiền hoặc Đã hoàn tiền.
     * Tiền cọc = Tổng cước -> Hóa đơn Đã thanh toán.
     * Tiền cọc < Tổng cước -> Hóa đơn Thanh toán một phần hoặc Chờ thanh toán.
   - Chuyển hợp đồng sang Đã thanh lý, giải phóng khách thuê và đưa phòng về trạng thái Còn trống với số người ở bằng 0 -> Kết thúc.
```

#### d) Quy trình Gửi báo cáo vi phạm và Thi hành chế tài xử lý
Luồng hoạt động thể hiện từ lúc Người dùng chọn đối tượng vi phạm, tải tối đa 5 ảnh bằng chứng, hệ thống chụp dữ liệu phòng tại thời điểm gửi và tạo đơn Chờ xử lý, tới khi Quản trị viên thẩm định và chọn 1 trong 4 chế tài xử lý.

```mermaid
flowchart TD
    Start(["Người dùng mở biểu mẫu Báo cáo vi phạm"]) --> PickTarget["Chọn chủ trọ bị tố cáo và phòng liên quan"]
    PickTarget --> FillReport["Chọn loại vi phạm, mô tả và tối đa 5 ảnh bằng chứng"]
    FillReport --> ValidateRpt{"Hợp lệ: không tự tố cáo, không tố cáo ADMIN, không trùng đơn?"}
    ValidateRpt -- "Không" --> ErrRpt["Từ chối gửi đơn và thông báo lỗi"]
    ErrRpt --> EndFail(["Dừng gửi đơn"])
    ValidateRpt -- "Có" --> Snapshot["Chụp dữ liệu phòng tại thời điểm gửi và lưu đơn Chờ xử lý"]
    Snapshot --> AdminView["Admin mở chi tiết đơn, ảnh bằng chứng và ngữ cảnh phòng"]
    AdminView --> ChooseAct{"Chọn chế tài xử lý?"}
    ChooseAct -- "Bác bỏ" --> ActDismiss["Đơn chuyển Từ chối"]
    ChooseAct -- "Cảnh báo" --> ActWarn["Bật cảnh báo xấu công khai, tăng số lần cảnh báo; Đơn Đã xử lý"]
    ChooseAct -- "Ẩn phòng" --> ActHide["Ẩn phòng vi phạm, ghi nhật ký, cảnh báo chủ trọ; Đơn Đã xử lý"]
    ChooseAct -- "Khóa tài khoản" --> ActBan["Khóa chủ trọ, thu hồi phiên, ẩn toàn bộ phòng, đóng đơn liên quan; Đơn Đã xử lý"]
    ActDismiss --> Notify["Gửi thông báo tới người tố cáo và chủ trọ"]
    ActWarn --> Notify
    ActHide --> Notify
    ActBan --> Notify
    Notify --> EndOk(["Hoàn tất xử lý vi phạm"])
```

*Hình 3.8: Sơ đồ hoạt động quy trình Gửi báo cáo vi phạm và Thi hành chế tài*

**Hướng dẫn vẽ trên Visual Paradigm AI Diagram Generator (`Activity Diagram`)**:
```text
Vẽ Activity Diagram có phân chia Swimlanes cho quy trình "Gửi báo cáo vi phạm và Admin thi hành chế tài" của hệ thống Roomi.

Các Swimlane gồm: Người báo cáo, Hệ thống Roomi, Quản trị viên.

Luồng hoạt động chi tiết:
1. Swimlane Người báo cáo: Chọn chủ trọ bị tố cáo, phòng tham chiếu (tùy chọn), loại vi phạm, mô tả chi tiết, đính kèm tối đa 5 ảnh bằng chứng và gửi đơn.
2. Swimlane Hệ thống Roomi: Kiểm tra điều kiện hợp lệ (không tự tố cáo, không tố cáo ADMIN, không trùng đơn chờ xử lý cùng đối tượng, phòng thuộc sở hữu chủ trọ).
   - Nếu không hợp lệ: Từ chối và kết thúc.
   - Nếu hợp lệ: Chụp dữ liệu phòng tại thời điểm gửi (roomSnapshot), sinh mã đơn BCxxxxxx và lưu trạng thái Chờ xử lý.
3. Swimlane Quản trị viên: Xem chi tiết đơn, ảnh bằng chứng, roomSnapshot, tổng số đơn tố cáo chủ trọ và chọn 1 trong 4 biện pháp kèm ghi chú bắt buộc:
   - Bác bỏ đơn -> Chuyển Từ chối.
   - Cảnh báo công khai -> Bật cảnh báo xấu, tăng bộ đếm cảnh báo, đơn Đã xử lý.
   - Ẩn phòng vi phạm -> Ẩn và dừng phòng đính kèm, ghi nhật ký, đơn Đã xử lý.
   - Khóa tài khoản -> Khóa vĩnh viễn chủ trọ, thu hồi mọi Refresh Token, ẩn toàn bộ phòng của chủ trọ và tự động đóng các đơn chờ xử lý liên quan, đơn Đã xử lý.
4. Merge Node tại swimlane Hệ thống Roomi: Gửi thông báo kết quả tới Người báo cáo và Chủ trọ -> Kết thúc.
```

---

### 3.5.2. Sơ đồ Tuần tự (Sequence Diagram)

#### a) Tuần tự Đăng ký và Xác thực OTP
Thể hiện chuỗi thông điệp giữa Khách vãng lai, Màn hình đăng ký, Bộ điều khiển xác thực, Dịch vụ OTP trên RAM, Dịch vụ Email và Kho dữ liệu người dùng qua hai pha gửi OTP và xác thực để lưu tài khoản mới.

```mermaid
sequenceDiagram
    actor Guest as "Khách vãng lai"
    participant UI as "RegisterPage (Boundary)"
    participant AuthCtrl as "AuthController (Control)"
    participant OtpSvc as "InMemoryOtpService (Control)"
    participant MailSvc as "EmailService (Control)"
    participant AuthSvc as "AuthService (Control)"
    participant UserRepo as "UserRepository (Entity)"

    Guest ->> UI: Nhập Email và nhấn Gửi mã OTP
    UI ->> AuthCtrl: POST /api/v1/auth/send-otp
    AuthCtrl ->> OtpSvc: sendRegistrationOtp(email)
    OtpSvc ->> UserRepo: existsByEmail(email)
    UserRepo -->> OtpSvc: false
    alt Email trùng hoặc gửi lại < 60 giây
        OtpSvc -->> AuthCtrl: Lỗi trùng email / chờ 60 giây
        AuthCtrl -->> UI: HTTP 409 / 429
        UI -->> Guest: Hiển thị thông báo lỗi
    else Hợp lệ
        OtpSvc ->> OtpSvc: Sinh OTP 6 số, lưu RAM 180 giây
        OtpSvc ->> MailSvc: sendOtpEmail(email, otpCode)
        MailSvc -->> OtpSvc: Đã gửi email
        OtpSvc -->> AuthCtrl: Thành công
        AuthCtrl -->> UI: HTTP 200 OK
        UI -->> Guest: Đếm ngược 60 giây chờ nhập OTP
    end

    Guest ->> UI: Nhập thông tin, mã OTP và nhấn Đăng ký
    UI ->> AuthCtrl: POST /api/v1/auth/register
    AuthCtrl ->> AuthSvc: register(request)
    AuthSvc ->> OtpSvc: verifyRegistrationOtp(email, otp)
    alt OTP sai hoặc hết hạn
        OtpSvc -->> AuthSvc: false (tăng bộ đếm sai)
        AuthSvc -->> AuthCtrl: Lỗi OTP không hợp lệ
        AuthCtrl -->> UI: HTTP 400
        UI -->> Guest: Yêu cầu nhập lại hoặc xin mã mới
    else OTP hợp lệ
        OtpSvc -->> AuthSvc: true (xóa OTP khỏi RAM)
        AuthSvc ->> UserRepo: save(User với mật khẩu BCrypt)
        UserRepo -->> AuthSvc: User đã lưu
        AuthSvc -->> AuthCtrl: AuthResponse
        AuthCtrl -->> UI: HTTP 201 Created
        UI -->> Guest: Thông báo đăng ký thành công
    end
```

*Hình 3.9: Sơ đồ tuần tự chức năng Đăng ký và Xác thực OTP*

**Hướng dẫn vẽ trên Visual Paradigm AI Diagram Generator (`Sequence Diagram`)**:
```text
Vẽ Sequence Diagram theo chuẩn BCE (Boundary, Control, Entity) cho Luồng chính chức năng "Đăng ký tài khoản và xác thực OTP" của hệ thống Roomi.

Các Lifeline gồm:
- Khách vãng lai (Actor)
- RegisterPage <<boundary>>
- AuthController <<control>>
- InMemoryOtpService <<control>>
- EmailService <<control>>
- AuthService <<control>>
- UserRepository <<entity>>

Trình tự Call và Reply Message (mũi tên nét đứt quay về):
1. Khách vãng lai Call RegisterPage: Nhập email và nhấn Gửi mã OTP.
2. RegisterPage Call AuthController: Gửi yêu cầu cấp OTP.
3. AuthController Call InMemoryOtpService: sendRegistrationOtp(email).
4. InMemoryOtpService Call UserRepository: Kiểm tra email chưa tồn tại; UserRepository Reply false.
5. InMemoryOtpService tự sinh OTP 6 số bằng SecureRandom và lưu RAM 180 giây, sau đó Call EmailService: Gửi email OTP; EmailService Reply thành công.
6. InMemoryOtpService Reply AuthController, AuthController Reply RegisterPage, RegisterPage Reply Khách vãng lai: Hiển thị đếm ngược 60 giây.
7. Khách vãng lai Call RegisterPage: Nhập đầy đủ thông tin, mã OTP và nhấn Đăng ký.
8. RegisterPage Call AuthController -> AuthService: register(request).
9. AuthService Call InMemoryOtpService: Xác thực OTP và xóa OTP dùng 1 lần; Reply hợp lệ.
10. AuthService Call UserRepository: Lưu tài khoản mới với mật khẩu băm BCrypt; UserRepository Reply User đã lưu.
11. AuthService Reply AuthController -> RegisterPage -> Khách vãng lai: Thông báo đăng ký thành công.
```

#### b) Tuần tự Tải ảnh, Đăng tin và Chấm điểm rủi ro tự động
Thể hiện chuỗi tương tác từ bước tải ảnh lên kho lưu trữ riêng tư kèm tính dHash và gắn Watermark, đến bước lưu phòng, chấm điểm rủi ro đa tiêu chí và ghi nhật ký kiểm toán.

```mermaid
sequenceDiagram
    actor Landlord as "Chủ trọ"
    participant UI as "RoomFormModal (Boundary)"
    participant FileCtrl as "FileController (Control)"
    participant HashUtil as "ImageHashUtil (Control)"
    participant RoomCtrl as "LandlordRoomController (Control)"
    participant RoomSvc as "RoomService (Control)"
    participant RiskSvc as "RoomRiskScoringService (Control)"
    participant RoomRepo as "RoomRepository (Entity)"
    participant AuditSvc as "RoomAuditLogService (Entity)"

    Landlord ->> UI: Chọn ảnh phòng trọ tải lên
    UI ->> FileCtrl: POST /api/files/upload-room-image
    FileCtrl ->> HashUtil: computeDHash(imageBytes)
    HashUtil -->> FileCtrl: dHash 64-bit
    FileCtrl -->> UI: imageUrl (Watermark), dHash, cảnh báo trùng sớm
    UI -->> Landlord: Hiển thị ảnh xem trước

    Landlord ->> UI: Điền thông tin phòng và nhấn Tạo phòng
    UI ->> RoomCtrl: POST /api/v1/landlord/rooms
    RoomCtrl ->> RoomSvc: createRoom(request)
    RoomSvc ->> RiskSvc: evaluateRoomRisk(landlordId, request)
    RiskSvc ->> RiskSvc: Quét văn bản, giá/cọc và đối soát dHash
    RiskSvc -->> RoomSvc: RoomRiskEvaluationResult (điểm, trạng thái)
    RoomSvc ->> RoomRepo: save(Room + RoomImages)
    RoomRepo -->> RoomSvc: Room đã lưu
    RoomSvc ->> AuditSvc: logAction(CREATED)
    AuditSvc -->> RoomSvc: Đã ghi nhật ký
    alt Bị khóa bản quyền ảnh hoặc Điểm > 60
        RoomSvc -->> RoomCtrl: Lỗi kiểm duyệt (403 / 400)
        RoomCtrl -->> UI: Trả thông báo lý do từ chối/khóa
        UI -->> Landlord: Hiển thị cảnh báo kiểm duyệt
    else Duyệt tự động hoặc Chờ Admin duyệt
        RoomSvc -->> RoomCtrl: RoomResponse
        RoomCtrl -->> UI: HTTP 200 OK
        UI -->> Landlord: Thông báo lưu phòng và trạng thái kiểm duyệt
    end
```

*Hình 3.10: Sơ đồ tuần tự Tải ảnh, Đăng tin và Kiểm duyệt tự động*

**Hướng dẫn vẽ trên Visual Paradigm AI Diagram Generator (`Sequence Diagram`)**:
```text
Vẽ Sequence Diagram theo chuẩn BCE cho quy trình "Tải ảnh dHash/Watermark, Đăng tin phòng trọ và Kiểm duyệt tự động" của hệ thống Roomi.

Các Lifeline gồm:
- Chủ trọ (Actor)
- RoomFormModal <<boundary>>
- FileController <<control>>
- ImageHashUtil <<control>>
- LandlordRoomController <<control>>
- RoomService <<control>>
- RoomRiskScoringService <<control>>
- RoomRepository <<entity>>
- RoomAuditLog <<entity>>

Trình tự Call và Reply Message (nét đứt quay lại):
1. Pha 1 - Tải ảnh: Chủ trọ Call RoomFormModal tải ảnh -> FileController lưu ảnh vào kho riêng tư, Call ImageHashUtil tính dHash 64-bit (Reply dHash), đối soát trùng ảnh sớm và Reply URL ảnh gắn Watermark về RoomFormModal -> Chủ trọ.
2. Pha 2 - Đăng tin & Kiểm duyệt: Chủ trọ Call RoomFormModal nhấn Tạo phòng -> LandlordRoomController -> RoomService.
3. RoomService Call RoomRiskScoringService: Chấm điểm rủi ro nội dung, kiểm tra giá/cọc và đối soát Hamming dHash với ảnh chủ trọ khác; RoomRiskScoringService Reply kết quả đánh giá (điểm, danh sách luật vi phạm, trạng thái phân luồng).
4. RoomService Call RoomRepository: Lưu thông tin phòng, amenities_mask và danh sách ảnh; Reply Room đã lưu.
5. RoomService Call RoomAuditLog: Ghi nhật ký CREATED bất biến; Reply hoàn tất.
6. RoomService Reply LandlordRoomController -> RoomFormModal -> Chủ trọ: Trả thông tin phòng và kết quả kiểm duyệt.
```

#### c) Tuần tự Điều chỉnh hợp đồng và Lập hóa đơn đa phương thức
Thể hiện tương tác giữa Chủ trọ, Bộ điều khiển và Dịch vụ hợp đồng/hóa đơn cùng Trợ lý tính cước khi tạo phiên bản hợp đồng kế thừa và lập hóa đơn chốt công tơ đa phương thức.

```mermaid
sequenceDiagram
    actor Landlord as "Chủ trọ"
    participant UI as "ContractAndBillUI (Boundary)"
    participant Ctrl as "Contract & Invoice Controller (Control)"
    participant ContractSvc as "ContractService (Control)"
    participant InvoiceSvc as "InvoiceService (Control)"
    participant CalcHelper as "InvoiceCalculationHelper (Control)"
    participant Repo as "Contract & Invoice Repository (Entity)"
    participant NotiRepo as "NotificationRepository (Entity)"

    Landlord ->> UI: Điều chỉnh hợp đồng (giá, hạn, lý do)
    UI ->> Ctrl: POST /contracts/{id}/amend
    Ctrl ->> ContractSvc: amendContract(id, request)
    ContractSvc ->> Repo: Chuyển bản cũ sang Đã thay thế
    Repo -->> ContractSvc: Đã đóng băng bản cũ
    ContractSvc ->> Repo: Tạo bản mới Đang hiệu lực (kế thừa khách, lastIndex)
    Repo -->> ContractSvc: Hợp đồng phiên bản mới
    ContractSvc ->> NotiRepo: Gửi thông báo tới khách thuê
    NotiRepo -->> ContractSvc: Đã lưu thông báo
    ContractSvc -->> Ctrl: ContractResponse
    Ctrl -->> UI: HTTP 200 OK
    UI -->> Landlord: Hiển thị phiên bản hợp đồng mới

    Landlord ->> UI: Nhập chỉ số công tơ và Lập hóa đơn tháng
    UI ->> Ctrl: POST /invoices
    Ctrl ->> InvoiceSvc: createInvoice(request)
    InvoiceSvc ->> CalcHelper: appendServiceItems theo BillingMethod
    CalcHelper -->> InvoiceSvc: Tổng tiền dịch vụ và cập nhật lastIndex
    InvoiceSvc ->> Repo: Lưu Invoice và InvoiceItems
    Repo -->> InvoiceSvc: Invoice đã lưu
    InvoiceSvc ->> NotiRepo: Thông báo phát hành hóa đơn cho khách đại diện
    NotiRepo -->> InvoiceSvc: Đã lưu thông báo
    InvoiceSvc -->> Ctrl: InvoiceResponse
    Ctrl -->> UI: HTTP 200 OK
    UI -->> Landlord: Hiển thị hóa đơn đã phát hành
```

*Hình 3.11: Sơ đồ tuần tự Điều chỉnh phiên bản hợp đồng và Lập hóa đơn đa phương thức*

**Hướng dẫn vẽ trên Visual Paradigm AI Diagram Generator (`Sequence Diagram`)**:
```text
Vẽ Sequence Diagram theo chuẩn BCE cho hai luồng cốt lõi: "Điều chỉnh phiên bản hợp đồng và Lập hóa đơn đa phương thức" trong hệ thống Roomi.

Các Lifeline gồm:
- Chủ trọ (Actor)
- ContractAndBillUI <<boundary>>
- LandlordController <<control>>
- ContractService <<control>>
- InvoiceService <<control>>
- InvoiceCalculationHelper <<control>>
- ContractInvoiceRepository <<entity>>
- NotificationRepository <<entity>>

Trình tự Call và Reply Message (nét đứt quay lại):
1. Luồng Điều chỉnh hợp đồng: Chủ trọ Call ContractAndBillUI -> LandlordController -> ContractService.amendContract().
2. ContractService Call ContractInvoiceRepository: Đánh dấu hợp đồng cũ là Đã thay thế, tạo bản mới Đang hiệu lực (tăng version, sao chép khách thuê, chuyển lời mời chờ và giữ nguyên lastIndex); Repository Reply bản mới.
3. ContractService Call NotificationRepository: Tạo thông báo thay đổi hợp đồng; Reply hoàn tất -> Reply về Giao diện Chủ trọ.
4. Luồng Lập hóa đơn: Chủ trọ Call ContractAndBillUI nhập chỉ số mới -> LandlordController -> InvoiceService.createInvoice().
5. InvoiceService Call InvoiceCalculationHelper: Tính cước theo 4 phương thức BillingMethod (công tơ, theo phòng, theo người, theo đơn vị) và phụ thu/giảm trừ; Helper Reply tổng tiền và danh sách dịch vụ cập nhật lastIndex.
6. InvoiceService Call ContractInvoiceRepository lưu Invoice + InvoiceItem, Call NotificationRepository gửi thông báo cước, sau đó Reply InvoiceResponse về Chủ trọ.
```

#### d) Tuần tự Chat nhóm ở ghép thời gian thực qua WebSocket
Thể hiện luồng tin nhắn từ lúc Người thuê nhập nội dung, kiểm tra bộ lọc an toàn ở giao diện, gửi thông điệp qua kết nối WebSocket lên máy chủ, xác thực tư cách thành viên nhóm, lưu tin nhắn vào CSDL và phát tán tức thì tới các thành viên đang kết nối.

```mermaid
sequenceDiagram
    actor Tenant as "Người thuê"
    participant ChatUI as "ChatClient & Filter (Boundary)"
    participant WsCtrl as "RoommateChatWebSocketController (Control)"
    participant ChatSvc as "RoommateGroupChatService (Control)"
    participant MsgRepo as "ChatMessageRepository (Entity)"
    participant Broker as "SimpMessagingTemplate (/topic)"

    Tenant ->> ChatUI: Nhập nội dung tin nhắn và nhấn Gửi
    ChatUI ->> ChatUI: Kiểm tra bằng chatContentFilter
    alt Chứa SĐT, link MXH, STK hoặc giục cọc
        ChatUI -->> Tenant: Chặn gửi và cảnh báo an toàn giao dịch
    else Nội dung hợp lệ
        ChatUI ->> WsCtrl: STOMP SEND /app/chat.send/{postId}
        WsCtrl ->> ChatSvc: saveAndBroadcastMessage(senderId, postId, content)
        ChatSvc ->> ChatSvc: Kiểm tra isMemberOfGroup
        alt Không phải thành viên đã duyệt
            ChatSvc -->> WsCtrl: Từ chối truy cập
            WsCtrl -->> ChatUI: Lỗi từ chối quyền gửi
        else Thành viên hợp lệ
            ChatSvc ->> MsgRepo: save(RoommateChatMessage)
            MsgRepo -->> ChatSvc: Tin nhắn đã lưu
            ChatSvc ->> Broker: convertAndSend /topic/roommate-chat/{postId}
            Broker -->> ChatUI: Phát tán tin nhắn thời gian thực
            ChatUI -->> Tenant: Hiển thị tin nhắn trong phòng chat
        end
    end
```

*Hình 3.12: Sơ đồ tuần tự Chat nhóm ở ghép thời gian thực qua WebSocket*

**Hướng dẫn vẽ trên Visual Paradigm AI Diagram Generator (`Sequence Diagram`)**:
```text
Vẽ Sequence Diagram theo chuẩn BCE cho luồng "Chat nhóm ở ghép thời gian thực qua STOMP WebSocket và Bộ lọc nội dung" của hệ thống Roomi.

Các Lifeline gồm:
- Người thuê (Actor)
- ChatClientUI <<boundary>>
- RoommateChatWebSocketController <<control>>
- RoommateGroupChatService <<control>>
- ChatMessageRepository <<entity>>
- MessageBrokerTopic <<boundary>>

Trình tự Call và Reply Message (nét đứt quay lại):
1. Người thuê Call ChatClientUI: Nhập tin nhắn và nhấn Gửi.
2. ChatClientUI tự kiểm tra nội dung qua bộ lọc Regex (chặn SĐT, link MXH, số TK ngân hàng, từ khóa giục chuyển cọc).
3. Nếu hợp lệ, ChatClientUI Call RoommateChatWebSocketController qua STOMP SEND (/app/chat.send/{postId}).
4. RoommateChatWebSocketController Call RoommateGroupChatService: Xác thực tư cách thành viên nhóm (tác giả bài đăng hoặc ứng viên đã được duyệt).
5. RoommateGroupChatService Call ChatMessageRepository: Lưu tin nhắn vào CSDL; Repository Reply bản ghi đã lưu.
6. RoommateGroupChatService Call MessageBrokerTopic (/topic/roommate-chat/{postId}): Phát tán tin nhắn thời gian thực.
7. MessageBrokerTopic Reply về ChatClientUI của các thành viên đang kết nối -> Hiển thị tin nhắn mới.
```

#### e) Tuần tự Gửi báo cáo vi phạm và Admin thi hành chế tài
Thể hiện chuỗi tương tác từ lúc Người dùng gửi đơn tố cáo kèm ảnh chụp ngữ cảnh phòng đến lúc Quản trị viên thẩm định và thi hành 1 trong 4 chế tài xử lý kèm gửi thông báo song song.

```mermaid
sequenceDiagram
    actor Reporter as "Người báo cáo"
    actor Admin as "Quản trị viên"
    participant UI as "ReportUI (Boundary)"
    participant Ctrl as "Report & Admin Controller (Control)"
    participant RptSvc as "ReportService (Control)"
    participant RptRepo as "LandlordReportRepository (Entity)"
    participant CoreRepo as "User & Room Repository (Entity)"
    participant NotiRepo as "NotificationRepository (Entity)"

    Reporter ->> UI: Chọn loại vi phạm, đính ảnh và Gửi báo cáo
    UI ->> Ctrl: POST /api/reports
    Ctrl ->> RptSvc: createReport(request)
    RptSvc ->> CoreRepo: Lấy thông tin phòng chụp roomSnapshot
    CoreRepo -->> RptSvc: Dữ liệu phòng
    RptSvc ->> RptRepo: Lưu đơn BCxxxxxx (Chờ xử lý)
    RptRepo -->> RptSvc: Đơn đã lưu
    RptSvc -->> Ctrl: ReportResponse
    Ctrl -->> UI: HTTP 201 Created
    UI -->> Reporter: Thông báo gửi báo cáo thành công

    Admin ->> UI: Chọn chế tài, nhập ghi chú và Xác nhận xử lý
    UI ->> Ctrl: POST /api/v1/admin/reports/{id}/handle
    Ctrl ->> RptSvc: handleReport(id, request)
    alt Bác bỏ / Cảnh báo / Ẩn phòng
        RptSvc ->> CoreRepo: Cập nhật cảnh báo hoặc ẩn phòng (nếu có)
        CoreRepo -->> RptSvc: Đã cập nhật
    else Khóa vĩnh viễn chủ trọ
        RptSvc ->> CoreRepo: Khóa user, thu hồi token, ẩn toàn bộ phòng
        CoreRepo -->> RptSvc: Đã thi hành khóa
        RptSvc ->> RptRepo: Đóng các đơn chờ xử lý liên quan
        RptRepo -->> RptSvc: Đã cập nhật
    end
    RptSvc ->> NotiRepo: Gửi thông báo cho Người báo cáo và Chủ trọ
    NotiRepo -->> RptSvc: Đã lưu thông báo
    RptSvc -->> Ctrl: ReportResponse
    Ctrl -->> UI: HTTP 200 OK
    UI -->> Admin: Hiển thị kết quả xử lý
```

*Hình 3.13: Sơ đồ tuần tự Gửi báo cáo vi phạm và Admin thi hành chế tài*

**Hướng dẫn vẽ trên Visual Paradigm AI Diagram Generator (`Sequence Diagram`)**:
```text
Vẽ Sequence Diagram theo chuẩn BCE cho luồng "Gửi báo cáo vi phạm và Admin thi hành chế tài" của hệ thống Roomi.

Các Lifeline gồm:
- Người báo cáo (Actor)
- Quản trị viên (Actor)
- ReportUI <<boundary>>
- ReportController <<control>>
- ReportService <<control>>
- LandlordReportRepository <<entity>>
- UserRoomRepository <<entity>>
- NotificationRepository <<entity>>

Trình tự Call và Reply Message (nét đứt quay lại):
1. Pha 1 - Gửi báo cáo: Người báo cáo Call ReportUI -> ReportController -> ReportService.createReport().
2. ReportService kiểm tra hợp lệ, Call UserRoomRepository lấy thông tin phòng để chụp roomSnapshot (Reply dữ liệu phòng), sau đó Call LandlordReportRepository lưu đơn mã BCxxxxxx ở trạng thái Chờ xử lý (Reply đơn đã lưu) -> Reply về Người báo cáo.
3. Pha 2 - Xử lý chế tài: Quản trị viên Call ReportUI chọn 1 trong 4 chế tài kèm ghi chú -> ReportController -> ReportService.handleReport().
4. ReportService Call UserRoomRepository cập nhật chế tài (cảnh báo xấu, ẩn phòng hoặc khóa tài khoản + thu hồi RefreshToken + ẩn toàn bộ phòng); Reply hoàn tất.
5. ReportService Call LandlordReportRepository cập nhật trạng thái đơn (và đóng các đơn chờ liên quan nếu khóa tài khoản); Reply hoàn tất.
6. ReportService Call NotificationRepository gửi thông báo tới Người báo cáo và Chủ trọ; Reply hoàn tất -> Reply kết quả về Quản trị viên.
```

---

### 3.5.3. Sơ đồ Trạng thái (State Machine Diagram)

#### a) Vòng đời trạng thái kiểm duyệt tin đăng phòng trọ
Mô tả các chuyển đổi trạng thái kiểm duyệt của phòng trọ: từ điểm khởi tạo khi chủ trọ đăng hoặc sửa tin đi qua bộ chấm điểm rủi ro để vào các trạng thái Đã duyệt, Chờ xét duyệt, Từ chối hoặc Khóa bản quyền ảnh, cùng các chuyển đổi hậu kiểm bởi Quản trị viên.

```mermaid
stateDiagram-v2
    [*] --> EVALUATING: Chủ trọ đăng hoặc sửa tin
    EVALUATING --> APPROVED: Điểm nhỏ hơn 30 và không trùng ảnh
    EVALUATING --> PENDING_REVIEW: Điểm từ 30 đến 60
    EVALUATING --> REJECTED: Điểm lớn hơn 60
    EVALUATING --> LOCKED_STOLEN_IMAGES: Trùng ảnh chủ trọ khác (Hamming <= 8)

    PENDING_REVIEW --> APPROVED: Admin phê duyệt
    PENDING_REVIEW --> REJECTED: Admin từ chối kèm lý do
    REJECTED --> EVALUATING: Chủ trọ chỉnh sửa và gửi lại
    APPROVED --> EVALUATING: Chủ trọ cập nhật thông tin
    LOCKED_STOLEN_IMAGES --> APPROVED: Admin xác minh chính chủ và mở khóa
```

*Hình 3.14: Sơ đồ trạng thái kiểm duyệt tin đăng phòng trọ*

**Hướng dẫn vẽ trên Visual Paradigm AI Diagram Generator (`State Machine Diagram`)**:
```text
Vẽ State Machine Diagram cho "Vòng đời trạng thái kiểm duyệt tin đăng phòng trọ" của hệ thống Roomi, đặt toàn bộ tên trạng thái bằng tiếng Anh:

Các trạng thái gồm:
- Initial State -> EVALUATING (Đang đánh giá rủi ro tự động)
- APPROVED (Phòng Còn trống, cho phép hiển thị công khai)
- PENDING_REVIEW (Tạm ẩn chờ Admin hậu kiểm)
- REJECTED (Phòng Ngừng sử dụng, ẩn khỏi sàn)
- LOCKED_STOLEN_IMAGES (Phòng Ngừng sử dụng, chặn chủ trọ chỉnh sửa)

Các chuyển tiếp (Transitions):
- Initial -> EVALUATING [Chủ trọ đăng hoặc sửa tin].
- EVALUATING -> APPROVED [Không trùng ảnh và điểm < 30].
- EVALUATING -> PENDING_REVIEW [Không trùng ảnh và 30 <= điểm <= 60].
- EVALUATING -> REJECTED [Không trùng ảnh và điểm > 60].
- EVALUATING -> LOCKED_STOLEN_IMAGES [Trùng ảnh chủ trọ khác với Hamming <= 8].
- PENDING_REVIEW -> APPROVED [Admin phê duyệt].
- PENDING_REVIEW -> REJECTED [Admin từ chối kèm lý do].
- APPROVED hoặc REJECTED -> EVALUATING [Chủ trọ cập nhật nội dung hoặc ảnh phòng].
- LOCKED_STOLEN_IMAGES -> APPROVED [Admin mở khóa sau khi xác minh chính chủ].
```

#### b) Vòng đời trạng thái Hợp đồng và Hóa đơn
Mô tả sự chuyển trạng thái song hành của Hợp đồng từ Đang hiệu lực sang Đã thay thế khi điều chỉnh hoặc Đã thanh lý khi kết thúc, cùng vòng đời Hóa đơn từ Nháp sang Chờ thanh toán/Đã hủy, Thanh toán một phần, Quá hạn, Đã thanh toán và nhánh hoàn tiền thanh lý.

```mermaid
stateDiagram-v2
    state "Contract Lifecycle" as ContractLifecycle {
        state "ACTIVE" as C_ACTIVE
        state "SUPERSEDED" as C_SUPERSEDED
        state "TERMINATED" as C_TERMINATED

        [*] --> C_ACTIVE: Tạo hợp đồng hoặc Điều chỉnh phiên bản
        C_ACTIVE --> C_SUPERSEDED: Chủ trọ điều chỉnh phiên bản mới
        C_ACTIVE --> C_TERMINATED: Thanh lý quyết toán cấn trừ cọc
        C_SUPERSEDED --> [*]
        C_TERMINATED --> [*]
    }

    state "Invoice Lifecycle" as InvoiceLifecycle {
        state "DRAFT" as I_DRAFT
        state "UNPAID" as I_UNPAID
        state "PARTIALLY_PAID" as I_PARTIAL
        state "OVERDUE" as I_OVERDUE
        state "PAID" as I_PAID
        state "PENDING_REFUND" as I_PREFUND
        state "REFUND" as I_REFUND
        state "CANCELLED" as I_CANCELLED

        [*] --> I_DRAFT: Lưu nháp hóa đơn
        [*] --> I_UNPAID: Phát hành hóa đơn hoặc Thanh lý thiếu cọc
        [*] --> I_PARTIAL: Thanh lý thiếu tiền sau khi trừ cọc
        [*] --> I_PAID: Thanh lý trừ vừa đủ tiền cọc
        [*] --> I_PREFUND: Thanh lý dư cọc chờ hoàn trả
        [*] --> I_REFUND: Thanh lý dư cọc đã hoàn ngay
        I_DRAFT --> I_UNPAID: Phát hành chính thức
        I_DRAFT --> I_CANCELLED: Hủy bản nháp
        I_UNPAID --> I_PARTIAL: Thu tiền một phần
        I_UNPAID --> I_PAID: Thu đủ toàn bộ
        I_UNPAID --> I_OVERDUE: Quá hạn thanh toán
        I_UNPAID --> I_CANCELLED: Hủy hóa đơn kèm lý do
        I_PARTIAL --> I_PAID: Thu nốt phần còn thiếu
        I_OVERDUE --> I_PAID: Thu đủ hóa đơn quá hạn
        I_PREFUND --> I_REFUND: Chủ trọ xác nhận đã hoàn tiền
    }
```

*Hình 3.15: Sơ đồ trạng thái Hợp đồng thuê phòng và Hóa đơn thanh toán*

**Hướng dẫn vẽ trên Visual Paradigm AI Diagram Generator (`State Machine Diagram`)**:
```text
Vẽ 2 State Machine Diagram song song cho "Vòng đời trạng thái Hợp đồng thuê phòng và Hóa đơn thanh toán" trong hệ thống Roomi, đặt toàn bộ tên trạng thái bằng tiếng Anh:

1. Máy trạng thái Hợp đồng (ContractStatus):
   - Initial -> ACTIVE (Tạo hợp đồng v1 hoặc sinh phiên bản mới).
   - ACTIVE -> SUPERSEDED [Chủ trọ điều chỉnh điều khoản / gia hạn tạo phiên bản v2+, đóng băng bản cũ] -> Final.
   - ACTIVE -> TERMINATED [Không còn hóa đơn tồn đọng và đã lập hóa đơn thanh lý] -> Final.

2. Máy trạng thái Hóa đơn (InvoiceStatus):
   - Initial -> DRAFT [Lưu nháp], UNPAID [Phát hành chính thức], PENDING_REFUND / REFUND [Thanh lý dư cọc], PAID [Thanh lý trừ vừa đủ cọc], PARTIALLY_PAID [Thanh lý thiếu cọc].
   - DRAFT -> UNPAID [Phát hành chính thức], DRAFT -> CANCELLED [Hủy nháp].
   - UNPAID -> PARTIALLY_PAID [Thu tiền < tổng tiền], UNPAID -> PAID [Thu đủ tiền], UNPAID -> OVERDUE [Quá hạn nộp], UNPAID -> CANCELLED [Hủy kèm lý do].
   - PARTIALLY_PAID hoặc OVERDUE -> PAID [Thu nốt phần còn lại].
   - PENDING_REFUND -> REFUND [Chủ trọ xác nhận đã hoàn trả tiền cọc dư].
```

#### c) Vòng đời trạng thái Hồ sơ xác minh chủ trọ và Đơn báo cáo vi phạm
Mô tả quá trình chuyển đổi của Hồ sơ xác minh chủ trọ từ Chưa xác minh sang Chờ duyệt, Đã xác minh hoặc Từ chối và nộp lại, cùng trạng thái Đơn báo cáo vi phạm từ Chờ xử lý sang Đã xử lý hoặc Từ chối.

```mermaid
stateDiagram-v2
    state "Landlord Verification Status" as VerificationState {
        state "UNVERIFIED" as V_UNVERIFIED
        state "PENDING" as V_PENDING
        state "VERIFIED" as V_VERIFIED
        state "REJECTED" as V_REJECTED

        [*] --> V_UNVERIFIED: Tài khoản Chủ trọ mới
        V_UNVERIFIED --> V_PENDING: Nộp hồ sơ và ảnh giấy tờ
        V_PENDING --> V_VERIFIED: Admin phê duyệt và cấp huy hiệu
        V_PENDING --> V_REJECTED: Admin từ chối kèm lý do
        V_REJECTED --> V_PENDING: Chủ trọ bổ sung và nộp lại hồ sơ
        V_VERIFIED --> [*]
    }

    state "Violation Report Status" as ReportState {
        state "PENDING" as R_PENDING
        state "RESOLVED" as R_RESOLVED
        state "REJECTED" as R_REJECTED

        [*] --> R_PENDING: Người dùng gửi tố cáo
        R_PENDING --> R_RESOLVED: Admin thi hành Cảnh báo, Ẩn phòng hoặc Khóa tài khoản
        R_PENDING --> R_REJECTED: Admin bác bỏ đơn tố cáo
        R_RESOLVED --> [*]
        R_REJECTED --> [*]
    }
```

*Hình 3.16: Sơ đồ trạng thái Hồ sơ xác minh chủ trọ và Đơn báo cáo vi phạm*

**Hướng dẫn vẽ trên Visual Paradigm AI Diagram Generator (`State Machine Diagram`)**:
```text
Vẽ 2 State Machine Diagram cho "Hồ sơ xác minh chủ trọ và Đơn báo cáo vi phạm" trong hệ thống Roomi, đặt toàn bộ tên trạng thái bằng tiếng Anh:

1. Hồ sơ xác minh chủ trọ (LandlordVerificationStatus):
   - Initial -> UNVERIFIED (Tài khoản chủ trọ mới).
   - UNVERIFIED -> PENDING [Chủ trọ tải ảnh giấy tờ và gửi hồ sơ].
   - PENDING -> VERIFIED [Admin phê duyệt, bật huy hiệu Chủ trọ đã xác minh] -> Final.
   - PENDING -> REJECTED [Admin từ chối kèm lý do].
   - REJECTED -> PENDING [Chủ trọ xem lý do và nộp lại hồ sơ mới].

2. Đơn báo cáo vi phạm (ReportStatus):
   - Initial -> PENDING [Người dùng gửi báo cáo kèm ảnh bằng chứng và bản chụp phòng].
   - PENDING -> RESOLVED [Admin chọn Cảnh báo công khai, Ẩn phòng hoặc Khóa tài khoản chủ trọ] -> Final.
   - PENDING -> REJECTED [Admin chọn Bác bỏ đơn] -> Final.
```

---

### 3.5.4. Sơ đồ Giao tiếp (Communication Diagram)

#### a) Giao tiếp trong luồng Đăng tin – Kiểm duyệt tự động – Hậu kiểm và Báo cáo vi phạm
Thể hiện cấu trúc liên kết giữa các đối tượng tác nhân, điều khiển và dịch vụ nghiệp vụ trong quy trình đăng tin phòng trọ, đánh giá rủi ro, đối soát bản quyền ảnh, hậu kiểm của Quản trị viên và xử lý báo cáo vi phạm, kèm đánh số thứ tự thông điệp tuần tự.

```mermaid
flowchart LR
    Landlord["Chủ trọ"]
    User["Người dùng"]
    Admin["Quản trị viên"]
    RoomCtrl["Controller Phòng trọ"]
    RoomSvc["Dịch vụ Phòng trọ"]
    RiskSvc["Dịch vụ Chấm điểm Rủi ro"]
    HashUtil["Bộ tính dHash và Quét nội dung"]
    AuditSvc["Dịch vụ Nhật ký Kiểm toán"]
    RptCtrl["Controller Báo cáo"]
    RptSvc["Dịch vụ Báo cáo Vi phạm"]
    NotiSvc["Dịch vụ Thông báo"]

    Landlord -- "1: Tạo / Cập nhật phòng" --> RoomCtrl
    RoomCtrl -- "1.1: createOrUpdateRoom" --> RoomSvc
    RoomSvc -- "1.2: evaluateRoomRisk" --> RiskSvc
    RiskSvc -- "1.3: Quét văn bản và đối soát dHash" --> HashUtil
    RoomSvc -- "1.4: Ghi lịch sử bất biến" --> AuditSvc

    Admin -- "2: Hậu kiểm phòng" --> RoomCtrl
    User -- "3: Gửi đơn tố cáo" --> RptCtrl
    Admin -- "4: Thi hành chế tài" --> RptCtrl
    RptCtrl -- "4.1: handleReport" --> RptSvc
    RptSvc -- "4.2: Ẩn phòng / Ghi nhật ký" --> RoomSvc
    RptSvc -- "4.3: Gửi thông báo kết quả" --> NotiSvc
```

*Hình 3.17: Sơ đồ giao tiếp trong luồng Đăng tin – Kiểm duyệt – Hậu kiểm và Báo cáo vi phạm*

**Hướng dẫn vẽ trên Visual Paradigm AI Diagram Generator (`Communication Diagram`)**:
```text
Vẽ Communication Diagram (Collaboration Diagram) cho luồng "Đăng tin phòng trọ – Kiểm duyệt tự động – Hậu kiểm và Báo cáo vi phạm" của hệ thống Roomi.

Các đối tượng tham gia:
- :Chủ trọ (Actor), :Người báo cáo (Actor), :Quản trị viên (Actor)
- :LandlordRoomController, :RoomService, :RoomRiskScoringService, :ImageHashUtil, :RoomAuditLogService
- :ReportController, :ReportService, :NotificationService

Các liên kết và thông điệp đánh số phân cấp:
- 1: Chủ trọ -> LandlordRoomController: Gửi yêu cầu đăng/cập nhật phòng.
- 1.1: LandlordRoomController -> RoomService: Xử lý tạo/cập nhật phòng.
- 1.2: RoomService -> RoomRiskScoringService: Đánh giá rủi ro nội dung, giá/cọc và ảnh.
- 1.2.1: RoomRiskScoringService -> ImageHashUtil: Đối soát dHash (Hamming <= 8) và quét mẫu văn bản.
- 1.3: RoomService -> RoomAuditLogService: Lưu nhật ký kiểm toán bất biến.
- 2: Quản trị viên -> LandlordRoomController -> RoomService: Hậu kiểm (Phê duyệt / Từ chối / Mở khóa).
- 3: Người báo cáo -> ReportController -> ReportService: Gửi đơn báo cáo kèm ảnh và chụp ngữ cảnh phòng.
- 4: Quản trị viên -> ReportController -> ReportService: Thi hành chế tài (Bác bỏ / Cảnh báo / Ẩn phòng / Khóa tài khoản).
- 4.1: ReportService -> RoomService: Ẩn/dừng phòng vi phạm nếu áp dụng Ẩn phòng hoặc Khóa tài khoản.
- 4.2: ReportService -> NotificationService: Gửi thông báo kết quả tới người báo cáo và chủ trọ.
```

#### b) Giao tiếp trong luồng Vận hành Hợp đồng – Hóa đơn – Thanh lý cấn trừ cọc
Thể hiện sự phối hợp và thứ tự thông điệp giữa Chủ trọ, Người thuê và các thành phần quản lý hợp đồng, tính cước hóa đơn, cập nhật trạng thái phòng và thông báo xuyên suốt quá trình tạo/điều chỉnh hợp đồng, lập hóa đơn định kỳ, báo chuyển khoản và quyết toán thanh lý.

```mermaid
flowchart LR
    Landlord["Chủ trọ"]
    Tenant["Người thuê"]
    ContractCtrl["Controller Hợp đồng"]
    ContractSvc["Dịch vụ Hợp đồng"]
    RoomRepo["Kho Phòng trọ"]
    InvCtrl["Controller Hóa đơn"]
    InvSvc["Dịch vụ Hóa đơn"]
    CalcHelper["Trợ lý Tính cước Đa phương thức"]
    NotiRepo["Kho Thông báo"]

    Landlord -- "1: Tạo / Điều chỉnh / Thanh lý HĐ" --> ContractCtrl
    ContractCtrl -- "1.1: Xử lý nghiệp vụ HĐ" --> ContractSvc
    ContractSvc -- "1.2: Cập nhật Đang thuê / Còn trống" --> RoomRepo
    ContractSvc -- "1.3: Hóa đơn thanh lý cấn trừ cọc" --> InvSvc
    ContractSvc -- "1.4: Thông báo điều chỉnh" --> NotiRepo

    Landlord -- "2: Lập hóa đơn & Thu tiền" --> InvCtrl
    Tenant -- "3: Báo đã chuyển khoản" --> InvCtrl
    InvCtrl -- "2.1 / 3.1: Xử lý hóa đơn" --> InvSvc
    InvSvc -- "2.2: Tính tiền theo BillingMethod" --> CalcHelper
    InvSvc -- "2.3 / 3.2: Gửi thông báo nhắc/phát hành" --> NotiRepo
```

*Hình 3.18: Sơ đồ giao tiếp trong luồng Vận hành Hợp đồng – Hóa đơn – Thanh lý cấn trừ cọc*

**Hướng dẫn vẽ trên Visual Paradigm AI Diagram Generator (`Communication Diagram`)**:
```text
Vẽ Communication Diagram (Collaboration Diagram) cho luồng "Vận hành Hợp đồng – Tính cước Hóa đơn – Thanh lý cấn trừ cọc" của hệ thống Roomi.

Các đối tượng tham gia:
- :Chủ trọ (Actor), :Người thuê (Actor)
- :ContractController, :ContractService, :RoomRepository
- :InvoiceController, :InvoiceService, :InvoiceCalculationHelper, :NotificationRepository

Các liên kết và thông điệp đánh số phân cấp:
- 1: Chủ trọ -> ContractController: Tạo hợp đồng / Điều chỉnh phiên bản / Thanh lý hợp đồng.
- 1.1: ContractController -> ContractService: Thực thi quy trình hợp đồng.
- 1.2: ContractService -> RoomRepository: Chuyển trạng thái phòng Đang thuê hoặc Còn trống.
- 1.3: ContractService -> InvoiceService: Kiểm tra hóa đơn tồn đọng và lập hóa đơn thanh lý cấn trừ cọc.
- 1.4: ContractService -> NotificationRepository: Gửi thông báo điều chỉnh/thanh lý tới khách thuê.
- 2: Chủ trọ -> InvoiceController: Lập hóa đơn định kỳ / Xác nhận thu tiền.
- 2.1: InvoiceController -> InvoiceService: Xử lý tạo hoặc cập nhật thanh toán hóa đơn.
- 2.2: InvoiceService -> InvoiceCalculationHelper: Tính cước theo 4 phương thức BillingMethod và phụ thu/giảm trừ.
- 2.3: InvoiceService -> NotificationRepository: Gửi thông báo phát hành hóa đơn tới khách đại diện.
- 3: Người thuê -> InvoiceController -> InvoiceService -> NotificationRepository: Xác nhận đã chuyển khoản và gửi thông báo nhắc chủ trọ gạch nợ.
```
