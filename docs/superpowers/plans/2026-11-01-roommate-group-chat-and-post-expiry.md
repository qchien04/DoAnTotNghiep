# Kế Hoạch Triển Khai: Chat Realtime Nhóm Ở Ghép & Quản Lý Vòng Đời Tin Đăng

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Triển khai tính năng chat realtime cho nhóm người tìm ở ghép (chủ tin + thành viên đã duyệt) bằng WebSocket STOMP, kèm cơ chế tự động hết hạn tin đăng sau 30 ngày (Scheduled Job) và tính năng gia hạn tin trên Frontend.

**Architecture:** 
- Backend sử dụng `spring-boot-starter-websocket` với STOMP Message Broker (`/ws`, broadcast `/topic/roommate-group.{postId}`, đích gửi `/app/roommate-group.send.{postId}`).
- Lưu trữ lịch sử tin nhắn trong bảng `roommate_chat_messages` và bổ sung `expires_at` vào bảng `roommate_posts`.
- REST API hỗ trợ tải lịch sử chat và gia hạn tin đăng.
- Scheduled Job hàng ngày tự động đóng các tin hết hạn.
- Frontend sử dụng `@stomp/stompjs` tích hợp vào Ant Design Drawer và hiển thị badge đếm ngược ngày hết hạn.

**Tech Stack:** Spring Boot 3.4.3, Java 21, WebSocket STOMP, React 19, TypeScript, Ant Design 5, Tailwind CSS, `@stomp/stompjs`.

