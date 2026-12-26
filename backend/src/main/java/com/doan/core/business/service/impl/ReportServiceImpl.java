package com.doan.core.business.service.impl;

import com.doan.core.business.dto.report.AdminReportResponse;
import com.doan.core.business.dto.report.CreateReportRequest;
import com.doan.core.business.dto.report.EnforceReportRequest;
import com.doan.core.business.dto.report.PublicWarningResponse;
import com.doan.core.business.dto.report.ReportResponse;
import com.doan.core.business.dto.report.ReportedLandlordSummary;
import com.doan.core.business.dto.user.UserDto;
import com.doan.core.business.dto.user.UserSummary;
import com.doan.core.business.entity.LandlordReport;
import com.doan.core.business.entity.Notification;
import com.doan.core.business.enums.Role;
import com.doan.core.business.entity.Room;
import com.doan.core.business.entity.User;
import com.doan.core.business.enums.NotificationType;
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
import com.doan.core.business.service.ReportService;
import com.doan.core.common.data.PageResponse;
import com.doan.core.common.exception.BaseException;
import com.doan.core.common.exception.ErrorCode;
import com.doan.core.common.security.SecurityUtils;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReportServiceImpl implements ReportService {

    private final LandlordReportRepository reportRepository;
    private final UserRepository userRepository;
    private final RoomRepository roomRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final NotificationRepository notificationRepository;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<UserDto> searchReportableUsers(String keyword, int page, int size) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        int safePage = Math.max(0, page);
        int safeSize = size > 0 ? Math.min(size, 50) : 20;
        String cleanKeyword = keyword != null ? keyword.trim() : null;

        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.ASC, "fullName"));
        Page<User> users = userRepository.searchReportableUsers(cleanKeyword, currentUserId, pageable);
        return PageResponse.from(users.map(UserDto::forPublicProfile));
    }

    @Override
    @Transactional
    public ReportResponse createReport(CreateReportRequest request) {
        Long reporterId = SecurityUtils.getCurrentUserId();
        if (Objects.equals(reporterId, request.getLandlordId())) {
            throw new BaseException(ErrorCode.REPORT_SELF_FORBIDDEN);
        }

        User reporter = userRepository.findById(reporterId)
                .orElseThrow(() -> new BaseException(ErrorCode.USER_NOT_FOUND));
        User landlord = userRepository.findById(request.getLandlordId())
                .orElseThrow(() -> new BaseException(ErrorCode.USER_NOT_FOUND, "Không tìm thấy thông tin tài khoản bị tố cáo"));

        if (landlord.getRole() == Role.ROLE_ADMIN) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Không thể gửi tố cáo đối với tài khoản quản trị viên");
        }

        if (reportRepository.existsByReporterIdAndLandlordIdAndStatus(reporterId, landlord.getId(), ReportStatus.PENDING)) {
            throw new BaseException(ErrorCode.REPORT_DUPLICATE_PENDING);
        }

        List<String> cleanImages = request.getEvidenceImages() == null
                ? Collections.emptyList()
                : request.getEvidenceImages().stream()
                        .filter(Objects::nonNull)
                        .map(String::trim)
                        .filter(s -> !s.isBlank())
                        .distinct()
                        .limit(5)
                        .toList();

        String evidenceJson = serializeEvidenceImages(cleanImages);
        String tempCode = "BC-TMP-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        LandlordReport report = LandlordReport.builder()
                .code(tempCode)
                .reporter(reporter)
                .landlord(landlord)
                .violationType(request.getViolationType())
                .description(request.getDescription().trim())
                .evidenceImages(evidenceJson)
                .status(ReportStatus.PENDING)
                .build();

        LandlordReport saved = reportRepository.save(report);
        saved.setCode(String.format("BC%06d", saved.getId()));
        saved = reportRepository.save(saved);

        log.info("Người dùng [{}] đã gửi báo xấu [{}] về chủ trọ [{}]",
                reporterId, saved.getCode(), landlord.getId());

        return toReportResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ReportResponse> getMyReports(ReportStatus status,
                                                      ReportViolationType violationType,
                                                      String keyword,
                                                      int page,
                                                      int size) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 50);
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
        String cleanKeyword = keyword != null ? keyword.trim() : null;

        Page<LandlordReport> result = reportRepository.filterMyReports(
                currentUserId, status, violationType, cleanKeyword, pageable);
        return PageResponse.from(result.map(this::toReportResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ReportResponse> getReportsAgainstMe(ReportStatus status,
                                                              ReportViolationType violationType,
                                                              String keyword,
                                                              int page,
                                                              int size) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 50);
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
        String cleanKeyword = keyword != null ? keyword.trim() : null;

        Page<LandlordReport> result = reportRepository.filterReportsAgainstMe(
                currentUserId, status, violationType, cleanKeyword, pageable);
        return PageResponse.from(result.map(this::toReportResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AdminReportResponse> getAdminReports(ReportStatus status,
                                                             ReportViolationType violationType,
                                                             String keyword,
                                                             int page,
                                                             int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 50);
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
        String cleanKeyword = keyword != null ? keyword.trim() : null;

        Page<LandlordReport> result = reportRepository.filterReports(status, violationType, cleanKeyword, pageable);
        Map<Long, Long> reportCountMap = loadLandlordReportCounts(result.getContent());
        return PageResponse.from(result.map(item -> toAdminResponse(item, reportCountMap)));
    }

    private Map<Long, Long> loadLandlordReportCounts(List<LandlordReport> reports) {
        Set<Long> landlordIds = reports.stream()
                .map(LandlordReport::getLandlord)
                .filter(Objects::nonNull)
                .map(User::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        if (landlordIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return reportRepository.countByLandlordIds(landlordIds).stream()
                .filter(row -> row != null && row.length >= 2 && row[0] != null && row[1] != null)
                .collect(Collectors.toMap(
                        row -> ((Number) row[0]).longValue(),
                        row -> ((Number) row[1]).longValue(),
                        Long::sum
                ));
    }

    @Override
    @Transactional(readOnly = true)
    public AdminReportResponse getAdminReportById(Long id) {
        LandlordReport report = reportRepository.findDetailById(id)
                .orElseThrow(() -> new BaseException(ErrorCode.REPORT_NOT_FOUND));
        return toAdminResponse(report);
    }

    @Override
    @Transactional
    public AdminReportResponse enforceReport(Long id, EnforceReportRequest request) {
        LandlordReport report = reportRepository.findDetailById(id)
                .orElseThrow(() -> new BaseException(ErrorCode.REPORT_NOT_FOUND));

        if (report.getStatus() != ReportStatus.PENDING) {
            throw new BaseException(ErrorCode.REPORT_ALREADY_HANDLED);
        }

        Long adminId = SecurityUtils.getCurrentUserId();
        User admin = userRepository.findById(adminId).orElse(null);

        ReportEnforceAction action = request.getAction();
        String note = request.getConclusionNote().trim();
        LocalDateTime now = LocalDateTime.now();

        switch (action) {
            case DISMISS -> {
                report.setStatus(ReportStatus.REJECTED);
                report.setAdminAction(ReportEnforceAction.DISMISS);
                report.setConclusionNote(note);
                report.setHandledBy(admin);
                report.setHandledAt(now);
                report = reportRepository.save(report);

                sendNotification(
                        report.getReporter(),
                        "Kết quả xử lý báo xấu " + report.getCode(),
                        "Quản trị viên đã xem xét và bác bỏ đơn báo xấu " + report.getCode() + ". Ghi chú: " + note,
                        report.getId()
                );
            }
            case WARN_USER -> {
                User target = report.getLandlord();
                applyBadWarning(target, note);
                userRepository.save(target);

                report.setStatus(ReportStatus.RESOLVED);
                report.setAdminAction(ReportEnforceAction.WARN_USER);
                report.setConclusionNote(note);
                report.setHandledBy(admin);
                report.setHandledAt(now);
                report = reportRepository.save(report);

                sendNotification(
                        report.getLandlord(),
                        "Cảnh báo xấu từ quản trị viên",
                        "Tài khoản của bạn vừa nhận cảnh báo xấu từ đơn tố cáo " + report.getCode() + ": " + note,
                        report.getId()
                );
                sendNotification(
                        report.getReporter(),
                        "Đã xử lý báo xấu " + report.getCode(),
                        "Quản trị viên đã duyệt đơn tố cáo và gắn cảnh báo xấu công khai lên tài khoản bị báo xấu. Ghi chú: " + note,
                        report.getId()
                );
            }
            case BAN_USER -> {
                User landlord = report.getLandlord();
                landlord.setStatus(UserStatus.LOCKED);
                landlord.setEnabled(false);
                landlord.setLockedReason(note);
                applyBadWarning(landlord, note);
                userRepository.save(landlord);
                refreshTokenRepository.revokeAllByUserId(landlord.getId());

                List<Room> landlordRooms = roomRepository.findAllByLandlordId(landlord.getId());
                for (Room r : landlordRooms) {
                    r.setIsPublic(false);
                    r.setStatus(RoomStatus.STOPPED);
                    r.setModerationStatus("REJECTED");
                    r.setModerationReason("Tài khoản chủ trọ đã bị khóa: " + note);
                    r.setModeratedAt(now);
                    r.setModeratedBy(admin);
                }
                roomRepository.saveAll(landlordRooms);

                List<LandlordReport> pendingSameLandlord =
                        reportRepository.findByLandlordIdAndStatus(landlord.getId(), ReportStatus.PENDING);
                if (pendingSameLandlord != null && !pendingSameLandlord.isEmpty()) {
                    for (LandlordReport item : pendingSameLandlord) {
                        item.setStatus(ReportStatus.RESOLVED);
                        item.setAdminAction(ReportEnforceAction.BAN_USER);
                        item.setConclusionNote(note);
                        item.setHandledBy(admin);
                        item.setHandledAt(now);
                        reportRepository.save(item);

                        if (!Objects.equals(item.getId(), report.getId())) {
                            sendNotification(
                                    item.getReporter(),
                                    "Đã xử lý báo xấu " + item.getCode(),
                                    "Tài khoản chủ trọ bạn báo xấu đã bị khóa do vi phạm.",
                                    item.getId()
                            );
                        }
                    }
                } else {
                    report.setStatus(ReportStatus.RESOLVED);
                    report.setAdminAction(ReportEnforceAction.BAN_USER);
                    report.setConclusionNote(note);
                    report.setHandledBy(admin);
                    report.setHandledAt(now);
                    report = reportRepository.save(report);
                }

                sendNotification(
                        landlord,
                        "Tài khoản đã bị khóa",
                        "Tài khoản của bạn đã bị khóa do vi phạm nghiêm trọng (" + report.getCode() + "): " + note,
                        report.getId()
                );
                sendNotification(
                        report.getReporter(),
                        "Đã xử lý báo xấu " + report.getCode(),
                        "Quản trị viên đã khóa tài khoản chủ trọ vi phạm theo báo cáo của bạn.",
                        report.getId()
                );
            }
        }

        log.info("Admin [{}] xử lý báo xấu [{}] với biện pháp [{}]", adminId, report.getCode(), action);
        return toAdminResponse(report);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PublicWarningResponse> getResolvedWarningsForUser(Long userId) {
        return reportRepository.findResolvedWarningsByTargetUserId(userId)
                .stream()
                .map(r -> PublicWarningResponse.fromEntity(r, deserializeEvidenceImages(r.getEvidenceImages())))
                .toList();
    }

    private void applyBadWarning(User target, String note) {
        if (target == null) return;
        target.setHasBadWarning(true);
        target.setWarningCount(target.getWarningCount() + 1);
        target.setWarningNote(note);
    }

    private void sendNotification(User recipient, String title, String content, Long relatedId) {
        if (recipient == null) return;
        Notification notification = Notification.builder()
                .user(recipient)
                .title(title)
                .content(content)
                .notificationType(NotificationType.SYSTEM)
                .relatedEntityType("REPORT")
                .relatedEntityId(relatedId)
                .isRead(false)
                .build();
        notificationRepository.save(notification);
    }

    private String serializeEvidenceImages(List<String> images) {
        try {
            return objectMapper.writeValueAsString(images);
        } catch (Exception e) {
            return "[]";
        }
    }

    private List<String> deserializeEvidenceImages(String json) {
        if (json == null || json.isBlank()) return Collections.emptyList();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    private ReportResponse toReportResponse(LandlordReport r) {
        User target = r.getLandlord();
        UserSummary targetSummary = target != null && target.getRole() == Role.ROLE_LANDLORD
                ? UserSummary.landlordPublic(target)
                : UserSummary.publicProfile(target);

        return ReportResponse.builder()
                .id(r.getId())
                .code(r.getCode())
                .reporter(UserSummary.publicProfile(r.getReporter()))
                .landlord(targetSummary)
                .violationType(r.getViolationType())
                .description(r.getDescription())
                .evidenceImages(deserializeEvidenceImages(r.getEvidenceImages()))
                .status(r.getStatus())
                .adminAction(r.getAdminAction())
                .conclusionNote(r.getConclusionNote())
                .handledAt(r.getHandledAt())
                .createdAt(r.getCreatedAt())
                .build();
    }

    private AdminReportResponse toAdminResponse(LandlordReport r) {
        long totalReports = r.getLandlord() != null
                ? reportRepository.countByLandlordId(r.getLandlord().getId())
                : 0L;
        return toAdminResponse(r, totalReports);
    }

    private AdminReportResponse toAdminResponse(LandlordReport r, Map<Long, Long> landlordCountMap) {
        long totalReports = r.getLandlord() != null
                ? landlordCountMap.getOrDefault(r.getLandlord().getId(), 0L)
                : 0L;
        return toAdminResponse(r, totalReports);
    }

    private AdminReportResponse toAdminResponse(LandlordReport r, long totalReports) {
        User landlord = r.getLandlord();

        ReportedLandlordSummary landlordSummary = landlord != null
                ? ReportedLandlordSummary.builder()
                        .id(landlord.getId())
                        .username(landlord.getUsername())
                        .fullName(landlord.getFullName())
                        .avatarUrl(landlord.getAvatarUrl())
                        .phone(landlord.getPhone())
                        .hasBadWarning(landlord.getHasBadWarning())
                        .warningCount(landlord.getWarningCount())
                        .warningNote(landlord.getWarningNote())
                        .status(landlord.getStatus() != null ? landlord.getStatus().name() : null)
                        .reportCount(totalReports)
                        .build()
                : null;

        return AdminReportResponse.builder()
                .id(r.getId())
                .code(r.getCode())
                .reporter(UserSummary.withContact(r.getReporter()))
                .landlord(landlordSummary)
                .violationType(r.getViolationType())
                .description(r.getDescription())
                .evidenceImages(deserializeEvidenceImages(r.getEvidenceImages()))
                .status(r.getStatus())
                .adminAction(r.getAdminAction())
                .conclusionNote(r.getConclusionNote())
                .handledByName(r.getHandledBy() != null ? r.getHandledBy().getFullName() : null)
                .handledAt(r.getHandledAt())
                .createdAt(r.getCreatedAt())
                .build();
    }
}
