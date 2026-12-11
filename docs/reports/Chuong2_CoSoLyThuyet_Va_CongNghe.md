# CHƯƠNG 2: CƠ SỞ LÝ THUYẾT VÀ CÔNG NGHỆ

Chương này trình bày **kiến trúc hệ thống**, **các thuật toán và mô hình nghiệp vụ cốt lõi**, cùng **cơ sở kỹ thuật lựa chọn công nghệ** được áp dụng trực tiếp trong hệ thống **Roomi**.

---

## 2.1. Kiến trúc hệ thống

Thay vì phân mảnh nghiệp vụ quản lý nhà trọ thành nhiều microservice phân tán (làm phát sinh chi phí giao dịch phân tán và độ trễ mạng), **Roomi** tổ chức theo kiến trúc **Core Mono-service** (`Java 21` / `Spring Boot 3.4.3`) kết hợp với một máy chủ proxy bản đồ độc lập:

- **Core Mono-service (`Spring Boot 3.4.3`)**: Đảm nhiệm tập trung toàn bộ nghiệp vụ đòi hỏi tính nhất quán giao dịch cao (`@Transactional` ACID) bao gồm quản lý tòa nhà/phòng trọ, phiên bản hóa hợp đồng, tính cước hóa đơn, kiểm duyệt tin đăng tự động, xử lý báo cáo vi phạm và môi giới tin nhắn thời gian thực.
- **Standalone Map Tile Proxy/Cache Server (`Node.js` tại `frontend/scripts/tile-server.mjs`)**: Hoạt động theo cơ chế *cache-aside* để tải và lưu đệm các mảnh bản đồ (*map tiles*) xuống đĩa cục bộ (`frontend/.cache/tiles`), phản hồi với header `Cache-Control: public, max-age=31536000, immutable`. Cách tách này giúp giao diện bản đồ tìm phòng không bị nghẽn hoặc giới hạn tần suất truy cập từ máy chủ bản đồ công khai.

---

## 2.2. Các thuật toán và mô hình nghiệp vụ cốt lõi trong đồ án

### 2.2.1. Thuật toán Perceptual Hash (`dHash` 64-bit) và Khoảng cách Hamming
Các hàm băm mật mã truyền thống (MD5, SHA-256) thay đổi hoàn toàn đầu ra chỉ với 1 bit khác biệt khi ảnh bị nén lại, đổi kích thước hoặc cắt nhẹ viền. Để chống sao chép ảnh phòng trọ giữa các chủ trọ, `ImageHashUtil` cài đặt thuật toán băm cảm nhận **Difference Hash (`dHash` 64-bit)** theo ba bước:

1. **Chuẩn hóa kích thước và mức xám**: Thu nhỏ ảnh gốc về lưới kích thước cố định 9 × 8 điểm ảnh và quy đổi từng điểm ảnh tại tọa độ (x, y) từ không gian màu RGB sang giá trị độ chói mức xám (*Grayscale*) theo chuẩn ITU-R BT.601 bằng cách lấy phần nguyên của tổng trọng số: 0,299 × R + 0,587 × G + 0,114 × B.
2. **Mã hóa vi phân độ sáng ngang**: Với mỗi hàng trong 8 hàng (từ 0 đến 7), hệ thống duyệt qua 8 cặp điểm ảnh liền kề theo chiều ngang. Nếu độ sáng của điểm ảnh bên trái nhỏ hơn điểm ảnh kề phải liền sau nó thì gán bit bằng 1, ngược lại gán bit bằng 0. Ghép toàn bộ 8 × 8 phép so sánh thu được chuỗi mã băm 64 bit (biểu diễn dưới dạng chuỗi thập lục phân 16 ký tự).
3. **Đo độ tương đồng bằng Khoảng cách Hamming**: Độ sai khác giữa hai mã băm 64-bit được tính bằng phép toán bit `XOR` kết hợp đếm tổng số bit bằng 1 thông qua hàm `Long.bitCount(h1 ^ h2)`. Khi đối soát với kho ảnh của các chủ trọ khác, nếu khoảng cách Hamming nhỏ hơn hoặc bằng 8 (`DUPLICATE_HAMMING_THRESHOLD = 8`), hệ thống kết luận hai hình ảnh trùng lặp và kích hoạt cơ chế khóa vi phạm bản quyền.

### 2.2.2. Động cơ chấm điểm rủi ro đa tiêu chí (Rule-based Risk Scoring Engine)
`RoomRiskScoringServiceImpl` kết hợp `ContentRiskDetector` và `ImageHashUtil` để tính tổng điểm rủi ro của tin đăng phòng trọ dựa trên 3 nhóm luật: phát hiện nội dung kéo giao dịch ngoài sàn, bất thường giá/tiền cọc và trùng lặp hình ảnh `dHash`.

