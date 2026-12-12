package com.doan.core.business.repository;

import com.doan.core.business.entity.LandlordReport;
import com.doan.core.business.enums.ReportStatus;
import com.doan.core.business.enums.ReportViolationType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface LandlordReportRepository extends JpaRepository<LandlordReport, Long> {

    boolean existsByReporterIdAndLandlordIdAndStatus(Long reporterId, Long landlordId, ReportStatus status);

    long countByLandlordId(Long landlordId);

    @Query("SELECT r.landlord.id, COUNT(r) FROM LandlordReport r " +
           "WHERE r.landlord.id IN :landlordIds GROUP BY r.landlord.id")
    List<Object[]> countByLandlordIds(@Param("landlordIds") Collection<Long> landlordIds);

    long countByLandlordIdAndStatus(Long landlordId, ReportStatus status);

    List<LandlordReport> findByLandlordIdAndStatus(Long landlordId, ReportStatus status);

    @Query("SELECT r FROM LandlordReport r " +
           "JOIN FETCH r.reporter rep " +
           "JOIN FETCH r.landlord ll " +
           "LEFT JOIN FETCH r.handledBy hb " +
           "WHERE ll.id = :targetUserId " +
           "AND r.status = com.doan.core.business.enums.ReportStatus.RESOLVED " +
           "AND r.adminAction IN (" +
           "  com.doan.core.business.enums.ReportEnforceAction.WARN_USER, " +
           "  com.doan.core.business.enums.ReportEnforceAction.BAN_USER" +
           ") " +
           "ORDER BY r.handledAt DESC, r.id DESC")
    List<LandlordReport> findResolvedWarningsByTargetUserId(@Param("targetUserId") Long targetUserId);

    @Query("SELECT r FROM LandlordReport r " +
           "JOIN FETCH r.reporter rep " +
           "JOIN FETCH r.landlord ll " +
           "LEFT JOIN FETCH r.handledBy hb " +
           "WHERE r.id = :id")
    Optional<LandlordReport> findDetailById(@Param("id") Long id);

    @Query(value = "SELECT r FROM LandlordReport r " +
           "JOIN FETCH r.reporter rep " +
           "JOIN FETCH r.landlord ll " +
           "WHERE (:status IS NULL OR r.status = :status) " +
           "AND (:violationType IS NULL OR r.violationType = :violationType) " +
           "AND (:keyword IS NULL OR :keyword = '' OR " +
           "     LOWER(r.code) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "     LOWER(ll.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "     LOWER(COALESCE(ll.phone, '')) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "     LOWER(rep.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')))",
           countQuery = "SELECT COUNT(r) FROM LandlordReport r " +
           "JOIN r.reporter rep " +
           "JOIN r.landlord ll " +
           "WHERE (:status IS NULL OR r.status = :status) " +
           "AND (:violationType IS NULL OR r.violationType = :violationType) " +
           "AND (:keyword IS NULL OR :keyword = '' OR " +
           "     LOWER(r.code) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "     LOWER(ll.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "     LOWER(COALESCE(ll.phone, '')) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "     LOWER(rep.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')))")
    Page<LandlordReport> filterReports(@Param("status") ReportStatus status,
                                       @Param("violationType") ReportViolationType violationType,
                                       @Param("keyword") String keyword,
                                       Pageable pageable);

    @Query(value = "SELECT r FROM LandlordReport r " +
           "JOIN FETCH r.reporter rep " +
           "JOIN FETCH r.landlord ll " +
           "LEFT JOIN FETCH r.handledBy hb " +
           "WHERE rep.id = :reporterId " +
           "AND (:status IS NULL OR r.status = :status) " +
           "AND (:violationType IS NULL OR r.violationType = :violationType) " +
           "AND (:keyword IS NULL OR :keyword = '' OR " +
           "     LOWER(r.code) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "     LOWER(ll.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "     LOWER(COALESCE(ll.phone, '')) LIKE LOWER(CONCAT('%', :keyword, '%')))",
           countQuery = "SELECT COUNT(r) FROM LandlordReport r " +
           "JOIN r.reporter rep " +
           "JOIN r.landlord ll " +
           "WHERE rep.id = :reporterId " +
           "AND (:status IS NULL OR r.status = :status) " +
           "AND (:violationType IS NULL OR r.violationType = :violationType) " +
           "AND (:keyword IS NULL OR :keyword = '' OR " +
           "     LOWER(r.code) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "     LOWER(ll.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "     LOWER(COALESCE(ll.phone, '')) LIKE LOWER(CONCAT('%', :keyword, '%')))")
    Page<LandlordReport> filterMyReports(@Param("reporterId") Long reporterId,
                                         @Param("status") ReportStatus status,
                                         @Param("violationType") ReportViolationType violationType,
                                         @Param("keyword") String keyword,
                                         Pageable pageable);

    @Query(value = "SELECT r FROM LandlordReport r " +
           "JOIN FETCH r.reporter rep " +
           "JOIN FETCH r.landlord ll " +
           "LEFT JOIN FETCH r.handledBy hb " +
           "WHERE ll.id = :targetUserId " +
           "AND (:status IS NULL OR r.status = :status) " +
           "AND (:violationType IS NULL OR r.violationType = :violationType) " +
           "AND (:keyword IS NULL OR :keyword = '' OR " +
           "     LOWER(r.code) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "     LOWER(rep.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "     LOWER(COALESCE(rep.phone, '')) LIKE LOWER(CONCAT('%', :keyword, '%')))",
           countQuery = "SELECT COUNT(r) FROM LandlordReport r " +
           "JOIN r.reporter rep " +
           "JOIN r.landlord ll " +
           "WHERE ll.id = :targetUserId " +
           "AND (:status IS NULL OR r.status = :status) " +
           "AND (:violationType IS NULL OR r.violationType = :violationType) " +
           "AND (:keyword IS NULL OR :keyword = '' OR " +
           "     LOWER(r.code) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "     LOWER(rep.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "     LOWER(COALESCE(rep.phone, '')) LIKE LOWER(CONCAT('%', :keyword, '%')))")
    Page<LandlordReport> filterReportsAgainstMe(@Param("targetUserId") Long targetUserId,
                                                @Param("status") ReportStatus status,
                                                @Param("violationType") ReportViolationType violationType,
                                                @Param("keyword") String keyword,
                                                Pageable pageable);
}
