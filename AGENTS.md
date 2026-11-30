# 🤖 AGENT GUIDELINES & PROJECT CONTEXT: ROOMI
> **Dự án**: Hệ Thống Quản Lý Nhà Trọ & Hỗ Trợ Ghép Người Ở Chung Thông Minh (Roomi)  
> **Phạm vi**: Đồ Án Tốt Nghiệp Đại Học / Cao Đẳng  
> **Mục tiêu tài liệu**: Cung cấp toàn bộ ngữ cảnh hệ thống, kiến trúc micro-service/AI engine, quy chuẩn code và các nguyên tắc cốt lõi để AI Coding Agents hỗ trợ phát triển chính xác, đồng bộ và tuân thủ tuyệt đối các chuẩn mực kỹ thuật của dự án Roomi.

---

## 📌 1. TỔNG QUAN DỰ ÁN & BÀI TOÁN NGHIỆP VỤ

**Roomi** giải quyết 2 bài toán lớn trong cùng một nền tảng thống nhất:
1. **Quản lý vận hành nhà trọ toàn diện (Dành cho Chủ trọ - Landlord)**: Quản lý tòa nhà, phòng trọ, tiện ích dịch vụ, khách thuê, hợp đồng thuê phòng, chốt chỉ số điện/nước hàng tháng theo hình thức tính phí động, tạo hóa đơn tự động kèm mã VietQR, thanh lý hợp đồng và tiếp nhận xử lý khiếu nại báo hỏng thiết bị.
2. **Tìm kiếm & Ghép phòng trọ thông minh bằng AI Vector (Dành cho Người thuê - Tenant)**: Tìm kiếm phòng theo bản đồ/khu vực/giá, đăng bài tìm bạn ở ghép (có phòng sẵn hoặc chưa có phòng), nộp đơn ứng tuyển ghép phòng, và đối chiếu mức độ hòa hợp giữa các cá nhân thông qua **Thuật toán Khảo sát Lối sống 15 chiều (15-Dimensional Lifestyle Vector) kết hợp 3 tiêu chí lọc cứng (Dealbreakers)** được xử lý bởi AI Service (`stayconnect_ai_engine.py`).

### Các Đối Tượng Người Dùng (Actors)
- **`Guest` (Khách vãng lai)**: Tìm kiếm bài đăng, xem thông tin phòng/bán kính bản đồ, đăng ký tài khoản.
- **`User` (Người dùng cơ bản)**: Đăng nhập, đăng xuất, đổi mật khẩu, quản lý hồ sơ cá nhân và khảo sát sinh hoạt gốc 15 chiều.
- **`Tenant` (Người thuê trọ - Kế thừa User)**: Tìm kiếm ở ghép, đăng tin tìm bạn ghép phòng, ứng tuyển vào phòng, liên kết phòng với chủ trọ, xem hợp đồng/hóa đơn, quét VietQR thanh toán, gửi khiếu nại báo hỏng.
- **`Landlord` (Chủ trọ - Kế thừa User)**: Quản lý tòa nhà, phòng, dịch vụ, hợp đồng, lập hóa đơn, xử lý sự cố, theo dõi doanh thu và công nợ.
- **`Admin` (Quản trị viên hệ thống)**: Quản lý tài khoản toàn sàn, quản lý Master Data, kiểm duyệt vi phạm và xem thống kê tổng thể.

### Bộ Nhận Diện Thương Hiệu (Brand Identity)
- **Tên thương hiệu**: **Roomi**
- **Logo Icon**: `frontend/public/logo-icon.png` (Biểu tượng ngôi nhà bo tròn đa sắc)
- **Logo Ngang (Brand Text)**: `frontend/public/logo-roomi.png` và component `<RoomiLogo />`
- **Màu sắc chủ đạo**:
  - Primary: `#4F46E5` (Indigo)
  - Secondary: `#059669` (Emerald)
  - AI Match Accent: `#8B5CF6` (Purple)

