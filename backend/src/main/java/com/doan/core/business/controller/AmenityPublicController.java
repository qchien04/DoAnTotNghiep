package com.doan.core.business.controller;

import com.doan.core.common.constant.RoomAmenityConstants;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping({"/api/public/amenities", "/api/v1/public/amenities"})
@Tag(name = "Tiện ích Phòng Trọ (Public)", description = "APIs danh mục 16 tiện ích chuẩn hóa toàn hệ thống (In-Memory)")
public class AmenityPublicController {

    @GetMapping
    @Operation(summary = "Lấy toàn bộ danh sách 16 tiện ích phòng trọ chuẩn hóa cố định")
    public ResponseEntity<List<RoomAmenityConstants.AmenityItem>> getAllAmenities() {
        return ResponseEntity.ok(RoomAmenityConstants.ALL_AMENITIES);
    }
}
