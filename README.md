# ROOMI — Hệ Thống Quản Lý Nhà Trọ & Hỗ Trợ Tìm Người Ở Ghép

Ứng dụng web phục vụ Đồ án Tốt nghiệp gồm **Backend Spring Boot** và **Frontend React + TypeScript (Vite)**.

---

## Tính năng chính theo vai trò

- **Công khai & Dùng chung**:
  - Tìm kiếm phòng trọ theo địa chính 2 cấp (34 tỉnh/thành, 3.321 phường/xã), mức giá, diện tích, tiện nghi và bản đồ Leaflet.
  - Xem chi tiết phòng, hồ sơ chủ trọ/thành viên, xác thực tài khoản (JWT + Refresh Token, quên mật khẩu qua OTP email).
  - Nhắn tin realtime qua WebSocket (STOMP), nhận thông báo hệ thống và gửi báo cáo vi phạm.
- **Chủ trọ (`ROLE_LANDLORD`)**:
  - Gửi hồ sơ xác minh chủ trọ.
  - Quản lý tòa nhà, phòng trọ, hình ảnh phòng (kiểm trùng ảnh), dịch vụ tiện ích.
  - Quản lý khách thuê, hợp đồng (tạo mới, chỉnh sửa theo phiên bản, thanh lý), hóa đơn (chỉ số công tơ, thanh toán, hoàn tiền), xử lý khiếu nại và dashboard thống kê.
- **Người thuê (`ROLE_TENANT`)**:
  - Tìm người ở ghép, tạo/quản lý bài đăng ở ghép và duyệt đơn xin ở ghép.
  - Theo dõi hợp đồng thuê, lời mời liên kết hợp đồng, hóa đơn, gửi khiếu nại và theo dõi báo cáo vi phạm.
- **Quản trị viên (`ROLE_ADMIN`)**:
  - Dashboard thống kê hệ thống, quản lý người dùng (khóa/mở khóa), kiểm duyệt tin đăng phòng, duyệt xác minh chủ trọ và xử lý báo cáo vi phạm.

---

## Công nghệ sử dụng

### 1. Backend (`backend/`)
- **Framework & Ngôn ngữ**: Spring Boot `3.4.3`, Java `21`
- **Bảo mật**: Spring Security + JWT (`jjwt` `0.12.6`) với Access Token & Refresh Token
- **Cơ sở dữ liệu & Migration**: PostgreSQL (`org.postgresql:postgresql`), Spring Data JPA (`spring.jpa.hibernate.ddl-auto=validate`), Flyway (`spring.flyway.enabled=true` với `db/migration/V1__init_schema.sql` và `V2__seed_data.sql`)
- **Realtime & Email**: Spring WebSocket (STOMP tại `/ws`, broker `/topic`, app prefix `/app`), Spring Mail (SMTP)
- **Tài liệu API**: Springdoc OpenAPI `2.8.5` (Swagger UI)
- **Quy ước phản hồi API**: Trả payload trực tiếp qua `ResponseEntity<T>` / `ResponseEntity<Void>`, phân trang bằng `PageResponse<T>`, lỗi chuẩn hóa qua `ErrorResponse` + `GlobalExceptionHandler`

### 2. Frontend (`frontend/`)
- **Framework**: React `19`, TypeScript `~5.7.3`, Vite `6.0.11` (`@vitejs/plugin-react-swc`)
- **UI & Styling**: Tailwind CSS v4 (`@tailwindcss/vite`), Ant Design `6.6.4`, Lucide React
- **State, Routing & Data**: Zustand `5.0.3` (`useAuthStore`), React Router DOM `7.1.3`, TanStack React Query `5.103.1`
- **HTTP & WebSocket**: Axios `1.7.9` (tự động gắn Bearer Token và refresh khi `401`), `@stomp/stompjs` `7.5.0`
- **Bản đồ & Soạn thảo**: Leaflet `1.9.4` (kèm Vite tile proxy cache ở `frontend/.cache/tiles`), `react-quill-new`

---

## Cấu trúc thư mục dự án

