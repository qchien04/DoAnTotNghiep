package com.doan.core.business.service;

import com.doan.core.business.dto.report.AdminReportResponse;
import com.doan.core.business.dto.report.CreateReportRequest;
import com.doan.core.business.dto.report.EnforceReportRequest;
import com.doan.core.business.dto.report.PublicWarningResponse;
import com.doan.core.business.dto.report.ReportResponse;
import com.doan.core.business.dto.user.UserDto;
import com.doan.core.business.enums.ReportStatus;
import com.doan.core.business.enums.ReportViolationType;
import com.doan.core.common.data.PageResponse;

import java.util.List;

public interface ReportService {

    PageResponse<UserDto> searchReportableUsers(String keyword, int page, int size);

    ReportResponse createReport(CreateReportRequest request);

    PageResponse<ReportResponse> getMyReports(ReportStatus status,
                                              ReportViolationType violationType,
                                              String keyword,
                                              int page,
                                              int size);

    PageResponse<ReportResponse> getReportsAgainstMe(ReportStatus status,
                                                     ReportViolationType violationType,
                                                     String keyword,
                                                     int page,
                                                     int size);

    PageResponse<AdminReportResponse> getAdminReports(ReportStatus status,
                                                      ReportViolationType violationType,
                                                      String keyword,
                                                      int page,
                                                      int size);

    AdminReportResponse getAdminReportById(Long id);

    AdminReportResponse enforceReport(Long id, EnforceReportRequest request);

    List<PublicWarningResponse> getResolvedWarningsForUser(Long userId);
}
