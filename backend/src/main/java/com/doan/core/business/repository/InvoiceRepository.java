package com.doan.core.business.repository;

import com.doan.core.business.entity.Invoice;
import com.doan.core.business.enums.InvoiceStatus;
import com.doan.core.business.enums.InvoiceType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

    Optional<Invoice> findByIdAndContractLandlordId(Long id, Long landlordId);

    boolean existsByContractRootContractIdAndBillingPeriodAndInvoiceTypeAndStatusNot(
            Long rootContractId, String billingPeriod, InvoiceType invoiceType, InvoiceStatus status);

    @Query(value = """
            SELECT EXISTS (
                SELECT 1
                FROM invoices i
                JOIN contracts c ON c.id = i.contract_id
                WHERE c.root_contract_id = :rootContractId
                  AND i.invoice_type = 'MONTHLY'
                  AND i.status <> 'CANCELLED'
                  AND i.billing_period ~ '^(0[1-9]|1[0-2])/\\d{4}$'
                  AND TO_DATE(i.billing_period, 'MM/YYYY') > TO_DATE(:billingPeriod, 'MM/YYYY')
            )
            """, nativeQuery = true)
    boolean existsLaterMonthlyInvoice(
            @Param("rootContractId") Long rootContractId,
            @Param("billingPeriod") String billingPeriod);

    List<Invoice> findByContractRootContractIdAndStatusInOrderByIdDesc(Long rootContractId, List<InvoiceStatus> statuses);

    @Query("SELECT DISTINCT c.rootContractId FROM Invoice i " +
           "JOIN i.contract c " +
           "WHERE c.landlord.id = :landlordId " +
           "AND i.billingPeriod = :billingPeriod " +
           "AND i.invoiceType = com.doan.core.business.enums.InvoiceType.MONTHLY " +
           "AND i.status <> com.doan.core.business.enums.InvoiceStatus.CANCELLED")
    List<Long> findBilledRootContractIds(
            @Param("landlordId") Long landlordId,
            @Param("billingPeriod") String billingPeriod);

    @Query(value = "SELECT DISTINCT i FROM Invoice i " +
           "JOIN FETCH i.contract c " +
           "JOIN FETCH c.room r " +
           "LEFT JOIN FETCH r.building b " +
           "LEFT JOIN c.contractTenants ct " +
           "LEFT JOIN ct.tenant t " +
           "WHERE c.landlord.id = :landlordId " +
           "AND (:buildingId IS NULL OR (b IS NOT NULL AND b.id = :buildingId)) " +
           "AND (:billingPeriod IS NULL OR i.billingPeriod = :billingPeriod) " +
           "AND (:invoiceType IS NULL OR i.invoiceType = :invoiceType) " +
           "AND (:status IS NULL OR i.status = :status) " +
           "AND (:keyword IS NULL OR :keyword = '' OR " +
           "     LOWER(r.name) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "     (b IS NOT NULL AND LOWER(b.name) LIKE LOWER(CONCAT('%', :keyword, '%'))) OR " +
           "     (t IS NOT NULL AND (LOWER(t.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR t.phone LIKE CONCAT('%', :keyword, '%'))) OR " +
           "     CONCAT('INV', i.id) LIKE CONCAT('%', :keyword, '%'))",
           countQuery = "SELECT COUNT(DISTINCT i) FROM Invoice i " +
           "JOIN i.contract c " +
           "JOIN c.room r " +
           "LEFT JOIN r.building b " +
           "LEFT JOIN c.contractTenants ct " +
           "LEFT JOIN ct.tenant t " +
           "WHERE c.landlord.id = :landlordId " +
           "AND (:buildingId IS NULL OR (b IS NOT NULL AND b.id = :buildingId)) " +
           "AND (:billingPeriod IS NULL OR i.billingPeriod = :billingPeriod) " +
           "AND (:invoiceType IS NULL OR i.invoiceType = :invoiceType) " +
           "AND (:status IS NULL OR i.status = :status) " +
           "AND (:keyword IS NULL OR :keyword = '' OR " +
           "     LOWER(r.name) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "     (b IS NOT NULL AND LOWER(b.name) LIKE LOWER(CONCAT('%', :keyword, '%'))) OR " +
           "     (t IS NOT NULL AND (LOWER(t.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR t.phone LIKE CONCAT('%', :keyword, '%'))) OR " +
           "     CONCAT('INV', i.id) LIKE CONCAT('%', :keyword, '%'))")
    Page<Invoice> filterInvoices(@Param("landlordId") Long landlordId,
                                 @Param("buildingId") Long buildingId,
                                 @Param("billingPeriod") String billingPeriod,
                                 @Param("invoiceType") InvoiceType invoiceType,
                                 @Param("status") InvoiceStatus status,
                                 @Param("keyword") String keyword,
                                 Pageable pageable);

    @Query(value = "SELECT DISTINCT i FROM Invoice i " +
           "JOIN FETCH i.contract c " +
           "JOIN c.contractTenants ct " +
           "JOIN ct.tenant tn " +
           "JOIN FETCH c.room r " +
           "LEFT JOIN FETCH r.building b " +
           "LEFT JOIN c.contractTenants ct2 " +
           "LEFT JOIN ct2.tenant t " +
           "WHERE tn.user.id = :userId " +
           "AND tn.linkStatus = 'LINKED' " +
           "AND i.status <> 'DRAFT' " +
           "AND (:status IS NULL OR i.status = :status) " +
           "AND (:billingPeriod IS NULL OR i.billingPeriod = :billingPeriod) " +
           "AND (:keyword IS NULL OR :keyword = '' OR " +
           "     LOWER(r.name) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "     (b IS NOT NULL AND LOWER(b.name) LIKE LOWER(CONCAT('%', :keyword, '%'))) OR " +
           "     LOWER(i.billingPeriod) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "     (t IS NOT NULL AND (LOWER(t.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR t.phone LIKE CONCAT('%', :keyword, '%'))) OR " +
           "     CONCAT('INV', i.id) LIKE CONCAT('%', :keyword, '%') OR " +
           "     CONCAT('HD', i.id) LIKE CONCAT('%', :keyword, '%'))",
           countQuery = "SELECT COUNT(DISTINCT i) FROM Invoice i " +
           "JOIN i.contract c " +
           "JOIN c.contractTenants ct " +
           "JOIN ct.tenant tn " +
           "JOIN c.room r " +
           "LEFT JOIN r.building b " +
           "LEFT JOIN c.contractTenants ct2 " +
           "LEFT JOIN ct2.tenant t " +
           "WHERE tn.user.id = :userId " +
           "AND tn.linkStatus = 'LINKED' " +
           "AND i.status <> 'DRAFT' " +
           "AND (:status IS NULL OR i.status = :status) " +
           "AND (:billingPeriod IS NULL OR i.billingPeriod = :billingPeriod) " +
           "AND (:keyword IS NULL OR :keyword = '' OR " +
           "     LOWER(r.name) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "     (b IS NOT NULL AND LOWER(b.name) LIKE LOWER(CONCAT('%', :keyword, '%'))) OR " +
           "     LOWER(i.billingPeriod) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "     (t IS NOT NULL AND (LOWER(t.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR t.phone LIKE CONCAT('%', :keyword, '%'))) OR " +
           "     CONCAT('INV', i.id) LIKE CONCAT('%', :keyword, '%') OR " +
           "     CONCAT('HD', i.id) LIKE CONCAT('%', :keyword, '%'))")
    Page<Invoice> filterTenantInvoices(@Param("userId") Long userId,
                                       @Param("status") InvoiceStatus status,
                                       @Param("billingPeriod") String billingPeriod,
                                       @Param("keyword") String keyword,
                                       Pageable pageable);

    List<Invoice> findByStatusInAndDueDateBefore(Collection<InvoiceStatus> statuses, LocalDate date);

    long countByContractLandlordIdAndStatusIn(Long landlordId, Collection<InvoiceStatus> statuses);

    @Query("SELECT COALESCE(SUM(CASE WHEN i.paidAmount > i.depositApplied THEN i.paidAmount - i.depositApplied ELSE 0L END), 0L) " +
           "FROM Invoice i WHERE i.contract.landlord.id = :landlordId " +
           "AND i.billingPeriod = :billingPeriod " +
           "AND i.status <> com.doan.core.business.enums.InvoiceStatus.CANCELLED")
    Long sumRevenueByLandlordAndPeriod(@Param("landlordId") Long landlordId,
                                       @Param("billingPeriod") String billingPeriod);
}
