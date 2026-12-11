# CHƯƠNG 3: PHÂN TÍCH HỆ THỐNG – NHÓM CHỨC NĂNG XÁC THỰC, XÁC MINH, KIỂM DUYỆT VÀ XỬ LÝ VI PHẠM (ROOMI)

Tài liệu này trình bày nội dung phân tích hệ thống cho **Chương 3** của báo cáo đồ án tốt nghiệp **Roomi**, tập trung vào **7 Use Case cốt lõi** thuộc phân hệ định danh, bảo vệ tin cậy sàn giao dịch và phòng chống gian lận:

| Mã UC | Tên Use Case | Tác nhân chính |
| :--- | :--- | :--- |
| **UC01** | Đăng ký và xác thực OTP | Khách vãng lai (`Guest`), Hệ thống Email |
| **UC03** | Xác minh chủ trọ (giấy tờ nhà) | Chủ trọ (`Landlord`) |
| **UC04** | Admin duyệt xác minh giấy tờ nhà | Quản trị viên (`Admin`) |
| **UC05** | Đăng tin phòng trọ | Chủ trọ (`Landlord`) |
| **UC06** | Hệ thống kiểm duyệt tự động | Hệ thống (`System`) |
| **UC07** | Admin duyệt tin đăng chờ xét | Quản trị viên (`Admin`) |
| **UC19** | Gửi báo cáo vi phạm | Người dùng đã đăng nhập (`Tenant` / `Landlord`), Quản trị viên (`Admin`) |

---

## 3.1. Yêu cầu chức năng (Functional Requirements)

Mục tiêu của nhóm chức năng này là trả lời câu hỏi **"Hệ thống sẽ làm gì?"** để đảm bảo danh tính tài khoản, tính pháp lý của chủ trọ, tính minh bạch của tin đăng và cơ chế giám sát cộng đồng.

### 3.1.1. Phân hệ Đăng ký & Xác thực tài khoản (UC01)
- **FR-01.1 (Cấp phát mã OTP đăng ký qua Email)**: Khi người dùng nhập địa chỉ email và yêu cầu gửi mã xác thực, hệ thống phải kiểm tra email chưa tồn tại trên hệ thống, áp dụng giới hạn tần suất gửi lại, sinh mã OTP 6 chữ số ngẫu nhiên an toàn, lưu tạm thời kèm thời hạn sử dụng và gửi mã đến email người dùng.
- **FR-01.2 (Xác thực OTP và tạo tài khoản)**: Hệ thống cho phép người dùng điền thông tin tài khoản (họ tên, tên đăng nhập, mật khẩu, email, số điện thoại, vai trò `ROLE_TENANT` hoặc `ROLE_LANDLORD`) cùng mã OTP 6 số. Hệ thống xác thực mã OTP hợp lệ, chưa hết hạn và chưa vượt quá số lần thử sai; chỉ sau khi xác thực thành công mới băm mật khẩu và khởi tạo tài khoản ở trạng thái `ACTIVE`.
- **FR-01.3 (Chống leo thang đặc quyền)**: Hệ thống tuyệt đối ngăn chặn việc đăng ký tài khoản với vai trò Quản trị viên (`ROLE_ADMIN`) thông qua luồng đăng ký công khai.

### 3.1.2. Phân hệ Xác minh chủ trọ & Phê duyệt giấy tờ nhà (UC03, UC04)
- **FR-03.1 (Nộp hồ sơ xác minh quyền chủ trọ)**: Hệ thống cho phép chủ trọ lựa chọn loại hồ sơ pháp lý (`OWNERSHIP_CERTIFICATE` – Giấy chứng nhận quyền sở hữu nhà/đất hoặc `AUTHORIZATION_CONTRACT` – Hợp đồng ủy quyền quản lý/cho thuê), nhập địa chỉ bất động sản, số hiệu giấy tờ, ghi chú và tải lên tối thiểu 1 hình ảnh minh chứng.
- **FR-03.2 (Lưu trữ bảo mật và theo dõi trạng thái hồ sơ)**: Hệ thống lưu tệp minh chứng vào vùng lưu trữ riêng tư tách biệt khỏi thư mục công khai, gán mã khóa định danh duy nhất (`fileKey`), chuyển trạng thái hồ sơ và trạng thái xác minh của chủ trọ sang `PENDING`, đồng thời cho phép chủ trọ xem lại trạng thái mới nhất (`UNVERIFIED`, `PENDING`, `VERIFIED`, `REJECTED`) và nộp lại hồ sơ nếu bị từ chối.
- **FR-04.1 (Tra cứu và thống kê hồ sơ chờ duyệt)**: Hệ thống cung cấp cho Quản trị viên bảng thống kê tổng quan số lượng hồ sơ theo từng trạng thái (`total`, `pending`, `verified`, `rejected`), hỗ trợ tìm kiếm theo từ khóa (tên, email, SĐT, địa chỉ, số hiệu giấy tờ), lọc theo trạng thái, phân trang phía máy chủ và xem ảnh giấy tờ trực tiếp thông qua cơ chế kiểm soát quyền truy cập.
- **FR-04.2 (Phê duyệt hoặc từ chối hồ sơ xác minh)**: Quản trị viên có thể phê duyệt hồ sơ (cấp huy hiệu **Chủ trọ xác minh** – `landlordVerified = true`, lưu dấu thời gian và người duyệt) hoặc từ chối hồ sơ kèm lý do bắt buộc để chủ trọ bổ sung, nộp lại.

### 3.1.3. Phân hệ Đăng tin phòng trọ & Kiểm duyệt đa lớp (UC05, UC06, UC07)
- **FR-05.1 (Tải ảnh phòng trọ và cảnh báo trùng lặp sớm)**: Khi chủ trọ tải lên hình ảnh phòng trọ, hệ thống tự động tính mã băm cảm nhận **dHash 64-bit**, lưu ảnh gốc vào kho lưu trữ riêng tư, trả về đường dẫn ảnh có đóng dấu bản quyền (**Watermark** động) và đối soát sớm với kho ảnh của các chủ trọ khác để cảnh báo ngay nếu phát hiện dấu hiệu trùng lặp hình ảnh.
- **FR-05.2 (Tạo mới và cập nhật tin phòng trọ)**: Chủ trọ nhập thông tin phòng (tòa nhà liên kết hoặc phòng độc lập, vị trí Tỉnh/Phường/địa chỉ/tọa độ bản đồ, tên phòng, tầng, diện tích, giá thuê niêm yết, tiền cọc tiêu chuẩn, sức chứa tối đa, mức độ nội thất, tiện nghi, dịch vụ, mô tả, ảnh đại diện và danh sách ảnh). Hệ thống tự động kế thừa vị trí/địa chỉ từ tòa nhà nếu thuộc tòa nhà và ghi nhận lịch sử thay đổi (`RoomAuditLog`).
- **FR-06.1 (Chấm điểm rủi ro nội dung và giá/cọc tự động)**: Ngay tại thời điểm tạo hoặc cập nhật tin đăng (kích hoạt tự động bởi UC05), hệ thống phân tích văn bản kết hợp (tên phòng, mô tả, địa chỉ) để phát hiện số điện thoại, liên kết mạng xã hội/mời giao dịch ngoài sàn, số tài khoản ngân hàng hoặc cụm từ giục chuyển cọc; đồng thời kiểm tra bất thường giá thuê quá thấp, tiền cọc quá cao hoặc bằng 0 để tính tổng điểm rủi ro (`riskScore`) và danh sách luật vi phạm chi tiết (`triggeredRules`).
- **FR-06.2 (Phát hiện sao chép ảnh bằng dHash & phân luồng tự động)**: Hệ thống đối soát mã băm `dHash` của toàn bộ ảnh tin đăng với ảnh của các chủ trọ khác qua khoảng cách Hamming. Tùy kết quả, hệ thống tự động phân luồng tin đăng thành 1 trong 4 trạng thái kiểm duyệt: `APPROVED` (tự động duyệt công khai), `PENDING_REVIEW` (tạm ẩn chờ Admin xét), `REJECTED` (tự động từ chối), hoặc `LOCKED_STOLEN_IMAGES` (khóa ngay do vi phạm bản quyền ảnh).
- **FR-07.1 (Quản lý danh sách tin cần kiểm duyệt và xem hồ sơ rủi ro)**: Hệ thống cho phép Quản trị viên lọc các phòng theo `moderationStatus` hoặc ngưỡng `minRiskScore`, xem chi tiết thông tin phòng, phân tích từng luật rủi ro bị kích hoạt (`riskEvaluation`) và dòng thời gian nhật ký chỉnh sửa/kiểm duyệt (`auditLogs`).
- **FR-07.2 (Ra quyết định kiểm duyệt thủ công)**: Quản trị viên thực hiện **Phê duyệt** (chuyển sang `APPROVED`, `AVAILABLE`, công khai `isPublic = true`), **Từ chối** kèm lý do (chuyển `REJECTED`, `STOPPED`, `isPublic = false`), hoặc **Mở khóa** đối với tin bị khóa bản quyền ảnh sau khi đã xác minh chính chủ; mọi quyết định đều được ghi vào `RoomAuditLog`.