Tổng điểm rủi ro được cộng dồn từ các quy tắc vi phạm bị kích hoạt theo bảng trọng số sau:

- **Phát hiện số điện thoại trong nội dung (`RISK_PHONE_DETECTED`, +25 điểm)**: Quét các mẫu số điện thoại di động viết liền, có dấu phân cách hoặc viết dãn cách chữ số.
- **Phát hiện liên kết mạng xã hội hoặc mời chat ngoài sàn (`RISK_SOCIAL_LINK_DETECTED`, +30 điểm)**: Nhận diện liên kết Facebook, Zalo, Telegram hoặc các cụm từ lôi kéo trao đổi ngoài hệ thống.
- **Phát hiện số tài khoản ngân hàng hoặc cụm từ giục chuyển cọc (`RISK_BANK_PREPAY_DETECTED`, +40 điểm)**: Phát hiện số tài khoản kèm tên ngân hàng hoặc các từ khóa yêu cầu chuyển tiền giữ chỗ trước.
- **Giá thuê niêm yết thấp bất thường (`RISK_PRICE_TOO_LOW`, +30 điểm)**: Kích hoạt khi giá thuê niêm yết lớn hơn 0 nhưng nhỏ hơn 500.000 VNĐ/tháng.
- **Tiền cọc cao bất thường (`RISK_DEPOSIT_TOO_HIGH`, +20 điểm)**: Kích hoạt khi tiền cọc lớn hơn gấp 3 lần giá thuê niêm yết (với điều kiện giá thuê lớn hơn 0).
- **Không yêu cầu tiền cọc (`RISK_ZERO_DEPOSIT`, +10 điểm)**: Kích hoạt khi tin đăng đặt tiền cọc bằng 0 VNĐ (nghi vấn tin quảng cáo ảo).

Khi phân luồng kiểm duyệt, hệ thống ưu tiên kiểm tra bản quyền hình ảnh trước: nếu phát hiện ảnh trùng với chủ trọ khác (`VIOLATION_STOLEN_IMAGE`, gán 100 điểm rủi ro), tin đăng bị khóa ngay với trạng thái `LOCKED_STOLEN_IMAGES`. Nếu không vi phạm bản quyền ảnh, hệ thống phân luồng dựa trên tổng điểm rủi ro cộng dồn: điểm lớn hơn 60 bị tự động từ chối (`REJECTED`); điểm từ 30 đến 60 bị tạm ẩn để chờ Quản trị viên hậu kiểm (`PENDING_REVIEW`); điểm nhỏ hơn 30 được tự động phê duyệt (`APPROVED`). Toàn bộ danh sách luật vi phạm (`triggeredRules`) được tuần tự hóa JSON lưu vào `risk_evaluation_details` kèm nhật ký bất biến `RoomAuditLog` phục vụ hậu kiểm.

### 2.2.3. Mã hóa Bitmask 16-bit và Truy vấn không gian đa vùng Haversine tại CSDL
- **Mã hóa Bitmask cho tiện ích phòng (`RoomAmenityConstants`)**: Hệ thống chuẩn hóa 16 tiện ích (từ `AIR_CONDITIONER` tại vị trí bit 0 đến `MEZZANINE` tại vị trí bit 15). Mỗi tiện ích tương ứng với một giá trị lũy thừa của 2 (`1 << bitIndex`), được cộng gộp bằng phép `OR` bit thành một số nguyên duy nhất lưu trong cột `amenities_mask` của bảng `rooms` (tầng API vẫn giao tiếp tường minh qua danh sách chuỗi `List<String> amenities`). Khi người dùng lọc đồng thời nhiều tiện ích, truy vấn SQL chỉ cần kiểm tra biểu thức phép toán bit `AND`: `(COALESCE(r.amenities_mask, 0) & :amenitiesMask) = :amenitiesMask`. Cách tiếp cận này đạt độ phức tạp hằng số trên từng bản ghi và loại bỏ hoàn toàn các phép `JOIN` bảng trung gian hay `GROUP BY ... HAVING COUNT(...)` khi kết hợp phân trang.
- **Truy vấn không gian đa vùng tròn bằng công thức Haversine (`RoomRepositoryImpl`)**: Cho phép người dùng chọn đồng thời nhiều vùng bán kính (`CircleZoneDto` gồm vĩ độ, kinh độ tâm và bán kính tính bằng mét). Hệ thống lấy tọa độ thực tế của phòng (ưu tiên tọa độ phòng, nếu trống sẽ kế thừa tọa độ tòa nhà qua hàm `COALESCE`) và áp dụng công thức Haversine trên mặt cầu Trái Đất với bán kính trung bình 6.371.000 mét trực tiếp trong mệnh đề `WHERE` của PostgreSQL: khoảng cách bằng 2 lần bán kính Trái Đất nhân với arcsin của căn bậc hai tổng bình phương sin nửa hiệu vĩ độ và tích cosin hai vĩ độ nhân bình phương sin nửa hiệu kinh độ (tất cả góc đổi sang radian). Phòng thỏa mãn điều kiện không gian khi nằm trong bán kính của ít nhất một vùng đã chọn (kết nối các vùng bằng điều kiện `OR`), đảm bảo đồng bộ trực tiếp với phân trang `Pageable` tại cơ sở dữ liệu mà không phải tải dữ liệu tọa độ về RAM ứng dụng.

