# AGENTS.md — Roomi

> Đồ án tốt nghiệp: quản lý nhà trọ + ghép người ở ghép. Backend Spring Boot monolith, frontend React SPA, AI Python. Code và tài liệu chủ yếu bằng tiếng Việt; message lỗi/UI giữ tiếng Việt.

## Bố cục & entrypoint

- `backend/` — Spring Boot 3.4.3 / Java 21, entry `com.doan.core.CoreApplication`.
  - `common/`: JWT security, exception, `PageResponse`, utils.
  - `business/`: `controller/{admin,landlord,tenant}`, `dto`, `entity`, `enums`, `repository` (+`impl`), `service` (+`impl`,`helper`), `scheduler`.
  - Chat realtime dùng STOMP qua `/ws` (`WebSocketConfig`).
- `frontend/` — React 19 + TypeScript + Vite 6. `features/<vai trò>/{pages,components}`, `shared/{services,hooks,types,components}`, `stores`, `routes`. Alias `@/` → `src/`.
- `AI_Service/` — **hai phần khác nhau**:
  - `app.py`: FastAPI KYC (CCCD/DeepFace) chạy cổng 8001; backend gọi qua `KycAiServiceClient` (`app.ai-service.url`).
  - `stayconnect_ai_engine.py`: engine matching 15 chiều standalone + `test_engine.py`/benchmark; **không được Spring Boot gọi**.
- `AI-Room-Image/`, `chart/`, `Doc/`, `docs/` — training thử nghiệm / diagram / tài liệu, không phải runtime.
- `docs/superpowers/{specs,plans}` lưu thiết kế và kế hoạch theo task; `.agents/*/SKILL.md` là playbook chi tiết.

`.gitignore` đang bỏ qua `AGENTS.md`, `AI_Service/`, `AI-Room-Image/`; đừng giả định các file này được Git theo dõi. Đang có thay đổi chưa commit của người dùng (Doc/, tenant...) — không revert.

## Chạy & kiểm tra

### Backend
- `application.yml` trỏ PostgreSQL local `jdbc:postgresql://localhost:5432/rental_room_management`, user `chien` / `140704`. README ghi H2 là **sai**.
- Flyway đang tắt; `spring.jpa.hibernate.ddl-auto=update`. `schema.sql` chỉ là DDL tham khảo, seed trong `backend/src/main/resources/db/` **không tự chạy** — import thủ công trước khi dùng app.
- Chạy: `mvn spring-boot:run` → `http://localhost:8080`; Swagger `/swagger-ui.html`; file upload dưới `./uploads`.
- Verify bắt buộc: `mvn test-compile`.
- Test: `mvn -Dtest=ReportServiceTest test` cho unit test mock. `mvn test` khởi động context với DB thật; `CoreApplicationTests` phụ thuộc dữ liệu seed (user id 3...).
- API trả payload trực tiếp: `ResponseEntity<T>`, `ResponseEntity<Void>` (204), danh sách `PageResponse<T>`. **Không** bọc `ResponseData<T>` (README lỗi thời). Lỗi qua `ErrorResponse` + `GlobalExceptionHandler`.
- Service lấy danh tính bằng `SecurityUtils.getCurrentUserId()`; không truyền `userId`/`UserPrincipal` từ Controller.

### Frontend
- `npm install`; `npm run dev` → `http://localhost:5173` (README ghi 3000 là sai). Vite proxy `/api`, `/uploads`, `/ws` → 8080; `VITE_API_URL` mặc định rỗng.
- `npm run build` = `tsc -b` + Vite; đây là cổng typecheck/build duy nhất. Không có script lint/test — đừng bịa lệnh.
- `shared/services/api.ts` tự gắn Bearer và refresh khi 401. Mỗi resource một service; mỗi query/mutation một hook riêng, không gộp.
- Bản đồ: tile proxy cache ở `frontend/.cache/tiles`, tải từ nuoclen.com.

### AI service
- `cd AI_Service; pip install -r requirements.txt; py -m uvicorn app:app --port 8001 --reload` (hoặc `run.bat`). Deps nặng: opencv-contrib, deepface, zxing-cpp.
- Engine: `python -m pytest test_engine.py` hoặc `python -c "import stayconnect_ai_engine"`.
- Sửa endpoint KYC phải đồng bộ `KycAiServiceClient` (`/api/ai/kyc/scan-qr`, `/api/ai/kyc/verify`).

