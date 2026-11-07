# Refactor Module Đăng Tin Tìm Bạn Ở Ghép Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Cấu trúc lại toàn bộ module Tìm bạn ở ghép (Roommate Post): thống nhất 1 luồng tạo bài duy nhất, cho phép liên kết phòng trọ (phòng đang thuê từ hợp đồng hoặc phòng public trên sàn) và lưu/hiển thị snapshot JSON dịch vụ & giá 100% nguyên bản, hoặc vẽ duy nhất 1 vòng tròn bán kính trên bản đồ số khi không chọn phòng.

**Architecture:** 
- Database & Backend: Thêm cột `service_details TEXT` vào bảng `roommate_posts` để lưu trữ snapshot JSON danh sách dịch vụ và giá; hợp nhất endpoint `POST /api/v1/tenant/posts`. Service tự động trích xuất dịch vụ từ Hợp đồng hiện tại (nếu là phòng đang thuê) hoặc từ Phòng trọ (nếu là phòng trên sàn) đảm bảo dữ liệu nguyên bản 100%.
- Frontend: Cấu trúc lại `CreatePostModal` thành một form hợp nhất trực quan: Chọn phòng đang thuê (load từ `/my-room`) / Chọn phòng trên hệ thống / Không chọn phòng (vẽ duy nhất 1 vòng tròn bán kính trên Leaflet Map). Cập nhật `RoommatePostDetailPage` để hiển thị bảng giá dịch vụ và bản đồ vòng tròn bán kính tìm kiếm.

**Tech Stack:** Spring Boot 3, Java 21 LTS, PostgreSQL/H2, React 19, TypeScript, Tailwind CSS v4, Ant Design, Leaflet 1.9.

**Spec:** Phân tích kiến trúc và yêu cầu từ người dùng ngày 05/11/2026.

## Global Constraints
- Tuân thủ Quy tắc 0 trong AGENTS.md: Không code thừa, không adapter chắp vá, tuân thủ OOP.
- Quy tắc 2: Dịch vụ hiển thị đúng `billingMethod` (`METER_INDEX`, `FIXED_PER_ROOM`, `FIXED_PER_PERSON`, `FIXED_PER_UNIT`).
- Quy tắc 3: Sử dụng Semantic Design Tokens (`bg-stay-bg`, `bg-stay-card-bg`, `text-stay-text`, `border-stay-border`...).
- Giữ nguyên 100% dữ liệu dịch vụ lấy từ phòng/hợp đồng, không cho người dùng sửa đổi làm sai lệch đơn giá.

## Review Focus
1. Khi tenant chọn phòng đang thuê: nếu không có hợp đồng ACTIVE hoặc chưa liên kết phòng thì xử lý thông báo thế nào? -> Hiển thị trạng thái chưa thuê phòng kèm gợi ý chọn phòng trên sàn hoặc tìm quanh khu vực.
2. Dữ liệu `service_details` lưu trữ dạng JSON chuỗi: cần deserialize an toàn sang `List<PostServiceDto>` tránh NPE.
3. Bản đồ vẽ 1 vòng tròn bán kính: người dùng click vị trí mới thì xóa vòng tròn cũ, chỉ giữ lại DUY NHẤT 1 marker và 1 circle trên bản đồ.
4. Tương thích ngược: Giữ các route cũ `/posts/existing-room` và `/posts/virtual-room` ủy quyền về hàm xử lý chung.
5. Kiểm tra build và biên dịch bắt buộc: `mvn test-compile` (0 lỗi) và `npm run build` (0 lỗi).

---

### Task 1: Cập nhật CSDL & DDL Migration
**Files:**
- Modify: `backend/src/main/resources/db/migration/V1__init_database_schema.sql`
- Modify: `backend/src/main/resources/db/migration/V2__seed_initial_data.sql`
- Modify: `backend/untitled Create.ddl`
- Modify: `chart/CreateDbScript.ddl`
- Modify: `backend/src/main/resources/db/schema.ddl`

**Interfaces:**
- Produces: Cột `service_details TEXT` trong bảng `roommate_posts`.

