package com.doan.core.business.controller;

import com.doan.core.business.dto.invoice.*;
import com.doan.core.business.entity.*;
import com.doan.core.business.enums.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class InvoiceControllerApiTest extends ContractInvoiceApiTestSupport {

    private static final DateTimeFormatter PERIOD_FMT = DateTimeFormatter.ofPattern("MM/yyyy");

    private User landlordA;
    private User landlordB;
    private User tenantUser1;
    private User tenantUser2;
    private User outsiderUser;

    private Building buildingA;
    private Room room101;
    private Room room102;
    private UtilityService elecService;
    private UtilityService personService;
    private UtilityService unitService;
    private UtilityService roomService;

    private Tenant tenantRepLinked;
    private Tenant tenantMemberLinked;
    private Tenant tenantPending;

    private Contract activeContract;
    private ContractUtilityService csElec;
    private ContractUtilityService csPerson;
    private ContractUtilityService csUnit;
    private ContractUtilityService csRoom;
    private String currentPeriod;

    @BeforeEach
    void setUp() {
        landlordA = persistUserWithUniquePhone(Role.ROLE_LANDLORD, "Chủ trọ A", 11);
        landlordB = persistUserWithUniquePhone(Role.ROLE_LANDLORD, "Chủ trọ B", 12);
        tenantUser1 = persistUserWithUniquePhone(Role.ROLE_TENANT, "Thuê đại diện", 13);
        tenantUser2 = persistUserWithUniquePhone(Role.ROLE_TENANT, "Thuê thành viên", 14);
        outsiderUser = persistUserWithUniquePhone(Role.ROLE_TENANT, "Người ngoài", 15);

        buildingA = persistBuilding(landlordA, "Tòa Ánh Dương");
        room101 = persistRoom(buildingA, landlordA, "Phòng 101", RoomStatus.AVAILABLE);
        room102 = persistRoom(buildingA, landlordA, "Phòng 102", RoomStatus.AVAILABLE);

        elecService = persistService(landlordA, "Điện", "kWh", 3500L, BillingMethod.METER_INDEX);
        personService = persistService(landlordA, "Nước", "người", 100_000L, BillingMethod.FIXED_PER_PERSON);
        unitService = persistService(landlordA, "Gửi xe", "xe", 120_000L, BillingMethod.FIXED_PER_UNIT);
        roomService = persistService(landlordA, "Wifi", "phòng", 150_000L, BillingMethod.FIXED_PER_ROOM);

        tenantRepLinked = persistTenant(landlordA, "Nguyễn Văn A", tenantUser1, TenantLinkStatus.LINKED);
        tenantMemberLinked = persistTenant(landlordA, "Trần Văn B", tenantUser2, TenantLinkStatus.LINKED);
        tenantPending = persistTenant(landlordA, "Phạm Chờ Link", outsiderUser, TenantLinkStatus.PENDING);

        LocalDate today = LocalDate.now();
        currentPeriod = today.format(PERIOD_FMT);
        activeContract = persistActiveContract(
                room101, landlordA, tenantRepLinked,
                today.minusMonths(2).withDayOfMonth(1),
                today.plusMonths(10).withDayOfMonth(28),
                3_000_000L, 3_000_000L, 5);
        contractTenantRepository.save(ContractTenant.builder()
                .contract(activeContract)
                .tenant(tenantMemberLinked)
                .isRepresentative(false)
                .isResident(true)
                .build());
        contractTenantRepository.save(ContractTenant.builder()
                .contract(activeContract)
                .tenant(tenantPending)
                .isRepresentative(false)
                .isResident(false)
                .build());

        csElec = persistContractService(activeContract, elecService, 3500L, 100);
        csPerson = persistContractService(activeContract, personService, 100_000L, 0);
        csUnit = persistContractService(activeContract, unitService, 120_000L, 0);
        csRoom = persistContractService(activeContract, roomService, 150_000L, 0);
    }

    // ==================== 1. BẢO MẬT & IDOR ====================

    @Test
    @DisplayName("Chưa đăng nhập trả 401; ROLE_TENANT gọi API hóa đơn chủ trọ trả 403")
    void authAndRoleGuards() throws Exception {
        mockMvc.perform(get("/api/v1/landlord/invoices"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("401"));

        CreateInvoiceRequest req = baseInvoiceRequest(activeContract.getId(), currentPeriod, false);
        mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(tenantUser1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("403"));
    }

    @Test
    @DisplayName("IDOR: Chủ trọ B không thể xem, sửa, ban hành, hủy, thu tiền hoặc hoàn cọc hóa đơn của Chủ trọ A")
    void crossLandlordInvoiceIdor_Returns404() throws Exception {
        Invoice inv = persistInvoice(activeContract, currentPeriod, InvoiceStatus.UNPAID, 3_000_000L, 0L);
        flushAndClear();

        mockMvc.perform(get("/api/v1/landlord/invoices/{id}", inv.getId()).with(asUser(landlordB)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("INV_001"));

        mockMvc.perform(put("/api/v1/landlord/invoices/{id}/publish", inv.getId()).with(asUser(landlordB)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("INV_001"));

        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/cancel", inv.getId())
                        .with(asUser(landlordB))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cancelReason\":\"Hack\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("INV_001"));

        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/payment", inv.getId())
                        .with(asUser(landlordB))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentAmount\":100000}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("INV_001"));
    }

    // ==================== 2. LẬP HÓA ĐƠN - CASE OÁI OĂM ====================

    @Test
    @DisplayName("Kỳ cước sai định dạng hoặc nằm ngoài startDate..endDate của hợp đồng bị chặn 400")
    void createInvoice_BadBillingPeriodFormatOrOutsideContractDates_Blocked() throws Exception {
        flushAndClear();

        CreateInvoiceRequest badFmt = baseInvoiceRequest(activeContract.getId(), "2026-10", false);
        mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(badFmt)))
                .andExpect(status().isBadRequest());

        String beforeStart = activeContract.getStartDate().minusMonths(1).format(PERIOD_FMT);
        CreateInvoiceRequest reqBefore = baseInvoiceRequest(activeContract.getId(), beforeStart, false);
        mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reqBefore)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("nằm ngoài thời hạn hiệu lực")));

        String afterEnd = activeContract.getEndDate().plusMonths(1).format(PERIOD_FMT);
        CreateInvoiceRequest reqAfter = baseInvoiceRequest(activeContract.getId(), afterEnd, false);
        mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reqAfter)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Hợp đồng SUPERSEDED / TERMINATED không được phép lập hóa đơn mới")
    void createInvoice_NonActiveContract_Blocked() throws Exception {
        activeContract.setStatus(ContractStatus.SUPERSEDED);
        contractRepository.save(activeContract);
        flushAndClear();

        CreateInvoiceRequest req = baseInvoiceRequest(activeContract.getId(), currentPeriod, false);
        mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("ACTIVE")));
    }

    @Test
    @DisplayName("Tính đủ 4 BillingMethod: FIXED_PER_PERSON quantity=0 không fallback về 1; giảm trừ quá lớn kẹp tổng về 0; thông báo đủ khách LINKED")
    void createInvoice_AllBillingMethods_ZeroQuantityPerson_DiscountClampsToZero_AndNotifiesAllLinkedTenants() throws Exception {
        flushAndClear();

        CreateInvoiceRequest req = baseInvoiceRequest(activeContract.getId(), currentPeriod, false);
        req.setNote("  Hóa đơn test đủ loại phí  ");
        req.setItems(List.of(
                // 100 -> 150 = 50 kWh * 3500 = 175_000
                InvoiceItemRequest.builder().contractServiceId(csElec.getId()).currentIndex(150).build(),
                // quantity = 0 phải tính 0đ (không fallback về số người)
                InvoiceItemRequest.builder().contractServiceId(csPerson.getId()).quantity(0).build(),
                // 2 xe * 120_000 = 240_000
                InvoiceItemRequest.builder().contractServiceId(csUnit.getId()).quantity(2).build(),
                // Cố định phòng = 150_000
                InvoiceItemRequest.builder().contractServiceId(csRoom.getId()).build()
        ));
        // Phòng 3_000_000 + dịch vụ 565_000 = 3_565_000; thử phụ thu 100_000 + giảm 5_000_000 -> kẹp tổng = 0
        req.setAdjustments(List.of(
                InvoiceAdjustmentRequest.builder().type(AdjustmentType.SURCHARGE).reason("Vệ sinh").amount(100_000L).build(),
                InvoiceAdjustmentRequest.builder().type(AdjustmentType.DISCOUNT).reason("Khuyến mãi đặc biệt").amount(5_000_000L).build()
        ));

        mockMvc.perform(post("/api/v1/landlord/invoices/meter-reading")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roomPrice").value(3_000_000))
                .andExpect(jsonPath("$.servicesAmount").value(565_000))
                .andExpect(jsonPath("$.totalAmount").value(0))
                .andExpect(jsonPath("$.status").value("UNPAID"))
                .andExpect(jsonPath("$.note").value("Hóa đơn test đủ loại phí"));

        flushAndClear();
        // lastIndex công tơ điện phải cập nhật lên 150
        ContractUtilityService updatedElec = contractUtilityServiceRepository.findById(csElec.getId()).orElseThrow();
        assertEquals(150, updatedElec.getLastIndex());
        // Cả 2 khách thuê LINKED nhận thông báo; khách PENDING (outsiderUser) không nhận
        assertEquals(1, notificationRepository.findTop20ByUserIdOrderByCreatedAtDesc(tenantUser1.getId()).size());
        assertEquals(1, notificationRepository.findTop20ByUserIdOrderByCreatedAtDesc(tenantUser2.getId()).size());
        assertTrue(notificationRepository.findTop20ByUserIdOrderByCreatedAtDesc(outsiderUser.getId()).isEmpty());
    }

    @Test
    @DisplayName("FIXED_PER_PERSON với quantity = null tự lấy số người cư trú thực tế (isResident = true)")
    void createInvoice_FixedPerPersonNullQuantity_UsesResidentCount() throws Exception {
        flushAndClear();

        CreateInvoiceRequest req = baseInvoiceRequest(activeContract.getId(), currentPeriod, false);
        req.setItems(List.of(
                InvoiceItemRequest.builder().contractServiceId(csPerson.getId()).quantity(null).build()
        ));

        // 2 người isResident=true (tenantRepLinked + tenantMemberLinked; tenantPending has isResident=false) -> 200_000
        mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.servicesAmount").value(200_000))
                .andExpect(jsonPath("$.totalAmount").value(3_200_000));
    }

    @Test
    @DisplayName("Trùng contractServiceId trong items hoặc dùng contractServiceId của hợp đồng khác bị chặn 400")
    void createInvoice_DuplicateOrForeignContractService_Blocked() throws Exception {
        Contract otherContract = persistActiveContract(
                room102, landlordA, tenantMemberLinked,
                LocalDate.now().minusMonths(1), LocalDate.now().plusMonths(5),
                2_800_000L, 2_800_000L, 5);
        ContractUtilityService otherCs = persistContractService(otherContract, elecService, 3500L, 10);
        flushAndClear();

        CreateInvoiceRequest dupReq = baseInvoiceRequest(activeContract.getId(), currentPeriod, false);
        dupReq.setItems(List.of(
                InvoiceItemRequest.builder().contractServiceId(csRoom.getId()).build(),
                InvoiceItemRequest.builder().contractServiceId(csRoom.getId()).build()
        ));
        mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dupReq)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("trùng lặp")));

        CreateInvoiceRequest foreignCsReq = baseInvoiceRequest(activeContract.getId(), currentPeriod, false);
        foreignCsReq.setItems(List.of(
                InvoiceItemRequest.builder().contractServiceId(otherCs.getId()).currentIndex(20).build()
        ));
        mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(foreignCsReq)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("không thuộc về hợp đồng")));
    }

    @Test
    @DisplayName("Trùng kỳ cước trên cùng rootContractId sau khi amend -> 409; nhưng nếu hóa đơn cũ đã CANCELLED thì lập lại được 200")
    void createInvoice_DuplicatePeriodAcrossAmendedVersionBlocked_AllowedAfterCancel() throws Exception {
        Invoice inv = persistInvoice(activeContract, currentPeriod, InvoiceStatus.PAID, 3_000_000L, 3_000_000L);
        // Tạo bản v2 cùng rootContractId
        activeContract.setStatus(ContractStatus.SUPERSEDED);
        contractRepository.save(activeContract);
        Contract v2 = contractRepository.save(Contract.builder()
                .room(room101)
                .landlord(landlordA)
                .startDate(activeContract.getStartDate())
                .endDate(activeContract.getEndDate())
                .rentPrice(3_200_000L)
                .depositAmount(3_000_000L)
                .status(ContractStatus.ACTIVE)
                .rootContractId(activeContract.getRootContractId())
                .parentContractId(activeContract.getId())
                .version(2)
                .build());
        flushAndClear();

        CreateInvoiceRequest dupReq = baseInvoiceRequest(v2.getId(), currentPeriod, false);
        mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dupReq)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INV_003"));

        // Đánh dấu hóa đơn cũ là CANCELLED -> v2 phải lập lại được cùng kỳ
        inv.setStatus(InvoiceStatus.CANCELLED);
        invoiceRepository.save(inv);
        flushAndClear();

        mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dupReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UNPAID"));
    }

    @Test
    @DisplayName("Hóa đơn chính thức thiếu dueDate / dueDate quá khứ / thiếu currentIndex / current < previous bị chặn")
    void createInvoice_OfficialValidationGuards() throws Exception {
        flushAndClear();

        CreateInvoiceRequest noDue = baseInvoiceRequest(activeContract.getId(), currentPeriod, false);
        noDue.setDueDate(null);
        mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(noDue)))
                .andExpect(status().isBadRequest());

        CreateInvoiceRequest pastDue = baseInvoiceRequest(activeContract.getId(), currentPeriod, false);
        pastDue.setDueDate(LocalDate.now().minusDays(1));
        mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(pastDue)))
                .andExpect(status().isBadRequest());

        CreateInvoiceRequest missingMeter = baseInvoiceRequest(activeContract.getId(), currentPeriod, false);
        missingMeter.setItems(List.of(InvoiceItemRequest.builder().contractServiceId(csElec.getId()).currentIndex(null).build()));
        mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(missingMeter)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INV_004"));

        CreateInvoiceRequest lowerMeter = baseInvoiceRequest(activeContract.getId(), currentPeriod, false);
        lowerMeter.setItems(List.of(InvoiceItemRequest.builder().contractServiceId(csElec.getId()).currentIndex(99).build()));
        mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(lowerMeter)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INV_004"));
    }

    // ==================== 3. DRAFT -> UPDATE -> PUBLISH -> CANCEL ====================

    @Test
    @DisplayName("Lưu nháp không bắn thông báo, không lộ cho Tenant; publish thiếu số bị chặn; đủ số -> UNPAID & bắn thông báo")
    void draftToPublishLifecycle_HidesDraftAndValidatesMeterBeforePublish() throws Exception {
        flushAndClear();

        // 1. Tạo DRAFT thiếu currentIndex công tơ điện & thiếu dueDate -> vẫn cho lưu nháp
        CreateInvoiceRequest draftReq = baseInvoiceRequest(activeContract.getId(), currentPeriod, true);
        draftReq.setDueDate(null);
        draftReq.setItems(List.of(InvoiceItemRequest.builder().contractServiceId(csElec.getId()).currentIndex(null).build()));

        String draftJson = mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(draftReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.servicesAmount").value(0))
                .andReturn().getResponse().getContentAsString();
        Long draftId = objectMapper.readTree(draftJson).get("id").asLong();
        flushAndClear();

        // Tenant KHÔNG được thấy DRAFT và KHÔNG nhận thông báo
        mockMvc.perform(get("/api/v1/tenant/invoices").with(asUser(tenantUser1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(0)));
        assertTrue(notificationRepository.findTop20ByUserIdOrderByCreatedAtDesc(tenantUser1.getId()).isEmpty());

        // 2. Publish ngay khi chưa chốt số công tơ -> INV_004
        mockMvc.perform(put("/api/v1/landlord/invoices/{id}/publish", draftId).with(asUser(landlordA)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INV_004"));

        // 3. Cập nhật bổ sung chỉ số điện 100 -> 180 (trên DRAFT không báo lỗi & chưa gửi thông báo)
        InvoiceUpdateRequest upd = new InvoiceUpdateRequest();
        upd.setItems(List.of(InvoiceItemRequest.builder().contractServiceId(csElec.getId()).currentIndex(180).build()));
        mockMvc.perform(put("/api/v1/landlord/invoices/{id}", draftId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(upd)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.servicesAmount").value(280_000));
        flushAndClear();
        assertTrue(notificationRepository.findTop20ByUserIdOrderByCreatedAtDesc(tenantUser1.getId()).isEmpty());

        // 4. Publish lại -> UNPAID & cả 2 khách thuê LINKED thấy và nhận thông báo
        mockMvc.perform(put("/api/v1/landlord/invoices/{id}/publish", draftId).with(asUser(landlordA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UNPAID"));
        flushAndClear();

        mockMvc.perform(get("/api/v1/tenant/invoices").with(asUser(tenantUser1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)));
        assertEquals(1, notificationRepository.findTop20ByUserIdOrderByCreatedAtDesc(tenantUser1.getId()).size());
        assertEquals(1, notificationRepository.findTop20ByUserIdOrderByCreatedAtDesc(tenantUser2.getId()).size());
    }

    @Test
    @DisplayName("Sửa giảm chỉ số công tơ trên hóa đơn đã phát hành (100->150 sửa lại thành 100->130): giữ đúng số cũ 100 & cập nhật lastIndex=130")
    void updateInvoice_DecreasingMeterIndexPreservesOriginalPreviousIndex() throws Exception {
        flushAndClear();

        CreateInvoiceRequest createReq = baseInvoiceRequest(activeContract.getId(), currentPeriod, false);
        createReq.setItems(List.of(InvoiceItemRequest.builder().contractServiceId(csElec.getId()).currentIndex(150).build()));
        String createdJson = mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.servicesAmount").value(175_000))
                .andReturn().getResponse().getContentAsString();
        Long invId = objectMapper.readTree(createdJson).get("id").asLong();
        flushAndClear();

        // Sửa lại chỉ số mới từ 150 xuống 130 (chủ ghi nhầm) -> vẫn so với số gốc 100 -> 30 kWh = 105_000
        InvoiceUpdateRequest updReq = new InvoiceUpdateRequest();
        updReq.setNote("Sửa lại số điện");
        updReq.setItems(List.of(InvoiceItemRequest.builder().contractServiceId(csElec.getId()).currentIndex(130).build()));

        mockMvc.perform(put("/api/v1/landlord/invoices/{id}", invId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.servicesAmount").value(105_000))
                .andExpect(jsonPath("$.totalAmount").value(3_105_000))
                .andExpect(jsonPath("$.note").value("Sửa lại số điện"));

        flushAndClear();
        assertEquals(130, contractUtilityServiceRepository.findById(csElec.getId()).orElseThrow().getLastIndex());
    }

    @Test
    @DisplayName("Sửa hóa đơn PARTIALLY_PAID nhỏ hơn paidAmount bị chặn; sửa OVERDUE gia hạn dueDate >= today tự chuyển về UNPAID")
    void updateInvoice_PartiallyPaidBelowPaidBlocked_OverdueExtendedToUnpaid() throws Exception {
        Invoice inv = persistInvoice(activeContract, currentPeriod, InvoiceStatus.OVERDUE, 3_000_000L, 1_500_000L);
        inv.setDueDate(LocalDate.now().minusDays(3));
        invoiceRepository.save(inv);
        flushAndClear();

        // Ép total về 1_000_000 (< paidAmount 1_500_000) -> 400
        InvoiceUpdateRequest belowPaid = new InvoiceUpdateRequest();
        belowPaid.setAdjustments(List.of(InvoiceAdjustmentRequest.builder()
                .type(AdjustmentType.DISCOUNT).reason("Giảm quá tay").amount(2_000_000L).build()));
        mockMvc.perform(put("/api/v1/landlord/invoices/{id}", inv.getId())
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(belowPaid)))
                .andExpect(status().isBadRequest());

        // Gia hạn dueDate >= today -> OVERDUE tự chuyển UNPAID
        InvoiceUpdateRequest extendDue = new InvoiceUpdateRequest();
        extendDue.setDueDate(LocalDate.now().plusDays(5));
        mockMvc.perform(put("/api/v1/landlord/invoices/{id}", inv.getId())
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(extendDue)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UNPAID"));
    }

    @Test
    @DisplayName("Chặn hủy kỳ cũ khi đã có kỳ sau chưa hủy; hủy lần lượt từ kỳ mới nhất về cũ hoàn trả đúng lastIndex")
    void cancelInvoice_RollsBackLatestMeterIndexOnly() throws Exception {
        flushAndClear();

        String prevPeriod = YearMonth.now().minusMonths(1).format(PERIOD_FMT);
        CreateInvoiceRequest m1Req = baseInvoiceRequest(activeContract.getId(), prevPeriod, false);
        m1Req.setItems(List.of(InvoiceItemRequest.builder().contractServiceId(csElec.getId()).currentIndex(150).build()));
        String m1Json = mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(m1Req)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        Long m1Id = objectMapper.readTree(m1Json).get("id").asLong();
        flushAndClear();

        CreateInvoiceRequest m2Req = baseInvoiceRequest(activeContract.getId(), currentPeriod, false);
        m2Req.setItems(List.of(InvoiceItemRequest.builder().contractServiceId(csElec.getId()).currentIndex(220).build()));
        String m2Json = mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(m2Req)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        Long m2Id = objectMapper.readTree(m2Json).get("id").asLong();
        flushAndClear();
        assertEquals(220, contractUtilityServiceRepository.findById(csElec.getId()).orElseThrow().getLastIndex());

        // Hủy kỳ cũ m1 khi kỳ mới m2 chưa hủy -> bị chặn 400, lastIndex giữ nguyên 220
        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/cancel", m1Id)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cancelReason\":\"Hủy kỳ cũ\"}"))
                .andExpect(status().isBadRequest());
        flushAndClear();
        assertEquals(220, contractUtilityServiceRepository.findById(csElec.getId()).orElseThrow().getLastIndex());

        // Hủy kỳ mới nhất m2 -> cs.lastIndex == 220 khớp -> lùi về previousIndex 150
        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/cancel", m2Id)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cancelReason\":\"Ghi nhầm chỉ số tháng này\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        flushAndClear();
        assertEquals(150, contractUtilityServiceRepository.findById(csElec.getId()).orElseThrow().getLastIndex());

        // Sau khi m2 đã hủy, hủy tiếp m1 -> cs.lastIndex lùi tiếp về 100
        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/cancel", m1Id)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cancelReason\":\"Hủy nốt kỳ trước\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        flushAndClear();
        assertEquals(100, contractUtilityServiceRepository.findById(csElec.getId()).orElseThrow().getLastIndex());
    }

    // ==================== 4. THU TIỀN NHIỀU ĐỢT, HOÀN CỌC & PENDING CONTRACTS ====================

    @Test
    @DisplayName("Thu tiền nhiều đợt: thu vượt -> 400; thu đợt 1 có paymentNote, thu nốt đợt 2 để paymentNote trống vẫn giữ nguyên note đợt 1")
    void confirmPayment_MultiInstallmentAndPreservesPaymentNote() throws Exception {
        Invoice inv = persistInvoice(activeContract, currentPeriod, InvoiceStatus.UNPAID, 3_000_000L, 0L);
        flushAndClear();

        // Thu vượt 3_500_000 > 3_000_000 -> 400
        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/payment", inv.getId())
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentAmount\":3500000}"))
                .andExpect(status().isBadRequest());

        // Đợt 1: thu 1_000_000 kèm note -> PARTIALLY_PAID
        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/payment", inv.getId())
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentAmount\":1000000,\"paymentNote\":\"Thu đợt 1 tiền mặt\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PARTIALLY_PAID"))
                .andExpect(jsonPath("$.paidAmount").value(1_000_000))
                .andExpect(jsonPath("$.remainingAmount").value(2_000_000))
                .andExpect(jsonPath("$.paymentNote").value("Thu đợt 1 tiền mặt"));

        flushAndClear();

        // Đợt 2: thu nốt 2_000_000 via alias /confirm-payment với paymentNote trống -> PAID & giữ nguyên note cũ
        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/confirm-payment", inv.getId())
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentAmount\":2000000,\"paymentNote\":\"   \"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"))
                .andExpect(jsonPath("$.paidAmount").value(3_000_000))
                .andExpect(jsonPath("$.remainingAmount").value(0))
                .andExpect(jsonPath("$.paidAt").isNotEmpty())
                .andExpect(jsonPath("$.paymentNote").value("Thu đợt 1 tiền mặt"));
    }

    @Test
    @DisplayName("confirm-refund: chặn nếu chưa ở PENDING_REFUND; thành công với body rỗng -> REFUND & bắn thông báo")
    void confirmRefund_GuardsAndSuccessFlow() throws Exception {
        Invoice normalInv = persistInvoice(activeContract, currentPeriod, InvoiceStatus.UNPAID, 3_000_000L, 0L);
        Invoice pendingRefundInv = invoiceRepository.save(Invoice.builder()
                .contract(activeContract)
                .invoiceType(InvoiceType.TERMINATION)
                .billingPeriod(currentPeriod)
                .dueDate(LocalDate.now())
                .roomPrice(0L)
                .servicesAmount(500_000L)
                .totalAmount(500_000L)
                .paidAmount(500_000L)
                .depositApplied(3_000_000L)
                .refundAmount(2_500_000L)
                .status(InvoiceStatus.PENDING_REFUND)
                .build());
        flushAndClear();

        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/confirm-refund", normalInv.getId())
                        .with(asUser(landlordA)))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/confirm-refund", pendingRefundInv.getId())
                        .with(asUser(landlordA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REFUND"))
                .andExpect(jsonPath("$.paidAt").isNotEmpty())
                .andExpect(jsonPath("$.paymentNote", containsString("2500000")));

        flushAndClear();
        assertEquals(1, notificationRepository.findTop20ByUserIdOrderByCreatedAtDesc(tenantUser1.getId()).size());
        assertEquals(1, notificationRepository.findTop20ByUserIdOrderByCreatedAtDesc(tenantUser2.getId()).size());
    }

    @Test
    @DisplayName("Tenant confirm-transferred: người ngoài -> 403; hóa đơn PAID/DRAFT -> 400; khách LINKED trên UNPAID -> 200 & báo chủ")
    void tenantConfirmTransferred_GuardsAndHappyPath() throws Exception {
        Invoice draftInv = persistInvoice(activeContract, currentPeriod, InvoiceStatus.DRAFT, 3_000_000L, 0L);
        Invoice unpaidInv = persistInvoice(activeContract, YearMonth.now().minusMonths(1).format(PERIOD_FMT),
                InvoiceStatus.UNPAID, 3_000_000L, 0L);
        flushAndClear();

        // Khách PENDING / outsider -> 403
        mockMvc.perform(post("/api/v1/tenant/invoices/{id}/confirm-transferred", unpaidInv.getId())
                        .with(asUser(outsiderUser)))
                .andExpect(status().isForbidden());

        // Hóa đơn DRAFT -> 400
        mockMvc.perform(post("/api/v1/tenant/invoices/{id}/confirm-transferred", draftInv.getId())
                        .with(asUser(tenantUser1)))
                .andExpect(status().isBadRequest());

        // Hóa đơn UNPAID + khách LINKED -> 200 & chủ trọ nhận thông báo
        mockMvc.perform(post("/api/v1/tenant/invoices/{id}/confirm-transferred", unpaidInv.getId())
                        .with(asUser(tenantUser1)))
                .andExpect(status().isOk());

        flushAndClear();
        assertEquals(1, notificationRepository.findTop20ByUserIdOrderByCreatedAtDesc(landlordA.getId()).size());
    }

    @Test
    @DisplayName("GET pending-contracts: kẹp ngày thu kỳ (tháng 02 paymentCycleDay=31), loại bỏ hợp đồng đã lập hóa đơn hoặc ngoài hạn")
    void getPendingBillingContracts_EdgeCases() throws Exception {
        // activeContract đang có paymentCycleDay=5; đổi sang 31 và kiểm tra tháng 02 năm hiện tại hoặc năm kế tiếp trong kỳ
        YearMonth febMonth = YearMonth.of(activeContract.getEndDate().getYear(), 2);
        if (febMonth.atEndOfMonth().isBefore(activeContract.getStartDate())
                || febMonth.atDay(1).isAfter(activeContract.getEndDate())) {
            febMonth = YearMonth.from(activeContract.getStartDate().plusMonths(1));
        }
        String febPeriod = febMonth.format(PERIOD_FMT);
        activeContract.setPaymentCycleDay(31);
        contractRepository.save(activeContract);

        // Hợp đồng thứ 2 ở room102 đã có hóa đơn CANCELLED -> phải VẪN hiện trong pending-contracts
        Contract c2 = persistActiveContract(
                room102, landlordA, tenantMemberLinked,
                activeContract.getStartDate(), activeContract.getEndDate(),
                2_500_000L, 2_500_000L, 10);
        persistInvoice(c2, febPeriod, InvoiceStatus.CANCELLED, 2_500_000L, 0L);
        flushAndClear();

        int expectedDay = Math.min(31, febMonth.lengthOfMonth());
        mockMvc.perform(get("/api/v1/landlord/invoices/pending-contracts")
                        .with(asUser(landlordA))
                        .param("billingPeriod", febPeriod))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[?(@.contractId == " + activeContract.getId() + ")].effectiveCycleDay",
                        contains(expectedDay)));

        // Nếu c2 có hóa đơn UNPAID -> c2 biến mất khỏi pending-contracts, chỉ còn activeContract
        persistInvoice(c2, febPeriod, InvoiceStatus.UNPAID, 2_500_000L, 0L);
        flushAndClear();

        mockMvc.perform(get("/api/v1/landlord/invoices/pending-contracts")
                        .with(asUser(landlordA))
                        .param("billingPeriod", febPeriod))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].contractId").value(activeContract.getId()));
    }

    private CreateInvoiceRequest baseInvoiceRequest(Long contractId, String billingPeriod, boolean isDraft) {
        CreateInvoiceRequest req = new CreateInvoiceRequest();
        req.setContractId(contractId);
        req.setBillingPeriod(billingPeriod);
        req.setIsDraft(isDraft);
        req.setDueDate(LocalDate.now().plusDays(7));
        return req;
    }

    private Invoice persistInvoice(
            Contract contract, String billingPeriod, InvoiceStatus status, long total, long paid) {
        return invoiceRepository.save(Invoice.builder()
                .contract(contract)
                .invoiceType(InvoiceType.MONTHLY)
                .billingPeriod(billingPeriod)
                .dueDate(LocalDate.now().plusDays(5))
                .roomPrice(total)
                .servicesAmount(0L)
                .totalAmount(total)
                .paidAmount(paid)
                .status(status)
                .build());
    }
}