### 3.1.4. Phân hệ Báo cáo vi phạm & Thi hành chế tài (UC19)
- **FR-19.1 (Tìm kiếm đối tượng và gửi đơn báo cáo vi phạm)**: Người dùng đã đăng nhập có thể gửi đơn báo cáo trực tiếp từ trang chi tiết phòng trọ (tự động gắn thông tin chủ trọ và tùy chọn đính kèm phòng đang xem) hoặc tìm kiếm tài khoản trên hệ thống theo tên đăng nhập, họ tên, email để báo cáo; chọn loại vi phạm (`DEPOSIT_FRAUD`, `FAKE_INFO`, `HARASSMENT`, `OTHER`), nhập mô tả chi tiết và đính kèm tối đa 5 ảnh bằng chứng.
- **FR-19.2 (Lưu ảnh chụp ngữ cảnh phòng và theo dõi lịch sử báo cáo)**: Khi báo cáo có đính kèm phòng trọ, hệ thống chụp lại thông tin phòng tại thời điểm báo cáo (`roomSnapshot`) để đảm bảo tính toàn vẹn bằng chứng ngay cả khi chủ trọ sửa tin sau đó; đồng thời cung cấp trang theo dõi danh sách và kết quả xử lý các đơn đã gửi.
- **FR-19.3 (Admin tiếp nhận và thi hành chế tài xử lý)**: Quản trị viên xem danh sách đơn báo cáo (lọc theo trạng thái, loại vi phạm, từ khóa), xem tổng số đơn liên quan đến chủ trọ bị tố cáo và thi hành 1 trong 4 biện pháp xử lý kèm ghi chú kết luận: bác bỏ đơn (`DISMISS`), cảnh báo xấu công khai (`WARN_USER`), ẩn phòng vi phạm (`HIDE_ROOM`), hoặc khóa vĩnh viễn tài khoản chủ trọ kèm ẩn toàn bộ phòng và đóng đồng loạt các đơn đang chờ liên quan (`BAN_USER`). Hệ thống tự động gửi thông báo (`Notification`) đến các bên liên quan.

---

## 3.2. Yêu cầu phi chức năng (Non-functional Requirements)

| Nhóm yêu cầu | Mã | Mô tả chi tiết yêu cầu hệ thống |
| :--- | :--- | :--- |
| **Bảo mật & Xác thực** | **NFR-01** | Mật khẩu người dùng phải được mã hóa một chiều bằng thuật toán **BCrypt** trước khi lưu xuống cơ sở dữ liệu; không lưu mật khẩu dạng văn bản thuần. |
| **Bảo mật OTP** | **NFR-02** | Mã OTP gồm 6 chữ số sinh từ bộ sinh số ngẫu nhiên an toàn mật mã (`SecureRandom`), chỉ sử dụng một lần (xóa ngay sau khi xác thực thành công), hết hạn sau **180 giây**, giới hạn gửi lại **60 giây/lần** và tối đa **5 lần nhập sai**. |
| **Bảo mật tài liệu nhạy cảm** | **NFR-03** | Ảnh giấy tờ nhà đất (UC03/UC04) và ảnh gốc phòng trọ (UC05) phải lưu tại vùng lưu trữ riêng tư ngoài thư mục web công khai, định danh bằng UUID (`fileKey`), kiểm tra chống tấn công **Path Traversal**, và chỉ cho phép **Admin** hoặc **chính chủ sở hữu** xem/tải với header `Cache-Control: private, no-cache, no-store` và `X-Content-Type-Options: nosniff`. |
| **Bảo vệ bản quyền ảnh** | **NFR-04** | Toàn bộ ảnh phòng trọ khi hiển thị công khai cho người tìm phòng phải đi qua luồng đóng dấu bản quyền động (**Watermark**) và ngăn tải trực tiếp ảnh gốc. |
| **Kiểm soát truy cập (RBAC)** | **NFR-05** | Hệ thống sử dụng JWT Stateless kết hợp `@PreAuthorize` ở tầng API và `ProtectedRoute` ở tầng giao diện: các tác vụ duyệt hồ sơ xác minh (UC04), duyệt phòng (UC07) và thi hành chế tài báo cáo (UC19) chỉ cho phép `ROLE_ADMIN`; quản lý phòng thuộc sở hữu chỉ cho phép chủ sở hữu hoặc `ROLE_ADMIN`. |
| **Toàn vẹn dữ liệu & Giao dịch** | **NFR-06** | Các nghiệp vụ ghi nhiều bảng (duyệt xác minh cập nhật đồng thời hồ sơ và tài khoản; đăng tin lưu phòng, ảnh và audit log; xử lý báo cáo khóa tài khoản, ẩn phòng và tạo thông báo) phải nằm trong giao dịch `@Transactional` đảm bảo tính nguyên tử (ACID). |
| **Hiệu năng & Phân trang** | **NFR-07** | Các danh sách tra cứu lớn (hồ sơ xác minh, báo cáo vi phạm, danh sách phòng) phải thực hiện lọc, sắp xếp và phân trang trực tiếp tại tầng cơ sở dữ liệu qua `Pageable` và trả về cấu trúc `PageResponse`. Bộ nhớ lưu OTP tự động dọn dẹp các mã quá hạn định kỳ mỗi **60 giây**. |
| **Truy vết & Kiểm toán** | **NFR-08** | Mọi thao tác tạo, cập nhật, phê duyệt, từ chối, mở khóa hoặc ẩn phòng đều phải được lưu vết bất biến trong nhật ký kiểm duyệt (`room_audit_logs`) kèm trạng thái trước/sau, điểm rủi ro và người thực hiện. |

---

## 3.3. Quy tắc nghiệp vụ (Business Rules)