---

## 🛠️ 2. TECH STACK & KIẾN TRÚC HỆ THỐNG

### Backend (Spring Boot 3)
- **Framework**: Spring Boot 3.4.3, Java 21 LTS.
- **Bảo mật & Xác thực**: Spring Security 6 + JJWT (0.12.6).
  - Kiến trúc JWT stateless claims-based: Định danh người dùng (`userId`, `username`, `email`, `role`, `fullName`) được giải mã trực tiếp trong token nạp vào `SecurityContextHolder`, không phụ thuộc session hay Redis.
- **Cơ sở dữ liệu**: H2 Database (In-Memory cho dev/demo) & PostgreSQL (Production).
- **Tài liệu API**: Springdoc OpenAPI 2.8.5 (Swagger UI tại `/swagger-ui.html`).
- **Chuẩn hóa phản hồi API**: Toàn bộ REST endpoint trả về payload dữ liệu trực tiếp (`ResponseEntity<T>` hoặc `ResponseEntity<Void>` kèm HTTP Status Code chuẩn: 200 OK, 201 Created, 204 No Content). Tuyệt đối KHÔNG bọc vỏ bọc `ResponseData<T>` dư thừa.
- **Xử lý Exception tập trung**: `GlobalExceptionHandler` bắt lỗi `BaseException(ErrorCode)` và `@Valid` validation errors, trả về cấu trúc `ErrorResponse` thống nhất mã lỗi (`code`), thông điệp tiếng Việt (`message`), chi tiết lỗi (`errorDesc`, `errors`) và `timestamp`.
- **Định danh người dùng tự động**: Service classes tự trích xuất `userId` (hoặc `landlordId`, `tenantId`, `adminId`) trực tiếp từ `SecurityContextHolder` qua `SecurityUtils.getCurrentUserId()`. Tuyệt đối KHÔNG truyền `UserPrincipal` hoặc `userId` thủ công từ Controller sang Service.

### Frontend (React 19 + TypeScript + Vite)
- **Framework**: React 19 (TypeScript) + Vite 6.
- **CSS & UI Framework**: Tailwind CSS v4 + Ant Design 5/6.
- **Hệ thống Theme Sáng / Tối (Dynamic Theme System)**:
  - Dự án tích hợp `useThemeStore` và `THEME_PRESETS` gồm 6 bảng màu (Figma Classic, Ocean Breeze, Emerald Garden, Sunset Warm, Royal Purple, và **Midnight Dark**).
  - Tích hợp `AntdProvider` chuyển đổi thuật toán `antdTheme.darkAlgorithm` khi bật chế độ tối.
- **State Management & Data Fetching**: Zustand (`useAuthStore`, `useThemeStore`) + TanStack React Query v5.
- **Routing**: React Router DOM v7 (Public Routes & `ProtectedRoute`).
- **Bản đồ**: Leaflet / React-Leaflet + Tile Server tích hợp.

### AI Engine (Python Fast & Two-Sided Compatibility Engine)
- **Engine File**: `AI_Service/stayconnect_ai_engine.py`
- **Thuật toán**: Mô hình Hai Chiều Từng Câu (**Two-Sided Pairwise Acceptance Matching**) + Trung bình điều hòa (**Harmonic Mean**) + Hệ số phủ quyết (**Veto System**) + Lọc cứng tiên quyết (**Zero-Tolerance Dealbreakers**).

---


