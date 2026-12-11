# SƠ ĐỒ USE CASE TỔNG QUÁT VÀ USE CASE CHI TIẾT CÁC CHỨC NĂNG – HỆ THỐNG ROOMI

Tài liệu này tổng hợp và vẽ lại đầy đủ **Sơ đồ Use Case Tổng quát** cùng **Sơ đồ Use Case chi tiết theo 6 phân hệ chức năng** của hệ thống **Roomi** (Quản lý nhà trọ & Hỗ trợ ghép người ở chung thông minh), được đối chiếu đồng bộ giữa tài liệu thiết kế (`.vpp`, `Chuong3_PhanTich_ChucNang_BaoMat_KiemDuyet.md`) và mã nguồn thực tế của dự án.

---

## 1. Danh sách Tác nhân (Actors) và Quan hệ Kế thừa

| Ký hiệu | Tác nhân | Vai trò & Phạm vi tương tác |
| :--- | :--- | :--- |
| **Guest** | Khách vãng lai | Người dùng chưa đăng nhập; tìm kiếm phòng trọ, tìm tin ở ghép, xem danh bạ chủ trọ, đăng ký tài khoản, đăng nhập, khôi phục mật khẩu. |
| **User** | Người dùng đã đăng nhập | Tác nhân cơ sở kế thừa từ Guest (gồm `Tenant`, `Landlord`, `Admin`); quản lý phiên đăng nhập, đổi mật khẩu, hồ sơ cá nhân, khảo sát lối sống 15 chiều, xác thực KYC/CCCD, xem thông báo, gửi báo cáo vi phạm. |
| **Tenant** | Người thuê trọ | Kế thừa từ `User`; xem hợp đồng, xác nhận liên kết phòng, xem hóa đơn & thanh toán VietQR, gửi khiếu nại sự cố, đăng tin & ứng tuyển ở ghép AI, chat nhóm thời gian thực. |
| **Landlord** | Chủ trọ | Kế thừa từ `User`; xác minh giấy tờ nhà, quản lý tòa nhà/phòng trọ/dịch vụ, quản lý khách thuê/hợp đồng/hóa đơn, xử lý khiếu nại và theo dõi doanh thu. |
| **Admin** | Quản trị viên | Kế thừa từ `User`; thống kê toàn sàn, quản lý tài khoản người dùng, duyệt hồ sơ xác minh chủ trọ, kiểm duyệt rủi ro tin đăng phòng và xử lý báo cáo vi phạm. |
| **MailSystem** | Hệ thống Email / OTP | Tác nhân hệ thống ngoài; gửi mã OTP đăng ký và OTP đặt lại mật khẩu. |
| **AIEngine** | AI Matching & KYC Engine | Tác nhân hệ thống ngoài; chấm điểm tương hợp lối sống 15 chiều + 3 bộ lọc cứng (Dealbreakers) và hỗ trợ xác thực CCCD/QR KYC. |
| **ModerationEngine** | Bộ kiểm duyệt tự động | Tác nhân nội bộ/hệ thống; phân tích rủi ro văn bản, giá/cọc và so khớp bản quyền ảnh bằng dHash 64-bit. |

### Sơ đồ phân cấp Tác nhân

```mermaid
flowchart BT
    User["User (Người dùng đã đăng nhập)"] --> Guest["Guest (Khách vãng lai)"]
    Tenant["Tenant (Người thuê trọ)"] --> User
    Landlord["Landlord (Chủ trọ)"] --> User
    Admin["Admin (Quản trị viên)"] --> User
```

---

## 2. Sơ đồ Use Case Tổng quát Toàn hệ thống Roomi