| Mã BR | UC liên quan | Phát biểu quy tắc nghiệp vụ |
| :--- | :--- | :--- |
| **BR-01** | UC01 | Mỗi email và tên đăng nhập chỉ được đăng ký cho một tài khoản duy nhất trong hệ thống. |
| **BR-02** | UC01 | Mã OTP đăng ký có thời hạn **3 phút (180 giây)**, khoảng cách tối thiểu giữa hai lần gửi cho cùng một email là **60 giây**, và tối đa **5 lần xác thực sai**; vượt quá 5 lần mã bị hủy và phải yêu cầu mã mới. |
| **BR-03** | UC01 | Người dùng tự đăng ký qua cổng công khai chỉ được chọn vai trò `ROLE_TENANT` hoặc `ROLE_LANDLORD` (mặc định `ROLE_TENANT`); nghiêm cấm khởi tạo `ROLE_ADMIN`. |
| **BR-04** | UC03 | Hồ sơ xác minh chủ trọ bắt buộc phải chọn loại tài liệu (`OWNERSHIP_CERTIFICATE` hoặc `AUTHORIZATION_CONTRACT`) và đính kèm **tối thiểu 1 tệp ảnh hợp lệ**. |
| **BR-05** | UC03, UC04 | Khi nộp hồ sơ mới, trạng thái xác minh chuyển sang `PENDING` và xóa lý do từ chối cũ. Khi Admin từ chối (`REJECTED`), bắt buộc phải nhập lý do từ chối rõ ràng. |
| **BR-06** | UC04 | Khi Admin phê duyệt hồ sơ (`VERIFIED`), hệ thống đồng thời bật cờ `landlordVerified = true` cho tài khoản chủ trọ để hiển thị huy hiệu **Chủ trọ đã xác minh** trên toàn sàn và mở rộng độ tin cậy cho tin đăng. |
| **BR-07** | UC05 | Tên phòng không được trùng trong cùng một tòa nhà (hoặc trong cùng danh sách phòng độc lập của cùng chủ trọ). Giá thuê phải `> 0`, tiền cọc `>= 0`, sức chứa `>= 1`, diện tích `> 0`. |
| **BR-08** | UC05 | Tin đăng phòng trọ ở chế độ công khai (`isPublic = true`) bắt buộc phải có **tối thiểu 3 ảnh thực tế** của phòng trọ. |
| **BR-09** | UC05 | Phòng đang ở trạng thái bị khóa vi phạm bản quyền ảnh (`LOCKED_STOLEN_IMAGES`) không được phép chỉnh sửa bởi chủ trọ cho đến khi Quản trị viên xác minh và mở khóa. |
| **BR-10** | UC05 | Không được xóa phòng trọ nếu phòng đã từng phát sinh hợp đồng hoặc đang có đơn báo xấu `PENDING` hoặc từng bị xử lý ẩn phòng/khóa tài khoản (`HIDE_ROOM`, `BAN_USER`). |
| **BR-11** | UC06 | Bộ quy tắc chấm điểm rủi ro nội dung & giá/cọc của hệ thống được cộng dồn theo bảng trọng số sau: <br> - Chứa số điện thoại: **+25 điểm** (`RISK_PHONE_DETECTED`) <br> - Chứa liên kết mạng xã hội / mời chat ngoài sàn: **+30 điểm** (`RISK_SOCIAL_LINK_DETECTED`) <br> - Chứa số tài khoản ngân hàng hoặc cụm từ giục cọc gấp: **+40 điểm** (`RISK_BANK_PREPAY_DETECTED`) <br> - Giá thuê niêm yết `> 0` và `< 500.000 VNĐ/tháng`: **+30 điểm** (`RISK_PRICE_TOO_LOW`) <br> - Tiền cọc `> 3 × giá niêm yết`: **+20 điểm** (`RISK_DEPOSIT_TOO_HIGH`) <br> - Tiền cọc `= 0 VNĐ`: **+10 điểm** (`RISK_ZERO_DEPOSIT`) |
| **BR-12** | UC06 | Đối soát bản quyền hình ảnh dùng thuật toán **dHash 64-bit** so sánh với ảnh của **các chủ trọ khác**; nếu khoảng cách Hamming **<= 8**, ảnh bị kết luận trùng lặp/sao chép trái phép (`VIOLATION_STOLEN_IMAGE`, gán **100 điểm rủi ro**). |
| **BR-13** | UC06 | Ngưỡng phân luồng kiểm duyệt tự động (ưu tiên kiểm tra trộm ảnh trước): <br> - Phát hiện trộm ảnh: `LOCKED_STOLEN_IMAGES`, trạng thái phòng `STOPPED`, ẩn khỏi sàn (`isPublic = false`) và từ chối lưu thông công khai (HTTP 403). <br> - `riskScore > 60`: `REJECTED`, `STOPPED`, `isPublic = false` và trả thông báo từ chối (HTTP 400). <br> - `30 <= riskScore <= 60`: `PENDING_REVIEW`, giữ `isPublic = false` để chuyển Quản trị viên xét duyệt thủ công. <br> - `riskScore < 30`: `APPROVED`, cho phép `isPublic` theo lựa chọn của chủ trọ. |
| **BR-14** | UC07 | Khi Admin phê duyệt (`approve`) hoặc mở khóa (`unlock`) tin đăng, phòng chuyển sang `APPROVED`, `AVAILABLE`, `isPublic = true`. Khi Admin từ chối (`reject`), phòng chuyển sang `REJECTED`, `STOPPED`, `isPublic = false`. Mọi thao tác bắt buộc ghi nhận vào `room_audit_logs`. |
| **BR-15** | UC19 | Người dùng không thể tự báo cáo tài khoản của chính mình và không thể gửi đơn tố cáo đối với tài khoản có vai trò `ROLE_ADMIN`. |
| **BR-16** | UC19 | Tại cùng một thời điểm, một người dùng không được gửi trùng đơn tố cáo mới đối với cùng một chủ trọ khi đơn trước đó vẫn đang ở trạng thái `PENDING`. |
| **BR-17** | UC19 | Nếu đơn báo cáo đính kèm phòng trọ (`roomId`), phòng đó phải thuộc quyền sở hữu của chủ trọ bị tố cáo; mỗi đơn đính kèm tối đa **5 ảnh bằng chứng**. |
| **BR-18** | UC19 | Quản trị viên chỉ được xử lý các đơn đang ở trạng thái `PENDING`, bắt buộc nhập ghi chú kết luận. Biện pháp `HIDE_ROOM` chỉ áp dụng được khi đơn báo cáo có đính kèm phòng trọ. |
| **BR-19** | UC19 | Khi thi hành `BAN_USER`, hệ thống khóa tài khoản chủ trọ (`LOCKED`, `enabled = false`), thu hồi toàn bộ phiên đăng nhập (`RefreshToken`), ẩn và dừng toàn bộ các phòng của chủ trọ đó, đồng thời tự động giải quyết toàn bộ các đơn `PENDING` khác cùng nhắm vào chủ trọ này. |

---

## 3.4. Sơ đồ Use Case và Đặc tả các Use Case quan trọng

### 3.4.1. Sơ đồ Use Case tổng quát phân hệ Xác thực, Xác minh, Kiểm duyệt và Báo cáo

```mermaid
flowchart LR
    Guest["Khách vãng lai (Guest)"]
    Landlord["Chủ trọ (Landlord)"]
    Tenant["Người thuê (Tenant)"]
    Admin["Quản trị viên (Admin)"]
    Mail["Hệ thống Email"]

    subgraph Roomi["Hệ thống Roomi - Phân hệ Xác thực, Xác minh, Kiểm duyệt & Vi phạm"]
        UC01["UC01: Đăng ký và xác thực OTP"]
        UC01a["Gửi mã OTP qua Email"]
        UC03["UC03: Xác minh chủ trọ (giấy tờ nhà)"]
        UC04["UC04: Admin duyệt xác minh giấy tờ nhà"]
        UC05["UC05: Đăng tin phòng trọ"]
        UC05a["Tải ảnh & đóng dấu Watermark"]
        UC06["UC06: Hệ thống kiểm duyệt tự động"]
        UC07["UC07: Admin duyệt tin đăng chờ xét"]
        UC19["UC19: Gửi báo cáo vi phạm"]
        UC19a["Xử lý báo cáo & thi hành chế tài"]
    end

    Guest --> UC01
    UC01 -. "<<include>>" .-> UC01a
    UC01a --> Mail

    Landlord --> UC03
    Landlord --> UC05
    Landlord --> UC19

    Tenant --> UC19

    UC05 -. "<<include>>" .-> UC05a
    UC05 -. "<<include>>" .-> UC06

    Admin --> UC04
    Admin --> UC07
    Admin --> UC19a
    UC19 -. "<<extend>>" .-> UC19a
```

---

### 3.4.2. Đặc tả chi tiết các Use Case

#### 1) Đặc tả UC01: Đăng ký và xác thực OTP

| Mục | Nội dung đặc tả |
| :--- | :--- |
| **Mã & Tên UC** | **UC01** – Đăng ký và xác thực OTP |
| **Tác nhân** | Khách vãng lai (`Guest`), Hệ thống Email |
| **Mô tả** | Cho phép người dùng mới đăng ký tài khoản Khách thuê hoặc Chủ trọ bằng cách xác thực quyền sở hữu địa chỉ email thông qua mã OTP 6 chữ số có thời hạn. |
| **Tiền điều kiện** | Người dùng chưa đăng nhập; địa chỉ email và tên đăng nhập dự kiến chưa tồn tại trong hệ thống. |
| **Hậu điều kiện** | Tài khoản mới được tạo ở trạng thái `ACTIVE` (`enabled = true`), mật khẩu được băm BCrypt và mã OTP đã dùng bị xóa khỏi bộ nhớ tạm. |
| **Luồng sự kiện chính** | 1. Người dùng mở màn hình Đăng ký và nhập thông tin cơ bản (họ tên, tên đăng nhập, email, SĐT, vai trò `ROLE_TENANT` hoặc `ROLE_LANDLORD`, mật khẩu).<br>2. Người dùng nhấn **Gửi mã OTP**.<br>3. Hệ thống kiểm tra email chưa được sử dụng và không vi phạm thời gian chờ 60 giây.<br>4. Hệ thống sinh mã OTP 6 chữ số ngẫu nhiên, lưu vào bộ nhớ tạm với thời hạn 180 giây và gửi email tới người dùng; giao diện bắt đầu đếm ngược 60 giây.<br>5. Người dùng nhập mã OTP 6 chữ số nhận được và nhấn **Đăng ký**.<br>6. Hệ thống kiểm tra tính duy nhất của tên đăng nhập/email, xác thực mã OTP hợp lệ, từ chối nếu vai trò là `ROLE_ADMIN`.<br>7. Hệ thống băm mật khẩu, lưu người dùng vào cơ sở dữ liệu, xóa mã OTP khỏi bộ nhớ tạm và thông báo đăng ký thành công. |
| **Luồng thay thế / Ngoại lệ** | - **E1 (Email/Username đã tồn tại)**: Hệ thống từ chối gửi OTP hoặc từ chối đăng ký và thông báo lỗi trùng dữ liệu.<br>- **E2 (Gửi lại quá nhanh < 60s)**: Hệ thống trả lỗi giới hạn tần suất (`OTP_RATE_LIMITED`).<br>- **E3 (OTP hết hạn / Sai quá 5 lần / Không khớp)**: Hệ thống tăng bộ đếm lần thử; nếu quá hạn hoặc quá 5 lần thì hủy mã OTP và yêu cầu người dùng xin cấp mã mới. |
| **Quy tắc nghiệp vụ** | BR-01, BR-02, BR-03 |