### C. Giao Diện Khảo Sát Hiện Đại (`LifestyleQuestionnaire.tsx`)
- Không sử dụng bảng table thô sơ.
- Hiển thị thanh tiến độ hoàn thành khảo sát trực quan kèm tỉ lệ phần trăm (`%`).
- Phân nhóm 4 tab danh mục: `Tất cả`, `Sinh hoạt chung`, `Giờ giấc & Giấc ngủ`, `Công việc & Sở thích`.
- Hỗ trợ rõ ràng giữa Radio tile (chọn 1) và Multi-select chip tags kèm bộ đếm số mục đã chọn (`đã chọn N`).
- Được tích hợp đồng bộ tại:
  - Hồ sơ cá nhân (`ProfilePage.tsx` tab Khảo sát)
  - Đăng bài tìm bạn ở ghép (`CreatePostModal.tsx` chế độ Tùy chỉnh khảo sát)
  - Đơn ứng tuyển ở ghép (`ApplyRoommateModal.tsx`)

---

## 🚨 4. QUY TẮC PHÁT TRIỂN BẮT BUỘC DÀNH CHO AGENT

### 0. NGUYÊN TẮC CỐT LÕI TỐI THƯỢNG: TUYỆT ĐỐI CẤM CODE THỪA, CHẮP VÁ, GIỮ RÁC CŨ VÀ VI PHẠM HƯỚNG ĐỐI TƯỢNG (ABSOLUTE DIRECTIVE: ZERO REDUNDANCY, ZERO PATCHWORK, ZERO DEFENSIVE ADAPTERS & STRICT OOP)
> [!CAUTION]
> **HỆ THỐNG ĐANG PHÁT TRIỂN TRONG MÔI TRƯỜNG DEV - TUYỆT ĐỐI KHÔNG DÙNG CODE CHẮP VÁ, CODE PHÒNG NGỪA DƯ THỪA HAY GIỮ LẠI RÁC CŨ!**
>
> 1. **Cấm Tuyệt Đối Trường Thừa, Dữ Liệu Đồng Nghĩa & Lặp Lại**:
>    - Tuyệt đối KHÔNG giữ lại hoặc lưu trữ đồng thời 2 trường mang cùng một ý nghĩa hoặc có thể suy diễn từ nhau (ví dụ: cấm vừa có `isActive` khi đã có enum `status`; cấm vừa có mảng `amenities` vừa phơi bày `amenitiesMask` trên API; cấm giữ lại các trường đã có trong đối tượng cha/quan hệ).
>    - Khi đổi mô hình hoặc tối ưu lại code, **BẮT BUỘC PHẢI DỌN DẸP SẠCH 100% CÁC TRƯỜNG CŨ**, không được phép giữ lại "để phòng ngừa" hay "cho an toàn".
>
> 2. **Cấm Tuyệt Đối Code Chắp Vá, Adapter Tạm Bợ & Fallback Phòng Ngừa**:
>    - Tuyệt đối KHÔNG viết adapter, KHÔNG viết code phòng ngừa kiểu fallback chắp vá:
>      `c.roomName || 'Phòng ' + c.roomId`
>      `r.representativeTenantName || (r as any).tenantName`
>      `if (st === 'RENTED') st = 'OCCUPIED'`
>      `if ("InvoiceStatus".equals(typeName)) if ("PENDING".equals(value)) value = "UNPAID"`
>    - Hệ thống trong môi trường DEV không cần backward compatibility cho các định dạng lỗi thời. Dữ liệu và Interface giữa BE và FE phải là một thể thống nhất, chuẩn chỉnh ngay từ gốc (Single Source of Truth).
>
> 3. **Tuân Thủ Tuyệt Đối Lập Trình Hướng Đối Tượng (Strict OOP Composition)**:
>    - Trong các DTO Response: Khi trả về thực thể liên kết, **BẮT BUỘC PHẢI TRẢ VỀ CẢ OBJECT LỒNG NHAU** (`RoomResponse room`, `ContractResponse contract`, `TenantResponse tenant`).
>    - **CẤM TUYỆT ĐỐI**: Cấm bẻ phẳng thực thể thành một mớ trường nguyên thủy rời rạc và lặp lại (`roomId`, `roomName`, `buildingName`, `tenantId`, `tenantName`, `tenantPhone`...). Frontend và Backend phải truy xuất theo đúng phân cấp đối tượng (`invoice.room.name`, `contract.representativeTenant.phone`, `complaint.room.name`).
>
> 4. **Trách Nhiệm Quét Toàn Diện Khi Sửa Đổi (Zero-Leakage Refactoring)**:
>    - Mỗi khi xóa hoặc sửa một trường/nghiệp vụ, Agent BẮT BUỘC phải grep toàn bộ project (cả Backend lẫn Frontend) để dọn dẹp triệt để từ Entity $\to$ Repository $\to$ DTO $\to$ Service $\to$ Controller $\to$ Frontend Types $\to$ Frontend Services $\to$ UI Components.
>    - Tuyệt đối không để xảy ra tình trạng "sửa chỗ này để lại rác chỗ khác" hoặc "bên trong đã đổi nhưng API ngoại vi vẫn giữ trường cũ".

