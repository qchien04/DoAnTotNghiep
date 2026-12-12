package com.doan.core.business.controller;

import com.doan.core.business.dto.report.CreateReportRequest;
import com.doan.core.business.dto.report.ReportResponse;
import com.doan.core.business.dto.user.UserDto;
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
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
@SecurityRequirement(name = "BearerAuth")
@Tag(name = "Báo xấu & Tố cáo Vi phạm", description = "API tìm kiếm tài khoản và gửi đơn tố cáo kèm ảnh bằng chứng")
public class ReportController {

    private final ReportService reportService;

    @GetMapping("/search-users")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Tìm kiếm tài khoản để tố cáo", description = "Tìm theo tên đăng nhập (@username), họ tên hoặc email (loại trừ chính mình và Admin)")
    public ResponseEntity<PageResponse<UserDto>> searchTargetUsers(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(reportService.searchReportableUsers(keyword, page, size));
    }

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Gửi đơn báo xấu chủ trọ", description = "Gửi báo xấu chủ trọ kèm tệp bằng chứng (ảnh hoặc PDF)")
    public ResponseEntity<ReportResponse> createReport(@Valid @RequestBody CreateReportRequest request) {
        return ResponseEntity.ok(reportService.createReport(request));
    }

    @GetMapping("/my")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Lịch sử đơn báo xấu đã gửi của tài khoản hiện tại")
    public ResponseEntity<PageResponse<ReportResponse>> getMyReports(
            @RequestParam(required = false) ReportStatus status,
            @RequestParam(required = false) ReportViolationType violationType,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(reportService.getMyReports(status, violationType, keyword, page, size));
    }

    @GetMapping("/against-me")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Danh sách đơn tố cáo nhắm vào tài khoản hiện tại")
    public ResponseEntity<PageResponse<ReportResponse>> getReportsAgainstMe(
            @RequestParam(required = false) ReportStatus status,
            @RequestParam(required = false) ReportViolationType violationType,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(reportService.getReportsAgainstMe(status, violationType, keyword, page, size));
    }
}