```text
E:\DoAnTotNgiep\
├── backend/                                   # Mã nguồn Backend (Spring Boot 3.4.3 / Java 21)
│   ├── pom.xml
│   └── src/
│       ├── main/
│       │   ├── java/com/doan/core/
│       │   │   ├── CoreApplication.java
│       │   │   ├── common/                    # config, constant, data (PageResponse), exception, security, task, util
│       │   │   └── business/                  # controller/{admin,landlord,tenant}, dto, entity, enums, repository, scheduler, service/impl
│       │   └── resources/
│       │       ├── application.properties     # Cấu hình port 8080, PostgreSQL, Flyway, JWT, Mail, Swagger, uploads
│       │       ├── db/migration/
│       │       │   ├── V1__init_schema.sql    # Flyway migration khởi tạo 26 bảng & chỉ mục
│       │       │   └── V2__seed_data.sql      # Flyway migration nạp dữ liệu mẫu & đồng bộ sequence
│       │       ├── schema.sql                 # DDL tham khảo cho PostgreSQL 14+
│       │       ├── seed_data.sql              # Script seed mẫu tham khảo (~1.400+ bản ghi)
│       │       └── data/                      # vietnam_provinces.json, vietnam_wards.json
│       └── test/                              # Unit test & API integration test
│
└── frontend/                                  # Mã nguồn Frontend (React 19 + TypeScript + Vite 6)
    ├── package.json
    ├── vite.config.ts                         # Port 5173, proxy /api, /uploads, /ws -> 8080 & cache map tiles
    ├── scripts/                               # tile-server.mjs, download-tiles.mjs
    └── src/
        ├── configs/
        ├── features/                          # admin, auth, chat, home, landlord, landlords, room, showcase, tenant, user
        ├── routes/                            # AppRoutes.tsx, ProtectedRoute.tsx
        ├── shared/                            # components, constants, hooks, layouts, providers, services, types, utils
        ├── stores/                            # useAuthStore.ts
        └── styles/
```

---

## Hướng dẫn cài đặt & chạy

### Yêu cầu môi trường
- **JDK 21** và **Maven**
- **PostgreSQL 14+**
- **Node.js** (khuyến nghị bản LTS) và **npm**

### Bước 1: Thiết lập cơ sở dữ liệu PostgreSQL
Cấu hình mặc định trong `backend/src/main/resources/application.properties` (có thể ghi đè qua biến môi trường `DATASOURCE_URL`, `DATASOURCE_USERNAME`, `DATASOURCE_PASSWORD`):
- URL: `jdbc:postgresql://localhost:5432/rental_room_management`
- Username / Password: `chien` / `140704` *(chỉnh lại trong `application.properties` hoặc biến môi trường nếu PostgreSQL máy bạn dùng thông tin khác)*

Chỉ cần tạo database rỗng `rental_room_management` trên PostgreSQL; khi khởi động Backend, **Flyway** sẽ tự động chạy:
1. `V1__init_schema.sql`: tạo đủ 26 bảng và hệ thống chỉ mục.
2. `V2__seed_data.sql`: nạp dữ liệu mẫu và đồng bộ toàn bộ sequence.

### Bước 2: Khởi động Backend (Spring Boot)
```powershell
cd backend
mvn spring-boot:run
```
- Backend chạy tại: `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- Thư mục lưu file tải lên: `backend/uploads` (và `backend/uploads/secure`)
- Kiểm tra biên dịch / test:
  - Biên dịch cả test: `mvn test-compile`
  - Chạy unit test độc lập: `mvn -Dtest=ReportServiceTest test`
  - Lưu ý: `mvn test` khởi động Spring context kết nối PostgreSQL thật và một số test phụ thuộc dữ liệu trong `seed_data.sql`.

### Bước 3: Khởi động Frontend (React + Vite)
```powershell
cd frontend
npm install
npm run dev
```

- Giao diện truy cập tại: `http://localhost:5173`
- Vite dev server tự động proxy `/api`, `/uploads` và WebSocket `/ws` về `http://localhost:8080`.
- Kiểm tra TypeScript và đóng gói production:
  ```powershell
  cd frontend
  npm run build
  ```

---

## Tài khoản mẫu (`seed_data.sql`)

Sau khi import `backend/src/main/resources/seed_data.sql`, tất cả tài khoản mẫu dùng mật khẩu mặc định là **`123456`** (màn hình Đăng nhập có sẵn nút điền nhanh 3 tài khoản chính):

| Tên đăng nhập | Mật khẩu | Họ và tên | Vai trò | Ghi chú |
| :--- | :--- | :--- | :--- | :--- |
| **`admin`** | `123456` | Quản Trị Viên Hệ Thống | `ROLE_ADMIN` | Quản trị hệ thống |
| **`landlord`** | `123456` | Nguyễn Văn Thành | `ROLE_LANDLORD` | Chủ trọ đã xác minh (`VERIFIED`) |
| **`tenant`** | `123456` | Trần Quang Chiến | `ROLE_TENANT` | Người thuê phòng |
| `tenant2`, `tenant3` | `123456` | Lê Thị Mai, Hoàng Đức Anh | `ROLE_TENANT` | Tài khoản người thuê bổ sung |
| `landlord_pending`, `landlord_rejected`, `landlord_locked` | `123456` | — | `ROLE_LANDLORD` | Các trạng thái chờ duyệt / từ chối / bị khóa |
