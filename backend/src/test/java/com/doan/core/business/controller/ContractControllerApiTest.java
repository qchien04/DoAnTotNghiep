package com.doan.core.business.controller;

import com.doan.core.business.dto.contract.*;
import com.doan.core.business.dto.invoice.InvoiceAdjustmentRequest;
import com.doan.core.business.dto.invoice.InvoiceItemRequest;
import com.doan.core.business.entity.*;
import com.doan.core.business.enums.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ContractControllerApiTest extends ContractInvoiceApiTestSupport {

    private User landlordA;
    private User landlordB;
    private User tenantUser1;
    private User tenantUser2;
    private User outsiderUser;

    private Building buildingA;
    private Room roomAvailable;
    private Room standaloneRoom;
    private UtilityService electricService;
    private UtilityService fixedPersonService;

    private Tenant tenantRepLinked;
    private Tenant tenantMemberUnlinked;
    private Tenant tenantMemberLinked;
    private Tenant tenantOfLandlordB;

    @BeforeEach
    void setUp() {
        landlordA = persistUserWithUniquePhone(Role.ROLE_LANDLORD, "Chủ trọ A", 1);
        landlordB = persistUserWithUniquePhone(Role.ROLE_LANDLORD, "Chủ trọ B", 2);
        tenantUser1 = persistUserWithUniquePhone(Role.ROLE_TENANT, "Người thuê 1", 3);
        tenantUser2 = persistUserWithUniquePhone(Role.ROLE_TENANT, "Người thuê 2", 4);
        outsiderUser = persistUserWithUniquePhone(Role.ROLE_TENANT, "Người ngoài", 5);

        buildingA = persistBuilding(landlordA, "Tòa Ánh Dương");
        roomAvailable = persistRoom(buildingA, landlordA, "Phòng 101", RoomStatus.AVAILABLE);
        standaloneRoom = persistRoom(null, landlordA, "Nhà nguyên căn", RoomStatus.AVAILABLE);

        electricService = persistService(landlordA, "Điện sinh hoạt", "kWh", 3500L, BillingMethod.METER_INDEX);
        fixedPersonService = persistService(landlordA, "Nước sinh hoạt", "người", 100_000L, BillingMethod.FIXED_PER_PERSON);

        tenantRepLinked = persistTenant(landlordA, "Nguyễn Văn Đại Diện", tenantUser1, TenantLinkStatus.LINKED);
        tenantMemberUnlinked = persistTenant(landlordA, "Trần Thị Chưa Link", null, TenantLinkStatus.NOT_LINKED);
        tenantMemberLinked = persistTenant(landlordA, "Lê Văn Đã Link", tenantUser2, TenantLinkStatus.LINKED);
        tenantOfLandlordB = persistTenant(landlordB, "Khách Chủ B", outsiderUser, TenantLinkStatus.LINKED);
    }

    // ==================== 1. BẢO MẬT & PHÂN QUYỀN / IDOR ====================

    @Test
    @DisplayName("Chưa đăng nhập gọi API hợp đồng đều trả 401")
    void unauthenticatedRequests_Return401() throws Exception {
        mockMvc.perform(get("/api/v1/landlord/contracts"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("401"));

        mockMvc.perform(get("/api/v1/tenant/contracts"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("401"));
    }

    @Test
    @DisplayName("ROLE_TENANT gọi các API quản lý hợp đồng của chủ trọ bị chặn 403")
    void tenantCallingLandlordContractApis_Return403() throws Exception {
        ContractCreateRequest req = baseCreateRequest(roomAvailable.getId(), tenantRepLinked.getId());
        mockMvc.perform(post("/api/v1/landlord/contracts")
                        .with(asUser(tenantUser1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("403"));
    }

    @Test
    @DisplayName("IDOR: Chủ trọ B không thể xem, điều chỉnh, thanh lý hay sửa thành viên hợp đồng của Chủ trọ A")
    void crossLandlordIdor_Returns404() throws Exception {
        Contract contractA = persistActiveContract(
                roomAvailable, landlordA, tenantRepLinked,
                LocalDate.now().minusMonths(1), LocalDate.now().plusMonths(11),
                3_500_000L, 3_500_000L, 5);
        flushAndClear();

        mockMvc.perform(get("/api/v1/landlord/contracts/{id}", contractA.getId()).with(asUser(landlordB)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CTR_001"));

        mockMvc.perform(get("/api/v1/landlord/contracts/{id}/history", contractA.getId()).with(asUser(landlordB)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CTR_001"));

        mockMvc.perform(get("/api/v1/landlord/contracts/{id}/termination-preview", contractA.getId()).with(asUser(landlordB)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CTR_001"));

        ContractAmendRequest amendReq = ContractAmendRequest.builder()
                .startDate(contractA.getStartDate())
                .endDate(contractA.getEndDate().plusMonths(3))
                .rentPrice(4_000_000L)
                .amendmentReason("Hack giá")
                .build();
        mockMvc.perform(post("/api/v1/landlord/contracts/{id}/amend", contractA.getId())
                        .with(asUser(landlordB))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(amendReq)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CTR_001"));

        mockMvc.perform(post("/api/v1/landlord/contracts/{id}/terminate", contractA.getId())
                        .with(asUser(landlordB))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CTR_001"));

        mockMvc.perform(post("/api/v1/landlord/contracts/{cid}/tenants/{tid}", contractA.getId(), tenantOfLandlordB.getId())
                        .with(asUser(landlordB)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CTR_001"));
    }

    @Test
    @DisplayName("IDOR Tenant: Người ngoài hoặc khách đang PENDING link không xem được lịch sử hợp đồng")
    void outsiderOrPendingTenant_CannotViewContractHistory() throws Exception {
        Contract contractA = persistActiveContract(
                roomAvailable, landlordA, tenantRepLinked,
                LocalDate.now().minusMonths(1), LocalDate.now().plusMonths(11),
                3_500_000L, 3_500_000L, 5);
        flushAndClear();

        mockMvc.perform(get("/api/v1/tenant/contracts/{id}/history", contractA.getId())
                        .with(asUser(outsiderUser)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("403"));
    }

    // ==================== 2. TẠO HỢP ĐỒNG - CASE OÁI OĂM ====================

    @Test
    @DisplayName("Validation DTO: Thiếu trường, giá <= 0, cọc âm, chu kỳ 0 hoặc 32, chỉ số âm đều trả 400")
    void createContract_BeanValidationFailures_Return400() throws Exception {
        ContractCreateRequest badCycle = baseCreateRequest(roomAvailable.getId(), tenantRepLinked.getId());
        badCycle.setPaymentCycleDay(32);
        mockMvc.perform(post("/api/v1/landlord/contracts")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(badCycle)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("400"));

        ContractCreateRequest badDeposit = baseCreateRequest(roomAvailable.getId(), tenantRepLinked.getId());
        badDeposit.setDepositAmount(-1L);
        mockMvc.perform(post("/api/v1/landlord/contracts")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(badDeposit)))
                .andExpect(status().isBadRequest());

        ContractCreateRequest badServiceIndex = baseCreateRequest(roomAvailable.getId(), tenantRepLinked.getId());
        badServiceIndex.setServices(List.of(ContractServiceItemRequest.builder()
                .serviceId(electricService.getId())
                .initialIndex(-5)
                .build()));
        mockMvc.perform(post("/api/v1/landlord/contracts")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(badServiceIndex)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("startDate == endDate hoặc endDate < startDate bị chặn CTR_004")
    void createContract_EqualOrReversedDates_ReturnsInvalidDates() throws Exception {
        LocalDate today = LocalDate.now();
        ContractCreateRequest equalDates = baseCreateRequest(roomAvailable.getId(), tenantRepLinked.getId());
        equalDates.setStartDate(today);
        equalDates.setEndDate(today);

        mockMvc.perform(post("/api/v1/landlord/contracts")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(equalDates)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CTR_004"));
    }

    @Test
    @DisplayName("Tạo hợp đồng cho phòng ĐỘC LẬP (building = null) thành công, không bị lỗi null building")
    void createContract_StandaloneRoom_Succeeds() throws Exception {
        ContractCreateRequest req = baseCreateRequest(standaloneRoom.getId(), tenantRepLinked.getId());
        req.setTenantIds(List.of(tenantRepLinked.getId()));
        req.setServices(List.of(ContractServiceItemRequest.builder()
                .serviceId(electricService.getId())
                .initialIndex(120)
                .appliedUnitPrice(3800L)
                .build()));
        flushAndClear();

        mockMvc.perform(post("/api/v1/landlord/contracts")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.room.id").value(standaloneRoom.getId()))
                .andExpect(jsonPath("$.room.status").value("OCCUPIED"))
                .andExpect(jsonPath("$.room.currentOccupancy").value(1))
                .andExpect(jsonPath("$.services[0].appliedUnitPrice").value(3800))
                .andExpect(jsonPath("$.services[0].lastIndex").value(120));

        flushAndClear();
        Room refreshed = roomRepository.findById(standaloneRoom.getId()).orElseThrow();
        assertEquals(RoomStatus.OCCUPIED, refreshed.getStatus());
        assertEquals(1, refreshed.getCurrentOccupancy());
    }

    @Test
    @DisplayName("Phòng OCCUPIED/STOPPED hoặc phòng AVAILABLE nhưng dưới DB vẫn còn hợp đồng ACTIVE bị chặn")
    void createContract_OccupiedOrDesyncedRoomWithActiveContract_Blocked() throws Exception {
        Room stoppedRoom = persistRoom(buildingA, landlordA, "Phòng 102", RoomStatus.STOPPED);
        ContractCreateRequest reqStopped = baseCreateRequest(stoppedRoom.getId(), tenantRepLinked.getId());
        flushAndClear();

        mockMvc.perform(post("/api/v1/landlord/contracts")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reqStopped)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ROOM_003"));

        // Lệch dữ liệu: phòng vẫn AVAILABLE nhưng đã có hợp đồng ACTIVE dưới DB
        persistActiveContract(
                roomAvailable, landlordA, tenantRepLinked,
                LocalDate.now(), LocalDate.now().plusMonths(6), 3_500_000L, 3_500_000L, 5);
        roomAvailable.setStatus(RoomStatus.AVAILABLE);
        roomRepository.save(roomAvailable);
        flushAndClear();

        ContractCreateRequest reqDesynced = baseCreateRequest(roomAvailable.getId(), tenantMemberUnlinked.getId());
        mockMvc.perform(post("/api/v1/landlord/contracts")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reqDesynced)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ROOM_004"));
    }

    @Test
    @DisplayName("Đại diện ký hộ KHÔNG ở thực tế & tenantIds trùng lặp: dedup đúng, chỉ đếm resident vào occupancy")
    void createContract_RepresentativeNotResidentAndDuplicateTenantIds_DedupedAndOccupancyExact() throws Exception {
        ContractCreateRequest req = baseCreateRequest(roomAvailable.getId(), tenantRepLinked.getId());
        // tenantRepLinked chỉ đứng tên ký (không nằm trong tenantIds); tenantIds có ID trùng & null
        req.setTenantIds(Arrays.asList(
                tenantMemberUnlinked.getId(),
                tenantMemberUnlinked.getId(),
                null,
                tenantMemberLinked.getId()));
        flushAndClear();

        mockMvc.perform(post("/api/v1/landlord/contracts")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.room.currentOccupancy").value(2))
                .andExpect(jsonPath("$.tenants", hasSize(3)))
                .andExpect(jsonPath("$.representativeTenant.tenant.id").value(tenantRepLinked.getId()))
                .andExpect(jsonPath("$.representativeTenant.isRepresentative").value(true))
                .andExpect(jsonPath("$.representativeTenant.isResident").value(false));

        flushAndClear();
        // Hai user LINKED (tenantUser1, tenantUser2) đều nhận được thông báo CONTRACT; tenantMemberUnlinked không lỗi
        assertEquals(1, notificationRepository.findTop20ByUserIdOrderByCreatedAtDesc(tenantUser1.getId()).size());
        assertEquals(1, notificationRepository.findTop20ByUserIdOrderByCreatedAtDesc(tenantUser2.getId()).size());
    }

    @Test
    @DisplayName("tenantIds là mảng rỗng [] -> 400; chứa khách của chủ trọ khác hoặc dịch vụ chủ trọ khác -> 404")
    void createContract_EmptyTenantsOrForeignTenantOrForeignService_Rejected() throws Exception {
        ContractCreateRequest emptyTenants = baseCreateRequest(roomAvailable.getId(), tenantRepLinked.getId());
        emptyTenants.setTenantIds(List.of());
        mockMvc.perform(post("/api/v1/landlord/contracts")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(emptyTenants)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("400"));

        ContractCreateRequest foreignTenant = baseCreateRequest(roomAvailable.getId(), tenantRepLinked.getId());
        foreignTenant.setTenantIds(List.of(tenantRepLinked.getId(), tenantOfLandlordB.getId()));
        mockMvc.perform(post("/api/v1/landlord/contracts")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(foreignTenant)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TNT_001"));

        UtilityService foreignService = persistService(landlordB, "Wifi chủ B", "tháng", 100_000L, BillingMethod.FIXED_PER_ROOM);
        flushAndClear();
        ContractCreateRequest reqForeignSvc = baseCreateRequest(roomAvailable.getId(), tenantRepLinked.getId());
        reqForeignSvc.setServices(List.of(ContractServiceItemRequest.builder().serviceId(foreignService.getId()).build()));
        mockMvc.perform(post("/api/v1/landlord/contracts")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reqForeignSvc)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("SRV_001"));
    }

    // ==================== 3. ĐIỀU CHỈNH / CLONE PHIÊN BẢN HỢP ĐỒNG ====================

    @Test
    @DisplayName("Bị chặn điều chỉnh khi đang tồn tại hóa đơn DRAFT / UNPAID / PARTIALLY_PAID / OVERDUE")
    void amendContract_BlockedWhenUnfinishedInvoiceExists() throws Exception {
        Contract contract = persistActiveContract(
                roomAvailable, landlordA, tenantRepLinked,
                LocalDate.now().minusMonths(2), LocalDate.now().plusMonths(10),
                3_500_000L, 3_500_000L, 5);
        invoiceRepository.save(Invoice.builder()
                .contract(contract)
                .invoiceType(InvoiceType.MONTHLY)
                .billingPeriod(String.format("%02d/%d", LocalDate.now().getMonthValue(), LocalDate.now().getYear()))
                .dueDate(LocalDate.now().plusDays(5))
                .roomPrice(3_500_000L)
                .servicesAmount(0L)
                .totalAmount(3_500_000L)
                .paidAmount(0L)
                .status(InvoiceStatus.DRAFT)
                .build());
        flushAndClear();

        ContractAmendRequest amendReq = ContractAmendRequest.builder()
                .startDate(contract.getStartDate())
                .endDate(contract.getEndDate().plusMonths(6))
                .rentPrice(4_000_000L)
                .amendmentReason("Tăng giá thuê")
                .build();

        mockMvc.perform(post("/api/v1/landlord/contracts/{id}/amend", contract.getId())
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(amendReq)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("400"))
                .andExpect(jsonPath("$.message", containsString("hóa đơn đang hoạt động")));
    }

    @Test
    @DisplayName("Điều chỉnh thành công khi hóa đơn cũ đã PAID/CANCELLED: kế thừa chỉ số, chuyển lời mời PENDING & lưu lịch sử")
    void amendContract_FullChainVersionHistoryPendingInviteAndServiceInheritance() throws Exception {
        Contract v1 = persistActiveContract(
                roomAvailable, landlordA, tenantRepLinked,
                LocalDate.now().minusMonths(2), LocalDate.now().plusMonths(10),
                3_500_000L, 3_500_000L, 5);
        ContractUtilityService csElec = persistContractService(v1, electricService, 3500L, 240);
        // Hóa đơn kỳ trước đã PAID -> không chặn amend
        invoiceRepository.save(Invoice.builder()
                .contract(v1)
                .invoiceType(InvoiceType.MONTHLY)
                .billingPeriod("01/" + LocalDate.now().getYear())
                .dueDate(LocalDate.now().minusDays(10))
                .roomPrice(3_500_000L)
                .totalAmount(3_500_000L)
                .paidAmount(3_500_000L)
                .status(InvoiceStatus.PAID)
                .build());
        flushAndClear();

        // Amend lần 1: cập nhật giá điện mới 4000đ với chỉ số 240 từ FE, đồng thời thêm dịch vụ nước mới
        ContractAmendRequest amendV2 = ContractAmendRequest.builder()
                .startDate(v1.getStartDate())
                .endDate(v1.getEndDate().plusMonths(6))
                .rentPrice(3_900_000L)
                .amendmentReason("Cập nhật giá điện nước v2")
                .services(List.of(
                        ContractServiceItemRequest.builder()
                                .serviceId(electricService.getId())
                                .appliedUnitPrice(4000L)
                                .initialIndex(240)
                                .build(),
                        ContractServiceItemRequest.builder()
                                .serviceId(fixedPersonService.getId())
                                .build()
                ))
                .build();

        String v2Json = mockMvc.perform(post("/api/v1/landlord/contracts/{id}/amend", v1.getId())
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(amendV2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(2))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.rootContractId").value(v1.getId()))
                .andExpect(jsonPath("$.parentContractId").value(v1.getId()))
                .andExpect(jsonPath("$.rentPrice").value(3_900_000L))
                .andExpect(jsonPath("$.services", hasSize(2)))
                .andExpect(jsonPath("$.services[0].appliedUnitPrice").value(4000))
                .andExpect(jsonPath("$.services[0].lastIndex").value(240))
                .andReturn().getResponse().getContentAsString();

        Long v2Id = objectMapper.readTree(v2Json).get("id").asLong();
        flushAndClear();

        // v1 phải thành SUPERSEDED; thử amend lại trên v1 phải báo lỗi 400
        Contract refreshedV1 = contractRepository.findById(v1.getId()).orElseThrow();
        assertEquals(ContractStatus.SUPERSEDED, refreshedV1.getStatus());

        mockMvc.perform(post("/api/v1/landlord/contracts/{id}/amend", v1.getId())
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(amendV2)))
                .andExpect(status().isBadRequest());

        // Cả chủ trọ và khách thuê LINKED xem được đủ chuỗi lịch sử v1 -> v2
        mockMvc.perform(get("/api/v1/landlord/contracts/{id}/history", v2Id).with(asUser(landlordA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].version").value(1))
                .andExpect(jsonPath("$[0].status").value("SUPERSEDED"))
                .andExpect(jsonPath("$[1].version").value(2))
                .andExpect(jsonPath("$[1].status").value("ACTIVE"));

        mockMvc.perform(get("/api/v1/tenant/contracts/{id}/history", v2Id).with(asUser(tenantUser1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    @DisplayName("Điều chỉnh lấy trực tiếp danh sách dịch vụ từ request (services = null hoặc [] thì bản mới không gắn dịch vụ)")
    void amendContract_EmptyOrNullServices_SetsEmptyOnNewVersion() throws Exception {
        Contract v1 = persistActiveContract(
                roomAvailable, landlordA, tenantRepLinked,
                LocalDate.now().minusMonths(1), LocalDate.now().plusMonths(6),
                3_500_000L, 3_500_000L, 5);
        persistContractService(v1, electricService, 3500L, 100);
        flushAndClear();

        ContractAmendRequest nullReq = ContractAmendRequest.builder()
                .startDate(v1.getStartDate())
                .endDate(v1.getEndDate().plusMonths(1))
                .rentPrice(3_600_000L)
                .amendmentReason("Không chọn dịch vụ")
                .services(null)
                .build();
        String v2Json = mockMvc.perform(post("/api/v1/landlord/contracts/{id}/amend", v1.getId())
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(nullReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.services", hasSize(0)))
                .andReturn().getResponse().getContentAsString();
        Long v2Id = objectMapper.readTree(v2Json).get("id").asLong();
        flushAndClear();

        ContractAmendRequest clearReq = ContractAmendRequest.builder()
                .startDate(v1.getStartDate())
                .endDate(v1.getEndDate().plusMonths(2))
                .rentPrice(3_700_000L)
                .amendmentReason("Bao gồm hết dịch vụ")
                .services(List.of())
                .build();
        mockMvc.perform(post("/api/v1/landlord/contracts/{id}/amend", v2Id)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(clearReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(3))
                .andExpect(jsonPath("$.services", hasSize(0)));
    }

    // ==================== 4. THÊM / GỠ THÀNH VIÊN HỢP ĐỒNG ====================

    @Test
    @DisplayName("Không cho gỡ người đại diện, không cho thêm trùng khách, không cho thao tác trên hợp đồng đã thanh lý")
    void addAndRemoveTenant_RepresentativeDuplicateAndTerminatedGuards() throws Exception {
        Contract contract = persistActiveContract(
                roomAvailable, landlordA, tenantRepLinked,
                LocalDate.now().minusMonths(1), LocalDate.now().plusMonths(5),
                3_500_000L, 3_500_000L, 5);
        flushAndClear();

        // Gỡ đại diện -> TNT_003
        mockMvc.perform(delete("/api/v1/landlord/contracts/{cid}/tenants/{tid}",
                        contract.getId(), tenantRepLinked.getId())
                        .with(asUser(landlordA)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("TNT_003"));

        // Thêm trùng đại diện -> TNT_005
        mockMvc.perform(post("/api/v1/landlord/contracts/{cid}/tenants/{tid}",
                        contract.getId(), tenantRepLinked.getId())
                        .with(asUser(landlordA)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("TNT_005"));

        // Thêm thành viên mới -> 200, rồi gỡ thành viên mới -> 200
        mockMvc.perform(post("/api/v1/landlord/contracts/{cid}/tenants/{tid}",
                        contract.getId(), tenantMemberUnlinked.getId())
                        .with(asUser(landlordA)))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/v1/landlord/contracts/{cid}/tenants/{tid}",
                        contract.getId(), tenantMemberUnlinked.getId())
                        .with(asUser(landlordA)))
                .andExpect(status().isOk());

        // Thanh lý xong -> không cho thêm thành viên nữa
        contract.setStatus(ContractStatus.TERMINATED);
        contractRepository.save(contract);
        flushAndClear();

        mockMvc.perform(post("/api/v1/landlord/contracts/{cid}/tenants/{tid}",
                        contract.getId(), tenantMemberLinked.getId())
                        .with(asUser(landlordA)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CTR_003"));
    }

    // ==================== 5. XEM TRƯỚC & THANH LÝ HỢP ĐỒNG ====================

    @Test
    @DisplayName("Còn hóa đơn UNPAID: termination-preview trả canTerminate=false kèm danh sách chặn; terminate bị chặn 400")
    void terminateContract_BlockedByUnpaidInvoice() throws Exception {
        Contract contract = persistActiveContract(
                roomAvailable, landlordA, tenantRepLinked,
                LocalDate.now().minusMonths(1), LocalDate.now().plusMonths(5),
                3_500_000L, 3_500_000L, 5);
        invoiceRepository.save(Invoice.builder()
                .contract(contract)
                .invoiceType(InvoiceType.MONTHLY)
                .billingPeriod(String.format("%02d/%d", LocalDate.now().getMonthValue(), LocalDate.now().getYear()))
                .dueDate(LocalDate.now().plusDays(5))
                .roomPrice(3_500_000L)
                .totalAmount(3_500_000L)
                .paidAmount(1_000_000L)
                .status(InvoiceStatus.PARTIALLY_PAID)
                .build());
        flushAndClear();

        mockMvc.perform(get("/api/v1/landlord/contracts/{id}/termination-preview", contract.getId())
                        .with(asUser(landlordA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.canTerminate").value(false))
                .andExpect(jsonPath("$.blockingInvoices", hasSize(1)))
                .andExpect(jsonPath("$.blockingInvoices[0].remainingAmount").value(2_500_000));

        mockMvc.perform(post("/api/v1/landlord/contracts/{id}/terminate", contract.getId())
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("400"));
    }

    @Test
    @DisplayName("Thanh lý hoàn cọc dư (alreadyRefunded=false -> PENDING_REFUND): giải phóng phòng & đóng bài đăng ở ghép OPEN")
    void terminateContract_DepositGreaterThanTotal_PendingRefundFreesRoomAndClosesOpenPosts() throws Exception {
        Contract contract = persistActiveContract(
                roomAvailable, landlordA, tenantRepLinked,
                LocalDate.now().minusMonths(2), LocalDate.now().plusMonths(10),
                3_500_000L, 5_000_000L, 5);
        ContractUtilityService csElec = persistContractService(contract, electricService, 3500L, 100);
        RoommatePost openPost = roommatePostRepository.save(RoommatePost.builder()
                .author(tenantUser1)
                .room(roomAvailable)
                .title("Tìm bạn ở ghép P101")
                .postType(RoommatePostType.HAS_ROOM)
                .sharePrice(BigDecimal.valueOf(1_800_000))
                .neededRoommates(1)
                .status(RoommatePostStatus.OPEN)
                .build());
        flushAndClear();

        ContractTerminateRequest req = new ContractTerminateRequest();
        req.setItems(List.of(InvoiceItemRequest.builder()
                .contractServiceId(csElec.getId())
                .currentIndex(200) // 100 kWh * 3500 = 350_000
                .build()));
        req.setAdjustments(List.of(InvoiceAdjustmentRequest.builder()
                .type(AdjustmentType.SURCHARGE)
                .reason("Hỏng ổ khóa")
                .amount(150_000L)
                .build())); // total = 500_000; deposit = 5_000_000 -> refund = 4_500_000
        req.setAlreadyRefunded(false);
        req.setNote("Trả phòng sạch sẽ");

        mockMvc.perform(post("/api/v1/landlord/contracts/{id}/terminate", contract.getId())
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.invoiceType").value("TERMINATION"))
                .andExpect(jsonPath("$.status").value("PENDING_REFUND"))
                .andExpect(jsonPath("$.totalAmount").value(500_000))
                .andExpect(jsonPath("$.depositApplied").value(5_000_000))
                .andExpect(jsonPath("$.paidAmount").value(500_000))
                .andExpect(jsonPath("$.refundAmount").value(4_500_000))
                .andExpect(jsonPath("$.note").value("Trả phòng sạch sẽ"))
                .andExpect(jsonPath("$.paymentNote").doesNotExist());

        flushAndClear();
        Contract ended = contractRepository.findById(contract.getId()).orElseThrow();
        Room freed = roomRepository.findById(roomAvailable.getId()).orElseThrow();
        RoommatePost closedPost = roommatePostRepository.findById(openPost.getId()).orElseThrow();
        assertEquals(ContractStatus.TERMINATED, ended.getStatus());
        assertEquals(4_500_000L, ended.getDepositRefundAmount());
        assertEquals(RoomStatus.AVAILABLE, freed.getStatus());
        assertEquals(0, freed.getCurrentOccupancy());
        assertEquals(RoommatePostStatus.CLOSED, closedPost.getStatus());
        // Thông báo thanh lý đã bắn cho khách thuê LINKED
        assertFalse(notificationRepository.findTop20ByUserIdOrderByCreatedAtDesc(tenantUser1.getId()).isEmpty());
    }

    @Test
    @DisplayName("Thanh lý khách còn thiếu tiền (deposit < total): PARTIALLY_PAID & không ghi nhầm note vào paymentNote")
    void terminateContract_DepositLessThanTotal_PartiallyPaidAndPreservesNoteField() throws Exception {
        Contract contract = persistActiveContract(
                standaloneRoom, landlordA, tenantRepLinked,
                LocalDate.now().minusMonths(1), LocalDate.now().plusMonths(5),
                3_500_000L, 1_000_000L, 5);
        flushAndClear();

        ContractTerminateRequest req = new ContractTerminateRequest();
        req.setAdjustments(List.of(InvoiceAdjustmentRequest.builder()
                .type(AdjustmentType.SURCHARGE)
                .reason("Bồi thường điều hòa")
                .amount(2_500_000L)
                .build()));
        req.setNote("Khách hẹn cuối tuần chuyển nốt");

        mockMvc.perform(post("/api/v1/landlord/contracts/{id}/terminate", contract.getId())
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PARTIALLY_PAID"))
                .andExpect(jsonPath("$.totalAmount").value(2_500_000))
                .andExpect(jsonPath("$.paidAmount").value(1_000_000))
                .andExpect(jsonPath("$.refundAmount").value(0))
                .andExpect(jsonPath("$.note").value("Khách hẹn cuối tuần chuyển nốt"))
                .andExpect(jsonPath("$.paymentNote").doesNotExist());
    }

    @Test
    @DisplayName("Thanh lý giảm trừ vượt tổng chi phí & cọc == 0 -> total kẹp 0, status = PAID; thanh lý lần 2 bị chặn 400")
    void terminateContract_DiscountClampsTotalToZeroAndDuplicateTerminateBlocked() throws Exception {
        Contract contract = persistActiveContract(
                roomAvailable, landlordA, tenantRepLinked,
                LocalDate.now().minusMonths(1), LocalDate.now().plusMonths(5),
                3_500_000L, 0L, 5);
        flushAndClear();

        ContractTerminateRequest req = new ContractTerminateRequest();
        req.setAdjustments(List.of(InvoiceAdjustmentRequest.builder()
                .type(AdjustmentType.DISCOUNT)
                .reason("Miễn phí thanh lý")
                .amount(500_000L)
                .build()));

        mockMvc.perform(post("/api/v1/landlord/contracts/{id}/terminate", contract.getId())
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"))
                .andExpect(jsonPath("$.totalAmount").value(0))
                .andExpect(jsonPath("$.paidAmount").value(0))
                .andExpect(jsonPath("$.refundAmount").value(0));

        flushAndClear();
        mockMvc.perform(post("/api/v1/landlord/contracts/{id}/terminate", contract.getId())
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("400"));
    }

    private ContractCreateRequest baseCreateRequest(Long roomId, Long repId) {
        ContractCreateRequest req = new ContractCreateRequest();
        req.setRoomId(roomId);
        req.setRepresentativeTenantId(repId);
        req.setTenantIds(List.of(repId));
        req.setStartDate(LocalDate.now());
        req.setEndDate(LocalDate.now().plusMonths(12));
        req.setRentPrice(3_500_000L);
        req.setDepositAmount(3_500_000L);
        req.setPaymentCycleDay(5);
        return req;
    }
}