```mermaid
flowchart LR
    Guest["Khách vãng lai (Guest)"]
    User["Người dùng (User)"]
    Tenant["Người thuê (Tenant)"]
    Landlord["Chủ trọ (Landlord)"]
    Admin["Quản trị viên (Admin)"]

    subgraph RoomiSystem["Hệ thống Quản lý Nhà trọ & Ghép phòng Thông minh Roomi"]
        direction TB
        subgraph SubAuth["1. Xác thực, Tài khoản & Tín nhiệm"]
            UC_G1(["Đăng ký OTP, Đăng nhập & Quên mật khẩu"])
            UC_G2(["Quản lý hồ sơ, Đổi mật khẩu & Khảo sát 15 chiều"])
            UC_G3(["Xác thực danh tính KYC / CCCD"])
            UC_G4(["Xem thông báo & Gửi báo cáo vi phạm"])
        end

        subgraph SubPublic["2. Tìm kiếm & Khám phá Công khai"]
            UC_P1(["Tìm kiếm phòng trọ trên bản đồ & Lọc tiện nghi"])
            UC_P2(["Xem chi tiết phòng trọ & Hồ sơ chủ trọ"])
            UC_P3(["Tìm kiếm & Xem tin tìm bạn ở ghép"])
        end

        subgraph SubLandlord["3. Quản lý Vận hành Nhà trọ (Chủ trọ)"]
            UC_L1(["Xác minh chủ trọ bằng giấy tờ nhà"])
            UC_L2(["Quản lý Tòa nhà, Phòng trọ & Dịch vụ tiện ích"])
            UC_L3(["Quản lý Khách thuê & Liên kết tài khoản"])
            UC_L4(["Quản lý Hợp đồng (Tạo, Điều chỉnh giá, Thanh lý)"])
            UC_L5(["Lập hóa đơn, Thu tiền & Xem Dashboard doanh thu"])
            UC_L6(["Tiếp nhận & Xử lý khiếu nại sự cố"])
        end

        subgraph SubTenant["4. Cổng Người thuê & Ghép phòng AI"]
            UC_T1(["Xem hợp đồng & Xác nhận lời mời liên kết phòng"])
            UC_T2(["Xem hóa đơn, Thanh toán VietQR & Gửi khiếu nại"])
            UC_T3(["Đăng tin & Quản lý tin tìm bạn ở ghép"])
            UC_T4(["Ứng tuyển ghép phòng & Đối chiếu điểm AI 15 chiều"])
            UC_T5(["Chat nhóm ở ghép thời gian thực"])
        end

        subgraph SubAdmin["5. Quản trị & Kiểm duyệt Hệ thống"]
            UC_A1(["Thống kê tổng quan & Quản lý người dùng"])
            UC_A2(["Duyệt hồ sơ xác minh giấy tờ chủ trọ"])
            UC_A3(["Kiểm duyệt & Xử lý rủi ro tin đăng phòng"])
            UC_A4(["Xử lý báo cáo vi phạm & Thi hành chế tài"])
        end
    end

    Guest --> UC_G1
    Guest --> UC_P1
    Guest --> UC_P2
    Guest --> UC_P3

    User --> UC_G2
    User --> UC_G3
    User --> UC_G4

    Tenant --> UC_T1
    Tenant --> UC_T2
    Tenant --> UC_T3
    Tenant --> UC_T4
    Tenant --> UC_T5

    Landlord --> UC_L1
    Landlord --> UC_L2
    Landlord --> UC_L3
    Landlord --> UC_L4
    Landlord --> UC_L5
    Landlord --> UC_L6

    Admin --> UC_A1
    Admin --> UC_A2
    Admin --> UC_A3
    Admin --> UC_A4
```

---

## 3. Sơ đồ Use Case Chi tiết theo Từng Phân hệ Chức năng

### 3.1. Phân hệ 1: Xác thực, Tài khoản, KYC & Khảo sát Lối sống

Bao gồm các luồng định danh JWT, xác thực OTP qua Email, quản lý phiên (`refresh-token`, `logout-all`), xác thực giấy tờ tùy thân CCCD/QR KYC, cập nhật hồ sơ kèm bộ khảo sát lối sống 15 chiều, nhận thông báo và gửi đơn báo cáo vi phạm.

