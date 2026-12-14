# Mô tả Biểu đồ Lớp — Chức năng Tạo bài đăng ở ghép

Biểu đồ lớp mô tả kiến trúc Backend của chức năng **Tạo bài đăng tìm người ở ghép** (hỗ trợ cả hai loại: đã có phòng trên hệ thống hoặc tìm bạn ghép quanh khu vực trên bản đồ, đồng bộ khởi tạo nhóm chat) theo cấu trúc 5 tầng: `controller`, `dto`, `service`, `repository` và `entity`.

## 1. Bảng mô tả các lớp

| Tầng | Tên lớp / Interface | Mô tả vai trò |
|---|---|---|
| Controller | `TenantRoommateController` | Tiếp nhận yêu cầu API `POST /api/v1/tenant/posts` tạo bài đăng tìm bạn ở ghép từ phía người thuê. |
| DTO | `RoommatePostRequest` | Chứa dữ liệu đầu vào khi đăng bài ở ghép (tiêu đề, mô tả, loại bài đăng, phòng liên kết nếu có, khu vực, giá chia sẻ, số người cần tìm, tọa độ bản đồ, tiêu chí sinh hoạt và danh sách ảnh). |
| DTO | `RoommatePostResponse` | Trả về thông tin chi tiết bài đăng ở ghép sau khi khởi tạo (thông tin tác giả, phòng liên kết, tiện nghi, dịch vụ snapshot, ảnh và thời hạn bài đăng). |
| DTO | `PostRoomInfo` | Chứa thông tin tóm tắt của phòng trọ liên kết gắn kèm trong `RoommatePostResponse`. |
| DTO | `PostServiceDto` | Chứa snapshot thông tin dịch vụ tiện ích (đơn giá, đơn vị, cách tính) lấy từ hợp đồng hiệu lực hoặc cấu hình phòng. |
| DTO | `RoommateMemberDto` | Mô tả thông tin thành viên trong nhóm ở ghép được tham chiếu trong cấu trúc phản hồi bài đăng. |
| DTO | `UserSummary` | Chứa thông tin hồ sơ công khai của người đăng bài trong `RoommatePostResponse`. |
| Service | `RoommateService` | Xử lý nghiệp vụ tạo bài đăng ở ghép: kiểm tra phòng/hợp đồng hiệu lực, snapshot dịch vụ, đối soát giá chia sẻ, lưu bài đăng, lưu album ảnh và đồng bộ nhóm chat. |
| Service | `ConversationService` | Giao diện liên kết sang module Chat để khởi tạo hội thoại nhóm và thêm tác giả vào nhóm trò chuyện của bài đăng (`syncGroupParticipant`). |
| Repository | `RoommatePostRepository` | Lưu dữ liệu bài đăng tìm bạn ở ghép mới vào bảng `roommate_posts`. |
| Repository | `RoommatePostImageRepository` | Lưu danh sách hình ảnh đính kèm của bài đăng vào bảng `roommate_post_images`. |
| Repository | `UserRepository` | Truy vấn thông tin tài khoản người đăng bài (`users`). |
| Repository | `RoomRepository` | Truy vấn thông tin phòng trọ khi người dùng tạo bài đăng gắn với phòng có sẵn (`rooms`). |
| Repository | `ContractRepository` | Kiểm tra hợp đồng thuê phòng đang hiệu lực của người đăng để lấy giá thuê và danh sách dịch vụ thỏa thuận (`contracts`). |
| Entity | `RoommatePost` | Thực thể lưu toàn bộ thông tin bài đăng tìm người ở ghép, tiêu chí lọc, vị trí bản đồ và trạng thái hiệu lực. |
| Entity | `RoommatePostImage` | Thực thể lưu từng đường dẫn ảnh và thứ tự hiển thị gắn với bài đăng ở ghép. |

## 2. Tóm tắt quan hệ trong sơ đồ

- **Quan hệ kết hợp (`Association`)**: Nối giữa `controller` – `service`, `service` – `service` (`RoommateService` – `ConversationService`), `service` – `repository`, `service` – `entity` (chỉ nối tới `RoommatePost` và `RoommatePostImage` do `RoommateService` trực tiếp khởi tạo), `service` – `dto` và kết nối nội tầng `dto` – `dto` (không nối trực tiếp `repository` – `entity`, `controller` – `dto` hay `dto` – `entity`).
- **Quan hệ thành phần (`Composition`)**: `RoommatePost` sở hữu danh sách `RoommatePostImage`.
