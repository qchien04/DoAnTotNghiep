package com.doan.core.business.controller.admin;

import com.doan.core.business.dto.dashboard.AdminAnalyticsResponse;
import com.doan.core.business.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping({"/api/admin/analytics", "/api/v1/admin/analytics"})
@RequiredArgsConstructor
@SecurityRequirement(name = "BearerAuth")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Quản trị viên - Thống kê Hệ thống", description = "Thống kê tổng quan số liệu thực tế từ CSDL")
public class AdminAnalyticsController {

    private final DashboardService dashboardService;

    @GetMapping
    @Operation(summary = "Lấy số liệu thống kê tổng quan toàn sàn")
    public ResponseEntity<AdminAnalyticsResponse> getAnalytics() {
        return ResponseEntity.ok(dashboardService.getAdminAnalytics());
    }
}
