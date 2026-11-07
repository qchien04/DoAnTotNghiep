# 🚨 NGUYÊN TẮC CỐT LÕI TỐI THƯỢNG: TUYỆT ĐỐI CẤM CODE THỪA, CHẮP VÁ, GIỮ RÁC CŨ VÀ VI PHẠM HƯỚNG ĐỐI TƯỢNG (ZERO-REDUNDANCY, ZERO-PATCHWORK, STRICT OOP)

> **Phạm vi áp dụng**: BẮT BUỘC toàn bộ AI Coding Agents (Gemini, Claude, GPT, Cursor, Copilot...) phải tuân thủ tuyệt đối trong toàn bộ dự án Roomi (Backend Java Spring Boot 3 & Frontend React TypeScript).

---

## 1. CẤM TUYỆT ĐỐI TRƯỜNG THỪA, DỮ LIỆU ĐỒNG NGHĨA & LẶP LẠI
- **Không bao giờ lưu trữ hoặc trả về đồng thời 2 trường mang cùng một ý nghĩa**:
  - Cấm vừa có `isActive` khi đã có enum `status` (hoặc ngược lại).
  - Cấm vừa có mảng `amenities` vừa phơi bày `amenitiesMask` ra API Controller / DTO.
  - Cấm lưu lại các trường đã có sẵn trong đối tượng cha hoặc thực thể liên kết (quan hệ đối tượng).
- **Môi trường DEV = Không cần tương thích ngược (Zero Backward Compatibility)**:
  - Khi nghiệp vụ hoặc DTO thay đổi, **BẮT BUỘC PHẢI DỌN DẸP SẠCH 100% CÁC TRƯỜNG CŨ**.
  - Tuyệt đối KHÔNG giữ lại trường cũ "để phòng ngừa" hoặc "cho an toàn".

---

## 2. CẤM TUYỆT ĐỐI CODE CHẮP VÁ, ADAPTER TẠM BỢ & FALLBACK PHÒNG NGỪA
- **Tuyệt đối KHÔNG viết adapter hay fallback chắp vá**:
  ```ts
  // 🚫 CẤM TUYỆT ĐỐI:
  c.roomName || 'Phòng ' + c.roomId
  r.representativeTenantName || (r as any).tenantName
  if (st === 'RENTED') st = 'OCCUPIED'
  ```
  ```java
  // 🚫 CẤM TUYỆT ĐỐI:
  if ("InvoiceStatus".equals(typeName)) if ("PENDING".equals(value)) value = "UNPAID";
  ```
- DTO từ Backend và Interface Frontend phải đồng nhất 100% (Single Source of Truth). Sai ở đâu sửa tận gốc ở đó, cấm chắp vá ở tầng giữa.

---

## 3. TUÂN THỦ TUYỆT ĐỐI LẬP TRÌNH HƯỚNG ĐỐI TƯỢNG (STRICT OOP COMPOSITION)
- **Trong DTO Response**: Khi trả về thực thể liên kết, **BẮT BUỘC PHẢI TRẢ VỀ CẢ OBJECT LỒNG NHAU**:
  - `InvoiceResponse`: chứa `RoomResponse room;` và `ContractResponse contract;`.
  - `ComplaintResponse`: chứa `RoomResponse room;` và `TenantResponse tenant;`.
  - `ContractResponse`: chứa `RoomResponse room;` và `TenantResponse representativeTenant;`.
- **CẤM TUYỆT ĐỐI**: Cấm bẻ phẳng thực thể thành một mớ trường nguyên thủy rời rạc và lặp lại (`roomId`, `roomName`, `buildingName`, `tenantId`, `tenantName`, `tenantPhone`...).
- Frontend và Backend phải truy xuất dữ liệu theo đúng cấu trúc phân cấp đối tượng (`invoice.room.name`, `contract.representativeTenant.phone`, `complaint.room.name`).

---

## 4. TRÁCH NHIỆM QUÉT TOÀN DIỆN KHI SỬA ĐỔI (ZERO-LEAKAGE REFACTORING)
- Mỗi khi xóa hoặc sửa một trường/nghiệp vụ:
  - Agent **BẮT BUỘC** phải grep toàn bộ project (cả Backend lẫn Frontend).
  - Dọn dẹp triệt để từ: `Entity` $\to$ `Repository` $\to$ `DTO` $\to$ `Service` $\to$ `Controller` $\to$ `Frontend Types` $\to$ `Frontend Services` $\to$ `UI Components`.
- Tuyệt đối không để xảy ra tình trạng "sửa chỗ này để lại rác chỗ khác" hoặc "bên trong đã đổi nhưng API ngoại vi vẫn giữ trường cũ".
