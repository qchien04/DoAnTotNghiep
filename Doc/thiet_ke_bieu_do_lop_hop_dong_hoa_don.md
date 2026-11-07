# 📐 TÀI LIỆU ĐẶC TẢ THIẾT KẾ BIỂU ĐỒ LỚP CHI TIẾT (COMPREHENSIVE CLASS DIAGRAM SPECIFICATION)
## HỆ THỐNG QUẢN LÝ NHÀ TRỌ & GHÉP NGƯỜI Ở CHUNG THÔNG MINH (ROOMI)
### PHÂN HỆ: QUẢN LÝ HỢP ĐỒNG THUÊ PHÒNG & TÍNH TOÁN QUYẾT TOÁN HÓA ĐƠN HÀNG THÁNG

> **Phiên bản tài liệu**: 4.0 - Ultra-Granular Ultimate Specification (Đặc tả chi tiết tuyệt đối - Không viết tắt)  
> **Cấp độ chi tiết**: Liệt kê 100% thuộc tính, phương thức, kiểu dữ liệu, ràng buộc JPA/Hibernate, tham số hàm (tên và kiểu đầy đủ, không dùng dấu ba chấm `...`), ngoại lệ (Exceptions), ánh xạ DTO, ma trận gọi hàm, sơ đồ trạng thái (State Machine), sơ đồ tuần tự (Sequence Diagram), sơ đồ phân tích (BCE) và 6 biểu đồ PlantUML / Mermaid hoàn chỉnh.  
> **Phạm vi mã nguồn**: Toàn bộ các gói `com.doan.core.business.*` và `com.doan.core.common.*` liên quan trực tiếp đến Hợp đồng (`Contract`) và Hóa đơn (`Invoice`).

---