#### 2) Đặc tả UC03: Xác minh chủ trọ (giấy tờ nhà)

| Mục | Nội dung đặc tả |
| :--- | :--- |
| **Mã & Tên UC** | **UC03** – Xác minh chủ trọ (giấy tờ nhà) |
| **Tác nhân** | Chủ trọ (`Landlord`) |
| **Mô tả** | Cho phép chủ trọ nộp hồ sơ pháp lý nhà đất hoặc hợp đồng ủy quyền kèm hình ảnh minh chứng để được Ban quản trị xét duyệt và cấp huy hiệu **Chủ trọ đã xác minh**. |
| **Tiền điều kiện** | Người dùng đã đăng nhập với vai trò Chủ trọ (hoặc tài khoản đã xác thực); có tối thiểu 1 ảnh giấy tờ hợp lệ. |
| **Hậu điều kiện** | Hồ sơ `LandlordVerification` được lưu với trạng thái `PENDING`, các tệp ảnh được lưu vào vùng lưu trữ riêng tư (`landlord_verification_documents`), tài khoản cập nhật `landlordVerificationStatus = PENDING`. |
| **Luồng sự kiện chính** | 1. Chủ trọ truy cập trang **Xác minh Danh tính Chủ trọ**.<br>2. Hệ thống tải trạng thái hồ sơ xác minh gần nhất của chủ trọ.<br>3. Chủ trọ chọn loại giấy tờ (`OWNERSHIP_CERTIFICATE` hoặc `AUTHORIZATION_CONTRACT`), nhập địa chỉ bất động sản, số hiệu giấy tờ, ghi chú và chọn tối thiểu 1 ảnh minh chứng.<br>4. Chủ trọ nhấn **Gửi hồ sơ xác minh**.<br>5. Hệ thống kiểm tra tính hợp lệ của tệp tin (định dạng ảnh, dung lượng cho phép, chống Path Traversal), lưu vào vùng lưu trữ riêng tư và sinh mã `fileKey` duy nhất.<br>6. Hệ thống tạo bản ghi hồ sơ ở trạng thái `PENDING`, xóa lý do từ chối cũ (nếu có) và hiển thị trạng thái chờ xét duyệt cho chủ trọ. |
| **Luồng thay thế / Ngoại lệ** | - **A1 (Nộp lại sau khi bị từ chối)**: Khi trạng thái hiện tại là `REJECTED`, chủ trọ xem lý do bị từ chối và mở biểu mẫu nộp lại hồ sơ mới.<br>- **E1 (Thiếu ảnh hoặc tệp không hợp lệ)**: Hệ thống từ chối tiếp nhận (`FILE_EMPTY`, `INVALID_FILE_TYPE`, `FILE_SIZE_EXCEEDED`). |
| **Quy tắc nghiệp vụ** | BR-04, BR-05 |

#### 3) Đặc tả UC04: Admin duyệt xác minh giấy tờ nhà

| Mục | Nội dung đặc tả |
| :--- | :--- |
| **Mã & Tên UC** | **UC04** – Admin duyệt xác minh giấy tờ nhà |
| **Tác nhân** | Quản trị viên (`Admin`) |
| **Mô tả** | Cho phép Quản trị viên kiểm tra danh sách hồ sơ giấy tờ nhà đất của chủ trọ, xem ảnh gốc trong vùng lưu trữ bảo mật và ra quyết định Phê duyệt hoặc Từ chối. |
| **Tiền điều kiện** | Quản trị viên đã đăng nhập với quyền `ROLE_ADMIN`. |
| **Hậu điều kiện** | Trạng thái hồ sơ và trạng thái xác minh của chủ trọ chuyển thành `VERIFIED` (kèm cấp huy hiệu) hoặc `REJECTED` (kèm lý do). |
| **Luồng sự kiện chính** | 1. Quản trị viên mở trang **Phê duyệt Xác minh Chủ trọ**.<br>2. Hệ thống hiển thị số liệu thống kê tổng quan (`total`, `pending`, `verified`, `rejected`) và danh sách hồ sơ phân trang.<br>3. Quản trị viên lọc theo trạng thái `PENDING` hoặc tìm theo tên/SĐT/email/địa chỉ/số hiệu giấy tờ và mở chi tiết một hồ sơ.<br>4. Hệ thống kiểm tra quyền Admin và cấp luồng xem trực tiếp các ảnh giấy tờ từ kho lưu trữ riêng tư.<br>5. Quản trị viên đối chiếu thông tin và chọn **Phê duyệt**.<br>6. Hệ thống cập nhật hồ sơ sang `VERIFIED`, ghi nhận `verifiedBy`, `verifiedAt` và bật cờ `landlordVerified = true` trên tài khoản chủ trọ. |
| **Luồng thay thế / Ngoại lệ** | - **A1 (Từ chối hồ sơ)**: Quản trị viên chọn **Từ chối**, nhập lý do bắt buộc; hệ thống cập nhật trạng thái hồ sơ và tài khoản sang `REJECTED`, lưu `rejectionReason` và đặt `landlordVerified = false`.<br>- **E1 (Hồ sơ không tồn tại / Lý do từ chối trống)**: Hệ thống báo lỗi `LANDLORD_VERIFICATION_NOT_FOUND` hoặc `BAD_REQUEST`. |
| **Quy tắc nghiệp vụ** | BR-05, BR-06 |

#### 4) Đặc tả UC05: Đăng tin phòng trọ

