# Mô tả Biểu đồ Lớp — Module Nhắn tin & Hội thoại

Biểu đồ lớp mô tả kiến trúc Backend cốt lõi của Module Nhắn tin & Hội thoại (hỗ trợ danh sách hội thoại, chat 1-1 và chat nhóm qua REST API kết hợp phát tin nhắn thời gian thực) theo cấu trúc 5 tầng: `controller`, `dto`, `service`, `repository` và `entity`.

## 1. Bảng mô tả các lớp

| Tầng | Tên lớp / Interface | Mô tả vai trò |
|---|---|---|
| Controller | `ConversationController` | Tiếp nhận các yêu cầu API lấy danh sách hội thoại, mở/tạo hội thoại 1-1 hoặc nhóm, xem lịch sử tin nhắn, gửi tin nhắn và đánh dấu đã đọc. |
| DTO | `StartConversationRequest` | Chứa mã người dùng mục tiêu (`targetUserId`) để mở hoặc khởi tạo hội thoại trực tiếp 1-1. |
| DTO | `SendMessageRequest` | Chứa nội dung (`content`) và loại tin nhắn (`TEXT`, `IMAGE`...) khi gửi tin nhắn vào cuộc hội thoại. |
| DTO | `ConversationResponse` | Trả về thông tin cuộc hội thoại (loại hội thoại, tiêu đề, đối tác, tin nhắn cuối, số tin chưa đọc, thời gian cập nhật). |
| DTO | `MessageResponse` | Trả về thông tin chi tiết từng tin nhắn kèm người gửi (`sender`) dùng cho REST API và phát realtime. |
| DTO | `UserSummary` | Chứa thông tin tóm tắt của người tham gia/người gửi tin nhắn trong hội thoại (`UserSummary.chatParticipant`). |
| Service | `ConversationService` | Xử lý nghiệp vụ quản lý hội thoại, kiểm tra quyền thành viên, lưu tin nhắn, đếm tin chưa đọc và đánh dấu đã đọc. |
| Repository | `ConversationRepository` | Truy vấn cuộc hội thoại theo `directKey`, `postId`, danh sách hội thoại của người dùng và lưu mốc tin nhắn cuối (`conversations`). |
| Repository | `ConversationParticipantRepository` | Quản lý thành viên tham gia hội thoại, cập nhật thời điểm đọc gần nhất (`lastReadAt`) và lấy danh sách người nhận thông báo realtime (`conversation_participants`). |
| Repository | `ChatMessageRepository` | Truy vấn lịch sử tin nhắn theo thứ tự thời gian, lấy tin nhắn mới nhất và thống kê số tin chưa đọc (`chat_messages`). |
| Entity | `Conversation` | Thực thể đại diện cho một cuộc hội thoại (`DIRECT` hoặc `ROOMMATE_GROUP`). |
| Entity | `ConversationParticipant` | Thực thể lưu liên kết thành viên tham gia hội thoại và mốc thời gian đã đọc gần nhất (`lastReadAt`). |
| Entity | `ChatMessage` | Thực thể lưu nội dung và phân loại từng tin nhắn thuộc về một cuộc hội thoại. |

## 2. Tóm tắt quan hệ trong sơ đồ

- **Quan hệ kết hợp (`Association`)**: Nối giữa `controller` – `service`, `service` – `repository`, `service` – `entity` (nối tới `Conversation`, `ConversationParticipant`, `ChatMessage`), `service` – `dto` và kết nối nội tầng `dto` – `dto` (không nối trực tiếp `repository` – `entity`, `controller` – `dto` hay `dto` – `entity`).
- **Quan hệ thành phần (`Composition`)**: `Conversation` sở hữu tập hợp các `ConversationParticipant` và `ChatMessage`.