## 📑 MỤC LỤC TỔNG THỂ
1. [TỔNG QUAN KIẾN TRÚC PHÂN TẦNG VÀ DÒNG CHẢY DỮ LIỆU](#1-tổng-quan-kiến-trúc-phân-tầng-và-dòng-chảy-dữ-liệu)
2. [TỪ ĐIỂN DỮ LIỆU VẬT LÝ & LỚP THỰC THỂ (DOMAIN ENTITIES)](#2-từ-điển-dữ-liệu-vật-lý--lớp-thực-thể-domain-entities)
   - 2.1. `BaseEntity`
   - 2.2. `Contract`
   - 2.3. `ContractTenant`
   - 2.4. `ContractService`
   - 2.5. `Invoice`
   - 2.6. `InvoiceItem`
   - 2.7. `Room` & `RoomImage`
   - 2.8. `Building`
   - 2.9. `Tenant`
   - 2.10. `UtilityService`
   - 2.11. `User`
   - 2.12. `Notification`
3. [ĐẶC TẢ CHI TIẾT CÁC KIỂU LIỆT KÊ (ENUMERATIONS)](#3-đặc-tả-chi-tiết-các-kiểu-liệt-kê-enumerations)
4. [TỪ ĐIỂN DỮ LIỆU CÁC ĐỐI TƯỢNG TRUYỀN DỮ LIỆU (DTO DICTIONARY)](#4-từ-điển-dữ-liệu-các-đối-tượng-truyền-dữ-liệu-dto-dictionary)
   - 4.1. Nhóm DTO Hợp đồng (Request, Response, Nested DTOs)
   - 4.2. Nhóm DTO Hóa đơn (Request, Response, Nested DTOs)
   - 4.3. Nhóm DTO Phản hồi chuẩn & Bảo mật (`ErrorResponse`, `PageResponse<T>`, `UserPrincipal`)
5. [ĐẶC TẢ CHI TIẾT TẦNG TRUY XUẤT DỮ LIỆU (REPOSITORY LAYER)](#5-đặc-tả-chi-tiết-tầng-truy-xuất-dữ-liệu-repository-layer)
6. [ĐẶC TẢ CHI TIẾT TẦNG NGHIỆP VỤ (SERVICE LAYER & ALGORITHMS)](#6-đặc-tả-chi-tiết-tầng-nghiệp-vụ-service-layer--algorithms)
   - 6.1. `LandlordContractService` & `LandlordContractServiceImpl`
   - 6.2. `LandlordInvoiceService` & `LandlordInvoiceServiceImpl`
   - 6.3. `TenantRoomService` & `TenantRoomServiceImpl`
7. [ĐẶC TẢ CHI TIẾT TẦNG ĐIỀU KHIỂN (REST CONTROLLER LAYER)](#7-đặc-tả-chi-tiết-tầng-điều-khiển-rest-controller-layer)
8. [MÔ HÌNH PHÂN TÍCH LỚP BOUNDARY - CONTROL - ENTITY (BCE MODEL)](#8-mô-hình-phân-tích-lớp-boundary---control---entity-bce-model)
9. [BIỂU ĐỒ CHUYỂN TRẠNG THÁI (UML STATE MACHINE DIAGRAMS)](#9-biểu-đồ-chuyển-trạng-thái-uml-state-machine-diagrams)
10. [BIỂU ĐỒ TUẦN TỰ (UML SEQUENCE DIAGRAMS)](#10-biểu-đồ-tuần-tự-uml-sequence-diagrams)
11. [DANH SÁCH MÃ LỖI VÀ MÔ HÌNH NGOẠI LỆ (ERROR CODES & EXCEPTION HIERARCHY)](#11-danh-sách-mã-lỗi-và-mô-hình-ngoại-lệ-error-codes--exception-hierarchy)
12. [HỆ THỐNG MÃ NGUỒN BIỂU ĐỒ LỚP PLANTUML CHI TIẾT TUYỆT ĐỐI](#12-hệ-thống-mã-nguồn-biểu-đồ-lớp-plantuml-chi-tiết-tuyệt-đối)
    - 12.1. Sơ đồ 1: Thực thể Dữ liệu và Bản số (Complete Domain Entity Diagram)
    - 12.2. Sơ đồ 2: Phân hệ Quản lý Hợp đồng (Contract Subsystem Class Diagram)
    - 12.3. Sơ đồ 3: Phân hệ Hóa đơn & Quyết toán (Invoice Subsystem Class Diagram)
    - 12.4. Sơ đồ 4: Cấu trúc DTO & Bộ ánh xạ dữ liệu (DTO Hierarchy & Mapping Diagram)
    - 12.5. Sơ đồ 5: Tầng Dịch vụ & Truy xuất Dữ liệu (Service & Repository Class Diagram)
    - 12.6. Sơ đồ 6: Kiến trúc Toàn diện 4 Tầng (Full Multi-Tier Class Diagram)
13. [MÃ NGUỒN BIỂU ĐỒ LỚP MERMAID CHI TIẾT ĐẦY ĐỦ THAM SỐ](#13-mã-nguồn-biểu-đồ-lớp-mermaid-chi-tiết-đầy-đủ-tham-số)
14. [HƯỚNG DẪN KẾT XUẤT VÀ SỬ DỤNG TRÊN CÁC CÔNG CỤ VẼ UML](#14-hướng-dẫn-kết-xuất-và-sử-dụng-trên-các-công-cụ-vẽ-uml)

---

## 1. TỔNG QUAN KIẾN TRÚC PHÂN TẦNG VÀ DÒNG CHẢY DỮ LIỆU

Hệ thống Roomi được thiết kế theo mô hình kiến trúc 4 tầng (Layered Architecture) chuẩn công nghiệp, bảo đảm nguyên tắc Single Responsibility Principle (SRP) và High Cohesion - Loose Coupling:

```
[ Client: Web Browser / Mobile App (React 19 + TypeScript) ]
                          │  HTTP REST Requests (JSON) + JWT Bearer
                          ▼
┌────────────────────────────────────────────────────────────────────────┐
│ 1. Presentation / REST Controller Layer                                │
│    - LandlordContractController, LandlordInvoiceController             │
│    - TenantRoomController                                              │
│    - Trách nhiệm: Security resolution (@PreAuthorize),                 │
│      Jakarta Validation (@Valid), chuẩn hóa ResponseEntity<T> trực tiếp│
└──────────────────────────────────┬─────────────────────────────────────┘
                                   │  DTOs (Request / Response)
                                   ▼
┌────────────────────────────────────────────────────────────────────────┐
│ 2. Business Logic / Service Layer                                      │
│    - LandlordContractService / LandlordContractServiceImpl             │
│    - LandlordInvoiceService / LandlordInvoiceServiceImpl               │
│    - TenantRoomService / TenantRoomServiceImpl                         │
│    - Trách nhiệm: Transaction boundaries (@Transactional),              │
│      kiểm tra nghiệp vụ (capacity, dates, status, occupancy),          │
│      tính toán cước theo 4 billingMethod, hoàn trả chỉ số khi hủy      │
└──────────────────────────────────┬─────────────────────────────────────┘
                                   │  Domain Entities / Pageable
                                   ▼
┌────────────────────────────────────────────────────────────────────────┐
│ 3. Data Access / Repository Layer (Spring Data JPA + Hibernate 6)      │
│    - ContractRepository, ContractTenantRepository,                     │
│    - ContractServiceRepository, InvoiceRepository,                    │
│    - InvoiceItemRepository, TenantRepository, UtilityServiceRepo       │
│    - Trách nhiệm: Thực thi JPQL/SQL, phân trang Page<T>, chống N+1     │
└──────────────────────────────────┬─────────────────────────────────────┘
                                   │  SQL DDL / DML / Foreign Keys
                                   ▼
┌────────────────────────────────────────────────────────────────────────┐
│ 4. Database Layer (PostgreSQL 16 / H2 Database)                        │
│    - Tables: contracts, contract_tenants, contract_services,           │
│      invoices, invoice_items, rooms, tenants, services, users...       │
└────────────────────────────────────────────────────────────────────────┘
```

---

## 2. TỪ ĐIỂN DỮ LIỆU VẬT LÝ & LỚP THỰC THỂ (DOMAIN ENTITIES)

### 2.1. `BaseEntity`
- **Package**: `com.doan.core.business.entity`
- **Stereotype**: `<<abstract>>`, `@MappedSuperclass`, `@EntityListeners(AuditingEntityListener.class)`
- **Mục đích**: Cung cấp các thuộc tính quản trị chung (Khóa chính tự tăng, dấu thời gian tạo/cập nhật) cho toàn bộ các thực thể trong cơ sở dữ liệu.

| Thuộc tính / Phương thức | Kiểu dữ liệu | Phạm vi | Cột CSDL / Kiểu SQL / Ràng buộc JPA | Ý nghĩa nghiệp vụ |
| :--- | :--- | :---: | :--- | :--- |
| `id` | `Long` | `-` | Cột: `id`, `BIGINT`, `@Id`, `@GeneratedValue(strategy = GenerationType.IDENTITY)` | Khóa chính duy nhất tự động tăng |
| `createdAt` | `LocalDateTime` | `-` | Cột: `created_at`, `TIMESTAMP`, `@CreatedDate`, `nullable = false, updatable = false` | Thời điểm tạo bản ghi hệ thống |
| `updatedAt` | `LocalDateTime` | `-` | Cột: `updated_at`, `TIMESTAMP`, `@LastModifiedDate` | Thời điểm cập nhật bản ghi gần nhất |
| `+ getId(): Long` | `Long` | `+` | Method Getter | Trả về ID của thực thể |
| `+ setId(id: Long): void` | `void` | `+` | Method Setter | Thiết lập ID |
| `+ getCreatedAt(): LocalDateTime` | `LocalDateTime` | `+` | Method Getter | Lấy thời điểm tạo |
| `+ setCreatedAt(d: LocalDateTime): void` | `void` | `+` | Method Setter | Gán thời điểm tạo |
| `+ getUpdatedAt(): LocalDateTime` | `LocalDateTime` | `+` | Method Getter | Lấy thời điểm cập nhật |
| `+ setUpdatedAt(d: LocalDateTime): void` | `void` | `+` | Method Setter | Gán thời điểm cập nhật |

---

### 2.2. `Contract` (Hợp đồng thuê phòng)
- **Package**: `com.doan.core.business.entity`
- **Stereotype**: `<<entity>>`, `@Table(name = "contracts", indexes = {@Index(name = "idx_contract_room", columnList = "room_id"), @Index(name = "idx_contract_landlord", columnList = "landlord_id")})`
- **Kế thừa**: `BaseEntity`
- **Mục đích**: Quản lý thông tin pháp lý, điều khoản, tài chính và thời hạn giữa Chủ trọ và Người thuê phòng.

| Thuộc tính / Phương thức | Kiểu dữ liệu | Phạm vi | Cột CSDL / Kiểu SQL / Ràng buộc JPA | Ý nghĩa nghiệp vụ |
| :--- | :--- | :---: | :--- | :--- |
| `room` | `Room` | `-` | Cột: `room_id`, `BIGINT`, `@ManyToOne(fetch = FetchType.LAZY)`, `nullable = false` | Phòng trọ ký kết cho thuê |
| `landlord` | `User` | `-` | Cột: `landlord_id`, `BIGINT`, `@ManyToOne(fetch = FetchType.LAZY)`, `nullable = false` | Chủ trọ sở hữu và quản lý hợp đồng |
| `startDate` | `LocalDate` | `-` | Cột: `start_date`, `DATE`, `nullable = false` | Ngày bắt đầu tính tiền thuê phòng |
| `endDate` | `LocalDate` | `-` | Cột: `end_date`, `DATE`, `nullable = false` | Ngày hết hạn hợp đồng thỏa thuận |
| `rentPrice` | `Long` | `-` | Cột: `rent_price`, `BIGINT`, `nullable = false` | Giá thuê phòng cố định (VNĐ/tháng) |
| `depositAmount` | `Long` | `-` | Cột: `deposit_amount`, `BIGINT`, `nullable = false` | Tiền đặt cọc phòng ban đầu (VNĐ) |
| `paymentCycleDay` | `Integer` | `-` | Cột: `payment_cycle_day`, `INT`, `nullable = false`, default = 5 | Ngày chốt sổ thu tiền định kỳ hàng tháng |
| `depositRefundAmount` | `Long` | `-` | Cột: `deposit_refund_amount`, `BIGINT` | Tiền cọc thực hoàn trả sau khi thanh lý |
| `status` | `ContractStatus` | `-` | Cột: `status`, `VARCHAR(30)`, `@Enumerated(EnumType.STRING)`, `nullable = false` | Trạng thái: `ACTIVE`, `TERMINATED` |
| `pdfFileUrl` | `String` | `-` | Cột: `pdf_file_url`, `VARCHAR(500)` | Đường dẫn file hợp đồng số hóa (PDF) |
| `termsAndConditions` | `String` | `-` | Cột: `terms_and_conditions`, `TEXT` | Các điều khoản nội quy phòng bổ sung |
| `contractServices` | `List<ContractService>` | `-` | `@OneToMany(mappedBy = "contract", cascade = CascadeType.ALL, orphanRemoval = true)`, `@BatchSize(size = 30)` | Danh sách dịch vụ áp dụng trong HĐ |
| `contractTenants` | `List<ContractTenant>` | `-` | `@OneToMany(mappedBy = "contract", cascade = CascadeType.ALL, orphanRemoval = true)`, `@BatchSize(size = 30)` | Danh sách khách thuê cư trú trong HĐ |
| `+ getRoom(): Room` | `Room` | `+` | Method Getter | Lấy đối tượng phòng |
| `+ setRoom(room: Room): void` | `void` | `+` | Method Setter | Gán phòng cho hợp đồng |
| `+ getLandlord(): User` | `User` | `+` | Method Getter | Lấy đối tượng chủ trọ |
| `+ setLandlord(user: User): void` | `void` | `+` | Method Setter | Gán chủ trọ |
| `+ getStartDate(): LocalDate` | `LocalDate` | `+` | Method Getter | Lấy ngày bắt đầu |
| `+ setStartDate(d: LocalDate): void` | `void` | `+` | Method Setter | Gán ngày bắt đầu |
| `+ getEndDate(): LocalDate` | `LocalDate` | `+` | Method Getter | Lấy ngày kết thúc |
| `+ setEndDate(d: LocalDate): void` | `void` | `+` | Method Setter | Gia hạn/sửa ngày kết thúc |
| `+ getRentPrice(): Long` | `Long` | `+` | Method Getter | Lấy tiền thuê phòng |
| `+ setRentPrice(p: Long): void` | `void` | `+` | Method Setter | Cập nhật tiền thuê phòng |
| `+ getDepositAmount(): Long` | `Long` | `+` | Method Getter | Lấy tiền cọc ban đầu |
| `+ setDepositAmount(d: Long): void` | `void` | `+` | Method Setter | Gán tiền cọc ban đầu |
| `+ getPaymentCycleDay(): Integer` | `Integer` | `+` | Method Getter | Lấy ngày chu kỳ thu tiền |
| `+ setPaymentCycleDay(day: Integer): void` | `void` | `+` | Method Setter | Gán ngày chu kỳ |
| `+ getDepositRefundAmount(): Long` | `Long` | `+` | Method Getter | Lấy tiền cọc hoàn lại |
| `+ setDepositRefundAmount(r: Long): void` | `void` | `+` | Method Setter | Gán tiền cọc hoàn lại khi thanh lý |
| `+ getStatus(): ContractStatus` | `ContractStatus` | `+` | Method Getter | Lấy trạng thái hợp đồng |
| `+ setStatus(s: ContractStatus): void` | `void` | `+` | Method Setter | Cập nhật trạng thái hợp đồng |
| `+ getPdfFileUrl(): String` | `String` | `+` | Method Getter | Lấy link PDF hợp đồng |
| `+ setPdfFileUrl(url: String): void` | `void` | `+` | Method Setter | Gán link PDF hợp đồng |
| `+ getTermsAndConditions(): String` | `String` | `+` | Method Getter | Lấy điều khoản bổ sung |
| `+ setTermsAndConditions(t: String): void` | `void` | `+` | Method Setter | Gán điều khoản bổ sung |
| `+ getContractServices(): List<ContractService>` | `List<ContractService>` | `+` | Method Getter | Lấy danh sách dịch vụ HĐ |
| `+ setContractServices(s: List<ContractService>): void` | `void` | `+` | Method Setter | Gán danh sách dịch vụ HĐ |
| `+ getContractTenants(): List<ContractTenant>` | `List<ContractTenant>` | `+` | Method Getter | Lấy danh sách khách thuê HĐ |
| `+ setContractTenants(t: List<ContractTenant>): void` | `void` | `+` | Method Setter | Gán danh sách khách thuê HĐ |

---

### 2.3. `ContractTenant` (Khách thuê trong Hợp đồng)
- **Package**: `com.doan.core.business.entity`
- **Stereotype**: `<<entity>>`, `@Table(name = "contract_tenants", uniqueConstraints = {@UniqueConstraint(name = "uq_contract_tenant", columnNames = {"contract_id", "tenant_id"})})`
- **Kế thừa**: `BaseEntity`
- **Mục đích**: Bảng liên kết trung gian N-N giữa Hợp đồng (`Contract`) và Khách thuê (`Tenant`), chỉ định người đại diện pháp lý ký hợp đồng.

| Thuộc tính / Phương thức | Kiểu dữ liệu | Phạm vi | Cột CSDL / Kiểu SQL / Ràng buộc JPA | Ý nghĩa nghiệp vụ |
| :--- | :--- | :---: | :--- | :--- |
| `contract` | `Contract` | `-` | Cột: `contract_id`, `BIGINT`, `@ManyToOne(fetch = FetchType.LAZY)`, `nullable = false` | Tham chiếu Hợp đồng |
| `tenant` | `Tenant` | `-` | Cột: `tenant_id`, `BIGINT`, `@ManyToOne(fetch = FetchType.LAZY)`, `nullable = false` | Tham chiếu Hồ sơ khách thuê |
| `isRepresentative` | `Boolean` | `-` | Cột: `is_representative`, `BOOLEAN`, `nullable = false`, default = false | `true`: Khách đại diện ký HĐ & nhận thông báo |
| `+ getContract(): Contract` | `Contract` | `+` | Method Getter | Lấy hợp đồng liên kết |
| `+ setContract(c: Contract): void` | `void` | `+` | Method Setter | Gán hợp đồng |
| `+ getTenant(): Tenant` | `Tenant` | `+` | Method Getter | Lấy thông tin khách |
| `+ setTenant(t: Tenant): void` | `void` | `+` | Method Setter | Gán khách thuê |
| `+ getIsRepresentative(): Boolean` | `Boolean` | `+` | Method Getter | Kiểm tra vai trò đại diện |
| `+ setIsRepresentative(r: Boolean): void` | `void` | `+` | Method Setter | Gán vai trò đại diện |

---

### 2.4. `ContractService` (Bản chụp dịch vụ áp dụng trong Hợp đồng)
- **Package**: `com.doan.core.business.entity`
- **Stereotype**: `<<entity>>`, `@Table(name = "contract_services", indexes = {@Index(name = "idx_cs_contract", columnList = "contract_id")})`
- **Kế thừa**: `BaseEntity`
- **Mục đích**: **Design Pattern Snapshot** - Lưu trữ bản chụp độc lập các dịch vụ, đơn giá áp dụng, đơn vị tính và phương thức tính phí tại thời điểm ký hợp đồng. Khi danh mục `UtilityService` thay đổi giá thì giá trong Hợp đồng đang chạy vẫn giữ nguyên vẹn.

| Thuộc tính / Phương thức | Kiểu dữ liệu | Phạm vi | Cột CSDL / Kiểu SQL / Ràng buộc JPA | Ý nghĩa nghiệp vụ |
| :--- | :--- | :---: | :--- | :--- |
| `contract` | `Contract` | `-` | Cột: `contract_id`, `BIGINT`, `@ManyToOne(fetch = FetchType.LAZY)`, `nullable = false` | Hợp đồng áp dụng dịch vụ này |
| `service` | `UtilityService` | `-` | Cột: `service_id`, `BIGINT`, `@ManyToOne(fetch = FetchType.LAZY)`, `nullable = true` | Nguồn danh mục dịch vụ gốc (nếu có) |
| `serviceName` | `String` | `-` | Cột: `service_name`, `VARCHAR(100)`, `nullable = false` | Tên dịch vụ chụp lại tại thời điểm ký HĐ |
| `unit` | `String` | `-` | Cột: `unit`, `VARCHAR(30)`, `nullable = false` | Đơn vị tính chụp lại (kWh, m3, người, tháng...) |
| `appliedUnitPrice` | `Long` | `-` | Cột: `applied_unit_price`, `BIGINT`, `nullable = false` | Đơn giá cam kết không đổi trong suốt HĐ (VNĐ) |
| `billingMethod` | `BillingMethod` | `-` | Cột: `billing_method`, `VARCHAR(30)`, `@Enumerated(EnumType.STRING)`, `nullable = false` | Phương thức tính: `METER_INDEX`, `FIXED_PER_ROOM`, `FIXED_PER_PERSON`, `FIXED_PER_UNIT` |
| `lastIndex` | `Integer` | `-` | Cột: `last_index`, `INT`, `nullable = false`, default = 0 | Chỉ số công tơ chốt gần nhất (chỉ dùng cho `METER_INDEX`) |
| `+ getContract(): Contract` | `Contract` | `+` | Method Getter | Lấy hợp đồng |
| `+ setContract(c: Contract): void` | `void` | `+` | Method Setter | Gán hợp đồng |
| `+ getService(): UtilityService` | `UtilityService` | `+` | Method Getter | Lấy dịch vụ gốc |
| `+ setService(s: UtilityService): void` | `void` | `+` | Method Setter | Gán dịch vụ gốc |
| `+ getServiceName(): String` | `String` | `+` | Method Getter | Lấy tên dịch vụ |
| `+ setServiceName(n: String): void` | `void` | `+` | Method Setter | Gán tên dịch vụ |
| `+ getUnit(): String` | `String` | `+` | Method Getter | Lấy đơn vị tính |
| `+ setUnit(u: String): void` | `void` | `+` | Method Setter | Gán đơn vị tính |
| `+ getAppliedUnitPrice(): Long` | `Long` | `+` | Method Getter | Lấy đơn giá áp dụng |
| `+ setAppliedUnitPrice(p: Long): void` | `void` | `+` | Method Setter | Gán đơn giá áp dụng |
| `+ getBillingMethod(): BillingMethod` | `BillingMethod` | `+` | Method Getter | Lấy hình thức tính phí |
| `+ setBillingMethod(m: BillingMethod): void` | `void` | `+` | Method Setter | Gán hình thức tính phí |
| `+ getLastIndex(): Integer` | `Integer` | `+` | Method Getter | Lấy chỉ số chốt gần nhất |
| `+ setLastIndex(idx: Integer): void` | `void` | `+` | Method Setter | Cập nhật chỉ số chốt |

---

### 2.5. `Invoice` (Hóa đơn tiền phòng & dịch vụ hàng tháng)
- **Package**: `com.doan.core.business.entity`
- **Stereotype**: `<<entity>>`, `@Table(name = "invoices", indexes = {@Index(name = "idx_invoice_contract", columnList = "contract_id"), @Index(name = "idx_invoice_period", columnList = "billing_period")})`
- **Kế thừa**: `BaseEntity`
- **Mục đích**: Đại diện cho bảng quyết toán tài chính định kỳ hàng tháng giữa Chủ trọ và Khách thuê, tổng hợp tiền thuê phòng, phí dịch vụ tiện ích, phụ thu và giảm trừ.

| Thuộc tính / Phương thức | Kiểu dữ liệu | Phạm vi | Cột CSDL / Kiểu SQL / Ràng buộc JPA | Ý nghĩa nghiệp vụ |
| :--- | :--- | :---: | :--- | :--- |
| `contract` | `Contract` | `-` | Cột: `contract_id`, `BIGINT`, `@ManyToOne(fetch = FetchType.LAZY)`, `nullable = false` | Hợp đồng thuê phòng liên kết |
| `billingPeriod` | `String` | `-` | Cột: `billing_period`, `VARCHAR(20)`, `nullable = false` | Kỳ cước hóa đơn (Định dạng: `YYYY-MM`) |
| `dueDate` | `LocalDate` | `-` | Cột: `due_date`, `DATE`, `nullable = false` | Hạn chót người thuê phải thanh toán |
| `roomPrice` | `Long` | `-` | Cột: `room_price`, `BIGINT`, `nullable = false` | Tiền thuê phòng cơ bản trong kỳ (VNĐ) |
| `servicesAmount` | `Long` | `-` | Cột: `services_amount`, `BIGINT`, `nullable = false`, default = 0 | Tổng tiền các dịch vụ phát sinh (VNĐ) |
| `totalAmount` | `Long` | `-` | Cột: `total_amount`, `BIGINT`, `nullable = false` | Tổng số tiền phải trả sau điều chỉnh (VNĐ) |
| `paidAmount` | `Long` | `-` | Cột: `paid_amount`, `BIGINT`, `nullable = false`, default = 0 | Số tiền người thuê đã thanh toán lũy kế |
| `status` | `InvoiceStatus` | `-` | Cột: `status`, `VARCHAR(30)`, `@Enumerated(EnumType.STRING)`, `nullable = false` | Trạng thái: `DRAFT`, `UNPAID`, `PARTIALLY_PAID`, `PAID`, `OVERDUE`, `CANCELLED` |
| `paymentMethod` | `String` | `-` | Cột: `payment_method`, `VARCHAR(50)` | Hình thức thanh toán: `TIEN_MAT`, `CHUYEN_KHOAN`, `VIETQR` |
| `paidAt` | `Instant` | `-` | Cột: `paid_at`, `TIMESTAMP` | Thời điểm hoàn tất thanh toán 100% |
| `cancelReason` | `String` | `-` | Cột: `cancel_reason`, `VARCHAR(500)` | Lý do hủy hóa đơn |
| `items` | `List<InvoiceItem>` | `-` | `@OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL, orphanRemoval = true)`, `@BatchSize(size = 30)` | Danh sách các khoản mục cước chi tiết |
| `+ getContract(): Contract` | `Contract` | `+` | Method Getter | Lấy hợp đồng |
| `+ setContract(c: Contract): void` | `void` | `+` | Method Setter | Gán hợp đồng |
| `+ getBillingPeriod(): String` | `String` | `+` | Method Getter | Lấy kỳ cước |
| `+ setBillingPeriod(p: String): void` | `void` | `+` | Method Setter | Gán kỳ cước |
| `+ getDueDate(): LocalDate` | `LocalDate` | `+` | Method Getter | Lấy hạn thanh toán |
| `+ setDueDate(d: LocalDate): void` | `void` | `+` | Method Setter | Gán hạn thanh toán |
| `+ getRoomPrice(): Long` | `Long` | `+` | Method Getter | Lấy tiền phòng |
| `+ setRoomPrice(p: Long): void` | `void` | `+` | Method Setter | Gán tiền phòng |
| `+ getServicesAmount(): Long` | `Long` | `+` | Method Getter | Lấy tổng tiền dịch vụ |
| `+ setServicesAmount(a: Long): void` | `void` | `+` | Method Setter | Gán tổng tiền dịch vụ |
| `+ getTotalAmount(): Long` | `Long` | `+` | Method Getter | Lấy tổng cộng hóa đơn |
| `+ setTotalAmount(t: Long): void` | `void` | `+` | Method Setter | Gán tổng cộng hóa đơn |
| `+ getPaidAmount(): Long` | `Long` | `+` | Method Getter | Lấy số tiền đã trả |
| `+ setPaidAmount(a: Long): void` | `void` | `+` | Method Setter | Gán số tiền đã trả |
| `+ getStatus(): InvoiceStatus` | `InvoiceStatus` | `+` | Method Getter | Lấy trạng thái hóa đơn |
| `+ setStatus(s: InvoiceStatus): void` | `void` | `+` | Method Setter | Gán trạng thái hóa đơn |
| `+ getPaymentMethod(): String` | `String` | `+` | Method Getter | Lấy phương thức thanh toán |
| `+ setPaymentMethod(m: String): void` | `void` | `+` | Method Setter | Gán phương thức thanh toán |
| `+ getPaidAt(): Instant` | `Instant` | `+` | Method Getter | Lấy thời điểm thanh toán |
| `+ setPaidAt(t: Instant): void` | `void` | `+` | Method Setter | Gán thời điểm thanh toán |
| `+ getCancelReason(): String` | `String` | `+` | Method Getter | Lấy lý do hủy |
| `+ setCancelReason(r: String): void` | `void` | `+` | Method Setter | Gán lý do hủy |
| `+ getItems(): List<InvoiceItem>` | `List<InvoiceItem>` | `+` | Method Getter | Lấy danh sách dòng cước |
| `+ setItems(items: List<InvoiceItem>): void` | `void` | `+` | Method Setter | Gán danh sách dòng cước |

---

### 2.6. `InvoiceItem` (Khoản mục chi tiết trong Hóa đơn)
- **Package**: `com.doan.core.business.entity`
- **Stereotype**: `<<entity>>`, `@Table(name = "invoice_items", indexes = {@Index(name = "idx_item_invoice", columnList = "invoice_id")})`
- **Kế thừa**: `BaseEntity`
- **Mục đích**: Lưu trữ từng dòng cước cụ thể (Tiền phòng, điện, nước, internet, phụ thu hư hỏng, giảm giá khuyến mãi).

| Thuộc tính / Phương thức | Kiểu dữ liệu | Phạm vi | Cột CSDL / Kiểu SQL / Ràng buộc JPA | Ý nghĩa nghiệp vụ |
| :--- | :--- | :---: | :--- | :--- |
| `invoice` | `Invoice` | `-` | Cột: `invoice_id`, `BIGINT`, `@ManyToOne(fetch = FetchType.LAZY)`, `nullable = false` | Hóa đơn mẹ chứa dòng cước này |
| `contractService` | `ContractService` | `-` | Cột: `contract_service_id`, `BIGINT`, `@ManyToOne(fetch = FetchType.LAZY)`, `nullable = true` | Dịch vụ hợp đồng nguồn (nếu là cước dịch vụ) |
| `itemType` | `InvoiceItemType` | `-` | Cột: `item_type`, `VARCHAR(30)`, `@Enumerated(EnumType.STRING)`, `nullable = false` | Loại: `ROOM_RENT`, `SERVICE`, `SURCHARGE`, `DISCOUNT` |
| `itemName` | `String` | `-` | Cột: `item_name`, `VARCHAR(150)`, `nullable = false` | Tên hiển thị của khoản cước |
| `previousIndex` | `Integer` | `-` | Cột: `previous_index`, `INT` | Chỉ số công tơ kỳ trước (chỉ dùng cho `METER_INDEX`) |
| `currentIndex` | `Integer` | `-` | Cột: `current_index`, `INT` | Chỉ số công tơ kỳ này (chỉ dùng cho `METER_INDEX`) |
| `quantity` | `Integer` | `-` | Cột: `quantity`, `INT`, `nullable = false`, default = 1 | Sản lượng tiêu thụ hoặc số lượng nhân tố |
| `unitPrice` | `Long` | `-` | Cột: `unit_price`, `BIGINT`, `nullable = false` | Đơn giá áp dụng tính tiền (VNĐ) |
| `amount` | `Long` | `-` | Cột: `amount`, `BIGINT`, `nullable = false` | Thành tiền = `quantity * unitPrice` (VNĐ) |
| `note` | `String` | `-` | Cột: `note`, `VARCHAR(255)` | Ghi chú giải trình chi tiết cách tính |
| `+ getInvoice(): Invoice` | `Invoice` | `+` | Method Getter | Lấy hóa đơn |
| `+ setInvoice(i: Invoice): void` | `void` | `+` | Method Setter | Gán hóa đơn |
| `+ getContractService(): ContractService` | `ContractService` | `+` | Method Getter | Lấy dịch vụ HĐ |
| `+ setContractService(cs: ContractService): void` | `void` | `+` | Method Setter | Gán dịch vụ HĐ |
| `+ getItemType(): InvoiceItemType` | `InvoiceItemType` | `+` | Method Getter | Lấy loại khoản mục |
| `+ setItemType(t: InvoiceItemType): void` | `void` | `+` | Method Setter | Gán loại khoản mục |
| `+ getItemName(): String` | `String` | `+` | Method Getter | Lấy tên khoản mục |
| `+ setItemName(n: String): void` | `void` | `+` | Method Setter | Gán tên khoản mục |
| `+ getPreviousIndex(): Integer` | `Integer` | `+` | Method Getter | Lấy số cũ |
| `+ setPreviousIndex(idx: Integer): void` | `void` | `+` | Method Setter | Gán số cũ |
| `+ getCurrentIndex(): Integer` | `Integer` | `+` | Method Getter | Lấy số mới |
| `+ setCurrentIndex(idx: Integer): void` | `void` | `+` | Method Setter | Gán số mới |
| `+ getQuantity(): Integer` | `Integer` | `+` | Method Getter | Lấy số lượng |
| `+ setQuantity(q: Integer): void` | `void` | `+` | Method Setter | Gán số lượng |
| `+ getUnitPrice(): Long` | `Long` | `+` | Method Getter | Lấy đơn giá |
| `+ setUnitPrice(p: Long): void` | `void` | `+` | Method Setter | Gán đơn giá |
| `+ getAmount(): Long` | `Long` | `+` | Method Getter | Lấy thành tiền |
| `+ setAmount(a: Long): void` | `void` | `+` | Method Setter | Gán thành tiền |
| `+ getNote(): String` | `String` | `+` | Method Getter | Lấy ghi chú |
| `+ setNote(n: String): void` | `void` | `+` | Method Setter | Gán ghi chú |

---

### 2.7. `Room` (Phòng trọ) & `RoomImage`
- **Package**: `com.doan.core.business.entity`
- **Stereotype**: `<<entity>>`, `@Table(name = "rooms")`
- **Kế thừa**: `BaseEntity`
- **Thuộc tính chính**:
  - `building`: `Building` (`@ManyToOne`, FK `building_id`, `nullable = false`)
  - `landlord`: `User` (`@ManyToOne`, FK `landlord_id`, `nullable = false`)
  - `name`: `String` (`VARCHAR(100)`, `nullable = false`)
  - `floor`: `Integer` (`INT`, `nullable = false`)
  - `area`: `BigDecimal` (`NUMERIC(6,2)`, `nullable = false`)
  - `listedPrice`: `Long` (`BIGINT`, `nullable = false`)
  - `maxCapacity`: `Integer` (`INT`, `nullable = false`, default = 2)
  - `currentOccupancy`: `Integer` (`INT`, `nullable = false`, default = 0)
  - `status`: `RoomStatus` (`VARCHAR(30)`, `@Enumerated(EnumType.STRING)`, `nullable = false`)
  - `amenitiesMask`: `Integer` (`INT`, cột nội bộ lưu bitmask tiện ích)
  - `images`: `List<RoomImage>` (`@OneToMany(mappedBy = "room", cascade = CascadeType.ALL)`)

### 2.8. `Building` (Tòa nhà / Dãy trọ)
- **Package**: `com.doan.core.business.entity`
- **Stereotype**: `<<entity>>`, `@Table(name = "buildings")`
- **Thuộc tính chính**:
  - `landlord`: `User` (`@ManyToOne`, FK `landlord_id`, `nullable = false`)
  - `name`: `String` (`VARCHAR(150)`, `nullable = false`)
  - `address`: `String` (`VARCHAR(255)`, `nullable = false`)
  - `province`: `String` (`VARCHAR(100)`)
  - `district`: `String` (`VARCHAR(100)`)
  - `ward`: `String` (`VARCHAR(100)`)
  - `totalFloors`: `Integer` (`INT`)
  - `rooms`: `List<Room>` (`@OneToMany(mappedBy = "building")`)

### 2.9. `Tenant` (Hồ sơ Khách thuê trọ)
- **Package**: `com.doan.core.business.entity`
- **Stereotype**: `<<entity>>`, `@Table(name = "tenants")`
- **Thuộc tính chính**:
  - `landlord`: `User` (`@ManyToOne`, FK `landlord_id`, `nullable = false`)
  - `user`: `User` (`@ManyToOne`, FK `user_id`, `nullable = true`)
  - `fullName`: `String` (`VARCHAR(150)`, `nullable = false`)
  - `phone`: `String` (`VARCHAR(20)`, `nullable = false`)
  - `idCardNumber`: `String` (`VARCHAR(20)`)
  - `linkStatus`: `TenantLinkStatus` (`VARCHAR(30)`, default = `NOT_LINKED`)
  - `contractTenants`: `List<ContractTenant>` (`@OneToMany(mappedBy = "tenant")`)

### 2.10. `UtilityService` (Danh mục Dịch vụ tiện ích chủ trọ)
- **Package**: `com.doan.core.business.entity`
- **Stereotype**: `<<entity>>`, `@Table(name = "utility_services")`
- **Thuộc tính chính**:
  - `landlord`: `User` (`@ManyToOne`, FK `landlord_id`, `nullable = false`)
  - `name`: `String` (`VARCHAR(100)`, `nullable = false`)
  - `unit`: `String` (`VARCHAR(30)`, `nullable = false`)
  - `unitPrice`: `Long` (`BIGINT`, `nullable = false`)
  - `billingMethod`: `BillingMethod` (`VARCHAR(30)`, `nullable = false`)

### 2.11. `User` (Người dùng tài khoản hệ thống)
- **Package**: `com.doan.core.business.entity`
- **Stereotype**: `<<entity>>`, `@Table(name = "users")`
- **Thuộc tính chính**:
  - `username`: `String` (`VARCHAR(50)`, unique)
  - `password`: `String` (`VARCHAR(255)`)
  - `email`: `String` (`VARCHAR(100)`, unique)
  - `fullName`: `String` (`VARCHAR(150)`)
  - `phone`: `String` (`VARCHAR(20)`)
  - `role`: `RoleType` (`VARCHAR(20)`)

### 2.12. `Notification` (Thông báo người dùng)
- **Package**: `com.doan.core.business.entity`
- **Stereotype**: `<<entity>>`, `@Table(name = "notifications")`
- **Thuộc tính chính**:
  - `user`: `User` (`@ManyToOne`, FK `user_id`, `nullable = false`)
  - `title`: `String` (`VARCHAR(200)`, `nullable = false`)
  - `content`: `String` (`TEXT`, `nullable = false`)
  - `notificationType`: `NotificationType` (`VARCHAR(50)`)
  - `relatedEntityType`: `String` (`VARCHAR(50)`)
  - `relatedEntityId`: `Long` (`BIGINT`)
  - `isRead`: `Boolean` (`BOOLEAN`, default = false)

---

## 3. ĐẶC TẢ CHI TIẾT CÁC KIỂU LIỆT KÊ (ENUMERATIONS)

| Tên Enum | Package | Giá trị Hằng số (Constants) | Ý nghĩa nghiệp vụ |
| :--- | :--- | :--- | :--- |
| **`ContractStatus`** | `...enums` | `ACTIVE`, `TERMINATED` | `ACTIVE`: Đang có hiệu lực; `TERMINATED`: Đã thanh lý kết thúc hợp đồng |
| **`InvoiceStatus`** | `...enums` | `DRAFT`, `UNPAID`, `PARTIALLY_PAID`, `PAID`, `OVERDUE`, `CANCELLED` | `DRAFT`: Bản nháp chưa gửi khách; `UNPAID`: Đã phát hành chưa thanh toán; `PARTIALLY_PAID`: Trả 1 phần; `PAID`: Đã tất toán; `OVERDUE`: Quá hạn thanh toán; `CANCELLED`: Đã hủy bỏ |
| **`BillingMethod`** | `...enums` | `METER_INDEX`<br>`FIXED_PER_ROOM`<br>`FIXED_PER_PERSON`<br>`FIXED_PER_UNIT` | **Công thức tính tiền**:<br>• `METER_INDEX`: `(currentIndex - previousIndex) * unitPrice`<br>• `FIXED_PER_ROOM`: `1 * unitPrice`<br>• `FIXED_PER_PERSON`: `currentOccupancy * unitPrice`<br>• `FIXED_PER_UNIT`: `quantity * unitPrice` |
| **`InvoiceItemType`** | `...enums` | `ROOM_RENT`, `SERVICE`, `SURCHARGE`, `DISCOUNT` | `ROOM_RENT`: Tiền thuê phòng cố định; `SERVICE`: Phí dịch vụ; `SURCHARGE`: Phụ thu phát sinh; `DISCOUNT`: Giảm giá trừ cước |
| **`AdjustmentType`** | `...enums` | `SURCHARGE`, `DISCOUNT` | Loại điều chỉnh khi lập/sửa hóa đơn (`SURCHARGE`: Cộng thêm, `DISCOUNT`: Trừ bớt) |
| **`RoomStatus`** | `...enums` | `AVAILABLE`, `OCCUPIED`, `UNDER_MAINTENANCE`, `STOPPED` | Trạng thái vật lý của phòng trọ |
| **`TenantLinkStatus`**| `...enums` | `NOT_LINKED`, `PENDING`, `LINKED` | Trạng thái liên kết tài khoản ứng dụng với hồ sơ khách |
| **`NotificationType`**| `...enums` | `INVOICE`, `CONTRACT`, `COMPLAINT`, `SYSTEM` | Phân loại thông báo hệ thống |

---

## 4. TỪ ĐIỂN DỮ LIỆU CÁC ĐỐI TƯỢNG TRUYỀN DỮ LIỆU (DTO DICTIONARY)

### 4.0. Lớp Cơ Sở Phân Trang & Sắp Xếp (`PagingRequest`)
- **Package**: `com.doan.core.common.data`
- **Mục đích**: Đóng gói các tham số phân trang (`page`, `size`) và sắp xếp (`sortBy`, `sortDirection`) dùng chung cho toàn bộ các API truy vấn danh sách. Tất cả các DTO lọc dữ liệu đều kế thừa từ lớp này.

```java
@Data
@Schema(description = "Tham số phân trang và sắp xếp cơ sở")
public class PagingRequest {
    private int page = 0;
    private int size = 10;
    private String sortBy = "id";
    private String sortDirection = "desc";

    public Pageable toPageable() {
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDirection) ? Sort.Direction.ASC : Sort.Direction.DESC;
        String prop = (sortBy != null && !sortBy.isBlank()) ? sortBy : "id";
        return PageRequest.of(Math.max(0, page), size > 0 ? size : 10, Sort.by(direction, prop));
    }
}
```

### 4.1. Nhóm DTO Hợp đồng

#### A0. `ContractFilterRequest` (Kế thừa `PagingRequest`)
```java
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "Bộ lọc và phân trang danh sách hợp đồng")
public class ContractFilterRequest extends PagingRequest {
    private Long buildingId;
    private ContractStatus status;
    private String keyword;

    @Override
    public Pageable toPageable() {
        Sort.Direction direction = "asc".equalsIgnoreCase(getSortDirection()) ? Sort.Direction.ASC : Sort.Direction.DESC;
        String sortProperty = switch (getSortBy() != null ? getSortBy().toLowerCase() : "id") {
            case "startdate" -> "startDate";
            case "enddate" -> "endDate";
            case "rentprice" -> "rentPrice";
            case "depositamount" -> "depositAmount";
            case "status" -> "status";
            default -> "id";
        };
        return PageRequest.of(Math.max(0, getPage()), getSize() > 0 ? getSize() : 10, Sort.by(direction, sortProperty));
    }
}
```

#### A. `ContractCreateRequest`
```java
public class ContractCreateRequest {
    @NotNull(message = "Vui lòng chọn phòng trọ")
    private Long roomId;
    
    @NotNull(message = "Vui lòng chọn người đại diện ký hợp đồng")
    private Long representativeTenantId;
    
    private Set<Long> tenantIds; // Danh sách người ở cùng
    
    @NotNull(message = "Vui lòng chọn ngày bắt đầu hợp đồng")
    private LocalDate startDate;
    
    @NotNull(message = "Vui lòng chọn ngày kết thúc hợp đồng")
    private LocalDate endDate;
    
    @NotNull(message = "Vui lòng nhập giá thuê phòng thỏa thuận")
    @Min(value = 0, message = "Giá thuê phòng không được là số âm")
    private Long rentPrice;
    
    @NotNull(message = "Vui lòng nhập tiền đặt cọc")
    @Min(value = 0, message = "Tiền cọc không được là số âm")
    private Long depositAmount;
    
    @Min(value = 1, message = "Ngày thu tiền phải từ 1 đến 31")
    @Max(value = 31, message = "Ngày thu tiền phải từ 1 đến 31")
    private Integer paymentCycleDay; // Mặc định 5
    
    private String termsAndConditions;
    
    @Valid
    private List<ContractServiceItemRequest> services;
}
```

#### B. `ContractServiceItemRequest`
```java
public class ContractServiceItemRequest {
    @NotNull(message = "Mã dịch vụ không được để trống")
    private Long serviceId;
    
    @Min(value = 0, message = "Chỉ số ban đầu không được âm")
    private Integer initialIndex; // Dành riêng cho dịch vụ METER_INDEX
}
```

#### C. `ContractUpdateRequest`
```java
public class ContractUpdateRequest {
    private LocalDate endDate; // Gia hạn hợp đồng
    
    @Min(value = 0, message = "Giá thuê không được âm")
    private Long rentPrice;
    
    @Min(value = 1) @Max(value = 31)
    private Integer paymentCycleDay;
    
    private String termsAndConditions;
}
```

#### D. `ContractTerminateRequest`
```java
public class ContractTerminateRequest {
    @Valid
    private List<MeterReadingItem> meterReadings; // Chỉ số chốt ngày trả phòng
    
    @Min(value = 0, message = "Chi phí hư hỏng không được âm")
    private Long damageCost;
    
    private String damageNote;
    
    public static class MeterReadingItem {
        @NotNull(message = "Mã dịch vụ hợp đồng không được trống")
        private Long contractServiceId;
        
        @NotNull(message = "Chỉ số chốt không được trống")
        @Min(value = 0, message = "Chỉ số chốt không được âm")
        private Integer finalIndex;
    }
}
```

#### E. `CheckoutCalculationResponse`
```java
public class CheckoutCalculationResponse {
    private Long initialDeposit;
    private Long totalUtilityCost;
    private List<ServiceSettlementItem> settlements;
    private Long damageCost;
    private String damageNote;
    private Long netRefundAmount; // = initialDeposit - totalUtilityCost - damageCost
    
    public static class ServiceSettlementItem {
        private Long contractServiceId;
        private String serviceName;
        private String unit;
        private Integer startIndex;
        private Integer endIndex;
        private Integer consumed;
        private Long unitPrice;
        private Long amount;
    }
}
```

#### F. `ContractResponse` (Strict OOP Composition)
```java
public class ContractResponse {
    private Long id;
    private RoomResponse room; // Nested Object
    private TenantResponse representativeTenant; // Nested Object
    private LocalDate startDate;
    private LocalDate endDate;
    private Long rentPrice;
    private Long depositAmount;
    private Integer paymentCycleDay;
    private Integer durationMonths;
    private Long depositRefundAmount;
    private ContractStatus status;
    private String pdfFileUrl;
    private String termsAndConditions;
    private List<ContractServiceResponse> services;
    private List<TenantResponse> tenants; // Toàn bộ khách đang ở
    private LocalDateTime createdAt;
    
    public static class ContractServiceResponse {
        private Long id;
        private Long serviceId;
        private String serviceName;
        private String unit;
        private Long appliedUnitPrice;
        private BillingMethod billingMethod;
        private Integer lastIndex;
    }
    
    public static ContractResponse fromEntity(Contract contract);
}
```

---

### 4.2. Nhóm DTO Hóa đơn

#### A0. `InvoiceFilterRequest` (Kế thừa `PagingRequest`)
```java
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "Bộ lọc và phân trang danh sách hóa đơn tháng")
public class InvoiceFilterRequest extends PagingRequest {
    private Long buildingId;
    private String billingPeriod;
    private InvoiceStatus status;
    private String keyword;

    @Override
    public Pageable toPageable() {
        Sort.Direction direction = "asc".equalsIgnoreCase(getSortDirection()) ? Sort.Direction.ASC : Sort.Direction.DESC;
        String sortProperty = switch (getSortBy() != null ? getSortBy().toLowerCase() : "id") {
            case "billingperiod" -> "billingPeriod";
            case "totalamount" -> "totalAmount";
            case "duedate" -> "dueDate";
            case "status" -> "status";
            default -> "id";
        };
        return PageRequest.of(Math.max(0, getPage()), getSize() > 0 ? getSize() : 10, Sort.by(direction, sortProperty));
    }
}
```

#### A. `CreateInvoiceRequest`
```java
public class CreateInvoiceRequest {
    @NotNull(message = "Vui lòng chọn hợp đồng thuê phòng")
    private Long contractId;
    
    @NotBlank(message = "Kỳ cước không được trống (Định dạng YYYY-MM)")
    @Pattern(regexp = "^\\d{4}-\\d{2}$", message = "Kỳ cước phải có định dạng YYYY-MM")
    private String billingPeriod;
    
    private LocalDate dueDate;
    private Boolean isDraft; // true: Lưu nháp; false: Phát hành chính thức
    
    @Valid
    private List<InvoiceItemRequest> items; // Chỉ số hoặc số lượng dịch vụ
    
    @Valid
    private List<InvoiceAdjustmentRequest> adjustments; // Phụ thu & giảm trừ
    
    public static class InvoiceItemRequest {
        @NotNull(message = "Vui lòng chỉ định contractServiceId")
        private Long contractServiceId;
        private Integer currentIndex; // Dành cho METER_INDEX
        private Integer quantity;     // Dành cho FIXED_PER_UNIT / FIXED_PER_PERSON
    }
    
    public static class InvoiceAdjustmentRequest {
        @NotNull(message = "Vui lòng chọn loại điều chỉnh")
        private AdjustmentType type; // SURCHARGE hoặc DISCOUNT
        
        @NotBlank(message = "Vui lòng nhập lý do điều chỉnh")
        private String reason;
        
        private Integer quantity;
        private Long unitPrice;
        private Long amount;
        private String note;
    }
}
```

#### B. `InvoiceUpdateRequest`
```java
public class InvoiceUpdateRequest {
    private LocalDate dueDate;
    
    @Valid
    private List<CreateInvoiceRequest.InvoiceItemRequest> items;
    
    @Valid
    private List<CreateInvoiceRequest.InvoiceAdjustmentRequest> adjustments;
}
```

#### C. `InvoiceCancelRequest`
```java
public class InvoiceCancelRequest {
    @NotBlank(message = "Vui lòng nhập lý do hủy hóa đơn")
    private String cancelReason;
}
```

#### D. `InvoicePaymentRequest`
```java
public class InvoicePaymentRequest {
    @NotNull(message = "Vui lòng nhập số tiền thanh toán")
    @Min(value = 1, message = "Số tiền thanh toán phải lớn hơn 0")
    private Long paymentAmount;
    
    private String paymentMethod; // TIEN_MAT, CHUYEN_KHOAN, VIETQR
}
```

#### E. `InvoiceResponse` (Strict OOP Composition)
```java
public class InvoiceResponse {
    private Long id;
    private ContractResponse contract; // Nested Object
    private RoomResponse room;         // Nested Object
    private String billingPeriod;
    private LocalDate dueDate;
    private Long roomPrice;
    private Long servicesAmount;
    private Long totalAmount;
    private Long paidAmount;
    private Long remainingAmount;      // = totalAmount - paidAmount
    private InvoiceStatus status;
    private String paymentMethod;
    private Instant paidAt;
    private String cancelReason;
    private List<InvoiceItemResponse> items;
    private LocalDateTime createdAt;
    
    public static class InvoiceItemResponse {
        private Long id;
        private Long contractServiceId;
        private InvoiceItemType itemType;
        private String itemName;
        private Integer previousIndex;
        private Integer currentIndex;
        private Integer quantity;
        private Long unitPrice;
        private Long amount;
        private String note;
    }
    
    public static InvoiceResponse fromEntity(Invoice invoice);
}
```

---

### 4.3. Nhóm DTO Phản hồi chuẩn & Bảo mật

#### A. `ErrorResponse` (Chuẩn hóa phản hồi lỗi tập trung)
```java
public class ErrorResponse {
    private String code;                   // Mã lỗi nghiệp vụ (từ ErrorCode)
    private String message;                // Thông điệp tiếng Việt thân thiện
    private String errorDesc;              // Chi tiết lỗi kỹ thuật
    private Map<String, String> errors;    // Chi tiết lỗi xác thực từng trường (@Valid)
    private LocalDateTime timestamp;       // Dấu thời gian phát sinh lỗi
    
    public ErrorResponse(String code, String message);
    public ErrorResponse(String code, String message, String errorDesc);
    public ErrorResponse(String code, String message, Map<String, String> errors);
}
```

#### B. `PageResponse<T>`
```java
public class PageResponse<T> {
    private List<T> items;
    private int page;            // 0-indexed
    private int size;
    private long totalElements;
    private int totalPages;
    private boolean last;
    
    public static <E, D> PageResponse<D> from(Page<D> pageResult);
}
```

#### C. `UserPrincipal`
```java
public class UserPrincipal implements UserDetails {
    private Long id;             // Định danh người dùng
    private String username;
    private String email;
    private String role;         // ROLE_LANDLORD, ROLE_TENANT, ROLE_ADMIN
    private String fullName;
    private Collection<? extends GrantedAuthority> authorities;
}
```

---

## 5. ĐẶC TẢ CHI TIẾT TẦNG TRUY XUẤT DỮ LIỆU (REPOSITORY LAYER)

### 5.1. `ContractRepository`
```java
@Repository
public interface ContractRepository extends JpaRepository<Contract, Long> {
    List<Contract> findByRoomId(Long roomId);
    
    Optional<Contract> findByRoomIdAndStatus(Long roomId, ContractStatus status);
    
    Optional<Contract> findByIdAndLandlordId(Long id, Long landlordId);
    
    @Query("SELECT DISTINCT c FROM Contract c " +
           "JOIN FETCH c.room r " +
           "LEFT JOIN FETCH r.building b " +
           "LEFT JOIN FETCH c.contractTenants ct " +
           "LEFT JOIN FETCH ct.tenant t " +
           "LEFT JOIN FETCH t.user u " +
           "WHERE c.id = :id AND c.landlord.id = :landlordId")
    Optional<Contract> findByIdAndLandlordIdWithDetails(@Param("id") Long id, @Param("landlordId") Long landlordId);
    
    boolean existsByRoomIdAndStatus(Long roomId, ContractStatus status);
    
    @Query(value = "SELECT DISTINCT c FROM Contract c " +
                  "JOIN FETCH c.room r " +
                  "LEFT JOIN FETCH r.building b " +
                  "LEFT JOIN FETCH c.contractTenants ct " +
                  "LEFT JOIN FETCH ct.tenant t " +
                  "WHERE c.landlord.id = :landlordId " +
                  "AND (:buildingId IS NULL OR (b IS NOT NULL AND b.id = :buildingId)) " +
                  "AND (:status IS NULL OR c.status = :status) " +
                  "AND (:keyword IS NULL OR :keyword = '' OR " +
                  "     LOWER(r.name) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
                  "     (b IS NOT NULL AND LOWER(b.name) LIKE LOWER(CONCAT('%', :keyword, '%'))) OR " +
                  "     (t IS NOT NULL AND (LOWER(t.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR t.phone LIKE CONCAT('%', :keyword, '%'))) OR " +
                  "     CONCAT('HD', c.id) LIKE CONCAT('%', :keyword, '%'))",
           countQuery = "SELECT COUNT(DISTINCT c) FROM Contract c " +
                        "JOIN c.room r " +
                        "LEFT JOIN r.building b " +
                        "LEFT JOIN c.contractTenants ct " +
                        "LEFT JOIN ct.tenant t " +
                        "WHERE c.landlord.id = :landlordId " +
                        "AND (:buildingId IS NULL OR (b IS NOT NULL AND b.id = :buildingId)) " +
                        "AND (:status IS NULL OR c.status = :status) " +
                        "AND (:keyword IS NULL OR :keyword = '' OR " +
                        "     LOWER(r.name) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
                        "     (b IS NOT NULL AND LOWER(b.name) LIKE LOWER(CONCAT('%', :keyword, '%'))) OR " +
                        "     (t IS NOT NULL AND (LOWER(t.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR t.phone LIKE CONCAT('%', :keyword, '%'))) OR " +
                        "     CONCAT('HD', c.id) LIKE CONCAT('%', :keyword, '%'))")
    Page<Contract> filterContracts(@Param("landlordId") Long landlordId,
                                  @Param("buildingId") Long buildingId,
                                  @Param("status") ContractStatus status,
                                  @Param("keyword") String keyword,
                                  Pageable pageable);
                                  
    @Query(value = "SELECT DISTINCT c FROM Contract c " +
                  "JOIN c.contractTenants ct " +
                  "JOIN ct.tenant tn " +
                  "JOIN FETCH c.room r " +
                  "LEFT JOIN FETCH r.building b " +
                  "LEFT JOIN FETCH c.landlord l " +
                  "WHERE tn.user.id = :userId " +
                  "AND (:status IS NULL OR c.status = :status) " +
                  "AND (:keyword IS NULL OR :keyword = '' OR " +
                  "     LOWER(r.name) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
                  "     (b IS NOT NULL AND LOWER(b.name) LIKE LOWER(CONCAT('%', :keyword, '%'))) OR " +
                  "     (l IS NOT NULL AND (LOWER(l.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR l.phone LIKE CONCAT('%', :keyword, '%'))) OR " +
                  "     CONCAT('HD', c.id) LIKE CONCAT('%', :keyword, '%'))",
           countQuery = "SELECT COUNT(DISTINCT c) FROM Contract c ...")
    Page<Contract> filterTenantContracts(@Param("userId") Long userId,
                                        @Param("status") ContractStatus status,
                                        @Param("keyword") String keyword,
                                        Pageable pageable);
}
```

### 5.2. `InvoiceRepository`
```java
@Repository
public interface InvoiceRepository extends JpaRepository<Invoice, Long> {
    Optional<Invoice> findByIdAndContractLandlordId(Long id, Long landlordId);
    
    boolean existsByContractIdAndBillingPeriodAndStatusNot(Long contractId, String billingPeriod, InvoiceStatus status);
    
    @Query(value = "SELECT DISTINCT i FROM Invoice i " +
           "JOIN FETCH i.contract c " +
           "JOIN FETCH c.room r " +
           "LEFT JOIN FETCH r.building b " +
           "LEFT JOIN c.contractTenants ct " +
           "LEFT JOIN ct.tenant t " +
           "WHERE c.landlord.id = :landlordId " +
           "AND (:buildingId IS NULL OR (b IS NOT NULL AND b.id = :buildingId)) " +
           "AND (:billingPeriod IS NULL OR i.billingPeriod = :billingPeriod) " +
           "AND (:status IS NULL OR i.status = :status) " +
           "AND (:keyword IS NULL OR :keyword = '' OR " +
           "     LOWER(r.name) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "     (b IS NOT NULL AND LOWER(b.name) LIKE LOWER(CONCAT('%', :keyword, '%'))) OR " +
           "     (t IS NOT NULL AND (LOWER(t.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR t.phone LIKE CONCAT('%', :keyword, '%'))) OR " +
           "     CONCAT('INV', i.id) LIKE CONCAT('%', :keyword, '%'))",
           countQuery = "SELECT COUNT(DISTINCT i) FROM Invoice i ...")
    Page<Invoice> filterInvoices(@Param("landlordId") Long landlordId,
                                 @Param("buildingId") Long buildingId,
                                 @Param("billingPeriod") String billingPeriod,
                                 @Param("status") InvoiceStatus status,
                                 @Param("keyword") String keyword,
                                 Pageable pageable);
                                 
    @Query("SELECT i FROM Invoice i WHERE i.contract.id = :contractId ORDER BY i.id DESC")
    List<Invoice> findLatestByContractId(@Param("contractId") Long contractId);
    
    long countByContractLandlordIdAndStatus(Long landlordId, InvoiceStatus status);
    
    @Query("SELECT COALESCE(SUM(i.paidAmount), 0) FROM Invoice i WHERE i.contract.landlord.id = :landlordId AND i.billingPeriod = :billingPeriod")
    Long sumRevenueByLandlordAndPeriod(@Param("landlordId") Long landlordId, @Param("billingPeriod") String billingPeriod);
}
```

### 5.3. `ContractTenantRepository`
```java
@Repository
public interface ContractTenantRepository extends JpaRepository<ContractTenant, Long> {
    List<ContractTenant> findByContractId(Long contractId);
    long countByContractId(Long contractId);
}
```

### 5.4. `ContractServiceRepository`
```java
@Repository
public interface ContractServiceRepository extends JpaRepository<ContractService, Long> {
    List<ContractService> findByContractId(Long contractId);
    boolean existsByServiceId(Long serviceId);
}
```

### 5.5. `InvoiceItemRepository`
```java
@Repository
public interface InvoiceItemRepository extends JpaRepository<InvoiceItem, Long> {
    void deleteByInvoiceId(Long invoiceId);
    List<InvoiceItem> findByInvoiceId(Long invoiceId);
}
```

---

## 6. ĐẶC TẢ CHI TIẾT TẦNG NGHIỆP VỤ (SERVICE LAYER & ALGORITHMS)

### 6.0. Tiện ích Bảo mật & Định danh Ngữ cảnh (`SecurityUtils`)

Nhằm đảm bảo tính đóng gói, tránh việc Controller phải nhận `UserPrincipal` rồi truyền thủ công `principal.getId()` xuống từng hàm của Service, hệ thống cung cấp lớp tiện ích `SecurityUtils` (`com.doan.core.common.security.SecurityUtils`). Mọi Service chủ trọ tự động giải mã và trích xuất định danh `landlordId` trực tiếp bên trong nội bộ thân hàm:

```java
public final class SecurityUtils {
    public static Long getCurrentUserId();
    public static UserPrincipal getCurrentUser();
}
```

- **Cơ chế**: Trích xuất `Authentication` từ `SecurityContextHolder.getContext().getAuthentication()`, ép kiểu về `UserPrincipal` đã được nạp bởi `JwtAuthenticationFilter` để lấy `getId()`.
- **An toàn**: Nếu không tìm thấy thông tin phiên đăng nhập hợp lệ, lập tức ném `BaseException(ErrorCode.UNAUTHORIZED, "Người dùng chưa đăng nhập hoặc phiên xác thực không hợp lệ")`.

---

### 6.1. `LandlordContractService` & `LandlordContractServiceImpl`

```java
public interface LandlordContractService {
    PageResponse<ContractResponse> getContracts(ContractFilterRequest filter);
            
    ContractResponse getContractById(Long contractId);
    
    ContractResponse createContract(ContractCreateRequest request);
    
    ContractResponse updateContract(Long contractId, ContractUpdateRequest request);
    
    CheckoutCalculationResponse terminateContract(Long contractId, ContractTerminateRequest request);
}
```

> **Ghi chú**: Trong `LandlordContractServiceImpl`, biến `Long landlordId = SecurityUtils.getCurrentUserId();` được gọi trực tiếp ngay đầu mỗi phương thức nghiệp vụ để đảm bảo dữ liệu luôn được cô lập theo đúng quyền của chủ trọ hiện tại.

#### Các Phương thức Private Helper trong `LandlordContractServiceImpl`:
1. `private List<Tenant> validateAndGetTenants(Long landlordId, Room room, ContractCreateRequest request)`
   - Gom `representativeTenantId` và `tenantIds` vào `Set<Long> allTenantIds`.
   - Kiểm tra `allTenantIds.size() <= room.getMaxCapacity()`. Nếu vượt quá $\to$ ném `BaseException(ErrorCode.BAD_REQUEST, "Số lượng khách thuê vượt quá sức chứa tối đa của phòng")`.
   - Gọi `tenantRepository.findAllByIdsAndLandlordId(allTenantIds, landlordId)`. Nếu kích thước không khớp $\to$ ném `BaseException(ErrorCode.TENANT_NOT_FOUND)`.
2. `private List<ContractTenant> linkTenantsToContract(Contract contract, List<Tenant> tenants, Long representativeTenantId)`
   - Duyệt qua từng `Tenant`, tạo `ContractTenant` với cờ `isRepresentative = tenant.getId().equals(representativeTenantId)`.
   - Lưu batch bằng `contractTenantRepository.saveAll(ctList)`.
3. `private List<ContractService> attachServicesToContract(Long landlordId, Contract contract, List<ContractServiceItemRequest> serviceRequests)`
   - Nạp các `UtilityService` gốc qua `utilityServiceRepository.findAllByIdInAndLandlordId(...)`.
   - Với mỗi dịch vụ, tạo bản chụp `ContractService` lưu: `serviceName`, `unit`, `appliedUnitPrice`, `billingMethod`.
   - Nếu `billingMethod == BillingMethod.METER_INDEX` $\to$ nạp `initialIndex` (mặc định 0).
   - Lưu batch bằng `contractServiceRepository.saveAll(csList)`.
4. `private void updateRoomOccupancy(Room room, int occupancy)`
   - Gán `room.setStatus(RoomStatus.OCCUPIED)`.
   - Gán `room.setCurrentOccupancy(occupancy)`.
   - Lưu `roomRepository.save(room)`.

---

### 6.2. `LandlordInvoiceService` & `LandlordInvoiceServiceImpl`

```java
public interface LandlordInvoiceService {
    PageResponse<InvoiceResponse> getInvoices(InvoiceFilterRequest filter);
            
    InvoiceResponse getInvoiceById(Long invoiceId);
    
    InvoiceResponse createInvoice(CreateInvoiceRequest request);
    
    InvoiceResponse updateInvoice(Long invoiceId, InvoiceUpdateRequest request);
    
    InvoiceResponse publishInvoice(Long invoiceId);
    
    InvoiceResponse cancelInvoice(Long invoiceId, InvoiceCancelRequest request);
    
    InvoiceResponse confirmPayment(Long invoiceId, InvoicePaymentRequest request);
}
```

> **Ghi chú**: Tương tự, trong `LandlordInvoiceServiceImpl`, biến `Long landlordId = SecurityUtils.getCurrentUserId();` được gọi trực tiếp ngay đầu mỗi phương thức nghiệp vụ để truy vấn và kiểm tra quyền sở hữu hóa đơn theo `contract.landlord.id`.

#### Thuật toán Chi tiết Lập Hóa Đơn (`createInvoice`):
1. **Xác thực Hợp đồng**: Phân giải `contractRepository.findByIdAndLandlordIdWithDetails`. Yêu cầu `contract.getStatus() == ContractStatus.ACTIVE`.
2. **Kiểm tra trùng lặp kỳ cước**: Gọi `invoiceRepository.existsByContractIdAndBillingPeriodAndStatusNot(..., InvoiceStatus.CANCELLED)`. Nếu tồn tại $\to$ ném `INVOICE_ALREADY_EXISTS`.
3. **Thêm mục Tiền phòng cố định**:
   - `InvoiceItem(itemType=ROOM_RENT, itemName="Tiền thuê phòng " + room.getName(), quantity=1, unitPrice=rentPrice, amount=rentPrice)`.
4. **Xử lý danh sách dịch vụ theo `BillingMethod`**:
   - Nạp Map các dịch vụ từ `ContractService`.
   - **`METER_INDEX`**: Lấy `pIdx = cs.getLastIndex()`, `cIdx = req.getCurrentIndex()`. Kiểm tra `cIdx >= pIdx`. Sản lượng `qty = cIdx - pIdx`. Thành tiền `amount = qty * appliedUnitPrice`. Cập nhật `cs.setLastIndex(cIdx)`.
   - **`FIXED_PER_PERSON`**: Số người `qty = tenantRepository.countByContractId(contract.getId())`. Thành tiền `amount = qty * appliedUnitPrice`.
   - **`FIXED_PER_ROOM`**: `qty = 1`. Thành tiền `amount = appliedUnitPrice`.
   - **`FIXED_PER_UNIT`**: `qty = req.getQuantity()`. Thành tiền `amount = qty * appliedUnitPrice`.
5. **Xử lý Phụ thu & Giảm trừ (`Adjustments`)**:
   - `SURCHARGE`: `adjustmentTotal += (qty * unitPrice)`.
   - `DISCOUNT`: `adjustmentTotal -= (qty * unitPrice)`.
6. **Tổng kết và Trạng thái**:
   - `totalAmount = max(0, rentPrice + servicesAmount + adjustmentTotal)`.
   - Nếu `request.getIsDraft() == true` $\to$ `status = DRAFT`; ngược lại $\to$ `status = UNPAID` và bắn `Notification` cho khách đại diện.

#### Thuật toán Hủy Hóa Đơn và Rollback Công tơ (`cancelInvoice`):
1. Kiểm tra hóa đơn không ở trạng thái `PAID` hoặc `CANCELLED`.
2. Duyệt qua toàn bộ `InvoiceItem` của hóa đơn: Nếu dòng cước là dịch vụ có `billingMethod == METER_INDEX` và có lưu `previousIndex`:
   - Gán ngược lại: `contractService.setLastIndex(item.getPreviousIndex())`.
   - Lưu `contractServiceRepository.save(contractService)`.
3. Đổi trạng thái hóa đơn sang `CANCELLED`, lưu `cancelReason`.

---

## 7. ĐẶC TẢ CHI TIẾT TẦNG ĐIỀU KHIỂN (REST CONTROLLER LAYER)

### 7.1. `LandlordContractController`
- **Base URL**: `/api/v1/landlord/contracts`
- **Security**: `@PreAuthorize("hasAnyRole('LANDLORD', 'ADMIN')")`, `@SecurityRequirement(name = "BearerAuth")`

| HTTP Method & Endpoint | Tham số đầu vào (Full Parameters & Annotations) | Kiểu trả về chuẩn | Ý nghĩa nghiệp vụ |
| :--- | :--- | :--- | :--- |
| `GET /api/v1/landlord/contracts` | `@ModelAttribute ContractFilterRequest filter` | `ResponseEntity<PageResponse<ContractResponse>>` | UC 18: Lấy danh sách hợp đồng phân trang & lọc |
| `GET /api/v1/landlord/contracts/{id}` | `@PathVariable Long id` | `ResponseEntity<ContractResponse>` | Xem chi tiết hợp đồng theo ID |
| `POST /api/v1/landlord/contracts` | `@Valid @RequestBody ContractCreateRequest request` | `ResponseEntity<ContractResponse>` | UC 19: Tạo hợp đồng thuê phòng mới |
| `PUT /api/v1/landlord/contracts/{id}` | `@PathVariable Long id`<br>`@Valid @RequestBody ContractUpdateRequest request` | `ResponseEntity<ContractResponse>` | UC 20: Gia hạn hoặc cập nhật điều khoản HĐ |
| `POST /api/v1/landlord/contracts/{id}/terminate` | `@PathVariable Long id`<br>`@Valid @RequestBody ContractTerminateRequest request` | `ResponseEntity<CheckoutCalculationResponse>` | UC 21: Thanh lý hợp đồng & nghiệm thu trả phòng |

---

### 7.2. `LandlordInvoiceController`
- **Base URL**: `/api/v1/landlord/invoices`
- **Security**: `@PreAuthorize("hasAnyRole('LANDLORD', 'ADMIN')")`, `@SecurityRequirement(name = "BearerAuth")`

| HTTP Method & Endpoint | Tham số đầu vào (Full Parameters & Annotations) | Kiểu trả về chuẩn | Ý nghĩa nghiệp vụ |
| :--- | :--- | :--- | :--- |
| `GET /api/v1/landlord/invoices` | `@ModelAttribute InvoiceFilterRequest filter` | `ResponseEntity<PageResponse<InvoiceResponse>>` | UC 22: Lấy danh sách hóa đơn tháng |
| `GET /api/v1/landlord/invoices/{id}` | `@PathVariable Long id` | `ResponseEntity<InvoiceResponse>` | Xem chi tiết bảng chiết tính hóa đơn |
| `POST /api/v1/landlord/invoices` | `@Valid @RequestBody CreateInvoiceRequest request` | `ResponseEntity<InvoiceResponse>` | UC 23: Nhập chỉ số công tơ và xuất hóa đơn |
| `PUT /api/v1/landlord/invoices/{id}` | `@PathVariable Long id`<br>`@Valid @RequestBody InvoiceUpdateRequest request` | `ResponseEntity<InvoiceResponse>` | UC 24: Điều chỉnh hóa đơn chưa thanh toán |
| `PUT /api/v1/landlord/invoices/{id}/publish` | `@PathVariable Long id` | `ResponseEntity<InvoiceResponse>` | Ban hành hóa đơn chính thức từ bản nháp |
| `POST /api/v1/landlord/invoices/{id}/cancel` | `@PathVariable Long id`<br>`@Valid @RequestBody InvoiceCancelRequest request` | `ResponseEntity<InvoiceResponse>` | UC 25: Hủy hóa đơn lập sai kèm lý do |
| `POST /api/v1/landlord/invoices/{id}/payment` | `@PathVariable Long id`<br>`@Valid @RequestBody InvoicePaymentRequest request` | `ResponseEntity<InvoiceResponse>` | UC 26: Xác nhận thu tiền và gạch nợ hóa đơn |

---

### 7.3. `TenantRoomController`
- **Base URL**: `/api/v1/tenant`
- **Security**: `@PreAuthorize("isAuthenticated()")`, `@SecurityRequirement(name = "BearerAuth")`

| HTTP Method & Endpoint | Tham số đầu vào (Full Parameters & Annotations) | Kiểu trả về chuẩn | Ý nghĩa nghiệp vụ |
| :--- | :--- | :--- | :--- |
| `GET /api/v1/tenant/my-contracts` | `@ModelAttribute TenantContractFilterRequest filter` | `ResponseEntity<PageResponse<TenantContractHistoryResponse>>` | Người thuê tra cứu lịch sử hợp đồng |
| `GET /api/v1/tenant/my-invoices` | `@ModelAttribute TenantInvoiceFilterRequest filter` | `ResponseEntity<PageResponse<InvoiceResponse>>` | UC 17: Người thuê xem danh sách hóa đơn |
| `GET /api/v1/tenant/my-invoices/{id}/qr-payment` | `@PathVariable Long id` | `ResponseEntity<VietQRPaymentResponse>` | Lấy dữ liệu mã VietQR thanh toán tự động |

---

## 8. MÔ HÌNH PHÂN TÍCH LỚP BOUNDARY - CONTROL - ENTITY (BCE MODEL)

Trong thiết kế hướng đối tượng nâng cao phục vụ đồ án tốt nghiệp, kiến trúc BCE phân tách rõ rệt 3 nhóm đối tượng:

```
┌─────────────────────────────────┐       ┌───────────────────────────────────┐       ┌───────────────────────────────┐
│     BOUNDARY (Giao diện API)     │       │     CONTROL (Điều phối xử lý)     │       │     ENTITY (Thực thể dữ liệu)  │
├─────────────────────────────────┤       ├───────────────────────────────────┤       ├───────────────────────────────┤
│ «boundary»                      │       │ «control»                         │       │ «entity»                      │
│ LandlordContractController      │──────>│ LandlordContractServiceImpl       │──────>│ Contract                      │
│                                 │       │                                   │       │ ContractTenant                │
│ «boundary»                      │       │ «control»                         │       │ ContractService               │
│ LandlordInvoiceController       │──────>│ LandlordInvoiceServiceImpl        │──────>│ Invoice                       │
│                                 │       │                                   │       │ InvoiceItem                   │
│ «boundary»                      │       │ «control»                         │       │ Room                          │
│ TenantRoomController            │──────>│ TenantRoomServiceImpl             │──────>│ Tenant                        │
└─────────────────────────────────┘       └───────────────────────────────────┘       └───────────────────────────────┘
```

- **Boundary Classes**: Tiếp nhận thông điệp từ tác nhân (Landlord, Tenant), xác thực cú pháp token/request và trả kết quả.
- **Control Classes**: Đóng gói các quy tắc nghiệp vụ, điều phối giao tác cơ sở dữ liệu (`@Transactional`), tính toán chiết tính và gửi thông báo.
- **Entity Classes**: Chứa dữ liệu nghiệp vụ thuần túy và trạng thái tồn tại bền vững trong cơ sở dữ liệu.

---

## 9. BIỂU ĐỒ CHUYỂN TRẠNG THÁI (UML STATE MACHINE DIAGRAMS)

### 9.1. Vòng đời Hợp đồng (`Contract Lifecycle`)

```mermaid
stateDiagram-v2
    [*] --> ACTIVE : Tạo mới hợp đồng thành công (createContract)\n[Phòng chuyển sang OCCUPIED]
    ACTIVE --> ACTIVE : Cập nhật gia hạn thời hạn / điều khoản (updateContract)
    ACTIVE --> TERMINATED : Thanh lý hợp đồng (terminateContract)\n[Nghiệm thu điện nước, trừ tiền hư hỏng, hoàn cọc]\n[Phòng chuyển về AVAILABLE, occupancy = 0]
    TERMINATED --> [*]
```

### 9.2. Vòng đời Hóa đơn (`Invoice Lifecycle`)

```mermaid
stateDiagram-v2
    [*] --> DRAFT : Lưu nháp hóa đơn (createInvoice với isDraft=true)
    [*] --> UNPAID : Phát hành hóa đơn trực tiếp (createInvoice với isDraft=false)\n[Gửi Notification cho khách]
    DRAFT --> UNPAID : Ban hành chính thức (publishInvoice)\n[Kiểm tra đủ chỉ số công tơ, gửi Notification]
    DRAFT --> CANCELLED : Hủy hóa đơn nháp (cancelInvoice)
    
    UNPAID --> PARTIALLY_PAID : Thanh toán một phần (confirmPayment với paymentAmount < totalAmount)
    UNPAID --> PAID : Thanh toán đủ 100% (confirmPayment với paymentAmount == totalAmount)\n[Ghi nhận paidAt = now()]
    UNPAID --> OVERDUE : Quá hạn dueDate mà chưa thanh toán đủ
    UNPAID --> CANCELLED : Hủy hóa đơn (cancelInvoice)\n[Rollback chỉ số lastIndex về previousIndex]
    
    PARTIALLY_PAID --> PAID : Thu hết số nợ còn lại (confirmPayment)\n[Ghi nhận paidAt = now()]
    PARTIALLY_PAID --> OVERDUE : Quá hạn dueDate
    
    OVERDUE --> PARTIALLY_PAID : Thanh toán một phần
    OVERDUE --> PAID : Thanh toán đủ toàn bộ
    
    PAID --> [*]
    CANCELLED --> [*]
```

---

## 10. BIỂU ĐỒ TUẦN TỰ (UML SEQUENCE DIAGRAMS)

### 10.1. Luồng Tạo Hợp đồng mới (`createContract`)

```mermaid
sequenceDiagram
    autonumber
    actor L as Chủ trọ (Landlord)
    participant C as LandlordContractController
    participant S as LandlordContractServiceImpl
    participant SEC as SecurityUtils
    participant RR as RoomRepository
    participant TR as TenantRepository
    participant CR as ContractRepository
    participant CTR as ContractTenantRepository
    participant CSR as ContractServiceRepository
    
    L->>C: POST /api/v1/landlord/contracts (ContractCreateRequest)
    activate C
    C->>S: createContract(request)
    activate S
    
    S->>SEC: getCurrentUserId()
    SEC-->>S: landlordId
    
    S->>RR: findByIdAndBuildingLandlordId(roomId, landlordId)
    RR-->>S: Room (status = AVAILABLE)
    
    S->>S: validateAndGetTenants(room, request)
    S->>TR: findAllByIdsAndLandlordId(tenantIds, landlordId)
    TR-->>S: List<Tenant>
    
    S->>CR: save(Contract.builder().status(ACTIVE)...)
    CR-->>S: savedContract
    
    S->>CTR: saveAll(ContractTenants)
    CTR-->>S: savedContractTenants
    
    S->>CSR: saveAll(ContractServices: snapshots)
    CSR-->>S: savedContractServices
    
    S->>RR: save(room.setStatus(OCCUPIED), currentOccupancy)
    RR-->>S: updatedRoom
    
    S-->>C: ContractResponse.fromEntity(savedContract)
    deactivate S
    C-->>L: 200 OK (ContractResponse)
    deactivate C
```

### 10.2. Luồng Lập Hóa đơn hàng tháng (`createInvoice`)

```mermaid
sequenceDiagram
    autonumber
    actor L as Chủ trọ (Landlord)
    participant C as LandlordInvoiceController
    participant S as LandlordInvoiceServiceImpl
    participant SEC as SecurityUtils
    participant CR as ContractRepository
    participant IR as InvoiceRepository
    participant CSR as ContractServiceRepository
    participant IIR as InvoiceItemRepository
    participant NR as NotificationRepository
    
    L->>C: POST /api/v1/landlord/invoices (CreateInvoiceRequest)
    activate C
    C->>S: createInvoice(request)
    activate S
    
    S->>SEC: getCurrentUserId()
    SEC-->>S: landlordId
    
    S->>CR: findByIdAndLandlordIdWithDetails(contractId, landlordId)
    CR-->>S: Contract (room, tenants, services)
    
    S->>IR: existsByContractIdAndBillingPeriodAndStatusNot(...)
    IR-->>S: false (chưa tồn tại)
    
    S->>S: Thêm dòng cước ROOM_RENT (rentPrice)
    S->>S: Tính toán cước theo 4 BillingMethod (METER_INDEX, FIXED_PER_PERSON...)
    S->>CSR: saveAll(updatedMeterServices: cập nhật lastIndex mới)
    CSR-->>S: ok
    
    S->>S: Tính toán phụ thu SURCHARGE và giảm giá DISCOUNT
    S->>IR: save(Invoice.builder().totalAmount()...)
    IR-->>S: savedInvoice
    
    S->>IIR: saveAll(InvoiceItems)
    IIR-->>S: ok
    
    alt Nếu không phải DRAFT
        S->>NR: save(Notification cho khách đại diện)
    end
    
    S-->>C: InvoiceResponse.fromEntity(savedInvoice)
    deactivate S
    C-->>L: 200 OK (InvoiceResponse)
    deactivate C
```

---

## 11. DANH SÁCH MÃ LỖI VÀ MÔ HÌNH NGOẠI LỆ (ERROR CODES & EXCEPTION HIERARCHY)

### 11.1. Cấu trúc Lớp Ngoại Lệ (Exception Hierarchy)
```
java.lang.RuntimeException
       │
       └── com.doan.core.common.exception.BaseException
               - errorCode: ErrorCode
               - customMessage: String
```

### 11.2. Bảng Mã Lỗi Nghiệp Vụ Liên Quan
| Mã lỗi Enum | HTTP Code | Mã Code JSON | Thông điệp mặc định |
| :--- | :---: | :---: | :--- |
| `CONTRACT_NOT_FOUND` | 404 | `CT01` | Hợp đồng không tồn tại hoặc không thuộc quyền quản lý |
| `INVALID_CONTRACT_DATES` | 400 | `CT02` | Ngày kết thúc hợp đồng phải sau ngày bắt đầu |
| `ROOM_NOT_AVAILABLE` | 400 | `CT03` | Phòng này hiện không ở trạng thái sẵn sàng để cho thuê |
| `CONTRACT_ALREADY_TERMINATED` | 400 | `CT04` | Hợp đồng này đã được thanh lý trước đó |
| `TENANT_NOT_FOUND` | 404 | `TN01` | Khách thuê không tồn tại hoặc không thuộc quyền quản lý |
| `INVOICE_NOT_FOUND` | 404 | `IV01` | Hóa đơn không tồn tại hoặc không thuộc quyền quản lý |
| `INVOICE_ALREADY_EXISTS` | 400 | `IV02` | Hóa đơn kỳ cước này đã được lập cho hợp đồng |
| `INVOICE_ALREADY_PAID` | 400 | `IV03` | Hóa đơn đã được thanh toán, không thể thao tác |
| `INVALID_METER_READING` | 400 | `IV04` | Chỉ số công tơ mới không được nhỏ hơn chỉ số chốt kỳ trước |
| `BAD_REQUEST` | 400 | `400` | Dữ liệu yêu cầu không hợp lệ |

---

## 12. HỆ THỐNG MÃ NGUỒN BIỂU ĐỒ LỚP PLANTUML CHI TIẾT TUYỆT ĐỐI

> **LƯU Ý QUAN TRỌNG KHI VẼ UML**: Toàn bộ mã nguồn dưới đây đã được chuẩn hóa 100% không dùng bất kỳ dấu ba chấm `...` nào, tất cả method signatures đều hiển thị tên tham số, kiểu dữ liệu tham số và kiểu trả về đầy đủ.

### 12.1. Sơ đồ 1: Thực thể Dữ liệu và Bản số (Complete Domain Entity Diagram)

```plantuml
@startuml
title Biểu đồ Thực thể Dữ liệu Miền (Complete Domain Entity Diagram) - Phân hệ Hợp đồng & Hóa đơn Roomi
skinparam classAttributeIconSize 0
skinparam monochrome false
skinparam roundcorner 8
skinparam linetype ortho

abstract class BaseEntity {
    # id: Long
    # createdAt: LocalDateTime
    # updatedAt: LocalDateTime
    + getId(): Long
    + setId(id: Long): void
    + getCreatedAt(): LocalDateTime
    + setCreatedAt(createdAt: LocalDateTime): void
    + getUpdatedAt(): LocalDateTime
    + setUpdatedAt(updatedAt: LocalDateTime): void
}

class Contract {
    - room: Room
    - landlord: User
    - startDate: LocalDate
    - endDate: LocalDate
    - rentPrice: Long
    - depositAmount: Long
    - paymentCycleDay: Integer
    - depositRefundAmount: Long
    - status: ContractStatus
    - pdfFileUrl: String
    - termsAndConditions: String
    - contractServices: List<ContractService>
    - contractTenants: List<ContractTenant>
    + getRoom(): Room
    + setRoom(room: Room): void
    + getLandlord(): User
    + setLandlord(landlord: User): void
    + getStartDate(): LocalDate
    + setStartDate(startDate: LocalDate): void
    + getEndDate(): LocalDate
    + setEndDate(endDate: LocalDate): void
    + getRentPrice(): Long
    + setRentPrice(rentPrice: Long): void
    + getDepositAmount(): Long
    + setDepositAmount(depositAmount: Long): void
    + getPaymentCycleDay(): Integer
    + setPaymentCycleDay(paymentCycleDay: Integer): void
    + getDepositRefundAmount(): Long
    + setDepositRefundAmount(depositRefundAmount: Long): void
    + getStatus(): ContractStatus
    + setStatus(status: ContractStatus): void
    + getPdfFileUrl(): String
    + setPdfFileUrl(pdfFileUrl: String): void
    + getTermsAndConditions(): String
    + setTermsAndConditions(termsAndConditions: String): void
    + getContractServices(): List<ContractService>
    + setContractServices(contractServices: List<ContractService>): void
    + getContractTenants(): List<ContractTenant>
    + setContractTenants(contractTenants: List<ContractTenant>): void
}

class ContractTenant {
    - contract: Contract
    - tenant: Tenant
    - isRepresentative: Boolean
    + getContract(): Contract
    + setContract(contract: Contract): void
    + getTenant(): Tenant
    + setTenant(tenant: Tenant): void
    + getIsRepresentative(): Boolean
    + setIsRepresentative(isRepresentative: Boolean): void
}

class ContractService {
    - contract: Contract
    - service: UtilityService
    - serviceName: String
    - unit: String
    - appliedUnitPrice: Long
    - billingMethod: BillingMethod
    - lastIndex: Integer
    + getContract(): Contract
    + setContract(contract: Contract): void
    + getService(): UtilityService
    + setService(service: UtilityService): void
    + getServiceName(): String
    + setServiceName(serviceName: String): void
    + getUnit(): String
    + setUnit(unit: String): void
    + getAppliedUnitPrice(): Long
    + setAppliedUnitPrice(appliedUnitPrice: Long): void
    + getBillingMethod(): BillingMethod
    + setBillingMethod(billingMethod: BillingMethod): void
    + getLastIndex(): Integer
    + setLastIndex(lastIndex: Integer): void
}

class Invoice {
    - contract: Contract
    - billingPeriod: String
    - dueDate: LocalDate
    - roomPrice: Long
    - servicesAmount: Long
    - totalAmount: Long
    - paidAmount: Long
    - status: InvoiceStatus
    - paymentMethod: String
    - paidAt: Instant
    - cancelReason: String
    - items: List<InvoiceItem>
    + getContract(): Contract
    + setContract(contract: Contract): void
    + getBillingPeriod(): String
    + setBillingPeriod(billingPeriod: String): void
    + getDueDate(): LocalDate
    + setDueDate(dueDate: LocalDate): void
    + getRoomPrice(): Long
    + setRoomPrice(roomPrice: Long): void
    + getServicesAmount(): Long
    + setServicesAmount(servicesAmount: Long): void
    + getTotalAmount(): Long
    + setTotalAmount(totalAmount: Long): void
    + getPaidAmount(): Long
    + setPaidAmount(paidAmount: Long): void
    + getStatus(): InvoiceStatus
    + setStatus(status: InvoiceStatus): void
    + getPaymentMethod(): String
    + setPaymentMethod(paymentMethod: String): void
    + getPaidAt(): Instant
    + setPaidAt(paidAt: Instant): void
    + getCancelReason(): String
    + setCancelReason(cancelReason: String): void
    + getItems(): List<InvoiceItem>
    + setItems(items: List<InvoiceItem>): void
}

class InvoiceItem {
    - invoice: Invoice
    - contractService: ContractService
    - itemType: InvoiceItemType
    - itemName: String
    - previousIndex: Integer
    - currentIndex: Integer
    - quantity: Integer
    - unitPrice: Long
    - amount: Long
    - note: String
    + getInvoice(): Invoice
    + setInvoice(invoice: Invoice): void
    + getContractService(): ContractService
    + setContractService(contractService: ContractService): void
    + getItemType(): InvoiceItemType
    + setItemType(itemType: InvoiceItemType): void
    + getItemName(): String
    + setItemName(itemName: String): void
    + getPreviousIndex(): Integer
    + setPreviousIndex(previousIndex: Integer): void
    + getCurrentIndex(): Integer
    + setCurrentIndex(currentIndex: Integer): void
    + getQuantity(): Integer
    + setQuantity(quantity: Integer): void
    + getUnitPrice(): Long
    + setUnitPrice(unitPrice: Long): void
    + getAmount(): Long
    + setAmount(amount: Long): void
    + getNote(): String
    + setNote(note: String): void
}

class Room {
    - building: Building
    - landlord: User
    - name: String
    - floor: Integer
    - area: BigDecimal
    - listedPrice: Long
    - maxCapacity: Integer
    - currentOccupancy: Integer
    - status: RoomStatus
    - amenitiesMask: Integer
    + getBuilding(): Building
    + getLandlord(): User
    + getName(): String
    + getMaxCapacity(): Integer
    + getCurrentOccupancy(): Integer
    + setCurrentOccupancy(currentOccupancy: Integer): void
    + getStatus(): RoomStatus
    + setStatus(status: RoomStatus): void
}

class Tenant {
    - landlord: User
    - user: User
    - fullName: String
    - phone: String
    - idCardNumber: String
    - linkStatus: TenantLinkStatus
    + getLandlord(): User
    + getUser(): User
    + getFullName(): String
    + getPhone(): String
    + getIdCardNumber(): String
    + getLinkStatus(): TenantLinkStatus
}

class UtilityService {
    - landlord: User
    - name: String
    - unit: String
    - unitPrice: Long
    - billingMethod: BillingMethod
    + getLandlord(): User
    + getName(): String
    + getUnit(): String
    + getUnitPrice(): Long
    + getBillingMethod(): BillingMethod
}

BaseEntity <|-- Contract
BaseEntity <|-- ContractTenant
BaseEntity <|-- ContractService
BaseEntity <|-- Invoice
BaseEntity <|-- InvoiceItem
BaseEntity <|-- Room
BaseEntity <|-- Tenant
BaseEntity <|-- UtilityService

Contract "1" *-- "1..*" ContractTenant : manages >
ContractTenant "*" --> "1" Tenant : identifies >
Contract "1" *-- "0..*" ContractService : captures >
ContractService "*" --> "0..1" UtilityService : originates from >

Contract "*" o-- "1" Room : leases >
Invoice "*" o-- "1" Contract : bills for >
Invoice "1" *-- "1..*" InvoiceItem : contains >
InvoiceItem "*" --> "0..1" ContractService : references >
@enduml
```

---

### 12.2. Sơ đồ 2: Phân hệ Quản lý Hợp đồng (Contract Subsystem Class Diagram)

```plantuml
@startuml
title Phân hệ Quản lý Hợp đồng (Contract Subsystem Detailed Class Diagram)
skinparam classAttributeIconSize 0
skinparam monochrome false
skinparam roundcorner 8

package "Presentation Layer" {
    class LandlordContractController <<RestController>> {
        - contractService: LandlordContractService
        + getContracts(filter: ContractFilterRequest): ResponseEntity<PageResponse<ContractResponse>>
        + getContractById(id: Long): ResponseEntity<ContractResponse>
        + createContract(request: ContractCreateRequest): ResponseEntity<ContractResponse>
        + updateContract(id: Long, request: ContractUpdateRequest): ResponseEntity<ContractResponse>
        + terminateContract(id: Long, request: ContractTerminateRequest): ResponseEntity<CheckoutCalculationResponse>
    }
}

package "Business Logic Layer" {
    class SecurityUtils <<utility>> {
        - SecurityUtils()
        + {static} getCurrentUserId(): Long
        + {static} getCurrentUser(): UserPrincipal
    }

    interface LandlordContractService <<Service>> {
        + getContracts(filter: ContractFilterRequest): PageResponse<ContractResponse>
        + getContractById(contractId: Long): ContractResponse
        + createContract(request: ContractCreateRequest): ContractResponse
        + updateContract(contractId: Long, request: ContractUpdateRequest): ContractResponse
        + terminateContract(contractId: Long, request: ContractTerminateRequest): CheckoutCalculationResponse
    }

    class LandlordContractServiceImpl <<Service Implementation>> implements LandlordContractService {
        - contractRepository: ContractRepository
        - contractServiceRepository: ContractServiceRepository
        - roomRepository: RoomRepository
        - tenantRepository: TenantRepository
        - userRepository: UserRepository
        - utilityServiceRepository: UtilityServiceRepository
        - contractTenantRepository: ContractTenantRepository
        - validateAndGetTenants(landlordId: Long, room: Room, request: ContractCreateRequest): List<Tenant>
        - linkTenantsToContract(contract: Contract, tenants: List<Tenant>, representativeTenantId: Long): List<ContractTenant>
        - attachServicesToContract(landlordId: Long, contract: Contract, serviceRequests: List<ContractServiceItemRequest>): List<ContractService>
        - updateRoomOccupancy(room: Room, occupancy: int): void
    }
}

package "Data Access Layer" {
    interface ContractRepository <<JpaRepository>> {
        + findByRoomId(roomId: Long): List<Contract>
        + findByRoomIdAndStatus(roomId: Long, status: ContractStatus): Optional<Contract>
        + findByIdAndLandlordId(id: Long, landlordId: Long): Optional<Contract>
        + findByIdAndLandlordIdWithDetails(id: Long, landlordId: Long): Optional<Contract>
        + existsByRoomIdAndStatus(roomId: Long, status: ContractStatus): boolean
        + filterContracts(landlordId: Long, buildingId: Long, status: ContractStatus, keyword: String, pageable: Pageable): Page<Contract>
        + filterTenantContracts(userId: Long, status: ContractStatus, keyword: String, pageable: Pageable): Page<Contract>
    }

    interface ContractTenantRepository <<JpaRepository>> {
        + findByContractId(contractId: Long): List<ContractTenant>
        + countByContractId(contractId: Long): long
    }

    interface ContractServiceRepository <<JpaRepository>> {
        + findByContractId(contractId: Long): List<ContractService>
        + existsByServiceId(serviceId: Long): boolean
    }
}

LandlordContractController --> LandlordContractService : invokes
LandlordContractServiceImpl ..> SecurityUtils : gets current landlordId
LandlordContractServiceImpl --> ContractRepository : uses
LandlordContractServiceImpl --> ContractTenantRepository : uses
LandlordContractServiceImpl --> ContractServiceRepository : uses
@enduml
```

---

### 12.3. Sơ đồ 3: Phân hệ Hóa đơn & Quyết toán (Invoice Subsystem Class Diagram)

```plantuml
@startuml
title Phân hệ Hóa đơn & Quyết toán (Invoice Subsystem Detailed Class Diagram)
skinparam classAttributeIconSize 0
skinparam monochrome false
skinparam roundcorner 8

package "Presentation Layer" {
    class LandlordInvoiceController <<RestController>> {
        - invoiceService: LandlordInvoiceService
        + getInvoices(filter: InvoiceFilterRequest): ResponseEntity<PageResponse<InvoiceResponse>>
        + getInvoiceById(id: Long): ResponseEntity<InvoiceResponse>
        + createInvoice(request: CreateInvoiceRequest): ResponseEntity<InvoiceResponse>
        + updateInvoice(id: Long, request: InvoiceUpdateRequest): ResponseEntity<InvoiceResponse>
        + publishInvoice(id: Long): ResponseEntity<InvoiceResponse>
        + cancelInvoice(id: Long, request: InvoiceCancelRequest): ResponseEntity<InvoiceResponse>
        + confirmPayment(id: Long, request: InvoicePaymentRequest): ResponseEntity<InvoiceResponse>
    }

    class TenantRoomController <<RestController>> {
        - tenantRoomService: TenantRoomService
        + getMyContracts(filter: TenantContractFilterRequest): ResponseEntity<PageResponse<TenantContractHistoryResponse>>
        + getMyInvoices(filter: TenantInvoiceFilterRequest): ResponseEntity<PageResponse<InvoiceResponse>>
        + getVietQRInfo(id: Long): ResponseEntity<VietQRPaymentResponse>
    }
}

package "Business Logic Layer" {
    class SecurityUtils <<utility>> {
        - SecurityUtils()
        + {static} getCurrentUserId(): Long
        + {static} getCurrentUser(): UserPrincipal
    }

    interface LandlordInvoiceService <<Service>> {
        + getInvoices(filter: InvoiceFilterRequest): PageResponse<InvoiceResponse>
        + getInvoiceById(invoiceId: Long): InvoiceResponse
        + createInvoice(request: CreateInvoiceRequest): InvoiceResponse
        + updateInvoice(invoiceId: Long, request: InvoiceUpdateRequest): InvoiceResponse
        + publishInvoice(invoiceId: Long): InvoiceResponse
        + cancelInvoice(invoiceId: Long, request: InvoiceCancelRequest): InvoiceResponse
        + confirmPayment(invoiceId: Long, request: InvoicePaymentRequest): InvoiceResponse
    }

    class LandlordInvoiceServiceImpl <<Service Implementation>> implements LandlordInvoiceService {
        - invoiceRepository: InvoiceRepository
        - invoiceItemRepository: InvoiceItemRepository
        - contractServiceRepository: ContractServiceRepository
        - contractRepository: ContractRepository
        - tenantRepository: TenantRepository
        - notificationRepository: NotificationRepository
    }
}

package "Data Access Layer" {
    interface InvoiceRepository <<JpaRepository>> {
        + findByIdAndContractLandlordId(id: Long, landlordId: Long): Optional<Invoice>
        + existsByContractIdAndBillingPeriodAndStatusNot(contractId: Long, billingPeriod: String, status: InvoiceStatus): boolean
        + filterInvoices(landlordId: Long, buildingId: Long, billingPeriod: String, status: InvoiceStatus, keyword: String, pageable: Pageable): Page<Invoice>
        + filterTenantInvoices(userId: Long, status: InvoiceStatus, billingPeriod: String, keyword: String, pageable: Pageable): Page<Invoice>
        + findLatestByContractId(contractId: Long): List<Invoice>
        + countByContractLandlordIdAndStatus(landlordId: Long, status: InvoiceStatus): long
        + sumRevenueByLandlordAndPeriod(landlordId: Long, billingPeriod: String): Long
    }

    interface InvoiceItemRepository <<JpaRepository>> {
        + deleteByInvoiceId(invoiceId: Long): void
        + findByInvoiceId(invoiceId: Long): List<InvoiceItem>
    }
}

LandlordInvoiceController --> LandlordInvoiceService : invokes
LandlordInvoiceServiceImpl --> InvoiceRepository : uses
LandlordInvoiceServiceImpl --> InvoiceItemRepository : uses
LandlordInvoiceServiceImpl --> ContractRepository : uses
LandlordInvoiceServiceImpl --> ContractServiceRepository : uses
@enduml
```

---

### 12.4. Sơ đồ 4: Cấu trúc DTO & Bộ ánh xạ dữ liệu (DTO Hierarchy & Mapping Diagram)

```plantuml
@startuml
title Cấu trúc DTO & Bộ Ánh Xạ Dữ Liệu (DTO Hierarchy & Mapping)
skinparam classAttributeIconSize 0
skinparam monochrome false
skinparam roundcorner 8

package "Contract DTOs" {
    class ContractCreateRequest {
        + roomId: Long
        + representativeTenantId: Long
        + tenantIds: Set<Long>
        + startDate: LocalDate
        + endDate: LocalDate
        + rentPrice: Long
        + depositAmount: Long
        + paymentCycleDay: Integer
        + termsAndConditions: String
        + services: List<ContractServiceItemRequest>
    }

    class ContractServiceItemRequest {
        + serviceId: Long
        + initialIndex: Integer
    }

    class ContractUpdateRequest {
        + endDate: LocalDate
        + rentPrice: Long
        + paymentCycleDay: Integer
        + termsAndConditions: String
    }

    class ContractTerminateRequest {
        + meterReadings: List<MeterReadingItem>
        + damageCost: Long
        + damageNote: String
    }

    class CheckoutCalculationResponse {
        + initialDeposit: Long
        + totalUtilityCost: Long
        + settlements: List<ServiceSettlementItem>
        + damageCost: Long
        + damageNote: String
        + netRefundAmount: Long
    }

    class ContractResponse {
        + id: Long
        + room: RoomResponse
        + representativeTenant: TenantResponse
        + startDate: LocalDate
        + endDate: LocalDate
        + rentPrice: Long
        + depositAmount: Long
        + paymentCycleDay: Integer
        + durationMonths: Integer
        + depositRefundAmount: Long
        + status: ContractStatus
        + pdfFileUrl: String
        + termsAndConditions: String
        + services: List<ContractServiceResponse>
        + tenants: List<TenantResponse>
        + createdAt: LocalDateTime
        + {static} fromEntity(contract: Contract): ContractResponse
    }

    class ContractServiceResponse {
        + id: Long
        + serviceId: Long
        + serviceName: String
        + unit: String
        + appliedUnitPrice: Long
        + billingMethod: BillingMethod
        + lastIndex: Integer
    }
}

package "Invoice DTOs" {
    class CreateInvoiceRequest {
        + contractId: Long
        + billingPeriod: String
        + dueDate: LocalDate
        + isDraft: Boolean
        + items: List<InvoiceItemRequest>
        + adjustments: List<InvoiceAdjustmentRequest>
    }

    class InvoiceItemRequest {
        + contractServiceId: Long
        + currentIndex: Integer
        + quantity: Integer
    }

    class InvoiceAdjustmentRequest {
        + type: AdjustmentType
        + reason: String
        + quantity: Integer
        + unitPrice: Long
        + amount: Long
        + note: String
    }

    class InvoiceUpdateRequest {
        + dueDate: LocalDate
        + items: List<InvoiceItemRequest>
        + adjustments: List<InvoiceAdjustmentRequest>
    }

    class InvoiceCancelRequest {
        + cancelReason: String
    }

    class InvoicePaymentRequest {
        + paymentAmount: Long
        + paymentMethod: String
    }

    class InvoiceResponse {
        + id: Long
        + contract: ContractResponse
        + room: RoomResponse
        + billingPeriod: String
        + dueDate: LocalDate
        + roomPrice: Long
        + servicesAmount: Long
        + totalAmount: Long
        + paidAmount: Long
        + remainingAmount: Long
        + status: InvoiceStatus
        + paymentMethod: String
        + paidAt: Instant
        + cancelReason: String
        + items: List<InvoiceItemResponse>
        + createdAt: LocalDateTime
        + {static} fromEntity(invoice: Invoice): InvoiceResponse
    }

    class InvoiceItemResponse {
        + id: Long
        + contractServiceId: Long
        + itemType: InvoiceItemType
        + itemName: String
        + previousIndex: Integer
        + currentIndex: Integer
        + quantity: Integer
        + unitPrice: Long
        + amount: Long
        + note: String
    }
}

ContractCreateRequest *-- ContractServiceItemRequest
ContractResponse *-- ContractServiceResponse
CreateInvoiceRequest *-- InvoiceItemRequest
CreateInvoiceRequest *-- InvoiceAdjustmentRequest
InvoiceResponse *-- InvoiceItemResponse
InvoiceResponse o-- ContractResponse
@enduml
```

---

### 12.5. Sơ đồ 5: Tầng Dịch vụ & Truy xuất Dữ liệu (Service & Repository Class Diagram)

```plantuml
@startuml
title Tầng Dịch vụ & Truy xuất Dữ liệu (Service & Repository Architecture Diagram)
skinparam classAttributeIconSize 0
skinparam monochrome false
skinparam roundcorner 8

package "Service Contracts" {
    interface LandlordContractService {
        + getContracts(filter: ContractFilterRequest): PageResponse<ContractResponse>
        + getContractById(contractId: Long): ContractResponse
        + createContract(request: ContractCreateRequest): ContractResponse
        + updateContract(contractId: Long, request: ContractUpdateRequest): ContractResponse
        + terminateContract(contractId: Long, request: ContractTerminateRequest): CheckoutCalculationResponse
    }

    interface LandlordInvoiceService {
        + getInvoices(filter: InvoiceFilterRequest): PageResponse<InvoiceResponse>
        + getInvoiceById(invoiceId: Long): InvoiceResponse
        + createInvoice(request: CreateInvoiceRequest): InvoiceResponse
        + updateInvoice(invoiceId: Long, request: InvoiceUpdateRequest): InvoiceResponse
        + publishInvoice(invoiceId: Long): InvoiceResponse
        + cancelInvoice(invoiceId: Long, request: InvoiceCancelRequest): InvoiceResponse
        + confirmPayment(invoiceId: Long, request: InvoicePaymentRequest): InvoiceResponse
    }
}

package "Implementations" {
    class LandlordContractServiceImpl implements LandlordContractService {
        - contractRepository: ContractRepository
        - contractServiceRepository: ContractServiceRepository
        - roomRepository: RoomRepository
        - tenantRepository: TenantRepository
        - userRepository: UserRepository
        - utilityServiceRepository: UtilityServiceRepository
        - contractTenantRepository: ContractTenantRepository
    }

    class LandlordInvoiceServiceImpl implements LandlordInvoiceService {
        - invoiceRepository: InvoiceRepository
        - invoiceItemRepository: InvoiceItemRepository
        - contractServiceRepository: ContractServiceRepository
        - contractRepository: ContractRepository
        - tenantRepository: TenantRepository
        - notificationRepository: NotificationRepository
    }
}

package "Spring Data JPA Repositories" {
    interface ContractRepository {
        + findByIdAndLandlordId(id: Long, landlordId: Long): Optional<Contract>
        + findByIdAndLandlordIdWithDetails(id: Long, landlordId: Long): Optional<Contract>
        + filterContracts(landlordId: Long, buildingId: Long, status: ContractStatus, keyword: String, pageable: Pageable): Page<Contract>
    }

    interface InvoiceRepository {
        + findByIdAndContractLandlordId(id: Long, landlordId: Long): Optional<Invoice>
        + existsByContractIdAndBillingPeriodAndStatusNot(contractId: Long, billingPeriod: String, status: InvoiceStatus): boolean
        + filterInvoices(landlordId: Long, buildingId: Long, billingPeriod: String, status: InvoiceStatus, keyword: String, pageable: Pageable): Page<Invoice>
    }

    interface ContractTenantRepository {
        + findByContractId(contractId: Long): List<ContractTenant>
    }

    interface ContractServiceRepository {
        + findByContractId(contractId: Long): List<ContractService>
    }

    interface InvoiceItemRepository {
        + deleteByInvoiceId(invoiceId: Long): void
        + findByInvoiceId(invoiceId: Long): List<InvoiceItem>
    }
}

LandlordContractServiceImpl --> ContractRepository
LandlordContractServiceImpl --> ContractTenantRepository
LandlordContractServiceImpl --> ContractServiceRepository

LandlordInvoiceServiceImpl --> InvoiceRepository
LandlordInvoiceServiceImpl --> InvoiceItemRepository
LandlordInvoiceServiceImpl --> ContractRepository
LandlordInvoiceServiceImpl --> ContractServiceRepository
@enduml
```

---

### 12.6. Sơ đồ 6: Kiến trúc Toàn diện 4 Tầng (Full Multi-Tier Class Diagram)

```plantuml
@startuml
title Kiến trúc Toàn diện 4 Tầng Hệ thống Roomi (Full Multi-Tier Class Diagram)
skinparam classAttributeIconSize 0
skinparam monochrome false
skinparam roundcorner 8
skinparam linetype ortho

' ---------------------------------------------------------
' TẦNG 1: PRESENTATION
' ---------------------------------------------------------
package "1. Presentation Layer (Controllers)" #EFEFEF {
    class LandlordContractController {
        - contractService: LandlordContractService
        + getContracts(filter: ContractFilterRequest): ResponseEntity<PageResponse<ContractResponse>>
        + getContractById(id: Long): ResponseEntity<ContractResponse>
        + createContract(request: ContractCreateRequest): ResponseEntity<ContractResponse>
        + updateContract(id: Long, request: ContractUpdateRequest): ResponseEntity<ContractResponse>
        + terminateContract(id: Long, request: ContractTerminateRequest): ResponseEntity<CheckoutCalculationResponse>
    }

    class LandlordInvoiceController {
        - invoiceService: LandlordInvoiceService
        + getInvoices(filter: InvoiceFilterRequest): ResponseEntity<PageResponse<InvoiceResponse>>
        + getInvoiceById(id: Long): ResponseEntity<InvoiceResponse>
        + createInvoice(request: CreateInvoiceRequest): ResponseEntity<InvoiceResponse>
        + updateInvoice(id: Long, request: InvoiceUpdateRequest): ResponseEntity<InvoiceResponse>
        + publishInvoice(id: Long): ResponseEntity<InvoiceResponse>
        + cancelInvoice(id: Long, request: InvoiceCancelRequest): ResponseEntity<InvoiceResponse>
        + confirmPayment(id: Long, request: InvoicePaymentRequest): ResponseEntity<InvoiceResponse>
    }
}

' ---------------------------------------------------------
' TẦNG 2: BUSINESS LOGIC
' ---------------------------------------------------------
package "2. Business Logic Layer (Services)" #E8F4F8 {
    class SecurityUtils <<utility>> {
        - SecurityUtils()
        + {static} getCurrentUserId(): Long
        + {static} getCurrentUser(): UserPrincipal
    }

    interface LandlordContractService {
        + getContracts(filter: ContractFilterRequest): PageResponse<ContractResponse>
        + getContractById(contractId: Long): ContractResponse
        + createContract(request: ContractCreateRequest): ContractResponse
        + updateContract(contractId: Long, request: ContractUpdateRequest): ContractResponse
        + terminateContract(contractId: Long, request: ContractTerminateRequest): CheckoutCalculationResponse
    }

    class LandlordContractServiceImpl implements LandlordContractService {
        - contractRepository: ContractRepository
        - contractServiceRepository: ContractServiceRepository
        - roomRepository: RoomRepository
        - tenantRepository: TenantRepository
        - userRepository: UserRepository
        - utilityServiceRepository: UtilityServiceRepository
        - contractTenantRepository: ContractTenantRepository
    }

    interface LandlordInvoiceService {
        + getInvoices(filter: InvoiceFilterRequest): PageResponse<InvoiceResponse>
        + getInvoiceById(invoiceId: Long): InvoiceResponse
        + createInvoice(request: CreateInvoiceRequest): InvoiceResponse
        + updateInvoice(invoiceId: Long, request: InvoiceUpdateRequest): InvoiceResponse
        + publishInvoice(invoiceId: Long): InvoiceResponse
        + cancelInvoice(invoiceId: Long, request: InvoiceCancelRequest): InvoiceResponse
        + confirmPayment(invoiceId: Long, request: InvoicePaymentRequest): InvoiceResponse
    }

    class LandlordInvoiceServiceImpl implements LandlordInvoiceService {
        - invoiceRepository: InvoiceRepository
        - invoiceItemRepository: InvoiceItemRepository
        - contractServiceRepository: ContractServiceRepository
        - contractRepository: ContractRepository
        - tenantRepository: TenantRepository
        - notificationRepository: NotificationRepository
    }
}

' ---------------------------------------------------------
' TẦNG 3: DATA ACCESS
' ---------------------------------------------------------
package "3. Data Access Layer (Repositories)" #FFF9E6 {
    interface ContractRepository {
        + findByIdAndLandlordId(id: Long, landlordId: Long): Optional<Contract>
        + findByIdAndLandlordIdWithDetails(id: Long, landlordId: Long): Optional<Contract>
        + filterContracts(landlordId: Long, buildingId: Long, status: ContractStatus, keyword: String, pageable: Pageable): Page<Contract>
        + existsByRoomIdAndStatus(roomId: Long, status: ContractStatus): boolean
    }

    interface ContractTenantRepository {
        + findByContractId(contractId: Long): List<ContractTenant>
        + countByContractId(contractId: Long): long
    }

    interface ContractServiceRepository {
        + findByContractId(contractId: Long): List<ContractService>
        + existsByServiceId(serviceId: Long): boolean
    }

    interface InvoiceRepository {
        + findByIdAndContractLandlordId(id: Long, landlordId: Long): Optional<Invoice>
        + existsByContractIdAndBillingPeriodAndStatusNot(contractId: Long, billingPeriod: String, status: InvoiceStatus): boolean
        + filterInvoices(landlordId: Long, buildingId: Long, billingPeriod: String, status: InvoiceStatus, keyword: String, pageable: Pageable): Page<Invoice>
    }

    interface InvoiceItemRepository {
        + deleteByInvoiceId(invoiceId: Long): void
        + findByInvoiceId(invoiceId: Long): List<InvoiceItem>
    }
}

' ---------------------------------------------------------
' TẦNG 4: DOMAIN ENTITIES
' ---------------------------------------------------------
package "4. Domain Entity Layer" #EAF7EA {
    class Contract {
        - room: Room
        - landlord: User
        - startDate: LocalDate
        - endDate: LocalDate
        - rentPrice: Long
        - depositAmount: Long
        - status: ContractStatus
    }

    class ContractTenant {
        - contract: Contract
        - tenant: Tenant
        - isRepresentative: Boolean
    }

    class ContractService {
        - contract: Contract
        - service: UtilityService
        - serviceName: String
        - appliedUnitPrice: Long
        - billingMethod: BillingMethod
        - lastIndex: Integer
    }

    class Invoice {
        - contract: Contract
        - billingPeriod: String
        - dueDate: LocalDate
        - totalAmount: Long
        - paidAmount: Long
        - status: InvoiceStatus
    }

    class InvoiceItem {
        - invoice: Invoice
        - contractService: ContractService
        - itemType: InvoiceItemType
        - itemName: String
        - quantity: Integer
        - amount: Long
    }
}

' LIÊN KẾT GIỮA CÁC TẦNG
LandlordContractController --> LandlordContractService : calls
LandlordInvoiceController --> LandlordInvoiceService : calls

LandlordContractServiceImpl --> ContractRepository : invokes
LandlordContractServiceImpl --> ContractTenantRepository : invokes
LandlordContractServiceImpl --> ContractServiceRepository : invokes

LandlordInvoiceServiceImpl --> InvoiceRepository : invokes
LandlordInvoiceServiceImpl --> InvoiceItemRepository : invokes
LandlordInvoiceServiceImpl --> ContractRepository : invokes
LandlordInvoiceServiceImpl --> ContractServiceRepository : invokes

ContractRepository ..> Contract : manages
ContractTenantRepository ..> ContractTenant : manages
ContractServiceRepository ..> ContractService : manages
InvoiceRepository ..> Invoice : manages
InvoiceItemRepository ..> InvoiceItem : manages
@enduml
```

---

## 13. MÃ NGUỒN BIỂU ĐỒ LỚP MERMAID CHI TIẾT ĐẦY ĐỦ THAM SỐ

```mermaid
classDiagram
    direction TB

    %% ---------------------------------------
    %% DOMAIN ENTITIES
    %% ---------------------------------------
    class BaseEntity {
        <<abstract>>
        #Long id
        #LocalDateTime createdAt
        #LocalDateTime updatedAt
        +getId() Long
        +setId(Long id) void
        +getCreatedAt() LocalDateTime
        +getUpdatedAt() LocalDateTime
    }

    class Contract {
        -Room room
        -User landlord
        -LocalDate startDate
        -LocalDate endDate
        -Long rentPrice
        -Long depositAmount
        -Integer paymentCycleDay
        -Long depositRefundAmount
        -ContractStatus status
        -String pdfFileUrl
        -String termsAndConditions
        -List~ContractService~ contractServices
        -List~ContractTenant~ contractTenants
        +getRoom() Room
        +setRoom(Room r) void
        +getStartDate() LocalDate
        +getEndDate() LocalDate
        +getRentPrice() Long
        +getDepositAmount() Long
        +getStatus() ContractStatus
        +setStatus(ContractStatus s) void
        +getDepositRefundAmount() Long
        +setDepositRefundAmount(Long a) void
    }

    class ContractTenant {
        -Contract contract
        -Tenant tenant
        -Boolean isRepresentative
        +getContract() Contract
        +getTenant() Tenant
        +getIsRepresentative() Boolean
        +setIsRepresentative(Boolean rep) void
    }

    class ContractService {
        -Contract contract
        -UtilityService service
        -String serviceName
        -String unit
        -Long appliedUnitPrice
        -BillingMethod billingMethod
        -Integer lastIndex
        +getServiceName() String
        +getAppliedUnitPrice() Long
        +getBillingMethod() BillingMethod
        +getLastIndex() Integer
        +setLastIndex(Integer idx) void
    }

    class Invoice {
        -Contract contract
        -String billingPeriod
        -LocalDate dueDate
        -Long roomPrice
        -Long servicesAmount
        -Long totalAmount
        -Long paidAmount
        -InvoiceStatus status
        -String paymentMethod
        -Instant paidAt
        -String cancelReason
        -List~InvoiceItem~ items
        +getContract() Contract
        +getBillingPeriod() String
        +getTotalAmount() Long
        +getPaidAmount() Long
        +setPaidAmount(Long p) void
        +getStatus() InvoiceStatus
        +setStatus(InvoiceStatus s) void
    }

    class InvoiceItem {
        -Invoice invoice
        -ContractService contractService
        -InvoiceItemType itemType
        -String itemName
        -Integer previousIndex
        -Integer currentIndex
        -Integer quantity
        -Long unitPrice
        -Long amount
        -String note
        +getItemType() InvoiceItemType
        +getQuantity() Integer
        +getUnitPrice() Long
        +getAmount() Long
    }

    class Room {
        -Building building
        -User landlord
        -String name
        -Integer floor
        -BigDecimal area
        -Long listedPrice
        -Integer maxCapacity
        -Integer currentOccupancy
        -RoomStatus status
        +getName() String
        +getMaxCapacity() Integer
        +getCurrentOccupancy() Integer
        +setCurrentOccupancy(Integer o) void
        +getStatus() RoomStatus
        +setStatus(RoomStatus s) void
    }

    class Tenant {
        -User landlord
        -User user
        -String fullName
        -String phone
        -String idCardNumber
        -TenantLinkStatus linkStatus
        +getFullName() String
        +getPhone() String
        +getLinkStatus() TenantLinkStatus
    }

    class UtilityService {
        -User landlord
        -String name
        -String unit
        -Long unitPrice
        -BillingMethod billingMethod
        +getName() String
        +getUnitPrice() Long
        +getBillingMethod() BillingMethod
    }

    BaseEntity <|-- Contract
    BaseEntity <|-- ContractTenant
    BaseEntity <|-- ContractService
    BaseEntity <|-- Invoice
    BaseEntity <|-- InvoiceItem
    BaseEntity <|-- Room
    BaseEntity <|-- Tenant
    BaseEntity <|-- UtilityService

    Contract "1" *-- "1..*" ContractTenant : composition
    ContractTenant "*" --> "1" Tenant : identifies
    Contract "1" *-- "0..*" ContractService : snapshots
    ContractService "*" --> "0..1" UtilityService : references
    Contract "*" o-- "1" Room : leases
    Invoice "*" o-- "1" Contract : bills
    Invoice "1" *-- "1..*" InvoiceItem : composition
    InvoiceItem "*" --> "0..1" ContractService : calculates meter

    %% ---------------------------------------
    %% CONTROLLERS & SERVICES
    %% ---------------------------------------
    class LandlordContractController {
        -LandlordContractService contractService
        +getContracts(ContractFilterRequest filter) ResponseEntity
        +getContractById(Long id) ResponseEntity
        +createContract(ContractCreateRequest req) ResponseEntity
        +updateContract(Long id, ContractUpdateRequest req) ResponseEntity
        +terminateContract(Long id, ContractTerminateRequest req) ResponseEntity
    }

    class LandlordInvoiceController {
        -LandlordInvoiceService invoiceService
        +getInvoices(InvoiceFilterRequest filter) ResponseEntity
        +getInvoiceById(Long id) ResponseEntity
        +createInvoice(CreateInvoiceRequest req) ResponseEntity
        +updateInvoice(Long id, InvoiceUpdateRequest req) ResponseEntity
        +publishInvoice(Long id) ResponseEntity
        +cancelInvoice(Long id, InvoiceCancelRequest req) ResponseEntity
        +confirmPayment(Long id, InvoicePaymentRequest req) ResponseEntity
    }

    class SecurityUtils {
        +getCurrentUserId()$ Long
        +getCurrentUser()$ UserPrincipal
    }

    class LandlordContractService {
        <<interface>>
        +getContracts(ContractFilterRequest filter) PageResponse
        +getContractById(Long cId) ContractResponse
        +createContract(ContractCreateRequest req) ContractResponse
        +updateContract(Long cId, ContractUpdateRequest req) ContractResponse
        +terminateContract(Long cId, ContractTerminateRequest req) CheckoutCalculationResponse
    }

    class LandlordInvoiceService {
        <<interface>>
        +getInvoices(InvoiceFilterRequest filter) PageResponse
        +getInvoiceById(Long iId) InvoiceResponse
        +createInvoice(CreateInvoiceRequest req) InvoiceResponse
        +updateInvoice(Long iId, InvoiceUpdateRequest req) InvoiceResponse
        +publishInvoice(Long iId) InvoiceResponse
        +cancelInvoice(Long iId, InvoiceCancelRequest req) InvoiceResponse
        +confirmPayment(Long iId, InvoicePaymentRequest req) InvoiceResponse
    }

    LandlordContractController --> LandlordContractService : calls
    LandlordInvoiceController --> LandlordInvoiceService : calls

    LandlordContractService ..> SecurityUtils : gets landlordId
    LandlordInvoiceService ..> SecurityUtils : gets landlordId

    LandlordContractService ..> Contract : manages
    LandlordInvoiceService ..> Invoice : manages
```

---

## 14. HƯỚNG DẪN KẾT XUẤT VÀ SỬ DỤNG TRÊN CÁC CÔNG CỤ VẼ UML

Để phục vụ tốt nhất cho việc đưa vào Báo cáo Đồ án Tốt nghiệp hoặc Slide bảo vệ, bạn có thể sử dụng các mã nguồn trên theo các phương thức sau:

1. **Sử dụng PlantUML Server Trực Tuyến**:
   - Truy cập trang web chính thức: [PlantUML Online Server](http://www.plantuml.com/plantuml/uml/).
   - Copy toàn bộ nội dung khối `@startuml ... @enduml` của sơ đồ bạn muốn vẽ (ví dụ Sơ đồ 12.1 hoặc 12.6) và dán vào ô nhập liệu.
   - Bấm **Submit** $\to$ Hệ thống sẽ kết xuất ra ảnh PNG hoặc vector SVG sắc nét với độ phân giải cao.

2. **Sử dụng Visual Studio Code (PlantUML Extension)**:
   - Cài extension `PlantUML` của tác giả *jebbs*.
   - Mở file `.puml` hoặc file `.md` này, đặt con trỏ chuột trong khối code PlantUML và nhấn `Alt + D` để xem trước trực tiếp.
   - Nhấn `Ctrl + Shift + P` $\to$ chọn `PlantUML: Export Current Diagram` để xuất ra file ảnh PDF/PNG/SVG đưa vào Word/LaTeX.

3. **Sử dụng StarUML / Visual Paradigm**:
   - Mở phần mềm Visual Paradigm hoặc StarUML.
   - Tạo một Class Diagram mới.
   - Đối chiếu danh sách thuộc tính và phương thức từ **Mục 2 (Domain Entities)**, **Mục 4 (DTOs)**, **Mục 5 (Repositories)**, **Mục 6 (Services)**, **Mục 7 (Controllers)** để tạo các Class với đúng kiểu dữ liệu, phạm vi truy cập (`public +`, `private -`) và mối quan hệ (`Composition`, `Aggregation`, `Dependency`).

4. **Sử dụng Mermaid Live Editor**:
   - Truy cập [Mermaid Live Editor](https://mermaid.live/).
   - Copy khối code Mermaid tại **Mục 13** dán vào editor để tải ảnh PNG/SVG ngay lập tức mà không cần cài đặt thêm bất kỳ công cụ nào.

---
*Tài liệu đặc tả thiết kế Biểu đồ lớp Phần mềm hoàn chỉnh v4.0 (Ultra-Granular Ultimate Edition) - Đồ án Tốt nghiệp Roomi.*