- [ ] **Step 1: Bổ sung cột `service_details TEXT` vào bảng `roommate_posts` trong `V1__init_database_schema.sql`**
- [ ] **Step 2: Cập nhật seed data mẫu bài đăng trong `V2__seed_initial_data.sql`**
- [ ] **Step 3: Cập nhật đồng bộ các file DDL (`untitled Create.ddl`, `CreateDbScript.ddl`, `schema.ddl`)**

---

### Task 2: Backend - DTOs & Entity `RoommatePost`
**Files:**
- Modify: `backend/src/main/java/com/doan/core/business/entity/RoommatePost.java`
- Create: `backend/src/main/java/com/doan/core/business/dto/tenant/PostServiceDto.java`
- Modify: `backend/src/main/java/com/doan/core/business/dto/tenant/RoommatePostRequest.java`
- Modify: `backend/src/main/java/com/doan/core/business/dto/tenant/RoommatePostResponse.java`

**Interfaces:**
- Produces: `PostServiceDto(name, unitPrice, unit, billingMethod)`
- Produces: `RoommatePost.serviceDetails` (String)
- Produces: `RoommatePostResponse.services` (List<PostServiceDto>)

- [ ] **Step 1: Tạo DTO `PostServiceDto`**
- [ ] **Step 2: Thêm trường `serviceDetails` vào Entity `RoommatePost`**
- [ ] **Step 3: Cập nhật `RoommatePostRequest` (roomId nullable, areaName, district, latitude, longitude, radiusKm...)**
- [ ] **Step 4: Cập nhật `RoommatePostResponse` thêm `services: List<PostServiceDto>`**

---

### Task 3: Backend - Service & Controller Hợp nhất tạo bài đăng
**Files:**
- Modify: `backend/src/main/java/com/doan/core/business/service/TenantRoommateService.java`
- Modify: `backend/src/main/java/com/doan/core/business/service/impl/TenantRoommateServiceImpl.java`
- Modify: `backend/src/main/java/com/doan/core/business/controller/tenant/TenantRoommateController.java`
- Modify: `backend/src/test/java/com/doan/core/CoreApplicationTests.java`

**Interfaces:**
- Consumes: `RoomRepository`, `ContractRepository`, `ContractTenantRepository`, `ObjectMapper`
- Produces: `TenantRoommateService.createPost(RoommatePostRequest request)`
- Produces: REST Endpoint `POST /api/v1/tenant/posts`

- [ ] **Step 1: Viết test hoặc cập nhật test compile cho `createPost`**
- [ ] **Step 2: Cập nhật `TenantRoommateService` khai báo `RoommatePostResponse createPost(RoommatePostRequest request)`**
- [ ] **Step 3: Triển khai logic trong `TenantRoommateServiceImpl.createPost`**:
  - Nếu `roomId != null`: lấy dịch vụ từ Hợp đồng đang thuê (nếu có) hoặc từ Dịch vụ phòng; serialize JSON vào `serviceDetails`; postType = `HAS_ROOM`.
  - Nếu `roomId == null`: `serviceDetails = null`; postType = `SEARCHING_ROOM`.
- [ ] **Step 4: Cập nhật `mapToPostResponse` giải mã `serviceDetails` JSON thành `List<PostServiceDto>`**
- [ ] **Step 5: Thêm endpoint `POST /api/v1/tenant/posts` vào `TenantRoommateController` và route các endpoint cũ về `createPost`**
- [ ] **Step 6: Chạy `mvn test-compile` kiểm tra thành công 0 lỗi**

---

### Task 4: Frontend - Types, Services & Hooks
**Files:**
- Modify: `frontend/src/shared/types/tenant.ts`
- Modify: `frontend/src/shared/services/tenantService.ts`
- Modify: `frontend/src/shared/hooks/tenant/useRoommatePosts.ts`
- Modify: `frontend/src/shared/hooks/index.ts`

**Interfaces:**
- Produces: `interface PostServiceItem { name: string; unitPrice: number; unit: string; billingMethod: string; }`
- Produces: `tenantService.createPost(data: RoommatePostPayload)`
- Produces: hook `useCreatePost()`

