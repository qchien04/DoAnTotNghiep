package com.doan.core.business.repository;

import com.doan.core.business.entity.Role;
import com.doan.core.business.entity.User;
import com.doan.core.business.enums.UserStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    Optional<User> findByEmail(String email);

    Optional<User> findByPhone(String phone);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    boolean existsByPhone(String phone);

    @Query(value = "SELECT u FROM User u " +
            "WHERE (:role IS NULL OR u.role = :role) " +
            "AND (:status IS NULL OR u.status = :status) " +
            "AND (:keyword IS NULL OR :keyword = '' OR " +
            "     LOWER(u.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
            "     LOWER(u.username) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
            "     LOWER(u.email) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
            "     (u.phone IS NOT NULL AND LOWER(u.phone) LIKE LOWER(CONCAT('%', :keyword, '%'))))",
            countQuery = "SELECT COUNT(u) FROM User u " +
            "WHERE (:role IS NULL OR u.role = :role) " +
            "AND (:status IS NULL OR u.status = :status) " +
            "AND (:keyword IS NULL OR :keyword = '' OR " +
            "     LOWER(u.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
            "     LOWER(u.username) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
            "     LOWER(u.email) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
            "     (u.phone IS NOT NULL AND LOWER(u.phone) LIKE LOWER(CONCAT('%', :keyword, '%'))))")
    Page<User> filterUsers(@Param("role") Role role,
                           @Param("status") UserStatus status,
                           @Param("keyword") String keyword,
                           Pageable pageable);

    Optional<User> findByIdCardNumber(String idCardNumber);

    boolean existsByIdCardNumber(String idCardNumber);

    boolean existsByIdCardNumberAndIdNot(String idCardNumber, Long id);

    @Query(value = "SELECT u FROM User u " +
            "WHERE u.status = com.doan.core.business.enums.UserStatus.ACTIVE " +
            "AND u.enabled = true " +
            "AND u.role IN (com.doan.core.business.entity.Role.ROLE_TENANT, com.doan.core.business.entity.Role.ROLE_USER) " +
            "AND u.id <> :excludeUserId " +
            "AND (" +
            "     LOWER(u.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
            "     LOWER(u.username) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
            "     LOWER(u.email) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
            "     (u.phone IS NOT NULL AND LOWER(u.phone) LIKE LOWER(CONCAT('%', :keyword, '%')))" +
            ")",
            countQuery = "SELECT COUNT(u) FROM User u " +
            "WHERE u.status = com.doan.core.business.enums.UserStatus.ACTIVE " +
            "AND u.enabled = true " +
            "AND u.role IN (com.doan.core.business.entity.Role.ROLE_TENANT, com.doan.core.business.entity.Role.ROLE_USER) " +
            "AND u.id <> :excludeUserId " +
            "AND (" +
            "     LOWER(u.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
            "     LOWER(u.username) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
            "     LOWER(u.email) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
            "     (u.phone IS NOT NULL AND LOWER(u.phone) LIKE LOWER(CONCAT('%', :keyword, '%')))" +
            ")")
    Page<User> searchLinkableUsers(@Param("keyword") String keyword,
                                   @Param("excludeUserId") Long excludeUserId,
                                   Pageable pageable);

    @Query(value = "SELECT u FROM User u " +
            "WHERE u.role = com.doan.core.business.entity.Role.ROLE_LANDLORD " +
            "AND u.status = com.doan.core.business.enums.UserStatus.ACTIVE " +
            "AND u.enabled = true " +
            "AND (:verifiedOnly IS NULL OR :verifiedOnly = false OR u.landlordVerified = true) " +
            "AND (:keyword IS NULL OR :keyword = '' OR " +
            "     LOWER(u.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
            "     (u.phone IS NOT NULL AND LOWER(u.phone) LIKE LOWER(CONCAT('%', :keyword, '%'))))",
            countQuery = "SELECT COUNT(u) FROM User u " +
            "WHERE u.role = com.doan.core.business.entity.Role.ROLE_LANDLORD " +
            "AND u.status = com.doan.core.business.enums.UserStatus.ACTIVE " +
            "AND u.enabled = true " +
            "AND (:verifiedOnly IS NULL OR :verifiedOnly = false OR u.landlordVerified = true) " +
            "AND (:keyword IS NULL OR :keyword = '' OR " +
            "     LOWER(u.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
            "     (u.phone IS NOT NULL AND LOWER(u.phone) LIKE LOWER(CONCAT('%', :keyword, '%'))))")
    Page<User> filterPublicLandlords(@Param("keyword") String keyword,
                                     @Param("verifiedOnly") Boolean verifiedOnly,
                                     Pageable pageable);

    @Query("SELECT u FROM User u WHERE u.id = :id " +
           "AND u.role = com.doan.core.business.entity.Role.ROLE_LANDLORD " +
           "AND u.status = com.doan.core.business.enums.UserStatus.ACTIVE " +
           "AND u.enabled = true")
    Optional<User> findPublicLandlordById(@Param("id") Long id);

    @Query(value = "SELECT u FROM User u " +
           "WHERE u.role <> com.doan.core.business.entity.Role.ROLE_ADMIN " +
           "AND u.id <> :excludeUserId " +
           "AND (:keyword IS NULL OR :keyword = '' OR " +
           "     LOWER(u.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "     LOWER(u.username) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "     LOWER(u.email) LIKE LOWER(CONCAT('%', :keyword, '%')))",
           countQuery = "SELECT COUNT(u) FROM User u " +
           "WHERE u.role <> com.doan.core.business.entity.Role.ROLE_ADMIN " +
           "AND u.id <> :excludeUserId " +
           "AND (:keyword IS NULL OR :keyword = '' OR " +
           "     LOWER(u.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "     LOWER(u.username) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "     LOWER(u.email) LIKE LOWER(CONCAT('%', :keyword, '%')))")
    Page<User> searchReportableUsers(@Param("keyword") String keyword,
                                     @Param("excludeUserId") Long excludeUserId,
                                     Pageable pageable);

    @Query("SELECT u FROM User u WHERE u.id = :id " +
           "AND u.role IN (com.doan.core.business.entity.Role.ROLE_TENANT, com.doan.core.business.entity.Role.ROLE_USER) " +
           "AND u.status = com.doan.core.business.enums.UserStatus.ACTIVE " +
           "AND u.enabled = true")
    Optional<User> findPublicTenantById(@Param("id") Long id);
}