## Hợp đồng dữ liệu & quy ước

- **Enum**: nguồn chuẩn là `business/enums`, mirror sang `frontend/src/shared/types`. Không viết alias/normalize (`if (s === 'RENTED') s = 'OCCUPIED'`, `normalizeX`). Giá trị hiện tại:
  - `RoomStatus`: AVAILABLE, OCCUPIED, UNDER_MAINTENANCE, STOPPED
  - `InvoiceStatus`: DRAFT, UNPAID, PARTIALLY_PAID, PAID, OVERDUE, PENDING_REFUND, REFUND, CANCELLED
  - `ContractStatus`: ACTIVE, SUPERSEDED, TERMINATED
  - `ComplaintStatus`: PENDING, PROCESSING, RESOLVED, REJECTED
  - `RoommatePostStatus`: OPEN, COMPLETED, CLOSED; `RoommatePostType`: HAS_ROOM, SEARCHING_ROOM
  - `GenderPreference`: ANY, MALE_ONLY, FEMALE_ONLY; `UserStatus`: ACTIVE, LOCKED, INACTIVE
- **Phân trang server-side**: Repository `Page<T>` + `Sort`, controller `PageResponse.from(...)`; `JOIN FETCH` phải có `countQuery` + `COUNT(DISTINCT ...)`. Cấm lọc/sort bằng Java Stream sau khi query. FE dùng `PageResponse<T>`/`PagingParams`, cấm `any`.
- **DTO lồng object**: trả `invoice.room.name`, `contract.representativeTenant.phone`; cấm bẻ phẳng `roomId`, `roomName`, `buildingName`, `tenantName`...
- **Amenities**: API/DTO chỉ `List<String> amenities`; `amenities_mask` chỉ là cột DB nội bộ, encode/decode qua `RoomAmenityConstants`.
- **Tính phí**: rẽ nhánh theo `BillingMethod` (`METER_INDEX`, `FIXED_PER_ROOM`, `FIXED_PER_PERSON`, `FIXED_PER_UNIT`). Cấm suy luận từ tên dịch vụ (`contains("điện")`) hoặc hardcode trường điện/nước; chỉ số và quyết toán là mảng động (`meterReadings`, `settlements`, `items`).
- **Tạo hợp đồng**: chỉ thêm dịch vụ có trong `request.getServices()`; cấm fallback `room.getServices()`.
- **Zero-patchwork**: xóa/sửa field phải quét đủ Entity → Repository → DTO → Service → Controller → FE types/services/UI; không giữ fallback/alias cho định dạng cũ. Không dùng `any`.
- **Theme**: chỉ dùng token semantic: `bg-stay-bg`, `bg-stay-card-bg`, `bg-stay-bg-app`, `text-stay-text`, `text-stay-text-secondary`, `text-stay-text-muted`, `border-stay-border`, `border-stay-border-subtle`, `bg-stay-primary`, `bg-stay-primary-subtle`, `text-stay-primary`, `bg-stay-secondary`, `bg-stay-match`. Cấm `bg-white`, `text-slate-800`, `bg-blue-600`... Bảng đầy đủ: `.agents/rules/frontend-theme-rules.md`.

## Quy trình

- Tính năng mới: tách `*-SPEC`/`*-DB`/`*-BE`/`*-FE`/`*-TEST`, tham khảo spec/plan trong `docs/superpowers/`, rồi triển khai. Ghi task hoàn thành vào `docs/tasks/TASK_LEDGER.md`.
- Người dùng đã cho phép chạy lệnh/build/sửa file không cần xác nhận từng bước; chỉ dừng trước thao tác phá hủy hoặc thay đổi lịch sử Git.
- Trước khi báo xong: `mvn test-compile` (backend), `npm run build` (frontend), `python -c "import stayconnect_ai_engine"` (AI). Nếu đổi KYC, chạy service và kiểm tra `/health`.
- Khi README/AGENTS mâu thuẫn với code/config: tin code/config, sửa tài liệu, không thêm code tương thích.