### 1. Quy Tắc Tạo Hợp Đồng & Quản Lý Dịch Vụ (CRITICAL CONTRACT RULE)
> [!CAUTION]
> **TUYỆT ĐỐI KHÔNG TỰ Ý LẤY DỊCH VỤ TỪ PHÒNG ĐƯA VÀO HỢP ĐỒNG!**  
> Khi tạo hợp đồng (`LandlordContractServiceImpl.createContract`):
> - **Chỉ thêm** các dịch vụ được chủ trọ chỉ định rõ ràng trong `request.getServices()` (kèm đơn giá áp dụng, chỉ số ban đầu `initialIndex`, phương thức `billingMethod`).
> - **CẤM** fallback tự lấy danh sách dịch vụ từ phòng (`room.getServices()`) hoặc tự động add toàn bộ dịch vụ phòng vào hợp đồng khi request không có dịch vụ. Nếu chủ trọ không chọn dịch vụ nào, hợp đồng được tạo với danh sách dịch vụ rỗng.

### 2. Quy Tắc Tính Tiền & Quyết Toán Hợp Đồng Theo `billingMethod` (STRICT BILLING RULE)
> [!IMPORTANT]
> Mọi dịch vụ tiện ích trong hợp đồng (`ContractService`) đều có trường `billingMethod` quy định hình thức tính phí:
> - **`METER_INDEX`**: Tính theo chỉ số công tơ (`(chỉ số mới - chỉ số cũ) * đơn giá`). Chỉ dịch vụ này mới có chỉ số `lastIndex`, `currentIndex`, `previousIndex` và cần nhập chỉ số chốt ngày trả phòng.
> - **`FIXED_PER_ROOM`**: Phí cố định theo phòng (số lượng = 1, thành tiền = đơn giá).
> - **`FIXED_PER_PERSON`**: Phí cố định theo đầu người (số lượng = số khách đang ở trong phòng `currentOccupancy`, thành tiền = `occupancy * đơn giá`).
> - **`FIXED_PER_UNIT`**: Phí tính theo số lượng đơn vị sử dụng đăng ký (số lượng * đơn giá).
>
> 🚫 **CẤM TUYỆT ĐỐI**:
> - CẤM dùng chuỗi ký tự thô (như `.contains("điện")`, `.contains("nước")`, `.includes('điện')`, `.includes('nước')`) để quyết định cách tính tiền hoặc để lọc lấy dịch vụ công tơ.
> - CẤM tạo các trường thừa hardcode riêng cho điện/nước (như `electricityUsage`, `waterUsage`, `electricityAmount`, `waterAmount`, `finalElectricIndex`, `finalWaterIndex`...). Toàn bộ hóa đơn và quyết toán thanh lý phải truyền và trả về danh sách động theo từng dịch vụ (`meterReadings`, `settlements`, `items`).
> - Khi thanh lý hợp đồng (`terminateContract`), danh sách chỉ số chốt phải nhận động qua mảng `meterReadings` tương ứng với các dịch vụ có `billingMethod === 'METER_INDEX'`, không bao giờ giả định phòng chỉ có điện và nước.

