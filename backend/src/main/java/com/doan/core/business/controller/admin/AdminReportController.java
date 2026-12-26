package com.doan.core.business.controller.admin;

import com.doan.core.business.dto.report.AdminReportResponse;
import com.doan.core.business.dto.report.EnforceReportRequest;
import com.doan.core.business.enums.ReportStatus;
import com.doan.core.business.enums.ReportViolationType;
import com.doan.core.business.service.ReportService;
import com.doan.core.common.data.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping({"/api/admin/reports", "/api/v1/admin/reports"})
@RequiredArgsConstructor
@SecurityRequirement(name = "BearerAuth")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Quản lý báo xấu chủ trọ", description = "Xem và xử lý các đơn báo xấu chủ trọ")
public class AdminReportController {

    private final ReportService reportService;

    @GetMapping
    @Operation(summary = "Danh sách đơn báo xấu có lọc và phân trang")
    public ResponseEntity<PageResponse<AdminReportResponse>> getReports(
            @RequestParam(required = false) ReportStatus status,
            @RequestParam(required = false) ReportViolationType violationType,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(reportService.getAdminReports(status, violationType, keyword, page, size));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Xem chi tiết đơn báo xấu")
    public ResponseEntity<AdminReportResponse> getReportById(@PathVariable Long id) {
        return ResponseEntity.ok(reportService.getAdminReportById(id));
    }

    @PostMapping("/{id}/enforce")
    @Operation(summary = "Xử lý đơn báo xấu và thi hành chế tài")
    public ResponseEntity<AdminReportResponse> enforceReport(
            @PathVariable Long id,
            @Valid @RequestBody EnforceReportRequest request
    ) {
        return ResponseEntity.ok(reportService.enforceReport(id, request));
    }
}
