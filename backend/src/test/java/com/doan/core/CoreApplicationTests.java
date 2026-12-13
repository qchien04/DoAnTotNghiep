package com.doan.core;

import com.doan.core.business.enums.TenantLinkStatus;
import com.doan.core.business.repository.RoommatePostRepository;
import com.doan.core.business.repository.TenantRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class CoreApplicationTests {

    @Autowired
    private RoommatePostRepository roommatePostRepository;

    @Autowired
    private TenantRepository tenantRepository;

    @Autowired
    private com.doan.core.business.service.ContractService contractService;

    @Autowired
    private com.doan.core.business.service.TenantService tenantService;

    @Test
    void contextLoads() {
    }

    @Test
    void testSearchRoommatePostsWithNullParams() {
        assertDoesNotThrow(() -> {
            var result = roommatePostRepository.searchPosts(null, null, null, null, null, null, null, null, PageRequest.of(0, 10));
            assertNotNull(result);
        });
    }

    @Test
    void testSearchRoommatePostsWithDistrict() {
        assertDoesNotThrow(() -> {
            var result = roommatePostRepository.searchPosts(null, "phòng", "Cầu Giấy", null, null, null, null, null, PageRequest.of(0, 10));
            assertNotNull(result);
        });
    }

    @Test
    void testGetMyContractsForUserWithMultipleTenancyRecords() {
        assertDoesNotThrow(() -> {
            var principal = com.doan.core.common.security.UserPrincipal.builder()
                    .id(3L)
                    .username("tenant1")
                    .role("ROLE_TENANT")
                    .build();
            var auth = new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                    principal, null, principal.getAuthorities());
            org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(auth);
            try {
                var response = tenantService.getPendingRoomInvitation();
                assertNotNull(response);

                var contracts = contractService.getMyContracts(new com.doan.core.business.dto.contract.TenantContractFilterRequest());
                assertNotNull(contracts);
            } finally {
                org.springframework.security.core.context.SecurityContextHolder.clearContext();
            }
        });
    }

    @Autowired
    private org.springframework.jdbc.core.JdbcTemplate jdbcTemplate;

    @Test
    void testFindActiveLinkedTenantsForUser3() {
        var tenants = tenantRepository.findActiveLinkedTenants(3L, TenantLinkStatus.LINKED);
        assertNotNull(tenants);
        assertFalse(tenants.isEmpty(), "User 3 should have active staying tenant");
    }

    @Test
    void testMigrateExpiringSoonContracts() {
        assertDoesNotThrow(() -> {
            jdbcTemplate.execute("UPDATE contracts SET status = 'ACTIVE' WHERE status = 'EXPIRING_SOON'");
        });
    }
}