| Mục | Nội dung đặc tả |
| :--- | :--- |
| **Mã & Tên UC** | **UC05** – Đăng tin phòng trọ |
| **Tác nhân** | Chủ trọ (`Landlord`) |
| **Mô tả** | Cho phép chủ trọ tạo mới (hoặc cập nhật) thông tin phòng trọ, tải lên ảnh thực tế có gắn Watermark và gửi yêu cầu xuất bản tin đăng qua bộ kiểm duyệt tự động. |
| **Tiền điều kiện** | Người dùng đã đăng nhập với vai trò `ROLE_LANDLORD` (hoặc `ROLE_ADMIN`). |
| **Hậu điều kiện** | Phòng trọ, danh sách ảnh (`room_images`), tiện nghi (`amenities_mask`), dịch vụ và nhật ký khởi tạo (`room_audit_logs`) được lưu; tin đăng được phân luồng theo kết quả của UC06. |
| **Luồng sự kiện chính** | 1. Chủ trọ mở biểu mẫu **Thêm phòng trọ mới**.<br>2. Chủ trọ chọn tòa nhà (hoặc chế độ phòng độc lập); nếu chọn tòa nhà, hệ thống tự động điền địa chỉ và tọa độ từ tòa nhà.<br>3. Chủ trọ nhập thông tin phòng (tên phòng, tầng, diện tích, giá thuê, tiền cọc, sức chứa, tiện nghi, dịch vụ, mô tả, vị trí bản đồ).<br>4. Chủ trọ tải lên các ảnh chụp thực tế của phòng trọ.<br>5. Hệ thống lưu ảnh vào kho riêng tư, tính mã băm **dHash**, trả về đường dẫn ảnh đã gắn **Watermark** và cảnh báo sớm nếu có ảnh trùng với chủ trọ khác.<br>6. Chủ trọ xác nhận **Lưu / Đăng tin**.<br>7. Hệ thống kiểm tra hợp lệ dữ liệu đầu vào, tên phòng không trùng, địa chỉ Tỉnh/Phường hợp lệ và tự động kích hoạt **UC06** để chấm điểm rủi ro.<br>8. Hệ thống lưu thông tin phòng, hình ảnh, ghi nhật ký `CREATED` vào `room_audit_logs` và trả kết quả trạng thái kiểm duyệt cho chủ trọ. |
| **Luồng thay thế / Ngoại lệ** | - **A1 (Cập nhật phòng đã có)**: Chủ trọ chỉnh sửa phòng hiện có; hệ thống chạy lại UC06 và ghi nhật ký `UPDATED`.<br>- **E1 (Trùng tên phòng / Thiếu tối thiểu 3 ảnh công khai)**: Hệ thống từ chối tạo tin (`ROOM_CODE_EXISTS`, `ROOM_MIN_IMAGES_REQUIRED`).<br>- **E2 (Phòng đang bị khóa bản quyền)**: Nếu phòng có trạng thái `LOCKED_STOLEN_IMAGES`, hệ thống chặn chỉnh sửa (`ROOM_LOCKED_MODERATION`).<br>- **E3 (Bị chặn bởi UC06)**: Nếu điểm rủi ro `> 60` hoặc phát hiện trộm ảnh, hệ thống vẫn lưu vết kiểm duyệt/khóa tin nhưng trả mã lỗi tương ứng cho chủ trọ biết lý do. |
| **Quy tắc nghiệp vụ** | BR-07, BR-08, BR-09, BR-10 |

#### 5) Đặc tả UC06: Hệ thống kiểm duyệt tự động

| Mục | Nội dung đặc tả |
| :--- | :--- |
| **Mã & Tên UC** | **UC06** – Hệ thống kiểm duyệt tự động |
| **Tác nhân** | Hệ thống (`System`) *(được kích hoạt tự động trong luồng UC05)* |
| **Mô tả** | Tự động phân tích nội dung văn bản, bất thường giá thuê/tiền cọc và đối soát bản quyền hình ảnh bằng Perceptual Hash (dHash) để chấm điểm rủi ro và phân luồng tin đăng phòng trọ. |
| **Tiền điều kiện** | Dữ liệu yêu cầu đăng/cập nhật phòng trọ đã vượt qua bước kiểm tra trường cơ bản và số lượng ảnh tối thiểu. |
| **Hậu điều kiện** | Sinh ra kết quả `RoomRiskEvaluationResult` gồm `totalRiskScore`, danh sách `triggeredRules`, `moderationAction`, `roomStatus`, `isPublic` và `moderationReason`. |
| **Luồng sự kiện chính** | 1. Hệ thống ghép nội dung văn bản (tên phòng, mô tả, địa chỉ) và chạy bộ nhận diện mẫu rủi ro (`ContentRiskDetector`) để dò SĐT (`+25đ`), link MXH (`+30đ`), số tài khoản hoặc từ khóa giục cọc (`+40đ`).<br>2. Hệ thống kiểm tra logic tài chính: giá `< 500.000đ` (`+30đ`), tiền cọc `> 3× giá` (`+20đ`), hoặc tiền cọc `= 0` (`+10đ`).<br>3. Hệ thống lấy danh sách ảnh có mã `dHash` của các chủ trọ khác và tính khoảng cách Hamming với từng ảnh mới tải lên.<br>4. Nếu có ảnh trùng khớp (`Hamming <= 8`), hệ thống gán `hasStolenImages = true`, đặt `totalRiskScore = 100`, `moderationAction = LOCKED_STOLEN_IMAGES`, `roomStatus = STOPPED`, `isPublic = false`.<br>5. Nếu không trộm ảnh: `score > 60` gán `REJECTED` (`STOPPED`, ẩn); `30 <= score <= 60` gán `PENDING_REVIEW` (`AVAILABLE`, ẩn chờ Admin); `score < 30` gán `APPROVED` (cho phép công khai). |
| **Luồng thay thế / Ngoại lệ** | - **E1 (Tin công khai có dưới 3 ảnh / Tiền cọc âm)**: Hệ thống dừng đánh giá và ném ngoại lệ `ROOM_MIN_IMAGES_REQUIRED` hoặc `BAD_REQUEST`. |
| **Quy tắc nghiệp vụ** | BR-08, BR-11, BR-12, BR-13 |

#### 6) Đặc tả UC07: Admin duyệt tin đăng chờ xét

| Mục | Nội dung đặc tả |
| :--- | :--- |
| **Mã & Tên UC** | **UC07** – Admin duyệt tin đăng chờ xét |
| **Tác nhân** | Quản trị viên (`Admin`) |
| **Mô tả** | Cho phép Quản trị viên rà soát các phòng trọ bị hệ thống đánh dấu chờ xét (`PENDING_REVIEW`), rủi ro cao (`REJECTED`) hoặc khóa bản quyền ảnh (`LOCKED_STOLEN_IMAGES`), xem giải trình điểm rủi ro/lịch sử chỉnh sửa và quyết định Phê duyệt, Từ chối hoặc Mở khóa. |
| **Tiền điều kiện** | Quản trị viên đã đăng nhập với quyền `ROLE_ADMIN`. |
| **Hậu điều kiện** | Trạng thái kiểm duyệt và hiển thị công khai của phòng được cập nhật; nhật ký kiểm duyệt (`room_audit_logs`) được bổ sung bản ghi tương ứng. |
| **Luồng sự kiện chính** | 1. Quản trị viên mở màn hình **Kiểm duyệt & Xử lý Rủi ro Phòng trọ**.<br>2. Hệ thống hiển thị thống kê theo trạng thái kiểm duyệt và danh sách phòng sắp xếp theo điểm rủi ro giảm dần.<br>3. Quản trị viên chọn một phòng chờ xét (`PENDING_REVIEW`) để mở chi tiết kiểm duyệt.<br>4. Hệ thống trả về thông tin phòng, chi tiết các luật rủi ro bị kích hoạt (`riskEvaluation`) và dòng thời gian lịch sử chỉnh sửa (`auditLogs`).<br>5. Quản trị viên xác minh nội dung hợp lệ và nhấn **Phê duyệt**.<br>6. Hệ thống chuyển `moderationStatus = APPROVED`, `status = AVAILABLE`, `isPublic = true`, lưu người duyệt/thời điểm duyệt và ghi nhật ký `MODERATION_APPROVED`. |
| **Luồng thay thế / Ngoại lệ** | - **A1 (Từ chối tin)**: Quản trị viên nhấn **Từ chối** kèm lý do; hệ thống đặt `moderationStatus = REJECTED`, `status = STOPPED`, `isPublic = false` và ghi nhật ký `MODERATION_REJECTED`.<br>- **A2 (Mở khóa tin bị khóa bản quyền ảnh)**: Sau khi xác minh chủ trọ là chủ sở hữu ảnh hợp pháp, Quản trị viên nhấn **Mở khóa**; hệ thống đặt `APPROVED`, `AVAILABLE`, `isPublic = true` và ghi nhật ký `MODERATION_UNLOCKED`. |
| **Quy tắc nghiệp vụ** | BR-14 |

#### 7) Đặc tả UC19: Gửi báo cáo vi phạm

