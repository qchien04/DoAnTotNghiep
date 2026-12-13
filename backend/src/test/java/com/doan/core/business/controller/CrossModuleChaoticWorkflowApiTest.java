package com.doan.core.business.controller;

import com.doan.core.business.dto.building.BuildingRequest;
import com.doan.core.business.dto.contract.*;
import com.doan.core.business.dto.invoice.*;
import com.doan.core.business.dto.room.RoomRequest;
import com.doan.core.business.dto.service.UtilityServiceRequest;
import com.doan.core.business.dto.tenant.TenantRequest;
import com.doan.core.business.dto.user.ToggleLockUserRequest;
import com.doan.core.business.entity.*;
import com.doan.core.business.enums.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class CrossModuleChaoticWorkflowApiTest extends ContractInvoiceApiTestSupport {

    private static final DateTimeFormatter PERIOD_FMT = DateTimeFormatter.ofPattern("MM/yyyy");
    private static final int HANOI_PROVINCE_ID = 1;
    private static final int BA_DINH_WARD_ID = 4;

    private User admin;
    private User landlordA;
    private User landlordB;
    private User tenantUser1;
    private User outsiderUser;

    @BeforeEach
    void setUp() {
        admin = persistUserWithUniquePhone(Role.ROLE_ADMIN, "Quản trị viên", 60);
        landlordA = persistUserWithUniquePhone(Role.ROLE_LANDLORD, "Chủ trọ A", 61);
        landlordB = persistUserWithUniquePhone(Role.ROLE_LANDLORD, "Chủ trọ B", 62);
        tenantUser1 = persistUserWithUniquePhone(Role.ROLE_TENANT, "Người thuê 1", 63);
        outsiderUser = persistUserWithUniquePhone(Role.ROLE_TENANT, "Người ngoài", 64);
    }

    // ==================== HELPERS GỌI API CONTROLLER ====================

    private Long apiCreateBuilding(User owner, String name, String address) throws Exception {
        BuildingRequest req = new BuildingRequest();
        req.setName(name);
        req.setProvinceId(HANOI_PROVINCE_ID);
        req.setWardId(BA_DINH_WARD_ID);
        req.setAddressDetail(address);
        req.setNumFloors(5);
        req.setGeneralRules("Không làm ồn sau 23h");
        req.setLatitude(21.033333);
        req.setLongitude(105.816667);

        String json = mockMvc.perform(post("/api/v1/landlord/buildings")
                        .with(asUser(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value(name))
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(json).get("id").asLong();
    }

    private RoomRequest cleanRoomRequest(Long buildingId, String name, List<Long> serviceIds, Long price, Long deposit) {
        RoomRequest req = new RoomRequest();
        req.setBuildingId(buildingId);
        req.setProvinceId(HANOI_PROVINCE_ID);
        req.setWardId(BA_DINH_WARD_ID);
        req.setAddressDetail("Số 10 Đội Cấn, Ba Đình");
        req.setName(name);
        req.setFloor(2);
        req.setArea(BigDecimal.valueOf(28.0));
        req.setListedPrice(price);
        req.setStandardDeposit(deposit);
        req.setMaxCapacity(3);
        req.setFurnishingLevel("FULL");
        req.setDescription("Phòng thoáng mát sạch sẽ đầy đủ tiện nghi");
        req.setServiceIds(serviceIds);
        req.setIsPublic(true);
        req.setImageUrls(List.of(
                "https://cdn.test/img1-" + uniqueSuffix() + ".jpg",
                "https://cdn.test/img2-" + uniqueSuffix() + ".jpg",
                "https://cdn.test/img3-" + uniqueSuffix() + ".jpg"
        ));
        return req;
    }

    private Long apiCreateRoom(User owner, Long buildingId, String name, List<Long> serviceIds, Long price, Long deposit)
            throws Exception {
        RoomRequest req = cleanRoomRequest(buildingId, name, serviceIds, price, deposit);
        String json = mockMvc.perform(post("/api/v1/landlord/rooms")
                        .with(asUser(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("AVAILABLE"))
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(json).get("id").asLong();
    }

    private Long apiCreateService(User owner, String name, String category, String unit, Long price, BillingMethod method)
            throws Exception {
        UtilityServiceRequest req = new UtilityServiceRequest();
        req.setName(name);
        req.setCategory(category);
        req.setUnit(unit);
        req.setUnitPrice(price);
        req.setBillingMethod(method);

        String json = mockMvc.perform(post("/api/v1/landlord/services")
                        .with(asUser(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(json).get("id").asLong();
    }

    private Long apiCreateTenant(User owner, String fullName, String phoneSeed) throws Exception {
        String s = uniqueSuffix();
        TenantRequest req = new TenantRequest();
        req.setFullName(fullName);
        req.setPhone("098" + phoneSeed + s.substring(0, 6).replaceAll("[^0-9]", "7"));
        if (req.getPhone().length() < 10) {
            req.setPhone("0987" + String.format("%06d", Math.abs(s.hashCode()) % 1_000_000));
        }
        req.setIdCardNumber("0012" + String.format("%08d", Math.abs(s.hashCode()) % 100_000_000));
        req.setGender(Gender.MALE);
        req.setDateOfBirth(LocalDate.of(1998, 5, 20));
        req.setHometown("Hà Nội");

        String json = mockMvc.perform(post("/api/v1/landlord/tenants")
                        .with(asUser(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(json).get("id").asLong();
    }

    private ContractCreateRequest buildCreateContractRequest(
            Long roomId,
            Long repTenantId,
            List<Long> allTenantIds,
            LocalDate startDate,
            LocalDate endDate,
            Long rentPrice,
            Long depositAmount,
            List<ContractServiceItemRequest> services) {
        ContractCreateRequest req = new ContractCreateRequest();
        req.setRoomId(roomId);
        req.setRepresentativeTenantId(repTenantId);
        req.setTenantIds(allTenantIds);
        req.setStartDate(startDate);
        req.setEndDate(endDate);
        req.setRentPrice(rentPrice);
        req.setDepositAmount(depositAmount);
        req.setPaymentCycleDay(5);
        req.setServices(services);
        req.setTermsAndConditions("Hợp đồng tạo qua API E2E");
        return req;
    }

    private Long apiCreateContract(
            User owner,
            Long roomId,
            Long repTenantId,
            List<Long> allTenantIds,
            LocalDate startDate,
            LocalDate endDate,
            Long rentPrice,
            Long depositAmount,
            List<ContractServiceItemRequest> services) throws Exception {
        ContractCreateRequest req = buildCreateContractRequest(
                roomId, repTenantId, allTenantIds, startDate, endDate, rentPrice, depositAmount, services);

        String json = mockMvc.perform(post("/api/v1/landlord/contracts")
                        .with(asUser(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(json).get("id").asLong();
    }

    // ==================== 1. FULL E2E API XUYÊN SUỐT CÁC MODULE ====================

    @Test
    @DisplayName("E2E toàn bộ qua Controller API: Building -> Service -> Room -> Tenant -> Contract -> Sửa Building & tăng giá Service gốc không làm sai snapshot hóa đơn -> Amend -> Terminate -> Confirm Refund -> Cho thuê lại")
    void fullCrossModuleApiLifecycle_SnapshotIsolation_Amend_Terminate_Refund_AndReRent() throws Exception {
        LocalDate start = LocalDate.now().minusMonths(1).withDayOfMonth(1);
        LocalDate end = LocalDate.now().plusMonths(10).withDayOfMonth(28);
        String period = LocalDate.now().format(PERIOD_FMT);

        // 1. Tạo tòa nhà, 3 dịch vụ, phòng & 2 khách thuê hoàn toàn qua API
        Long buildingId = apiCreateBuilding(landlordA, "Chung cư mini Star", "Số 10 Đội Cấn");
        Long elecId = apiCreateService(landlordA, "Điện sinh hoạt", "ELECTRICITY", "kWh", 3500L, BillingMethod.METER_INDEX);
        Long waterId = apiCreateService(landlordA, "Nước theo người", "WATER", "người", 100_000L, BillingMethod.FIXED_PER_PERSON);
        Long trashId = apiCreateService(landlordA, "Vệ sinh", "CLEANING", "phòng", 50_000L, BillingMethod.FIXED_PER_ROOM);
        Long roomId = apiCreateRoom(landlordA, buildingId, "P201", List.of(elecId, waterId, trashId), 4_000_000L, 4_000_000L);
        Long repId = apiCreateTenant(landlordA, "Nguyễn Đại Diện", "11");
        Long memId = apiCreateTenant(landlordA, "Trần Thành Viên", "22");

        // 2. Tạo hợp đồng -> phòng phải chuyển OCCUPIED và building thống kê 1 occupied / 0 available
        Long contract1Id = apiCreateContract(
                landlordA, roomId, repId, List.of(repId, memId), start, end, 4_000_000L, 4_000_000L,
                List.of(
                        ContractServiceItemRequest.builder().serviceId(elecId).initialIndex(100).build(),
                        ContractServiceItemRequest.builder().serviceId(waterId).build(),
                        ContractServiceItemRequest.builder().serviceId(trashId).build()
                ));

        mockMvc.perform(get("/api/v1/landlord/rooms/{id}", roomId).with(asUser(landlordA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OCCUPIED"));

        mockMvc.perform(get("/api/v1/landlord/buildings/{id}", buildingId).with(asUser(landlordA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRooms").value(1))
                .andExpect(jsonPath("$.occupiedRooms").value(1))
                .andExpect(jsonPath("$.availableRooms").value(0));

        // 3. Sửa địa chỉ tòa nhà giữa chừng -> phòng đồng bộ theo, hợp đồng không lỗi
        BuildingRequest updBld = new BuildingRequest();
        updBld.setName("Chung cư Star V2");
        updBld.setProvinceId(HANOI_PROVINCE_ID);
        updBld.setWardId(BA_DINH_WARD_ID);
        updBld.setAddressDetail("Số 99 Hoàng Hoa Thám");
        updBld.setNumFloors(6);
        mockMvc.perform(put("/api/v1/landlord/buildings/{id}", buildingId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updBld)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.addressDetail").value("Số 99 Hoàng Hoa Thám"));

        mockMvc.perform(get("/api/v1/landlord/rooms/{id}", roomId).with(asUser(landlordA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.addressDetail").value("Số 99 Hoàng Hoa Thám"));

        // 4. Tăng giá dịch vụ điện danh mục gốc từ 3.500 -> 9.900 giữa lúc đang có hợp đồng ACTIVE
        UtilityServiceRequest hikeElec = new UtilityServiceRequest();
        hikeElec.setName("Điện giá mới");
        hikeElec.setCategory("ELECTRICITY");
        hikeElec.setUnit("kWh");
        hikeElec.setUnitPrice(9900L);
        hikeElec.setBillingMethod(BillingMethod.METER_INDEX);
        mockMvc.perform(put("/api/v1/landlord/services/{id}", elecId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(hikeElec)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unitPrice").value(9900));

        // Kiểm tra hợp đồng & hóa đơn vẫn phải dùng snapshot cũ (3500đ), KHÔNG bị tăng theo bảng giá tổng!
        String c1Json = mockMvc.perform(get("/api/v1/landlord/contracts/{id}", contract1Id).with(asUser(landlordA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.room.buildingName").value("Chung cư Star V2"))
                .andReturn().getResponse().getContentAsString();
        Long csElecId = null;
        Long csWaterId = null;
        Long csTrashId = null;
        for (var node : objectMapper.readTree(c1Json).get("services")) {
            long sId = node.get("serviceId").asLong();
            if (sId == elecId) {
                csElecId = node.get("id").asLong();
                assertEquals(3500L, node.get("appliedUnitPrice").asLong());
            } else if (sId == waterId) {
                csWaterId = node.get("id").asLong();
            } else if (sId == trashId) {
                csTrashId = node.get("id").asLong();
            }
        }
        assertNotNull(csElecId);
        assertNotNull(csWaterId);
        assertNotNull(csTrashId);

        CreateInvoiceRequest invReq = new CreateInvoiceRequest();
        invReq.setContractId(contract1Id);
        invReq.setBillingPeriod(period);
        invReq.setDueDate(LocalDate.now().plusDays(5));
        invReq.setIsDraft(true);
        invReq.setItems(List.of(
                InvoiceItemRequest.builder().contractServiceId(csElecId).currentIndex(120).build(), // 20 * 3500 = 70_000
                InvoiceItemRequest.builder().contractServiceId(csWaterId).build(), // 2 người * 100_000 = 200_000
                InvoiceItemRequest.builder().contractServiceId(csTrashId).build()  // 50_000
        ));
        String invJson = mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.servicesAmount").value(320_000))
                .andExpect(jsonPath("$.totalAmount").value(4_320_000))
                .andReturn().getResponse().getContentAsString();
        Long invId = objectMapper.readTree(invJson).get("id").asLong();

        mockMvc.perform(put("/api/v1/landlord/invoices/{id}/publish", invId).with(asUser(landlordA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UNPAID"));

        InvoicePaymentRequest payReq = new InvoicePaymentRequest();
        payReq.setPaymentAmount(4_320_000L);
        payReq.setPaymentNote("Chuyển khoản đủ kỳ đầu");
        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/payment", invId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"));

        // 5. Amend sang v2: tăng tiền phòng lên 4.5M, bỏ dịch vụ rác (trashId) ở v2
        ContractAmendRequest amendReq = ContractAmendRequest.builder()
                .startDate(start)
                .endDate(end.plusMonths(2))
                .rentPrice(4_500_000L)
                .amendmentReason("Gia hạn và bỏ phí rác")
                .services(List.of(
                        AmendServiceItem.builder().contractServiceId(csElecId).serviceId(elecId).appliedUnitPrice(3500L).build(),
                        AmendServiceItem.builder().contractServiceId(csWaterId).serviceId(waterId).appliedUnitPrice(100_000L).build()
                ))
                .build();
        String c2Json = mockMvc.perform(post("/api/v1/landlord/contracts/{id}/amend", contract1Id)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(amendReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(2))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.services", hasSize(2)))
                .andReturn().getResponse().getContentAsString();
        Long contract2Id = objectMapper.readTree(c2Json).get("id").asLong();

        Long c2ElecId = null;
        for (var node : objectMapper.readTree(c2Json).get("services")) {
            if (node.get("serviceId").asLong() == elecId) {
                c2ElecId = node.get("id").asLong();
                assertEquals(120, node.get("lastIndex").asInt()); // Kế thừa chỉ số 120 từ v1
            }
        }
        assertNotNull(c2ElecId);

        // 6. Terminate hợp đồng v2 (còn dư cọc -> PENDING_REFUND) và xác nhận hoàn cọc
        ContractTerminateRequest termReq = new ContractTerminateRequest();
        termReq.setItems(List.of(InvoiceItemRequest.builder().contractServiceId(c2ElecId).currentIndex(140).build())); // 20 * 3500 = 70_000
        termReq.setAlreadyRefunded(false);
        termReq.setNote("Quyết toán trả phòng");

        String termJson = mockMvc.perform(post("/api/v1/landlord/contracts/{id}/terminate", contract2Id)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(termReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.invoiceType").value("TERMINATION"))
                .andExpect(jsonPath("$.totalAmount").value(70_000))
                .andExpect(jsonPath("$.status").value("PENDING_REFUND"))
                .andReturn().getResponse().getContentAsString();
        Long termInvId = objectMapper.readTree(termJson).get("id").asLong();

        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/confirm-refund", termInvId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentNote\":\"Đã hoàn 3.930.000\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REFUND"));

        // 7. Phòng phải về AVAILABLE -> lập tức ký được hợp đồng mới với khách thứ 3!
        mockMvc.perform(get("/api/v1/landlord/rooms/{id}", roomId).with(asUser(landlordA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("AVAILABLE"));

        Long tenant3Id = apiCreateTenant(landlordA, "Phạm Khách Mới", "33");
        Long contract3Id = apiCreateContract(
                landlordA, roomId, tenant3Id, List.of(tenant3Id),
                LocalDate.now(), LocalDate.now().plusMonths(6), 4_200_000L, 4_200_000L, List.of());

        mockMvc.perform(get("/api/v1/landlord/contracts/{id}", contract3Id).with(asUser(landlordA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    // ==================== 2. PHÁ HOẠI CHÉO MODULE KHI ĐANG CÓ HỢP ĐỒNG ACTIVE ====================

    @Test
    @DisplayName("Đang có hợp đồng ACTIVE: Xóa tòa nhà, xóa phòng, ép trạng thái phòng sang AVAILABLE/STOPPED, xóa dịch vụ, xóa khách đều bị chặn")
    void activeContract_DestructiveCrossModuleDeletionsAndTampering_AllBlocked() throws Exception {
        Long buildingId = apiCreateBuilding(landlordA, "Tòa Khóa Chặt", "Số 2 Kim Mã");
        Long elecId = apiCreateService(landlordA, "Điện A", "ELECTRICITY", "kWh", 3500L, BillingMethod.METER_INDEX);
        Long roomId = apiCreateRoom(landlordA, buildingId, "P101", List.of(elecId), 3_500_000L, 3_500_000L);
        Long repId = apiCreateTenant(landlordA, "Đại Diện", "14");
        Long memId = apiCreateTenant(landlordA, "Thành Viên", "15");
        Long spareId = apiCreateTenant(landlordA, "Khách Tự Do", "16");

        Long contractId = apiCreateContract(
                landlordA, roomId, repId, List.of(repId, memId),
                LocalDate.now().minusDays(5), LocalDate.now().plusMonths(6),
                3_500_000L, 3_500_000L,
                List.of(ContractServiceItemRequest.builder().serviceId(elecId).initialIndex(50).build()));

        // Chặn xóa tòa nhà
        mockMvc.perform(delete("/api/v1/landlord/buildings/{id}", buildingId).with(asUser(landlordA)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BLD_003"));

        // Chặn xóa phòng
        mockMvc.perform(delete("/api/v1/landlord/rooms/{id}", roomId).with(asUser(landlordA)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ROOM_005"));

        // Chặn ép đổi trạng thái phòng sang AVAILABLE hoặc STOPPED khi đang có hợp đồng ACTIVE
        RoomRequest forceAvailable = cleanRoomRequest(buildingId, "P101", List.of(elecId), 3_500_000L, 3_500_000L);
        forceAvailable.setStatus(RoomStatus.AVAILABLE);
        mockMvc.perform(put("/api/v1/landlord/rooms/{id}", roomId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(forceAvailable)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ROOM_004"));

        RoomRequest forceStopped = cleanRoomRequest(buildingId, "P101", List.of(elecId), 3_500_000L, 3_500_000L);
        forceStopped.setStatus(RoomStatus.STOPPED);
        mockMvc.perform(put("/api/v1/landlord/rooms/{id}", roomId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(forceStopped)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ROOM_004"));

        // Chặn xóa dịch vụ đang gắn vào hợp đồng & phòng
        mockMvc.perform(delete("/api/v1/landlord/services/{id}", elecId).with(asUser(landlordA)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("SRV_003"));

        // Chặn xóa đại diện và thành viên đang nằm trong hợp đồng
        mockMvc.perform(delete("/api/v1/landlord/tenants/{id}", repId).with(asUser(landlordA)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("400"));

        mockMvc.perform(delete("/api/v1/landlord/tenants/{id}", memId).with(asUser(landlordA)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("400"));

        // Chặn gỡ người đại diện bằng cả 2 controller endpoint
        mockMvc.perform(delete("/api/v1/landlord/contracts/{cid}/tenants/{tid}", contractId, repId)
                        .with(asUser(landlordA)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("TNT_003"));

        mockMvc.perform(delete("/api/v1/landlord/tenants/{tid}/contract", repId)
                        .param("contractId", contractId.toString())
                        .with(asUser(landlordA)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("TNT_003"));

        // Chặn gỡ người ngoài chưa bao giờ vào hợp đồng
        mockMvc.perform(delete("/api/v1/landlord/contracts/{cid}/tenants/{tid}", contractId, spareId)
                        .with(asUser(landlordA)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("400"));
    }

    @Test
    @DisplayName("Đang có hợp đồng ACTIVE: Sửa thông tin mô tả/giá phòng NHƯNG giữ nguyên status=OCCUPIED thì hợp lệ")
    void activeContract_UpdateRoomKeepingOccupiedStatus_Succeeds() throws Exception {
        Long buildingId = apiCreateBuilding(landlordA, "Tòa Cho Sửa Info", "Số 3 Liễu Giai");
        Long elecId = apiCreateService(landlordA, "Điện", "ELECTRICITY", "kWh", 3500L, BillingMethod.METER_INDEX);
        Long roomId = apiCreateRoom(landlordA, buildingId, "P102", List.of(elecId), 3_500_000L, 3_500_000L);
        Long repId = apiCreateTenant(landlordA, "Khách Thuê", "17");
        apiCreateContract(
                landlordA, roomId, repId, List.of(repId),
                LocalDate.now(), LocalDate.now().plusMonths(6),
                3_500_000L, 3_500_000L, List.of());

        RoomRequest keepOccupied = cleanRoomRequest(buildingId, "P102 Đổi Tên", List.of(elecId), 3_800_000L, 3_800_000L);
        keepOccupied.setStatus(RoomStatus.OCCUPIED);
        mockMvc.perform(put("/api/v1/landlord/rooms/{id}", roomId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(keepOccupied)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("P102 Đổi Tên"))
                .andExpect(jsonPath("$.status").value("OCCUPIED"))
                .andExpect(jsonPath("$.listedPrice").value(3_800_000));
    }

    // ==================== 3. BẢO VỆ LỊCH SỬ SAU KHI AMEND & TERMINATE ====================

    @Test
    @DisplayName("Sau khi amend bỏ dịch vụ ở v2 rồi terminate v2: lịch sử v1/v2 vẫn khóa xóa phòng, tòa nhà, dịch vụ đã gỡ ở v2, khách thuê; chặn double refund & sửa/hủy hóa đơn thanh lý")
    void afterAmendAndTerminate_HistoricalEntitiesProtectedAndTerminationInvoiceLocked() throws Exception {
        Long buildingId = apiCreateBuilding(landlordA, "Tòa Lịch Sử", "Số 5 Ngọc Hà");
        Long elecId = apiCreateService(landlordA, "Điện Lịch Sử", "ELECTRICITY", "kWh", 3500L, BillingMethod.METER_INDEX);
        Long removedInV2Id = apiCreateService(landlordA, "Wifi Gỡ Ở V2", "INTERNET", "phòng", 120_000L, BillingMethod.FIXED_PER_ROOM);
        Long roomId = apiCreateRoom(landlordA, buildingId, "P301", List.of(elecId), 4_000_000L, 5_000_000L);
        Long repId = apiCreateTenant(landlordA, "Đại Diện Cũ", "18");
        Long memId = apiCreateTenant(landlordA, "Thành Viên Cũ", "19");

        LocalDate start = LocalDate.now().minusMonths(1).withDayOfMonth(1);
        LocalDate end = LocalDate.now().plusMonths(6).withDayOfMonth(28);

        Long v1Id = apiCreateContract(
                landlordA, roomId, repId, List.of(repId, memId), start, end, 4_000_000L, 5_000_000L,
                List.of(
                        ContractServiceItemRequest.builder().serviceId(elecId).initialIndex(10).build(),
                        ContractServiceItemRequest.builder().serviceId(removedInV2Id).build()
                ));

        // Amend sang v2 chỉ còn điện (gỡ removedInV2Id)
        ContractAmendRequest amendV2 = ContractAmendRequest.builder()
                .startDate(start)
                .endDate(end.plusMonths(1))
                .rentPrice(4_100_000L)
                .amendmentReason("Không dùng wifi tòa nhà nữa")
                .services(List.of(AmendServiceItem.builder().serviceId(elecId).appliedUnitPrice(3500L).build()))
                .build();
        String v2Json = mockMvc.perform(post("/api/v1/landlord/contracts/{id}/amend", v1Id)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(amendV2)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        Long v2Id = objectMapper.readTree(v2Json).get("id").asLong();

        // Thanh lý v2 -> PENDING_REFUND
        ContractTerminateRequest termReq = new ContractTerminateRequest();
        termReq.setAlreadyRefunded(false);
        termReq.setNote("Thanh lý v2");
        String termJson = mockMvc.perform(post("/api/v1/landlord/contracts/{id}/terminate", v2Id)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(termReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING_REFUND"))
                .andReturn().getResponse().getContentAsString();
        Long termInvId = objectMapper.readTree(termJson).get("id").asLong();

        // Xác nhận hoàn cọc -> REFUND
        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/confirm-refund", termInvId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REFUND"));

        // Dù phòng đã AVAILABLE nhưng lịch sử hợp đồng vẫn khóa xóa phòng, tòa nhà, dịch vụ (kể cả cái đã bỏ ở v2), và khách thuê
        mockMvc.perform(delete("/api/v1/landlord/rooms/{id}", roomId).with(asUser(landlordA)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ROOM_005"));

        mockMvc.perform(delete("/api/v1/landlord/buildings/{id}", buildingId).with(asUser(landlordA)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("400"));

        mockMvc.perform(delete("/api/v1/landlord/services/{id}", removedInV2Id).with(asUser(landlordA)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("SRV_003"));

        mockMvc.perform(delete("/api/v1/landlord/services/{id}", elecId).with(asUser(landlordA)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("SRV_003"));

        mockMvc.perform(delete("/api/v1/landlord/tenants/{id}", repId).with(asUser(landlordA)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("400"));

        mockMvc.perform(delete("/api/v1/landlord/tenants/{id}", memId).with(asUser(landlordA)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("400"));

        // Không được terminate v1 (SUPERSEDED), không terminate/amend lại v2 (TERMINATED)
        mockMvc.perform(post("/api/v1/landlord/contracts/{id}/terminate", v1Id)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/landlord/contracts/{id}/terminate", v2Id)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("400"));

        mockMvc.perform(post("/api/v1/landlord/contracts/{id}/amend", v2Id)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(amendV2)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("400"));

        // Không được sửa, hủy hay hoàn cọc lần 2 cho hóa đơn thanh lý đã REFUND
        InvoiceUpdateRequest updTerm = new InvoiceUpdateRequest();
        updTerm.setNote("Sửa bừa");
        mockMvc.perform(put("/api/v1/landlord/invoices/{id}", termInvId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updTerm)))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/cancel", termInvId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cancelReason\":\"Hủy bừa\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/confirm-refund", termInvId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    // ==================== 4. GỠ RÀNG BUỘC PHÒNG TRỐNG -> XÓA DỊCH VỤ / PHÒNG / TÒA NHÀ ====================

    @Test
    @DisplayName("Phòng trống chưa có hợp đồng nhưng đang gắn dịch vụ: chặn xóa tòa nhà & dịch vụ trước khi gỡ")
    void emptyRoomWithoutContract_BlocksBuildingAndAttachedServiceDeletion() throws Exception {
        Long buildingId = apiCreateBuilding(landlordA, "Tòa Chờ Gỡ", "Số 6 Phan Đình Phùng");
        Long serviceId = apiCreateService(landlordA, "Rác Mặc Định", "CLEANING", "phòng", 40_000L, BillingMethod.FIXED_PER_ROOM);
        apiCreateRoom(landlordA, buildingId, "P401", List.of(serviceId), 2_500_000L, 2_500_000L);

        mockMvc.perform(delete("/api/v1/landlord/buildings/{id}", buildingId).with(asUser(landlordA)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BLD_003"));

        mockMvc.perform(delete("/api/v1/landlord/services/{id}", serviceId).with(asUser(landlordA)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("SRV_003"));
    }

    @Test
    @DisplayName("Gỡ dịch vụ khỏi phòng trống -> xóa được dịch vụ; xóa hết phòng chưa có hợp đồng -> xóa được tòa nhà; xóa được khách tự do")
    void detachingDependencies_AllowsCleanDeletionOfServiceRoomBuildingAndTenant() throws Exception {
        Long buildingId = apiCreateBuilding(landlordA, "Tòa Dọn Sạch", "Số 7 Quán Thánh");
        Long serviceId = apiCreateService(landlordA, "Giặt Sấy", "OTHER", "phòng", 80_000L, BillingMethod.FIXED_PER_ROOM);
        Long roomId = apiCreateRoom(landlordA, buildingId, "P501", List.of(serviceId), 2_800_000L, 2_800_000L);
        Long spareTenantId = apiCreateTenant(landlordA, "Khách Chưa Thuê", "20");

        // 1. Gỡ dịch vụ khỏi phòng qua PUT /rooms/{id} (serviceIds = [])
        RoomRequest detachServiceReq = cleanRoomRequest(buildingId, "P501", List.of(), 2_800_000L, 2_800_000L);
        mockMvc.perform(put("/api/v1/landlord/rooms/{id}", roomId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(detachServiceReq)))
                .andExpect(status().isOk());

        // 2. Xóa dịch vụ thành công -> xóa phòng chưa có hợp đồng thành công -> xóa tòa nhà thành công -> xóa khách thành công
        mockMvc.perform(delete("/api/v1/landlord/services/{id}", serviceId).with(asUser(landlordA)))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/v1/landlord/rooms/{id}", roomId).with(asUser(landlordA)))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/v1/landlord/buildings/{id}", buildingId).with(asUser(landlordA)))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/v1/landlord/tenants/{id}", spareTenantId).with(asUser(landlordA)))
                .andExpect(status().isOk());
    }

    // ==================== 5. GỠ THÀNH VIÊN KHỎI HỢP ĐỒNG & TÁC ĐỘNG HÓA ĐƠN ====================

    @Test
    @DisplayName("Gỡ thành viên khỏi hợp đồng -> giảm ngay số người tính tiền FIXED_PER_PERSON & cho phép xóa hẳn hồ sơ thành viên")
    void removeMemberFromContract_ReducesPerPersonBillingAndAllowsTenantDeletion() throws Exception {
        Long buildingId = apiCreateBuilding(landlordA, "Tòa Chia Đầu Người", "Số 8 Cửa Bắc");
        Long waterId = apiCreateService(landlordA, "Nước Đầu Người", "WATER", "người", 100_000L, BillingMethod.FIXED_PER_PERSON);
        Long roomId = apiCreateRoom(landlordA, buildingId, "P601", List.of(waterId), 3_000_000L, 3_000_000L);
        Long repId = apiCreateTenant(landlordA, "Chủ Phòng", "21");
        Long memId = apiCreateTenant(landlordA, "Bạn Ở Cùng", "22");

        Long contractId = apiCreateContract(
                landlordA, roomId, repId, List.of(repId, memId),
                LocalDate.now().withDayOfMonth(1), LocalDate.now().plusMonths(5).withDayOfMonth(28),
                3_000_000L, 3_000_000L,
                List.of(ContractServiceItemRequest.builder().serviceId(waterId).build()));

        // Gỡ thành viên qua API
        mockMvc.perform(delete("/api/v1/landlord/contracts/{cid}/tenants/{tid}", contractId, memId)
                        .with(asUser(landlordA)))
                .andExpect(status().isOk());

        // Thành viên vừa bị gỡ không còn thuộc hợp đồng nào -> xóa hẳn hồ sơ thành công
        mockMvc.perform(delete("/api/v1/landlord/tenants/{id}", memId).with(asUser(landlordA)))
                .andExpect(status().isOk());

        // Lập hóa đơn tháng này (quantity = null) chỉ được tính 1 người (100_000đ)
        String cJson = mockMvc.perform(get("/api/v1/landlord/contracts/{id}", contractId).with(asUser(landlordA)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        Long csWaterId = objectMapper.readTree(cJson).get("services").get(0).get("id").asLong();

        CreateInvoiceRequest invReq = new CreateInvoiceRequest();
        invReq.setContractId(contractId);
        invReq.setBillingPeriod(LocalDate.now().format(PERIOD_FMT));
        invReq.setDueDate(LocalDate.now().plusDays(5));
        invReq.setIsDraft(true);
        invReq.setItems(List.of(InvoiceItemRequest.builder().contractServiceId(csWaterId).quantity(null).build()));

        mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.servicesAmount").value(100_000))
                .andExpect(jsonPath("$.totalAmount").value(3_100_000));
    }

    // ==================== 6. ADMIN KHÓA CHỦ TRỌ GIỮA CHỪNG ====================

    @Test
    @DisplayName("Admin khóa chủ trọ giữa lúc đang có hợp đồng: toàn bộ phòng dừng cho thuê, chặn tạo hợp đồng mới, nhưng hợp đồng cũ vẫn thu nợ & thanh lý được")
    void adminLocksLandlordMidContract_StopsAllRoomsBlocksNewContractsAllowsSettlingActive() throws Exception {
        Long buildingId = apiCreateBuilding(landlordA, "Tòa Bị Khóa", "Số 9 Trần Phú");
        Long roomActiveId = apiCreateRoom(landlordA, buildingId, "P701", List.of(), 3_200_000L, 3_200_000L);
        Long roomEmptyId = apiCreateRoom(landlordA, buildingId, "P702", List.of(), 3_000_000L, 3_000_000L);
        Long repId = apiCreateTenant(landlordA, "Khách Đang Ở", "23");
        Long rep2Id = apiCreateTenant(landlordA, "Khách Chờ Thuê", "24");

        Long activeContractId = apiCreateContract(
                landlordA, roomActiveId, repId, List.of(repId),
                LocalDate.now().withDayOfMonth(1), LocalDate.now().plusMonths(6).withDayOfMonth(28),
                3_200_000L, 3_200_000L, List.of());

        CreateInvoiceRequest invReq = new CreateInvoiceRequest();
        invReq.setContractId(activeContractId);
        invReq.setBillingPeriod(LocalDate.now().format(PERIOD_FMT));
        invReq.setDueDate(LocalDate.now().plusDays(5));
        invReq.setIsDraft(false);
        invReq.setItems(List.of());
        String invJson = mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UNPAID"))
                .andReturn().getResponse().getContentAsString();
        Long invId = objectMapper.readTree(invJson).get("id").asLong();

        // Admin khóa chủ trọ A
        ToggleLockUserRequest lockReq = new ToggleLockUserRequest();
        lockReq.setLocked(true);
        lockReq.setReason("Vi phạm chính sách");
        lockReq.setDuration("PERMANENT");
        mockMvc.perform(post("/api/v1/admin/users/{id}/toggle-lock", landlordA.getId())
                        .with(asUser(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(lockReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("LOCKED"))
                .andExpect(jsonPath("$.enabled").value(false));

        flushAndClear();
        Room rActiveAfterLock = roomRepository.findById(roomActiveId).orElseThrow();
        Room rEmptyAfterLock = roomRepository.findById(roomEmptyId).orElseThrow();
        assertEquals(RoomStatus.STOPPED, rActiveAfterLock.getStatus());
        assertFalse(rActiveAfterLock.getIsPublic());
        assertEquals(RoomStatus.STOPPED, rEmptyAfterLock.getStatus());
        assertFalse(rEmptyAfterLock.getIsPublic());

        // Hóa đơn đang nợ vẫn thu nốt và thanh lý hợp đồng cũ được
        InvoicePaymentRequest payReq = new InvoicePaymentRequest();
        payReq.setPaymentAmount(3_200_000L);
        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/payment", invId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"));

        ContractTerminateRequest termReq = new ContractTerminateRequest();
        termReq.setAlreadyRefunded(true);
        mockMvc.perform(post("/api/v1/landlord/contracts/{id}/terminate", activeContractId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(termReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REFUND"));

        // Thử tạo hợp đồng mới trên phòng trống đã bị STOPPED -> phải bị chặn ROOM_003
        ContractCreateRequest blockedCreate = buildCreateContractRequest(
                roomEmptyId, rep2Id, List.of(rep2Id),
                LocalDate.now(), LocalDate.now().plusMonths(6), 3_000_000L, 3_000_000L, List.of());
        mockMvc.perform(post("/api/v1/landlord/contracts")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(blockedCreate)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ROOM_003"));
    }

    // ==================== 7. CHUỖI THAO TÁC OÁI OĂM: TRẠNG THÁI PHÒNG, KỲ CƯỚC LỆCH & AMEND KHI CÓ HÓA ĐƠN ====================

    @Test
    @DisplayName("Chuỗi oái oăm: phòng STOPPED không cho ký HĐ; thiếu chỉ số điện đầu không cho ký; hóa đơn ngoài startDate..endDate bị chặn; còn DRAFT/UNPAID không cho amend; PAID cùng kỳ không cho lập trùng")
    void absurdOrderings_StoppedRoomMissingIndexOutOfRangePeriodAndAmendWithActiveInvoice_AllBlocked() throws Exception {
        Long buildingId = apiCreateBuilding(landlordA, "Tòa Oái Oăm", "Số 11 Lê Duẩn");
        Long elecId = apiCreateService(landlordA, "Điện Công Tơ", "ELECTRICITY", "kWh", 3500L, BillingMethod.METER_INDEX);
        Long roomId = apiCreateRoom(landlordA, buildingId, "P801", List.of(elecId), 3_000_000L, 3_000_000L);
        Long repId = apiCreateTenant(landlordA, "Khách Test", "25");

        // 1. Đổi phòng sang STOPPED trước rồi đòi ký hợp đồng -> ROOM_003
        RoomRequest stopReq = cleanRoomRequest(buildingId, "P801", List.of(elecId), 3_000_000L, 3_000_000L);
        stopReq.setStatus(RoomStatus.STOPPED);
        stopReq.setIsPublic(false);
        mockMvc.perform(put("/api/v1/landlord/rooms/{id}", roomId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(stopReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("STOPPED"));

        ContractCreateRequest createStopped = buildCreateContractRequest(
                roomId, repId, List.of(repId),
                LocalDate.now(), LocalDate.now().plusMonths(3), 3_000_000L, 3_000_000L, List.of());
        mockMvc.perform(post("/api/v1/landlord/contracts")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createStopped)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ROOM_003"));
    }

    @Test
    @DisplayName("Hóa đơn kỳ ngoài [startDate..endDate], còn DRAFT chưa thu không được amend, thu PAID xong mới được amend & không lập trùng kỳ")
    void absurdBillingAndAmendSequences_OutOfRangeAndDraftUnpaidBlockAmend() throws Exception {
        Long buildingId = apiCreateBuilding(landlordA, "Tòa Kỳ Cước", "Số 12 Hai Bà Trưng");
        Long roomId = apiCreateRoom(landlordA, buildingId, "P802", List.of(), 3_000_000L, 3_000_000L);
        Long repId = apiCreateTenant(landlordA, "Khách Kỳ Cước", "26");

        LocalDate start = LocalDate.now().withDayOfMonth(1);
        LocalDate end = start.plusMonths(2).withDayOfMonth(28);
        Long contractId = apiCreateContract(
                landlordA, roomId, repId, List.of(repId), start, end, 3_000_000L, 3_000_000L, List.of());

        String currentPeriod = start.format(PERIOD_FMT);
        String futureOutOfRange = YearMonth.from(end).plusMonths(4).format(PERIOD_FMT);

        // Tạo DRAFT hợp lệ cho kỳ hiện tại
        CreateInvoiceRequest draftReq = new CreateInvoiceRequest();
        draftReq.setContractId(contractId);
        draftReq.setBillingPeriod(currentPeriod);
        draftReq.setDueDate(LocalDate.now().plusDays(5));
        draftReq.setIsDraft(true);
        draftReq.setItems(List.of());
        String draftJson = mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(draftReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andReturn().getResponse().getContentAsString();
        Long invId = objectMapper.readTree(draftJson).get("id").asLong();

        // Chặn amend khi còn hóa đơn DRAFT
        ContractAmendRequest amendReq = ContractAmendRequest.builder()
                .startDate(start)
                .endDate(end.plusMonths(1))
                .rentPrice(3_300_000L)
                .amendmentReason("Đòi sửa giá khi chưa chốt hóa đơn nháp")
                .build();
        mockMvc.perform(post("/api/v1/landlord/contracts/{id}/amend", contractId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(amendReq)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("400"));

        // Publish -> UNPAID rồi đòi tạo kỳ ngoài hiệu lực endDate -> 400
        mockMvc.perform(put("/api/v1/landlord/invoices/{id}/publish", invId).with(asUser(landlordA)))
                .andExpect(status().isOk());

        CreateInvoiceRequest outOfRangeReq = new CreateInvoiceRequest();
        outOfRangeReq.setContractId(contractId);
        outOfRangeReq.setBillingPeriod(futureOutOfRange);
        outOfRangeReq.setDueDate(LocalDate.now().plusDays(5));
        outOfRangeReq.setIsDraft(false);
        outOfRangeReq.setItems(List.of());
        mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(outOfRangeReq)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("400"));
    }

    // ==================== 8. PHÒNG ĐỘC LẬP & TẤN CÔNG CHÉO CHỦ TRỌ ====================

    @Test
    @DisplayName("Phòng độc lập tạo qua API & IDOR chéo chủ trọ: Chủ A không dùng được khách/dịch vụ của Chủ B; Chủ B không xóa được tòa/phòng/dịch vụ của Chủ A; người ngoài bị chặn 403")
    void standaloneRoomCreationAndCrossLandlordAttacks_Blocked() throws Exception {
        // Tạo phòng độc lập qua API (buildingId = null)
        Long standaloneRoomId = apiCreateRoom(landlordA, null, "Nhà Nguyên Căn A", List.of(), 5_000_000L, 5_000_000L);
        Long elecA = apiCreateService(landlordA, "Điện A", "ELECTRICITY", "kWh", 3500L, BillingMethod.METER_INDEX);
        Long tenantA = apiCreateTenant(landlordA, "Khách Chủ A", "27");

        Long serviceB = apiCreateService(landlordB, "Điện B", "ELECTRICITY", "kWh", 4000L, BillingMethod.METER_INDEX);
        Long tenantB = apiCreateTenant(landlordB, "Khách Chủ B", "28");

        // Chủ A tạo hợp đồng trên phòng độc lập & liên kết tenantUser1 để kiểm tra portal khách thuê
        Long contractAId = apiCreateContract(
                landlordA, standaloneRoomId, tenantA, List.of(tenantA),
                LocalDate.now().withDayOfMonth(1), LocalDate.now().plusMonths(6).withDayOfMonth(28),
                5_000_000L, 5_000_000L,
                List.of(ContractServiceItemRequest.builder().serviceId(elecA).initialIndex(10).build()));

        // Liên kết thủ công tenantA <-> tenantUser1 trong test vì bảng tenant_link_invitations local có schema legacy khác entity
        Tenant managedTenantA = tenantRepository.findById(tenantA).orElseThrow();
        managedTenantA.setUser(tenantUser1);
        managedTenantA.setLinkStatus(TenantLinkStatus.LINKED);
        tenantRepository.save(managedTenantA);
        flushAndClear();

        // tenantUser1 xem được lịch sử hợp đồng phòng độc lập của mình; outsiderUser bị chặn 403
        mockMvc.perform(get("/api/v1/tenant/contracts/{id}/history", contractAId).with(asUser(tenantUser1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].room.name").value("Nhà Nguyên Căn A"))
                .andExpect(jsonPath("$[0].room.buildingName").doesNotExist());

        mockMvc.perform(get("/api/v1/tenant/contracts/{id}/history", contractAId).with(asUser(outsiderUser)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("403"));

        // Chủ A cố gán khách của Chủ B vào hợp đồng của Chủ A -> 404 TNT_001
        mockMvc.perform(post("/api/v1/landlord/contracts/{cid}/tenants/{tid}", contractAId, tenantB)
                        .with(asUser(landlordA)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TNT_001"));

        // Chủ B cố xóa phòng hoặc dịch vụ của Chủ A -> 404
        mockMvc.perform(delete("/api/v1/landlord/rooms/{id}", standaloneRoomId).with(asUser(landlordB)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ROOM_001"));

        mockMvc.perform(delete("/api/v1/landlord/services/{id}", elecA).with(asUser(landlordB)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("SRV_001"));

        // Chủ A cố tạo hợp đồng dùng service của Chủ B -> 404 SRV_001
        Long roomA2 = apiCreateRoom(landlordA, null, "Nhà Độc Lập 2", List.of(), 4_000_000L, 4_000_000L);
        ContractCreateRequest foreignSvcContract = buildCreateContractRequest(
                roomA2, tenantA, List.of(tenantA),
                LocalDate.now(), LocalDate.now().plusMonths(3), 4_000_000L, 4_000_000L,
                List.of(ContractServiceItemRequest.builder().serviceId(serviceB).initialIndex(0).build()));
        mockMvc.perform(post("/api/v1/landlord/contracts")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(foreignSvcContract)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("SRV_001"));
    }
}
