# Thiết kế Kỹ thuật: Chat Realtime Nhóm Ở Ghép & Quản Lý Vòng Đời Tin Đăng

- **Ngày tạo**: 2026-11-01
- **Dự án**: Roomi (Quản lý nhà trọ & Ghép người ở cùng thông minh)
- **Tác giả**: AI Assistant & Tech Lead
- **Trạng thái**: Approved

---

## 1. Bối Cảnh & Mục Tiêu

### 1.1. Bối cảnh
Người dùng tạo tin đăng tìm bạn ở ghép (`RoommatePost`) và tiếp nhận các đơn ứng tuyển (`RoommateApplication`). Khi chủ bài đăng phê duyệt (`APPROVED`) một hoặc nhiều ứng viên vào nhóm, các thành viên cần một kênh trao đổi tập trung trực tiếp trên hệ thống để bàn bạc chi tiết (giờ giấc xem phòng, phân chia đồ dùng chung, thỏa thuận đóng cọc...) mà không phải chuyển sang ứng dụng bên thứ ba.

Đồng thời, để tránh tình trạng tin đăng "rác" tồn tại vĩnh viễn trên sàn khi người dùng đã tìm được bạn hoặc không còn nhu cầu, hệ thống cần cơ chế tự động hết hạn sau 30 ngày (nếu không được gia hạn) và giao diện trực quan cảnh báo thời hạn cho chủ tin.

### 1.2. Mục tiêu
1. **Chat Realtime Nhóm Ở Ghép**:
   - Sử dụng WebSocket STOMP chuẩn enterprise của Spring Boot 3 + `@stomp/stompjs` trên React 19.
   - Giới hạn quyền nghiêm ngặt: Chỉ chủ bài đăng (`post.author`) và các ứng viên đã được phê duyệt (`status == APPROVED`) mới có quyền kết nối, gửi và xem tin nhắn nhóm.
   - Tin nhắn được lưu trữ bền vững trong CSDL (`roommate_chat_messages`) và hỗ trợ tải lại lịch sử qua REST API.
2. **Vòng đời tin đăng & Tự động đóng tin**:
   - Thêm `expiresAt` vào bài đăng (`RoommatePost`), mặc định 30 ngày kể từ lúc tạo hoặc lúc gia hạn gần nhất.
   - Scheduled Job chạy nền hàng ngày tự động đóng các tin quá hạn (`status = CLOSED`).
   - Cung cấp API `POST /api/v1/tenant/posts/{id}/renew` để chủ bài đăng gia hạn thêm 30 ngày bất cứ lúc nào.
   - Frontend hiển thị đếm ngược thời gian hết hạn dạng badge và nút gia hạn tiện lợi kèm popup xác nhận.

---

## 2. Kiến Trúc & Thiết Kế Chi Tiết

### 2.1. Backend (Spring Boot 3 + Java 21)

