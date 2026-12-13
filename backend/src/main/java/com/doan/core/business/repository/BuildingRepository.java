package com.doan.core.business.repository;

import com.doan.core.business.entity.Building;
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
public interface BuildingRepository extends JpaRepository<Building, Long> {

    long countByLandlordId(Long landlordId);

    Optional<Building> findByIdAndLandlordId(Long id, Long landlordId);

    @Query(value = "SELECT b FROM Building b WHERE b.landlord.id = :landlordId AND (" +
           ":keyword IS NULL OR :keyword = '' OR " +
           "LOWER(b.name) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(b.addressDetail) LIKE LOWER(CONCAT('%', :keyword, '%')))",
           countQuery = "SELECT COUNT(b) FROM Building b WHERE b.landlord.id = :landlordId AND (" +
           ":keyword IS NULL OR :keyword = '' OR " +
           "LOWER(b.name) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(b.addressDetail) LIKE LOWER(CONCAT('%', :keyword, '%')))")
    Page<Building> filterBuildings(@Param("landlordId") Long landlordId,
                                   @Param("keyword") String keyword,
                                   Pageable pageable);

    @Query("SELECT b.landlord.id, b.provinceId, b.wardId FROM Building b WHERE b.landlord.id IN :landlordIds")
    List<Object[]> findBuildingAreasByLandlordIds(@Param("landlordIds") Collection<Long> landlordIds);
}
