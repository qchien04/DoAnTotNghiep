package com.doan.core.business.controller.landlord;

import com.doan.core.business.dto.landlord.room.RoomFilterRequest;
import com.doan.core.business.dto.landlord.room.RoomRequest;
import com.doan.core.business.dto.landlord.room.RoomResponse;
import com.doan.core.business.enums.RoomStatus;
import com.doan.core.business.service.LandlordRoomService;
import com.doan.core.common.data.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/landlord/rooms")
@RequiredArgsConstructor
@SecurityRequirement(name = "BearerAuth")
@PreAuthorize("hasAnyRole('LANDLORD', 'ADMIN')")
@Tag(name = "3. Chủ trọ - Quản lý Phòng trọ (UC 05 - 08)", description = "Xem danh sách phòng, lọc theo tòa/tầng/trạng thái, thêm, sửa, xóa phòng")
public class LandlordRoomController {

    private final LandlordRoomService roomService;

    @GetMapping
    @Operation(summary = "UC 05: Xem danh sách và trạng thái phòng trọ", description = "Lấy danh sách phòng theo tòa nhà, tầng, hoặc trạng thái (AVAILABLE, OCCUPIED, UNDER_MAINTENANCE) kèm tìm kiếm và sắp xếp")
    public ResponseEntity<PageResponse<RoomResponse>> getRooms(
            @ModelAttribute RoomFilterRequest filter) {
        PageResponse<RoomResponse> rooms = roomService.getRooms(filter);
        return ResponseEntity.ok(rooms);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Xem chi tiết phòng trọ", description = "Lấy thông tin chi tiết phòng trọ theo ID")
    public ResponseEntity<RoomResponse> getRoomById(@PathVariable Long id) {
        RoomResponse room = roomService.getRoomById(id);
        return ResponseEntity.ok(room);
    }

    @PostMapping
    @Operation(summary = "UC 06: Thêm phòng trọ mới", description = "Khởi tạo phòng trọ mới với trạng thái mặc định Còn trống (AVAILABLE)")
    public ResponseEntity<RoomResponse> createRoom(@Valid @RequestBody RoomRequest request) {
        RoomResponse created = roomService.createRoom(request);
        return ResponseEntity.ok(created);
    }

    @PostMapping(value = "/upload-images", consumes = org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Tải lên ảnh phòng trọ (Tự động tính dHash và phát hiện trùng lặp ảnh)", description = "Lưu trữ ảnh riêng tư an toàn, tính mã băm perceptual hash và kiểm tra đối soát ảnh trùng với chủ trọ khác")
    public ResponseEntity<List<com.doan.core.business.dto.landlord.room.RoomImageUploadResponse>> uploadImages(
            @RequestParam("files") org.springframework.web.multipart.MultipartFile[] files) {
        Long landlordId = com.doan.core.common.security.SecurityUtils.getCurrentUserId();
        List<com.doan.core.business.dto.landlord.room.RoomImageUploadResponse> responses = roomService.uploadRoomImages(landlordId, files);
        return ResponseEntity.ok(responses);
    }

    @PutMapping("/{id}")
    @Operation(summary = "UC 07: Cập nhật thông tin phòng trọ", description = "Sửa đổi diện tích, giá thuê, tiện nghi, hoặc cập nhật trạng thái phòng")
    public ResponseEntity<RoomResponse> updateRoom(
            @PathVariable Long id,
            @Valid @RequestBody RoomRequest request) {
        RoomResponse updated = roomService.updateRoom(id, request);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "UC 08: Xóa phòng trọ", description = "Xóa phòng trọ nếu chưa từng phát sinh hợp đồng hoặc hóa đơn")
    public ResponseEntity<Void> deleteRoom(@PathVariable Long id) {
        roomService.deleteRoom(id);
        return ResponseEntity.ok().build();
    }
}