### 3. Thích Ứng Giao Diện Sáng / Tối & Bảng Màu Động (CRITICAL THEME RULE)
> [!CAUTION]
> **TUYỆT ĐỐI KHÔNG DÙNG TAILWIND MÀU FIX CỨNG (bg-white, text-slate-800...)!**  
> Việc dùng các class tĩnh như `bg-white`, `bg-slate-50`, `text-slate-800`, `border-slate-200`, `bg-blue-600`... sẽ làm hỏng hoàn toàn khả năng chuyển đổi giữa **6 Theme Bảng Màu** và **Chế Độ Tối (Midnight Dark)**!

#### ✅ Bảng Quy Đổi Sang Semantic Tokens Bắt Buộc:
- **Nền toàn trang web**: Dùng **`bg-stay-bg`** (hoặc `bg-stay-bg-app`).
- **Nền Card / Modal / Container / Dropdown**: Dùng **`bg-stay-card-bg`**.
- **Nền phụ thẻ con bên trong Card**: Dùng **`bg-stay-bg-app`** (kết hợp `dark:bg-slate-800/60`).
- **Màu chữ chính / Tiêu đề**: Dùng **`text-stay-text`**.
- **Màu chữ phụ / Mô tả / Subtitle**: Dùng **`text-stay-text-secondary`**.
- **Mã định danh / Placeholder / Chú thích nhỏ**: Dùng **`text-stay-text-muted`**.
- **Đường viền chính (Card, Input, Table)**: Dùng **`border-stay-border`** (kết hợp `dark:border-slate-700`).
- **Đường kẻ phân cách / Viền nhẹ**: Dùng **`border-stay-border-subtle`**.
- **Nút bấm chính / Active (CTA)**: Dùng **`bg-stay-primary hover:bg-stay-primary-hover text-white`**.
- **Nền dịu của Brand (Tag, Pill khi chọn)**: Dùng **`bg-stay-primary-subtle text-stay-primary border border-stay-primary/20`**.
- **Chữ điểm nhấn / Icon nổi bật**: Dùng **`text-stay-primary`**.
- **Trạng thái Xác thực & Ghép đôi**: Dùng **`bg-stay-match`**, **`bg-stay-secondary`**, **`bg-stay-match-subtle`**.

### 4. Quy Tắc Sắp Xếp & Lọc Dữ Liệu Tại Database (STRICT DATABASE SORTING & FILTERING RULE)
> [!CAUTION]
> **TUYỆT ĐỐI KHÔNG SORT VÀ FILTER TRÊN BỘ NHỚ ỨNG DỤNG (APP MEMORY)!**  
> Mọi thao tác sắp xếp (sort by, sort direction) và lọc danh sách (keyword, status, period...):
> - **BẮT BUỘC** phải được thực hiện trực tiếp dưới Database thông qua Spring Data JPA `org.springframework.data.domain.Sort` và các mệnh đề `WHERE` trong query JPQL/SQL của Repository.
> - **CẤM TUYỆT ĐỐI**: Cấm lấy danh sách thô từ DB lên rồi dùng Java Stream `.filter()` hay `.sort(comparator)` trong Application Service. Việc này làm tê liệt index của DB, lãng phí RAM máy chủ và gây xung đột nghiêm trọng khi phân trang dữ liệu!

