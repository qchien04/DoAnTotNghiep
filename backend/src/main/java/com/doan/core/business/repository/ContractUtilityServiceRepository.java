package com.doan.core.business.repository;

import com.doan.core.business.entity.ContractUtilityService;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ContractUtilityServiceRepository extends JpaRepository<ContractUtilityService, Long> {

    boolean existsByServiceId(Long serviceId);

    List<ContractUtilityService> findByContractId(Long contractId);
}
