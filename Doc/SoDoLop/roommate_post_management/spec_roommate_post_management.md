# Mô tả Biểu đồ Lớp — Module Quản lý Bài đăng ở ghép (Roommate Post Management)

Biểu đồ lớp mô tả kiến trúc Backend của module **Quản lý Bài đăng ở ghép** (bao gồm tìm kiếm, xem chi tiết, đăng tin mới, đóng/mở lại/hoàn thành/gia hạn bài đăng, nộp đơn ứng tuyển, duyệt/từ chối ứng viên, rời hoặc mời thành viên khỏi nhóm và đồng bộ nhóm chat) theo cấu trúc 5 tầng: `controller`, `dto`, `service`, `repository` và `entity`.

## 1. Bảng mô tả các lớp

| Tầng | Tên lớp / Interface | Mô tả vai trò |
|---|---|---|
| Controller | `TenantRoommateController` | Tiếp nhận các API quản lý bài đăng và đơn ứng tuyển ở ghép (`/api/v1/tenant/posts/**`, `/api/v1/tenant/applications/**`) từ phía người thuê. |
| DTO | `RoommatePostSearchRequest` | Tham số lọc và phân trang khi tìm kiếm bài đăng ở ghép công khai (từ khóa, khu vực, có phòng hay không, khoảng giá, giới tính, hút thuốc). |
| DTO | `TenantMyRoommatePostFilterRequest` | Tham số lọc và phân trang danh sách bài đăng ở ghép của bản thân người dùng (trạng thái, loại tin, từ khóa). |
| DTO | `RoommatePostRequest` | Dữ liệu đầu vào khi tạo bài đăng ở ghép (tiêu đề, mô tả, loại bài đăng, `roomId` nếu gắn phòng hệ thống, khu vực, giá chia sẻ, tọa độ bản đồ, tiêu chí và danh sách ảnh). |
| DTO | `RoommateApplicationRequest` | Dữ liệu đầu vào khi người thuê gửi đơn xin gia nhập nhóm ở ghép (lời giới thiệu, giới tính, thói quen hút thuốc, thú cưng). |
| DTO | `TenantRejectApplicationRequest` | Chứa lý do từ chối khi chủ bài đăng từ chối đơn ứng tuyển của ứng viên. |
| DTO | `RoommatePostResponse` | Dữ liệu phản hồi chi tiết bài đăng ở ghép (tác giả, phòng liên kết, tiện nghi, dịch vụ snapshot, ảnh, trạng thái ứng tuyển và danh sách thành viên). |
| DTO | `RoommateApplicationResponse` | Dữ liệu phản hồi thông tin đơn ứng tuyển ở ghép kèm hồ sơ ứng viên (`UserSummary`). |
| DTO | `PostRoomInfo` | Thông tin tóm tắt phòng trọ liên kết gắn kèm trong `RoommatePostResponse`. |
| DTO | `PostServiceDto` | Snapshot thông tin dịch vụ tiện ích (tên, đơn giá, đơn vị, cách tính) lấy từ hợp đồng hiệu lực hoặc cấu hình phòng. |
| DTO | `RoommateMemberDto` | Mô tả thông tin thành viên chính thức trong nhóm ở ghép (trưởng nhóm và các ứng viên đã được duyệt). |
| DTO | `UserSummary` | Thông tin tóm tắt người dùng (tác giả bài đăng hoặc ứng viên ứng tuyển). |
| Service | `RoommateService` | Điều phối toàn bộ nghiệp vụ bài đăng ở ghép: tìm kiếm, tạo bài, đóng/mở lại/hoàn thành/gia hạn tin, nộp đơn, tự động duyệt hoặc duyệt/từ chối thủ công, kick/rời nhóm và đồng bộ nhóm chat. |
| Service | `ConversationService` | Giao diện liên kết sang module Chat để thêm hoặc gỡ thành viên khỏi nhóm trò chuyện của bài đăng (`syncGroupParticipant`, `removeGroupParticipant`). |
| Repository | `RoommatePostRepository` | Truy vấn, lọc phân trang và lưu trữ thực thể bài đăng ở ghép (`roommate_posts`). |
| Repository | `RoommatePostImageRepository` | Lưu danh sách hình ảnh đính kèm của bài đăng (`roommate_post_images`). |
| Repository | `RoommateApplicationRepository` | Truy vấn, kiểm tra trùng lặp, lưu và xóa đơn ứng tuyển ở ghép (`roommate_applications`). |
| Repository | `UserRepository` | Truy vấn tài khoản tác giả bài đăng hoặc ứng viên ứng tuyển (`users`). |
| Repository | `RoomRepository` | Truy vấn phòng trọ liên kết và kiểm tra trạng thái phòng khi mở lại bài đăng (`rooms`). |
| Repository | `ContractRepository` | Kiểm tra hợp đồng hiệu lực hoặc hợp đồng đã thanh lý của người đăng để lấy giá/dịch vụ và xác thực quyền mở lại bài đăng (`contracts`). |
| Entity | `RoommatePost` | Thực thể lưu toàn bộ thông tin bài đăng ở ghép, tiêu chí lọc, vị trí bản đồ, thời hạn 30 ngày và trạng thái nhóm. |
| Entity | `RoommatePostImage` | Thực thể lưu đường dẫn ảnh và thứ tự hiển thị gắn với bài đăng ở ghép. |
| Entity | `RoommateApplication` | Thực thể lưu đơn ứng tuyển xin gia nhập nhóm ở ghép, tiêu chí cá nhân, trạng thái duyệt và lý do từ chối. |

## 2. Tóm tắt quan hệ trong sơ đồ

- **Quan hệ kết hợp (`Association`)**: Nối giữa `controller` – `service`, `service` – `service` (`RoommateService` – `ConversationService`), `service` – `repository`, `service` – `entity` (chỉ nối tới `RoommatePost`, `RoommatePostImage` và `RoommateApplication` do `RoommateService` trực tiếp khởi tạo), `service` – `dto` (với các DTO Request/Response chính) và nội tầng `dto` – `dto` (không nối `repository` – `entity`, `controller` – `dto` hay `dto` – `entity`).
- **Quan hệ thành phần (`Composition`)**: `RoommatePost` sở hữu danh sách `RoommatePostImage` và các đơn ứng tuyển `RoommateApplication`.