### 5. Quy Tắc Phân Trang Server-Side & PageResponse<T> (STRICT SERVER-SIDE PAGINATION RULE)
> [!CAUTION]
> **TOÀN BỘ API DANH SÁCH/TÌM KIẾM PHẢI TRẢ VỀ `ResponseEntity<PageResponse<T>>`, TUYỆT ĐỐI KHÔNG DÙNG `any` HOẶC TRẢ VỀ MẢNG THÔ KHÔNG PHÂN TRANG!**
>
> 1. **Backend (Spring Boot 3)**:
>    - Endpoint nhận tham số phân trang & sắp xếp: `int page` (default 0), `int size` (default 10), `String sortBy`, `String sortDirection` qua `Pageable pageable = PageRequest.of(page, size, sort)`.
>    - Controller trả về: `ResponseEntity<PageResponse<T>>` với `PageResponse.from(pageResult)`.
>    - Repository: Thực thi `Page<T>` với truy vấn JPQL/SQL trực tiếp dưới database. Khi có `JOIN FETCH`, **bắt buộc** phải khai báo `countQuery` riêng biệt (dùng `JOIN` và `COUNT(DISTINCT ...)`) để Hibernate 6 tính tổng số bản ghi chính xác.
> 2. **Frontend (React + TypeScript)**:
>    - Định dạng chuẩn trong `src/shared/types/api.ts`: `interface PageResponse<T>` gồm `items: T[]`, `page: number`, `size: number`, `totalElements: number`, `totalPages: number`, `last: boolean`.
>    - Service method: **CẤM TUYỆT ĐỐI** viết `apiClient.get<any>` hoặc `Promise<any>`. Phải khai báo tường minh `Promise<PageResponse<T>>`.
>    - Hook TanStack Query: Trích xuất trực tiếp `pageInfo: query.data` để UI component tự chủ động lấy danh sách item (`pageInfo?.items ?? []`), số trang (`pageInfo?.totalPages`), trang hiện tại (`pageInfo?.page`), và tổng số bản ghi (`pageInfo?.totalElements`).
>    - Table Components: Ant Design `<Table>` phải nhận cấu hình phân trang động từ `pageInfo`:
>      ```tsx
>      pagination={{
>        current: (pageInfo?.page ?? 0) + 1,
>        pageSize: pageInfo?.size ?? 10,
>        total: pageInfo?.totalElements ?? 0,
>        showSizeChanger: true,
>        pageSizeOptions: ['10', '20', '50'],
>        showTotal: (total) => `Tổng ${total} bản ghi`,
>        onChange: (page, pageSize) => onPageChange?.(page - 1, pageSize),
>      }}
>      ```

### 6. Quy Tắc Đồng Bộ Enum Chuẩn & Cấm Chắp Vá Alias (STRICT NO-PATCHWORK ENUM RULE)
> [!CAUTION]
> **ĐỒNG BỘ 100% ENUM GIỮA BE, FE VÀ DB. CẤM TUYỆT ĐỐI CÁC ĐOẠN CODE CHẮP VÁ ALIAS!**
>
> 1. **Cấm chắp vá alias**:
>    - Tuyệt đối KHÔNG viết các đoạn mã chắp vá như:
>      `if (st === 'RENTED') st = 'OCCUPIED';`
>      `if (st === 'PENDING') st = 'UNPAID';`
>      `if ("InvoiceStatus".equals(typeName)) if ("PENDING".equals(value)) value = "UNPAID";`
>    - Tuyệt đối KHÔNG tạo các hàm normalize chắp vá thừa thãi (`normalizeRoom`, `normalizeBuilding`, `normalizeGenderPref`, `normalizeRoommatePost`...). DTO từ Backend trả về phải khớp trực tiếp với Interface Frontend.
> 2. **Bảng Enum chuẩn duy nhất (Single Source of Truth từ `schema.sql`)**:
>    - **`RoomStatus`**: `AVAILABLE`, `OCCUPIED`, `UNDER_MAINTENANCE`, `STOPPED` (CẤM dùng `RENTED`, `MAINTENANCE`, `DISABLED`).
>    - **`InvoiceStatus` / `BillStatus`**: `DRAFT`, `UNPAID`, `PARTIALLY_PAID`, `PAID`, `OVERDUE`, `CANCELLED` (CẤM dùng `PENDING` hay `PARTIAL` cho hóa đơn).
>    - **`ContractStatus`**: `ACTIVE`, `TERMINATED`.
>    - **`ComplaintStatus`**: `PENDING`, `PROCESSING`, `RESOLVED`, `REJECTED` (CẤM dùng `NEW`).
>    - **`ComplaintSeverity`**: `LOW`, `MEDIUM`, `HIGH`, `URGENT`.
>    - **`RoommatePostStatus`**: `OPEN`, `COMPLETED`, `CLOSED`.
>    - **`RoommatePostType`**: `HAS_ROOM`, `SEARCHING_ROOM`.
>    - **`GenderPreference`**: `ANY`, `MALE_ONLY`, `FEMALE_ONLY`.