| Mục | Nội dung đặc tả |
| :--- | :--- |
| **Mã & Tên UC** | **UC19** – Gửi báo cáo vi phạm |
| **Tác nhân** | Người dùng đã đăng nhập (`Tenant` / `Landlord`), Quản trị viên (`Admin`) |
| **Mô tả** | Cho phép người dùng phản ánh/tố cáo tài khoản chủ trọ có hành vi lừa đảo, thông tin sai sự thật hoặc quấy rối kèm ảnh bằng chứng, và cho phép Quản trị viên xem xét thi hành chế tài xử lý. |
| **Tiền điều kiện** | Người gửi đã đăng nhập hệ thống; đối tượng bị tố cáo tồn tại và không phải bản thân người gửi hoặc Quản trị viên. |
| **Hậu điều kiện** | Đơn báo cáo (`LandlordReport`) được tạo với mã định danh dạng `BCxxxxxx` ở trạng thái `PENDING`; khi Admin xử lý, đơn chuyển `RESOLVED` hoặc `REJECTED` kèm thực thi chế tài và gửi thông báo cho các bên. |
| **Luồng sự kiện chính** | 1. Từ trang chi tiết phòng trọ (nút **Báo xấu chủ trọ**) hoặc trang **Lịch sử báo cáo** (nút **Gửi tố cáo vi phạm mới**), người dùng mở biểu mẫu tố cáo.<br>2. Nếu gửi từ trang lịch sử, người dùng tìm kiếm và chọn tài khoản bị tố cáo; nếu gửi từ chi tiết phòng, thông tin chủ trọ và tùy chọn đính kèm phòng được điền sẵn.<br>3. Người dùng chọn loại vi phạm (`DEPOSIT_FRAUD`, `FAKE_INFO`, `HARASSMENT`, `OTHER`), nhập mô tả chi tiết và tải lên tối đa 5 ảnh bằng chứng.<br>4. Hệ thống kiểm tra không tự báo cáo chính mình, không báo cáo Admin, không trùng đơn `PENDING` với cùng chủ trọ, và phòng đính kèm (nếu có) thuộc chủ trọ đó.<br>5. Hệ thống chụp lại dữ liệu phòng tại thời điểm gửi (`roomSnapshot`), lưu đơn báo cáo với mã `BCxxxxxx`, trạng thái `PENDING`.<br>6. Ở phía hậu kiểm, Quản trị viên mở danh sách báo cáo, xem bằng chứng/số lần bị báo xấu của chủ trọ và chọn biện pháp xử lý (`DISMISS`, `WARN_USER`, `HIDE_ROOM` hoặc `BAN_USER`) kèm ghi chú kết luận.<br>7. Hệ thống thực thi chế tài tương ứng, cập nhật trạng thái đơn và gửi thông báo (`Notification`) tới người tố cáo và chủ trọ. |
| **Luồng thay thế / Ngoại lệ** | - **E1 (Tự báo cáo / Báo cáo Admin / Trùng đơn PENDING)**: Hệ thống từ chối tiếp nhận (`REPORT_SELF_FORBIDDEN`, `BAD_REQUEST`, `REPORT_DUPLICATE_PENDING`).<br>- **E2 (Đơn đã được xử lý trước đó / Ẩn phòng khi không đính kèm phòng)**: Hệ thống từ chối thi hành chế tài (`REPORT_ALREADY_HANDLED`, `BAD_REQUEST`). |
| **Quy tắc nghiệp vụ** | BR-15, BR-16, BR-17, BR-18, BR-19 |

---

## 3.5. Sơ đồ hoạt động, tuần tự, trạng thái và giao tiếp (Mermaid)

### 3.5.1. Sơ đồ hoạt động (Activity Diagram)

#### a) Sơ đồ hoạt động UC01 – Đăng ký và xác thực OTP

```mermaid
flowchart TD
    Start(["Bắt đầu"]) --> InputInfo["Người dùng nhập thông tin đăng ký và Email"]
    InputInfo --> ReqOtp["Nhấn Gửi mã OTP"]
    ReqOtp --> CheckEmail{"Email đã tồn tại hoặc gửi < 60s?"}
    CheckEmail -- "Có" --> ErrOtp["Thông báo lỗi trùng Email hoặc chờ 60s"]
    ErrOtp --> InputInfo
    CheckEmail -- "Không" --> GenOtp["Sinh OTP 6 số, lưu RAM 180s & gửi Email"]
    GenOtp --> EnterOtp["Người dùng nhập mã OTP & nhấn Đăng ký"]
    EnterOtp --> CheckRole{"Vai trò là ROLE_ADMIN?"}
    CheckRole -- "Có" --> ErrRole["Từ chối (403 Forbidden)"]
    ErrRole --> EndFail(["Kết thúc thất bại"])
    CheckRole -- "Không" --> VerifyOtp{"OTP tồn tại, còn hạn, sai <= 5 lần và khớp?"}
    VerifyOtp -- "Không" --> IncAttempt["Tăng bộ đếm sai / Xóa OTP nếu quá hạn hoặc > 5 lần"]
    IncAttempt --> EnterOtp
    VerifyOtp -- "Có" --> DelOtp["Xóa OTP khỏi RAM (One-Time)"]
    DelOtp --> CheckDupUser{"Username hoặc Email đã tồn tại?"}
    CheckDupUser -- "Có" --> ErrUser["Báo lỗi trùng tài khoản (409)"]
    ErrUser --> EndFail
    CheckDupUser -- "Không" --> SaveUser["Mã hóa BCrypt mật khẩu & lưu User ACTIVE"]
    SaveUser --> EndOk(["Đăng ký thành công"])
```

#### b) Sơ đồ hoạt động UC05, UC06 & UC07 – Đăng tin phòng trọ, Kiểm duyệt tự động & Admin duyệt

```mermaid
flowchart TD
    Start(["Chủ trọ mở form Đăng tin"]) --> UploadImg["Tải lên ảnh phòng trọ"]
    UploadImg --> CalcHash["Hệ thống tính dHash 64-bit & lưu kho riêng tư"]
    CalcHash --> CheckDupEarly{"dHash trùng ảnh chủ trọ khác (Hamming <= 8)?"}
    CheckDupEarly -- "Có" --> WarnEarly["Cảnh báo sớm trùng lặp bản quyền trên UI"]
    CheckDupEarly -- "Không" --> ReturnUrl["Trả URL ảnh có Watermark"]
    WarnEarly --> ReturnUrl
    ReturnUrl --> FillForm["Điền thông tin phòng, giá, cọc, vị trí, mô tả & Gửi"]
    FillForm --> ValidateBasic{"Hợp lệ dữ liệu & >= 3 ảnh nếu công khai?"}
    ValidateBasic -- "Không" --> ErrBasic["Trả lỗi nhập liệu / thiếu ảnh"]
    ErrBasic --> FillForm
    ValidateBasic -- "Có" --> RunUC06["UC06: Quét nội dung, giá/cọc & đối soát dHash"]
    RunUC06 --> IsStolen{"Trùng ảnh chủ trọ khác?"}
    IsStolen -- "Có" --> LockStolen["Gán 100đ, LOCKED_STOLEN_IMAGES, STOPPED, isPublic=false"]
    LockStolen --> SaveAuditLock["Lưu phòng & AuditLog, trả lỗi 403"]
    SaveAuditLock --> EndLocked(["Tin bị khóa bản quyền"])
    IsStolen -- "Không" --> CheckScore{"Tổng điểm rủi ro (riskScore)?"}
    CheckScore -- "> 60 điểm" --> AutoReject["Gán REJECTED, STOPPED, isPublic=false"]
    AutoReject --> SaveAuditRej["Lưu phòng & AuditLog, trả lỗi 400"]
    SaveAuditRej --> EndRej(["Tin bị từ chối tự động"])
    CheckScore -- "< 30 điểm" --> AutoApprove["Gán APPROVED, AVAILABLE, isPublic=true"]
    AutoApprove --> EndPub(["Tin hiển thị công khai"])
    CheckScore -- "30 - 60 điểm" --> PendingRev["Gán PENDING_REVIEW, isPublic=false & Lưu AuditLog"]
    PendingRev --> AdminQueue["UC07: Admin xem chi tiết rủi ro & AuditLog"]
    AdminQueue --> AdminDec{"Quyết định của Admin?"}
    AdminDec -- "Phê duyệt" --> SetApprove["Cập nhật APPROVED, AVAILABLE, isPublic=true & Log"]
    AdminDec -- "Từ chối" --> SetReject["Cập nhật REJECTED, STOPPED, isPublic=false & Log"]
    SetApprove --> EndPub
    SetReject --> EndRej
```

#### c) Sơ đồ hoạt động UC19 – Gửi báo cáo vi phạm & Thi hành chế tài