```mermaid
flowchart LR
    Guest["Khách vãng lai (Guest)"]
    User["Người dùng đã đăng nhập (User)"]
    Mail["Hệ thống Email / OTP"]
    KycAI["AI KYC & QR Scanner"]

    subgraph AuthModule["Phân hệ Xác thực, Tài khoản, KYC & Tín nhiệm"]
        UC01(["UC01: Đăng ký tài khoản với OTP"])
        UC01a(["Gửi mã OTP đăng ký qua Email"])
        UC02(["UC02: Đăng nhập & Cấp JWT / Refresh Token"])
        UC03_FP(["Quên mật khẩu & Đặt lại mật khẩu qua OTP"])
        UC04_LO(["Đăng xuất / Đăng xuất tất cả thiết bị"])
        UC05_CP(["Đổi mật khẩu"])
        UC06_PR(["Xem & Cập nhật hồ sơ cá nhân"])
        UC07_LS(["Thực hiện Khảo sát lối sống 15 chiều"])
        UC08_KYC(["Xác thực danh tính KYC / Tải ảnh CCCD"])
        UC08a(["Quét mã QR CCCD & Đối chiếu khuôn mặt AI"])
        UC09_NT(["Xem danh sách thông báo & Đánh dấu đã đọc"])
        UC19(["UC19: Gửi báo cáo vi phạm chủ trọ"])
        UC19a(["Tìm kiếm tài khoản & Đính kèm ảnh bằng chứng"])
    end

    Guest --> UC01
    Guest --> UC02
    Guest --> UC03_FP
    UC01 -. "«include»" .-> UC01a
    UC03_FP -. "«include»" .-> UC01a
    UC01a --> Mail

    User --> UC04_LO
    User --> UC05_CP
    User --> UC06_PR
    UC06_PR -. "«extend»" .-> UC07_LS
    User --> UC08_KYC
    UC08_KYC -. "«include»" .-> UC08a
    UC08a --> KycAI
    User --> UC09_NT
    User --> UC19
    UC19 -. "«include»" .-> UC19a
```

---

### 3.2. Phân hệ 2: Tìm kiếm Phòng trọ, Tin Ở ghép & Danh bạ Chủ trọ (Công khai)

Phục vụ mọi đối tượng người dùng (kể cả chưa đăng nhập) tìm kiếm phòng trọ trên bản đồ Leaflet theo bán kính, Tỉnh/Phường, khoảng giá, tiện nghi (`amenities`), xem ảnh phòng đã đóng dấu bản quyền (Watermark), tra cứu hồ sơ chủ trọ uy tín và tìm tin ghép phòng.

```mermaid
flowchart LR
    Guest["Khách vãng lai / Người dùng"]

    subgraph PublicModule["Phân hệ Tìm kiếm & Khám phá Công khai"]
        UC_S1(["Tìm kiếm phòng trọ theo bộ lọc đa điều kiện"])
        UC_S2(["Tìm kiếm phòng theo vị trí & bán kính bản đồ"])
        UC_S3(["Lọc theo tiện nghi, giá thuê, diện tích & Tỉnh/Phường"])
        UC_S4(["Xem chi tiết phòng trọ & Ảnh đóng dấu Watermark"])
        UC_S5(["Xem danh bạ & Hồ sơ công khai Chủ trọ"])
        UC_S6(["Xem huy hiệu xác minh & Cảnh báo uy tín chủ trọ"])
        UC_S7(["Tìm kiếm & Xem chi tiết tin tìm bạn ở ghép"])
        UC_S8(["Xem hồ sơ thành viên công khai"])
    end

    Guest --> UC_S1
    UC_S1 -. "«include»" .-> UC_S2
    UC_S1 -. "«include»" .-> UC_S3
    Guest --> UC_S4
    Guest --> UC_S5
    UC_S5 -. "«include»" .-> UC_S6
    Guest --> UC_S7
    Guest --> UC_S8
```

---

### 3.3. Phân hệ 3: Quản lý Nhà trọ – Tòa nhà, Phòng trọ, Dịch vụ & Xác minh (Chủ trọ)

Phục vụ Chủ trọ thiết lập hạ tầng cơ sở vật chất (Tòa nhà, Dịch vụ tiện ích theo `billingMethod`), đăng và quản lý tin phòng trọ kèm cơ chế kiểm duyệt đa lớp tự động (`dHash` + `RiskScore` + `Watermark`), nộp hồ sơ giấy tờ pháp lý xác minh chủ trọ và theo dõi Dashboard tổng quan.