### 7. Quy Tắc Tách Rời Custom Hooks & Xử Lý Lỗi Mutation (STRICT HOOKS RULE)
> [!CAUTION]
> **TUYỆT ĐỐI KHÔNG GỘP NHIỀU QUERY VÀ MUTATION VÀO CHUNG MỘT HOOK!**
>
> 1. **Tách biệt rõ ràng Query và Mutation**:
>    - Mỗi hook query chỉ gọi 1 API tương ứng. Luôn trả về cấu trúc chuẩn: `{ pageInfo, isLoading, isError, error, refetch }` (hoặc `{ data, ... }`).
> 2. **Cấu trúc chuẩn của Mutation Hook**:
>    - Mỗi thao tác tạo/sửa/xóa tách thành 1 mutation hook độc lập.
>    - Trả về cấu trúc rõ ràng: `{ mutateAsyncFn, isPending }`.
>    - **BẮT BUỘC** đính kèm callback `onError` hiển thị thông điệp lỗi tiếng Việt qua `message.error(...)` từ backend:
>      ```ts
>      const createMutation = useMutation({
>        mutationFn: (dto) => service.createItem(dto),
>        onSuccess: () => {
>          queryClient.invalidateQueries({ queryKey: keys.items() });
>        },
>        onError: (err: any) => {
>          message.error(err?.response?.data?.message || err?.message || 'Không thể thực hiện thao tác');
>        },
>      });
>      ```

### 8. Quy Tắc Tiện Ích Phòng - Cấm Phơi Bày Bitmask Ra Ngoại Vi (STRICT AMENITIES API RULE)
> [!CAUTION]
> **API REQUEST & RESPONSE DTOS CHỈ ĐƯỢC PHÉP DÙNG DUY NHẤT `List<String> amenities` (HOẶC `string[] amenities`), TUYỆT ĐỐI CẤM PHƠI BÀY `amenitiesMask`!**
>
> 1. **Client & API Contract**:
>    - Toàn bộ Controller, Request DTO (như `RoomRequest`, `PublicRoomSearchRequest`), Response DTO (`RoomResponse`) và Frontend Service/Components **chỉ giao tiếp bằng danh sách mảng chuỗi `amenities: List<String>` / `string[]`**.
>    - **CẤM TUYỆT ĐỐI**: Cấm phơi bày, truyền nhận hoặc giữ trường thừa `amenitiesMask` trên các Request DTO, URL Query Parameters (`@RequestParam amenitiesMask`), Response DTO hay Frontend types.
> 2. **Phạm vi Bitmask**:
>    - `amenities_mask` (int) CHỈ ĐƯỢC PHÉP TỒN TẠI dưới dạng cột database nội bộ trong bảng `rooms`.
>    - Mọi thao tác chuyển đổi hai chiều (`List<String>` $\leftrightarrow$ `int mask`) phải được đóng gói khép kín hoàn toàn bên trong Service/Repository (`RoomAmenityConstants.encode(amenities)` khi lưu/tìm kiếm, và `RoomAmenityConstants.decode(mask)` khi trả dữ liệu ra DTO).

---

## ⚡ 5. LỆNH KIỂM TRA & XÁC MINH BẮT BUỘC

