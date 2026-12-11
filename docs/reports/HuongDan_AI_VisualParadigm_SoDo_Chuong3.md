# HƯỚNG DẪN SỬ DỤNG VISUAL PARADIGM AI DIAGRAM GENERATOR – CHƯƠNG 3 (ROOMI)

Tài liệu này tổng hợp các **Topic** và **Prompt hướng dẫn chi tiết** được chuẩn hóa trực tiếp từ [Chuong3_PhanTich_ChucNang_BaoMat_KiemDuyet.md](file:///c:/Project/DATN-SeekRoomWeb/DoAnTotNghiep/docs/reports/Chuong3_PhanTich_ChucNang_BaoMat_KiemDuyet.md) để bạn sao chép vào tính năng **AI Diagram Generator** của **Visual Paradigm** cho 4 loại sơ đồ ở Mục 3.5:

1. **Sơ đồ hoạt động (Activity Diagram)**
2. **Sơ đồ tuần tự (Sequence Diagram)**
3. **Sơ đồ trạng thái (State Machine Diagram)**
4. **Sơ đồ giao tiếp (Communication Diagram)**

---

## Mẹo thao tác trên Visual Paradigm AI Diagram Generator

- **Chọn đúng loại sơ đồ** tương ứng với từng phần bên dưới (`Activity Diagram`, `Sequence Diagram`, `State Machine Diagram`, `Communication Diagram`).
- **Cách nhập Topic**:
  - Nếu giao diện chỉ có **1 ô Topic / Prompt**: sao chép toàn bộ nội dung trong khối trích dẫn **Prompt nhập vào ô Topic** (đã gộp sẵn tiêu đề + luồng chi tiết).
  - Nếu giao diện tách **ô Topic** và **ô Description / Details**: nhập dòng **Tên Topic** vào ô Topic, và dán phần **Nội dung hướng dẫn chi tiết** vào ô mô tả.
- **Giữ nguyên tên kỹ thuật**: Các tên lớp (`AuthController`, `RoomRiskScoringService`...) và mã trạng thái (`PENDING_REVIEW`, `LOCKED_STOLEN_IMAGES`...) được giữ nguyên để sơ đồ sinh ra khớp 100% với đặc tả và mã nguồn dự án **Roomi**.
- **Tinh chỉnh nhanh**: Nếu AI của Visual Paradigm gộp thiếu nhánh `else` hoặc quên Swimlane/Fragment (`alt`, `opt`, `loop`), chỉ cần gõ lệnh chỉnh sửa tiếp theo (ví dụ: *"Tách rõ thành 3 swimlane: Chủ trọ, Hệ thống, Admin"* hoặc *"Thêm khối alt cho trường hợp bị từ chối"*).

---

## 1. SƠ ĐỒ HOẠT ĐỘNG (ACTIVITY DIAGRAM)

### 1.1. Topic 1 (Mục 3.5.1.a): Quy trình Đăng ký tài khoản và Xác thực OTP (UC01)

- **Loại sơ đồ**: `Activity Diagram`
- **Tên Topic**: `Quy trình đăng ký tài khoản và xác thực OTP qua Email (UC01)`
- **Prompt nhập vào Visual Paradigm AI**:

```text
Vẽ Activity Diagram có phân chia Swimlanes cho quy trình "Đăng ký tài khoản và xác thực OTP qua Email (UC01)" của hệ thống Roomi.

Các Swimlane gồm: Khách vãng lai (Guest), Hệ thống Roomi (Backend), Hệ thống Email.

Luồng hoạt động chi tiết:
1. Bắt đầu (Initial Node) tại swimlane Khách vãng lai: Người dùng mở màn hình Đăng ký, nhập thông tin cơ bản (họ tên, tên đăng nhập, email, số điện thoại, vai trò ROLE_TENANT hoặc ROLE_LANDLORD, mật khẩu) và nhấn "Gửi mã OTP".
2. Chuyển sang swimlane Hệ thống Roomi: Kiểm tra điều kiện gửi OTP (email đã tồn tại trong CSDL hoặc gửi lại quá nhanh dưới 60 giây).
   - Nhánh [Có - Email trùng hoặc chưa đủ 60 giây]: Trả thông báo lỗi trùng Email hoặc yêu cầu chờ 60 giây, quay lại bước người dùng nhập lại thông tin / chờ gửi lại.
   - Nhánh [Không - Hợp lệ]: Hệ thống sinh mã OTP 6 chữ số ngẫu nhiên bằng SecureRandom, lưu tạm trong RAM (ConcurrentHashMap) với thời hạn 180 giây, đồng thời gửi yêu cầu sang swimlane Hệ thống Email.
3. Tại swimlane Hệ thống Email: Gửi email chứa mã OTP 6 số tới địa chỉ email người dùng.
4. Quay lại swimlane Khách vãng lai: Giao diện đếm ngược 60 giây; người dùng nhập mã OTP 6 chữ số và nhấn "Đăng ký".
5. Chuyển sang swimlane Hệ thống Roomi: Kiểm tra vai trò đăng ký có phải ROLE_ADMIN không.
   - Nhánh [Vai trò là ROLE_ADMIN]: Từ chối với lỗi 403 Forbidden và đi đến Kết thúc thất bại (Flow Final / Activity Final).
   - Nhánh [Không phải ROLE_ADMIN]: Kiểm tra mã OTP (còn tồn tại, chưa quá hạn 180 giây, số lần nhập sai <= 5, và khớp mã).
     * Nhánh [OTP không hợp lệ]: Tăng bộ đếm số lần nhập sai; nếu hết hạn hoặc sai quá 5 lần thì xóa mã OTP; thông báo lỗi và quay lại bước người dùng nhập lại hoặc xin mã mới.
     * Nhánh [OTP hợp lệ]: Xóa ngay mã OTP khỏi RAM (dùng một lần), sau đó kiểm tra trùng username hoặc email trong CSDL.
       - Nếu [Username hoặc Email đã tồn tại]: Báo lỗi trùng tài khoản (409 Conflict) và Kết thúc thất bại.
       - Nếu [Chưa tồn tại]: Mã hóa mật khẩu bằng thuật toán BCrypt, lưu tài khoản mới với trạng thái ACTIVE (enabled = true), trả kết quả đăng ký thành công và Kết thúc (Activity Final).
```

---

### 1.2. Topic 2 (Mục 3.5.1.b): Quy trình Đăng tin phòng trọ, Kiểm duyệt tự động & Admin duyệt (UC05, UC06, UC07)

- **Loại sơ đồ**: `Activity Diagram`
- **Tên Topic**: `Quy trình đăng tin phòng trọ, kiểm duyệt tự động dHash/rủi ro và Admin xét duyệt (UC05, UC06, UC07)`
- **Prompt nhập vào Visual Paradigm AI**:

```text
Vẽ Activity Diagram có phân chia Swimlanes cho quy trình "Đăng tin phòng trọ, Kiểm duyệt tự động và Admin duyệt tin (UC05, UC06, UC07)" của hệ thống Roomi.

Các Swimlane gồm: Chủ trọ (Landlord), Hệ thống Kiểm duyệt tự động (Roomi Backend), Quản trị viên (Admin).

Luồng hoạt động chi tiết:
1. Bắt đầu tại swimlane Chủ trọ: Chủ trọ mở biểu mẫu Đăng tin phòng trọ, chọn tòa nhà (hoặc phòng độc lập) và tải lên các ảnh chụp thực tế của phòng.
2. Tại swimlane Hệ thống: Tính mã băm cảm nhận dHash 64-bit cho từng ảnh, lưu ảnh gốc vào kho lưu trữ riêng tư và đối soát dHash với ảnh của các chủ trọ khác.
   - Nhánh [Phát hiện trùng ảnh (Hamming <= 8)]: Gắn cờ cảnh báo sớm trùng lặp bản quyền trên giao diện, đồng thời vẫn tạo URL ảnh có đóng dấu Watermark động.
   - Nhánh [Không trùng]: Tạo URL ảnh có đóng dấu Watermark động.
3. Tại swimlane Chủ trọ: Điền thông tin phòng (tên phòng, tầng, diện tích, giá thuê, tiền cọc, sức chứa, tiện nghi, dịch vụ, mô tả, vị trí) và nhấn "Lưu / Đăng tin".
4. Tại swimlane Hệ thống: Kiểm tra dữ liệu đầu vào hợp lệ (tên phòng không trùng, giá > 0, diện tích > 0, tối thiểu 3 ảnh nếu chọn công khai isPublic = true).
   - Nhánh [Không hợp lệ]: Trả lỗi nhập liệu hoặc thiếu ảnh, quay lại để Chủ trọ chỉnh sửa biểu mẫu.
   - Nhánh [Hợp lệ]: Kích hoạt UC06 - Hệ thống kiểm duyệt tự động: chấm điểm rủi ro văn bản (SĐT +25, link MXH +30, số tài khoản/giục cọc +40), kiểm tra bất thường giá/cọc (giá < 500k +30, cọc > 3x giá +20, cọc = 0 +10) và đối soát bản quyền ảnh dHash (Hamming <= 8).
5. Tại Decision Node kiểm tra kết quả UC06:
   - Nhánh [Trùng ảnh chủ trọ khác]: Gán 100 điểm rủi ro, moderationStatus = LOCKED_STOLEN_IMAGES, status = STOPPED, isPublic = false; lưu phòng và ghi RoomAuditLog; trả lỗi 403 Forbidden và Kết thúc (Tin bị khóa bản quyền).
   - Nhánh [Không trùng ảnh và riskScore > 60]: Gán moderationStatus = REJECTED, status = STOPPED, isPublic = false; lưu phòng và ghi RoomAuditLog; trả lỗi 400 Bad Request và Kết thúc (Tin bị từ chối tự động).
   - Nhánh [Không trùng ảnh và riskScore < 30]: Gán moderationStatus = APPROVED, status = AVAILABLE, isPublic = true; lưu phòng và ghi RoomAuditLog; Kết thúc (Tin hiển thị công khai).
   - Nhánh [Không trùng ảnh và 30 <= riskScore <= 60]: Gán moderationStatus = PENDING_REVIEW, isPublic = false; lưu phòng và ghi RoomAuditLog (CREATED), đẩy vào hàng đợi chờ Admin duyệt.
6. Chuyển sang swimlane Quản trị viên (UC07): Admin mở chi tiết phòng chờ xét, xem phân tích các luật rủi ro (riskEvaluation) và lịch sử RoomAuditLog, sau đó ra quyết định:
   - Nhánh [Phê duyệt]: Hệ thống cập nhật moderationStatus = APPROVED, status = AVAILABLE, isPublic = true, ghi RoomAuditLog (MODERATION_APPROVED) và Kết thúc (Tin hiển thị công khai).
   - Nhánh [Từ chối]: Admin nhập lý do; hệ thống cập nhật moderationStatus = REJECTED, status = STOPPED, isPublic = false, ghi RoomAuditLog (MODERATION_REJECTED) và Kết thúc (Tin bị từ chối).
```

---

### 1.3. Topic 3 (Mục 3.5.1.c): Quy trình Gửi báo cáo vi phạm và Thi hành chế tài (UC19)

- **Loại sơ đồ**: `Activity Diagram`
- **Tên Topic**: `Quy trình gửi báo cáo vi phạm và Admin thi hành chế tài xử lý (UC19)`
- **Prompt nhập vào Visual Paradigm AI**:

```text
Vẽ Activity Diagram có phân chia Swimlanes cho quy trình "Gửi báo cáo vi phạm và Thi hành chế tài (UC19)" của hệ thống Roomi.

Các Swimlane gồm: Người báo cáo (Tenant / Landlord), Hệ thống Roomi, Quản trị viên (Admin).

Luồng hoạt động chi tiết:
1. Bắt đầu tại swimlane Người báo cáo: Người dùng mở biểu mẫu Báo cáo vi phạm (từ trang chi tiết phòng hoặc trang Lịch sử báo cáo), chọn chủ trọ bị tố cáo và phòng tham chiếu (tùy chọn).
2. Người dùng chọn loại vi phạm (DEPOSIT_FRAUD, FAKE_INFO, HARASSMENT, OTHER), nhập mô tả chi tiết, tải lên tối đa 5 ảnh bằng chứng và nhấn "Gửi báo cáo".
3. Chuyển sang swimlane Hệ thống Roomi: Kiểm tra tính hợp lệ (không tự báo cáo chính mình, không báo cáo tài khoản ROLE_ADMIN, không trùng đơn PENDING đối với cùng chủ trọ, phòng đính kèm phải thuộc chủ trọ đó).
   - Nhánh [Không hợp lệ]: Trả lỗi nghiệp vụ tương ứng (400/403/409) và Kết thúc dừng gửi đơn.
   - Nhánh [Hợp lệ]: Chụp ảnh ngữ cảnh phòng tại thời điểm gửi (roomSnapshot nếu có phòng đính kèm), sinh mã đơn BCxxxxxx và lưu LandlordReport với trạng thái PENDING.
4. Chuyển sang swimlane Quản trị viên: Admin mở chi tiết đơn báo cáo, xem ảnh bằng chứng, roomSnapshot và tổng số lần chủ trọ bị báo xấu, sau đó chọn 1 trong 4 biện pháp xử lý kèm ghi chú kết luận:
   - Nhánh [DISMISS - Bác bỏ đơn]: Hệ thống chuyển trạng thái đơn sang REJECTED.
   - Nhánh [WARN_USER - Cảnh báo xấu]: Hệ thống tăng warningCount, bật cờ hasBadWarning công khai cho chủ trọ, chuyển đơn sang RESOLVED.
   - Nhánh [HIDE_ROOM - Ẩn phòng vi phạm]: Hệ thống ẩn và chuyển phòng đính kèm sang STOPPED, ghi RoomAuditLog, cảnh báo chủ trọ, chuyển đơn sang RESOLVED.
   - Nhánh [BAN_USER - Khóa vĩnh viễn chủ trọ]: Hệ thống khóa tài khoản chủ trọ (LOCKED, enabled = false), thu hồi toàn bộ RefreshToken, ẩn và dừng toàn bộ phòng của chủ trọ đó, tự động giải quyết tất cả đơn PENDING khác liên quan, chuyển đơn sang RESOLVED.
5. Hợp nhất (Merge Node) tại swimlane Hệ thống Roomi: Tạo và gửi thông báo (Notification) kết quả xử lý tới Người báo cáo và Chủ trọ liên quan, rồi Kết thúc (Activity Final).
```

---

### 1.4. Topic 4 (Bổ sung từ Đặc tả UC03 & UC04): Quy trình Xác minh chủ trọ và Admin duyệt giấy tờ nhà

> [!NOTE]
> Topic này không nằm trong mục `3.5.1` của file gốc (chỉ có `3.5.1.a, b, c`), nhưng có đầy đủ đặc tả ở mục `3.4.2 (2 & 3)` nếu bạn muốn vẽ bổ sung Activity Diagram cho **UC03 & UC04**.

- **Loại sơ đồ**: `Activity Diagram`
- **Tên Topic**: `Quy trình chủ trọ nộp hồ sơ xác minh giấy tờ nhà và Admin phê duyệt (UC03, UC04)`
- **Prompt nhập vào Visual Paradigm AI**:

```text
Vẽ Activity Diagram có phân chia Swimlanes cho quy trình "Xác minh chủ trọ bằng giấy tờ nhà và Admin xét duyệt (UC03, UC04)" của hệ thống Roomi.

Các Swimlane gồm: Chủ trọ (Landlord), Hệ thống Roomi, Quản trị viên (Admin).

Luồng hoạt động chi tiết:
1. Bắt đầu tại swimlane Chủ trọ: Chủ trọ mở trang Xác minh danh tính, chọn loại hồ sơ (OWNERSHIP_CERTIFICATE hoặc AUTHORIZATION_CONTRACT), nhập địa chỉ bất động sản, số hiệu giấy tờ, ghi chú, chọn tối thiểu 1 ảnh minh chứng và nhấn "Gửi hồ sơ xác minh".
2. Tại swimlane Hệ thống Roomi: Kiểm tra tính hợp lệ của tệp tin (không rỗng, đúng định dạng ảnh, dung lượng hợp lệ, chống Path Traversal).
   - Nhánh [Tệp không hợp lệ / Thiếu ảnh]: Trả lỗi (FILE_EMPTY / INVALID_FILE_TYPE / FILE_SIZE_EXCEEDED) và quay lại để Chủ trọ chọn lại tệp.
   - Nhánh [Hợp lệ]: Lưu tệp vào vùng lưu trữ riêng tư tách biệt (landlord_verifications) kèm UUID fileKey duy nhất, tạo bản ghi LandlordVerification trạng thái PENDING, xóa lý do từ chối cũ và cập nhật User.landlordVerificationStatus = PENDING.
3. Chuyển sang swimlane Quản trị viên (UC04): Admin mở trang Phê duyệt Xác minh Chủ trọ, xem thống kê (total, pending, verified, rejected), lọc hồ sơ PENDING và chọn xem chi tiết một hồ sơ.
4. Tại swimlane Hệ thống Roomi: Kiểm tra quyền ROLE_ADMIN và trả luồng xem ảnh trực tiếp từ kho lưu trữ riêng tư (kèm header Cache-Control: private, no-cache, no-store).
5. Tại swimlane Quản trị viên: Đối chiếu thông tin và chọn quyết định:
   - Nhánh [Phê duyệt]: Hệ thống cập nhật hồ sơ sang VERIFIED, lưu verifiedBy và verifiedAt, bật cờ landlordVerified = true cho tài khoản chủ trọ để hiển thị huy hiệu xác minh; Kết thúc thành công.
   - Nhánh [Từ chối]: Admin nhập lý do từ chối bắt buộc; hệ thống cập nhật hồ sơ và tài khoản sang REJECTED, lưu rejectionReason, đặt landlordVerified = false; gửi thông báo để Chủ trọ có thể xem lý do và nộp lại hồ sơ mới; Kết thúc.
```

---

## 2. SƠ ĐỒ TUẦN TỰ (SEQUENCE DIAGRAM)

> [!IMPORTANT]
> **Quy chuẩn tối ưu cho Visual Paradigm AI Diagram Generator**:
> 1. **Tách nhỏ sơ đồ (~12–18 bước/sơ đồ)**: Tránh dồn 35–45 bước vào 1 lần sinh khiến AI tự nén sơ đồ và cắt mất mũi tên trả về.
> 2. **Chỉ vẽ Luồng chính (Main Success Flow)** và dùng chuẩn **BCE (`<<boundary>>`, `<<control>>`, `<<entity>>`)**.
> 3. **Dùng từ khóa UML tường minh `Call` và `Reply Message (dashed return arrow)`**: Viết rõ từng cặp gọi đi – trả về sát nhau để AI sinh đúng mũi tên nét đứt quay lại.
>
> **Câu lệnh Follow-up (dán thêm vào ô chat AI của Visual Paradigm nếu sơ đồ sinh ra vẫn thiếu mũi tên nét đứt)**:
> ```text
> Update this sequence diagram to add explicit dashed UML Reply/Return messages (return arrow) for every synchronous Call message: Entity returns data to Control, Control returns DTO/result to Boundary, and Boundary returns UI feedback to Actor. Keep only the main success flow.
> ```

---

### 2.1. Nhóm UC01 – Đăng ký và xác thực OTP

#### 2.1a. Topic 1A (Mục 3.5.2.a - Phần 1): Gửi mã OTP đăng ký qua Email (UC01)

- **Loại sơ đồ**: `Sequence Diagram`
- **Tên Topic**: `UC01 - Phần 1: Gửi mã OTP đăng ký tài khoản qua Email`
- **Prompt nhập vào Visual Paradigm AI**:

```text
Generate a UML 2.5 Sequence Diagram (Main Success Flow only, no alt blocks) using BCE lifelines for "UC01 - Send Registration OTP" in the Roomi system.
IMPORTANT: Every synchronous Call message must have an explicit dashed UML Reply Message (return arrow) immediately returning to the caller.

Actors & Lifelines (left to right):
- Actor: Guest
- <<boundary>> RegisterPage
- <<control>> AuthController
- <<control>> InMemoryOtpService
- <<boundary>> EmailService
- <<entity>> User
- <<entity>> OtpEntry

Step-by-step Call and Reply sequence:
1. Call: Guest -> RegisterPage : Nhập email và nhấn "Gửi mã OTP"
2. Call: RegisterPage -> AuthController : POST /api/v1/auth/otp/send-register (SendOtpRequest)
3. Call: AuthController -> InMemoryOtpService : sendRegistrationOtp(email)
4. Call: InMemoryOtpService -> User : existsByEmail(cleanEmail)
5. Reply: (dashed return arrow): User --> InMemoryOtpService : return false (email chưa tồn tại)
6. Call: InMemoryOtpService -> OtpEntry : getLastSentTime(cleanEmail)
7. Reply: (dashed return arrow): OtpEntry --> InMemoryOtpService : return valid (đủ thời gian chờ >= 60s)
8. Call: InMemoryOtpService -> OtpEntry : save(cleanEmail, otpCode 6 số, TTL 180s)
9. Reply (dashed return arrow): OtpEntry --> InMemoryOtpService : return saved OtpEntry
10. Call: InMemoryOtpService -> EmailService : sendRegistrationOtp(cleanEmail, otpCode)
11. Async Message: EmailService ->> Guest : Gửi Email chứa mã OTP 6 chữ số
12. Reply (dashed return arrow): EmailService --> InMemoryOtpService : return void (đã gửi email)
13. Reply (dashed return arrow): InMemoryOtpService --> AuthController : return void (hoàn tất cấp OTP)
14. Reply (dashed return arrow): AuthController --> RegisterPage : return 200 OK
15. Reply (dashed return arrow): RegisterPage --> Guest : Hiển thị thông báo đã gửi OTP & đếm ngược 60s
```

#### 2.1b. Topic 1B (Mục 3.5.2.a - Phần 2): Xác thực OTP và Tạo tài khoản (UC01)

- **Loại sơ đồ**: `Sequence Diagram`
- **Tên Topic**: `UC01 - Phần 2: Xác thực OTP và Tạo tài khoản mới`
- **Prompt nhập vào Visual Paradigm AI**:

```text
Generate a UML 2.5 Sequence Diagram (Main Success Flow only, no alt blocks) using BCE lifelines for "UC01 - Verify OTP and Register Account" in the Roomi system.
IMPORTANT: Every synchronous Call message must have an explicit dashed UML Reply Message (return arrow) returning to the caller.

Actors & Lifelines (left to right):
- Actor: Guest
- <<boundary>> RegisterPage
- <<control>> AuthController
- <<control>> AuthService
- <<control>> InMemoryOtpService
- <<entity>> OtpEntry
- <<entity>> User

Step-by-step Call and Reply sequence:
1. Call: Guest -> RegisterPage : Nhập thông tin tài khoản + otpCode & nhấn "Đăng ký"
2. Call: RegisterPage -> AuthController : POST /api/v1/auth/register (RegisterRequest)
3. Call: AuthController -> AuthService : register(RegisterRequest)
4. Call: AuthService -> User : existsByUsername & existsByEmail
5. Reply (dashed return arrow): User --> AuthService : return false (chưa tồn tại)
6. Call: AuthService -> InMemoryOtpService : verifyRegistrationOtp(email, otpCode)
7. Call: InMemoryOtpService -> OtpEntry : getAndVerify(cleanEmail, otpCode)
8. Reply (dashed return arrow): OtpEntry --> InMemoryOtpService : return valid OtpEntry (còn hạn 180s, sai <= 5 lần)
9. Call: InMemoryOtpService -> OtpEntry : remove(cleanEmail) (One-Time Use)
10. Reply (dashed return arrow): OtpEntry --> InMemoryOtpService : return removed
11. Reply (dashed return arrow): InMemoryOtpService --> AuthService : return void (xác thực OTP thành công)
12. Call: AuthService -> User : save(User{role!=ADMIN, BCrypt password, status=ACTIVE})
13. Reply (dashed return arrow): User --> AuthService : return saved User entity
14. Reply (dashed return arrow): AuthService --> AuthController : return UserDto
15. Reply (dashed return arrow): AuthController --> RegisterPage : return 200 OK (UserDto)
16. Reply (dashed return arrow): RegisterPage --> Guest : Thông báo đăng ký thành công & chuyển trang /login
```

---

### 2.2. Nhóm UC03 & UC04 – Xác minh chủ trọ & Admin duyệt giấy tờ nhà

#### 2.2a. Topic 2A (Mục 3.5.2.b - Phần 1): Chủ trọ nộp hồ sơ xác minh giấy tờ nhà (UC03)

- **Loại sơ đồ**: `Sequence Diagram`
- **Tên Topic**: `UC03: Chủ trọ nộp hồ sơ xác minh giấy tờ nhà`
- **Prompt nhập vào Visual Paradigm AI**:

```text
Generate a UML 2.5 Sequence Diagram (Main Success Flow only, no alt blocks) using BCE lifelines for "UC03 - Landlord Submit Verification Documents" in the Roomi system.
IMPORTANT: Every synchronous Call message must have an explicit dashed UML Reply Message (return arrow) returning to the caller.

Actors & Lifelines (left to right):
- Actor: Landlord
- <<boundary>> LandlordVerificationPage
- <<control>> LandlordVerificationController
- <<control>> LandlordVerificationService
- <<control>> SecureStorageService
- <<entity>> User
- <<entity>> LandlordVerification

Step-by-step Call and Reply sequence:
1. Call: Landlord -> LandlordVerificationPage : Chọn loại giấy tờ, nhập địa chỉ/số hiệu, chọn ảnh & nhấn "Gửi hồ sơ"
2. Call: LandlordVerificationPage -> LandlordVerificationController : POST /api/v1/landlord/verification/submit (Multipart files)
3. Call: LandlordVerificationController -> LandlordVerificationService : submitVerification(landlordId, type, info, files)
4. Call: LandlordVerificationService -> User : findById(landlordId)
5. Reply (dashed return arrow): User --> LandlordVerificationService : return User entity
6. Call: LandlordVerificationService -> LandlordVerification : save(LandlordVerification{status=PENDING})
7. Reply (dashed return arrow): LandlordVerification --> LandlordVerificationService : return saved LandlordVerification
8. Loop [for each file in files]:
   - Call: LandlordVerificationService -> SecureStorageService : storeSecureFile(file, "landlord_verifications")
   - Reply (dashed return arrow): SecureStorageService --> LandlordVerificationService : return StoredFileInfo(fileKey, storagePath)
   - Call: LandlordVerificationService -> LandlordVerification : saveDocument(fileKey, storagePath)
   - Reply (dashed return arrow): LandlordVerification --> LandlordVerificationService : return saved Document
9. Call: LandlordVerificationService -> User : update(landlordVerificationStatus=PENDING)
10. Reply (dashed return arrow): User --> LandlordVerificationService : return updated User
11. Reply (dashed return arrow): LandlordVerificationService --> LandlordVerificationController : return LandlordVerificationResponse
12. Reply (dashed return arrow): LandlordVerificationController --> LandlordVerificationPage : return 200 OK (LandlordVerificationResponse)
13. Reply (dashed return arrow): LandlordVerificationPage --> Landlord : Hiển thị trạng thái "Đang chờ xét duyệt" (PENDING)
```

#### 2.2b. Topic 2B (Mục 3.5.2.b - Phần 2): Admin xem tài liệu bảo mật và phê duyệt (UC04)

- **Loại sơ đồ**: `Sequence Diagram`
- **Tên Topic**: `UC04: Admin xem tài liệu bảo mật và phê duyệt hồ sơ chủ trọ`
- **Prompt nhập vào Visual Paradigm AI**:

```text
Generate a UML 2.5 Sequence Diagram (Main Success Flow only, no alt blocks) using BCE lifelines for "UC04 - Admin View Secure Document and Approve Verification" in the Roomi system.
IMPORTANT: Every synchronous Call message must have an explicit dashed UML Reply Message (return arrow) returning to the caller.

Actors & Lifelines (left to right):
- Actor: Admin
- <<boundary>> AdminVerificationsPage
- <<control>> AdminVerificationController
- <<control>> LandlordVerificationService
- <<control>> SecureStorageService
- <<entity>> LandlordVerification
- <<entity>> User

Step-by-step Call and Reply sequence:
1. Call: Admin -> AdminVerificationsPage : Chọn xem chi tiết một hồ sơ xác minh
2. Call: AdminVerificationsPage -> AdminVerificationController : GET /api/v1/admin/verifications/document/{fileKey}
3. Call: AdminVerificationController -> LandlordVerificationService : loadDocumentForView(adminId, ROLE_ADMIN, fileKey)
4. Call: LandlordVerificationService -> LandlordVerification : findDocumentByFileKey(fileKey)
5. Reply (dashed return arrow): LandlordVerification --> LandlordVerificationService : return Document(storagePath)
6. Call: LandlordVerificationService -> SecureStorageService : loadSecureFileAsResource(storagePath)
7. Reply (dashed return arrow): SecureStorageService --> LandlordVerificationService : return Resource (ảnh gốc)
8. Reply (dashed return arrow): LandlordVerificationService --> AdminVerificationController : return KycFileResource
9. Reply (dashed return arrow): AdminVerificationController --> AdminVerificationsPage : return 200 OK (Stream ảnh + Cache-Control: private, no-store)
10. Reply (dashed return arrow): AdminVerificationsPage --> Admin : Hiển thị chi tiết hồ sơ và ảnh giấy tờ bảo mật

11. Call: Admin -> AdminVerificationsPage : Đối chiếu hợp lệ & nhấn "Phê duyệt"
12. Call: AdminVerificationsPage -> AdminVerificationController : POST /api/v1/admin/verifications/{id}/approve
13. Call: AdminVerificationController -> LandlordVerificationService : approveVerification(adminId, id)
14. Call: LandlordVerificationService -> LandlordVerification : update(status=VERIFIED, verifiedBy, verifiedAt)
15. Reply (dashed return arrow): LandlordVerification --> LandlordVerificationService : return updated LandlordVerification
16. Call: LandlordVerificationService -> User : update(landlordVerified=true, landlordVerificationStatus=VERIFIED)
17. Reply (dashed return arrow): User --> LandlordVerificationService : return updated User
18. Reply (dashed return arrow): LandlordVerificationService --> AdminVerificationController : return LandlordVerificationResponse(VERIFIED)
19. Reply (dashed return arrow): AdminVerificationController --> AdminVerificationsPage : return 200 OK (LandlordVerificationResponse)
20. Reply (dashed return arrow): AdminVerificationsPage --> Admin : Thông báo phê duyệt thành công & cấp huy hiệu Chủ trọ xác minh
```

---

### 2.3. Nhóm UC05, UC06 & UC07 – Đăng tin, Kiểm duyệt tự động & Admin duyệt tin

#### 2.3a. Topic 3A (Mục 3.5.2.c - Phần 1): Tải ảnh dHash/Watermark, Đăng tin và Kiểm duyệt tự động (UC05 & UC06)

- **Loại sơ đồ**: `Sequence Diagram`
- **Tên Topic**: `UC05 & UC06: Tải ảnh Watermark và Đăng tin qua bộ kiểm duyệt rủi ro tự động`
- **Prompt nhập vào Visual Paradigm AI**:

```text
Generate a UML 2.5 Sequence Diagram (Main Success Flow only, no alt blocks) using BCE lifelines for "UC05 & UC06 - Upload Watermarked Images, Create Room & Auto Risk Moderation" in the Roomi system.
IMPORTANT: Every synchronous Call message must have an explicit dashed UML Reply Message (return arrow) returning to the caller.

Actors & Lifelines (left to right):
- Actor: Landlord
- <<boundary>> RoomFormModal
- <<control>> LandlordRoomController
- <<control>> RoomService
- <<control>> RoomRiskScoringService
- <<entity>> Room
- <<entity>> RoomImage
- <<entity>> RoomAuditLog

Step-by-step Call and Reply sequence:
1. Call: Landlord -> RoomFormModal : Chọn ảnh chụp thực tế phòng trọ
2. Call: RoomFormModal -> LandlordRoomController : POST /api/v1/landlord/rooms/upload-images
3. Call: LandlordRoomController -> RoomService : uploadRoomImages(landlordId, files)
4. Call: RoomService -> RoomImage : findImagesOfOtherLandlords(landlordId)
5. Reply (dashed return arrow): RoomImage --> RoomService : return List<RoomImage> (dHash chủ trọ khác)
6. Reply (dashed return arrow): RoomService --> LandlordRoomController : return List<UploadedRoomImageResponse> (watermarkedUrl, imageHash)
7. Reply (dashed return arrow): LandlordRoomController --> RoomFormModal : return 200 OK (URL Watermark)
8. Reply (dashed return arrow): RoomFormModal --> Landlord : Hiển thị ảnh đã gắn Watermark

9. Call: Landlord -> RoomFormModal : Điền thông tin phòng & nhấn "Lưu phòng"
10. Call: RoomFormModal -> LandlordRoomController : POST /api/v1/landlord/rooms (RoomRequest)
11. Call: LandlordRoomController -> RoomService : createRoom(RoomRequest)
12. Call: RoomService -> RoomRiskScoringService : evaluateRoomRisk(landlordId, null, request)
13. Call: RoomRiskScoringService -> RoomImage : findImagesOfOtherLandlords(landlordId)
14. Reply (dashed return arrow): RoomImage --> RoomRiskScoringService : return List<RoomImage> (đối soát Hamming <= 8)
15. Reply (dashed return arrow): RoomRiskScoringService --> RoomService : return RoomRiskEvaluationResult (30 <= riskScore <= 60, PENDING_REVIEW)
16. Call: RoomService -> Room : save(Room{moderationStatus=PENDING_REVIEW, isPublic=false})
17. Reply (dashed return arrow): Room --> RoomService : return saved Room
18. Call: RoomService -> RoomImage : saveAll(List<RoomImage>)
19. Reply (dashed return arrow): RoomImage --> RoomService : return saved RoomImages
20. Call: RoomService -> RoomAuditLog : save(RoomAuditLog{action=CREATED, riskScore})
21. Reply (dashed return arrow): RoomAuditLog --> RoomService : return saved RoomAuditLog
22. Reply (dashed return arrow): RoomService --> LandlordRoomController : return RoomResponse (PENDING_REVIEW)
23. Reply (dashed return arrow): LandlordRoomController --> RoomFormModal : return 200 OK (RoomResponse)
24. Reply (dashed return arrow): RoomFormModal --> Landlord : Thông báo đã lưu tin & đang chờ Admin xét duyệt
```

#### 2.3b. Topic 3B (Mục 3.5.2.c - Phần 2): Admin xem hồ sơ rủi ro và phê duyệt tin đăng (UC07)

- **Loại sơ đồ**: `Sequence Diagram`
- **Tên Topic**: `UC07: Admin xem phân tích rủi ro và phê duyệt tin đăng chờ xét`
- **Prompt nhập vào Visual Paradigm AI**:

```text
Generate a UML 2.5 Sequence Diagram (Main Success Flow only, no alt blocks) using BCE lifelines for "UC07 - Admin Review Risk Profile and Approve Room Listing" in the Roomi system.
IMPORTANT: Every synchronous Call message must have an explicit dashed UML Reply Message (return arrow) returning to the caller.

Actors & Lifelines (left to right):
- Actor: Admin
- <<boundary>> AdminRoomModerationPage
- <<control>> AdminRoomModerationController
- <<entity>> Room
- <<entity>> RoomAuditLog

Step-by-step Call and Reply sequence:
1. Call: Admin -> AdminRoomModerationPage : Mở hàng đợi kiểm duyệt & chọn chi tiết phòng PENDING_REVIEW
2. Call: AdminRoomModerationPage -> AdminRoomModerationController : GET /api/v1/admin/rooms/{id}/moderation-detail
3. Call: AdminRoomModerationController -> Room : findById(id)
4. Reply (dashed return arrow): Room --> AdminRoomModerationController : return Room (kèm riskEvaluationDetails)
5. Call: AdminRoomModerationController -> RoomAuditLog : findByRoomIdOrderByCreatedAtDesc(id)
6. Reply (dashed return arrow): RoomAuditLog --> AdminRoomModerationController : return List<RoomAuditLog>
7. Reply (dashed return arrow): AdminRoomModerationController --> AdminRoomModerationPage : return 200 OK (RoomModerationDetailResponse)
8. Reply (dashed return arrow): AdminRoomModerationPage --> Admin : Hiển thị chi tiết phòng, điểm rủi ro & Timeline lịch sử

9. Call: Admin -> AdminRoomModerationPage : Xác minh hợp lệ & nhấn "Phê duyệt"
10. Call: AdminRoomModerationPage -> AdminRoomModerationController : POST /api/v1/admin/rooms/{id}/approve
11. Call: AdminRoomModerationController -> Room : update(moderationStatus=APPROVED, status=AVAILABLE, isPublic=true)
12. Reply (dashed return arrow): Room --> AdminRoomModerationController : return updated Room
13. Call: AdminRoomModerationController -> RoomAuditLog : save(RoomAuditLog{action=MODERATION_APPROVED})
14. Reply (dashed return arrow): RoomAuditLog --> AdminRoomModerationController : return saved RoomAuditLog
15. Reply (dashed return arrow): AdminRoomModerationController --> AdminRoomModerationPage : return 200 OK (RoomResponse)
16. Reply (dashed return arrow): AdminRoomModerationPage --> Admin : Thông báo phê duyệt thành công & tin hiển thị công khai
```

---

### 2.4. Nhóm UC19 – Gửi báo cáo vi phạm & Xử lý chế tài

#### 2.4a. Topic 4A (Mục 3.5.2.d - Phần 1): Người dùng tải ảnh bằng chứng và gửi đơn báo cáo vi phạm (UC19)

- **Loại sơ đồ**: `Sequence Diagram`
- **Tên Topic**: `UC19 - Phần 1: Tải ảnh bằng chứng và gửi đơn báo cáo vi phạm`
- **Prompt nhập vào Visual Paradigm AI**:

```text
Generate a UML 2.5 Sequence Diagram (Main Success Flow only, no alt blocks) using BCE lifelines for "UC19 - Upload Evidence and Submit Violation Report" in the Roomi system.
IMPORTANT: Every synchronous Call message must have an explicit dashed UML Reply Message (return arrow) returning to the caller.

Actors & Lifelines (left to right):
- Actor: Reporter
- <<boundary>> ReportModal
- <<control>> FileController
- <<control>> ReportController
- <<control>> ReportService
- <<entity>> User
- <<entity>> Room
- <<entity>> LandlordReport

Step-by-step Call and Reply sequence:
1. Call: Reporter -> ReportModal : Chọn tối đa 5 ảnh bằng chứng
2. Call: ReportModal -> FileController : POST /api/v1/files/upload-multiple?folder=reports
3. Reply (dashed return arrow): FileController --> ReportModal : return 200 OK (List<String> evidenceImageUrls)
4. Reply (dashed return arrow): ReportModal --> Reporter : Hiển thị danh sách ảnh bằng chứng

5. Call: Reporter -> ReportModal : Chọn chủ trọ, loại vi phạm, mô tả (+ phòng) & nhấn "Gửi báo cáo"
6. Call: ReportModal -> ReportController : POST /api/v1/reports (CreateReportRequest)
7. Call: ReportController -> ReportService : createReport(CreateReportRequest)
8. Call: ReportService -> User : findById(landlordId)
9. Reply (dashed return arrow): User --> ReportService : return User chủ trọ hợp lệ
10. Call: ReportService -> LandlordReport : existsByReporterIdAndLandlordIdAndStatus(PENDING)
11. Reply (dashed return arrow): LandlordReport --> ReportService : return false (không trùng đơn PENDING)
12. Call: ReportService -> Room : findById(roomId)
13. Reply (dashed return arrow): Room --> ReportService : return Room entity (để chụp roomSnapshot JSON)
14. Call: ReportService -> LandlordReport : save(LandlordReport{code=BCxxxxxx, status=PENDING, roomSnapshot})
15. Reply (dashed return arrow): LandlordReport --> ReportService : return saved LandlordReport (BCxxxxxx)
16. Reply (dashed return arrow): ReportService --> ReportController : return ReportResponse
17. Reply (dashed return arrow): ReportController --> ReportModal : return 200 OK (ReportResponse)
18. Reply (dashed return arrow): ReportModal --> Reporter : Thông báo gửi đơn báo cáo BCxxxxxx thành công
```

#### 2.4b. Topic 4B (Mục 3.5.2.d - Phần 2): Admin xem chi tiết và thi hành chế tài xử lý báo cáo (UC19)

- **Loại sơ đồ**: `Sequence Diagram`
- **Tên Topic**: `UC19 - Phần 2: Admin xem chi tiết và thi hành chế tài xử lý báo cáo`
- **Prompt nhập vào Visual Paradigm AI**:

```text
Generate a UML 2.5 Sequence Diagram (Main Success Flow only, no alt blocks) using BCE lifelines for "UC19 - Admin Review and Enforce Violation Report" in the Roomi system.
IMPORTANT: Every synchronous Call message must have an explicit dashed UML Reply Message (return arrow) returning to the caller.

Actors & Lifelines (left to right):
- Actor: Admin
- <<boundary>> AdminReportsPage
- <<control>> AdminReportController
- <<control>> ReportService
- <<entity>> LandlordReport
- <<entity>> Room
- <<entity>> User
- <<entity>> Notification

Step-by-step Call and Reply sequence:
1. Call: Admin -> AdminReportsPage : Chọn đơn báo cáo để xem chi tiết
2. Call: AdminReportsPage -> AdminReportController : GET /api/v1/admin/reports/{id}
3. Call: AdminReportController -> ReportService : getAdminReportById(id)
4. Call: ReportService -> LandlordReport : findDetailById(id) & countReportsByLandlordId
5. Reply (dashed return arrow): LandlordReport --> ReportService : return LandlordReport + tổng số lần bị báo xấu
6. Reply (dashed return arrow): ReportService --> AdminReportController : return ReportResponse
7. Reply (dashed return arrow): AdminReportController --> AdminReportsPage : return 200 OK (ReportResponse)
8. Reply (dashed return arrow): AdminReportsPage --> Admin : Hiển thị chi tiết đơn, ảnh bằng chứng & roomSnapshot

9. Call: Admin -> AdminReportsPage : Chọn chế tài (HIDE_ROOM / WARN_USER / BAN_USER), nhập ghi chú & nhấn "Xác nhận"
10. Call: AdminReportsPage -> AdminReportController : POST /api/v1/admin/reports/{id}/enforce (EnforceReportRequest)
11. Call: AdminReportController -> ReportService : enforceReport(id, EnforceReportRequest)
12. Call: ReportService -> LandlordReport : findDetailById(id)
13. Reply (dashed return arrow): LandlordReport --> ReportService : return LandlordReport (PENDING)
14. Call: ReportService -> Room : Ẩn phòng vi phạm (isPublic=false, status=STOPPED) & ghi RoomAuditLog
15. Reply (dashed return arrow): Room --> ReportService : return updated Room
16. Call: ReportService -> User : Áp dụng cảnh báo/khóa tài khoản chủ trọ (warningCount / status=LOCKED)
17. Reply (dashed return arrow): User --> ReportService : return updated User
18. Call: ReportService -> LandlordReport : update(status=RESOLVED, conclusionNote)
19. Reply (dashed return arrow): LandlordReport --> ReportService : return updated LandlordReport
20. Call: ReportService -> Notification : saveAll(Notification cho Reporter và Landlord)
21. Reply (dashed return arrow): Notification --> ReportService : return saved Notifications
22. Reply (dashed return arrow): ReportService --> AdminReportController : return ReportResponse (RESOLVED)
23. Reply (dashed return arrow): AdminReportController --> AdminReportsPage : return 200 OK (ReportResponse)
24. Reply (dashed return arrow): AdminReportsPage --> Admin : Thông báo thi hành chế tài thành công & cập nhật danh sách
```

---

## 3. SƠ ĐỒ TRẠNG THÁI (STATE MACHINE DIAGRAM)

### 3.1. Topic 1 (Mục 3.5.3.a): Trạng thái hồ sơ xác minh chủ trọ (UC03, UC04)

- **Loại sơ đồ**: `State Machine Diagram`
- **Tên Topic**: `Vòng đời trạng thái Hồ sơ xác minh chủ trọ (UC03, UC04)`
- **Prompt nhập vào Visual Paradigm AI**:

```text
Vẽ State Machine Diagram mô tả vòng đời trạng thái của "Hồ sơ xác minh chủ trọ (LandlordVerificationStatus)" trong hệ thống Roomi (UC03, UC04).

Các trạng thái (States):
1. Initial State [*] -> UNVERIFIED [Tạo tài khoản Chủ trọ mới / chưa gửi hồ sơ]
2. UNVERIFIED (Chưa xác minh)
3. PENDING (Chờ xét duyệt)
4. VERIFIED (Đã xác minh - cấp huy hiệu Chủ trọ xác minh)
5. REJECTED (Bị từ chối)

Các chuyển đổi trạng thái (Transitions với Trigger / Guard / Action):
- UNVERIFIED -> PENDING: Chủ trọ nộp hồ sơ giấy tờ nhà đất kèm tối thiểu 1 ảnh hợp lệ (UC03) / lưu kho bảo mật & đặt landlordVerificationStatus = PENDING.
- PENDING -> VERIFIED: Admin phê duyệt hồ sơ (UC04) / ghi verifiedBy, verifiedAt và bật cờ User.landlordVerified = true.
- PENDING -> REJECTED: Admin từ chối hồ sơ kèm lý do bắt buộc (UC04) / lưu rejectionReason và đặt User.landlordVerified = false.
- REJECTED -> PENDING: Chủ trọ chỉnh sửa và nộp lại hồ sơ mới (UC03) / xóa rejectionReason cũ và đặt lại trạng thái PENDING.
```

---

### 3.2. Topic 2 (Mục 3.5.3.b): Trạng thái kiểm duyệt tin đăng phòng trọ (UC05, UC06, UC07)

- **Loại sơ đồ**: `State Machine Diagram`
- **Tên Topic**: `Vòng đời trạng thái Kiểm duyệt tin đăng phòng trọ (UC05, UC06, UC07)`
- **Prompt nhập vào Visual Paradigm AI**:

```text
Vẽ State Machine Diagram mô tả vòng đời trạng thái "Kiểm duyệt tin đăng phòng trọ (RoomModerationStatus)" trong hệ thống Roomi (UC05, UC06, UC07).

Các trạng thái (States):
1. APPROVED (Đã duyệt - status = AVAILABLE, cho phép isPublic = true)
2. PENDING_REVIEW (Chờ Admin xét duyệt - isPublic = false)
3. REJECTED (Bị từ chối - status = STOPPED, isPublic = false)
4. LOCKED_STOLEN_IMAGES (Khóa vi phạm bản quyền ảnh - status = STOPPED, isPublic = false, chặn chủ trọ chỉnh sửa)

Các chuyển đổi khởi tạo từ Initial State [*] qua kết quả đánh giá tự động UC06 (Choice/Junction):
- [*] -> APPROVED: [Không trộm ảnh AND riskScore < 30] / Tự động duyệt tin đăng.
- [*] -> PENDING_REVIEW: [Không trộm ảnh AND 30 <= riskScore <= 60] / Tạm ẩn chờ Admin xét.
- [*] -> REJECTED: [Không trộm ảnh AND riskScore > 60] / Tự động từ chối (HTTP 400).
- [*] -> LOCKED_STOLEN_IMAGES: [dHash trùng ảnh chủ trọ khác (Hamming <= 8)] / Gán 100 điểm rủi ro, khóa tin (HTTP 403).

Các chuyển đổi tiếp theo (Transitions):
- PENDING_REVIEW -> APPROVED: Admin phê duyệt tin đăng (UC07) / ghi RoomAuditLog (MODERATION_APPROVED).
- PENDING_REVIEW -> REJECTED: Admin từ chối tin đăng kèm lý do (UC07) / ghi RoomAuditLog (MODERATION_REJECTED).
- LOCKED_STOLEN_IMAGES -> APPROVED: Admin xác minh chính chủ ảnh & mở khóa (UC07) / đặt AVAILABLE, isPublic = true, ghi RoomAuditLog (MODERATION_UNLOCKED).
- APPROVED -> REJECTED: Chủ trọ cập nhật tin đạt riskScore > 60 (UC05) hoặc bị Admin từ chối/ẩn phòng (UC07/UC19).
- APPROVED -> PENDING_REVIEW: Chủ trọ cập nhật nội dung có 30 <= riskScore <= 60 (UC05).
- APPROVED -> LOCKED_STOLEN_IMAGES: Chủ trọ cập nhật thêm ảnh trùng bản quyền dHash (UC05).
- REJECTED -> APPROVED: Chủ trọ chỉnh sửa tin đạt riskScore < 30 (UC05) hoặc Admin duyệt lại (UC07).
- REJECTED -> PENDING_REVIEW: Chủ trọ chỉnh sửa tin đạt 30 <= riskScore <= 60 (UC05).
```

---

### 3.3. Topic 3 (Mục 3.5.3.c): Trạng thái đơn báo cáo vi phạm (UC19)

- **Loại sơ đồ**: `State Machine Diagram`
- **Tên Topic**: `Vòng đời trạng thái Đơn báo cáo vi phạm (UC19)`
- **Prompt nhập vào Visual Paradigm AI**:

```text
Vẽ State Machine Diagram mô tả vòng đời trạng thái "Đơn báo cáo vi phạm (ReportStatus)" trong hệ thống Roomi (UC19).

Các trạng thái (States):
1. PENDING (Đang chờ xử lý)
2. REJECTED (Đã bác bỏ) -> Final State [*]
3. RESOLVED (Đã giải quyết & thi hành chế tài) -> Final State [*]

Các chuyển đổi trạng thái (Transitions):
- [*] -> PENDING: Người dùng gửi đơn báo cáo hợp lệ / chụp roomSnapshot (nếu có), sinh mã đơn BCxxxxxx.
- PENDING -> REJECTED: Admin chọn biện pháp DISMISS (bác bỏ đơn) kèm ghi chú kết luận / gửi Notification cho người báo cáo.
- PENDING -> RESOLVED: Admin thi hành chế tài WARN_USER, HIDE_ROOM hoặc BAN_USER kèm ghi chú kết luận (hoặc hệ thống tự động đóng đồng loạt đơn PENDING liên quan khi thực hiện BAN_USER) / gửi Notification cho các bên.
```

---

## 4. SƠ ĐỒ GIAO TIẾP (COMMUNICATION DIAGRAM)

### 4.1. Topic 1 (Mục 3.5.4): Giao tiếp trong luồng Đăng tin – Kiểm duyệt tự động – Hậu kiểm & Báo cáo vi phạm (UC05, UC06, UC07, UC19)

- **Loại sơ đồ**: `Communication Diagram`
- **Tên Topic**: `Giao tiếp giữa các đối tượng trong luồng Đăng tin, Kiểm duyệt tự động, Hậu kiểm và Báo cáo vi phạm`
- **Prompt nhập vào Visual Paradigm AI**:

```text
Vẽ Communication Diagram (Collaboration Diagram) với các thông điệp được đánh số thứ tự phân cấp cho luồng "Đăng tin – Kiểm duyệt tự động – Xử lý hậu kiểm & Báo cáo vi phạm (UC05, UC06, UC07, UC19)" của hệ thống Roomi.

Các đối tượng (Objects / Actors) tham gia:
- :Chủ trọ (Landlord)
- :Người dùng / Khách thuê (Tenant)
- :Quản trị viên (Admin)
- :Room & Image Controller (LandlordRoomController)
- :RoomService
- :RoomRiskScoringService (Content + dHash)
- :RoomAuditLogService
- :ReportService
- :Admin Moderation & Report Controller
- :Database & Private Storage (CSDL & Kho lưu trữ riêng tư)

Các liên kết và thông điệp có đánh số thứ tự:
1. :Chủ trọ -> :Room & Image Controller : "1: Tải ảnh phòng & Đăng tin"
2. :Room & Image Controller -> :RoomService : "2: uploadRoomImages() / createRoom()"
3. :RoomService -> :RoomRiskScoringService : "3: evaluateRoomRisk()"
4. :RoomRiskScoringService -> :Database & Private Storage : "3.1: Đối soát dHash ảnh chủ trọ khác"
5. :RoomRiskScoringService -> :RoomService : "4: Trả điểm rủi ro & moderationAction"
6. :RoomService -> :Database & Private Storage : "5: Lưu Room, RoomImage"
7. :RoomService -> :RoomAuditLogService : "6: logAction(CREATED / UPDATED)"
8. :RoomAuditLogService -> :Database & Private Storage : "6.1: Ghi RoomAuditLog"
9. :Người dùng / Khách thuê -> :ReportService : "7: Gửi đơn tố cáo vi phạm (UC19)"
10. :ReportService -> :Database & Private Storage : "7.1: Lưu đơn PENDING & roomSnapshot"
11. :Quản trị viên -> :Admin Moderation & Report Controller : "8: Duyệt phòng chờ (UC07) / Xử lý báo xấu (UC19)"
12. :Admin Moderation & Report Controller -> :Database & Private Storage : "9: approve / reject / unlock phòng"
13. :Admin Moderation & Report Controller -> :ReportService : "10: enforceReport(DISMISS / WARN_USER / HIDE_ROOM / BAN_USER)"
14. :ReportService -> :Database & Private Storage : "10.1: Khóa tài khoản / Ẩn phòng / Gửi Notification"
15. :Admin Moderation & Report Controller -> :RoomAuditLogService : "11: Ghi AuditLog quyết định kiểm duyệt"
```

---

### 4.2. Topic 2 (Bổ sung): Giao tiếp phân hệ Đăng ký OTP (UC01) và Xác minh chủ trọ (UC03, UC04)

> [!NOTE]
> Phần này bổ sung thêm Communication Diagram cho các UC còn lại trong Chương 3 (`UC01`, `UC03`, `UC04`) phòng trường hợp bạn cần vẽ đủ bộ sơ đồ giao tiếp cho toàn bộ 7 Use Case.

- **Loại sơ đồ**: `Communication Diagram`
- **Tên Topic**: `Giao tiếp phân hệ Đăng ký OTP (UC01) và Xác minh giấy tờ chủ trọ (UC03, UC04)`
- **Prompt nhập vào Visual Paradigm AI**:

```text
Vẽ Communication Diagram có đánh số thứ tự cho phân hệ "Đăng ký OTP (UC01) và Xác minh giấy tờ chủ trọ (UC03, UC04)" trong hệ thống Roomi.

Các đối tượng tham gia:
- :Khách vãng lai (Guest)
- :Chủ trọ (Landlord)
- :Quản trị viên (Admin)
- :AuthController
- :InMemoryOtpService
- :EmailService
- :AuthService
- :LandlordVerificationController
- :AdminVerificationController
- :LandlordVerificationService
- :SecureStorageService
- :Database (users & verifications)

Thông điệp đánh số:
Nhóm UC01 (Đăng ký OTP):
- :Khách vãng lai -> :AuthController : "1: Yêu cầu gửi OTP & Đăng ký"
- :AuthController -> :InMemoryOtpService : "1.1: sendRegistrationOtp(email)"
- :InMemoryOtpService -> :Database : "1.1.1: existsByEmail()"
- :InMemoryOtpService -> :EmailService : "1.2: sendRegistrationOtp(email, otpCode)"
- :AuthController -> :AuthService : "2: register(RegisterRequest)"
- :AuthService -> :InMemoryOtpService : "2.1: verifyRegistrationOtp(email, otpCode)"
- :AuthService -> :Database : "2.2: Lưu User ACTIVE (BCrypt)"

Nhóm UC03 & UC04 (Xác minh chủ trọ):
- :Chủ trọ -> :LandlordVerificationController : "3: Nộp hồ sơ & ảnh giấy tờ (Multipart)"
- :LandlordVerificationController -> :LandlordVerificationService : "3.1: submitVerification()"
- :LandlordVerificationService -> :SecureStorageService : "3.1.1: storeSecureFile()"
- :LandlordVerificationService -> :Database : "3.1.2: Lưu Verification (PENDING) & cập nhật User"
- :Quản trị viên -> :AdminVerificationController : "4: Xem ảnh bảo mật & Phê duyệt/Từ chối"
- :AdminVerificationController -> :LandlordVerificationService : "4.1: loadDocumentForView() / approveVerification() / rejectVerification()"
- :LandlordVerificationService -> :SecureStorageService : "4.1.1: loadSecureFileAsResource()"
- :LandlordVerificationService -> :Database : "4.1.2: Cập nhật VERIFIED/REJECTED & landlordVerified"
```
