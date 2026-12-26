package com.doan.core.business.service;

import com.doan.core.business.dto.report.AdminReportResponse;
import com.doan.core.business.dto.report.CreateReportRequest;
import com.doan.core.business.dto.report.EnforceReportRequest;
import com.doan.core.business.dto.report.PublicWarningResponse;
import com.doan.core.business.dto.report.ReportResponse;
import com.doan.core.common.data.PageResponse;
import com.doan.core.business.entity.Building;
import com.doan.core.business.entity.LandlordReport;
import com.doan.core.business.enums.Role;
import com.doan.core.business.entity.Room;
import com.doan.core.business.entity.User;
import com.doan.core.business.enums.ReportEnforceAction;
import com.doan.core.business.enums.ReportStatus;
import com.doan.core.business.enums.ReportViolationType;
import com.doan.core.business.enums.RoomStatus;
import com.doan.core.business.enums.UserStatus;
import com.doan.core.business.repository.LandlordReportRepository;
import com.doan.core.business.repository.NotificationRepository;
import com.doan.core.business.repository.RefreshTokenRepository;
import com.doan.core.business.repository.RoomRepository;
import com.doan.core.business.repository.UserRepository;
import com.doan.core.business.service.impl.ReportServiceImpl;
import com.doan.core.common.exception.BaseException;
import com.doan.core.common.exception.ErrorCode;
import com.doan.core.common.security.UserPrincipal;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

        @Mock
        private LandlordReportRepository reportRepository;
        @Mock
        private UserRepository userRepository;
        @Mock
        private RoomRepository roomRepository;
        @Mock
        private RefreshTokenRepository refreshTokenRepository;
        @Mock
        private NotificationRepository notificationRepository;

        @Spy
        private ObjectMapper objectMapper = new ObjectMapper();

        @InjectMocks
        private ReportServiceImpl reportService;

        private User reporter;
        private User landlord;
        private User admin;
        private Building building;
        private Room room;

        @BeforeEach
        void setUp() {
                reporter = User.builder()
                                .username("tenant1")
                                .fullName("Khách Thuê A")
                                .email("tenant1@test.vn")
                                .phone("0987654321")
                                .role(Role.ROLE_TENANT)
                                .status(UserStatus.ACTIVE)
                                .build();
                reporter.setId(3L);

                landlord = User.builder()
                                .username("landlord1")
                                .fullName("Chủ Trọ B")
                                .email("landlord1@test.vn")
                                .phone("0912345678")
                                .role(Role.ROLE_LANDLORD)
                                .status(UserStatus.ACTIVE)
                                .build();
                landlord.setId(2L);

                admin = User.builder()
                                .username("admin")
                                .fullName("Quản Trị Viên")
                                .email("admin@test.vn")
                                .role(Role.ROLE_ADMIN)
                                .status(UserStatus.ACTIVE)
                                .build();
                admin.setId(1L);

                building = Building.builder()
                                .name("Tòa Ánh Dương")
                                .addressDetail("Số 15 Triều Khúc")
                                .landlord(landlord)
                                .build();
                building.setId(10L);

                room = Room.builder()
                                .name("Phòng 101")
                                .building(building)
                                .landlord(landlord)
                                .listedPrice(3500000L)
                                .standardDeposit(3500000L)
                                .addressDetail("Số 15 Triều Khúc")
                                .status(RoomStatus.AVAILABLE)
                                .moderationStatus("APPROVED")
                                .isPublic(true)
                                .build();
                room.setId(100L);
        }

        @AfterEach
        void tearDown() {
                SecurityContextHolder.clearContext();
        }

        private void mockAuthUser(User user) {
                UserPrincipal principal = UserPrincipal.create(user);
                SecurityContextHolder.getContext().setAuthentication(
                                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
        }

        @Test
        @DisplayName("Tạo báo xấu chủ trọ kèm ảnh bằng chứng thành công")
        void createReport_WithEvidence_Succeeds() {
                mockAuthUser(reporter);
                when(userRepository.findById(3L)).thenReturn(Optional.of(reporter));
                when(userRepository.findById(2L)).thenReturn(Optional.of(landlord));
                when(reportRepository.existsByReporterIdAndLandlordIdAndStatus(3L, 2L, ReportStatus.PENDING))
                                .thenReturn(false);
                when(reportRepository.save(any(LandlordReport.class))).thenAnswer(inv -> {
                        LandlordReport r = inv.getArgument(0);
                        if (r.getId() == null)
                                r.setId(15L);
                        return r;
                });

                CreateReportRequest request = CreateReportRequest.builder()
                                .landlordId(2L)
                                .violationType(ReportViolationType.DEPOSIT_FRAUD)
                                .description("Chủ trọ yêu cầu chuyển khoản giữ phòng rồi chặn liên lạc.")
                                .evidenceImages(List.of("/uploads/reports/bill1.png"))
                                .build();

                ReportResponse res = reportService.createReport(request);

                assertEquals("BC000015", res.getCode());
                assertNotNull(res.getLandlord());
                assertEquals(2L, res.getLandlord().getId());
                assertEquals(List.of("/uploads/reports/bill1.png"), res.getEvidenceImages());
                assertEquals(ReportStatus.PENDING, res.getStatus());
        }

        @Test
        @DisplayName("Chặn tự báo xấu chính mình")
        void createReport_SelfReport_ThrowsForbidden() {
                mockAuthUser(landlord);
                CreateReportRequest request = CreateReportRequest.builder()
                                .landlordId(2L)
                                .violationType(ReportViolationType.OTHER)
                                .description("Tự test")
                                .build();

                BaseException ex = assertThrows(BaseException.class, () -> reportService.createReport(request));
                assertEquals(ErrorCode.REPORT_SELF_FORBIDDEN, ex.getErrorCode());
        }

        @Test
        @DisplayName("Chặn gửi trùng đơn PENDING cho cùng 1 chủ trọ")
        void createReport_DuplicatePending_ThrowsConflict() {
                mockAuthUser(reporter);
                when(userRepository.findById(3L)).thenReturn(Optional.of(reporter));
                when(userRepository.findById(2L)).thenReturn(Optional.of(landlord));
                when(reportRepository.existsByReporterIdAndLandlordIdAndStatus(3L, 2L, ReportStatus.PENDING))
                                .thenReturn(true);

                CreateReportRequest request = CreateReportRequest.builder()
                                .landlordId(2L)
                                .violationType(ReportViolationType.FAKE_INFO)
                                .description("Gửi lại lần 2")
                                .build();

                BaseException ex = assertThrows(BaseException.class, () -> reportService.createReport(request));
                assertEquals(ErrorCode.REPORT_DUPLICATE_PENDING, ex.getErrorCode());
        }

        @Test
        @DisplayName("Admin chọn WARN_USER sẽ cảnh cáo chủ trọ và chuyển báo cáo sang RESOLVED")
        void enforceReport_WarnUser_ResolvesAndNotifiesBoth() {
                mockAuthUser(admin);
                LandlordReport report = LandlordReport.builder()
                                .code("BC000021")
                                .reporter(reporter)
                                .landlord(landlord)
                                .violationType(ReportViolationType.FAKE_INFO)
                                .description("Thông tin cho thuê không đúng thực tế")
                                .status(ReportStatus.PENDING)
                                .build();
                report.setId(21L);

                when(reportRepository.findDetailById(21L)).thenReturn(Optional.of(report));
                when(userRepository.findById(1L)).thenReturn(Optional.of(admin));
                when(reportRepository.save(any(LandlordReport.class))).thenAnswer(inv -> inv.getArgument(0));
                when(reportRepository.countByLandlordId(2L)).thenReturn(1L);

                EnforceReportRequest req = EnforceReportRequest.builder()
                                .action(ReportEnforceAction.WARN_USER)
                                .conclusionNote("Đã gửi nhắc nhở yêu cầu chủ trọ minh bạch thông tin.")
                                .build();

                AdminReportResponse res = reportService.enforceReport(21L, req);

                assertEquals(ReportStatus.RESOLVED, res.getStatus());
                assertEquals(ReportEnforceAction.WARN_USER, res.getAdminAction());
                verify(notificationRepository, times(2)).save(any());
        }

        @Test
        @DisplayName("Admin chọn BAN_USER sẽ khóa chủ trọ, thu hồi token, ẩn mọi phòng và đóng các đơn PENDING cùng chủ trọ")
        void enforceReport_BanUser_LocksLandlordAndHidesAllRooms() {
                mockAuthUser(admin);
                LandlordReport report1 = LandlordReport.builder()
                                .code("BC000030")
                                .reporter(reporter)
                                .landlord(landlord)
                                .violationType(ReportViolationType.DEPOSIT_FRAUD)
                                .description("Lừa cọc")
                                .status(ReportStatus.PENDING)
                                .build();
                report1.setId(30L);

                LandlordReport report2 = LandlordReport.builder()
                                .code("BC000031")
                                .reporter(reporter)
                                .landlord(landlord)
                                .violationType(ReportViolationType.DEPOSIT_FRAUD)
                                .description("Lừa cọc lần khác")
                                .status(ReportStatus.PENDING)
                                .build();
                report2.setId(31L);

                when(reportRepository.findDetailById(30L)).thenReturn(Optional.of(report1));
                when(userRepository.findById(1L)).thenReturn(Optional.of(admin));
                when(roomRepository.findAllByLandlordId(2L)).thenReturn(List.of(room));
                when(reportRepository.findByLandlordIdAndStatus(2L, ReportStatus.PENDING))
                                .thenReturn(List.of(report1, report2));
                when(reportRepository.save(any(LandlordReport.class))).thenAnswer(inv -> inv.getArgument(0));
                when(reportRepository.countByLandlordId(2L)).thenReturn(2L);

                EnforceReportRequest req = EnforceReportRequest.builder()
                                .action(ReportEnforceAction.BAN_USER)
                                .conclusionNote("Xác minh lừa đảo tiền cọc, khóa vĩnh viễn tài khoản.")
                                .build();

                AdminReportResponse res = reportService.enforceReport(30L, req);

                assertEquals(ReportStatus.RESOLVED, res.getStatus());
                assertEquals(UserStatus.LOCKED, landlord.getStatus());
                assertFalse(Boolean.TRUE.equals(landlord.getEnabled()));
                assertFalse(Boolean.TRUE.equals(room.getIsPublic()));
                assertEquals(ReportStatus.RESOLVED, report2.getStatus());
                assertEquals(ReportEnforceAction.BAN_USER, report2.getAdminAction());
                verify(refreshTokenRepository, times(1)).revokeAllByUserId(2L);
                verify(roomRepository, times(1)).saveAll(anyList());
                verify(userRepository, times(1)).save(landlord);
        }

        @Test
        @DisplayName("Lấy cảnh báo công khai chỉ trả PublicWarningResponse tối giản và không gọi query đếm")
        void getResolvedWarningsForUser_ReturnsPublicWarningWithoutCountQuery() {
                LandlordReport warning = LandlordReport.builder()
                                .code("BC000040")
                                .reporter(reporter)
                                .landlord(landlord)
                                .violationType(ReportViolationType.HARASSMENT)
                                .description("Gây rối trong khu trọ")
                                .evidenceImages("[\"/uploads/reports/ev1.png\"]")
                                .status(ReportStatus.RESOLVED)
                                .adminAction(ReportEnforceAction.WARN_USER)
                                .conclusionNote("Đã cảnh cáo công khai.")
                                .build();
                warning.setId(40L);

                when(reportRepository.findResolvedWarningsByTargetUserId(2L)).thenReturn(List.of(warning));

                List<PublicWarningResponse> res = reportService.getResolvedWarningsForUser(2L);

                assertEquals(1, res.size());
                assertEquals("BC000040", res.get(0).getCode());
                assertEquals(List.of("/uploads/reports/ev1.png"), res.get(0).getEvidenceImages());
                verify(reportRepository, never()).countByLandlordIds(anyCollection());
        }

        @Test
        @DisplayName("Danh sách đơn bị tố cáo ẩn SĐT người tố cáo và không gọi query đếm")
        void getReportsAgainstMe_HidesReporterPhoneAndSkipsCountQuery() {
                mockAuthUser(landlord);
                LandlordReport report = LandlordReport.builder()
                                .code("BC000041")
                                .reporter(reporter)
                                .landlord(landlord)
                                .violationType(ReportViolationType.FAKE_INFO)
                                .description("Mô tả sai tiện nghi")
                                .evidenceImages("[]")
                                .status(ReportStatus.PENDING)
                                .build();
                report.setId(41L);

                org.springframework.data.domain.Page<LandlordReport> page =
                                new org.springframework.data.domain.PageImpl<>(List.of(report));
                when(reportRepository.filterReportsAgainstMe(eq(2L), isNull(), isNull(), isNull(), any()))
                                .thenReturn(page);

                PageResponse<ReportResponse> res = reportService.getReportsAgainstMe(null, null, null, 0, 10);

                assertEquals(1, res.getItems().size());
                ReportResponse item = res.getItems().get(0);
                assertNotNull(item.getReporter());
                assertNull(item.getReporter().getPhone());
                verify(reportRepository, never()).countByLandlordIds(anyCollection());
        }

        @Test
        @DisplayName("Admin xem danh sách báo cáo nhận đủ SĐT hai bên và reportCount theo lô")
        void getAdminReports_IncludesContactsAndBatchReportCount() {
                mockAuthUser(admin);
                LandlordReport report = LandlordReport.builder()
                                .code("BC000042")
                                .reporter(reporter)
                                .landlord(landlord)
                                .violationType(ReportViolationType.DEPOSIT_FRAUD)
                                .description("Không hoàn cọc")
                                .evidenceImages("[]")
                                .status(ReportStatus.PENDING)
                                .build();
                report.setId(42L);

                org.springframework.data.domain.Page<LandlordReport> page =
                                new org.springframework.data.domain.PageImpl<>(List.of(report));
                when(reportRepository.filterReports(isNull(), isNull(), isNull(), any())).thenReturn(page);
                when(reportRepository.countByLandlordIds(Set.of(2L)))
                                .thenReturn(List.<Object[]>of(new Object[] { 2L, 5L }));

                PageResponse<AdminReportResponse> res = reportService.getAdminReports(null, null, null, 0, 10);

                assertEquals(1, res.getItems().size());
                AdminReportResponse item = res.getItems().get(0);
                assertEquals("0987654321", item.getReporter().getPhone());
                assertEquals("0912345678", item.getLandlord().getPhone());
                assertEquals(5L, item.getLandlord().getReportCount());
        }
}
