package com.doan.core.business.controller;

import com.doan.core.business.service.RoomService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/v1/public/rooms/images")
@RequiredArgsConstructor
@Tag(name = "0. Hình ảnh Phòng trọ có Watermark", description = "Phục vụ truyền luồng ảnh đã tự động đóng dấu Watermark bảo vệ bản quyền StayConnect, ngăn chặn tải ảnh gốc")
public class PublicRoomImageController {

    private final RoomService roomService;

    @GetMapping("/file/{fileKey}/watermarked")
    @Operation(summary = "Xem ảnh phòng theo FileKey (Tự động đóng dấu Watermark)", description = "Đọc ảnh từ vùng lưu trữ riêng tư, tự động gắn huy hiệu và watermark chống trộm bản quyền")
    public ResponseEntity<byte[]> getWatermarkedImageByFileKey(@PathVariable String fileKey) {
        return toWatermarkedResponse(roomService.getWatermarkedImageByFileKey(fileKey));
    }

    @GetMapping("/{id}/watermarked")
    @Operation(summary = "Xem ảnh phòng theo Image ID (Tự động đóng dấu Watermark)", description = "Đọc ảnh theo ID và trả về ảnh đã được đóng dấu Watermark bản quyền")
    public ResponseEntity<byte[]> getWatermarkedImageById(@PathVariable Long id) {
        return toWatermarkedResponse(roomService.getWatermarkedImageById(id));
    }

    private ResponseEntity<byte[]> toWatermarkedResponse(byte[] watermarkedBytes) {
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_JPEG)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"watermarked_room.jpg\"")
                .cacheControl(CacheControl.maxAge(1, TimeUnit.DAYS).cachePublic())
                .body(watermarkedBytes);
    }
}