```mermaid
flowchart LR
    Landlord["Chủ trọ (Landlord)"]
    ModSys["Hệ thống Kiểm duyệt Tự động"]

    subgraph LandlordInfraModule["Phân hệ Hạ tầng Nhà trọ & Xác minh Chủ trọ"]
        UC03(["UC03: Nộp hồ sơ xác minh chủ trọ"])
        UC03a(["Xem trạng thái & Lý do từ chối / Nộp lại hồ sơ"])
        UC_LD(["Xem Dashboard thống kê doanh thu & Tỉ lệ lấp đầy"])
        UC_BM(["Quản lý Tòa nhà (Thêm, Sửa, Xóa, Tra cứu)"])
        UC_SM(["Quản lý Dịch vụ tiện ích (METER_INDEX, FIXED_*)"])
        UC05(["UC05: Quản lý & Đăng tin phòng trọ"])
        UC05a(["Tải ảnh phòng, tính dHash 64-bit & gắn Watermark"])
        UC06(["UC06: Chấm điểm rủi ro & Đối soát bản quyền ảnh"])
        UC05b(["Cập nhật / Xóa / Bật-Tắt hiển thị phòng trọ"])
    end

    Landlord --> UC03
    UC03 -. "«extend»" .-> UC03a
    Landlord --> UC_LD
    Landlord --> UC_BM
    Landlord --> UC_SM
    Landlord --> UC05
    Landlord --> UC05b
    UC05 -. "«include»" .-> UC05a
    UC05 -. "«include»" .-> UC06
    UC05b -. "«include»" .-> UC06
    UC06 --> ModSys
```

---

### 3.4. Phân hệ 4: Quản lý Khách thuê, Hợp đồng, Hóa đơn & Khiếu nại (Chủ trọ)

Phản ánh đầy đủ các quy trình nghiệp vụ cốt lõi trong file `.vpp` và codebase: quản lý hồ sơ khách thuê, mời liên kết tài khoản, tạo/điều chỉnh giá/thanh lý quyết toán hợp đồng theo dịch vụ động, lập hóa đơn & thu tiền, và xử lý khiếu nại sự cố.

```mermaid
flowchart LR
    Landlord["Chủ trọ (Landlord)"]

    subgraph LandlordOpsModule["Phân hệ Vận hành Khách thuê, Hợp đồng, Hóa đơn & Khiếu nại"]
        UC_TM(["Quản lý Khách thuê (Thêm, Sửa, Xóa, Xem danh sách)"])
        UC_TL(["Mời liên kết / Hủy lời mời tài khoản khách thuê"])
        UC_TR(["Chuyển khách thuê ra khỏi phòng / Gán vào hợp đồng"])

        UC_CC(["Tạo hợp đồng thuê phòng (Chọn dịch vụ & Khách thuê)"])
        UC_CA(["Điều chỉnh giá hợp đồng & Tạo phiên bản kế thừa"])
        UC_CT(["Thanh lý hợp đồng & Quyết toán chỉ số chốt động"])
        UC_CH(["Xem lịch sử phiên bản hợp đồng"])

        UC_IC(["Lập hóa đơn tiền phòng & Chốt chỉ số công tơ"])
        UC_IP(["Sửa, Phát hành hoặc Hủy hóa đơn"])
        UC_IPay(["Xác nhận thanh toán / Xác nhận hoàn tiền"])

        UC_LC(["Tiếp nhận & Xử lý khiếu nại sự cố của khách"])
    end

    Landlord --> UC_TM
    UC_TM -. "«extend»" .-> UC_TL
    UC_TM -. "«extend»" .-> UC_TR

    Landlord --> UC_CC
    Landlord --> UC_CA
    Landlord --> UC_CT
    UC_CA -. "«include»" .-> UC_CH

    Landlord --> UC_IC
    Landlord --> UC_IP
    Landlord --> UC_IPay

    Landlord --> UC_LC
```

---