```mermaid
flowchart TD
    Start(["Người dùng mở form Báo cáo vi phạm"]) --> PickTarget["Xác định chủ trọ bị tố cáo (+ phòng tham chiếu tùy chọn)"]
    PickTarget --> FillReport["Chọn loại vi phạm, mô tả & đính kèm tối đa 5 ảnh"]
    FillReport --> ValidateRpt{"Hợp lệ: không tự tố cáo, không tố cáo Admin, không trùng đơn PENDING?"}
    ValidateRpt -- "Không" --> ErrRpt["Trả lỗi nghiệp vụ tương ứng"]
    ErrRpt --> EndFail(["Dừng gửi đơn"])
    ValidateRpt -- "Có" --> Snapshot["Chụp roomSnapshot (nếu có phòng) & lưu đơn PENDING (BCxxxxxx)"]
    Snapshot --> AdminView["Admin mở chi tiết đơn & đối chiếu bằng chứng"]
    AdminView --> ChooseAct{"Chọn biện pháp xử lý?"}
    ChooseAct -- "DISMISS" --> ActDismiss["Đơn -> REJECTED; Thông báo người tố cáo"]
    ChooseAct -- "WARN_USER" --> ActWarn["Tăng warningCount, bật hasBadWarning; Đơn -> RESOLVED"]
    ChooseAct -- "HIDE_ROOM" --> ActHide["Ẩn & STOPPED phòng đính kèm, ghi AuditLog, cảnh báo chủ trọ; Đơn -> RESOLVED"]
    ChooseAct -- "BAN_USER" --> ActBan["Khóa tài khoản chủ trọ, thu hồi RefreshToken, ẩn toàn bộ phòng, giải quyết tất cả đơn PENDING"]
    ActDismiss --> Notify["Gửi Notification cho các bên liên quan"]
    ActWarn --> Notify
    ActHide --> Notify
    ActBan --> Notify
    Notify --> EndOk(["Hoàn tất xử lý vi phạm"])
```

---

### 3.5.2. Sơ đồ tuần tự (Sequence Diagram)

#### a) Sơ đồ tuần tự UC01: Đăng ký và xác thực OTP

```mermaid
sequenceDiagram
    actor Guest as Khách vãng lai
    participant UI as Trang Đăng ký - Frontend
    participant AuthCtrl as AuthController
    participant OtpSvc as InMemoryOtpService
    participant MailSvc as EmailService
    participant AuthSvc as AuthService
    participant DB as CSDL users

    Guest->>UI: Nhập email và nhấn Gửi mã OTP
    UI->>AuthCtrl: POST /api/v1/auth/otp/send-register
    AuthCtrl->>OtpSvc: sendRegistrationOtp(email)
    OtpSvc->>DB: Kiểm tra existsByEmail(cleanEmail)
    DB-->>OtpSvc: false (chưa tồn tại)
    OtpSvc->>OtpSvc: Kiểm tra Rate Limit 60s & sinh OTP 6 số
    OtpSvc->>OtpSvc: Lưu OtpEntry vào ConcurrentHashMap (TTL 180s)
    OtpSvc->>MailSvc: sendRegistrationOtp(email, otpCode)
    MailSvc-->>Guest: Gửi Email chứa mã OTP 6 số
    OtpSvc-->>AuthCtrl: Hoàn tất
    AuthCtrl-->>UI: 200 OK (bắt đầu đếm ngược 60s)

    Guest->>UI: Nhập thông tin tài khoản + OTP và nhấn Đăng ký
    UI->>AuthCtrl: POST /api/v1/auth/register
    AuthCtrl->>AuthSvc: register(RegisterRequest)
    AuthSvc->>DB: Kiểm tra existsByUsername & existsByEmail
    AuthSvc->>OtpSvc: verifyRegistrationOtp(email, otpCode)
    OtpSvc->>OtpSvc: Kiểm tra TTL, số lần sai <= 5, khớp mã & xóa OTP
    OtpSvc-->>AuthSvc: Xác thực OTP hợp lệ
    AuthSvc->>AuthSvc: Kiểm tra role != ROLE_ADMIN & mã hóa BCrypt mật khẩu
    AuthSvc->>DB: Lưu User mới (status=ACTIVE, enabled=true)
    DB-->>AuthSvc: User entity đã lưu
    AuthSvc-->>AuthCtrl: UserDto
    AuthCtrl-->>UI: 200 OK (chuyển hướng Đăng nhập)
```

#### b) Sơ đồ tuần tự UC03 & UC04: Xác minh chủ trọ & Admin duyệt giấy tờ nhà

```mermaid
sequenceDiagram
    actor Landlord as Chủ trọ
    actor Admin as Quản trị viên
    participant UI_L as LandlordVerificationPage
    participant UI_A as AdminVerificationsPage
    participant LVCtrl as LandlordVerificationController
    participant AVCtrl as AdminVerificationController
    participant LVSvc as LandlordVerificationService
    participant Storage as SecureStorageService
    participant DB as CSDL verifications và users

    Landlord->>UI_L: Chọn loại giấy tờ, nhập thông tin & chọn ảnh
    UI_L->>LVCtrl: POST /api/v1/landlord/verification/submit (Multipart)
    LVCtrl->>LVSvc: submitVerification(landlordId, type, ..., files)
    LVSvc->>DB: Lưu LandlordVerification (status = PENDING)
    loop Với mỗi tệp ảnh
        LVSvc->>Storage: storeSecureFile(file, landlord_verifications)
        Storage-->>LVSvc: StoredFileInfo (fileKey, storagePath)
        LVSvc->>DB: Lưu LandlordVerificationDocument
    end
    LVSvc->>DB: Cập nhật User (landlordVerificationStatus = PENDING)
    LVSvc-->>LVCtrl: LandlordVerificationResponse
    LVCtrl-->>UI_L: 200 OK (hiển thị trạng thái Chờ duyệt)

    Admin->>UI_A: Mở danh sách & xem chi tiết hồ sơ xác minh
    UI_A->>AVCtrl: GET /api/v1/admin/verifications/document/{fileKey}
    AVCtrl->>LVSvc: loadDocumentForView(adminId, ROLE_ADMIN, fileKey)
    LVSvc->>Storage: loadSecureFileAsResource(storagePath)
    Storage-->>LVSvc: Resource ảnh gốc
    LVSvc-->>AVCtrl: KycFileResource
    AVCtrl-->>UI_A: Hiển thị ảnh giấy tờ bảo mật

    alt Admin phê duyệt hồ sơ
        Admin->>UI_A: Nhấn Phê duyệt
        UI_A->>AVCtrl: POST /api/v1/admin/verifications/{id}/approve
        AVCtrl->>LVSvc: approveVerification(adminId, id)
        LVSvc->>DB: Cập nhật Verification -> VERIFIED & User (landlordVerified = true)
        LVSvc-->>AVCtrl: LandlordVerificationResponse (VERIFIED)
    else Admin từ chối hồ sơ
        Admin->>UI_A: Nhập lý do & nhấn Từ chối
        UI_A->>AVCtrl: POST /api/v1/admin/verifications/{id}/reject
        AVCtrl->>LVSvc: rejectVerification(adminId, id, reason)
        LVSvc->>DB: Cập nhật Verification -> REJECTED & User (landlordVerified = false, rejectionReason)
        LVSvc-->>AVCtrl: LandlordVerificationResponse (REJECTED)
    end
    AVCtrl-->>UI_A: 200 OK
```

#### c) Sơ đồ tuần tự UC05, UC06 & UC07: Đăng tin, Kiểm duyệt tự động & Admin duyệt tin

