package com.doan.core.business.service.impl;

import com.doan.core.business.dto.dashboard.*;
import com.doan.core.business.entity.*;
import com.doan.core.business.enums.ComplaintStatus;
import com.doan.core.business.enums.InvoiceStatus;
import com.doan.core.business.enums.RoomStatus;
import com.doan.core.business.repository.*;
import com.doan.core.business.service.DashboardService;
import com.doan.core.common.security.SecurityUtils;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {

        private final BuildingRepository buildingRepository;
        private final RoomRepository roomRepository;
        private final TenantRepository tenantRepository;
        private final InvoiceRepository invoiceRepository;
        private final ComplaintRepository complaintRepository;

        @PersistenceContext
        private EntityManager entityManager;

        @Override
        @Transactional(readOnly = true)
        public LandlordDashboardResponse getDashboardStats(LandlordDashboardFilterRequest filter) {
                Long landlordId = SecurityUtils.getCurrentUserId();
                String billingPeriod = filter != null ? filter.getBillingPeriod() : null;
                log.info("Thống kê Dashboard cho chủ trọ id: {}, kỳ cước: {}", landlordId, billingPeriod);

                if (billingPeriod == null || billingPeriod.isBlank()) {
                        LocalDate now = LocalDate.now();
                        billingPeriod = (now.getMonthValue() < 10 ? "0" : "") + now.getMonthValue() + "/"
                                        + now.getYear();
                }

                long totalBuildings = buildingRepository.countByLandlordId(landlordId);
                long totalRooms = roomRepository.countByBuildingLandlordId(landlordId);
                long occupiedRooms = roomRepository.countByBuildingLandlordIdAndStatus(landlordId, RoomStatus.OCCUPIED);
                long availableRooms = roomRepository.countByBuildingLandlordIdAndStatus(landlordId,
                                RoomStatus.AVAILABLE);
                long maintenanceRooms = roomRepository.countByBuildingLandlordIdAndStatus(landlordId,
                                RoomStatus.UNDER_MAINTENANCE);

                double occupancyRate = 0.0;
                if (totalRooms > 0) {
                        occupancyRate = Math.round(((double) occupiedRooms / totalRooms * 100.0) * 10.0) / 10.0;
                }

                long activeTenants = tenantRepository.countActiveTenantsByLandlordId(landlordId);
                long unpaidInvoices = invoiceRepository.countByContractLandlordIdAndStatusIn(
                                landlordId,
                                List.of(InvoiceStatus.UNPAID, InvoiceStatus.PARTIALLY_PAID, InvoiceStatus.OVERDUE));
                long pendingComplaints = complaintRepository.countByContractLandlordIdAndStatus(landlordId,
                                ComplaintStatus.PENDING);

                Long monthlyRevenue = invoiceRepository.sumRevenueByLandlordAndPeriod(landlordId, billingPeriod);
                if (monthlyRevenue == null) {
                        monthlyRevenue = 0L;
                }

                // 1. Tính xu hướng doanh thu 6 tháng gần nhất
                List<RevenueTrendItem> trendList = new ArrayList<>();
                LocalDate currentMonth = LocalDate.now();
                for (int i = 5; i >= 0; i--) {
                        LocalDate m = currentMonth.minusMonths(i);
                        String pStr = (m.getMonthValue() < 10 ? "0" : "") + m.getMonthValue() + "/" + m.getYear();
                        String displayMonth = "T" + m.getMonthValue();
                        Long rev = invoiceRepository.sumRevenueByLandlordAndPeriod(landlordId, pStr);
                        trendList.add(RevenueTrendItem.builder()
                                        .month(displayMonth)
                                        .revenue(rev != null ? rev : 0L)
                                        .build());
                }

                // 2. Tìm danh sách công nợ quá hạn
                List<Invoice> allInvoices = invoiceRepository.filterInvoices(
                                landlordId, null, null, null, null, null,
                                PageRequest.of(0, 1000, Sort.by(Sort.Direction.DESC, "id"))).getContent();
                List<OverdueDebtItem> debtList = allInvoices.stream()
                                .filter(inv -> inv.getStatus() == InvoiceStatus.UNPAID
                                                || inv.getStatus() == InvoiceStatus.PARTIALLY_PAID
                                                || inv.getStatus() == InvoiceStatus.OVERDUE)
                                .filter(inv -> inv.getDueDate().isBefore(LocalDate.now()))
                                .map(inv -> {
                                        long remaining = Math.max(0, inv.getTotalAmount() - inv.getPaidAmount());
                                        long daysLate = ChronoUnit.DAYS.between(inv.getDueDate(),
                                                        LocalDate.now());
                                        Contract contract = inv.getContract();
                                        Room room = contract.getRoom();
                                        String rName = room.getName();
                                        Building building = room.getBuilding();
                                        String bName = building != null ? building.getName() : "Phòng độc lập";
                                        ContractTenant repCt = contract.getContractTenants() != null
                                                        ? contract.getContractTenants().stream()
                                                                        .filter(ct -> Boolean.TRUE.equals(ct.getIsRepresentative()))
                                                                        .findFirst()
                                                                        .orElse(null)
                                                         : null;
                                        Tenant repTenant = repCt != null ? repCt.getTenant() : null;
                                        String tName = repTenant != null ? repTenant.getFullName() : "---";
                                        String phone = repTenant != null ? repTenant.getPhone() : "---";

                                        return OverdueDebtItem.builder()
                                                        .roomName(rName)
                                                        .buildingName(bName)
                                                        .tenantName(tName)
                                                        .phone(phone)
                                                        .debtAmount(remaining)
                                                        .daysLate(daysLate)
                                                        .build();
                                })
                                .filter(item -> item.getDebtAmount() > 0)
                                .limit(10)
                                .collect(Collectors.toList());

                return LandlordDashboardResponse.builder()
                                .monthlyRevenue(monthlyRevenue)
                                .occupancyRate(occupancyRate)
                                .totalBuildings(totalBuildings)
                                .totalRooms(totalRooms)
                                .occupiedRooms(occupiedRooms)
                                .availableRooms(availableRooms)
                                .maintenanceRooms(maintenanceRooms)
                                .activeTenants(activeTenants)
                                .unpaidInvoicesCount(unpaidInvoices)
                                .pendingComplaintsCount(pendingComplaints)
                                .revenueTrend(trendList)
                                .overdueDebts(debtList)
                                .build();
        }

        @Override
        @Transactional(readOnly = true)
        @SuppressWarnings("unchecked")
        public AdminAnalyticsResponse getAdminAnalytics() {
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

                List<TopAreaDemand> topAreas = new ArrayList<>();
                for (Object[] row : areaRows) {
                        String district = String.valueOf(row[0]);
                        String city = String.valueOf(row[1]);
                        long cnt = ((Number) row[2]).longValue();
                        int pct = totalPosts > 0 ? (int) Math.round((cnt * 100.0) / totalPosts) : 0;
                        topAreas.add(TopAreaDemand.builder()
                                        .district(district)
                                        .city(city)
                                        .postCount(cnt)
                                        .percentage(pct)
                                        .build());
                }

                List<MonthlyGrowthPoint> trend = new ArrayList<>();
                YearMonth currentYm = YearMonth.now();
                for (int i = 5; i >= 0; i--) {
                        YearMonth ym = currentYm.minusMonths(i);
                        LocalDateTime start = ym.atDay(1).atStartOfDay();
                        LocalDateTime end = ym.plusMonths(1).atDay(1).atStartOfDay();

                        long uCount = queryCountBetween(
                                        "SELECT COUNT(*) FROM users WHERE created_at >= :start AND created_at < :end",
                                        start, end);
                        long pCount = queryCountBetween(
                                        "SELECT COUNT(*) FROM roommate_posts WHERE created_at >= :start AND created_at < :end",
                                        start, end);
                        long mCount = queryCountBetween(
                                        "SELECT COUNT(*) FROM roommate_applications WHERE status = 'APPROVED' AND created_at >= :start AND created_at < :end",
                                        start, end);

                        trend.add(MonthlyGrowthPoint.builder()
                                        .month("T" + ym.getMonthValue() + "/" + (ym.getYear() % 100))
                                        .users(uCount)
                                        .posts(pCount)
                                        .successfulMatches(mCount)
                                        .build());
                }

                return AdminAnalyticsResponse.builder()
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
                                .build();
        }

        private long queryCount(String sql) {
                Number res = (Number) entityManager.createNativeQuery(sql).getSingleResult();
                return res != null ? res.longValue() : 0L;
        }

        private long queryCountBetween(String sql, LocalDateTime start, LocalDateTime end) {
                Number res = (Number) entityManager.createNativeQuery(sql)
                                .setParameter("start", start)
                                .setParameter("end", end)
                                .getSingleResult();
                return res != null ? res.longValue() : 0L;
        }
}