### 3.5. Phân hệ 5: Cổng Người thuê & Ghép phòng Thông minh AI (Tenant)

Bao gồm cả 2 mảng chức năng của Người thuê:
1. **Cổng Cư dân (Tenant Portal)**: Chấp nhận/từ chối lời mời liên kết phòng, xem hợp đồng và lịch sử phiên bản, xem hóa đơn kèm mã VietQR và xác nhận đã chuyển khoản, gửi khiếu nại báo hỏng thiết bị.
2. **Tìm & Ghép bạn ở chung thông minh (AI Roommate Matching)**: Đăng tin từ phòng có sẵn trên sàn hoặc tự nhập thông tin (kèm khảo sát 15 chiều tùy chỉnh), ứng tuyển vào tin đăng, đối chiếu độ hòa hợp hai chiều qua `stayconnect_ai_engine.py`, duyệt/từ chối/mời rời nhóm, gia hạn/đóng/hoàn tất tin và chat nhóm WebSocket.

```mermaid
flowchart LR
    Tenant["Người thuê (Tenant)"]
    AIEngine["AI Engine (15D Vector & Dealbreakers)"]
    VietQR["Cổng sinh mã VietQR"]

    subgraph TenantPortal["Cổng Người thuê & Ghép phòng Thông minh"]
        subgraph ResidentOps["Vận hành Cư dân"]
            UC_TRL(["Nhận & Phản hồi lời mời liên kết phòng"])
            UC_TC(["Xem hợp đồng thuê & Lịch sử điều chỉnh"])
            UC_TI(["Xem hóa đơn & Xác nhận đã chuyển khoản"])
            UC_TQR(["Hiển thị mã thanh toán VietQR"])
            UC_TCM(["Gửi & Theo dõi khiếu nại báo hỏng thiết bị"])
        end

        subgraph RoommateOps["Ghép phòng Thông minh (AI)"]
            UC_RP1(["Đăng tin tìm bạn ở ghép (Từ phòng có sẵn / Tự nhập)"])
            UC_RP2(["Tùy chỉnh bộ tiêu chí khảo sát lối sống bài đăng"])
            UC_RP3(["Quản lý tin đăng (Đóng, Mở lại, Gia hạn, Hoàn tất)"])
            UC_RA1(["Ứng tuyển ghép phòng kèm khảo sát cá nhân"])
            UC_RA2(["Tính điểm tương hợp AI 15 chiều & Lọc Dealbreakers"])
            UC_RA3(["Duyệt, Từ chối hoặc Mời thành viên rời nhóm"])
            UC_RC(["Nhắn tin nhóm ở ghép thời gian thực & Rời nhóm"])
        end
    end

    Tenant --> UC_TRL
    Tenant --> UC_TC
    Tenant --> UC_TI
    UC_TI -. "«include»" .-> UC_TQR
    UC_TQR --> VietQR
    Tenant --> UC_TCM

    Tenant --> UC_RP1
    UC_RP1 -. "«extend»" .-> UC_RP2
    Tenant --> UC_RP3
    Tenant --> UC_RA1
    UC_RA1 -. "«include»" .-> UC_RA2
    UC_RA2 --> AIEngine
    Tenant --> UC_RA3
    Tenant --> UC_RC
```

---

### 3.6. Phân hệ 6: Quản trị viên, Kiểm duyệt Đa lớp & Xử lý Vi phạm (Admin)

Phục vụ Quản trị viên (`ROLE_ADMIN`) giám sát vận hành toàn sàn, quản trị tài khoản người dùng, xét duyệt hồ sơ pháp lý chủ trọ, kiểm duyệt các phòng bị hệ thống cảnh báo rủi ro/trộm ảnh và thi hành chế tài xử lý đơn tố cáo vi phạm.

