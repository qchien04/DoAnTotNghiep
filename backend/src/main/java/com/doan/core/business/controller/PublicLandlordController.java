package com.doan.core.business.controller;

import com.doan.core.business.dto.user.PublicLandlordResponse;
import com.doan.core.business.service.LandlordService;
import com.doan.core.common.data.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/public/landlords")
@RequiredArgsConstructor
@Tag(name = "Tìm Kiếm Chủ Trọ (Public)", description = "APIs xem danh sách chủ trọ, hồ sơ công khai và danh sách phòng đang cho thuê")
public class PublicLandlordController {

    private final LandlordService landlordService;

    @GetMapping
    @Operation(summary = "Lấy danh sách chủ trọ đang hoạt động trên hệ thống")
    public ResponseEntity<PageResponse<PublicLandlordResponse>> searchLandlords(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Boolean verifiedOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {
        return ResponseEntity.ok(landlordService.searchLandlords(keyword, verifiedOnly, page, size));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Xem hồ sơ công khai của chủ trọ kèm danh sách phòng đang cho thuê")
    public ResponseEntity<PublicLandlordResponse> getLandlordProfile(@PathVariable Long id) {
        return ResponseEntity.ok(landlordService.getLandlordProfile(id));
    }
}
