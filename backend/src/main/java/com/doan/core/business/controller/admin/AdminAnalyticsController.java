package com.doan.core.business.controller.admin;

import com.doan.core.business.dto.dashboard.AdminAnalyticsResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping({"/api/admin/analytics", "/api/v1/admin/analytics"})
@RequiredArgsConstructor
@SecurityRequirement(name = "BearerAuth")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Quản trị viên - Thống kê Hệ thống", description = "Thống kê tổng quan số liệu thực tế từ CSDL")
public class AdminAnalyticsController {

    @PersistenceContext
    private EntityManager entityManager;

    @GetMapping
    @Transactional(readOnly = true)
    @Operation(summary = "Lấy số liệu thống kê tổng quan toàn sàn")
    @SuppressWarnings("unchecked")
    public ResponseEntity<AdminAnalyticsResponse> getAnalytics() {
        long totalUsers = queryCount("SELECT COUNT(*) FROM users");
        long newUsersThisMonth = queryCount(
                "SELECT COUNT(*) FROM users WHERE created_at >= DATE_TRUNC('month', CURRENT_TIMESTAMP)");
        long totalLandlords = queryCount(
                "SELECT COUNT(*) FROM users WHERE role = 'ROLE_LANDLORD'");
        long totalTenants = queryCount(
                "SELECT COUNT(*) FROM users WHERE role IN ('ROLE_TENANT', 'ROLE_USER')");

        long totalBuildings = queryCount("SELECT COUNT(*) FROM buildings");
        long newBuildingsThisMonth = queryCount(
                "SELECT COUNT(*) FROM buildings WHERE created_at >= DATE_TRUNC('month', CURRENT_TIMESTAMP)");

        long totalPosts = queryCount("SELECT COUNT(*) FROM roommate_posts");
        long newPostsThisMonth = queryCount(
                "SELECT COUNT(*) FROM roommate_posts WHERE created_at >= DATE_TRUNC('month', CURRENT_TIMESTAMP)");

        long totalApps = queryCount("SELECT COUNT(*) FROM roommate_applications");
        long approvedApps = queryCount(
                "SELECT COUNT(*) FROM roommate_applications WHERE status = 'APPROVED'");
        double matchRate = totalApps > 0
                ? Math.round((approvedApps * 1000.0) / totalApps) / 10.0
                : 0.0;
        long successfulGroups = queryCount(
                "SELECT COUNT(DISTINCT post_id) FROM roommate_applications WHERE status = 'APPROVED'");

        List<Object[]> areaRows = entityManager.createNativeQuery(
                "SELECT COALESCE(NULLIF(TRIM(district), ''), 'Khác') AS d, " +
                "COALESCE(NULLIF(TRIM(city), ''), 'Hà Nội') AS c, COUNT(*) AS cnt " +
                "FROM roommate_posts GROUP BY d, c ORDER BY cnt DESC LIMIT 6")
                .getResultList();

        List<AdminAnalyticsResponse.TopAreaDemand> topAreas = new ArrayList<>();
        for (Object[] row : areaRows) {
            String district = String.valueOf(row[0]);
            String city = String.valueOf(row[1]);
            long cnt = ((Number) row[2]).longValue();
            int pct = totalPosts > 0 ? (int) Math.round((cnt * 100.0) / totalPosts) : 0;
            topAreas.add(AdminAnalyticsResponse.TopAreaDemand.builder()
                    .district(district)
                    .city(city)
                    .postCount(cnt)
                    .percentage(pct)
                    .build());
        }

        List<AdminAnalyticsResponse.MonthlyGrowthPoint> trend = new ArrayList<>();
        YearMonth currentYm = YearMonth.now();
        for (int i = 5; i >= 0; i--) {
            YearMonth ym = currentYm.minusMonths(i);
            LocalDate start = ym.atDay(1);
            LocalDate end = ym.plusMonths(1).atDay(1);

            long uCount = ((Number) entityManager.createNativeQuery(
                    "SELECT COUNT(*) FROM users WHERE created_at >= :start AND created_at < :end")
                    .setParameter("start", start.atStartOfDay())
                    .setParameter("end", end.atStartOfDay())
                    .getSingleResult()).longValue();

            long pCount = ((Number) entityManager.createNativeQuery(
                    "SELECT COUNT(*) FROM roommate_posts WHERE created_at >= :start AND created_at < :end")
                    .setParameter("start", start.atStartOfDay())
                    .setParameter("end", end.atStartOfDay())
                    .getSingleResult()).longValue();

            long mCount = ((Number) entityManager.createNativeQuery(
                    "SELECT COUNT(*) FROM roommate_applications WHERE status = 'APPROVED' AND created_at >= :start AND created_at < :end")
                    .setParameter("start", start.atStartOfDay())
                    .setParameter("end", end.atStartOfDay())
                    .getSingleResult()).longValue();

            trend.add(AdminAnalyticsResponse.MonthlyGrowthPoint.builder()
                    .month("T" + ym.getMonthValue() + "/" + (ym.getYear() % 100))
                    .users(uCount)
                    .posts(pCount)
                    .successfulMatches(mCount)
                    .build());
        }

        return ResponseEntity.ok(AdminAnalyticsResponse.builder()
                .totalUsers(totalUsers)
                .newUsersThisMonth(newUsersThisMonth)
                .totalLandlords(totalLandlords)
                .totalTenants(totalTenants)
                .totalBuildings(totalBuildings)
                .newBuildingsThisMonth(newBuildingsThisMonth)
                .totalRoommatePosts(totalPosts)
                .newPostsThisMonth(newPostsThisMonth)
                .successfulMatchRate(matchRate)
                .successfulGroupsCount(successfulGroups)
                .topAreas(topAreas)
                .monthlyGrowthTrend(trend)
                .build());
    }

    private long queryCount(String sql) {
        Number res = (Number) entityManager.createNativeQuery(sql).getSingleResult();
        return res != null ? res.longValue() : 0L;
    }
}
