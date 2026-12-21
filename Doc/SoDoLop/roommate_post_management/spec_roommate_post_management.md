# Đặc tả lớp — Module Quản lý Bài đăng ở ghép (Roommate Post Management)

Đặc tả danh sách lớp và từng hàm chính trong sơ đồ lớp class_diagram_roommate_post_management.puml (cụm RoommatePost + RoommatePostImage + RoommateApplication được gộp gọn ở tầng Entity).

| Lớp / Nhóm lớp | Hàm | Mô tả chức năng |
|---|---|---|
| **TenantRoommateController (Controller)** | `searchPosts()` | Tìm kiếm công khai bài đăng tìm bạn ở ghép theo bộ lọc. |
|  | `getPostById()` | Xem chi tiết bài đăng ở ghép kèm dịch vụ và thành viên. |
|  | `getMyPosts()` | Lấy danh sách bài đăng ở ghép cá nhân của người thuê. |
|  | `createPost()` | Tạo bài đăng tìm bạn ở ghép theo nguồn phòng đã chọn. |
|  | `closePost()` | Đóng bài đăng ở ghép, ngừng nhận đơn mới. |
|  | `reopenPost()` | Mở lại bài đăng đang đóng nếu phòng/hợp đồng vẫn hợp lệ. |
|  | `lockGroup()` | Đánh dấu hoàn thành và chốt danh sách nhóm ở ghép. |
|  | `applyToGroup()` | Nộp đơn ứng tuyển tham gia nhóm ở ghép. |
|  | `getPostApplications()` | Xem danh sách đơn ứng tuyển và thành viên của bài đăng. |
|  | `approveApplication()` | Duyệt đơn ứng tuyển vào nhóm ở ghép. |
|  | `rejectApplication()` | Từ chối đơn ứng tuyển kèm lý do phản hồi. |
|  | `kickMember()` | Mời một thành viên đã duyệt rời khỏi nhóm ở ghép. |
|  | `renewPost()` | Gia hạn thời gian hiển thị bài đăng thêm 30 ngày. |
|  | `leavePost()` | Rút đơn ứng tuyển hoặc tự rời khỏi nhóm ở ghép. |
| **RoommateService (Service)** | `searchPosts()` | Kiểm tra khoảng giá hợp lệ và lọc danh sách bài đăng đang mở. |
|  | `getPostById()` | Trả chi tiết bài đăng kèm danh sách thành viên nhóm. |
|  | `getMyPosts()` | Lọc phân trang các bài đăng của tác giả hoặc bài đã tham gia. |
|  | `createPost()` | Nạp giá/dịch vụ từ hợp đồng hoặc phòng, lưu bài 30 ngày và tạo nhóm chat. |
|  | `closePost()` | Kiểm tra quyền tác giả và chuyển bài sang trạng thái CLOSED. |
|  | `reopenPost()` | Kiểm tra hợp đồng/phòng chưa bị thanh lý hay mất trống trước khi mở lại OPEN. |
|  | `lockGroup()` | Chuyển trạng thái bài đăng sang COMPLETED để chốt nhóm. |
|  | `applyToGroup()` | Kiểm tra điều kiện ứng tuyển, đối chiếu tiêu chí lọc và tự duyệt nếu bật auto-approve. |
|  | `getPostApplications()` | Lấy toàn bộ đơn ứng tuyển của bài đăng theo quyền tác giả. |
|  | `approveApplication()` | Kiểm tra sức chứa tối đa, duyệt đơn và đồng bộ thêm vào nhóm chat. |
|  | `rejectApplication()` | Cập nhật đơn ứng tuyển sang REJECTED kèm lý do từ chối. |
|  | `leavePost()` | Xóa đơn/rời nhóm, giảm số thành viên và gỡ khỏi nhóm chat (đóng bài nếu là tác giả). |
|  | `kickMember()` | Chuyển đơn thành viên sang REJECTED, giảm sĩ số và xóa khỏi nhóm chat. |
|  | `renewPost()` | Cộng thêm 30 ngày hạn hiển thị và mở lại bài nếu đủ điều kiện. |
| **ConversationService (Service)** | `syncGroupParticipant()` | Thêm người dùng vào nhóm trò chuyện của bài đăng ở ghép. |
|  | `removeGroupParticipant()` | Xóa người dùng khỏi nhóm trò chuyện của bài đăng ở ghép. |
| **RoommatePostRepository (Repository)** | `findById()` | Tìm bài đăng ở ghép theo ID. |
|  | `save()` | Lưu hoặc cập nhật thực thể bài đăng ở ghép. |
|  | `filterUserPosts()` | Lọc danh sách bài đăng liên quan tới người dùng hiện tại. |
|  | `searchPosts()` | Tìm kiếm công khai bài đăng ở ghép theo từ khóa, khu vực, giá và tiêu chí. |
| **RoommatePostImageRepository (Repository)** | `saveAll()` | Lưu danh sách ảnh phòng ngoài sàn đính kèm bài đăng. |
| **RoommateApplicationRepository (Repository)** | `findById()` | Tìm đơn ứng tuyển theo ID. |
|  | `findByPostIdOrderByCreatedAtDesc()` | Lấy danh sách đơn ứng tuyển của bài đăng theo thời gian giảm dần. |
|  | `findByPostIdAndApplicantId()` | Tìm đơn ứng tuyển theo bài đăng và ứng viên. |
|  | `existsByPostIdAndApplicantIdAndStatus()` | Kiểm tra ứng viên đã có đơn ở trạng thái chỉ định hay chưa. |
|  | `save()` | Lưu hoặc cập nhật đơn ứng tuyển. |
|  | `delete()` | Xóa đơn ứng tuyển khi ứng viên rút đơn hoặc rời nhóm. |
| **UserRepository (Repository)** | `findById()` | Tìm tài khoản người dùng theo ID. |
| **RoomRepository (Repository)** | `findById()` | Tìm phòng trọ gắn với bài đăng theo ID. |
| **ContractRepository (Repository)** | `findActiveContractByUserIdAndRoomId()` | Tìm hợp đồng hiệu lực của người thuê tại phòng gắn bài. |
|  | `existsTerminatedContractByUserIdAndRoomIdSince()` | Kiểm tra hợp đồng tại phòng đã thanh lý sau thời điểm đăng bài hay chưa. |
| **DTO (Nhóm Request ở ghép)** | `toPageable(), getResolvedKeyword(), getGender(), setGender()` | RoommatePostSearchRequest và TenantMyRoommatePostFilterRequest lọc tìm kiếm phân trang; RoommatePostRequest, RoommateApplicationRequest và TenantRejectApplicationRequest mang dữ liệu đăng bài, ứng tuyển và từ chối. |
| **DTO (Nhóm Response ở ghép)** | `fromEntity(), fromAuthor(), fromApplication()` | RoommatePostResponse (+ PostRoomInfo, PostServiceDto, RoommateMemberDto), RoommateApplicationResponse và UserSummary trả thông tin bài đăng, dịch vụ snapshot, thành viên và hồ sơ ứng tuyển. |
| **Entity (Cụm dữ liệu Ở ghép)** | — | RoommatePost sở hữu danh sách RoommatePostImage và RoommateApplication (Composition). |
