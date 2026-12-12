package com.doan.core.business.controller;

import com.doan.core.business.dto.user.PublicTenantResponse;
import com.doan.core.business.service.PublicTenantService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/public/tenants")
@RequiredArgsConstructor
@Tag(name = "Hồ sơ Người thuê (Public)", description = "API xem hồ sơ công khai của người thuê và các bài đăng tìm bạn ở ghép đang mở")
public class PublicTenantController {

    private final PublicTenantService publicTenantService;

    @GetMapping("/{id}")
    @Operation(summary = "Xem hồ sơ công khai của người thuê kèm danh sách bài đăng tìm bạn ở ghép đang mở")
    public ResponseEntity<PublicTenantResponse> getTenantProfile(@PathVariable Long id) {
        return ResponseEntity.ok(publicTenantService.getTenantProfile(id));
    }
}