**Spec:** [`docs/superpowers/specs/2026-11-01-roommate-group-chat-and-post-expiry-design.md`](file:///E:/DoAnTotNgiep/docs/superpowers/specs/2026-11-01-roommate-group-chat-and-post-expiry-design.md)

## Global Constraints

- Backend phải biên dịch thành công (`mvn test-compile`) với 0 lỗi.
- Frontend phải build thành công (`npm run build`) với 0 lỗi TypeScript.
- Màu sắc & Semantic tokens tuân thủ nghiêm ngặt: `bg-stay-bg`, `bg-stay-card-bg`, `text-stay-text`, `border-stay-border`, `bg-stay-primary`.
- Không sử dụng các giá trị enum chắp vá (tuân thủ `RoommatePostStatus: OPEN, COMPLETED, CLOSED`).
- Kiểm tra quyền bảo mật: Chỉ cho phép chủ phòng (`post.author`) và thành viên được duyệt (`RoommateApplicationStatus.APPROVED`) truy cập vào phòng chat nhóm.

## Review Focus

- Người dùng không thuộc nhóm (khách vãng lai hoặc ứng viên chưa được duyệt) cố gắng kết nối hoặc lấy tin nhắn nhóm -> Phải nhận lỗi `403 FORBIDDEN`.
- Tin nhắn gửi lên bị rỗng hoặc chỉ có khoảng trắng -> Bị từ chối không lưu CSDL và không broadcast.
- Tin nhắn gửi realtime nhận được tức thì bởi các thành viên đang mở Drawer mà không cần tải lại trang.
- Tin đăng quá 30 ngày tự động chuyển `status = CLOSED`, không xuất hiện trên trang tìm kiếm công khai.
- Chủ phòng bấm nút gia hạn -> `expiresAt` được cộng thêm chính xác 30 ngày và tin mở lại `status = OPEN` nếu trước đó đã bị đóng do hết hạn.

---

### Task 1: Backend - Thêm Dependency WebSocket & Cấu Trúc Dữ Liệu CSDL

**Files:**
- Modify: `backend/pom.xml`
- Modify: `backend/src/main/java/com/doan/core/business/entity/RoommatePost.java`
- Create: `backend/src/main/java/com/doan/core/business/entity/RoommateChatMessage.java`
- Create: `backend/src/main/java/com/doan/core/business/repository/RoommateChatMessageRepository.java`

**Interfaces:**
- Produces:
  - `RoommatePost.getExpiresAt() / setExpiresAt(LocalDateTime)`
  - `RoommateChatMessage` entity
  - `RoommateChatMessageRepository.findByPostIdOrderByCreatedAtAsc(Long postId)`

- [ ] **Step 1: Thêm dependency `spring-boot-starter-websocket` vào `backend/pom.xml`**
- [ ] **Step 2: Thêm trường `expiresAt` vào `RoommatePost.java`**
- [ ] **Step 3: Tạo thực thể `RoommateChatMessage.java` kế thừa `BaseEntity`**
- [ ] **Step 4: Tạo repository `RoommateChatMessageRepository.java`**
- [ ] **Step 5: Kiểm tra biên dịch backend `mvn test-compile`**
- [ ] **Step 6: Commit**
  ```bash
  git add backend/pom.xml backend/src/main/java/com/doan/core/business/entity/ backend/src/main/java/com/doan/core/business/repository/
  git commit -m "feat(chat): add websocket dependency, chat message entity and post expiresAt"
  ```

---

### Task 2: Backend - Cấu Hình WebSocket STOMP & DTOs Chat & Service

**Files:**
- Create: `backend/src/main/java/com/doan/core/common/config/WebSocketConfig.java`
- Create: `backend/src/main/java/com/doan/core/business/dto/tenant/ChatMessageResponse.java`
- Create: `backend/src/main/java/com/doan/core/business/dto/tenant/SendChatMessageRequest.java`
- Create: `backend/src/main/java/com/doan/core/business/service/RoommateGroupChatService.java`
- Create: `backend/src/main/java/com/doan/core/business/service/impl/RoommateGroupChatServiceImpl.java`

**Interfaces:**
- Consumes: `RoommateChatMessageRepository`, `RoommatePostRepository`, `RoommateApplicationRepository`, `UserRepository`
- Produces:
  - `RoommateGroupChatService.getGroupMessages(Long userId, Long postId): List<ChatMessageResponse>`
  - `RoommateGroupChatService.saveAndBroadcastMessage(Long userId, Long postId, String content): ChatMessageResponse`
  - `RoommateGroupChatService.renewPost(Long userId, Long postId): LocalDateTime`

- [ ] **Step 1: Tạo cấu hình `WebSocketConfig.java` kích hoạt STOMP Message Broker**
- [ ] **Step 2: Tạo DTOs `ChatMessageResponse.java` và `SendChatMessageRequest.java`**
- [ ] **Step 3: Tạo service interface `RoommateGroupChatService.java`**
- [ ] **Step 4: Cài đặt logic trong `RoommateGroupChatServiceImpl.java` với kiểm tra phân quyền (chủ phòng + thành viên APPROVED)**
- [ ] **Step 5: Cập nhật `createPostWithRoom` & `createPostWithoutRoom` trong `TenantRoommateServiceImpl.java` để set `expiresAt = now + 30 days`**
- [ ] **Step 6: Kiểm tra biên dịch backend `mvn test-compile`**
- [ ] **Step 7: Commit**
  ```bash
  git add backend/src/main/java/com/doan/core/
  git commit -m "feat(chat): add websocket config, chat service and renew logic"
  ```

---

### Task 3: Backend - REST API, WebSocket Controller & Scheduled Job Hết Hạn

**Files:**
- Create: `backend/src/main/java/com/doan/core/business/controller/tenant/RoommateChatWebSocketController.java`
- Modify: `backend/src/main/java/com/doan/core/business/controller/tenant/TenantRoommateController.java`
- Create: `backend/src/main/java/com/doan/core/business/scheduler/RoommatePostScheduler.java`
- Modify: `backend/src/main/java/com/doan/core/CoreApplication.java` (thêm `@EnableScheduling`)
- Modify: `backend/src/main/java/com/doan/core/business/dto/tenant/RoommatePostResponse.java` (thêm `expiresAt`)

**Interfaces:**
- Produces:
  - `GET /api/v1/tenant/posts/{postId}/messages` -> `ResponseData<List<ChatMessageResponse>>`
  - `POST /api/v1/tenant/posts/{postId}/renew` -> `ResponseData<Void>`
  - `@MessageMapping("/roommate-group.send.{postId}")`
  - `@Scheduled(cron = "0 0 1 * * ?")` auto-close expired posts

- [ ] **Step 1: Tạo `RoommateChatWebSocketController.java` nhận message từ socket và broadcast**
- [ ] **Step 2: Thêm endpoint `GET /messages` và `POST /renew` vào `TenantRoommateController.java`**
- [ ] **Step 3: Bổ sung trường `expiresAt` vào `RoommatePostResponse.java` và map trong service**
- [ ] **Step 4: Tạo `RoommatePostScheduler.java` và bật `@EnableScheduling` trong `CoreApplication.java`**
- [ ] **Step 5: Kiểm tra biên dịch backend `mvn test-compile`**
- [ ] **Step 6: Commit**
  ```bash
  git add backend/src/main/java/com/doan/core/
  git commit -m "feat(chat): add chat REST & WS controllers and post expiration scheduler"
  ```

---

### Task 4: Frontend - Cài Đặt Thư Viện `@stomp/stompjs` & Service/Hooks

**Files:**
- Modify: `frontend/package.json`
- Modify: `frontend/src/shared/types/tenant.ts` (thêm `ChatMessage`, `expiresAt`)
- Modify: `frontend/src/shared/services/tenantService.ts` (thêm `getGroupMessages`, `sendGroupMessageRest`, `renewPost`)
- Create: `frontend/src/shared/hooks/tenant/useRoommateChat.ts`
- Modify: `frontend/src/shared/hooks/index.ts`

**Interfaces:**
- Produces:
  - `ChatMessage` type
  - `useRoommateChat(postId)`: `{ messages, sendMessage, isConnected, isLoading }`
  - `useRenewPost()`: mutation gia hạn tin

- [ ] **Step 1: Cài đặt `@stomp/stompjs` qua npm**
- [ ] **Step 2: Bổ sung kiểu dữ liệu `ChatMessage` và trường `expiresAt` trong `tenant.ts`**
- [ ] **Step 3: Thêm các hàm API `getGroupMessages`, `renewPost` vào `tenantService.ts`**
- [ ] **Step 4: Viết hook `useRoommateChat.ts` quản lý vòng đời Stomp Client và state tin nhắn**
- [ ] **Step 5: Export hook trong `frontend/src/shared/hooks/index.ts`**
- [ ] **Step 6: Kiểm tra biên dịch frontend `npm run build`**
- [ ] **Step 7: Commit**
  ```bash
  git add frontend/
  git commit -m "feat(chat): install stompjs, add chat types, service and useRoommateChat hook"
  ```

---

### Task 5: Frontend - Giao Diện Chat Drawer & Badge Đếm Ngược Hết Hạn

**Files:**
- Create: `frontend/src/features/tenant/components/RoommateGroupChatDrawer.tsx`
- Create: `frontend/src/features/tenant/components/PostExpiryBadge.tsx`
- Modify: `frontend/src/shared/components/index.ts` (hoặc export tương ứng)

**Interfaces:**
- Produces:
  - `<RoommateGroupChatDrawer open={boolean} onClose={() => void} postId={string} postTitle={string} currentUserId={string} />`
  - `<PostExpiryBadge expiresAt={string} onRenew={() => void} isAuthor={boolean} />`

- [ ] **Step 1: Xây dựng component `PostExpiryBadge.tsx` hiển thị số ngày còn lại và nút Popconfirm gia hạn**
- [ ] **Step 2: Xây dựng component `RoommateGroupChatDrawer.tsx` với bong bóng chat, avatar, thời gian, auto scroll và input gửi tin**
- [ ] **Step 3: Kiểm tra biên dịch frontend `npm run build`**
- [ ] **Step 4: Commit**
  ```bash
  git add frontend/src/features/tenant/components/
  git commit -m "feat(chat): create RoommateGroupChatDrawer and PostExpiryBadge components"
  ```

---

### Task 6: Frontend - Tích Hợp Vào Chi Tiết Bài Đăng & Quản Lý Tin Của Tôi

**Files:**
- Modify: `frontend/src/features/tenant/pages/post-detail/RoommatePostDetailPage.tsx`
- Modify: `frontend/src/features/tenant/pages/my-posts/MyRoommatePostsPage.tsx`
- Modify: `frontend/src/features/tenant/pages/search/components/PostTable.tsx` / `PostGrid.tsx` (nếu cần hiển thị badge thời hạn)

**Interfaces:**
- Tích hợp nút "Trò chuyện nhóm" mở Drawer trên Chi tiết bài đăng (`RoommatePostDetailPage`) và Quản lý tin (`MyRoommatePostsPage`).
- Tích hợp `PostExpiryBadge` và tính năng Gia hạn tin.

- [ ] **Step 1: Thêm nút mở Chat Drawer và badge thời hạn vào `RoommatePostDetailPage.tsx`**
- [ ] **Step 2: Thêm nút mở Chat Drawer và nút Gia hạn tin vào `MyRoommatePostsPage.tsx`**
- [ ] **Step 3: Kiểm tra biên dịch frontend `npm run build`**
- [ ] **Step 4: Commit**
  ```bash
  git add frontend/src/features/tenant/
  git commit -m "feat(chat): integrate chat drawer and post expiry renewal into post detail and management pages"
  ```

---

### Task 7: Kiểm Thử Toàn Diện & Đóng Gói Hoàn Thiện

**Files:**
- Backend testing & Frontend testing

- [ ] **Step 1: Chạy `mvn test-compile` trên Backend (phải đạt BUILD SUCCESS)**
- [ ] **Step 2: Chạy `npm run build` trên Frontend (phải đạt 0 lỗi TypeScript)**
- [ ] **Step 3: Chạy syntax check Python AI Service**
- [ ] **Step 4: Báo cáo kết quả và hướng dẫn trải nghiệm cho người dùng**
