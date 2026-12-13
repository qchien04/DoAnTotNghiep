package com.doan.core.business.repository;

import com.doan.core.business.entity.Contract;
import com.doan.core.business.enums.ContractStatus;
import com.doan.core.business.enums.TenantLinkStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ContractRepository extends JpaRepository<Contract, Long> {

       List<Contract> findByRoomId(Long roomId);

       Optional<Contract> findByIdAndLandlordId(Long id, Long landlordId);

       @Query("SELECT DISTINCT c FROM Contract c " +
              "JOIN FETCH c.room r " +
              "LEFT JOIN FETCH r.building b " +
              "LEFT JOIN FETCH c.contractTenants ct " +
              "LEFT JOIN FETCH ct.tenant t " +
              "LEFT JOIN FETCH t.user u " +
              "WHERE c.id = :id AND c.landlord.id = :landlordId")
       Optional<Contract> findByIdAndLandlordIdWithDetails(@Param("id") Long id, @Param("landlordId") Long landlordId);

       boolean existsByRoomIdAndStatus(Long roomId, ContractStatus status);

       boolean existsByRoomBuildingId(Long buildingId);

       boolean existsByRoomBuildingIdAndStatus(Long buildingId, ContractStatus status);

       @Query("SELECT c FROM Contract c " +
              "JOIN FETCH c.room r " +
              "LEFT JOIN FETCH r.building b " +
              "LEFT JOIN FETCH c.landlord " +
              "WHERE c.rootContractId = :rootId " +
              "ORDER BY c.version ASC, c.id ASC")
       List<Contract> findHistoryByRootId(@Param("rootId") Long rootId);

       @Query("SELECT DISTINCT c FROM Contract c " +
              "JOIN FETCH c.room r " +
              "LEFT JOIN FETCH r.building b " +
              "LEFT JOIN FETCH c.contractTenants ct " +
              "LEFT JOIN FETCH ct.tenant t " +
              "WHERE c.landlord.id = :landlordId AND c.status = com.doan.core.business.enums.ContractStatus.ACTIVE")
       List<Contract> findActiveContractsWithDetailsByLandlordId(@Param("landlordId") Long landlordId);

       @Query("SELECT DISTINCT c FROM Contract c " +
              "JOIN FETCH c.room r " +
              "LEFT JOIN FETCH r.building b " +
              "LEFT JOIN FETCH c.contractTenants ct " +
              "LEFT JOIN FETCH ct.tenant t " +
              "LEFT JOIN FETCH t.user u " +
              "WHERE c.id = :id")
       Optional<Contract> findByIdWithDetails(@Param("id") Long id);

       @Query(value = "SELECT DISTINCT c FROM Contract c " +
                     "JOIN FETCH c.room r " +
                     "LEFT JOIN FETCH r.building b " +
                     "LEFT JOIN FETCH c.contractTenants ct " +
                     "LEFT JOIN FETCH ct.tenant t " +
                     "WHERE c.landlord.id = :landlordId " +
                     "AND (:buildingId IS NULL OR (b IS NOT NULL AND b.id = :buildingId)) " +
                     "AND (:tenantId IS NULL OR EXISTS (SELECT 1 FROM ContractTenant ct2 WHERE ct2.contract = c AND ct2.tenant.id = :tenantId)) " +
                     "AND (:status IS NULL OR c.status = :status) " +
                     "AND (:keyword IS NULL OR :keyword = '' OR " +
                     "     LOWER(r.name) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
                     "     (b IS NOT NULL AND LOWER(b.name) LIKE LOWER(CONCAT('%', :keyword, '%'))) OR " +
                     "     (t IS NOT NULL AND (LOWER(t.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR t.phone LIKE CONCAT('%', :keyword, '%'))) OR " +
                     "     CONCAT('HD', c.id) LIKE CONCAT('%', :keyword, '%'))",
              countQuery = "SELECT COUNT(DISTINCT c) FROM Contract c " +
                           "JOIN c.room r " +
                           "LEFT JOIN r.building b " +
                           "LEFT JOIN c.contractTenants ct " +
                           "LEFT JOIN ct.tenant t " +
                           "WHERE c.landlord.id = :landlordId " +
                           "AND (:buildingId IS NULL OR (b IS NOT NULL AND b.id = :buildingId)) " +
                           "AND (:tenantId IS NULL OR EXISTS (SELECT 1 FROM ContractTenant ct2 WHERE ct2.contract = c AND ct2.tenant.id = :tenantId)) " +
                           "AND (:status IS NULL OR c.status = :status) " +
                           "AND (:keyword IS NULL OR :keyword = '' OR " +
                           "     LOWER(r.name) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
                           "     (b IS NOT NULL AND LOWER(b.name) LIKE LOWER(CONCAT('%', :keyword, '%'))) OR " +
                           "     (t IS NOT NULL AND (LOWER(t.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR t.phone LIKE CONCAT('%', :keyword, '%'))) OR " +
                           "     CONCAT('HD', c.id) LIKE CONCAT('%', :keyword, '%'))")
       Page<Contract> filterContracts(@Param("landlordId") Long landlordId,
                     @Param("buildingId") Long buildingId,
                     @Param("tenantId") Long tenantId,
                     @Param("status") ContractStatus status,
                     @Param("keyword") String keyword,
                     Pageable pageable);


       @Query("SELECT DISTINCT c FROM Contract c " +
                     "JOIN c.contractTenants ct " +
                     "JOIN ct.tenant tn " +
                     "WHERE tn.user.id = :userId AND tn.linkStatus = :linkStatus " +
                     "AND c.room.id = :roomId AND c.status = com.doan.core.business.enums.ContractStatus.ACTIVE")
       Optional<Contract> findActiveContractByUserIdAndRoomId(
                     @Param("userId") Long userId,
                     @Param("linkStatus") TenantLinkStatus linkStatus,
                     @Param("roomId") Long roomId);

       @Query("SELECT CASE WHEN COUNT(c) > 0 THEN true ELSE false END FROM Contract c " +
                     "JOIN c.contractTenants ct " +
                     "JOIN ct.tenant tn " +
                     "WHERE tn.user.id = :userId AND tn.linkStatus = :linkStatus " +
                     "AND c.room.id = :roomId " +
                     "AND c.status = com.doan.core.business.enums.ContractStatus.TERMINATED " +
                     "AND c.terminatedAt >= :since")
       boolean existsTerminatedContractByUserIdAndRoomIdSince(
                     @Param("userId") Long userId,
                     @Param("linkStatus") TenantLinkStatus linkStatus,
                     @Param("roomId") Long roomId,
                     @Param("since") LocalDateTime since);

       @Query(value = "SELECT DISTINCT c FROM Contract c " +
                     "JOIN c.contractTenants ct " +
                     "JOIN ct.tenant tn " +
                     "JOIN FETCH c.room r " +
                     "LEFT JOIN FETCH r.building b " +
                     "LEFT JOIN FETCH c.landlord l " +
                     "WHERE tn.user.id = :userId " +
                     "AND (:status IS NULL OR c.status = :status) " +
                     "AND (:keyword IS NULL OR :keyword = '' OR " +
                     "     LOWER(r.name) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
                     "     (b IS NOT NULL AND LOWER(b.name) LIKE LOWER(CONCAT('%', :keyword, '%'))) OR " +
                     "     (l IS NOT NULL AND (LOWER(l.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR l.phone LIKE CONCAT('%', :keyword, '%'))) OR " +
                     "     CONCAT('HD', c.id) LIKE CONCAT('%', :keyword, '%'))",
              countQuery = "SELECT COUNT(DISTINCT c) FROM Contract c " +
                           "JOIN c.contractTenants ct " +
                           "JOIN ct.tenant tn " +
                           "JOIN c.room r " +
                           "LEFT JOIN r.building b " +
                           "LEFT JOIN c.landlord l " +
                           "WHERE tn.user.id = :userId " +
                           "AND (:status IS NULL OR c.status = :status) " +
                           "AND (:keyword IS NULL OR :keyword = '' OR " +
                           "     LOWER(r.name) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
                           "     (b IS NOT NULL AND LOWER(b.name) LIKE LOWER(CONCAT('%', :keyword, '%'))) OR " +
                           "     (l IS NOT NULL AND (LOWER(l.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR l.phone LIKE CONCAT('%', :keyword, '%'))) OR " +
                           "     CONCAT('HD', c.id) LIKE CONCAT('%', :keyword, '%'))")
       Page<Contract> filterTenantContracts(@Param("userId") Long userId,
                     @Param("status") ContractStatus status,
                     @Param("keyword") String keyword,
                     Pageable pageable);
}