```mermaid
flowchart LR
    Admin["Quản trị viên (Admin)"]

    subgraph AdminModule["Phân hệ Quản trị & Kiểm duyệt Hệ thống"]
        UC_AA(["Xem Dashboard thống kê & Phân tích toàn sàn"])
        UC_AU(["Quản lý tài khoản (Tra cứu, Tạo, Sửa, Khóa/Mở khóa)"])

        UC04(["UC04: Phê duyệt / Từ chối hồ sơ xác minh chủ trọ"])
        UC04a(["Xem thống kê hồ sơ & Xem ảnh giấy tờ bảo mật"])

        UC07(["UC07: Kiểm duyệt tin đăng phòng trọ chờ xét"])
        UC07a(["Xem điểm rủi ro, Chi tiết luật vi phạm & AuditLog"])
        UC07b(["Phê duyệt / Từ chối / Mở khóa phòng vi phạm bản quyền"])

        UC_AR(["Tiếp nhận & Xem chi tiết báo cáo vi phạm (roomSnapshot)"])
        UC_AR_Act(["Thi hành chế tài (DISMISS, WARN_USER, HIDE_ROOM, BAN_USER)"])
    end

    Admin --> UC_AA
    Admin --> UC_AU

    Admin --> UC04
    UC04 -. "«include»" .-> UC04a

    Admin --> UC07
    UC07 -. "«include»" .-> UC07a
    UC07 -. "«include»" .-> UC07b

    Admin --> UC_AR
    UC_AR -. "«include»" .-> UC_AR_Act
```

---

## 4. Bảng Tổng hợp Ma trận Use Case – Tác nhân – Phân hệ

| Phân hệ | Nhóm Use Case chính | Tác nhân tham gia | Controller / Nguồn đối chiếu |
| :--- | :--- | :--- | :--- |
| **1. Xác thực & Tín nhiệm** | Đăng ký OTP, Đăng nhập, Quên mật khẩu, Đổi mật khẩu, Hồ sơ & Khảo sát 15 chiều, KYC CCCD/AI, Thông báo, Báo cáo vi phạm | `Guest`, `User`, `MailSystem`, `AIEngine` | `AuthController`, `UserController`, `KycController`, `NotificationController`, `ReportController` |
| **2. Tìm kiếm Công khai** | Tìm phòng (bản đồ, bán kính, tiện nghi, giá), Xem chi tiết phòng (Watermark), Xem danh bạ chủ trọ, Tìm tin ở ghép | `Guest`, `User` | `RoomPublicController`, `PublicRoomImageController`, `PublicLandlordController`, `PublicUserController`, `AmenityPublicController` |
| **3. Hạ tầng Chủ trọ** | Xác minh giấy tờ nhà, Dashboard thống kê, Quản lý Tòa nhà, Dịch vụ tiện ích, Đăng/Sửa phòng & Kiểm duyệt tự động | `Landlord`, `ModerationEngine` | `LandlordVerificationController`, `LandlordDashboardController`, `LandlordBuildingController`, `LandlordUtilityServiceController`, `LandlordRoomController` |
| **4. Vận hành Chủ trọ** | Quản lý Khách thuê, Mời liên kết tài khoản, Tạo/Điều chỉnh giá/Thanh lý Hợp đồng, Lập & Thu tiền Hóa đơn, Xử lý Khiếu nại | `Landlord` | `LandlordTenantController`, `LandlordContractController`, `LandlordInvoiceController`, `LandlordComplaintController` |
| **5. Cổng Người thuê & AI** | Phản hồi liên kết phòng, Xem hợp đồng/hóa đơn & VietQR, Gửi khiếu nại, Đăng/Quản lý tin ở ghép, Ứng tuyển AI 15D, Chat nhóm WebSocket | `Tenant`, `AIEngine`, `VietQR` | `TenantContractController`, `TenantInvoiceController`, `TenantComplaintController`, `TenantRoommateController`, `RoommateChatWebSocketController` |
| **6. Quản trị & Kiểm duyệt** | Thống kê toàn sàn, Quản lý User (Khóa/Mở khóa), Duyệt hồ sơ xác minh chủ trọ, Duyệt/Mở khóa tin phòng rủi ro, Thi hành chế tài báo cáo vi phạm | `Admin` | `AdminAnalyticsController`, `AdminUserController`, `AdminVerificationController`, `AdminRoomModerationController`, `AdminReportController` |
