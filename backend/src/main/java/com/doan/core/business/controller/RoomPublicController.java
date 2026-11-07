package com.doan.core.business.controller;

import com.doan.core.business.dto.landlord.room.RoomResponse;
import com.doan.core.business.dto.publicdto.PublicRoomSearchRequest;
import com.doan.core.business.service.PublicRoomService;
import com.doan.core.common.data.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping({"/api/public/rooms", "/api/v1/public/rooms"})
@RequiredArgsConstructor
@Tag(name = "Tìm Kiếm Phòng Trọ Đa Chiều (Public)", description = "APIs tìm kiếm phòng trọ kèm khoanh vùng bản đồ và bộ lọc tiện ích")
public class RoomPublicController {

    private final PublicRoomService publicRoomService;

    @PostMapping("/search")
    @Operation(summary = "Tìm kiếm phòng trọ với bộ lọc đa chiều và các vùng khoanh tròn bản đồ (POST)")
    public ResponseEntity<PageResponse<RoomResponse>> searchRooms(
            @RequestBody PublicRoomSearchRequest request) {
        PageResponse<RoomResponse> result = publicRoomService.searchRooms(request);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/search")
    @Operation(summary = "Tìm kiếm phòng trọ cơ bản qua URL Query Parameters (GET)")
    public ResponseEntity<PageResponse<RoomResponse>> searchRoomsGet(
            @ModelAttribute PublicRoomSearchRequest request) {
        PageResponse<RoomResponse> result = publicRoomService.searchRooms(request);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Xem thông tin chi tiết phòng trọ công khai theo ID")
    public ResponseEntity<RoomResponse> getRoomDetail(@PathVariable Long id) {
        RoomResponse response = publicRoomService.getRoomDetail(id);
        return ResponseEntity.ok(response);
    }
}
