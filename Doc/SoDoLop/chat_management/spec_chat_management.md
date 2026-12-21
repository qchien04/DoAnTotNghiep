# Đặc tả lớp — Module Nhắn tin & Hội thoại (Chat Management)

Đặc tả danh sách lớp và từng hàm chính trong sơ đồ lớp class_diagram_chat_management.puml (cụm Conversation + ConversationParticipant + ChatMessage được gộp gọn ở tầng Entity).

| Lớp / Nhóm lớp | Hàm | Mô tả chức năng |
|---|---|---|
| **ConversationController (Controller)** | `getMyConversations()` | Lấy danh sách các cuộc hội thoại của người dùng hiện tại. |
|  | `openOrCreateDirect()` | Mở hoặc khởi tạo hội thoại trực tiếp 1-1 theo targetUserId. |
|  | `openOrGetRoommateGroup()` | Mở hoặc đồng bộ hội thoại nhóm của bài đăng ở ghép. |
|  | `getMessages()` | Tải lịch sử tin nhắn trong một cuộc hội thoại. |
|  | `sendMessage()` | Gửi tin nhắn văn bản hoặc hình ảnh vào cuộc hội thoại. |
|  | `markAsRead()` | Đánh dấu người dùng đã đọc toàn bộ tin nhắn đến hiện tại. |
| **ConversationService (Service)** | `getMyConversations()` | Tổng hợp danh sách hội thoại kèm tin cuối và số tin chưa đọc. |
|  | `openOrCreateDirect()` | Tạo khóa directKey duy nhất, tìm hoặc tạo mới hội thoại 1-1. |
|  | `openOrCreateRoommateGroup()` | Tìm hoặc khởi tạo nhóm chat gắn bài ở ghép và đồng bộ thành viên. |
|  | `getMessages()` | Kiểm tra tư cách thành viên (403 nếu ngoài nhóm) và trả về tin nhắn. |
|  | `sendMessage()` | Kiểm tra thành viên, lưu tin nhắn vào DB và phát realtime qua STOMP. |
|  | `markAsRead()` | Cập nhật mốc thời gian đã đọc gần nhất (lastReadAt) của thành viên. |
| **ConversationRepository (Repository)** | `findByDirectKey()` | Tìm hội thoại 1-1 duy nhất theo cặp directKey. |
|  | `findByPostId()` | Tìm hội thoại nhóm gắn với ID bài đăng ở ghép. |
|  | `findUserConversations()` | Lấy danh sách hội thoại mà người dùng đang tham gia. |
|  | `findByIdWithPost()` | Tìm hội thoại kèm thông tin bài đăng ở ghép liên kết. |
|  | `save()` | Lưu hoặc cập nhật thông tin cuộc hội thoại. |
| **ConversationParticipantRepository (Repository)** | `findByConversationIdAndUserId()` | Tìm bản ghi thành viên trong hội thoại theo userId. |
|  | `existsByConversationIdAndUserId()` | Kiểm tra người dùng có phải thành viên hợp lệ của hội thoại. |
|  | `findParticipantUserIds()` | Lấy danh sách ID thành viên để phát tin nhắn realtime. |
|  | `findByConversationIdInWithUser()` | Tải thông tin người tham gia cho nhiều hội thoại cùng lúc. |
|  | `save()` | Lưu thành viên hoặc cập nhật lastReadAt. |
| **ChatMessageRepository (Repository)** | `findByConversationIdOrderByCreatedAtAsc()` | Lấy lịch sử tin nhắn theo thứ tự thời gian tăng dần. |
|  | `findLatestMessagesByConversationIds()` | Lấy tin nhắn cuối cùng cho từng cuộc hội thoại. |
|  | `countUnreadMessagesByConversation()` | Thống kê số lượng tin nhắn chưa đọc của người dùng theo từng hội thoại. |
|  | `save()` | Lưu nội dung tin nhắn mới vào cơ sở dữ liệu. |
| **DTO (Request & Response Chat)** | `publicProfile(), withContact(), chatParticipant()...` | StartConversationRequest và SendMessageRequest nhận dữ liệu mở chat/gửi tin; ConversationResponse, MessageResponse và UserSummary trả dữ liệu hội thoại và thành viên. |
| **Entity (Cụm dữ liệu Hội thoại)** | — | Conversation (DIRECT / ROOMMATE_GROUP) sở hữu danh sách ConversationParticipant và ChatMessage. |
