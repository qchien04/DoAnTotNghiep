package com.doan.core.business.controller;

import com.doan.core.business.dto.report.PublicUserProfileResponse;
import com.doan.core.business.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/public/users")
@RequiredArgsConstructor
@Tag(name = "Hồ sơ Thành viên Công khai", description = "Xem thông tin hồ sơ thành viên và lịch sử cảnh báo xấu đã được Admin xác minh")
public class PublicUserController {

    private final ReportService reportService;

    @GetMapping("/{id}/profile")
    @Operation(summary = "Xem trang cá nhân công khai của thành viên kèm lịch sử cảnh báo xấu")
    public ResponseEntity<PublicUserProfileResponse> getPublicUserProfile(@PathVariable Long id) {
        return ResponseEntity.ok(reportService.getPublicUserProfile(id));
    }
}