```mermaid
sequenceDiagram
    actor Landlord as Chủ trọ
    actor Admin as Quản trị viên
    participant RoomModal as RoomFormModal
    participant RoomCtrl as LandlordRoomController
    participant RoomSvc as RoomService
    participant RiskSvc as RoomRiskScoringService
    participant AdminCtrl as AdminRoomModerationController
    participant DB as CSDL rooms, images, audit_logs

    Landlord->>RoomModal: Chọn ảnh phòng trọ tải lên
    RoomModal->>RoomCtrl: POST /api/v1/landlord/rooms/upload-images
    RoomCtrl->>RoomSvc: uploadRoomImages(landlordId, files)
    RoomSvc->>RoomSvc: Tính dHash 64-bit & lưu kho riêng tư
    RoomSvc->>DB: Đối soát dHash với ảnh chủ trọ khác
    RoomSvc-->>RoomCtrl: Danh sách URL Watermark + imageHash + cảnh báo trùng
    RoomCtrl-->>RoomModal: Trả kết quả tải ảnh

    Landlord->>RoomModal: Hoàn tất biểu mẫu & nhấn Lưu phòng
    RoomModal->>RoomCtrl: POST /api/v1/landlord/rooms (RoomRequest)
    RoomCtrl->>RoomSvc: createRoom(request)
    RoomSvc->>RiskSvc: evaluateRoomRisk(landlordId, null, request)
    RiskSvc->>RiskSvc: Chấm điểm văn bản (SĐT, MXH, STK/cọc) & giá/cọc
    RiskSvc->>DB: Đối soát dHash (Hamming <= 8)
    RiskSvc-->>RoomSvc: RoomRiskEvaluationResult
    RoomSvc->>DB: Lưu Room, RoomImage & ghi RoomAuditLog (CREATED)
    alt Trộm ảnh hoặc riskScore > 60
        RoomSvc-->>RoomCtrl: Ném BaseException (403 hoặc 400)
        RoomCtrl-->>RoomModal: Thông báo lý do bị khóa / từ chối
    else 30 <= riskScore <= 60 (PENDING_REVIEW)
        RoomSvc-->>RoomCtrl: RoomResponse (PENDING_REVIEW, isPublic=false)
        RoomCtrl-->>RoomModal: 200 OK (tin chờ Admin duyệt)
        Admin->>AdminCtrl: GET /api/v1/admin/rooms/{id}/moderation-detail
        AdminCtrl->>DB: Lấy Room, riskEvaluation & RoomAuditLog
        AdminCtrl-->>Admin: Hiển thị phân tích rủi ro & lịch sử
        Admin->>AdminCtrl: POST /api/v1/admin/rooms/{id}/approve (hoặc reject/unlock)
        AdminCtrl->>DB: Cập nhật Room & ghi RoomAuditLog
        AdminCtrl-->>Admin: 200 OK (tin đã công khai hoặc từ chối)
    else riskScore < 30 (APPROVED)
        RoomSvc-->>RoomCtrl: RoomResponse (APPROVED, isPublic=true)
        RoomCtrl-->>RoomModal: 200 OK (tin tự động duyệt công khai)
    end
```

#### d) Sơ đồ tuần tự UC19: Gửi báo cáo vi phạm & Xử lý chế tài

```mermaid
sequenceDiagram
    actor Reporter as Người báo cáo
    actor Admin as Quản trị viên
    participant Modal as ReportLandlordModal / CreateReportModal
    participant FileCtrl as FileController
    participant RptCtrl as ReportController
    participant AdminRptCtrl as AdminReportController
    participant RptSvc as ReportService
    participant DB as CSDL reports, rooms, users, notifications

    opt Có đính kèm ảnh bằng chứng
        Reporter->>Modal: Chọn tối đa 5 ảnh bằng chứng
        Modal->>FileCtrl: POST /api/v1/files/upload-multiple?folder=reports
        FileCtrl-->>Modal: Danh sách URL ảnh
    end

    Reporter->>Modal: Nhập loại vi phạm, mô tả & nhấn Gửi
    Modal->>RptCtrl: POST /api/v1/reports (CreateReportRequest)
    RptCtrl->>RptSvc: createReport(request)
    RptSvc->>DB: Kiểm tra hợp lệ (không tự báo cáo, không báo Admin, không trùng PENDING)
    RptSvc->>DB: Chụp roomSnapshot (nếu có roomId) & lưu LandlordReport (BCxxxxxx, PENDING)
    RptSvc-->>RptCtrl: ReportResponse
    RptCtrl-->>Modal: 200 OK

    Admin->>AdminRptCtrl: GET /api/v1/admin/reports/{id}
    AdminRptCtrl->>RptSvc: getAdminReportById(id)
    RptSvc-->>AdminRptCtrl: Chi tiết đơn + số lượng báo xấu của chủ trọ

    Admin->>AdminRptCtrl: POST /api/v1/admin/reports/{id}/enforce (EnforceReportRequest)
    AdminRptCtrl->>RptSvc: enforceReport(id, request)
    RptSvc->>DB: Thực thi hành động (DISMISS / WARN_USER / HIDE_ROOM / BAN_USER)
    RptSvc->>DB: Cập nhật trạng thái đơn & ghi Notification cho các bên
    RptSvc-->>AdminRptCtrl: ReportResponse đã xử lý
    AdminRptCtrl-->>Admin: 200 OK
```

---

### 3.5.3. Sơ đồ trạng thái (State Diagram)

#### a) Trạng thái hồ sơ xác minh chủ trọ (UC03, UC04)

```mermaid
stateDiagram-v2
    [*] --> UNVERIFIED : Tạo tài khoản Chủ trọ
    UNVERIFIED --> PENDING : Chủ trọ nộp hồ sơ giấy tờ (UC03)
    PENDING --> VERIFIED : Admin phê duyệt (UC04)
    PENDING --> REJECTED : Admin từ chối kèm lý do (UC04)
    REJECTED --> PENDING : Chủ trọ nộp lại hồ sơ mới (UC03)
```

#### b) Trạng thái kiểm duyệt tin đăng phòng trọ (UC05, UC06, UC07)

```mermaid
stateDiagram-v2
    [*] --> APPROVED : riskScore < 30 - Tự động duyệt
    [*] --> PENDING_REVIEW : 30 <= riskScore <= 60 - Chờ xét
    [*] --> REJECTED : riskScore > 60 - Tự động từ chối
    [*] --> LOCKED_STOLEN_IMAGES : dHash trùng ảnh chủ trọ khác - 100đ

    PENDING_REVIEW --> APPROVED : Admin phê duyệt (UC07)
    PENDING_REVIEW --> REJECTED : Admin từ chối (UC07)
    LOCKED_STOLEN_IMAGES --> APPROVED : Admin xác minh & mở khóa (UC07)
    APPROVED --> REJECTED : Cập nhật rủi ro > 60 hoặc bị ẩn/khóa (UC05/UC07/UC19)
    APPROVED --> PENDING_REVIEW : Cập nhật nội dung có rủi ro 30 - 60 (UC05)
    REJECTED --> APPROVED : Chủ trọ sửa tin đạt < 30 hoặc Admin duyệt lại
```

#### c) Trạng thái đơn báo cáo vi phạm (UC19)

```mermaid
stateDiagram-v2
    [*] --> PENDING : Người dùng gửi báo cáo hợp lệ (BCxxxxxx)
    PENDING --> REJECTED : Admin bác bỏ đơn (DISMISS)
    PENDING --> RESOLVED : Admin thi hành chế tài (WARN_USER / HIDE_ROOM / BAN_USER)
```

---

### 3.5.4. Sơ đồ giao tiếp (Communication Diagram)

Sơ đồ dưới đây mô tả các thông điệp trao đổi theo thứ tự giữa các đối tượng nghiệp vụ trong luồng **Đăng tin – Kiểm duyệt tự động – Xử lý hậu kiểm & Báo cáo vi phạm**:

```mermaid
flowchart LR
    Landlord["Chủ trọ"]
    Tenant["Người dùng / Khách thuê"]
    Admin["Quản trị viên"]
    RoomCtrl["Room & Image Controller"]
    RoomSvc["RoomService"]
    RiskEngine["RoomRiskScoringService (Content + dHash)"]
    AuditSvc["RoomAuditLogService"]
    ReportSvc["ReportService"]
    AdminCtrl["Admin Moderation & Report Controller"]
    DB[("Cơ sở dữ liệu & Kho lưu trữ riêng tư")]

    Landlord -- "1: Tải ảnh phòng & Đăng tin" --> RoomCtrl
    RoomCtrl -- "2: uploadRoomImages() / createRoom()" --> RoomSvc
    RoomSvc -- "3: evaluateRoomRisk()" --> RiskEngine
    RiskEngine -- "3.1: Đối soát dHash ảnh chủ trọ khác" --> DB
    RiskEngine -- "4: Trả điểm rủi ro & moderationAction" --> RoomSvc
    RoomSvc -- "5: Lưu Room, RoomImage" --> DB
    RoomSvc -- "6: logAction(CREATED / UPDATED)" --> AuditSvc
    AuditSvc -- "6.1: Ghi RoomAuditLog" --> DB

    Tenant -- "7: Gửi đơn tố cáo vi phạm (UC19)" --> ReportSvc
    ReportSvc -- "7.1: Lưu đơn PENDING & roomSnapshot" --> DB

    Admin -- "8: Duyệt phòng chờ (UC07) / Xử lý báo xấu (UC19)" --> AdminCtrl
    AdminCtrl -- "9: approve / reject / unlock" --> DB
    AdminCtrl -- "10: enforceReport()" --> ReportSvc
    ReportSvc -- "10.1: Khóa tài khoản / Ẩn phòng / Gửi Notification" --> DB
    AdminCtrl -- "11: Ghi AuditLog quyết định" --> AuditSvc
```