#### A. Dependencies
Thêm `spring-boot-starter-websocket` vào `pom.xml`:
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-websocket</artifactId>
</dependency>
```

#### B. Cấu hình WebSocket STOMP (`WebSocketConfig.java`)
- Thư mục: `backend/src/main/java/com/doan/core/common/config/WebSocketConfig.java`
- Kích hoạt `@EnableWebSocketMessageBroker`:
  - `registerStompEndpoints`: Endpoint `/ws` hỗ trợ SockJS fallback.
  - `configureMessageBroker`:
    - Prefix tin nhắn ứng dụng: `/app`.
    - Simple broker topics: `/topic`.

#### C. CSDL & Thực thể JPA
1. **Cập nhật `RoommatePost`**:
   - Thêm cột `expires_at` (`LocalDateTime expiresAt`).
   - Khi tạo mới: `expiresAt = LocalDateTime.now().plusDays(30)`.
2. **Tạo thực thể mới `RoommateChatMessage`**:
   - Bảng: `roommate_chat_messages`.
   - Các trường:
     - `id`: Long (PK).
     - `post`: `@ManyToOne` tới `RoommatePost`.
     - `sender`: `@ManyToOne` tới `User`.
     - `content`: `TEXT`, không được để trống.
     - `createdAt`: `LocalDateTime` (kế thừa từ `BaseEntity`).
3. **Repository `RoommateChatMessageRepository`**:
   - `findByPostIdOrderByCreatedAtAsc(Long postId)`: Lấy toàn bộ lịch sử tin nhắn của nhóm theo thứ tự thời gian.

#### D. API & WebSocket Service
1. **`RoommateGroupChatService`**:
   - Kiểm tra quyền: `boolean isMemberOfGroup(Long userId, Long postId)`.
     - Trả về `true` nếu `userId == post.getAuthor().getId()`.
     - Trả về `true` nếu tồn tại `RoommateApplication` có `postId == postId`, `applicantId == userId`, `status == RoommateApplicationStatus.APPROVED`.
   - `List<ChatMessageResponse> getGroupMessages(Long userId, Long postId)`: Kiểm tra quyền và trả về lịch sử tin nhắn.
   - `ChatMessageResponse saveAndBroadcastMessage(Long userId, Long postId, String content)`:
     - Kiểm tra quyền.
     - Lưu `RoommateChatMessage` vào CSDL.
     - Phát tin nhắn tới topic `/topic/roommate-group.{postId}`.
2. **Endpoints REST (`TenantRoommateController`)**:
   - `GET /api/v1/tenant/posts/{postId}/messages`: Lấy lịch sử chat.
   - `POST /api/v1/tenant/posts/{postId}/renew`: Gia hạn bài đăng thêm 30 ngày (cập nhật `expiresAt`).
3. **Controller WebSocket (`RoommateChatWebSocketController`)**:
   - `@MessageMapping("/roommate-group.send.{postId}")`: Nhận payload `{ content: string }`, xác thực người dùng từ `Principal`, gọi service lưu và gửi broadcast.
4. **Scheduled Task (`RoommatePostScheduler.java`)**:
   - Kích hoạt `@EnableScheduling` trong `CoreApplication.java`.
   - `@Scheduled(cron = "0 0 1 * * ?")`:
     - Truy vấn tất cả bài đăng `status == OPEN` và `expiresAt < now()`.
     - Cập nhật sang `status = CLOSED`.
     - Ghi log thông báo số bài đăng đã được đóng tự động.

---

### 2.2. Frontend (React 19 + TypeScript + Ant Design 5 + Tailwind CSS)

#### A. Thư viện
Cài đặt `@stomp/stompjs` để kết nối WebSocket STOMP client an toàn, có sẵn auto-reconnect và heartbeat.

#### B. Component & Quản lý State
1. **Component `RoommateGroupChatDrawer.tsx`**:
   - Đặt tại: `frontend/src/features/tenant/components/RoommateGroupChatDrawer.tsx`.
   - Giao diện: Ant Design `<Drawer>` mở từ bên phải.
   - Header: Tên bài đăng, danh sách thành viên trong nhóm kèm avatar.
   - Body: Danh sách bong bóng chat:
     - Tin nhắn của bản thân: Căn phải, nền `bg-stay-primary`, chữ trắng.
     - Tin nhắn của bạn cùng phòng: Căn trái, avatar, tên người gửi và thời gian nhắn.
   - Footer: Input text + nút gửi (biểu tượng Send / icon gửi tin), hỗ trợ nhấn `Enter` để gửi tin nhanh.
   - Xử lý kết nối:
     - Khi mở Drawer: Kết nối STOMP client tới `/ws`, subscribe vào `/topic/roommate-group.{postId}`.
     - Khi đóng Drawer: Hủy subscribe và disconnect STOMP client sạch sẽ, chống rò rỉ bộ nhớ.
2. **Component `PostExpiryBadge.tsx`**:
   - Tính toán số ngày còn lại:
     - Còn > 7 ngày: Màu xanh ngọc (an toàn).
     - Còn 1 - 7 ngày: Màu cam (cảnh báo sắp hết hạn).
     - Đã hết hạn (<= 0 ngày): Màu đỏ.
   - Nút **"Gia hạn tin (+30 ngày)"**: Ant Design `<Popconfirm>` hỏi xác nhận, khi bấm gọi mutation `renewPost` thành công hiển thị `message.success`.
3. **Tích hợp vào các màn hình**:
   - **`RoommatePostDetailPage.tsx`**:
     - Nếu người dùng hiện tại là chủ phòng hoặc thành viên được duyệt (`APPROVED`), hiển thị nút **"Trò chuyện nhóm"** nổi bật.
     - Hiển thị badge thời hạn bài đăng và nút gia hạn nếu là chủ bài đăng.
   - **`MyRoommatePostsPage.tsx`**:
     - Hiển thị badge thời hạn và nút "Gia hạn" trên từng thẻ bài đăng của tôi.
     - Nút "Chat nhóm" mở Drawer ngay tại danh sách bài đăng.

---

## 3. Kế Hoạch Kiểm Thử & Xác Minh

1. **Kiểm tra Backend**:
   - `mvn test-compile` đạt `BUILD SUCCESS`.
   - Unit test / Service test kiểm tra quyền gửi và đọc tin nhắn:
     - Người ngoài không được phép lấy tin nhắn hoặc gửi tin nhắn.
     - Chủ phòng và thành viên `APPROVED` gửi tin nhắn thành công.
     - Gia hạn tin đăng cộng chính xác 30 ngày vào `expiresAt`.
2. **Kiểm tra Frontend**:
   - `npm run build` không có lỗi TypeScript hay cảnh báo compile.
   - Kiểm tra UI Chat Drawer đóng/mở mượt mà, cuộn tin nhắn trơn tru, hiển thị đếm ngược ngày hết hạn chính xác.