### 2.2.4. Mô hình Phiên bản hóa Hợp đồng bất biến (Immutable Contract Versioning)
Để tránh làm sai lệch dữ liệu tham chiếu của các hóa đơn cũ khi chủ trọ điều chỉnh giá thuê, thời hạn hoặc dịch vụ giữa kỳ, `ContractServiceImpl.amendContract` áp dụng mô hình **Amendment Cloning**:
- Mỗi chuỗi hợp đồng liên kết qua mã hợp đồng gốc `rootContractId`, con trỏ tiền nhiệm `parentContractId` và số hiệu phiên bản tăng tuần tự (`max(version) + 1`).
- Phiên bản đang hiệu lực chuyển sang trạng thái `SUPERSEDED`, đóng băng toàn bộ thông tin và giữ nguyên liên kết với các hóa đơn lịch sử.
- Phiên bản mới (`ACTIVE`) được tạo mới, tự động sao chép danh sách khách thuê (`ContractTenant`), chuyển tiếp các lời mời liên kết phòng còn `PENDING`, và kế thừa chỉ số công tơ gần nhất (`lastIndex`) của từng dịch vụ để kỳ hóa đơn kế tiếp tính nối tiếp không bị đứt quãng.

### 2.2.5. Động cơ tính cước đa phương thức và Quyết toán thanh lý cấn trừ cọc
- **Tính cước theo `BillingMethod` (`InvoiceCalculationHelper`)**: Thay vì gắn cứng logic theo tên chuỗi ("điện", "nước"), mọi khoản phí dịch vụ trong hóa đơn được tính theo đơn giá nhân số lượng, trong đó số lượng được xác định tự động dựa trên Enum `BillingMethod`: với `METER_INDEX` số lượng bằng hiệu số giữa chỉ số mới và chỉ số cũ (ràng buộc chỉ số mới không nhỏ hơn chỉ số cũ); với `FIXED_PER_ROOM` số lượng cố định bằng 1; với `FIXED_PER_PERSON` hệ thống tự động đếm số khách đang thực ở (`countByContractIdAndIsResidentTrue`) làm số lượng mặc định; và với `FIXED_PER_UNIT` số lượng lấy theo số đơn vị đăng ký (như số lượng xe). Tổng tiền hóa đơn định kỳ bằng tổng tiền thuê phòng cộng tổng tiền các dịch vụ, cộng tổng các khoản phụ thu (`SURCHARGE`), trừ đi tổng các khoản giảm trừ (`DISCOUNT`) và chặn dưới không nhỏ hơn 0. Chỉ số công tơ `lastIndex` chỉ cập nhật khi lập hoặc chốt hóa đơn định kỳ, bảo toàn chỉ số khi hủy hoặc sửa bản nháp (`DRAFT`).
- **Quyết toán thanh lý hợp đồng cấn trừ tiền cọc (`InvoiceServiceImpl.createTerminationInvoice`)**: Trước khi thanh lý, hệ thống chặn cứng nếu `rootContractId` vẫn còn hóa đơn chưa hoàn tất (`DRAFT`, `UNPAID`, `PARTIALLY_PAID`, `OVERDUE`). Sau khi chốt công tơ cuối kỳ và phụ thu/giảm trừ để tính tổng cước thanh lý (không nhỏ hơn 0), hệ thống tự động đối trừ với tiền cọc hợp đồng: phần đã thanh toán bằng cọc là giá trị nhỏ hơn giữa tiền cọc và tổng cước thanh lý; phần hoàn trả cho khách là phần chênh lệch dương khi tiền cọc lớn hơn tổng cước (ngược lại bằng 0). Tùy kết quả đối trừ, hóa đơn thanh lý được rẽ nhánh trạng thái: nếu tiền cọc lớn hơn tổng cước sẽ chuyển `REFUND` (nếu đã hoàn tiền ngay) hoặc `PENDING_REFUND` (chờ chủ trọ hoàn trả khoản dư); nếu tiền cọc bằng đúng tổng cước sẽ tự động tất toán `PAID`; nếu tiền cọc nhỏ hơn tổng cước sẽ chuyển `PARTIALLY_PAID` (khi có cọc) hoặc `UNPAID` (khi không có cọc) để khách thuê đóng nốt phần còn thiếu.