Trước khi kết thúc bất kỳ lượt làm việc nào hoặc tuyên bố tính năng hoàn tất, Agent **BẮT BUỘC** phải chạy xác minh và đạt kết quả không lỗi:

```powershell
# 1. Kiểm tra Backend (phải báo BUILD SUCCESS 0 lỗi)
cd "E:\DoAnTotNgiep\backend"
mvn test-compile

# 2. Kiểm tra Frontend (phải hoàn thành build không lỗi TypeScript)
cd "E:\DoAnTotNgiep\frontend"
npm run build

# 3. Kiểm tra Python AI Service Engine
cd "E:\DoAnTotNgiep\AI_Service"
python -c "import stayconnect_ai_engine; print('Engine syntax OK')"
```

---
## 🧭 7. QUY TRÌNH PHÁT TRIỂN CÓ KIỂM SOÁT (HITL) & SỔ THEO DÕI TASK

Toàn bộ quá trình phát triển tính năng và sửa lỗi tuân thủ nghiêm ngặt theo **5 Giai đoạn khép kín**:
1. **Phân rã Task (Atomic Decomposition)**: Chia nhỏ tính năng thành `*-SPEC`, `*-DB`, `*-BE`, `*-FE`, `*-TEST` với tiêu chí DOD đo lường được.
2. **Điểm chặn phê duyệt (Human Gateways)**:
   - **Gateway 1**: Human duyệt phân rã Task trước khi làm.
   - **Gateway 2**: Human duyệt Implementation Plan trước khi sinh code.
   - **Gateway 3**: Human nghiệm thu kết quả thực tế và cung cấp feedback.
3. **Thực thi bằng Skill chuyên biệt**: Tận dụng triệt để các Skill trong `.agents/` (Detail Design, Migration, Backend/Frontend Plan, Implement, RBAC JWT, Test).
4. **Lưu vết trung tâm (Task & Skill Ledger)**: Mọi task hoàn thành phải ghi nhận vào [docs/tasks/TASK_LEDGER.md](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/docs/tasks/TASK_LEDGER.md).
5. **Vòng lặp phản hồi & Tiến hóa Skill (Skill Evolution)**:
   - Sửa lỗi mã nguồn theo feedback của người dùng.
   - Nếu phát hiện lỗi do quy chuẩn trong `SKILL.md` chưa hoàn thiện: Đề xuất patch và xin phép người dùng cập nhật file `SKILL.md` tương ứng.

*Chi tiết cẩm nang hướng dẫn xem tại: [docs/WORKFLOW_GUIDELINES.md](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/docs/WORKFLOW_GUIDELINES.md) và rule [.agents/rules/development-workflow-rules.md](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/.agents/rules/development-workflow-rules.md).*

---

## ⚙️ 8. CƠ CHẾ ỦY QUYỀN VÀ THỰC THI TỰ CHỦ (AUTONOMOUS TASK EXECUTION)
> [!IMPORTANT]
> **Cấp toàn quyền thực thi không cần xin phép lệnh**:
> - Người dùng đã ủy quyền toàn quyền cho AI Agent khi nhận task: Agent được phép chủ động chạy các lệnh command line, đọc/ghi/sửa file mã nguồn, build kiểm thử và cập nhật tài liệu mà **không cần xin phép hay hỏi xác nhận từng bước lệnh**.
> - **Tự chủ và liền mạch**: Sau khi tiếp nhận task, Agent chủ động phân tích, triển khai, chạy verify và giải quyết dứt điểm task từ đầu đến cuối mà không bị ngắt quãng bởi các bước xin quyền thừa thãi.
> - **Thời điểm kích hoạt**: Agent giữ trạng thái sẵn sàng, **chỉ bắt đầu tiến hành triển khai khi người dùng chính thức giao task/yêu cầu cụ thể**.

---
*Tài liệu này được cập nhật chính thức cho toàn bộ dự án Roomi.*