- [ ] **Step 1: Khai báo `PostServiceItem` và bổ sung `services` trong `RoommatePost`, `RoommatePostPayload`**
- [ ] **Step 2: Thêm hàm `createPost` trong `tenantService.ts`**
- [ ] **Step 3: Tạo hook `useCreatePost` trong `useRoommatePosts.ts`**

---

### Task 5: Frontend - Refactor `CreatePostModal`
**Files:**
- Modify: `frontend/src/features/tenant/pages/my-posts/components/CreatePostModal.tsx`
- Create: `frontend/src/features/tenant/pages/my-posts/components/RoomSelectModal.tsx` (Modal chọn phòng trọ public trên sàn)
- Create: `frontend/src/features/tenant/pages/my-posts/components/SearchAreaMapPicker.tsx` (Component bản đồ vẽ duy nhất 1 vòng tròn bán kính)

**Interfaces:**
- Consumes: `useMyRoom()`, `publicRoomService.searchRooms()`, `useCreatePost()`
- Produces: `CreatePostModal` đơn giản hóa, 3 lựa chọn nguồn phòng (Phòng đang ở / Phòng trên sàn / Vẽ 1 vòng tròn bản đồ)

- [ ] **Step 1: Tạo `SearchAreaMapPicker.tsx` sử dụng Leaflet vẽ DUY NHẤT 1 VÒNG TRÒN (Marker + Circle + Slider bán kính km)**
- [ ] **Step 2: Tạo `RoomSelectModal.tsx` cho phép tìm kiếm và chọn nhanh 1 phòng trọ public**
- [ ] **Step 3: Tái cấu trúc toàn diện `CreatePostModal.tsx`**:
  - Bỏ Segmented `HAS_ROOM` / `SEARCHING_ROOM`.
  - Thêm cụm 3 nút chọn nguồn phòng: "Phòng tôi đang thuê" / "Chọn phòng trên sàn" / "Tìm quanh khu vực (Bản đồ)".
  - Hiển thị danh sách badge dịch vụ & giá nguyên bản khi chọn phòng.
  - Hiển thị bản đồ 1 vòng tròn khi không chọn phòng.
  - Gửi dữ liệu qua `createPost`.

---

### Task 6: Frontend - Cập nhật `RoommatePostDetailPage` & Trang Tìm kiếm
**Files:**
- Modify: `frontend/src/features/tenant/pages/post-detail/RoommatePostDetailPage.tsx`
- Modify: `frontend/src/features/tenant/pages/post-detail/components/PostHero.tsx`
- Create: `frontend/src/features/tenant/pages/post-detail/components/PostServicesTable.tsx`
- Create: `frontend/src/features/tenant/pages/post-detail/components/PostAreaCircleMap.tsx`

**Interfaces:**
- Produces: Hiển thị bảng dịch vụ & đơn giá của bài đăng
- Produces: Hiển thị bản đồ 1 vòng tròn bán kính tìm kiếm khi không có phòng cụ thể

- [ ] **Step 1: Tạo `PostServicesTable.tsx` hiển thị danh sách tiện ích kèm đơn giá rõ ràng**
- [ ] **Step 2: Tạo `PostAreaCircleMap.tsx` hiển thị bản đồ với 1 vòng tròn bán kính tìm kiếm**
- [ ] **Step 3: Tích hợp vào `RoommatePostDetailPage.tsx`**
- [ ] **Step 4: Cập nhật `PostHero.tsx` hiển thị tag trạng thái phù hợp**

---

### Task 7: Xác minh toàn diện & Nghiệm thu
**Commands:**
- `cd backend && mvn test-compile`
- `cd frontend && npm run build`
- `cd AI_Service && python -c "import stayconnect_ai_engine; print('Engine syntax OK')"`

- [ ] **Step 1: Chạy `mvn test-compile` (đạt BUILD SUCCESS)**
- [ ] **Step 2: Chạy `npm run build` (đạt 0 lỗi TypeScript)**
- [ ] **Step 3: Chạy kiểm tra Python AI Engine**
- [ ] **Step 4: Báo cáo kết quả hoàn thành chi tiết cho người dùng**
