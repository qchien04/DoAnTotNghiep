package com.doan.core.business.controller;

import com.doan.core.business.entity.*;
import com.doan.core.business.enums.*;
import com.doan.core.business.repository.*;
import com.doan.core.common.security.UserPrincipal;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
abstract class ContractInvoiceApiTestSupport {

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected ObjectMapper objectMapper;

    @Autowired
    protected EntityManager entityManager;

    @Autowired
    protected UserRepository userRepository;

    @Autowired
    protected BuildingRepository buildingRepository;

    @Autowired
    protected RoomRepository roomRepository;

    @Autowired
    protected UtilityServiceRepository utilityServiceRepository;

    @Autowired
    protected TenantRepository tenantRepository;

    @Autowired
    protected ContractRepository contractRepository;

    @Autowired
    protected ContractTenantRepository contractTenantRepository;

    @Autowired
    protected ContractUtilityServiceRepository contractUtilityServiceRepository;

    @Autowired
    protected TenantLinkInvitationRepository invitationRepository;

    @Autowired
    protected InvoiceRepository invoiceRepository;

    @Autowired
    protected InvoiceItemRepository invoiceItemRepository;

    @Autowired
    protected RoommatePostRepository roommatePostRepository;

    @Autowired
    protected NotificationRepository notificationRepository;

    protected String uniqueSuffix() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 8);
    }

    protected RequestPostProcessor asUser(User user) {
        return SecurityMockMvcRequestPostProcessors.user(UserPrincipal.create(user));
    }

    protected void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    protected User persistUser(Role role, String fullName) {
        String s = uniqueSuffix();
        return userRepository.save(User.builder()
                .username("u_" + s)
                .password("$2a$10$dummyhashfortestingonly1234567890123456789012")
                .fullName(fullName)
                .email("u_" + s + "@test.vn")
                .phone("09" + s.hashCode() + s.substring(0, 2))
                .role(role)
                .status(UserStatus.ACTIVE)
                .enabled(true)
                .build());
    }

    protected User persistUserWithUniquePhone(Role role, String fullName, int seed) {
        String s = uniqueSuffix();
        String digits = String.format("%08d", Math.abs((s + seed).hashCode()) % 100_000_000);
        return userRepository.save(User.builder()
                .username("u_" + s)
                .password("$2a$10$dummyhashfortestingonly1234567890123456789012")
                .fullName(fullName)
                .email("u_" + s + "@test.vn")
                .phone("09" + digits)
                .role(role)
                .status(UserStatus.ACTIVE)
                .enabled(true)
                .build());
    }

    protected Building persistBuilding(User landlord, String name) {
        return buildingRepository.save(Building.builder()
                .landlord(landlord)
                .name(name)
                .addressDetail("15 Ngõ 68 Triều Khúc")
                .provinceId(1)
                .wardId(1)
                .numFloors(5)
                .build());
    }

    protected Room persistRoom(Building building, User landlord, String name, RoomStatus status) {
        return roomRepository.save(Room.builder()
                .building(building)
                .landlord(landlord)
                .name(name)
                .floor(1)
                .area(BigDecimal.valueOf(25.0))
                .listedPrice(3_500_000L)
                .standardDeposit(3_500_000L)
                .maxCapacity(3)
                .currentOccupancy(status == RoomStatus.OCCUPIED ? 1 : 0)
                .status(status)
                .isPublic(true)
                .moderationStatus("APPROVED")
                .addressDetail("15 Ngõ 68 Triều Khúc")
                .provinceId(1)
                .wardId(1)
                .build());
    }

    protected UtilityService persistService(User landlord, String name, String unit, long price, BillingMethod method) {
        return utilityServiceRepository.save(UtilityService.builder()
                .landlord(landlord)
                .name(name)
                .category("UTILITY")
                .unit(unit)
                .unitPrice(price)
                .billingMethod(method)
                .build());
    }

    protected Tenant persistTenant(User landlord, String fullName, User linkedUser, TenantLinkStatus linkStatus) {
        String digits = String.format("%08d", Math.abs(uniqueSuffix().hashCode()) % 100_000_000);
        return tenantRepository.save(Tenant.builder()
                .landlord(landlord)
                .user(linkedUser)
                .fullName(fullName)
                .phone("08" + digits)
                .idCardNumber("0010" + digits)
                .linkStatus(linkStatus)
                .build());
    }

    protected Contract persistActiveContract(
            Room room,
            User landlord,
            Tenant repTenant,
            LocalDate startDate,
            LocalDate endDate,
            long rentPrice,
            long depositAmount,
            int cycleDay) {
        Contract contract = contractRepository.save(Contract.builder()
                .room(room)
                .landlord(landlord)
                .startDate(startDate)
                .endDate(endDate)
                .rentPrice(rentPrice)
                .depositAmount(depositAmount)
                .paymentCycleDay(cycleDay)
                .status(ContractStatus.ACTIVE)
                .version(1)
                .build());
        contract.setRootContractId(contract.getId());
        contract = contractRepository.save(contract);

        contractTenantRepository.save(ContractTenant.builder()
                .contract(contract)
                .tenant(repTenant)
                .isRepresentative(true)
                .isResident(true)
                .build());

        room.setStatus(RoomStatus.OCCUPIED);
        room.setCurrentOccupancy(1);
        roomRepository.save(room);

        return contract;
    }

    protected ContractUtilityService persistContractService(
            Contract contract, UtilityService us, long price, int lastIndex) {
        return contractUtilityServiceRepository.save(ContractUtilityService.builder()
                .contract(contract)
                .service(us)
                .serviceName(us.getName())
                .unit(us.getUnit())
                .appliedUnitPrice(price)
                .billingMethod(us.getBillingMethod())
                .lastIndex(lastIndex)
                .build());
    }
}
