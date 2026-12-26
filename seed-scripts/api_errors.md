# Báo cáo lỗi API khi sinh dữ liệu test

- Tổng số lượt lỗi ghi nhận: **1**
- Số nhóm lỗi duy nhất: **1**

| STT | Bước | Method | Endpoint | HTTP | Số lần | Thông điệp / Chi tiết |
|---|---|---|---|---|---:|---|
| 1 | phase4_create_room | `POST` | `/api/v1/landlord/rooms` | 403 | 1 | ROOM_007: Hệ thống phát hiện hình ảnh trùng khớp với Phòng 'Phòng 105' (ID: 837) của Lý Thành Đạt. Không thể đăng tin khi có hình ảnh trùng  |

## Chi tiết mẫu lỗi đầu tiên mỗi nhóm

### 1. [phase4_create_room] `POST /api/v1/landlord/rooms` (x1)
- Actor: `landlord_086` | Status: `403`
- Request summary: `{"landlord": "landlord_086", "room": "Phòng 103", "borderline": false}`
- Response: `{"code":"ROOM_007","message":"Hệ thống phát hiện hình ảnh trùng khớp với Phòng 'Phòng 105' (ID: 837) của Lý Thành Đạt. Không thể đăng tin khi có hình ảnh trùng lặp với chủ trọ khác.","timestamp":"2026-12-26T00:45:22.4492855"}`

