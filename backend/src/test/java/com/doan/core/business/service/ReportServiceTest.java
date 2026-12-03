package com.doan.core.business.service;

import com.doan.core.business.dto.report.CreateReportRequest;
import com.doan.core.business.dto.report.EnforceReportRequest;
import com.doan.core.business.dto.report.ReportResponse;
import com.doan.core.business.entity.Building;
import com.doan.core.business.entity.LandlordReport;
import com.doan.core.business.entity.Role;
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
        @Mock
        private RoomAuditLogService roomAuditLogService;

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
        @DisplayName("Tạo báo xấu chủ trọ kèm phòng tham chiếu lưu đúng roomSnapshot và ảnh bằng chứng")
        void createReport_WithRoom_SavesSnapshotAndEvidence() {
                mockAuthUser(reporter);
                when(userRepository.findById(3L)).thenReturn(Optional.of(reporter));
                when(userRepository.findById(2L)).thenReturn(Optional.of(landlord));
                when(reportRepository.existsByReporterIdAndLandlordIdAndStatus(3L, 2L, ReportStatus.PENDING))
                                .thenReturn(false);
                when(roomRepository.findById(100L)).thenReturn(Optional.of(room));
                when(reportRepository.save(any(LandlordReport.class))).thenAnswer(inv -> {
                        LandlordReport r = inv.getArgument(0);
                        if (r.getId() == null)
                                r.setId(15L);
                        return r;
                });
                when(reportRepository.countByLandlordId(2L)).thenReturn(1L);

                CreateReportRequest request = CreateReportRequest.builder()
                                .landlordId(2L)
                                .roomId(100L)
                                .violationType(ReportViolationType.DEPOSIT_FRAUD)
                                .description("Chủ trọ yêu cầu chuyển khoản giữ phòng rồi chặn liên lạc.")
                                .evidenceImages(List.of("/uploads/reports/bill1.png"))
                                .build();

                ReportResponse res = reportService.createReport(request);

                assertEquals("BC000015", res.getCode());
                assertNotNull(res.getLandlord());
                assertEquals(2L, res.getLandlord().getId());
                assertNotNull(res.getRoom());
                assertEquals(100L, res.getRoom().getId());
                assertEquals("Phòng 101", res.getRoom().getName());
                assertEquals(List.of("/uploads/reports/bill1.png"), res.getEvidenceImages());
                assertEquals(ReportStatus.PENDING, res.getStatus());
        }

        @Test
        @DisplayName("Tạo báo xấu chủ trọ không đính kèm phòng (roomId = null) vẫn thành công")
        void createReport_WithoutRoom_Succeeds() {
                mockAuthUser(reporter);
                when(userRepository.findById(3L)).thenReturn(Optional.of(reporter));
                when(userRepository.findById(2L)).thenReturn(Optional.of(landlord));
                when(reportRepository.existsByReporterIdAndLandlordIdAndStatus(3L, 2L, ReportStatus.PENDING))
                                .thenReturn(false);
                when(reportRepository.save(any(LandlordReport.class))).thenAnswer(inv -> {
                        LandlordReport r = inv.getArgument(0);
                        if (r.getId() == null)
                                r.setId(16L);
                        return r;
                });
                when(reportRepository.countByLandlordId(2L)).thenReturn(1L);

                CreateReportRequest request = CreateReportRequest.builder()
                                .landlordId(2L)
                                .roomId(null)
                                .violationType(ReportViolationType.HARASSMENT)
                                .description("Nhắn tin đe dọa khi tôi hỏi lại điều khoản cọc.")
                                .build();

                ReportResponse res = reportService.createReport(request);

                assertNull(res.getRoom());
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
        @DisplayName("Admin chọn HIDE_ROOM trên đơn không có roomId sẽ bị từ chối")
        void enforceReport_HideRoomWithoutRoomId_ThrowsBadRequest() {
                mockAuthUser(admin);
                LandlordReport report = LandlordReport.builder()
                                .code("BC000020")
                                .reporter(reporter)
                                .landlord(landlord)
                                .room(null)
                                .violationType(ReportViolationType.HARASSMENT)
                                .description("Quấy rối")
                                .status(ReportStatus.PENDING)
                                .build();
                report.setId(20L);

                when(reportRepository.findDetailById(20L)).thenReturn(Optional.of(report));
                when(userRepository.findById(1L)).thenReturn(Optional.of(admin));

                EnforceReportRequest req = EnforceReportRequest.builder()
                                .action(ReportEnforceAction.HIDE_ROOM)
                                .conclusionNote("Ẩn phòng")
                                .build();

                BaseException ex = assertThrows(BaseException.class, () -> reportService.enforceReport(20L, req));
                assertEquals(ErrorCode.BAD_REQUEST, ex.getErrorCode());
        }

        @Test
        @DisplayName("Admin chọn HIDE_ROOM sẽ ẩn phòng liên quan và chuyển báo cáo sang RESOLVED")
        void enforceReport_HideRoom_HidesRoomAndResolves() {
                mockAuthUser(admin);
                LandlordReport report = LandlordReport.builder()
                                .code("BC000021")
                                .reporter(reporter)
                                .landlord(landlord)
                                .room(room)
                                .violationType(ReportViolationType.FAKE_INFO)
                                .description("Giá phòng ảo")
                                .status(ReportStatus.PENDING)
                                .build();
                report.setId(21L);

                when(reportRepository.findDetailById(21L)).thenReturn(Optional.of(report));
                when(userRepository.findById(1L)).thenReturn(Optional.of(admin));
                when(roomRepository.save(any(Room.class))).thenAnswer(inv -> inv.getArgument(0));
                when(reportRepository.save(any(LandlordReport.class))).thenAnswer(inv -> inv.getArgument(0));
                when(reportRepository.countByLandlordId(2L)).thenReturn(1L);

                EnforceReportRequest req = EnforceReportRequest.builder()
                                .action(ReportEnforceAction.HIDE_ROOM)
                                .conclusionNote("Phòng đăng sai giá thực tế, tạm gỡ tin.")
                                .build();

                ReportResponse res = reportService.enforceReport(21L, req);

                assertEquals(ReportStatus.RESOLVED, res.getStatus());
                assertEquals(ReportEnforceAction.HIDE_ROOM, res.getAdminAction());
                assertFalse(Boolean.TRUE.equals(room.getIsPublic()));
                assertEquals("REJECTED", room.getModerationStatus());
                assertEquals(RoomStatus.STOPPED, room.getStatus());
                verify(roomAuditLogService, times(1)).logAction(eq(room), eq(admin), eq("REPORT_HIDE_ROOM"), any(),
                                any(), any(), any(), any(), anyString(), anyString(), isNull());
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
                                .room(room)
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
                                .description("Lừa cọc phòng khác")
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

                ReportResponse res = reportService.enforceReport(30L, req);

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
}