### 2.2.6. Giao tiếp thời gian thực STOMP over WebSocket và Tác vụ tự động hóa
- **STOMP over WebSocket (`WebSocketConfig`, `RoommateGroupChatServiceImpl`)**: Thiết lập endpoint `/ws` (hỗ trợ cả WebSocket thuần và **SockJS** fallback) với Simple Message Broker `/topic` và tiền tố đích `/app`. Trước khi lưu và phát tán tin nhắn qua `SimpMessagingTemplate`, hệ thống xác thực tư cách thành viên nhóm (`isMemberOfGroup`: tác giả bài đăng hoặc ứng viên đã `APPROVED`) và lưu bền vững vào `roommate_chat_messages`.
- **Tác vụ định kỳ (`@Scheduled`)**: Kết hợp bộ dọn dẹp phiên/mã hết hạn với `RoommatePostScheduler` chạy theo lịch Cron `0 0 1 * * ?` (01:00 sáng hằng ngày) để tự động chuyển sang trạng thái `CLOSED` đối với các bài đăng tìm bạn ở ghép đã quá hạn 30 ngày.

---

## 2.3. Cơ sở lựa chọn ngôn ngữ, Framework, Cơ sở dữ liệu và Công cụ

- **Java 21 LTS và Spring Boot 3.4.3**: Kiểm soát kiểu chặt chẽ (*type-safe*), phù hợp cho các nghiệp vụ tài chính/hợp đồng đòi hỏi tính toàn vẹn cao; tích hợp sẵn `BufferedImage`/`Graphics2D` để tính `dHash` và đóng dấu Watermark trực tiếp trong JVM mà không phụ thuộc thư viện xử lý ảnh bên ngoài; hỗ trợ `@Transactional` và `@Scheduled` ổn định.
- **Spring Security 6, JJWT 0.12.6 và Springdoc OpenAPI 2.8.5**: Triển khai phân quyền RBAC qua `@PreAuthorize` kết hợp xác thực JWT, đồng thời tự động sinh đặc tả OpenAPI/Swagger UI (`/swagger-ui.html`) đồng bộ trực tiếp từ DTO và Bean Validation.
- **PostgreSQL, H2, Spring Data JPA và Flyway**: PostgreSQL đáp ứng toàn vẹn tham chiếu, ràng buộc `CHECK` cho Enum, độ chính xác số học cho tiền tệ/tọa độ, các hàm lượng giác phục vụ truy vấn Haversine và phép toán bit SQL cho Bitmask tiện ích; H2 hỗ trợ kiểm thử nhanh; cấu hình sẵn Flyway (`flyway-core`, `flyway-database-postgresql`) phục vụ quản lý phiên bản lược đồ CSDL.
- **React 19, TypeScript 5.7 và Vite 6 (`@vitejs/plugin-react-swc`)**: TypeScript đảm bảo đồng bộ chặt chẽ DTO và Enum giữa Frontend và Backend (*Single Source of Truth*); Vite kết hợp trình biên dịch SWC rút ngắn thời gian biên dịch và tối ưu đóng gói SPA.
- **TanStack React Query v5, Zustand v5 và Axios 1.7.9**: Tách biệt rõ **Server State** (quản lý cache phân trang, tự động `invalidateQueries` sau mutation ở TanStack Query) với **Client State** (phiên đăng nhập, cấu hình giao diện ở Zustand); Axios Interceptor xử lý đồng bộ hóa luồng gọi API và làm mới phiên.
- **Tailwind CSS v4 và Ant Design 6**: Ant Design 6 cung cấp các thành phần dữ liệu phức tạp (`Table` phân trang server-side, `Modal`, `Form`, `Timeline` cho lịch sử hợp đồng và Audit Log); kết hợp hệ thống **Semantic Design Tokens** (`THEME_PRESETS` trong `themes.ts`) và `AntdProvider` (`darkAlgorithm`) cho phép chuyển đổi đồng bộ nhiều bảng màu Sáng/Tối.
- **Leaflet 1.9.4, Node.js Tile Server và STOMP.js (`@stomp/stompjs`)**: Leaflet kết hợp Tile Server cục bộ (`tile-server.mjs`) hiển thị vị trí phòng trọ và vẽ vùng tìm kiếm bán kính đa điểm mượt mà không bị giới hạn request; `@stomp/stompjs` kết nối trực tiếp broker `/ws` phục vụ trò chuyện nhóm ở ghép theo thời gian thực.
