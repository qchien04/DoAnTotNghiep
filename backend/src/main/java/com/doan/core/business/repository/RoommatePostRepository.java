package com.doan.core.business.repository;

import com.doan.core.business.entity.RoommatePost;
import com.doan.core.business.enums.GenderPreference;
import com.doan.core.business.enums.RoommatePostStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface RoommatePostRepository extends JpaRepository<RoommatePost, Long> {

       List<RoommatePost> findByAuthorIdOrderByCreatedAtDesc(Long authorId);

       List<RoommatePost> findByAuthorIdAndStatusOrderByCreatedAtDesc(Long authorId, RoommatePostStatus status);

       List<RoommatePost> findByRoomIdAndStatus(Long roomId, RoommatePostStatus status);

       List<RoommatePost> findByStatusAndExpiresAtBefore(RoommatePostStatus status, java.time.LocalDateTime expiresAt);

       @Query(value = "SELECT DISTINCT p FROM RoommatePost p WHERE (p.author.id = :userId OR EXISTS (SELECT 1 FROM RoommateApplication a WHERE a.post = p AND a.applicant.id = :userId AND a.status = com.doan.core.business.enums.RoommateApplicationStatus.APPROVED)) " +
                     "AND (:status IS NULL OR p.status = :status) " +
                     "AND (:hasRoom IS NULL OR (:hasRoom = true AND p.room IS NOT NULL) OR (:hasRoom = false AND p.room IS NULL)) " +
                     "AND (:keyword IS NULL OR :keyword = '' OR " +
                     "     LOWER(p.title) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
                     "     LOWER(p.description) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
                     "     (p.areaName IS NOT NULL AND LOWER(p.areaName) LIKE LOWER(CONCAT('%', :keyword, '%'))) OR " +
                     "     (p.district IS NOT NULL AND LOWER(p.district) LIKE LOWER(CONCAT('%', :keyword, '%'))) OR " +
                     "     CONCAT('POST', p.id) LIKE CONCAT('%', :keyword, '%'))",
              countQuery = "SELECT COUNT(DISTINCT p) FROM RoommatePost p WHERE (p.author.id = :userId OR EXISTS (SELECT 1 FROM RoommateApplication a WHERE a.post = p AND a.applicant.id = :userId AND a.status = com.doan.core.business.enums.RoommateApplicationStatus.APPROVED)) " +
                     "AND (:status IS NULL OR p.status = :status) " +
                     "AND (:hasRoom IS NULL OR (:hasRoom = true AND p.room IS NOT NULL) OR (:hasRoom = false AND p.room IS NULL)) " +
                     "AND (:keyword IS NULL OR :keyword = '' OR " +
                     "     LOWER(p.title) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
                     "     LOWER(p.description) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
                     "     (p.areaName IS NOT NULL AND LOWER(p.areaName) LIKE LOWER(CONCAT('%', :keyword, '%'))) OR " +
                     "     (p.district IS NOT NULL AND LOWER(p.district) LIKE LOWER(CONCAT('%', :keyword, '%'))) OR " +
                     "     CONCAT('POST', p.id) LIKE CONCAT('%', :keyword, '%'))")
       Page<RoommatePost> filterUserPosts(@Param("userId") Long userId,
                     @Param("status") RoommatePostStatus status,
                     @Param("hasRoom") Boolean hasRoom,
                     @Param("keyword") String keyword,
                     Pageable pageable);

       @Query(value = "SELECT p FROM RoommatePost p WHERE p.status = com.doan.core.business.enums.RoommatePostStatus.OPEN " +
                     "AND (:authorId IS NULL OR p.author.id = :authorId) " +
                     "AND (:keyword IS NULL OR :keyword = '' OR " +
                     "     LOWER(p.title) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
                     "     (p.areaName IS NOT NULL AND LOWER(p.areaName) LIKE LOWER(CONCAT('%', :keyword, '%'))) OR " +
                     "     (p.description IS NOT NULL AND LOWER(p.description) LIKE LOWER(CONCAT('%', :keyword, '%')))) " +
                     "AND (:district IS NULL OR :district = '' OR (p.district IS NOT NULL AND LOWER(p.district) LIKE LOWER(CONCAT('%', :district, '%')))) " +
                     "AND (:hasRoom IS NULL OR (:hasRoom = true AND p.room IS NOT NULL) OR (:hasRoom = false AND p.room IS NULL)) " +
                     "AND (:minPrice IS NULL OR p.sharePrice >= :minPrice) " +
                     "AND (:maxPrice IS NULL OR p.sharePrice <= :maxPrice) " +
                     "AND (:gender IS NULL OR :gender = com.doan.core.business.enums.GenderPreference.ANY OR p.genderPreference = com.doan.core.business.enums.GenderPreference.ANY OR p.genderPreference = :gender) " +
                     "AND (:noSmoking IS NULL OR :noSmoking = false OR p.isNoSmoking = true) " +
                     "ORDER BY p.createdAt DESC",
              countQuery = "SELECT COUNT(p) FROM RoommatePost p WHERE p.status = com.doan.core.business.enums.RoommatePostStatus.OPEN " +
                     "AND (:authorId IS NULL OR p.author.id = :authorId) " +
                     "AND (:keyword IS NULL OR :keyword = '' OR " +
                     "     LOWER(p.title) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
                     "     (p.areaName IS NOT NULL AND LOWER(p.areaName) LIKE LOWER(CONCAT('%', :keyword, '%'))) OR " +
                     "     (p.description IS NOT NULL AND LOWER(p.description) LIKE LOWER(CONCAT('%', :keyword, '%')))) " +
                     "AND (:district IS NULL OR :district = '' OR (p.district IS NOT NULL AND LOWER(p.district) LIKE LOWER(CONCAT('%', :district, '%')))) " +
                     "AND (:hasRoom IS NULL OR (:hasRoom = true AND p.room IS NOT NULL) OR (:hasRoom = false AND p.room IS NULL)) " +
                     "AND (:minPrice IS NULL OR p.sharePrice >= :minPrice) " +
                     "AND (:maxPrice IS NULL OR p.sharePrice <= :maxPrice) " +
                     "AND (:gender IS NULL OR :gender = com.doan.core.business.enums.GenderPreference.ANY OR p.genderPreference = com.doan.core.business.enums.GenderPreference.ANY OR p.genderPreference = :gender) " +
                     "AND (:noSmoking IS NULL OR :noSmoking = false OR p.isNoSmoking = true)")
       Page<RoommatePost> searchPosts(
                     @Param("authorId") Long authorId,
                     @Param("keyword") String keyword,
                     @Param("district") String district,
                     @Param("hasRoom") Boolean hasRoom,
                     @Param("minPrice") BigDecimal minPrice,
                     @Param("maxPrice") BigDecimal maxPrice,
                     @Param("gender") GenderPreference gender,
                     @Param("noSmoking") Boolean noSmoking,
                     Pageable pageable);
}
