package com.doan.core.business.controller;

import com.doan.core.business.dto.auth.ChangePasswordRequest;
import com.doan.core.business.dto.auth.LoginRequest;
import com.doan.core.business.dto.auth.RefreshTokenRequest;
import com.doan.core.business.dto.building.BuildingRequest;
import com.doan.core.business.dto.chat.SendMessageRequest;
import com.doan.core.business.dto.chat.StartConversationRequest;
import com.doan.core.business.dto.complaint.ComplaintHandleRequest;
import com.doan.core.business.dto.complaint.TenantComplaintRequest;
import com.doan.core.business.dto.contract.*;
import com.doan.core.business.dto.invoice.*;
import com.doan.core.business.dto.report.CreateReportRequest;
import com.doan.core.business.dto.report.EnforceReportRequest;
import com.doan.core.business.dto.room.PublicRoomSearchRequest;
import com.doan.core.business.dto.room.RoomRequest;
import com.doan.core.business.dto.roommate.RoommateApplicationRequest;
import com.doan.core.business.dto.roommate.RoommatePostRequest;
import com.doan.core.business.dto.service.UtilityServiceRequest;
import com.doan.core.business.dto.tenant.TenantRequest;
import com.doan.core.business.dto.user.ToggleLockUserRequest;
import com.doan.core.business.dto.user.UpdateProfileRequest;
import com.doan.core.business.entity.*;
import com.doan.core.business.enums.*;
import com.doan.core.business.repository.LandlordVerificationRepository;
import com.doan.core.business.scheduler.InvoiceOverdueScheduler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class UserBehaviorChaosApiTest extends ContractInvoiceApiTestSupport {

        private static final DateTimeFormatter PERIOD_FMT = DateTimeFormatter.ofPattern("MM/yyyy");
        private static final int HANOI_PROVINCE_ID = 1;
        private static final int BA_DINH_WARD_ID = 4;

        @Autowired
        private PasswordEncoder passwordEncoder;

        @Autowired
        private LandlordVerificationRepository verificationRepository;

        @Autowired
        private InvoiceOverdueScheduler invoiceOverdueScheduler;

        private User admin;
        private User landlordA;
        private User tenantUser1;
        private User tenantUser2;
        private User outsiderUser;

        @BeforeEach
        void setUp() {
                admin = persistUserWithUniquePhone(Role.ROLE_ADMIN, "Quản trị viên", 70);
                landlordA = persistUserWithUniquePhone(Role.ROLE_LANDLORD, "Chủ trọ A", 71);
                tenantUser1 = persistUserWithUniquePhone(Role.ROLE_TENANT, "Người thuê 1", 72);
                tenantUser2 = persistUserWithUniquePhone(Role.ROLE_TENANT, "Người thuê 2", 73);
                outsiderUser = persistUserWithUniquePhone(Role.ROLE_TENANT, "Người ngoài", 74);
        }

        // ==================== API HELPERS ====================

        private Long apiCreateBuilding(String name) throws Exception {
                BuildingRequest req = new BuildingRequest();
                req.setName(name);
                req.setProvinceId(HANOI_PROVINCE_ID);
                req.setWardId(BA_DINH_WARD_ID);
                req.setAddressDetail("Số 15 Đội Cấn, Ba Đình");
                req.setNumFloors(5);

                String json = mockMvc.perform(post("/api/v1/landlord/buildings")
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(req)))
                                .andExpect(status().isOk())
                                .andReturn().getResponse().getContentAsString();
                return objectMapper.readTree(json).get("id").asLong();
        }

        private RoomRequest roomRequest(Long buildingId, String name, List<Long> serviceIds, int maxCapacity) {
                RoomRequest req = new RoomRequest();
                req.setBuildingId(buildingId);
                req.setProvinceId(HANOI_PROVINCE_ID);
                req.setWardId(BA_DINH_WARD_ID);
                req.setAddressDetail("Số 15 Đội Cấn, Ba Đình");
                req.setName(name);
                req.setFloor(2);
                req.setArea(BigDecimal.valueOf(25.0));
                req.setListedPrice(3_000_000L);
                req.setStandardDeposit(3_000_000L);
                req.setMaxCapacity(maxCapacity);
                req.setFurnishingLevel("FULL");
                req.setDescription("Phòng sạch sẽ thoáng mát");
                req.setServiceIds(serviceIds);
                req.setIsPublic(true);
                req.setImageUrls(List.of(
                                "https://cdn.test/u1-" + uniqueSuffix() + ".jpg",
                                "https://cdn.test/u2-" + uniqueSuffix() + ".jpg",
                                "https://cdn.test/u3-" + uniqueSuffix() + ".jpg"));
                return req;
        }

        private Long apiCreateRoom(Long buildingId, String name, List<Long> serviceIds, int maxCapacity)
                        throws Exception {
                RoomRequest req = roomRequest(buildingId, name, serviceIds, maxCapacity);
                String json = mockMvc.perform(post("/api/v1/landlord/rooms")
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(req)))
                                .andExpect(status().isOk())
                                .andReturn().getResponse().getContentAsString();
                return objectMapper.readTree(json).get("id").asLong();
        }

        private Long apiCreateService(String name, String category, String unit, Long price, BillingMethod method)
                        throws Exception {
                UtilityServiceRequest req = new UtilityServiceRequest();
                req.setName(name);
                req.setCategory(category);
                req.setUnit(unit);
                req.setUnitPrice(price);
                req.setBillingMethod(method);

                String json = mockMvc.perform(post("/api/v1/landlord/services")
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(req)))
                                .andExpect(status().isOk())
                                .andReturn().getResponse().getContentAsString();
                return objectMapper.readTree(json).get("id").asLong();
        }

        private Long apiCreateTenant(String fullName, String cccdSeed) throws Exception {
                String s = uniqueSuffix();
                TenantRequest req = new TenantRequest();
                req.setFullName(fullName);
                req.setPhone("097" + String.format("%07d", Math.abs((cccdSeed + s).hashCode()) % 10_000_000));
                req.setIdCardNumber("0012" + String.format("%08d", Math.abs((cccdSeed + s).hashCode()) % 100_000_000));
                req.setGender(Gender.MALE);
                req.setHometown("Hà Nội");

                String json = mockMvc.perform(post("/api/v1/landlord/tenants")
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(req)))
                                .andExpect(status().isOk())
                                .andReturn().getResponse().getContentAsString();
                return objectMapper.readTree(json).get("id").asLong();
        }

        private ContractCreateRequest createContractPayload(
                        Long roomId, Long repId, List<Long> tenantIds, LocalDate start, LocalDate end,
                        Long rent, Long deposit, List<ContractServiceItemRequest> services) {
                ContractCreateRequest req = new ContractCreateRequest();
                req.setRoomId(roomId);
                req.setRepresentativeTenantId(repId);
                req.setTenantIds(tenantIds);
                req.setStartDate(start);
                req.setEndDate(end);
                req.setRentPrice(rent);
                req.setDepositAmount(deposit);
                req.setPaymentCycleDay(5);
                req.setServices(services);
                return req;
        }

        private Long apiCreateContract(
                        Long roomId, Long repId, List<Long> tenantIds, LocalDate start, LocalDate end,
                        Long rent, Long deposit, List<ContractServiceItemRequest> services) throws Exception {
                ContractCreateRequest req = createContractPayload(roomId, repId, tenantIds, start, end, rent, deposit,
                                services);
                String json = mockMvc.perform(post("/api/v1/landlord/contracts")
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(req)))
                                .andExpect(status().isOk())
                                .andReturn().getResponse().getContentAsString();
                return objectMapper.readTree(json).get("id").asLong();
        }

        private Long firstCsId(Long contractId) throws Exception {
                String cJson = mockMvc
                                .perform(get("/api/v1/landlord/contracts/{id}", contractId).with(asUser(landlordA)))
                                .andExpect(status().isOk())
                                .andReturn().getResponse().getContentAsString();
                return objectMapper.readTree(cJson).get("services").get(0).get("id").asLong();
        }

        // ==================== 1. LÁCH TIỀN / NHẬP SỐ ÂM / SPAM DỮ LIỆU RÁC
        // ====================

        @Test
        @DisplayName("Hành vi lách tiền: DISCOUNT/SURCHARGE amount âm, quantity âm, reason toàn khoảng trắng, thu 0đ/âm đều bị chặn 400")
        void financialTampering_NegativeAdjustmentAmountAndInvalidNumericInputs_Blocked() throws Exception {
                Long buildingId = apiCreateBuilding("Tòa Chống Gian Lận");
                Long unitSvcId = apiCreateService("Gửi xe", "PARKING", "xe", 100_000L, BillingMethod.FIXED_PER_UNIT);
                Long roomId = apiCreateRoom(buildingId, "P101", List.of(unitSvcId), 2);
                Long repId = apiCreateTenant("Khách Ngay Thẳng", "01");
                LocalDate start = LocalDate.now().withDayOfMonth(1);
                LocalDate end = start.plusMonths(5).withDayOfMonth(28);
                Long contractId = apiCreateContract(
                                roomId, repId, List.of(repId), start, end, 3_000_000L, 3_000_000L,
                                List.of(ContractServiceItemRequest.builder().serviceId(unitSvcId).build()));
                Long csUnitId = firstCsId(contractId);
                String period = start.format(PERIOD_FMT);

                // 1. Nhập DISCOUNT với amount = -5_000_000 để lén cộng thêm tiền phòng
                CreateInvoiceRequest negDiscount = new CreateInvoiceRequest();
                negDiscount.setContractId(contractId);
                negDiscount.setBillingPeriod(period);
                negDiscount.setDueDate(LocalDate.now().plusDays(5));
                negDiscount.setIsDraft(false);
                negDiscount.setAdjustments(List.of(InvoiceAdjustmentRequest.builder()
                                .type(AdjustmentType.DISCOUNT)
                                .reason("Chiêu lách cộng tiền")
                                .amount(-5_000_000L)
                                .build()));
                mockMvc.perform(post("/api/v1/landlord/invoices")
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(negDiscount)))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.code").value("400"));

                // 2. Nhập SURCHARGE với amount âm
                CreateInvoiceRequest negSurcharge = new CreateInvoiceRequest();
                negSurcharge.setContractId(contractId);
                negSurcharge.setBillingPeriod(period);
                negSurcharge.setDueDate(LocalDate.now().plusDays(5));
                negSurcharge.setIsDraft(false);
                negSurcharge.setAdjustments(List.of(InvoiceAdjustmentRequest.builder()
                                .type(AdjustmentType.SURCHARGE)
                                .reason("Phụ thu âm")
                                .amount(-100_000L)
                                .build()));
                mockMvc.perform(post("/api/v1/landlord/invoices")
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(negSurcharge)))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.code").value("400"));

                // 3. Nhập adjustment reason toàn khoảng trắng
                CreateInvoiceRequest blankReason = new CreateInvoiceRequest();
                blankReason.setContractId(contractId);
                blankReason.setBillingPeriod(period);
                blankReason.setDueDate(LocalDate.now().plusDays(5));
                blankReason.setIsDraft(false);
                blankReason.setAdjustments(List.of(InvoiceAdjustmentRequest.builder()
                                .type(AdjustmentType.SURCHARGE)
                                .reason("   ")
                                .amount(50_000L)
                                .build()));
                mockMvc.perform(post("/api/v1/landlord/invoices")
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(blankReason)))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.code").value("400"));

                // 4. Nhập quantity âm cho FIXED_PER_UNIT
                CreateInvoiceRequest negUnitQty = new CreateInvoiceRequest();
                negUnitQty.setContractId(contractId);
                negUnitQty.setBillingPeriod(period);
                negUnitQty.setDueDate(LocalDate.now().plusDays(5));
                negUnitQty.setIsDraft(false);
                negUnitQty.setItems(List.of(InvoiceItemRequest.builder()
                                .contractServiceId(csUnitId)
                                .quantity(-2)
                                .build()));
                mockMvc.perform(post("/api/v1/landlord/invoices")
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(negUnitQty)))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.code").value("400"));
        }

        // ==================== 2. SỬA NHÁP LIÊN HOÀN & CHỈNH SỬA HỢP ĐỒNG THEO LUỒNG FE
        // ====================

        @Test
        @DisplayName("Chủ trọ sửa DRAFT liên tục (chưa chốt -> 160 -> giảm 130 -> xóa về null -> publish bị chặn INV_004 -> nhập 145 -> publish thành công): giữ chuẩn previousIndex=100 & lastIndex=145")
        void draftEditedMultipleTimes_UpDownNullBeforePublish_PreservesMeterAndPublishGuards() throws Exception {
                Long buildingId = apiCreateBuilding("Tòa Sửa Nháp Liên Hoàn");
                Long elecId = apiCreateService("Điện", "ELECTRICITY", "kWh", 3500L, BillingMethod.METER_INDEX);
                Long roomId = apiCreateRoom(buildingId, "P102", List.of(elecId), 2);
                Long repId = apiCreateTenant("Khách Sửa Nháp", "02");

                LocalDate start = LocalDate.now().withDayOfMonth(1);
                Long contractId = apiCreateContract(
                                roomId, repId, List.of(repId), start, start.plusMonths(6), 3_000_000L, 3_000_000L,
                                List.of(ContractServiceItemRequest.builder().serviceId(elecId).initialIndex(100)
                                                .build()));
                Long csElecId = firstCsId(contractId);

                // 1. Tạo DRAFT chưa chốt số điện (currentIndex = null)
                CreateInvoiceRequest draftReq = new CreateInvoiceRequest();
                draftReq.setContractId(contractId);
                draftReq.setBillingPeriod(start.format(PERIOD_FMT));
                draftReq.setDueDate(LocalDate.now().plusDays(5));
                draftReq.setIsDraft(true);
                draftReq.setItems(List.of(
                                InvoiceItemRequest.builder().contractServiceId(csElecId).currentIndex(null).build()));
                Long draftId = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/invoices")
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(draftReq)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.status").value("DRAFT"))
                                .andExpect(jsonPath("$.servicesAmount").value(0))
                                .andReturn().getResponse().getContentAsString()).get("id").asLong();

                // 2. Sửa nháp lên 160 -> giảm xuống 130 -> xóa về null
                InvoiceUpdateRequest to160 = new InvoiceUpdateRequest();
                to160.setItems(List.of(
                                InvoiceItemRequest.builder().contractServiceId(csElecId).currentIndex(160).build()));
                mockMvc.perform(put("/api/v1/landlord/invoices/{id}", draftId)
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(to160)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.servicesAmount").value(60 * 3500L));

                InvoiceUpdateRequest backTo130 = new InvoiceUpdateRequest();
                backTo130.setItems(List.of(
                                InvoiceItemRequest.builder().contractServiceId(csElecId).currentIndex(130).build()));
                mockMvc.perform(put("/api/v1/landlord/invoices/{id}", draftId)
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(backTo130)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.servicesAmount").value(30 * 3500L));

                InvoiceUpdateRequest clearMeter = new InvoiceUpdateRequest();
                clearMeter.setItems(List.of(
                                InvoiceItemRequest.builder().contractServiceId(csElecId).currentIndex(null).build()));
                mockMvc.perform(put("/api/v1/landlord/invoices/{id}", draftId)
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(clearMeter)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.servicesAmount").value(0));

                flushAndClear();
                assertEquals(100, contractUtilityServiceRepository.findById(csElecId).orElseThrow().getLastIndex());

                // 3. Thử publish khi đang null -> chặn INV_004
                mockMvc.perform(put("/api/v1/landlord/invoices/{id}/publish", draftId).with(asUser(landlordA)))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.code").value("INV_004"));

                // 4. Nhập số cuối 145 rồi publish -> UNPAID & lastIndex = 145
                InvoiceUpdateRequest to145 = new InvoiceUpdateRequest();
                to145.setItems(List.of(
                                InvoiceItemRequest.builder().contractServiceId(csElecId).currentIndex(145).build()));
                mockMvc.perform(put("/api/v1/landlord/invoices/{id}", draftId)
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(to145)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.servicesAmount").value(45 * 3500L));

                mockMvc.perform(put("/api/v1/landlord/invoices/{id}/publish", draftId).with(asUser(landlordA)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.status").value("UNPAID"));
                flushAndClear();
                assertEquals(145, contractUtilityServiceRepository.findById(csElecId).orElseThrow().getLastIndex());
        }

        @Test
        @DisplayName("[Hướng B] Hóa đơn 0đ khi publish giữ UNPAID -> xác nhận thanh toán 0đ chuyển PAID -> amend thông suốt")
        void zeroDongPublish_StaysUnpaidUntilConfirmedWithZeroPayment() throws Exception {
                Long buildingId = apiCreateBuilding("Tòa Không Deadlock 0đ");
                Long roomId = apiCreateRoom(buildingId, "P102Z", List.of(), 2);
                Long repId = apiCreateTenant("Khách 0đ", "02z");

                LocalDate start = LocalDate.now().minusMonths(1).withDayOfMonth(1);
                LocalDate end = LocalDate.now().plusMonths(6).withDayOfMonth(28);
                Long v1Id = apiCreateContract(
                                roomId, repId, List.of(repId), start, end, 3_000_000L, 3_000_000L, List.of());

                CreateInvoiceRequest zeroDraft = new CreateInvoiceRequest();
                zeroDraft.setContractId(v1Id);
                zeroDraft.setBillingPeriod(YearMonth.from(start).format(PERIOD_FMT));
                zeroDraft.setDueDate(LocalDate.now().plusDays(5));
                zeroDraft.setIsDraft(true);
                zeroDraft.setAdjustments(List.of(InvoiceAdjustmentRequest.builder()
                                .type(AdjustmentType.DISCOUNT)
                                .reason("Miễn phí tháng đầu")
                                .amount(5_000_000L)
                                .build()));
                Long zeroInvId = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/invoices")
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(zeroDraft)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.totalAmount").value(0))
                                .andReturn().getResponse().getContentAsString()).get("id").asLong();

                mockMvc.perform(put("/api/v1/landlord/invoices/{id}/publish", zeroInvId).with(asUser(landlordA)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.status").value("UNPAID"));

                InvoicePaymentRequest zeroPay = new InvoicePaymentRequest();
                zeroPay.setPaymentAmount(0L);
                zeroPay.setPaymentNote("Xác nhận tất toán hóa đơn 0đ");
                mockMvc.perform(post("/api/v1/landlord/invoices/{id}/payment", zeroInvId)
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(zeroPay)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.status").value("PAID"))
                                .andExpect(jsonPath("$.paidAt").isNotEmpty());

                ContractAmendRequest amendReq = ContractAmendRequest.builder()
                                .startDate(start)
                                .endDate(end.plusMonths(2))
                                .rentPrice(3_200_000L)
                                .amendmentReason("Sang tháng 2 tính giá mới")
                                .build();
                mockMvc.perform(post("/api/v1/landlord/contracts/{id}/amend", v1Id)
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(amendReq)))
                                .andExpect(status().isOk());
        }

        @Test
        @DisplayName("[Cách 2] Sửa PARTIALLY_PAID giảm tổng bằng paidAmount vẫn giữ trạng thái -> xác nhận thanh toán 0đ chuyển PAID -> terminate thông suốt")
        void partiallyPaidEditedDownToPaidAmount_ConfirmedWithZeroPaymentAndAllowsTerminate() throws Exception {
                Long buildingId = apiCreateBuilding("Tòa Giảm Bằng Paid");
                Long roomId = apiCreateRoom(buildingId, "P102P", List.of(), 2);
                Long repId = apiCreateTenant("Khách Giảm Paid", "02p");

                LocalDate start = LocalDate.now().withDayOfMonth(1);
                LocalDate end = start.plusMonths(6).withDayOfMonth(28);
                Long contractId = apiCreateContract(
                                roomId, repId, List.of(repId), start, end, 3_200_000L, 3_000_000L, List.of());

                CreateInvoiceRequest currReq = new CreateInvoiceRequest();
                currReq.setContractId(contractId);
                currReq.setBillingPeriod(YearMonth.now().format(PERIOD_FMT));
                currReq.setDueDate(LocalDate.now().plusDays(5));
                currReq.setIsDraft(false);
                Long invId = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/invoices")
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(currReq)))
                                .andExpect(status().isOk())
                                .andReturn().getResponse().getContentAsString()).get("id").asLong();

                InvoicePaymentRequest partPay = new InvoicePaymentRequest();
                partPay.setPaymentAmount(2_000_000L);
                mockMvc.perform(post("/api/v1/landlord/invoices/{id}/payment", invId)
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(partPay)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.status").value("PARTIALLY_PAID"));

                InvoiceUpdateRequest discountToPaid = new InvoiceUpdateRequest();
                discountToPaid.setAdjustments(List.of(InvoiceAdjustmentRequest.builder()
                                .type(AdjustmentType.DISCOUNT)
                                .reason("Giảm đúng phần còn lại")
                                .amount(1_200_000L)
                                .build()));
                mockMvc.perform(put("/api/v1/landlord/invoices/{id}", invId)
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(discountToPaid)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.totalAmount").value(2_000_000))
                                .andExpect(jsonPath("$.paidAmount").value(2_000_000))
                                .andExpect(jsonPath("$.remainingAmount").value(0))
                                .andExpect(jsonPath("$.status").value("PARTIALLY_PAID"));

                InvoicePaymentRequest zeroConfirm = new InvoicePaymentRequest();
                zeroConfirm.setPaymentAmount(0L);
                mockMvc.perform(post("/api/v1/landlord/invoices/{id}/payment", invId)
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(zeroConfirm)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.status").value("PAID"));

                ContractTerminateRequest termReq = new ContractTerminateRequest();
                termReq.setAlreadyRefunded(true);
                mockMvc.perform(post("/api/v1/landlord/contracts/{id}/terminate", contractId)
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(termReq)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.status").value("REFUND"));
        }

        @Test
        @DisplayName("[Chaotic] Hóa đơn PARTIALLY_PAID (đã thu 1 triệu): chặn bấm Hủy để tránh bốc hơi tiền đã thu")
        void cancelPartiallyPaidInvoice_Blocked() throws Exception {
                Long buildingId = apiCreateBuilding("Tòa Chống Hủy Nợ");
                Long roomId = apiCreateRoom(buildingId, "P103C", List.of(), 2);
                Long repId = apiCreateTenant("Khách Đóng 1 Phần", "03c");

                LocalDate start = LocalDate.now().withDayOfMonth(1);
                Long contractId = apiCreateContract(
                                roomId, repId, List.of(repId), start, start.plusMonths(5), 3_000_000L, 3_000_000L,
                                List.of());

                CreateInvoiceRequest req = new CreateInvoiceRequest();
                req.setContractId(contractId);
                req.setBillingPeriod(start.format(PERIOD_FMT));
                req.setDueDate(LocalDate.now().plusDays(5));
                req.setIsDraft(false);
                Long invId = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/invoices")
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(req)))
                                .andExpect(status().isOk())
                                .andReturn().getResponse().getContentAsString()).get("id").asLong();

                InvoicePaymentRequest payReq = new InvoicePaymentRequest();
                payReq.setPaymentAmount(1_000_000L);
                mockMvc.perform(post("/api/v1/landlord/invoices/{id}/payment", invId)
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(payReq)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.status").value("PARTIALLY_PAID"));

                mockMvc.perform(post("/api/v1/landlord/invoices/{id}/cancel", invId)
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"cancelReason\":\"Muốn hủy dù khách đã trả 1tr\"}"))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.code").value("400"));
        }

        @Test
        @DisplayName("[Cách 2a] Tháng 1 (100->200) -> Tháng 2 (200->250): chặn mọi sửa đổi trên Tháng 1 & chặn lập lùi; hủy Tháng 2 xong thì sửa lại được Tháng 1")
        void retroactiveMeterEditing_LaterInvoiceLocksOldInvoiceUntilCancelled() throws Exception {
                Long buildingId = apiCreateBuilding("Tòa Công Tơ Liên Hoàn");
                Long elecId = apiCreateService("Điện", "ELECTRICITY", "kWh", 3500L, BillingMethod.METER_INDEX);
                Long roomId = apiCreateRoom(buildingId, "P104M", List.of(elecId), 2);
                Long repId = apiCreateTenant("Khách Điện", "04m");

                LocalDate start = LocalDate.now().minusMonths(1).withDayOfMonth(1);
                LocalDate end = LocalDate.now().plusMonths(6).withDayOfMonth(28);
                Long contractId = apiCreateContract(
                                roomId, repId, List.of(repId), start, end, 3_000_000L, 3_000_000L,
                                List.of(ContractServiceItemRequest.builder().serviceId(elecId).initialIndex(100)
                                                .build()));
                Long csElecId = firstCsId(contractId);

                CreateInvoiceRequest m1Req = new CreateInvoiceRequest();
                m1Req.setContractId(contractId);
                m1Req.setBillingPeriod(YearMonth.from(start).format(PERIOD_FMT));
                m1Req.setDueDate(LocalDate.now().plusDays(5));
                m1Req.setIsDraft(false);
                m1Req.setItems(List.of(
                                InvoiceItemRequest.builder().contractServiceId(csElecId).currentIndex(200).build()));
                Long m1Id = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/invoices")
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(m1Req)))
                                .andExpect(status().isOk())
                                .andReturn().getResponse().getContentAsString()).get("id").asLong();

                CreateInvoiceRequest m2Req = new CreateInvoiceRequest();
                m2Req.setContractId(contractId);
                m2Req.setBillingPeriod(YearMonth.now().format(PERIOD_FMT));
                m2Req.setDueDate(LocalDate.now().plusDays(5));
                m2Req.setIsDraft(false);
                m2Req.setItems(List.of(
                                InvoiceItemRequest.builder().contractServiceId(csElecId).currentIndex(250).build()));
                Long m2Id = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/invoices")
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(m2Req)))
                                .andExpect(status().isOk())
                                .andReturn().getResponse().getContentAsString()).get("id").asLong();
                flushAndClear();
                assertEquals(250, contractUtilityServiceRepository.findById(csElecId).orElseThrow().getLastIndex());

                // Đã có Tháng 2 -> chặn sửa Tháng 1 (kể cả ghi chú hay số điện) -> 400 &
                // lastIndex giữ nguyên 250
                InvoiceUpdateRequest updateNoteOnly = new InvoiceUpdateRequest();
                updateNoteOnly.setNote("Sửa ghi chú tháng 1");
                updateNoteOnly.setItems(List.of(
                                InvoiceItemRequest.builder().contractServiceId(csElecId).currentIndex(200).build()));
                mockMvc.perform(put("/api/v1/landlord/invoices/{id}", m1Id)
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(updateNoteOnly)))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.code").value("400"));
                flushAndClear();
                assertEquals(250, contractUtilityServiceRepository.findById(csElecId).orElseThrow().getLastIndex());

                // Hủy Tháng 2 -> lastIndex lùi về 200 -> bây giờ cho phép sửa lại Tháng 1 thành
                // 230
                mockMvc.perform(post("/api/v1/landlord/invoices/{id}/cancel", m2Id)
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"cancelReason\":\"Hủy tháng 2 để sửa tháng 1\"}"))
                                .andExpect(status().isOk());
                flushAndClear();
                assertEquals(200, contractUtilityServiceRepository.findById(csElecId).orElseThrow().getLastIndex());

                InvoiceUpdateRequest fixM1Meter = new InvoiceUpdateRequest();
                fixM1Meter.setItems(List.of(
                                InvoiceItemRequest.builder().contractServiceId(csElecId).currentIndex(230).build()));
                mockMvc.perform(put("/api/v1/landlord/invoices/{id}", m1Id)
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(fixM1Meter)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.servicesAmount").value(130 * 3500L));
                flushAndClear();
                assertEquals(230, contractUtilityServiceRepository.findById(csElecId).orElseThrow().getLastIndex());
        }

        @Test
        @DisplayName("[Cách 2a] Đã lập Tháng N rồi thì không được lập lùi về Tháng N-1 (chặn lập ngược kỳ)")
        void createInvoice_BackdatedPeriodWhenLaterPeriodExists_Blocked() throws Exception {
                Long buildingId = apiCreateBuilding("Tòa Chặn Lập Ngược Kỳ");
                Long elecId = apiCreateService("Điện", "ELECTRICITY", "kWh", 3500L, BillingMethod.METER_INDEX);
                Long roomId = apiCreateRoom(buildingId, "P105M", List.of(elecId), 2);
                Long repId = apiCreateTenant("Khách Lập Ngược", "05m");

                LocalDate start = LocalDate.now().minusMonths(2).withDayOfMonth(1);
                LocalDate end = LocalDate.now().plusMonths(6).withDayOfMonth(28);
                Long contractId = apiCreateContract(
                                roomId, repId, List.of(repId), start, end, 3_000_000L, 3_000_000L,
                                List.of(ContractServiceItemRequest.builder().serviceId(elecId).initialIndex(100)
                                                .build()));
                Long csElecId = firstCsId(contractId);

                CreateInvoiceRequest currReq = new CreateInvoiceRequest();
                currReq.setContractId(contractId);
                currReq.setBillingPeriod(YearMonth.now().format(PERIOD_FMT));
                currReq.setDueDate(LocalDate.now().plusDays(5));
                currReq.setIsDraft(false);
                currReq.setItems(List.of(
                                InvoiceItemRequest.builder().contractServiceId(csElecId).currentIndex(200).build()));
                mockMvc.perform(post("/api/v1/landlord/invoices")
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(currReq)))
                                .andExpect(status().isOk());

                CreateInvoiceRequest backdateReq = new CreateInvoiceRequest();
                backdateReq.setContractId(contractId);
                backdateReq.setBillingPeriod(YearMonth.now().minusMonths(1).format(PERIOD_FMT));
                backdateReq.setDueDate(LocalDate.now().plusDays(5));
                backdateReq.setIsDraft(false);
                backdateReq.setItems(List.of(
                                InvoiceItemRequest.builder().contractServiceId(csElecId).currentIndex(220).build()));
                mockMvc.perform(post("/api/v1/landlord/invoices")
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(backdateReq)))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.code").value("400"));
        }

        // ==================== 3. AMEND CONTRACT THEO ĐÚNG PAYLOAD FE (XÓA + SỬA + THÊM
        // MỚI DỊCH VỤ) ====================

        @Test
        @DisplayName("Amend hợp đồng theo đúng payload FE AmendContractModal: bỏ dịch vụ cũ, giữ+sửa giá/chỉ số 1 dịch vụ cũ, thêm 1 dịch vụ mới -> bản v2 lấy đúng danh sách FE gửi")
        void amendContract_MatchesFrontendPayload_ReplaceKeepAndAddServices() throws Exception {
                Long buildingId = apiCreateBuilding("Tòa Amend FE");
                Long elecId = apiCreateService("Điện", "ELECTRICITY", "kWh", 3500L, BillingMethod.METER_INDEX);
                Long oldWifiId = apiCreateService("Wifi Cũ", "INTERNET", "phòng", 100_000L,
                                BillingMethod.FIXED_PER_ROOM);
                Long newParkingId = apiCreateService("Gửi xe Mới", "PARKING", "xe", 150_000L,
                                BillingMethod.FIXED_PER_UNIT);
                Long roomId = apiCreateRoom(buildingId, "P103", List.of(elecId, oldWifiId), 2);
                Long repId = apiCreateTenant("Khách Amend FE", "03");

                LocalDate start = LocalDate.now().minusMonths(1).withDayOfMonth(1);
                LocalDate end = LocalDate.now().plusMonths(5).withDayOfMonth(28);
                Long v1Id = apiCreateContract(
                                roomId, repId, List.of(repId), start, end, 3_000_000L, 3_000_000L,
                                List.of(
                                                ContractServiceItemRequest.builder().serviceId(elecId).initialIndex(100)
                                                                .build(),
                                                ContractServiceItemRequest.builder().serviceId(oldWifiId).build()));

                String v1Json = mockMvc.perform(get("/api/v1/landlord/contracts/{id}", v1Id).with(asUser(landlordA)))
                                .andExpect(status().isOk())
                                .andReturn().getResponse().getContentAsString();
                Long csElecId = null;
                for (var node : objectMapper.readTree(v1Json).get("services")) {
                        if (node.get("serviceId").asLong() == elecId) {
                                csElecId = node.get("id").asLong();
                        }
                }
                assertNotNull(csElecId);

                // FE gửi danh sách services mới: giữ điện (đổi giá 4000, chỉ số 125), bỏ
                // oldWifi, thêm newParking
                ContractAmendRequest feAmend = ContractAmendRequest.builder()
                                .startDate(start)
                                .endDate(end.plusMonths(3))
                                .rentPrice(3_400_000L)
                                .termsAndConditions("<p>Điều khoản mới</p>")
                                .amendmentReason("Đổi wifi sang gửi xe & cập nhật giá điện")
                                .services(List.of(
                                                ContractServiceItemRequest.builder()
                                                                .serviceId(elecId)
                                                                .appliedUnitPrice(4000L)
                                                                .initialIndex(125)
                                                                .build(),
                                                ContractServiceItemRequest.builder()
                                                                .serviceId(newParkingId)
                                                                .appliedUnitPrice(180_000L)
                                                                .build()))
                                .build();

                mockMvc.perform(post("/api/v1/landlord/contracts/{id}/amend", v1Id)
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(feAmend)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.version").value(2))
                                .andExpect(jsonPath("$.services", hasSize(2)))
                                .andExpect(jsonPath("$.services[0].serviceId").value(elecId))
                                .andExpect(jsonPath("$.services[0].appliedUnitPrice").value(4000))
                                .andExpect(jsonPath("$.services[0].lastIndex").value(125))
                                .andExpect(jsonPath("$.services[1].serviceId").value(newParkingId))
                                .andExpect(jsonPath("$.services[1].appliedUnitPrice").value(180_000));
        }

        // ==================== 5. THUÊ - THANH LÝ NỢ CỌC - THUÊ LẠI TRONG CÙNG 1 THÁNG
        // ====================

        @Test
        @DisplayName("Thuê - trả phòng còn nợ tiền thanh lý - ký lại đúng phòng & đúng khách trong CÙNG 1 THÁNG: HĐ2 vẫn lập hóa đơn trùng kỳ tháng đó được, đồng thời vẫn thu nốt nợ thanh lý HĐ1")
        void sameMonthTerminateWithDebtAndReRentSameRoomSameTenant_BothWorkCleanly() throws Exception {
                Long buildingId = apiCreateBuilding("Tòa Quay Vòng Tháng");
                Long roomId = apiCreateRoom(buildingId, "P106", List.of(), 2);
                Long repId = apiCreateTenant("Khách Quay Lại", "06");

                Tenant t = tenantRepository.findById(repId).orElseThrow();
                t.setUser(tenantUser1);
                t.setLinkStatus(TenantLinkStatus.LINKED);
                tenantRepository.save(t);
                flushAndClear();

                LocalDate today = LocalDate.now();
                String sameMonth = today.format(PERIOD_FMT);

                // HĐ1: lập hóa đơn tháng hiện tại & thanh toán đủ
                Long c1Id = apiCreateContract(
                                roomId, repId, List.of(repId), today.withDayOfMonth(1),
                                today.plusMonths(3).withDayOfMonth(28),
                                3_000_000L, 2_000_000L, List.of());

                CreateInvoiceRequest inv1Req = new CreateInvoiceRequest();
                inv1Req.setContractId(c1Id);
                inv1Req.setBillingPeriod(sameMonth);
                inv1Req.setDueDate(today.plusDays(5));
                inv1Req.setIsDraft(false);
                Long inv1Id = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/invoices")
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(inv1Req)))
                                .andExpect(status().isOk())
                                .andReturn().getResponse().getContentAsString()).get("id").asLong();

                InvoicePaymentRequest pay1 = new InvoicePaymentRequest();
                pay1.setPaymentAmount(3_000_000L);
                mockMvc.perform(post("/api/v1/landlord/invoices/{id}/payment", inv1Id)
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(pay1)))
                                .andExpect(status().isOk());

                // Thanh lý HĐ1 với phụ thu 3.5M (vượt cọc 2M -> PARTIALLY_PAID nợ 1.5M)
                ContractTerminateRequest term1 = new ContractTerminateRequest();
                term1.setAdjustments(List.of(InvoiceAdjustmentRequest.builder()
                                .type(AdjustmentType.SURCHARGE)
                                .reason("Đền bù điều hòa")
                                .amount(3_500_000L)
                                .build()));
                term1.setNote("Trả phòng còn thiếu 1.5tr");
                Long termInvId = objectMapper.readTree(mockMvc
                                .perform(post("/api/v1/landlord/contracts/{id}/terminate", c1Id)
                                                .with(asUser(landlordA))
                                                .contentType(MediaType.APPLICATION_JSON)
                                                .content(objectMapper.writeValueAsString(term1)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.status").value("PARTIALLY_PAID"))
                                .andExpect(jsonPath("$.remainingAmount").value(1_500_000))
                                .andReturn().getResponse().getContentAsString()).get("id").asLong();

                // Ngay trong CÙNG tháng đó: ký HĐ2 cho đúng phòng & đúng khách cũ, lập hóa đơn
                // cùng kỳ MM/yyyy -> phải 200!
                Long c2Id = apiCreateContract(
                                roomId, repId, List.of(repId), today, today.plusMonths(6),
                                3_200_000L, 3_200_000L, List.of());

                CreateInvoiceRequest inv2Req = new CreateInvoiceRequest();
                inv2Req.setContractId(c2Id);
                inv2Req.setBillingPeriod(sameMonth);
                inv2Req.setDueDate(today.plusDays(5));
                inv2Req.setIsDraft(false);
                mockMvc.perform(post("/api/v1/landlord/invoices")
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(inv2Req)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.status").value("UNPAID"));

                // Khách cũ vẫn bấm "đã chuyển khoản" & chủ trọ vẫn thu nốt 1.5M cho hóa đơn
                // thanh lý HĐ1!
                mockMvc.perform(post("/api/v1/tenant/invoices/{id}/confirm-transferred", termInvId)
                                .with(asUser(tenantUser1)))
                                .andExpect(status().isOk());

                InvoicePaymentRequest settleDebt = new InvoicePaymentRequest();
                settleDebt.setPaymentAmount(1_500_000L);
                settleDebt.setPaymentNote("Khách chuyển nốt 1.5tr đền bù");
                mockMvc.perform(post("/api/v1/landlord/invoices/{id}/payment", termInvId)
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(settleDebt)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.status").value("PAID"))
                                .andExpect(jsonPath("$.note").value("Trả phòng còn thiếu 1.5tr"))
                                .andExpect(jsonPath("$.paymentNote").value("Khách chuyển nốt 1.5tr đền bù"));
        }

        // ==================== 6. KỲ CƯỚC RÁC & HỢP ĐỒNG NGẮN HẠN VẮT QUA GIAO THÁNG
        // ====================

        @Test
        @DisplayName("Hợp đồng 2 ngày vắt qua giao tháng (cuối tháng N -> ngày 01 tháng N+1): lập được cả 2 tháng giao nhau, chặn tháng trước/sau & định dạng billingPeriod rác")
        void shortTwoDayCrossMonthContract_AndWeirdBillingPeriodStrings() throws Exception {
                Long buildingId = apiCreateBuilding("Tòa Ngắn Hạn");
                Long roomId = apiCreateRoom(buildingId, "P107", List.of(), 2);
                Long repId = apiCreateTenant("Khách 2 Ngày", "07");

                YearMonth ym = YearMonth.now();
                LocalDate start = ym.atEndOfMonth();
                LocalDate end = ym.plusMonths(1).atDay(1);

                Long contractId = apiCreateContract(roomId, repId, List.of(repId), start, end, 1_000_000L, 0L,
                                List.of());

                // Đúng 2 tháng giao nhau -> hợp lệ
                CreateInvoiceRequest curInv = new CreateInvoiceRequest();
                curInv.setContractId(contractId);
                curInv.setBillingPeriod(ym.format(PERIOD_FMT));
                curInv.setIsDraft(true);
                mockMvc.perform(post("/api/v1/landlord/invoices")
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(curInv)))
                                .andExpect(status().isOk());

                CreateInvoiceRequest nextInv = new CreateInvoiceRequest();
                nextInv.setContractId(contractId);
                nextInv.setBillingPeriod(ym.plusMonths(1).format(PERIOD_FMT));
                nextInv.setIsDraft(true);
                mockMvc.perform(post("/api/v1/landlord/invoices")
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(nextInv)))
                                .andExpect(status().isOk());

                // Các tháng ngoài [endOfMonth .. day 1 nextMonth] và chuỗi MM/yyyy rác -> 400
                for (String badPeriod : List.of(
                                ym.minusMonths(1).format(PERIOD_FMT),
                                ym.plusMonths(2).format(PERIOD_FMT),
                                "13/2026", "00/2026", "2026-12", "1/2026", "ab/cdef")) {
                        CreateInvoiceRequest badReq = new CreateInvoiceRequest();
                        badReq.setContractId(contractId);
                        badReq.setBillingPeriod(badPeriod);
                        badReq.setIsDraft(true);
                        mockMvc.perform(post("/api/v1/landlord/invoices")
                                        .with(asUser(landlordA))
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(objectMapper.writeValueAsString(badReq)))
                                        .andExpect(status().isBadRequest());
                }
        }

        // ==================== 7. RÀNG BUỘC INPUT HỢP ĐỒNG, ĐẠI DIỆN KHÔNG Ở, VƯỢT MAX
        // CAPACITY ====================

        @Test
        @DisplayName("Tạo hợp đồng với tenantIds rỗng hoặc serviceId=null bị chặn 400; dùng serviceId không thuộc chủ trọ bị chặn SRV_001")
        void invalidContractServiceAndEmptyTenantIds_Blocked() throws Exception {
                Long buildingId = apiCreateBuilding("Tòa Validate Hợp Đồng");
                Long roomId = apiCreateRoom(buildingId, "P108", List.of(), 2);
                Long repId = apiCreateTenant("Khách Chính", "08");

                LocalDate start = LocalDate.now();
                LocalDate end = start.plusMonths(6);

                // tenantIds rỗng [] -> 400
                ContractCreateRequest emptyTenants = createContractPayload(
                                roomId, repId, List.of(), start, end, 3_000_000L, 3_000_000L, List.of());
                mockMvc.perform(post("/api/v1/landlord/contracts")
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(emptyTenants)))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.code").value("400"));

                // serviceId = null vi phạm @NotNull -> 400
                ContractCreateRequest nullSvcId = createContractPayload(
                                roomId, repId, List.of(repId), start, end, 3_000_000L, 3_000_000L,
                                List.of(ContractServiceItemRequest.builder().serviceId(null).initialIndex(0).build()));
                mockMvc.perform(post("/api/v1/landlord/contracts")
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(nullSvcId)))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.code").value("400"));
        }

        @Test
        @DisplayName("Đại diện ký hộ (không nằm trong tenantIds), gửi trùng lặp tenantIds=[m1,m1,m2,m2], vượt maxCapacity=1 -> deduplicate đúng & tính FIXED_PER_PERSON đúng 2 người; gỡ/thêm lại liên tục OK")
        void nonResidentRepresentative_DeduplicatesTenantIds_AllowsExceedingMaxCapacity_AndReAddCycle()
                        throws Exception {
                Long buildingId = apiCreateBuilding("Tòa Ký Hộ");
                Long waterId = apiCreateService("Nước Đầu Người", "WATER", "người", 100_000L,
                                BillingMethod.FIXED_PER_PERSON);
                Long roomId = apiCreateRoom(buildingId, "P109", List.of(waterId), 1); // maxCapacity = 1

                Long parentRepId = apiCreateTenant("Phụ Huynh Ký Hộ", "09");
                Long child1Id = apiCreateTenant("Sinh Viên 1", "10");
                Long child2Id = apiCreateTenant("Sinh Viên 2", "11");
                Long child3Id = apiCreateTenant("Sinh Viên 3", "12");

                Tenant parent = tenantRepository.findById(parentRepId).orElseThrow();
                parent.setUser(tenantUser1);
                parent.setLinkStatus(TenantLinkStatus.LINKED);
                tenantRepository.save(parent);
                flushAndClear();

                LocalDate start = LocalDate.now().withDayOfMonth(1);
                Long contractId = apiCreateContract(
                                roomId, parentRepId,
                                List.of(child1Id, child1Id, child2Id, child2Id), // gửi đúp & không chứa parentRepId,
                                                                                 // vượt maxCapacity=1
                                start, start.plusMonths(6), 3_000_000L, 3_000_000L,
                                List.of(ContractServiceItemRequest.builder().serviceId(waterId).build()));
                Long csWaterId = firstCsId(contractId);

                // Người thực ở = 2 (child1, child2); parentRep vẫn xem được hợp đồng & không bị
                // gỡ khỏi hợp đồng
                mockMvc.perform(get("/api/v1/landlord/contracts/{id}", contractId).with(asUser(landlordA)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.room.currentOccupancy").value(2))
                                .andExpect(jsonPath("$.tenants", hasSize(3)));

                mockMvc.perform(get("/api/v1/tenant/contracts").with(asUser(tenantUser1)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.items", hasSize(1)));

                // Hóa đơn FIXED_PER_PERSON (quantity = null) chỉ tính 2 người thực ở = 200_000đ
                // (không tính parentRep!)
                CreateInvoiceRequest invReq = new CreateInvoiceRequest();
                invReq.setContractId(contractId);
                invReq.setBillingPeriod(start.format(PERIOD_FMT));
                invReq.setIsDraft(true);
                invReq.setItems(List
                                .of(InvoiceItemRequest.builder().contractServiceId(csWaterId).quantity(null).build()));
                mockMvc.perform(post("/api/v1/landlord/invoices")
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(invReq)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.servicesAmount").value(200_000));

                // Thêm thành viên thứ 3 vượt maxCapacity -> OK; gỡ ra -> thêm lại -> OK
                mockMvc.perform(post("/api/v1/landlord/contracts/{cid}/tenants/{tid}", contractId, child3Id)
                                .with(asUser(landlordA)))
                                .andExpect(status().isOk());
                mockMvc.perform(delete("/api/v1/landlord/contracts/{cid}/tenants/{tid}", contractId, child3Id)
                                .with(asUser(landlordA)))
                                .andExpect(status().isOk());
                mockMvc.perform(post("/api/v1/landlord/contracts/{cid}/tenants/{tid}", contractId, child3Id)
                                .with(asUser(landlordA)))
                                .andExpect(status().isOk());

                // Đại diện ký hộ dù isResident=false vẫn KHÔNG được gỡ khỏi hợp đồng -> TNT_003
                mockMvc.perform(delete("/api/v1/landlord/contracts/{cid}/tenants/{tid}", contractId, parentRepId)
                                .with(asUser(landlordA)))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.code").value("TNT_003"));
        }

        // ==================== 8. MỘT KHÁCH Ở ĐỒNG THỜI 2 PHÒNG ====================

        @Test
        @DisplayName("1 khách tham gia 2 hợp đồng hiệu lực: gỡ không truyền contractId bị chặn vì mơ hồ; truyền rõ contractId chỉ gỡ đúng hợp đồng đó")
        void oneTenantInTwoActiveContracts_AmbiguousRemoveBlocked_TargetedRemoveWorks() throws Exception {
                Long buildingId = apiCreateBuilding("Tòa Đa Hợp Đồng");
                Long r1 = apiCreateRoom(buildingId, "P201", List.of(), 2);
                Long r2 = apiCreateRoom(buildingId, "P202", List.of(), 2);

                Long rep1 = apiCreateTenant("Đại Diện P201", "13");
                Long rep2 = apiCreateTenant("Đại Diện P202", "14");
                Long sharedMember = apiCreateTenant("Khách Ở 2 Phòng", "15");

                LocalDate start = LocalDate.now();
                Long c1 = apiCreateContract(r1, rep1, List.of(rep1, sharedMember), start, start.plusMonths(6),
                                3_000_000L, 0L, List.of());
                Long c2 = apiCreateContract(r2, rep2, List.of(rep2, sharedMember), start, start.plusMonths(6),
                                3_000_000L, 0L, List.of());

                // Truyền rõ c1 -> gỡ khỏi c1 thành công 200
                mockMvc.perform(delete("/api/v1/landlord/contracts/{cid}/tenants/{tid}", c1, sharedMember)
                                .with(asUser(landlordA)))
                                .andExpect(status().isOk());

                // Vẫn đang ở c2 -> vẫn không cho xóa hồ sơ sharedMember
                mockMvc.perform(delete("/api/v1/landlord/tenants/{id}", sharedMember).with(asUser(landlordA)))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.code").value("400"));

                // Gỡ nốt khỏi c2 -> xóa được hồ sơ sharedMember!
                mockMvc.perform(delete("/api/v1/landlord/contracts/{cid}/tenants/{tid}", c2, sharedMember)
                                .with(asUser(landlordA)))
                                .andExpect(status().isOk());

                mockMvc.perform(delete("/api/v1/landlord/tenants/{id}", sharedMember).with(asUser(landlordA)))
                                .andExpect(status().isOk());
        }

        // ==================== 9. CHIÊU RÚT VÁN QUA SÔNG & SỬA BẢNG GIÁ/THÔNG TIN CHÉO
        // ====================

        @Test
        @DisplayName("Chiêu rút ván: phòng đang có hợp đồng ACTIVE không được chuyển sang buildingId=null hay tòa khác; đổi BillingMethod bảng giá gốc không ảnh hưởng snapshot hợp đồng; sửa tên/CCCD khách cập nhật sạch")
        void crossModuleEvasion_MoveBuildingBlocked_BillingMethodChangeIsolated_CccdCollisionBlocked()
                        throws Exception {
                Long buildingA = apiCreateBuilding("Tòa A");
                Long buildingB = apiCreateBuilding("Tòa B");
                Long elecId = apiCreateService("Điện Công Tơ", "ELECTRICITY", "kWh", 3500L, BillingMethod.METER_INDEX);
                Long roomId = apiCreateRoom(buildingA, "P301", List.of(elecId), 2);
                Long repId = apiCreateTenant("Nguyễn Văn Cũ", "16");
                Long otherTenantId = apiCreateTenant("Trần Người Khác", "17");

                LocalDate start = LocalDate.now().withDayOfMonth(1);
                Long contractId = apiCreateContract(
                                roomId, repId, List.of(repId), start, start.plusMonths(6), 3_000_000L, 3_000_000L,
                                List.of(ContractServiceItemRequest.builder().serviceId(elecId).initialIndex(100)
                                                .build()));
                Long csElecId = firstCsId(contractId);

                // 1. Cố tách phòng khỏi Tòa A (buildingId = null) để lén xóa Tòa A -> bị chặn
                // ROOM_004
                RoomRequest detachBuilding = roomRequest(null, "P301", List.of(elecId), 2);
                detachBuilding.setStatus(RoomStatus.OCCUPIED);
                mockMvc.perform(put("/api/v1/landlord/rooms/{id}", roomId)
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(detachBuilding)))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.code").value("ROOM_004"));

                // Cố chuyển phòng sang Tòa B khi đang có hợp đồng ACTIVE -> bị chặn ROOM_004
                RoomRequest moveToB = roomRequest(buildingB, "P301", List.of(elecId), 2);
                moveToB.setStatus(RoomStatus.OCCUPIED);
                mockMvc.perform(put("/api/v1/landlord/rooms/{id}", roomId)
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(moveToB)))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.code").value("ROOM_004"));

                // 2. Chủ trọ sửa UtilityService gốc đổi hẳn từ METER_INDEX (3.500đ) sang
                // FIXED_PER_ROOM (999.000đ)
                UtilityServiceRequest mutateMethod = new UtilityServiceRequest();
                mutateMethod.setName("Điện Khoán Mới");
                mutateMethod.setCategory("ELECTRICITY");
                mutateMethod.setUnit("phòng");
                mutateMethod.setUnitPrice(999_000L);
                mutateMethod.setBillingMethod(BillingMethod.FIXED_PER_ROOM);
                mockMvc.perform(put("/api/v1/landlord/services/{id}", elecId)
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(mutateMethod)))
                                .andExpect(status().isOk());

                // Lập hóa đơn hợp đồng đang chạy vẫn phải tính METER_INDEX giá cũ 3.500đ (100
                // -> 110 = 35_000đ)!
                CreateInvoiceRequest invReq = new CreateInvoiceRequest();
                invReq.setContractId(contractId);
                invReq.setBillingPeriod(start.format(PERIOD_FMT));
                invReq.setIsDraft(true);
                invReq.setItems(List.of(
                                InvoiceItemRequest.builder().contractServiceId(csElecId).currentIndex(110).build()));
                mockMvc.perform(post("/api/v1/landlord/invoices")
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(invReq)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.servicesAmount").value(35_000));

                // 3. Cho otherTenant thuê phòng ở tòa B -> sửa CCCD khách rep thành trùng CCCD
                // của otherTenant -> 409 TNT_002; sửa tên giữ nguyên CCCD -> 200
                Long roomB = apiCreateRoom(buildingB, "P301B", List.of(), 2);
                apiCreateContract(roomB, otherTenantId, List.of(otherTenantId), start, start.plusMonths(6), 3_000_000L,
                                0L, List.of());

                String otherCccd = tenantRepository.findById(otherTenantId).orElseThrow().getIdCardNumber();
                TenantRequest clashReq = new TenantRequest();
                clashReq.setFullName("Nguyễn Văn Mới");
                clashReq.setPhone("0971112233");
                clashReq.setIdCardNumber(otherCccd);
                mockMvc.perform(put("/api/v1/landlord/tenants/{id}", repId)
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(clashReq)))
                                .andExpect(status().isConflict())
                                .andExpect(jsonPath("$.code").value("TNT_002"));

                String ownCccd = tenantRepository.findById(repId).orElseThrow().getIdCardNumber();
                TenantRequest renameReq = new TenantRequest();
                renameReq.setFullName("Nguyễn Văn Đổi Tên");
                renameReq.setPhone("0971112233");
                renameReq.setIdCardNumber(ownCccd);
                mockMvc.perform(put("/api/v1/landlord/tenants/{id}", repId)
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(renameReq)))
                                .andExpect(status().isOk());

                mockMvc.perform(get("/api/v1/landlord/contracts/{id}", contractId).with(asUser(landlordA)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.representativeTenant.tenant.fullName")
                                                .value("Nguyễn Văn Đổi Tên"));
        }

        @Test
        @DisplayName("Admin khóa chủ trọ (STOPPED phòng) rồi mở khóa lại -> chủ trọ mở lại phòng AVAILABLE -> ký được hợp đồng mới; terminate đóng mọi bài ở ghép OPEN")
        void adminUnlockAllowsReopeningRoomAndContract_AndTerminateClosesMultipleOpenPosts() throws Exception {
                Long buildingId = apiCreateBuilding("Tòa Mở Khóa");
                Long roomId = apiCreateRoom(buildingId, "P302", List.of(), 3);
                Long repId = apiCreateTenant("Đại Diện Bài Ghép", "18");

                Tenant t = tenantRepository.findById(repId).orElseThrow();
                t.setUser(tenantUser1);
                t.setLinkStatus(TenantLinkStatus.LINKED);
                tenantRepository.save(t);
                flushAndClear();

                // Admin khóa rồi mở khóa chủ trọ
                ToggleLockUserRequest lock = new ToggleLockUserRequest();
                lock.setLocked(true);
                lock.setReason("Tạm khóa kiểm tra");
                mockMvc.perform(post("/api/v1/admin/users/{id}/toggle-lock", landlordA.getId())
                                .with(asUser(admin))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(lock)))
                                .andExpect(status().isOk());

                ToggleLockUserRequest unlock = new ToggleLockUserRequest();
                unlock.setLocked(false);
                mockMvc.perform(post("/api/v1/admin/users/{id}/toggle-lock", landlordA.getId())
                                .with(asUser(admin))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(unlock)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.status").value("ACTIVE"));

                // Chủ trọ tự mở lại phòng từ STOPPED -> AVAILABLE
                RoomRequest reopenRoom = roomRequest(buildingId, "P302", List.of(), 3);
                reopenRoom.setStatus(RoomStatus.AVAILABLE);
                mockMvc.perform(put("/api/v1/landlord/rooms/{id}", roomId)
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(reopenRoom)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.status").value("AVAILABLE"));

                // Ký hợp đồng mới & tạo 2 bài đăng ở ghép OPEN gắn với phòng
                Long cId = apiCreateContract(
                                roomId, repId, List.of(repId), LocalDate.now(), LocalDate.now().plusMonths(6),
                                3_000_000L, 3_000_000L, List.of());

                Room managedRoom = roomRepository.findById(roomId).orElseThrow();
                RoommatePost p1 = roommatePostRepository.save(RoommatePost.builder()
                                .author(tenantUser1).room(managedRoom).title("Tìm ghép 1")
                                .postType(RoommatePostType.HAS_ROOM).sharePrice(BigDecimal.valueOf(1_500_000))
                                .neededRoommates(1).status(RoommatePostStatus.OPEN).build());
                RoommatePost p2 = roommatePostRepository.save(RoommatePost.builder()
                                .author(tenantUser2).room(managedRoom).title("Tìm ghép 2")
                                .postType(RoommatePostType.HAS_ROOM).sharePrice(BigDecimal.valueOf(1_500_000))
                                .neededRoommates(1).status(RoommatePostStatus.OPEN).build());
                flushAndClear();

                ContractTerminateRequest termReq = new ContractTerminateRequest();
                termReq.setAlreadyRefunded(true);
                mockMvc.perform(post("/api/v1/landlord/contracts/{id}/terminate", cId)
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(termReq)))
                                .andExpect(status().isOk());

                flushAndClear();
                assertEquals(RoommatePostStatus.CLOSED,
                                roommatePostRepository.findById(p1.getId()).orElseThrow().getStatus());
                assertEquals(RoommatePostStatus.CLOSED,
                                roommatePostRepository.findById(p2.getId()).orElseThrow().getStatus());
        }

        // ==================== 10. KHÁCH THUÊ BẤM "ĐÃ CHUYỂN KHOẢN" BẬY BẠ
        // ====================

        @Test
        @DisplayName("Khách thuê bấm confirm-transferred: người ngoài -> 403; hóa đơn DRAFT/PAID/CANCELLED/REFUND -> 400; UNPAID -> 200")
        void tenantConfirmTransferred_AuthorizationAndStatusGuards() throws Exception {
                Long buildingId = apiCreateBuilding("Tòa Báo Chuyển Khoản");
                Long roomId = apiCreateRoom(buildingId, "P303", List.of(), 2);
                Long repId = apiCreateTenant("Khách Báo CK", "19");

                Tenant t = tenantRepository.findById(repId).orElseThrow();
                t.setUser(tenantUser1);
                t.setLinkStatus(TenantLinkStatus.LINKED);
                tenantRepository.save(t);
                flushAndClear();

                LocalDate start = LocalDate.now().withDayOfMonth(1);
                Long cId = apiCreateContract(roomId, repId, List.of(repId), start, start.plusMonths(6), 3_000_000L,
                                3_000_000L, List.of());

                // Tạo DRAFT
                CreateInvoiceRequest draftReq = new CreateInvoiceRequest();
                draftReq.setContractId(cId);
                draftReq.setBillingPeriod(start.format(PERIOD_FMT));
                draftReq.setDueDate(LocalDate.now().plusDays(5));
                draftReq.setIsDraft(true);
                Long invId = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/invoices")
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(draftReq)))
                                .andExpect(status().isOk())
                                .andReturn().getResponse().getContentAsString()).get("id").asLong();

                // Người ngoài -> 403
                mockMvc.perform(post("/api/v1/tenant/invoices/{id}/confirm-transferred", invId)
                                .with(asUser(outsiderUser)))
                                .andExpect(status().isForbidden());

                // DRAFT -> 400
                mockMvc.perform(post("/api/v1/tenant/invoices/{id}/confirm-transferred", invId)
                                .with(asUser(tenantUser1)))
                                .andExpect(status().isBadRequest());

                // Publish -> UNPAID -> 200
                mockMvc.perform(put("/api/v1/landlord/invoices/{id}/publish", invId).with(asUser(landlordA)))
                                .andExpect(status().isOk());
                mockMvc.perform(post("/api/v1/tenant/invoices/{id}/confirm-transferred", invId)
                                .with(asUser(tenantUser1)))
                                .andExpect(status().isOk());

                // Thu đủ -> PAID -> bấm lại confirm-transferred phải 400
                InvoicePaymentRequest pay = new InvoicePaymentRequest();
                pay.setPaymentAmount(3_000_000L);
                mockMvc.perform(post("/api/v1/landlord/invoices/{id}/payment", invId)
                                .with(asUser(landlordA))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(pay)))
                                .andExpect(status().isOk());

                mockMvc.perform(post("/api/v1/tenant/invoices/{id}/confirm-transferred", invId)
                                .with(asUser(tenantUser1)))
                                .andExpect(status().isBadRequest());
        }

    private Long csIdForService(Long contractId, Long serviceId) throws Exception {
        String cJson = mockMvc.perform(get("/api/v1/landlord/contracts/{id}", contractId).with(asUser(landlordA)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        for (var node : objectMapper.readTree(cJson).get("services")) {
            if (node.get("serviceId").asLong() == serviceId) {
                return node.get("id").asLong();
            }
        }
        throw new AssertionError("Service " + serviceId + " not found on contract " + contractId);
    }

    // ==================== 11. CẬP NHẬT HỢP ĐỒNG NHIỀU ĐỜI + HỦY DRAFT ĐỂ MỞ KHÓA AMEND ====================

    @Test
    @DisplayName("Chuỗi amend v1->v2->v3->v4: bản SUPERSEDED bị khóa mọi API (lập hóa đơn/amend/terminate/thêm khách), DRAFT chặn amend nhưng hủy DRAFT mở khóa amend & khôi phục pending-contracts")
    void amendChainV1ToV4_SupersededLocked_AndCancellingDraftUnblocksAmendAndPendingBilling() throws Exception {
        Long buildingId = apiCreateBuilding("Tòa Chuỗi Phụ Lục");
        Long elecId = apiCreateService("Điện Chuỗi", "ELECTRICITY", "kWh", 3500L, BillingMethod.METER_INDEX);
        Long roomId = apiCreateRoom(buildingId, "P401", List.of(elecId), 2);
        Long repId = apiCreateTenant("Khách Nhiều Đời", "20");
        Long memberId = apiCreateTenant("Bạn Cùng Phòng", "21");

        Tenant rep = tenantRepository.findById(repId).orElseThrow();
        rep.setUser(tenantUser1);
        rep.setLinkStatus(TenantLinkStatus.LINKED);
        tenantRepository.save(rep);
        flushAndClear();

        LocalDate start = LocalDate.now().minusMonths(2).withDayOfMonth(1);
        LocalDate end = LocalDate.now().plusMonths(6).withDayOfMonth(28);
        Long v1Id = apiCreateContract(
                roomId, repId, List.of(repId), start, end, 3_000_000L, 3_000_000L,
                List.of(ContractServiceItemRequest.builder().serviceId(elecId).initialIndex(100).build()));
        Long csV1Elec = csIdForService(v1Id, elecId);

        // Tháng N-2 trên v1 -> thu đủ PAID
        String periodNMinus2 = YearMonth.from(start).format(PERIOD_FMT);
        CreateInvoiceRequest inv1Req = new CreateInvoiceRequest();
        inv1Req.setContractId(v1Id);
        inv1Req.setBillingPeriod(periodNMinus2);
        inv1Req.setDueDate(LocalDate.now().plusDays(5));
        inv1Req.setIsDraft(false);
        inv1Req.setItems(List.of(InvoiceItemRequest.builder().contractServiceId(csV1Elec).currentIndex(150).build()));
        Long inv1Id = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(inv1Req)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString()).get("id").asLong();

        InvoicePaymentRequest pay1 = new InvoicePaymentRequest();
        pay1.setPaymentAmount(3_000_000L + 50 * 3500L);
        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/payment", inv1Id)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(pay1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"));

        // Amend v1 -> v2 (chốt điện đầu kỳ v2 = 150)
        ContractAmendRequest amendV2 = ContractAmendRequest.builder()
                .startDate(start)
                .endDate(end)
                .rentPrice(3_200_000L)
                .amendmentReason("Điều chỉnh giá lần 1")
                .services(List.of(ContractServiceItemRequest.builder()
                        .serviceId(elecId).appliedUnitPrice(3800L).initialIndex(150).build()))
                .build();
        Long v2Id = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/contracts/{id}/amend", v1Id)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(amendV2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(2))
                .andReturn().getResponse().getContentAsString()).get("id").asLong();

        // Chọc phá vào bản cũ v1 (SUPERSEDED): mọi API thao tác đều bị chặn 400
        String periodN = YearMonth.now().format(PERIOD_FMT);
        CreateInvoiceRequest invOnOldV1 = new CreateInvoiceRequest();
        invOnOldV1.setContractId(v1Id);
        invOnOldV1.setBillingPeriod(periodN);
        invOnOldV1.setIsDraft(true);
        mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invOnOldV1)))
                .andExpect(status().isBadRequest());

        ContractAmendRequest amendOnOldV1 = ContractAmendRequest.builder()
                .startDate(start).endDate(end).rentPrice(9_000_000L).amendmentReason("Cố amend bản cũ").build();
        mockMvc.perform(post("/api/v1/landlord/contracts/{id}/amend", v1Id)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(amendOnOldV1)))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/landlord/contracts/{id}/terminate", v1Id)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/landlord/contracts/{cid}/tenants/{tid}", v1Id, memberId)
                        .with(asUser(landlordA)))
                .andExpect(status().isBadRequest());

        // Tạo DRAFT tháng hiện tại trên v2 -> pending-contracts ẩn v2 & amend v2 -> v3 bị chặn!
        Long csV2Elec = csIdForService(v2Id, elecId);
        CreateInvoiceRequest draftV2Req = new CreateInvoiceRequest();
        draftV2Req.setContractId(v2Id);
        draftV2Req.setBillingPeriod(periodN);
        draftV2Req.setIsDraft(true);
        draftV2Req.setItems(List.of(InvoiceItemRequest.builder().contractServiceId(csV2Elec).currentIndex(180).build()));
        Long draftV2Id = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(draftV2Req)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/v1/landlord/invoices/pending-contracts")
                        .param("billingPeriod", periodN)
                        .param("keyword", "P401")
                        .with(asUser(landlordA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        ContractAmendRequest amendV3 = ContractAmendRequest.builder()
                .startDate(start).endDate(end).rentPrice(3_400_000L).amendmentReason("Đổi giá khi có DRAFT").build();
        mockMvc.perform(post("/api/v1/landlord/contracts/{id}/amend", v2Id)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(amendV3)))
                .andExpect(status().isBadRequest());

        // Hủy DRAFT trên v2 -> v2 lập tức quay lại pending-contracts & mở khóa amend v2 -> v3!
        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/cancel", draftV2Id)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cancelReason\":\"Hủy nháp để cập nhật hợp đồng\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        mockMvc.perform(get("/api/v1/landlord/invoices/pending-contracts")
                        .param("billingPeriod", periodN)
                        .param("keyword", "P401")
                        .with(asUser(landlordA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].contractId").value(v2Id));

        Long v3Id = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/contracts/{id}/amend", v2Id)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(amendV3)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(3))
                .andReturn().getResponse().getContentAsString()).get("id").asLong();

        // Amend tiếp v3 -> v4 luôn & lập lại hóa đơn tháng N trên v4
        ContractAmendRequest amendV4 = ContractAmendRequest.builder()
                .startDate(start).endDate(end.plusMonths(2)).rentPrice(3_500_000L)
                .amendmentReason("Gia hạn thêm 2 tháng")
                .services(List.of(ContractServiceItemRequest.builder()
                        .serviceId(elecId).appliedUnitPrice(4000L).initialIndex(150).build()))
                .build();
        Long v4Id = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/contracts/{id}/amend", v3Id)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(amendV4)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(4))
                .andReturn().getResponse().getContentAsString()).get("id").asLong();

        Long csV4Elec = csIdForService(v4Id, elecId);
        CreateInvoiceRequest finalNReq = new CreateInvoiceRequest();
        finalNReq.setContractId(v4Id);
        finalNReq.setBillingPeriod(periodN);
        finalNReq.setDueDate(LocalDate.now().plusDays(5));
        finalNReq.setIsDraft(false);
        finalNReq.setItems(List.of(InvoiceItemRequest.builder().contractServiceId(csV4Elec).currentIndex(190).build()));
        mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(finalNReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAmount").value(3_500_000L + 40 * 4000L));

        // Cả chủ trọ và người thuê xem history đều đủ 4 phiên bản v1..v4
        mockMvc.perform(get("/api/v1/landlord/contracts/{id}/history", v1Id).with(asUser(landlordA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)));
        mockMvc.perform(get("/api/v1/tenant/contracts/{id}/history", v4Id).with(asUser(tenantUser1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)));
    }

    // ==================== 12. QUAY XE LIÊN HOÀN TRONG CÙNG 1 KỲ: DRAFT -> CANCEL -> PUBLISH -> EDIT -> CANCEL -> RECREATE ====================

    @Test
    @DisplayName("Quay xe liên hoàn trên 1 kỳ: tạo DRAFT hủy -> tạo lại publish UNPAID -> sửa giảm số điện -> hủy UNPAID -> tạo lại chính thức: công tơ rollback chuẩn 100 & bắn đúng thông báo")
    void cancelAndRecreateSamePeriodLoop_RollsBackMeterAndControlsNotifications() throws Exception {
        Long buildingId = apiCreateBuilding("Tòa Quay Xe Hóa Đơn");
        Long elecId = apiCreateService("Điện", "ELECTRICITY", "kWh", 3500L, BillingMethod.METER_INDEX);
        Long roomId = apiCreateRoom(buildingId, "P402", List.of(elecId), 2);
        Long repId = apiCreateTenant("Khách Quay Xe", "22");

        Tenant rep = tenantRepository.findById(repId).orElseThrow();
        rep.setUser(tenantUser1);
        rep.setLinkStatus(TenantLinkStatus.LINKED);
        tenantRepository.save(rep);
        flushAndClear();

        LocalDate start = LocalDate.now().withDayOfMonth(1);
        Long cId = apiCreateContract(
                roomId, repId, List.of(repId), start, start.plusMonths(6), 3_000_000L, 3_000_000L,
                List.of(ContractServiceItemRequest.builder().serviceId(elecId).initialIndex(100).build()));
        Long csElecId = csIdForService(cId, elecId);
        String period = start.format(PERIOD_FMT);

        // 1. Tạo DRAFT (100->120) rồi hủy -> không gửi notification INVOICE & lastIndex vẫn 100
        CreateInvoiceRequest draft1 = new CreateInvoiceRequest();
        draft1.setContractId(cId);
        draft1.setBillingPeriod(period);
        draft1.setIsDraft(true);
        draft1.setItems(List.of(InvoiceItemRequest.builder().contractServiceId(csElecId).currentIndex(120).build()));
        Long d1Id = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(draft1)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/cancel", d1Id)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cancelReason\":\"Nháp thử hủy luôn\"}"))
                .andExpect(status().isOk());

        flushAndClear();
        assertEquals(100, contractUtilityServiceRepository.findById(csElecId).orElseThrow().getLastIndex());
        long invoiceNotifsAfterDraftCancel = notificationRepository.findAll().stream()
                .filter(n -> n.getUser().getId().equals(tenantUser1.getId())
                        && n.getNotificationType() == NotificationType.INVOICE)
                .count();
        assertEquals(0, invoiceNotifsAfterDraftCancel);

        // 2. Tạo DRAFT lần 2 (100->140) -> Publish lên UNPAID (lastIndex=140, 1 thông báo)
        CreateInvoiceRequest draft2 = new CreateInvoiceRequest();
        draft2.setContractId(cId);
        draft2.setBillingPeriod(period);
        draft2.setDueDate(LocalDate.now().plusDays(5));
        draft2.setIsDraft(true);
        draft2.setItems(List.of(InvoiceItemRequest.builder().contractServiceId(csElecId).currentIndex(140).build()));
        Long d2Id = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(draft2)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(put("/api/v1/landlord/invoices/{id}/publish", d2Id).with(asUser(landlordA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UNPAID"));
        flushAndClear();
        assertEquals(140, contractUtilityServiceRepository.findById(csElecId).orElseThrow().getLastIndex());

        // 3. Sửa thẳng UNPAID giảm chỉ số từ 140 xuống 125 (previousIndex giữ 100, lastIndex về 125)
        InvoiceUpdateRequest fixTo125 = new InvoiceUpdateRequest();
        fixTo125.setItems(List.of(InvoiceItemRequest.builder().contractServiceId(csElecId).currentIndex(125).build()));
        mockMvc.perform(put("/api/v1/landlord/invoices/{id}", d2Id)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(fixTo125)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.servicesAmount").value(25 * 3500L));
        flushAndClear();
        assertEquals(125, contractUtilityServiceRepository.findById(csElecId).orElseThrow().getLastIndex());

        // 4. Hủy hóa đơn UNPAID -> lastIndex tự rollback về 100!
        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/cancel", d2Id)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cancelReason\":\"Ghi sai phòng, hủy lập lại\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        flushAndClear();
        assertEquals(100, contractUtilityServiceRepository.findById(csElecId).orElseThrow().getLastIndex());

        // Tổng thông báo khách nhận: Publish (1) + Update (1) + Cancel (1) = 3 thông báo
        long invoiceNotifs = notificationRepository.findAll().stream()
                .filter(n -> n.getUser().getId().equals(tenantUser1.getId())
                        && n.getNotificationType() == NotificationType.INVOICE)
                .count();
        assertEquals(3, invoiceNotifs);

        // 5. Tạo lại lần 3 chính thức (100->130) -> previousIndex=100, lastIndex=130
        CreateInvoiceRequest officialReq = new CreateInvoiceRequest();
        officialReq.setContractId(cId);
        officialReq.setBillingPeriod(period);
        officialReq.setDueDate(LocalDate.now().plusDays(5));
        officialReq.setIsDraft(false);
        officialReq.setItems(List.of(InvoiceItemRequest.builder().contractServiceId(csElecId).currentIndex(130).build()));
        mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(officialReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UNPAID"))
                .andExpect(jsonPath("$.servicesAmount").value(30 * 3500L));
    }

    // ==================== 13. CẬP NHẬT HÓA ĐƠN OÁI OĂM: SỬA THẤP HƠN ĐÃ ĐÓNG, OVERDUE HỒI SINH, TRẠNG THÁI CẤM ====================

    @Test
    @DisplayName("Cập nhật hóa đơn oái oăm: giảm thấp hơn paidAmount -> 400; OVERDUE gia hạn -> UNPAID; PAID/CANCELLED bị khóa mọi thao tác sửa/hủy/thu/hoàn")
    void updateInvoice_StateAndBoundaryGuards_OverdueResurrectionAndTerminalLocks() throws Exception {
        Long buildingId = apiCreateBuilding("Tòa Sửa Hóa Đơn Quái");
        Long roomId = apiCreateRoom(buildingId, "P403", List.of(), 2);
        Long repId = apiCreateTenant("Khách Sửa Quái", "23");

        LocalDate start = LocalDate.now().minusMonths(1).withDayOfMonth(1);
        Long cId = apiCreateContract(
                roomId, repId, List.of(repId), start, start.plusMonths(6), 3_000_000L, 3_000_000L, List.of());

        CreateInvoiceRequest req = new CreateInvoiceRequest();
        req.setContractId(cId);
        req.setBillingPeriod(YearMonth.from(start).format(PERIOD_FMT));
        req.setDueDate(LocalDate.now().plusDays(5));
        req.setIsDraft(false);
        Long invId = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString()).get("id").asLong();

        // Thu 1.2tr -> PARTIALLY_PAID
        InvoicePaymentRequest p1 = new InvoicePaymentRequest();
        p1.setPaymentAmount(1_200_000L);
        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/payment", invId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(p1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PARTIALLY_PAID"));

        // Sửa giảm tiền xuống còn 1tr < đã đóng 1.2tr -> 400
        InvoiceUpdateRequest belowPaid = new InvoiceUpdateRequest();
        belowPaid.setAdjustments(List.of(InvoiceAdjustmentRequest.builder()
                .type(AdjustmentType.DISCOUNT).reason("Giảm lố").amount(2_000_000L).build()));
        mockMvc.perform(put("/api/v1/landlord/invoices/{id}", invId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(belowPaid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("400"));

        // Sửa tăng phụ thu +500k & note toàn khoảng trắng (bị xóa thành null) -> 200 OK
        InvoiceUpdateRequest addSurcharge = new InvoiceUpdateRequest();
        addSurcharge.setNote("   ");
        addSurcharge.setAdjustments(List.of(InvoiceAdjustmentRequest.builder()
                .type(AdjustmentType.SURCHARGE).reason("Phí sửa khóa").amount(500_000L).build()));
        mockMvc.perform(put("/api/v1/landlord/invoices/{id}", invId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(addSurcharge)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAmount").value(3_500_000))
                .andExpect(jsonPath("$.remainingAmount").value(2_300_000))
                .andExpect(jsonPath("$.note").doesNotExist())
                .andExpect(jsonPath("$.status").value("PARTIALLY_PAID"));

        // Publish lại hóa đơn đang PARTIALLY_PAID -> 400
        mockMvc.perform(put("/api/v1/landlord/invoices/{id}/publish", invId).with(asUser(landlordA)))
                .andExpect(status().isBadRequest());

        // Thu vượt nợ 2_300_001 -> 400
        InvoicePaymentRequest overPay = new InvoicePaymentRequest();
        overPay.setPaymentAmount(2_300_001L);
        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/payment", invId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(overPay)))
                .andExpect(status().isBadRequest());

        // Thu đúng 2_300_000 -> PAID
        InvoicePaymentRequest exactPay = new InvoicePaymentRequest();
        exactPay.setPaymentAmount(2_300_000L);
        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/payment", invId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(exactPay)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"));

        // Đã PAID -> khóa sửa, hủy, thu thêm, hoàn tiền
        mockMvc.perform(put("/api/v1/landlord/invoices/{id}", invId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INV_002"));

        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/cancel", invId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cancelReason\":\"Hủy sau khi đã thu\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INV_002"));

        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/payment", invId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentAmount\":1000}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INV_002"));

        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/confirm-refund", invId).with(asUser(landlordA)))
                .andExpect(status().isBadRequest());

        // Hóa đơn kỳ tiếp theo bị OVERDUE -> gia hạn dueDate về tương lai tự hồi sinh về UNPAID -> hủy -> khóa mọi thao tác tiếp
        CreateInvoiceRequest nextReq = new CreateInvoiceRequest();
        nextReq.setContractId(cId);
        nextReq.setBillingPeriod(YearMonth.now().format(PERIOD_FMT));
        nextReq.setDueDate(LocalDate.now().plusDays(1));
        nextReq.setIsDraft(false);
        Long nextInvId = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(nextReq)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString()).get("id").asLong();

        Invoice overdueEntity = invoiceRepository.findById(nextInvId).orElseThrow();
        overdueEntity.setStatus(InvoiceStatus.OVERDUE);
        overdueEntity.setDueDate(LocalDate.now().minusDays(3));
        invoiceRepository.save(overdueEntity);
        flushAndClear();

        InvoiceUpdateRequest extendDueDate = new InvoiceUpdateRequest();
        extendDueDate.setDueDate(LocalDate.now().plusDays(10));
        mockMvc.perform(put("/api/v1/landlord/invoices/{id}", nextInvId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(extendDueDate)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UNPAID"));

        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/cancel", nextInvId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cancelReason\":\"Hủy kỳ quá hạn đã mở lại\"}"))
                .andExpect(status().isOk());

        // CANCELLED -> cấm sửa, hủy lại lần 2, publish lại, thu tiền
        mockMvc.perform(put("/api/v1/landlord/invoices/{id}", nextInvId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/cancel", nextInvId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cancelReason\":\"Hủy lần 2\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(put("/api/v1/landlord/invoices/{id}/publish", nextInvId).with(asUser(landlordA)))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/payment", nextInvId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentAmount\":1000}"))
                .andExpect(status().isBadRequest());
    }

    // ==================== 14. HỦY / THANH LÝ HỢP ĐỒNG & PHÁ HOẠI HẬU THANH LÝ ====================

    @Test
    @DisplayName("Thanh lý hợp đồng bị chặn bởi DRAFT/PARTIALLY_PAID; hậu thanh lý khóa amend/terminate/sửa-hủy hóa đơn thanh lý & chặn xóa phòng/tòa/dịch vụ/khách có lịch sử")
    void terminateGuardsAndPostTerminationDestructiveAttempts_AllBlockedCleanly() throws Exception {
        Long buildingId = apiCreateBuilding("Tòa Hậu Thanh Lý");
        Long elecId = apiCreateService("Điện Hậu TL", "ELECTRICITY", "kWh", 3500L, BillingMethod.METER_INDEX);
        Long roomId = apiCreateRoom(buildingId, "P404", List.of(elecId), 2);
        Long repId = apiCreateTenant("Khách Hậu Thanh Lý", "24");
        Long extraId = apiCreateTenant("Khách Thêm Muộn", "25");

        LocalDate start = LocalDate.now().withDayOfMonth(1);
        Long cId = apiCreateContract(
                roomId, repId, List.of(repId), start, start.plusMonths(6), 3_000_000L, 3_000_000L,
                List.of(ContractServiceItemRequest.builder().serviceId(elecId).initialIndex(100).build()));

        // 1. Có DRAFT -> termination-preview báo canTerminate=false & terminate bị chặn 400
        CreateInvoiceRequest draftReq = new CreateInvoiceRequest();
        draftReq.setContractId(cId);
        draftReq.setBillingPeriod(start.format(PERIOD_FMT));
        draftReq.setDueDate(LocalDate.now().plusDays(5));
        draftReq.setIsDraft(true);
        Long invId = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(draftReq)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/v1/landlord/contracts/{id}/termination-preview", cId).with(asUser(landlordA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.canTerminate").value(false))
                .andExpect(jsonPath("$.blockingInvoices", hasSize(1)));

        mockMvc.perform(post("/api/v1/landlord/contracts/{id}/terminate", cId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        // Publish -> thu 1tr (PARTIALLY_PAID) -> vẫn chặn terminate
        mockMvc.perform(put("/api/v1/landlord/invoices/{id}/publish", invId).with(asUser(landlordA)))
                .andExpect(status().isOk());
        InvoicePaymentRequest p1 = new InvoicePaymentRequest();
        p1.setPaymentAmount(1_000_000L);
        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/payment", invId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(p1)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/landlord/contracts/{id}/terminate", cId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        // Thu nốt 2tr -> PAID -> preview cho phép thanh lý
        InvoicePaymentRequest p2 = new InvoicePaymentRequest();
        p2.setPaymentAmount(2_000_000L);
        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/payment", invId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(p2)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/landlord/contracts/{id}/termination-preview", cId).with(asUser(landlordA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.canTerminate").value(true))
                .andExpect(jsonPath("$.monthlyInvoiceExists").value(true));

        // 2. Thanh lý có hoàn cọc chờ xác nhận (PENDING_REFUND: phụ thu 500k, cọc 3tr -> dư 2.5tr)
        ContractTerminateRequest termReq = new ContractTerminateRequest();
        termReq.setAlreadyRefunded(false);
        termReq.setAdjustments(List.of(InvoiceAdjustmentRequest.builder()
                .type(AdjustmentType.SURCHARGE).reason("Vệ sinh trả phòng").amount(500_000L).build()));
        Long termInvId = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/contracts/{id}/terminate", cId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(termReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING_REFUND"))
                .andExpect(jsonPath("$.refundAmount").value(2_500_000))
                .andReturn().getResponse().getContentAsString()).get("id").asLong();

        // 3. Mọi thao tác trên hợp đồng đã TERMINATED đều bị chặn sạch sẽ
        mockMvc.perform(post("/api/v1/landlord/contracts/{id}/terminate", cId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        ContractAmendRequest amendTerminated = ContractAmendRequest.builder()
                .startDate(start).endDate(start.plusMonths(9)).rentPrice(3_500_000L).amendmentReason("Cố amend sau TL")
                .build();
        mockMvc.perform(post("/api/v1/landlord/contracts/{id}/amend", cId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(amendTerminated)))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/landlord/contracts/{cid}/tenants/{tid}", cId, extraId)
                        .with(asUser(landlordA)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CTR_003"));

        mockMvc.perform(delete("/api/v1/landlord/contracts/{cid}/tenants/{tid}", cId, repId)
                        .with(asUser(landlordA)))
                .andExpect(status().isBadRequest());

        CreateInvoiceRequest invAfterTerminate = new CreateInvoiceRequest();
        invAfterTerminate.setContractId(cId);
        invAfterTerminate.setBillingPeriod(YearMonth.from(start).plusMonths(1).format(PERIOD_FMT));
        invAfterTerminate.setIsDraft(true);
        mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invAfterTerminate)))
                .andExpect(status().isBadRequest());

        // Cấm sửa / hủy / thu tiền hóa đơn TERMINATION (PENDING_REFUND)
        mockMvc.perform(put("/api/v1/landlord/invoices/{id}", termInvId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/cancel", termInvId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cancelReason\":\"Hủy hóa đơn thanh lý\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/payment", termInvId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentAmount\":1000}"))
                .andExpect(status().isBadRequest());

        // Xác nhận hoàn cọc -> REFUND -> bấm lần 2 bị chặn
        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/confirm-refund", termInvId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentNote\":\"Chuyển khoản hoàn 2.5tr\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REFUND"));
        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/confirm-refund", termInvId)
                        .with(asUser(landlordA)))
                .andExpect(status().isBadRequest());

        // 4. Phòng trống hậu thanh lý vẫn bảo vệ lịch sử: không cho xóa phòng, xóa tòa, xóa dịch vụ, xóa khách!
        mockMvc.perform(delete("/api/v1/landlord/rooms/{id}", roomId).with(asUser(landlordA)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ROOM_005"));
        mockMvc.perform(delete("/api/v1/landlord/buildings/{id}", buildingId).with(asUser(landlordA)))
                .andExpect(status().isBadRequest());
        mockMvc.perform(delete("/api/v1/landlord/services/{id}", elecId).with(asUser(landlordA)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("SRV_003"));
        mockMvc.perform(delete("/api/v1/landlord/tenants/{id}", repId).with(asUser(landlordA)))
                .andExpect(status().isBadRequest());
    }

    // ==================== 15. XÓA DÂY CHUYỀN NGƯỢC TỪ DỊCH VỤ -> PHÒNG -> TÒA -> KHÁCH ĐANG CÓ LỜI MỜI ====================

    @Test
    @DisplayName("Xóa tài nguyên chưa phát sinh hợp đồng: chặn khi còn ràng buộc -> gỡ dần (dịch vụ khỏi phòng -> phòng -> tòa -> khách chưa ký HĐ) sạch sẽ")
    void deleteDependencyChain_CleanlyBlockedThenDeletedAfterDetach() throws Exception {
        Long buildingId = apiCreateBuilding("Tòa Xóa Sạch");
        Long svcId = apiCreateService("Wifi Gỡ Dần", "INTERNET", "phòng", 100_000L, BillingMethod.FIXED_PER_ROOM);
        Long roomId = apiCreateRoom(buildingId, "P405", List.of(svcId), 2);
        Long lonelyTenantId = apiCreateTenant("Khách Chưa Ký HĐ", "26");

        // Đang gắn vào phòng -> chặn xóa dịch vụ; đang có phòng -> chặn xóa tòa
        mockMvc.perform(delete("/api/v1/landlord/services/{id}", svcId).with(asUser(landlordA)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("SRV_003"));
        mockMvc.perform(delete("/api/v1/landlord/buildings/{id}", buildingId).with(asUser(landlordA)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BLD_003"));

        // Gỡ dịch vụ khỏi phòng -> xóa dịch vụ -> xóa phòng -> xóa tòa -> xóa khách đều 200 OK!
        RoomRequest detachSvc = roomRequest(buildingId, "P405", List.of(), 2);
        mockMvc.perform(put("/api/v1/landlord/rooms/{id}", roomId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(detachSvc)))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/v1/landlord/services/{id}", svcId).with(asUser(landlordA)))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/v1/landlord/rooms/{id}", roomId).with(asUser(landlordA)))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/v1/landlord/buildings/{id}", buildingId).with(asUser(landlordA)))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/v1/landlord/tenants/{id}", lonelyTenantId).with(asUser(landlordA)))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("[Phát hiện lỗi DB/Entity] Mời liên kết tài khoản rồi xóa khách đang có lời mời PENDING")
    void deleteTenantWithPendingInvitation_CleansPendingInvite() throws Exception {
        Long lonelyTenantId = apiCreateTenant("Khách Có Lời Mời", "26b");

        mockMvc.perform(post("/api/v1/landlord/tenants/{id}/invite-link", lonelyTenantId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":" + tenantUser1.getId() + "}"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/tenant/link-invitations/pending").with(asUser(tenantUser1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasPendingInvitation").value(true));

        mockMvc.perform(delete("/api/v1/landlord/tenants/{id}", lonelyTenantId).with(asUser(landlordA)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/tenant/link-invitations/pending").with(asUser(tenantUser1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasPendingInvitation").value(false));
    }

    // ==================== 16. KIỂM TOÁN DOANH THU DASHBOARD QUA ĐỦ TRẠNG THÁI OÁI OĂM ====================

    @Test
    @DisplayName("Dashboard doanh thu: bỏ qua DRAFT/UNPAID/CANCELLED và tiền cọc khấu trừ (depositApplied); chỉ cộng thực thu PARTIALLY_PAID và phần trả thêm vượt cọc khi thanh lý")
    void dashboardRevenueAudit_ExcludesCancelledDraftAndDeposit_CountsOnlyRealCollectedRevenue() throws Exception {
        Long buildingId = apiCreateBuilding("Tòa Kế Toán Dashboard");
        Long r1 = apiCreateRoom(buildingId, "P501", List.of(), 2);
        Long r2 = apiCreateRoom(buildingId, "P502", List.of(), 2);
        Long r3 = apiCreateRoom(buildingId, "P503", List.of(), 2);
        Long r4 = apiCreateRoom(buildingId, "P504", List.of(), 2);
        Long r5 = apiCreateRoom(buildingId, "P505", List.of(), 2);

        Long t1 = apiCreateTenant("Khách 1", "31");
        Long t2 = apiCreateTenant("Khách 2", "32");
        Long t3 = apiCreateTenant("Khách 3", "33");
        Long t4 = apiCreateTenant("Khách 4", "34");
        Long t5 = apiCreateTenant("Khách 5", "35");

        LocalDate start = LocalDate.now().withDayOfMonth(1);
        LocalDate end = start.plusMonths(6);
        String period = YearMonth.now().format(PERIOD_FMT);

        Long c1 = apiCreateContract(r1, t1, List.of(t1), start, end, 3_000_000L, 3_000_000L, List.of());
        Long c2 = apiCreateContract(r2, t2, List.of(t2), start, end, 3_000_000L, 3_000_000L, List.of());
        Long c3 = apiCreateContract(r3, t3, List.of(t3), start, end, 4_000_000L, 3_000_000L, List.of());
        Long c4 = apiCreateContract(r4, t4, List.of(t4), start, end, 2_000_000L, 3_000_000L, List.of());
        Long c5 = apiCreateContract(r5, t5, List.of(t5), start, end, 3_000_000L, 3_000_000L, List.of());

        // c1: DRAFT 3tr -> doanh thu +0, unpaid +0
        CreateInvoiceRequest d1 = new CreateInvoiceRequest();
        d1.setContractId(c1);
        d1.setBillingPeriod(period);
        d1.setIsDraft(true);
        mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(d1)))
                .andExpect(status().isOk());

        // c2: UNPAID 3tr -> doanh thu +0, unpaid +1
        CreateInvoiceRequest u2 = new CreateInvoiceRequest();
        u2.setContractId(c2);
        u2.setBillingPeriod(period);
        u2.setDueDate(LocalDate.now().plusDays(5));
        u2.setIsDraft(false);
        mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(u2)))
                .andExpect(status().isOk());

        // c3: PARTIALLY_PAID 4tr, đóng 1.5tr -> doanh thu +1.5tr, unpaid +1
        CreateInvoiceRequest u3 = new CreateInvoiceRequest();
        u3.setContractId(c3);
        u3.setBillingPeriod(period);
        u3.setDueDate(LocalDate.now().plusDays(5));
        u3.setIsDraft(false);
        Long inv3Id = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(u3)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString()).get("id").asLong();
        InvoicePaymentRequest p3 = new InvoicePaymentRequest();
        p3.setPaymentAmount(1_500_000L);
        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/payment", inv3Id)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(p3)))
                .andExpect(status().isOk());

        // c4: UNPAID 2tr rồi CANCEL -> doanh thu +0, unpaid +0
        CreateInvoiceRequest u4 = new CreateInvoiceRequest();
        u4.setContractId(c4);
        u4.setBillingPeriod(period);
        u4.setDueDate(LocalDate.now().plusDays(5));
        u4.setIsDraft(false);
        Long inv4Id = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(u4)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString()).get("id").asLong();
        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/cancel", inv4Id)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cancelReason\":\"Lập nhầm\"}"))
                .andExpect(status().isOk());

        // c5 (cọc 3tr): thanh lý phụ thu 4.5tr -> cấn trừ 3tr cọc (chỉ cộng 0đ lúc thanh lý), còn nợ 1.5tr -> unpaid +1
        ContractTerminateRequest t5Req = new ContractTerminateRequest();
        t5Req.setAdjustments(List.of(InvoiceAdjustmentRequest.builder()
                .type(AdjustmentType.SURCHARGE).reason("Bồi thường nội thất").amount(4_500_000L).build()));
        Long term5Id = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/contracts/{id}/terminate", c5)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(t5Req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PARTIALLY_PAID"))
                .andReturn().getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/v1/landlord/dashboard").param("billingPeriod", period).with(asUser(landlordA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.monthlyRevenue").value(1_500_000))
                .andExpect(jsonPath("$.totalRooms").value(5))
                .andExpect(jsonPath("$.occupiedRooms").value(4))
                .andExpect(jsonPath("$.availableRooms").value(1))
                .andExpect(jsonPath("$.activeTenants").value(4))
                .andExpect(jsonPath("$.unpaidInvoicesCount").value(3));

        // Thu nốt 1.5tr tiền đền bù vượt cọc của c5 -> doanh thu kỳ = 1.5tr + 1.5tr = 3.0tr, unpaid còn 2!
        InvoicePaymentRequest settle5 = new InvoicePaymentRequest();
        settle5.setPaymentAmount(1_500_000L);
        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/payment", term5Id)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(settle5)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/landlord/dashboard").param("billingPeriod", period).with(asUser(landlordA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.monthlyRevenue").value(3_000_000))
                .andExpect(jsonPath("$.unpaidInvoicesCount").value(2));
    }

    // ==================== 17. VÒNG ĐỜI MỜI LIÊN KẾT TÀI KHOẢN: MỜI -> HỦY -> TỪ CHỐI -> CHIẾM QUYỀN -> CHẤP NHẬN ====================

    @Test
    @DisplayName("Mời liên kết tài khoản: gửi trùng khi PENDING -> 400; hủy xong mời lại -> outsider accept bị 403; reject xong mời lại -> accept thành công & xem được hợp đồng")
    void tenantLinkInvitationCycle_InviteCancelRejectAcceptAndHijackGuards() throws Exception {
        Long buildingId = apiCreateBuilding("Tòa Liên Kết Tài Khoản");
        Long roomId = apiCreateRoom(buildingId, "P506", List.of(), 2);
        Long repId = apiCreateTenant("Khách Sắp Liên Kết", "36");
        Long cId = apiCreateContract(
                roomId, repId, List.of(repId), LocalDate.now(), LocalDate.now().plusMonths(6), 3_000_000L, 3_000_000L, List.of());

        // 1. Mời tenantUser1 -> gửi đúp khi đang PENDING -> 400
        mockMvc.perform(post("/api/v1/landlord/tenants/{id}/invite-link", repId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":" + tenantUser1.getId() + "}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/landlord/tenants/{id}/invite-link", repId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":" + tenantUser2.getId() + "}"))
                .andExpect(status().isBadRequest());

        String inv1Json = mockMvc.perform(get("/api/v1/tenant/link-invitations/pending").with(asUser(tenantUser1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasPendingInvitation").value(true))
                .andReturn().getResponse().getContentAsString();
        Long invite1Id = objectMapper.readTree(inv1Json).get("invitation").get("id").asLong();

        // 2. Chủ trọ hủy lời mời -> hết pending & tenant cố accept lời mời đã hủy -> 400
        mockMvc.perform(delete("/api/v1/landlord/tenants/{id}/cancel-invitation", repId).with(asUser(landlordA)))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/tenant/link-invitations/{id}/accept", invite1Id).with(asUser(tenantUser1)))
                .andExpect(status().isBadRequest());

        // 3. Mời lại -> người ngoài outsider cố bấm accept/reject hộ -> 403
        mockMvc.perform(post("/api/v1/landlord/tenants/{id}/invite-link", repId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":" + tenantUser1.getId() + "}"))
                .andExpect(status().isOk());
        Long invite2Id = objectMapper.readTree(mockMvc.perform(
                        get("/api/v1/tenant/link-invitations/pending").with(asUser(tenantUser1)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString()).get("invitation").get("id").asLong();

        mockMvc.perform(post("/api/v1/tenant/link-invitations/{id}/accept", invite2Id).with(asUser(outsiderUser)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/tenant/link-invitations/{id}/reject", invite2Id)
                        .with(asUser(outsiderUser))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Phá\"}"))
                .andExpect(status().isForbidden());

        // 4. Đúng người thuê từ chối kèm lý do -> chủ trọ mời lại lần 3 -> người thuê đồng ý -> xem được hợp đồng & gửi đúp khi đã LINKED -> TNT_004
        mockMvc.perform(post("/api/v1/tenant/link-invitations/{id}/reject", invite2Id)
                        .with(asUser(tenantUser1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Nhầm tên\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/landlord/tenants/{id}/invite-link", repId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":" + tenantUser1.getId() + "}"))
                .andExpect(status().isOk());
        Long invite3Id = objectMapper.readTree(mockMvc.perform(
                        get("/api/v1/tenant/link-invitations/pending").with(asUser(tenantUser1)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString()).get("invitation").get("id").asLong();

        mockMvc.perform(post("/api/v1/tenant/link-invitations/{id}/accept", invite3Id).with(asUser(tenantUser1)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/tenant/contracts").with(asUser(tenantUser1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].id").value(cId));

        mockMvc.perform(post("/api/v1/landlord/tenants/{id}/invite-link", repId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":" + tenantUser2.getId() + "}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("TNT_004"));
    }

    // ==================== 18. HỦY DÂY CHUYỀN CÔNG TƠ 3 KỲ LIÊN TIẾP (N -> N-1) & LẬP LẠI ====================

    @Test
    @DisplayName("Chuỗi công tơ 3 tháng (N-2, N-1, N): hủy ngược từ Tháng N (280->210) rồi hủy Tháng N-1 (210->150), lập lại Tháng N-1 & N tính đúng")
    void multiMonthMeterCancellationCascade_LastFirstThenPrevious_RollsBackExactly() throws Exception {
        Long buildingId = apiCreateBuilding("Tòa Hủy Ngược 3 Kỳ");
        Long elecId = apiCreateService("Điện", "ELECTRICITY", "kWh", 3500L, BillingMethod.METER_INDEX);
        Long roomId = apiCreateRoom(buildingId, "P507", List.of(elecId), 2);
        Long repId = apiCreateTenant("Khách 3 Kỳ", "37");

        YearMonth ym = YearMonth.now();
        LocalDate start = ym.minusMonths(2).atDay(1);
        LocalDate end = ym.plusMonths(4).atEndOfMonth();
        Long cId = apiCreateContract(
                roomId, repId, List.of(repId), start, end, 3_000_000L, 3_000_000L,
                List.of(ContractServiceItemRequest.builder().serviceId(elecId).initialIndex(100).build()));
        Long csElecId = csIdForService(cId, elecId);

        // Tháng N-2: 100 -> 150 (PAID)
        CreateInvoiceRequest r1 = new CreateInvoiceRequest();
        r1.setContractId(cId);
        r1.setBillingPeriod(ym.minusMonths(2).format(PERIOD_FMT));
        r1.setDueDate(LocalDate.now().plusDays(5));
        r1.setIsDraft(false);
        r1.setItems(List.of(InvoiceItemRequest.builder().contractServiceId(csElecId).currentIndex(150).build()));
        Long i1 = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(r1)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("id").asLong();
        InvoicePaymentRequest p1 = new InvoicePaymentRequest();
        p1.setPaymentAmount(3_000_000L + 50 * 3500L);
        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/payment", i1)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(p1)))
                .andExpect(status().isOk());

        // Tháng N-1: 150 -> 210 (UNPAID)
        CreateInvoiceRequest r2 = new CreateInvoiceRequest();
        r2.setContractId(cId);
        r2.setBillingPeriod(ym.minusMonths(1).format(PERIOD_FMT));
        r2.setDueDate(LocalDate.now().plusDays(5));
        r2.setIsDraft(false);
        r2.setItems(List.of(InvoiceItemRequest.builder().contractServiceId(csElecId).currentIndex(210).build()));
        Long i2 = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(r2)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("id").asLong();

        // Tháng N: 210 -> 280 (UNPAID)
        CreateInvoiceRequest r3 = new CreateInvoiceRequest();
        r3.setContractId(cId);
        r3.setBillingPeriod(ym.format(PERIOD_FMT));
        r3.setDueDate(LocalDate.now().plusDays(5));
        r3.setIsDraft(false);
        r3.setItems(List.of(InvoiceItemRequest.builder().contractServiceId(csElecId).currentIndex(280).build()));
        Long i3 = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(r3)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("id").asLong();

        // Hủy Tháng N -> rollback về 210; Hủy Tháng N-1 -> rollback tiếp về 150
        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/cancel", i3)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cancelReason\":\"Hủy tháng N\"}"))
                .andExpect(status().isOk());
        flushAndClear();
        assertEquals(210, contractUtilityServiceRepository.findById(csElecId).orElseThrow().getLastIndex());

        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/cancel", i2)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cancelReason\":\"Hủy tiếp tháng N-1\"}"))
                .andExpect(status().isOk());
        flushAndClear();
        assertEquals(150, contractUtilityServiceRepository.findById(csElecId).orElseThrow().getLastIndex());

        // Lập lại Tháng N-1 (150 -> 195 = 45 kWh) và Tháng N (195 -> 260 = 65 kWh)
        CreateInvoiceRequest r2New = new CreateInvoiceRequest();
        r2New.setContractId(cId);
        r2New.setBillingPeriod(ym.minusMonths(1).format(PERIOD_FMT));
        r2New.setDueDate(LocalDate.now().plusDays(5));
        r2New.setIsDraft(false);
        r2New.setItems(List.of(InvoiceItemRequest.builder().contractServiceId(csElecId).currentIndex(195).build()));
        mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(r2New)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.servicesAmount").value(45 * 3500L));

        CreateInvoiceRequest r3New = new CreateInvoiceRequest();
        r3New.setContractId(cId);
        r3New.setBillingPeriod(ym.format(PERIOD_FMT));
        r3New.setDueDate(LocalDate.now().plusDays(5));
        r3New.setIsDraft(false);
        r3New.setItems(List.of(InvoiceItemRequest.builder().contractServiceId(csElecId).currentIndex(260).build()));
        mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(r3New)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.servicesAmount").value(65 * 3500L));
    }

    // ==================== 19. PHÒNG ĐỘC LẬP, PENDING-CONTRACTS & KÝ ĐÈ HỢP ĐỒNG ĐANG Ở ====================

    @Test
    @DisplayName("Phòng độc lập (buildingId=null): pending-contracts lọc theo mã hd/tên phòng/tên khách, ẩn khi có DRAFT và hiện lại khi hủy DRAFT; chặn ký đúp hợp đồng")
    void standaloneRoomPendingContractsAndDuplicateActiveContractBlocked() throws Exception {
        Long standaloneRoomId = apiCreateRoom(null, "Phòng Độc Lập X99", List.of(), 2);
        Long repId = apiCreateTenant("Trần Độc Lập", "38");
        Long otherRepId = apiCreateTenant("Lê Chen Ngang", "39");

        LocalDate start = LocalDate.now().withDayOfMonth(1);
        String period = YearMonth.now().format(PERIOD_FMT);
        Long cId = apiCreateContract(
                standaloneRoomId, repId, List.of(repId), start, start.plusMonths(6), 3_000_000L, 3_000_000L, List.of());

        // Chặn tạo hợp đồng thứ 2 cho phòng đang OCCUPIED
        ContractCreateRequest duplicateContract = createContractPayload(
                standaloneRoomId, otherRepId, List.of(otherRepId), start, start.plusMonths(6), 3_000_000L, 0L, List.of());
        mockMvc.perform(post("/api/v1/landlord/contracts")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(duplicateContract)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ROOM_003"));

        // pending-contracts tìm theo "hd" + cId và theo tên khách
        mockMvc.perform(get("/api/v1/landlord/invoices/pending-contracts")
                        .param("billingPeriod", period)
                        .param("keyword", "hd" + cId)
                        .with(asUser(landlordA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].buildingName").value(""))
                .andExpect(jsonPath("$[0].representativeName").value("Trần Độc Lập"));

        // Lập DRAFT -> biến mất khỏi pending-contracts; hủy DRAFT -> xuất hiện trở lại
        CreateInvoiceRequest draftReq = new CreateInvoiceRequest();
        draftReq.setContractId(cId);
        draftReq.setBillingPeriod(period);
        draftReq.setIsDraft(true);
        Long draftId = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(draftReq)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/v1/landlord/invoices/pending-contracts")
                        .param("billingPeriod", period)
                        .param("keyword", "Độc Lập X99")
                        .with(asUser(landlordA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/cancel", draftId)
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cancelReason\":\"Mở lại pending\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/landlord/invoices/pending-contracts")
                        .param("billingPeriod", period)
                        .param("keyword", "Độc Lập X99")
                        .with(asUser(landlordA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    // ==================== 20. CHỦ TRỌ B TẤN CÔNG IDOR VÀO TẤT CẢ API HỢP ĐỒNG / HÓA ĐƠN / PHÒNG / DỊCH VỤ CỦA CHỦ TRỌ A ====================

    @Test
    @DisplayName("Chủ trọ B tấn công IDOR: cố sửa/hủy/publish/thu tiền/hoàn cọc hóa đơn hoặc amend/thanh lý/thêm-gỡ khách/xóa phòng-tòa-dịch vụ của Chủ trọ A đều bị 404")
    void crossLandlordIdor_AllDestructiveAndMutatingEndpointsBlocked() throws Exception {
        User landlordB = persistUserWithUniquePhone(Role.ROLE_LANDLORD, "Chủ trọ B Xấu Tính", 79);
        Long buildingId = apiCreateBuilding("Tòa A Bảo Mật");
        Long svcId = apiCreateService("Điện A", "ELECTRICITY", "kWh", 3500L, BillingMethod.METER_INDEX);
        Long roomId = apiCreateRoom(buildingId, "P901", List.of(svcId), 2);
        Long repId = apiCreateTenant("Khách A", "40");
        Long extraId = apiCreateTenant("Khách A2", "41");

        LocalDate start = LocalDate.now().withDayOfMonth(1);
        Long cId = apiCreateContract(
                roomId, repId, List.of(repId), start, start.plusMonths(6), 3_000_000L, 3_000_000L, List.of());

        CreateInvoiceRequest invReq = new CreateInvoiceRequest();
        invReq.setContractId(cId);
        invReq.setBillingPeriod(start.format(PERIOD_FMT));
        invReq.setDueDate(LocalDate.now().plusDays(5));
        invReq.setIsDraft(true);
        Long invId = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invReq)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString()).get("id").asLong();

        // Chủ trọ B tấn công toàn bộ API hợp đồng & hóa đơn & tài nguyên của Chủ trọ A
        mockMvc.perform(get("/api/v1/landlord/contracts/{id}/termination-preview", cId).with(asUser(landlordB)))
                .andExpect(status().isNotFound());
        ContractAmendRequest attackAmend = ContractAmendRequest.builder()
                .startDate(start).endDate(start.plusMonths(8)).rentPrice(1L).amendmentReason("Cướp").build();
        mockMvc.perform(post("/api/v1/landlord/contracts/{id}/amend", cId)
                        .with(asUser(landlordB)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(attackAmend)))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/v1/landlord/contracts/{id}/terminate", cId)
                        .with(asUser(landlordB)).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/v1/landlord/contracts/{cid}/tenants/{tid}", cId, extraId).with(asUser(landlordB)))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/v1/landlord/contracts/{cid}/tenants/{tid}", cId, repId).with(asUser(landlordB)))
                .andExpect(status().isNotFound());

        mockMvc.perform(put("/api/v1/landlord/invoices/{id}", invId)
                        .with(asUser(landlordB)).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isNotFound());
        mockMvc.perform(put("/api/v1/landlord/invoices/{id}/publish", invId).with(asUser(landlordB)))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/cancel", invId)
                        .with(asUser(landlordB)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cancelReason\":\"Cướp\"}"))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/payment", invId)
                        .with(asUser(landlordB)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentAmount\":1000}"))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/confirm-refund", invId).with(asUser(landlordB)))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/v1/landlord/rooms/{id}", roomId).with(asUser(landlordB)))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/v1/landlord/buildings/{id}", buildingId).with(asUser(landlordB)))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/v1/landlord/services/{id}", svcId).with(asUser(landlordB)))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/v1/landlord/tenants/{id}", repId).with(asUser(landlordB)))
                .andExpect(status().isNotFound());
    }

    // ==================== 21. AMEND THAY DỊCH VỤ + NHÂN KHẨU THAY ĐỔI TÁC ĐỘNG VÀO HÓA ĐƠN DRAFT ====================

    @Test
    @DisplayName("Amend bỏ Điện giữ Nước đầu người: dùng nhầm contractServiceId của v1 trên v2 -> 400; thêm/gỡ thành viên làm DRAFT FIXED_PER_PERSON nhảy chuẩn 200k -> 100k -> 300k")
    void amendReplacesService_RejectsV1ServiceIdOnV2_AndDraftPerPersonTracksResidentChanges() throws Exception {
        Long buildingId = apiCreateBuilding("Tòa Đổi Dịch Vụ & Nhân Khẩu");
        Long elecId = apiCreateService("Điện", "ELECTRICITY", "kWh", 3500L, BillingMethod.METER_INDEX);
        Long waterId = apiCreateService("Nước Đầu Người", "WATER", "người", 100_000L, BillingMethod.FIXED_PER_PERSON);
        Long wifiId = apiCreateService("Wifi Mới", "INTERNET", "phòng", 120_000L, BillingMethod.FIXED_PER_ROOM);
        Long roomId = apiCreateRoom(buildingId, "P601", List.of(elecId, waterId), 4);

        Long repId = apiCreateTenant("Chủ Phòng", "50");
        Long m1Id = apiCreateTenant("Thành Viên 1", "51");
        Long m2Id = apiCreateTenant("Thành Viên 2", "52");

        LocalDate start = LocalDate.now().withDayOfMonth(1);
        LocalDate end = start.plusMonths(6);
        Long v1Id = apiCreateContract(
                roomId, repId, List.of(repId, m1Id), start, end, 3_000_000L, 3_000_000L,
                List.of(
                        ContractServiceItemRequest.builder().serviceId(elecId).initialIndex(100).build(),
                        ContractServiceItemRequest.builder().serviceId(waterId).build()));
        Long csV1Elec = csIdForService(v1Id, elecId);
        Long csV1Water = csIdForService(v1Id, waterId);

        // Amend v1 -> v2: bỏ Điện, giữ Nước đầu người, thêm Wifi mới
        ContractAmendRequest amendReq = ContractAmendRequest.builder()
                .startDate(start)
                .endDate(end.plusMonths(1))
                .rentPrice(3_100_000L)
                .amendmentReason("Khoán điện vào giá phòng, thêm Wifi")
                .services(List.of(
                        ContractServiceItemRequest.builder().serviceId(waterId).appliedUnitPrice(100_000L).build(),
                        ContractServiceItemRequest.builder().serviceId(wifiId).appliedUnitPrice(120_000L).build()))
                .build();
        Long v2Id = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/contracts/{id}/amend", v1Id)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(amendReq)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("id").asLong();

        Long csV2Water = csIdForService(v2Id, waterId);
        String period = YearMonth.now().format(PERIOD_FMT);

        // Cố gửi nhầm contractServiceId của v1 (csV1Elec hoặc csV1Water) khi lập hóa đơn trên v2 -> 400!
        CreateInvoiceRequest staleV1Svc = new CreateInvoiceRequest();
        staleV1Svc.setContractId(v2Id);
        staleV1Svc.setBillingPeriod(period);
        staleV1Svc.setIsDraft(true);
        staleV1Svc.setItems(List.of(InvoiceItemRequest.builder().contractServiceId(csV1Elec).currentIndex(120).build()));
        mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(staleV1Svc)))
                .andExpect(status().isBadRequest());

        staleV1Svc.setItems(List.of(InvoiceItemRequest.builder().contractServiceId(csV1Water).quantity(null).build()));
        mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(staleV1Svc)))
                .andExpect(status().isBadRequest());

        // Tạo DRAFT trên v2 với csV2Water (quantity = null): hiện có 2 người -> 200_000đ
        CreateInvoiceRequest draftReq = new CreateInvoiceRequest();
        draftReq.setContractId(v2Id);
        draftReq.setBillingPeriod(period);
        draftReq.setIsDraft(true);
        draftReq.setItems(List.of(InvoiceItemRequest.builder().contractServiceId(csV2Water).quantity(null).build()));
        Long draftId = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(draftReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.servicesAmount").value(200_000))
                .andReturn().getResponse().getContentAsString()).get("id").asLong();

        // Gỡ m1 khỏi v2 -> sửa DRAFT với quantity = null -> tự tụt xuống 100_000đ
        mockMvc.perform(delete("/api/v1/landlord/contracts/{cid}/tenants/{tid}", v2Id, m1Id).with(asUser(landlordA)))
                .andExpect(status().isOk());
        InvoiceUpdateRequest recalc = new InvoiceUpdateRequest();
        recalc.setItems(List.of(InvoiceItemRequest.builder().contractServiceId(csV2Water).quantity(null).build()));
        mockMvc.perform(put("/api/v1/landlord/invoices/{id}", draftId)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(recalc)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.servicesAmount").value(100_000));

        // Thêm lại m1 và thêm m2 (3 người ở) -> sửa DRAFT -> nhảy lên 300_000đ
        mockMvc.perform(post("/api/v1/landlord/contracts/{cid}/tenants/{tid}", v2Id, m1Id).with(asUser(landlordA)))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/landlord/contracts/{cid}/tenants/{tid}", v2Id, m2Id).with(asUser(landlordA)))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/v1/landlord/invoices/{id}", draftId)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(recalc)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.servicesAmount").value(300_000));
    }

    // ==================== 22. SỬA HÓA ĐƠN XÓA SẠCH DỊCH VỤ & PHỤ THU, LỌC HÓA ĐƠN PHÍA TENANT ====================

    @Test
    @DisplayName("Cập nhật hóa đơn gỡ sạch dịch vụ + phụ thu về chỉ còn tiền phòng; phía khách thuê ẩn DRAFT và lọc chính xác theo INV{id}")
    void updateInvoice_StripToRoomRentOnly_AndTenantSearchExcludesDraft() throws Exception {
        Long buildingId = apiCreateBuilding("Tòa Gỡ Dịch Vụ Hóa Đơn");
        Long wifiId = apiCreateService("Wifi", "INTERNET", "phòng", 100_000L, BillingMethod.FIXED_PER_ROOM);
        Long parkingId = apiCreateService("Xe", "PARKING", "xe", 150_000L, BillingMethod.FIXED_PER_UNIT);
        Long roomId = apiCreateRoom(buildingId, "P602", List.of(wifiId, parkingId), 2);
        Long repId = apiCreateTenant("Khách Lọc Hóa Đơn", "53");

        Tenant rep = tenantRepository.findById(repId).orElseThrow();
        rep.setUser(tenantUser1);
        rep.setLinkStatus(TenantLinkStatus.LINKED);
        tenantRepository.save(rep);
        flushAndClear();

        YearMonth ym = YearMonth.now();
        Long cId = apiCreateContract(
                roomId, repId, List.of(repId), ym.minusMonths(1).atDay(1), ym.plusMonths(5).atEndOfMonth(),
                3_000_000L, 3_000_000L,
                List.of(
                        ContractServiceItemRequest.builder().serviceId(wifiId).build(),
                        ContractServiceItemRequest.builder().serviceId(parkingId).build()));
        Long csWifi = csIdForService(cId, wifiId);
        Long csPark = csIdForService(cId, parkingId);

        // Kỳ N-1: UNPAID có đủ 2 dịch vụ + 1 phụ thu = 3_000_000 + 100_000 + 300_000 + 200_000 = 3_600_000
        CreateInvoiceRequest prevReq = new CreateInvoiceRequest();
        prevReq.setContractId(cId);
        prevReq.setBillingPeriod(ym.minusMonths(1).format(PERIOD_FMT));
        prevReq.setDueDate(LocalDate.now().plusDays(5));
        prevReq.setIsDraft(false);
        prevReq.setItems(List.of(
                InvoiceItemRequest.builder().contractServiceId(csWifi).build(),
                InvoiceItemRequest.builder().contractServiceId(csPark).quantity(2).build()));
        prevReq.setAdjustments(List.of(InvoiceAdjustmentRequest.builder()
                .type(AdjustmentType.SURCHARGE).reason("Phí vệ sinh").amount(200_000L).build()));
        Long unpaidId = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(prevReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAmount").value(3_600_000))
                .andReturn().getResponse().getContentAsString()).get("id").asLong();

        // Tạo DRAFT ở kỳ N -> phía người thuê tuyệt đối không được thấy DRAFT!
        CreateInvoiceRequest curDraft = new CreateInvoiceRequest();
        curDraft.setContractId(cId);
        curDraft.setBillingPeriod(ym.format(PERIOD_FMT));
        curDraft.setIsDraft(true);
        mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(curDraft)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/tenant/invoices").with(asUser(tenantUser1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].id").value(unpaidId));

        mockMvc.perform(get("/api/v1/tenant/invoices")
                        .param("keyword", "INV" + unpaidId)
                        .with(asUser(tenantUser1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)));

        // Hủy DRAFT kỳ N để mở khóa sửa hóa đơn kỳ N-1 theo Cách 2a, rồi xóa sạch items + adjustments
        Long draftId = invoiceRepository.findAll().stream()
                .filter(i -> i.getContract().getId().equals(cId) && i.getStatus() == InvoiceStatus.DRAFT)
                .findFirst().orElseThrow().getId();
        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/cancel", draftId)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cancelReason\":\"Dọn nháp\"}"))
                .andExpect(status().isOk());

        InvoiceUpdateRequest stripAll = new InvoiceUpdateRequest();
        stripAll.setItems(List.of());
        stripAll.setAdjustments(List.of());
        mockMvc.perform(put("/api/v1/landlord/invoices/{id}", unpaidId)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(stripAll)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.servicesAmount").value(0))
                .andExpect(jsonPath("$.totalAmount").value(3_000_000))
                .andExpect(jsonPath("$.items", hasSize(1))); // Chỉ còn ROOM_RENT
    }

    // ==================== 23. THANH LÝ NGAY NGÀY ĐẦU TIÊN (CHƯA CÓ HÓA ĐƠN THÁNG) & GIẢM GIÁ ÂM VỀ 0 -> KÝ LẠI ====================

    @Test
    @DisplayName("Thanh lý ngay trong ngày đầu chưa lập hóa đơn tháng: giảm giá vượt tiền điện -> totalAmount=0, hoàn đủ 100% cọc & ký lại phòng ngay")
    void terminateDayOneWithoutMonthlyInvoice_ExcessDiscountClampsToZeroAndReRentsImmediately() throws Exception {
        Long buildingId = apiCreateBuilding("Tòa Bùng Kèo Ngày Đầu");
        Long elecId = apiCreateService("Điện", "ELECTRICITY", "kWh", 3500L, BillingMethod.METER_INDEX);
        Long roomId = apiCreateRoom(buildingId, "P603", List.of(elecId), 2);
        Long rep1Id = apiCreateTenant("Khách Bùng Kèo", "54");
        Long rep2Id = apiCreateTenant("Khách Mới Vào Ngay", "55");

        Tenant t1 = tenantRepository.findById(rep1Id).orElseThrow();
        t1.setUser(tenantUser1);
        t1.setLinkStatus(TenantLinkStatus.LINKED);
        tenantRepository.save(t1);
        flushAndClear();

        Long c1Id = apiCreateContract(
                roomId, rep1Id, List.of(rep1Id), LocalDate.now(), LocalDate.now().plusMonths(6),
                3_000_000L, 3_000_000L,
                List.of(ContractServiceItemRequest.builder().serviceId(elecId).initialIndex(100).build()));
        Long csElecId = csIdForService(c1Id, elecId);

        mockMvc.perform(get("/api/v1/landlord/contracts/{id}/termination-preview", c1Id).with(asUser(landlordA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.canTerminate").value(true))
                .andExpect(jsonPath("$.monthlyInvoiceExists").value(false))
                .andExpect(jsonPath("$.residentCount").value(1));

        ContractTerminateRequest termReq = new ContractTerminateRequest();
        termReq.setAlreadyRefunded(false);
        termReq.setNote("Chuyển đi trong ngày đầu");
        termReq.setItems(List.of(InvoiceItemRequest.builder().contractServiceId(csElecId).currentIndex(115).build()));
        termReq.setAdjustments(List.of(InvoiceAdjustmentRequest.builder()
                .type(AdjustmentType.DISCOUNT).reason("Hỗ trợ hủy phòng").amount(500_000L).build()));

        Long termInvId = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/contracts/{id}/terminate", c1Id)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(termReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.servicesAmount").value(15 * 3500L))
                .andExpect(jsonPath("$.totalAmount").value(0))
                .andExpect(jsonPath("$.refundAmount").value(3_000_000))
                .andExpect(jsonPath("$.status").value("PENDING_REFUND"))
                .andReturn().getResponse().getContentAsString()).get("id").asLong();

        flushAndClear();
        assertEquals(100, contractUtilityServiceRepository.findById(csElecId).orElseThrow().getLastIndex());

        // Khách thuê thấy hóa đơn PENDING_REFUND -> chủ trọ xác nhận hoàn tiền -> REFUND
        mockMvc.perform(get("/api/v1/tenant/invoices").with(asUser(tenantUser1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].status").value("PENDING_REFUND"));

        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/confirm-refund", termInvId).with(asUser(landlordA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REFUND"));

        // Ký hợp đồng mới cho phòng vừa trả ngay lập tức
        Long c2Id = apiCreateContract(
                roomId, rep2Id, List.of(rep2Id), LocalDate.now(), LocalDate.now().plusMonths(12),
                3_200_000L, 3_200_000L, List.of());
        assertNotNull(c2Id);
    }

    // ==================== 24. SỬA TÒA NHÀ ĐỒNG BỘ PHÒNG ĐANG THUÊ & TRÙNG TÊN PHÒNG ĐỘC LẬP ====================

    @Test
    @DisplayName("Sửa địa chỉ tòa nhà tự đồng bộ xuống phòng đang OCCUPIED; kiểm tra trùng tên phòng trong cùng tòa và giữa 2 chủ trọ độc lập")
    void updateBuildingSyncsOccupiedRooms_AndRoomNameUniquenessAcrossBuildingsAndStandalone() throws Exception {
        User landlordB = persistUserWithUniquePhone(Role.ROLE_LANDLORD, "Chủ trọ B", 80);
        Long b1 = apiCreateBuilding("Tòa Đồng Bộ 1");
        Long b2 = apiCreateBuilding("Tòa Đồng Bộ 2");

        Long roomId = apiCreateRoom(b1, "P701", List.of(), 2);
        Long repId = apiCreateTenant("Khách P701", "56");
        Long cId = apiCreateContract(
                roomId, repId, List.of(repId), LocalDate.now(), LocalDate.now().plusMonths(6), 3_000_000L, 3_000_000L, List.of());

        // Sửa địa chỉ chi tiết của b1 khi P701 đang OCCUPIED -> địa chỉ phòng & hợp đồng tự đồng bộ!
        BuildingRequest updateB1 = new BuildingRequest();
        updateB1.setName("Tòa Đồng Bộ 1 Mới");
        updateB1.setProvinceId(HANOI_PROVINCE_ID);
        updateB1.setWardId(BA_DINH_WARD_ID);
        updateB1.setAddressDetail("Số 99 Hoàng Hoa Thám Mới");
        updateB1.setNumFloors(6);
        mockMvc.perform(put("/api/v1/landlord/buildings/{id}", b1)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateB1)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/landlord/contracts/{id}", cId).with(asUser(landlordA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.room.fullAddress", containsString("Số 99 Hoàng Hoa Thám Mới")));

        // Trùng tên P701 trong cùng b1 -> 409 ROOM_002; nhưng P701 ở b2 -> 200 OK!
        mockMvc.perform(post("/api/v1/landlord/rooms")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(roomRequest(b1, "P701", List.of(), 2))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ROOM_002"));
        mockMvc.perform(post("/api/v1/landlord/rooms")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(roomRequest(b2, "P701", List.of(), 2))))
                .andExpect(status().isOk());

        // Phòng độc lập trùng tên cùng chủ trọ -> 409 ROOM_002; khác chủ trọ -> 200 OK!
        mockMvc.perform(post("/api/v1/landlord/rooms")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(roomRequest(null, "Độc Lập Chung", List.of(), 2))))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/landlord/rooms")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(roomRequest(null, "Độc Lập Chung", List.of(), 2))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ROOM_002"));
        mockMvc.perform(post("/api/v1/landlord/rooms")
                        .with(asUser(landlordB)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(roomRequest(null, "Độc Lập Chung", List.of(), 2))))
                .andExpect(status().isOk());
    }

    // ==================== 25. THÊM KHÁCH TRÙNG, GỠ ĐẠI DIỆN, GIẢI PHÓNG CCCD SAU THANH LÝ ====================

    @Test
    @DisplayName("Thêm khách đã có trong HĐ -> TNT_005; gỡ đại diện -> TNT_003; CCCD đang thuê bị chặn TNT_002 nhưng sau thanh lý HĐ thì được phép dùng lại CCCD đó")
    void duplicateContractMember_RepresentativeRemoval_AndCccdReuseAfterContractTermination() throws Exception {
        Long buildingId = apiCreateBuilding("Tòa Quản Lý Khách");
        Long roomId = apiCreateRoom(buildingId, "P702", List.of(), 3);
        Long repId = apiCreateTenant("Đại Diện A", "57");
        Long memId = apiCreateTenant("Thành Viên B", "58");
        Long otherId = apiCreateTenant("Khách C", "59");

        Long cId = apiCreateContract(
                roomId, repId, List.of(repId, memId), LocalDate.now(), LocalDate.now().plusMonths(6),
                3_000_000L, 0L, List.of());

        // Thêm lại thành viên đã ở trong hợp đồng -> 400 TNT_005
        mockMvc.perform(post("/api/v1/landlord/contracts/{cid}/tenants/{tid}", cId, memId).with(asUser(landlordA)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("TNT_005"));

        // Gỡ đại diện -> 400 TNT_003
        mockMvc.perform(delete("/api/v1/landlord/contracts/{cid}/tenants/{tid}", cId, repId).with(asUser(landlordA)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("TNT_003"));

        // Tạo hồ sơ mới trùng CCCD với thành viên B đang trong hợp đồng ACTIVE -> 409 TNT_002
        String memCccd = tenantRepository.findById(memId).orElseThrow().getIdCardNumber();
        TenantRequest clashCreate = new TenantRequest();
        clashCreate.setFullName("Trùng CCCD Đang Thuê");
        clashCreate.setPhone("0978889999");
        clashCreate.setIdCardNumber(memCccd);
        mockMvc.perform(post("/api/v1/landlord/tenants")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(clashCreate)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TNT_002"));

        // Thanh lý hợp đồng xong -> CCCD của B được giải phóng khỏi ACTIVE, cập nhật cho Khách C -> 200 OK!
        mockMvc.perform(post("/api/v1/landlord/contracts/{id}/terminate", cId)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());

        TenantRequest reuseCccd = new TenantRequest();
        reuseCccd.setFullName("Khách C Đổi CCCD");
        reuseCccd.setPhone("0978887766");
        reuseCccd.setIdCardNumber(memCccd);
        mockMvc.perform(put("/api/v1/landlord/tenants/{id}", otherId)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reuseCccd)))
                .andExpect(status().isOk());
    }

    // ==================== 26. KHIẾU NẠI / BÁO HỎNG XUYÊN SUỐT V1 (SUPERSEDED) -> V2 (ACTIVE) -> TERMINATED ====================

    @Test
    @DisplayName("Khiếu nại: chặn gửi vào HĐ SUPERSEDED/TERMINATED hoặc người ngoài; Chủ trọ xử lý RESOLVED gửi thông báo & Landlord B bị chặn 404")
    void complaintLifecycle_ActiveOnlyAllowed_LandlordResolutionAndCrossOwnerBlocked() throws Exception {
        User landlordB = persistUserWithUniquePhone(Role.ROLE_LANDLORD, "Chủ trọ B", 81);
        Long buildingId = apiCreateBuilding("Tòa Khiếu Nại");
        Long roomId = apiCreateRoom(buildingId, "P703", List.of(), 2);
        Long repId = apiCreateTenant("Khách Báo Hỏng", "60");

        Tenant t = tenantRepository.findById(repId).orElseThrow();
        t.setUser(tenantUser1);
        t.setLinkStatus(TenantLinkStatus.LINKED);
        tenantRepository.save(t);
        flushAndClear();

        LocalDate start = LocalDate.now();
        Long v1Id = apiCreateContract(
                roomId, repId, List.of(repId), start, start.plusMonths(6), 3_000_000L, 0L, List.of());

        // Amend v1 -> v2 để v1 trở thành SUPERSEDED
        ContractAmendRequest amend = ContractAmendRequest.builder()
                .startDate(start).endDate(start.plusMonths(8)).rentPrice(3_100_000L).amendmentReason("Gia hạn").build();
        Long v2Id = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/contracts/{id}/amend", v1Id)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(amend)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("id").asLong();

        // Gửi khiếu nại vào v1 (SUPERSEDED) hoặc bởi outsider -> 400
        TenantComplaintRequest badV1 = TenantComplaintRequest.builder()
                .contractId(v1Id).type(ComplaintIncidentType.WATER)
                .title("Rò nước").content("Vòi sen bị rỉ nước").urgency(ComplaintSeverity.HIGH).build();
        mockMvc.perform(post("/api/v1/tenant/complaints")
                        .with(asUser(tenantUser1)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(badV1)))
                .andExpect(status().isBadRequest());

        TenantComplaintRequest outsiderReq = TenantComplaintRequest.builder()
                .contractId(v2Id).type(ComplaintIncidentType.SECURITY)
                .title("Phá").content("Không ở phòng này").build();
        mockMvc.perform(post("/api/v1/tenant/complaints")
                        .with(asUser(outsiderUser)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(outsiderReq)))
                .andExpect(status().isBadRequest());

        // Gửi khiếu nại vào v2 (ACTIVE) kèm danh sách ảnh -> 200 OK
        String validJson = String.format(
                "{\"contractId\":%d,\"type\":\"AIR_CONDITIONER\",\"title\":\"Điều hòa không mát\",\"content\":\"Chạy 1 tiếng không lạnh\",\"urgency\":\"URGENT\",\"images\":[\"https://cdn.test/ac1.jpg\",\"https://cdn.test/ac2.jpg\"]}",
                v2Id);
        Long cmpId = objectMapper.readTree(mockMvc.perform(post("/api/v1/tenant/complaints")
                        .with(asUser(tenantUser1)).contentType(MediaType.APPLICATION_JSON).content(validJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn().getResponse().getContentAsString()).get("id").asLong();

        // Người ngoài xem chi tiết -> 403; Chủ trọ B xem/xử lý -> 404 CMP_001
        mockMvc.perform(get("/api/v1/tenant/complaints/{id}", cmpId).with(asUser(outsiderUser)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/landlord/complaints/{id}", cmpId).with(asUser(landlordB)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CMP_001"));

        ComplaintHandleRequest resolveReq = new ComplaintHandleRequest();
        resolveReq.setStatus(ComplaintStatus.RESOLVED);
        resolveReq.setResolutionNote("Đã bơm gas điều hòa");
        mockMvc.perform(put("/api/v1/landlord/complaints/{id}/handle", cmpId)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(resolveReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"))
                .andExpect(jsonPath("$.resolvedAt").isNotEmpty());

        long complaintNotifs = notificationRepository.findAll().stream()
                .filter(n -> n.getUser().getId().equals(tenantUser1.getId())
                        && n.getNotificationType() == NotificationType.COMPLAINT)
                .count();
        assertEquals(1, complaintNotifs);

        // Thanh lý v2 -> gửi khiếu nại vào v2 sau thanh lý phải bị chặn 400
        mockMvc.perform(post("/api/v1/landlord/contracts/{id}/terminate", v2Id)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());

        TenantComplaintRequest afterTerm = TenantComplaintRequest.builder()
                .contractId(v2Id).type(ComplaintIncidentType.ELECTRICITY)
                .title("Hỏng đèn").content("Gửi sau thanh lý").build();
        mockMvc.perform(post("/api/v1/tenant/complaints")
                        .with(asUser(tenantUser1)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(afterTerm)))
                .andExpect(status().isBadRequest());
    }

    // ==================== 27. KIỂM DUYỆT RỦI RO PHÒNG & CHẶN SỬA TRẠNG THÁI KHI ĐANG THUÊ ====================

    @Test
    @DisplayName("Chủ trọ đăng phòng thiếu ảnh -> ROOM_010; mô tả lừa đảo (SĐT + link FB + giá mồi 100k) -> ROOM_008; phòng có HĐ ACTIVE cho sửa giá giữ OCCUPIED nhưng chặn đổi sang AVAILABLE/STOPPED")
    void roomRiskModerationAndActiveContractUpdateRules() throws Exception {
        Long buildingId = apiCreateBuilding("Tòa Kiểm Duyệt");

        // 1. Công khai < 3 ảnh -> 400 ROOM_010
        RoomRequest fewImages = roomRequest(buildingId, "P801", List.of(), 2);
        fewImages.setImageUrls(List.of("https://cdn.test/only1.jpg"));
        mockMvc.perform(post("/api/v1/landlord/rooms")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(fewImages)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ROOM_010"));

        // 2. Điểm rủi ro > 60 (SĐT +25, Link FB +30, Giá < 500k +30 = 85đ) -> 400 ROOM_008
        RoomRequest scamRoom = roomRequest(buildingId, "P802", List.of(), 2);
        scamRoom.setListedPrice(100_000L);
        scamRoom.setDescription("Nhắn Zalo 0987654321 hoặc https://facebook.com/phongtro để giữ chỗ");
        mockMvc.perform(post("/api/v1/landlord/rooms")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(scamRoom)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ROOM_008"));

        // 3. Phòng sạch có hợp đồng ACTIVE: sửa giá giữ OCCUPIED -> 200 OK; cố đổi sang STOPPED hoặc AVAILABLE -> ROOM_004
        Long roomId = apiCreateRoom(buildingId, "P803", List.of(), 2);
        Long repId = apiCreateTenant("Khách P803", "61");
        apiCreateContract(roomId, repId, List.of(repId), LocalDate.now(), LocalDate.now().plusMonths(6),
                3_000_000L, 3_000_000L, List.of());

        RoomRequest safeUpdate = roomRequest(buildingId, "P803", List.of(), 2);
        safeUpdate.setStatus(RoomStatus.OCCUPIED);
        safeUpdate.setListedPrice(3_300_000L);
        mockMvc.perform(put("/api/v1/landlord/rooms/{id}", roomId)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(safeUpdate)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.listedPrice").value(3_300_000));

        for (RoomStatus illegalStatus : List.of(RoomStatus.STOPPED, RoomStatus.AVAILABLE)) {
            RoomRequest badStatus = roomRequest(buildingId, "P803", List.of(), 2);
            badStatus.setStatus(illegalStatus);
            mockMvc.perform(put("/api/v1/landlord/rooms/{id}", roomId)
                            .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(badStatus)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("ROOM_004"));
        }
    }

    // ==================== 28. Ở GHÉP & CHAT NHÓM: ĐÓNG/MỞ/DUYỆT/KICK/RỜI NHÓM ====================

    @Test
    @DisplayName("Ở ghép + Chat nhóm: chặn sharePrice > giá phòng; duyệt -> vào chat nhóm -> kick -> mất quyền chat; người mới vào rồi leave -> chủ đóng bài")
    void roommatePostAndGroupChatSync_ApproveKickLeaveAndOwnershipGuards() throws Exception {
        Long buildingId = apiCreateBuilding("Tòa Ở Ghép");
        Long roomId = apiCreateRoom(buildingId, "P804", List.of(), 3);
        Long repId = apiCreateTenant("Chủ Nhóm Ghép", "62");
        Tenant t = tenantRepository.findById(repId).orElseThrow();
        t.setUser(tenantUser1);
        t.setLinkStatus(TenantLinkStatus.LINKED);
        tenantRepository.save(t);
        flushAndClear();

        apiCreateContract(roomId, repId, List.of(repId), LocalDate.now(), LocalDate.now().plusMonths(6),
                3_000_000L, 3_000_000L, List.of());

        // Cố đặt sharePrice > giá phòng -> 400
        RoommatePostRequest overShare = RoommatePostRequest.builder()
                .title("Giá quá cao").roomId(roomId).sharePrice(BigDecimal.valueOf(3_500_000)).neededRoommates(1).build();
        mockMvc.perform(post("/api/v1/tenant/posts")
                        .with(asUser(tenantUser1)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(overShare)))
                .andExpect(status().isBadRequest());

        // Tạo bài ở ghép hợp lệ (neededRoommates = 1 -> tối đa 2 người kể cả chủ bài)
        RoommatePostRequest validPost = RoommatePostRequest.builder()
                .title("Tìm 1 bạn ở ghép P804")
                .description("Phòng sạch, ở ghép vui vẻ")
                .roomId(roomId)
                .sharePrice(BigDecimal.valueOf(1_500_000))
                .neededRoommates(1)
                .isAutoApprove(false)
                .build();
        Long postId = objectMapper.readTree(mockMvc.perform(post("/api/v1/tenant/posts")
                        .with(asUser(tenantUser1)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validPost)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString()).get("id").asLong();

        // Chủ bài tự ứng tuyển -> 400
        RoommateApplicationRequest selfApply = RoommateApplicationRequest.builder().postId(postId).introMessage("Tự xin").build();
        mockMvc.perform(post("/api/v1/tenant/applications")
                        .with(asUser(tenantUser1)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(selfApply)))
                .andExpect(status().isBadRequest());

        // tenantUser2 nộp đơn -> nộp đúp lần 2 -> 409; outsider nộp đơn thêm
        RoommateApplicationRequest app2Req = RoommateApplicationRequest.builder()
                .postId(postId).introMessage("Xin vào").gender(Gender.MALE).isSmoking(false).isPet(false).build();
        Long app2Id = objectMapper.readTree(mockMvc.perform(post("/api/v1/tenant/applications")
                        .with(asUser(tenantUser2)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(app2Req)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/v1/tenant/applications")
                        .with(asUser(tenantUser2)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(app2Req)))
                .andExpect(status().isConflict());

        RoommateApplicationRequest outsiderAppReq = RoommateApplicationRequest.builder()
                .postId(postId).introMessage("Tôi cũng xin").gender(Gender.MALE).isSmoking(false).isPet(false).build();
        Long outsiderAppId = objectMapper.readTree(mockMvc.perform(post("/api/v1/tenant/applications")
                        .with(asUser(outsiderUser)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(outsiderAppReq)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("id").asLong();

        // outsider không phải chủ bài -> cấm duyệt/đóng hộ (403)
        mockMvc.perform(post("/api/v1/tenant/applications/{id}/approve", app2Id).with(asUser(outsiderUser)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/tenant/posts/{id}/close", postId).with(asUser(outsiderUser)))
                .andExpect(status().isForbidden());

        // Chủ bài duyệt tenantUser2 -> đủ 2/2 -> duyệt thêm outsider bị chặn 400!
        mockMvc.perform(post("/api/v1/tenant/applications/{id}/approve", app2Id).with(asUser(tenantUser1)))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/tenant/applications/{id}/approve", outsiderAppId).with(asUser(tenantUser1)))
                .andExpect(status().isBadRequest());

        // tenantUser2 mở được chat nhóm; outsider bị 403
        mockMvc.perform(get("/api/v1/conversations/roommate-group/{postId}", postId).with(asUser(tenantUser2)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/conversations/roommate-group/{postId}", postId).with(asUser(outsiderUser)))
                .andExpect(status().isForbidden());

        // Kick tenantUser2 -> tenantUser2 mất quyền chat nhóm (403), và bây giờ duyệt được outsider!
        mockMvc.perform(post("/api/v1/tenant/posts/{pid}/applications/{aid}/kick", postId, app2Id)
                        .with(asUser(tenantUser1)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/conversations/roommate-group/{postId}", postId).with(asUser(tenantUser2)))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/tenant/applications/{id}/approve", outsiderAppId).with(asUser(tenantUser1)))
                .andExpect(status().isOk());

        // outsider tự rời nhóm -> mất quyền chat nhóm; chủ bài đóng rồi mở lại + gia hạn 200 OK
        mockMvc.perform(post("/api/v1/tenant/posts/{id}/leave", postId).with(asUser(outsiderUser)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/conversations/roommate-group/{postId}", postId).with(asUser(outsiderUser)))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/tenant/posts/{id}/close", postId).with(asUser(tenantUser1)))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/tenant/posts/{id}/reopen", postId).with(asUser(tenantUser1)))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/tenant/posts/{id}/renew", postId).with(asUser(tenantUser1)))
                .andExpect(status().isOk());
    }

    // ==================== 29. BÁO XẤU CHỦ TRỌ & ADMIN ENFORCE (KHÓA CHỦ TRỌ + DỪNG TẤT CẢ PHÒNG) ====================

    @Test
    @DisplayName("Báo xấu: tự báo xấu -> RPT_003; báo trùng PENDING -> RPT_004; Admin BAN_USER khóa chủ trọ + tất cả phòng & giải quyết toàn bộ đơn PENDING; gọi lại enforce -> RPT_002")
    void reportAndAdminEnforce_SelfDuplicateAndBanCascade() throws Exception {
        Long bId = apiCreateBuilding("Tòa Bị Tố Cáo");
        Long rId = apiCreateRoom(bId, "P805", List.of(), 2);

        // 1. Tự báo xấu chính mình -> RPT_003
        CreateReportRequest selfReport = CreateReportRequest.builder()
                .landlordId(tenantUser1.getId()).violationType(ReportViolationType.OTHER).description("Tự báo").build();
        mockMvc.perform(post("/api/v1/reports")
                        .with(asUser(tenantUser1)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(selfReport)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("RPT_003"));

        // 2. tenantUser1 gửi đơn báo xấu landlordA -> gửi đúp khi đang PENDING -> 409 RPT_004
        CreateReportRequest rpt1 = CreateReportRequest.builder()
                .landlordId(landlordA.getId())
                .violationType(ReportViolationType.DEPOSIT_FRAUD)
                .description("Giữ cọc không hoàn")
                .evidenceImages(List.of("https://cdn.test/ev1.jpg"))
                .build();
        Long report1Id = objectMapper.readTree(mockMvc.perform(post("/api/v1/reports")
                        .with(asUser(tenantUser1)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(rpt1)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/v1/reports")
                        .with(asUser(tenantUser1)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(rpt1)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("RPT_004"));

        // tenantUser2 gửi thêm 1 đơn thứ 2 vào landlordA (vẫn PENDING)
        CreateReportRequest rpt2 = CreateReportRequest.builder()
                .landlordId(landlordA.getId())
                .violationType(ReportViolationType.FAKE_INFO)
                .description("Ảnh phòng sai thực tế")
                .build();
        Long report2Id = objectMapper.readTree(mockMvc.perform(post("/api/v1/reports")
                        .with(asUser(tenantUser2)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(rpt2)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("id").asLong();

        // Người không phải ADMIN cố enforce -> 403
        EnforceReportRequest banReq = EnforceReportRequest.builder()
                .action(ReportEnforceAction.BAN_USER).conclusionNote("Xác minh lừa đảo cọc").build();
        mockMvc.perform(post("/api/v1/admin/reports/{id}/enforce", report1Id)
                        .with(asUser(tenantUser1)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(banReq)))
                .andExpect(status().isForbidden());

        // ADMIN xử lý BAN_USER trên report1 -> khóa landlordA, phòng chuyển STOPPED + REJECTED, cả report2 cũng tự RESOLVED!
        mockMvc.perform(post("/api/v1/admin/reports/{id}/enforce", report1Id)
                        .with(asUser(admin)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(banReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"));

        flushAndClear();
        User bannedLandlord = userRepository.findById(landlordA.getId()).orElseThrow();
        assertEquals(UserStatus.LOCKED, bannedLandlord.getStatus());
        Room stoppedRoom = roomRepository.findById(rId).orElseThrow();
        assertEquals(RoomStatus.STOPPED, stoppedRoom.getStatus());
        assertFalse(Boolean.TRUE.equals(stoppedRoom.getIsPublic()));

        // Enforce lại report1 hoặc report2 đã RESOLVED -> 400 RPT_002
        mockMvc.perform(post("/api/v1/admin/reports/{id}/enforce", report1Id)
                        .with(asUser(admin)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(banReq)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("RPT_002"));
        mockMvc.perform(post("/api/v1/admin/reports/{id}/enforce", report2Id)
                        .with(asUser(admin)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(banReq)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("RPT_002"));
    }

    // ==================== 30. CHAT TRỰC TIẾP GỬI TEXT & ẢNH, CHỐNG TẠO TRÙNG & CHẶN NGƯỜI NGOÀI ====================

    @Test
    @DisplayName("Chat trực tiếp: gọi mở chat 2 chiều ra đúng 1 conversationId (directKey); gửi được TEXT & IMAGE; người ngoài đọc/gửi/mark-read đều 403")
    void conversationDirect_IdempotentDirectKey_TextAndImageMessages_OutsiderForbidden() throws Exception {
        // Không cho phép tự chat với chính mình -> 400
        mockMvc.perform(post("/api/v1/conversations/direct")
                        .with(asUser(tenantUser1)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new StartConversationRequest(tenantUser1.getId()))))
                .andExpect(status().isBadRequest());

        // Mở chat từ tenantUser1 -> landlordA và ngược lại landlordA -> tenantUser1 phải trả ĐÚNG 1 conversationId!
        Long conv1Id = objectMapper.readTree(mockMvc.perform(post("/api/v1/conversations/direct")
                        .with(asUser(tenantUser1)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new StartConversationRequest(landlordA.getId()))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("id").asLong();

        Long conv2Id = objectMapper.readTree(mockMvc.perform(post("/api/v1/conversations/direct")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new StartConversationRequest(tenantUser1.getId()))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("id").asLong();

        assertEquals(conv1Id, conv2Id);

        // Gửi TEXT và IMAGE
        mockMvc.perform(post("/api/v1/conversations/{id}/messages", conv1Id)
                        .with(asUser(tenantUser1)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SendMessageRequest("Chào chủ trọ", MessageType.TEXT))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("TEXT"));

        mockMvc.perform(post("/api/v1/conversations/{id}/messages", conv1Id)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new SendMessageRequest("https://cdn.test/qr-bank.png", MessageType.IMAGE))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("IMAGE"))
                .andExpect(jsonPath("$.content").value("https://cdn.test/qr-bank.png"));

        mockMvc.perform(get("/api/v1/conversations/{id}/messages", conv1Id).with(asUser(tenantUser1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        // Người ngoài (outsiderUser) đọc, gửi, đánh dấu đã đọc -> 403
        mockMvc.perform(get("/api/v1/conversations/{id}/messages", conv1Id).with(asUser(outsiderUser)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/conversations/{id}/messages", conv1Id)
                        .with(asUser(outsiderUser)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SendMessageRequest("Nghe lén", MessageType.TEXT))))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/conversations/{id}/read", conv1Id).with(asUser(outsiderUser)))
                .andExpect(status().isForbidden());
    }

    // ==================== 31. CHUYỂN TÒA <-> ĐỘC LẬP, XÓA PHÒNG ĐỘC LẬP, ĐỔI TRẠNG THÁI STOPPED <-> AVAILABLE ====================

    @Test
    @DisplayName("Phòng trống: chuyển Tòa A -> Tòa B -> tách Độc lập -> xóa Tòa A -> gộp lại Tòa B -> chuyển STOPPED chặn tạo HĐ -> mở AVAILABLE tạo HĐ OK; xóa phòng độc lập sạch sẽ")
    void roomMoveBetweenBuildingsAndStandalone_StoppedBlocksContract_AndDeleteStandaloneRoomWorks() throws Exception {
        Long bA = apiCreateBuilding("Tòa A Di Chuyển");
        Long bB = apiCreateBuilding("Tòa B Đích Đến");
        Long s1 = apiCreateService("Wifi Di Chuyển", "INTERNET", "phòng", 100_000L, BillingMethod.FIXED_PER_ROOM);

        // 1. Tạo phòng độc lập chưa từng có HĐ -> xóa trực tiếp phải 200 OK (dọn ảnh & audit log & services)
        Long standaloneTempId = apiCreateRoom(null, "Phòng Độc Lập Xóa", List.of(s1), 2);
        mockMvc.perform(delete("/api/v1/landlord/rooms/{id}", standaloneTempId).with(asUser(landlordA)))
                .andExpect(status().isOk());

        // 2. Tạo phòng P901 trong Tòa A -> chuyển sang Tòa B -> tách ra Độc lập -> xóa Tòa A thành công -> gộp lại vào Tòa B
        Long roomId = apiCreateRoom(bA, "P901", List.of(s1), 2);
        mockMvc.perform(put("/api/v1/landlord/rooms/{id}", roomId)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(roomRequest(bB, "P901", List.of(s1), 2))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.buildingId").value(bB));

        // Tách độc lập
        mockMvc.perform(put("/api/v1/landlord/rooms/{id}", roomId)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(roomRequest(null, "P901", List.of(s1), 2))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.buildingId").doesNotExist());

        // Tòa A không còn phòng nào -> xóa Tòa A 200 OK!
        mockMvc.perform(delete("/api/v1/landlord/buildings/{id}", bA).with(asUser(landlordA)))
                .andExpect(status().isOk());

        // Gộp lại vào Tòa B & chuyển trạng thái phòng sang STOPPED
        RoomRequest stopInB = roomRequest(bB, "P901", List.of(s1), 2);
        stopInB.setStatus(RoomStatus.STOPPED);
        mockMvc.perform(put("/api/v1/landlord/rooms/{id}", roomId)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(stopInB)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("STOPPED"));

        // Thử tạo hợp đồng trên phòng đang STOPPED -> bị chặn 400 ROOM_003
        Long repId = apiCreateTenant("Khách Thuê P901", "70");
        ContractCreateRequest onStopped = createContractPayload(
                roomId, repId, List.of(repId), LocalDate.now(), LocalDate.now().plusMonths(6),
                3_000_000L, 3_000_000L, List.of());
        mockMvc.perform(post("/api/v1/landlord/contracts")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(onStopped)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ROOM_003"));

        // Mở lại AVAILABLE -> ký hợp đồng 200 OK
        RoomRequest reopen = roomRequest(bB, "P901", List.of(s1), 2);
        reopen.setStatus(RoomStatus.AVAILABLE);
        mockMvc.perform(put("/api/v1/landlord/rooms/{id}", roomId)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reopen)))
                .andExpect(status().isOk());

        apiCreateContract(roomId, repId, List.of(repId), LocalDate.now(), LocalDate.now().plusMonths(6),
                3_000_000L, 3_000_000L, List.of());
    }

    // ==================== 32. SỬA & XÓA DỊCH VỤ QUA ĐỜI HỢP ĐỒNG: CHỌN LỆCH S1/S2, AMEND BỎ S2 VẪN KHÓA XÓA S2 ====================

    @Test
    @DisplayName("Dịch vụ: gắn S1+S2 vào phòng, hợp đồng chỉ ký S1 -> gỡ S2 khỏi phòng là xóa được S2; nếu v1 đã ký S2 rồi v2 amend bỏ S2 thì v1 vẫn khóa xóa S2 (SRV_003)")
    void serviceDeletionAndMutationRules_DetachedRoomServiceDeletable_AmendedAwayHistoryServiceProtected() throws Exception {
        Long buildingId = apiCreateBuilding("Tòa Quản Lý Dịch Vụ");
        Long s1 = apiCreateService("Điện Gốc", "ELECTRICITY", "kWh", 3500L, BillingMethod.METER_INDEX);
        Long s2OnlyRoom = apiCreateService("Cáp TV Không Ký", "OTHER", "phòng", 80_000L, BillingMethod.FIXED_PER_ROOM);
        Long s3AmendedOut = apiCreateService("Gửi Xe Sắp Bỏ", "PARKING", "xe", 100_000L, BillingMethod.FIXED_PER_UNIT);

        // Chặn tạo/sửa trùng tên dịch vụ của cùng chủ trọ -> 409 SRV_002
        UtilityServiceRequest dupName = new UtilityServiceRequest();
        dupName.setName("Điện Gốc");
        dupName.setCategory("ELECTRICITY");
        dupName.setUnit("kWh");
        dupName.setUnitPrice(4000L);
        dupName.setBillingMethod(BillingMethod.METER_INDEX);
        mockMvc.perform(post("/api/v1/landlord/services")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dupName)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("SRV_002"));

        UtilityServiceRequest renameCollide = new UtilityServiceRequest();
        renameCollide.setName("Điện Gốc");
        renameCollide.setCategory("OTHER");
        renameCollide.setUnit("phòng");
        renameCollide.setUnitPrice(80_000L);
        renameCollide.setBillingMethod(BillingMethod.FIXED_PER_ROOM);
        mockMvc.perform(put("/api/v1/landlord/services/{id}", s2OnlyRoom)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(renameCollide)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("SRV_002"));

        // Phòng gắn s1 + s2 + s3; nhưng hợp đồng v1 CHỈ ký s1 + s3 (không ký s2)
        Long roomId = apiCreateRoom(buildingId, "P902", List.of(s1, s2OnlyRoom, s3AmendedOut), 2);
        Long repId = apiCreateTenant("Khách Dịch Vụ", "71");
        LocalDate start = LocalDate.now();
        Long v1Id = apiCreateContract(
                roomId, repId, List.of(repId), start, start.plusMonths(6), 3_000_000L, 3_000_000L,
                List.of(
                        ContractServiceItemRequest.builder().serviceId(s1).initialIndex(100).build(),
                        ContractServiceItemRequest.builder().serviceId(s3AmendedOut).build()));

        // Chỉnh sửa serviceIds của phòng khi hợp đồng ACTIVE -> cho phép, chỉ còn s1 trên phòng, đồng thời không làm mất dịch vụ trong HĐ!
        RoomRequest detachS2AndS3FromRoom = roomRequest(buildingId, "P902", List.of(s1), 2);
        detachS2AndS3FromRoom.setStatus(RoomStatus.OCCUPIED);
        mockMvc.perform(put("/api/v1/landlord/rooms/{id}", roomId)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(detachS2AndS3FromRoom)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.serviceIds", hasSize(1)));

        // s2OnlyRoom chưa từng nằm trong ContractUtilityService -> đã gỡ khỏi phòng nên XÓA ĐƯỢC 200 OK!
        mockMvc.perform(delete("/api/v1/landlord/services/{id}", s2OnlyRoom).with(asUser(landlordA)))
                .andExpect(status().isOk());

        // Amend v1 -> v2: bỏ s3AmendedOut ra khỏi hợp đồng v2 (services = []) -> dù s3 không còn ở phòng lẫn bản ACTIVE v2, v1 vẫn giữ lịch sử nên CẤM XÓA s3 (SRV_003)!
        ContractAmendRequest dropAllSvcs = ContractAmendRequest.builder()
                .startDate(start).endDate(start.plusMonths(8)).rentPrice(3_300_000L)
                .amendmentReason("Khoán gọn không dùng s3 nữa").services(List.of()).build();
        Long v2Id = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/contracts/{id}/amend", v1Id)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dropAllSvcs)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.services", hasSize(0)))
                .andReturn().getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(delete("/api/v1/landlord/services/{id}", s3AmendedOut).with(asUser(landlordA)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("SRV_003"));

        // Sửa giá gốc s1 -> 4500đ, rồi amend v2 -> v3 chọn lại s1 KHÔNG truyền appliedUnitPrice -> v3 ăn giá mới 4500đ!
        UtilityServiceRequest raiseS1 = new UtilityServiceRequest();
        raiseS1.setName("Điện Giá Mới");
        raiseS1.setCategory("ELECTRICITY");
        raiseS1.setUnit("kWh");
        raiseS1.setUnitPrice(4500L);
        raiseS1.setBillingMethod(BillingMethod.METER_INDEX);
        mockMvc.perform(put("/api/v1/landlord/services/{id}", s1)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(raiseS1)))
                .andExpect(status().isOk());

        ContractAmendRequest reAddS1 = ContractAmendRequest.builder()
                .startDate(start).endDate(start.plusMonths(9)).rentPrice(3_300_000L)
                .amendmentReason("Thêm lại Điện theo giá mới")
                .services(List.of(ContractServiceItemRequest.builder().serviceId(s1).initialIndex(120).build()))
                .build();
        mockMvc.perform(post("/api/v1/landlord/contracts/{id}/amend", v2Id)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reAddS1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.services[0].serviceName").value("Điện Giá Mới"))
                .andExpect(jsonPath("$.services[0].appliedUnitPrice").value(4500))
                .andExpect(jsonPath("$.services[0].lastIndex").value(120));
    }

    // ==================== 33. PHÒNG TRỐNG ĐÃ CÓ BÀI ĐĂNG Ở GHÉP -> THỬ XÓA PHÒNG ====================

    @Test
    @DisplayName("[Phát hiện lỗi khóa ngoại nếu chưa xử lý] Phòng trống đang có RoommatePost trỏ tới -> xóa phòng phải báo lỗi nghiệp vụ hoặc dọn sạch, không văng 500")
    void deleteAvailableRoomWithExistingRoommatePost_DoesNotCrashWith500() throws Exception {
        Long buildingId = apiCreateBuilding("Tòa Phòng Có Bài Ở Ghép");
        Long roomId = apiCreateRoom(buildingId, "P903", List.of(), 2);

        // Một user tạo bài đăng ở ghép gắn roomId này (khi phòng chưa có hợp đồng)
        RoommatePostRequest postReq = RoommatePostRequest.builder()
                .title("Phòng sắp xóa").roomId(roomId).sharePrice(BigDecimal.valueOf(1_500_000)).neededRoommates(1).build();
        mockMvc.perform(post("/api/v1/tenant/posts")
                        .with(asUser(tenantUser1)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(postReq)))
                .andExpect(status().isOk());
        flushAndClear(); // Mô phỏng HTTP request kết thúc & commit riêng biệt

        // Chủ trọ bấm xóa phòng trống này -> ép flush để bắt lỗi FK thật như khi transaction HTTP commit!
        int status = mockMvc.perform(delete("/api/v1/landlord/rooms/{id}", roomId).with(asUser(landlordA)))
                .andReturn().getResponse().getStatus();
        assertNotEquals(500, status, "Xóa phòng đang có roommate_posts trỏ tới không được văng 500 Internal Server Error");
        if (status == 200) {
            flushAndClear();
        }
    }

    // ==================== 34. CHẶN DỮ LIỆU CHÉO CHỦ TRỌ & INPUT BẬY KHI TẠO HỢP ĐỒNG ====================

    @Test
    @DisplayName("Tạo hợp đồng bậy: ngày kết thúc <= ngày bắt đầu (CTR_004), giá/cọc âm, mượn roomId / representativeId / tenantIds / serviceId của chủ trọ khác -> tất cả bị chặn")
    void createContract_BadDatesNegativeMoneyAndCrossLandlordRefs_AllBlocked() throws Exception {
        User landlordB = persistUserWithUniquePhone(Role.ROLE_LANDLORD, "Chủ trọ B", 82);
        Long bA = apiCreateBuilding("Tòa Chủ A");
        Long rA = apiCreateRoom(bA, "PA01", List.of(), 2);
        Long tA = apiCreateTenant("Khách Chủ A", "72");

        // Tạo tài nguyên thuộc Chủ trọ B bằng repository helper
        Building bB = persistBuilding(landlordB, "Tòa Chủ B");
        Room rB = persistRoom(bB, landlordB, "PB01", RoomStatus.AVAILABLE);
        Tenant tB = persistTenant(landlordB, "Khách Chủ B", null, TenantLinkStatus.NOT_LINKED);
        UtilityService sB = persistService(landlordB, "Điện Chủ B", "kWh", 3500L, BillingMethod.METER_INDEX);
        flushAndClear();

        LocalDate today = LocalDate.now();

        // 1. endDate == startDate và endDate < startDate -> 400 CTR_004
        mockMvc.perform(post("/api/v1/landlord/contracts")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                createContractPayload(rA, tA, List.of(tA), today, today, 3_000_000L, 0L, List.of()))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CTR_004"));

        mockMvc.perform(post("/api/v1/landlord/contracts")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                createContractPayload(rA, tA, List.of(tA), today, today.minusDays(1), 3_000_000L, 0L, List.of()))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CTR_004"));

        // 2. Tiền thuê âm / Tiền cọc âm -> 400
        mockMvc.perform(post("/api/v1/landlord/contracts")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                createContractPayload(rA, tA, List.of(tA), today, today.plusMonths(6), -1L, 0L, List.of()))))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/v1/landlord/contracts")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                createContractPayload(rA, tA, List.of(tA), today, today.plusMonths(6), 3_000_000L, -100L, List.of()))))
                .andExpect(status().isBadRequest());

        // 3. Mượn roomId của Chủ B -> 404 ROOM_001
        mockMvc.perform(post("/api/v1/landlord/contracts")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                createContractPayload(rB.getId(), tA, List.of(tA), today, today.plusMonths(6), 3_000_000L, 0L, List.of()))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ROOM_001"));

        // 4. Mượn representativeTenantId của Chủ B -> 404 TNT_001
        mockMvc.perform(post("/api/v1/landlord/contracts")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                createContractPayload(rA, tB.getId(), List.of(tB.getId()), today, today.plusMonths(6), 3_000_000L, 0L, List.of()))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TNT_001"));

        // 5. Đại diện hợp lệ tA nhưng nhét kèm tB (khách của Chủ B) vào tenantIds -> 404 TNT_001
        mockMvc.perform(post("/api/v1/landlord/contracts")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                createContractPayload(rA, tA, List.of(tA, tB.getId()), today, today.plusMonths(6), 3_000_000L, 0L, List.of()))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TNT_001"));

        // 6. Kẹp serviceId của Chủ B -> 404 SRV_001
        mockMvc.perform(post("/api/v1/landlord/contracts")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                createContractPayload(rA, tA, List.of(tA), today, today.plusMonths(6), 3_000_000L, 0L,
                                        List.of(ContractServiceItemRequest.builder().serviceId(sB.getId()).initialIndex(0).build())))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("SRV_001"));
    }

    // ==================== 35. SỬA HỢP ĐỒNG VỚI NGÀY BẬY & KÝ LẠI CHUỖI V1->TERMINATE->V1 MỚI->AMEND ====================

    @Test
    @DisplayName("Amend với endDate <= startDate -> CTR_004; sau khi thanh lý hợp đồng v2 -> ký hợp đồng hoàn toàn mới -> amend tiếp phiên bản mới vẫn bắt đầu version=2")
    void amendBadDatesBlocked_AndNewContractAfterTerminationStartsFreshVersionChain() throws Exception {
        Long bId = apiCreateBuilding("Tòa Đời Hợp Đồng Mới");
        Long roomId = apiCreateRoom(bId, "P904", List.of(), 2);
        Long rep1 = apiCreateTenant("Khách Đời 1", "73");
        Long rep2 = apiCreateTenant("Khách Đời 2", "74");

        LocalDate start = LocalDate.now();
        Long c1v1 = apiCreateContract(roomId, rep1, List.of(rep1), start, start.plusMonths(6), 3_000_000L, 3_000_000L, List.of());

        // Amend endDate <= startDate -> 400 CTR_004
        ContractAmendRequest badDates = ContractAmendRequest.builder()
                .startDate(start).endDate(start).rentPrice(3_200_000L).amendmentReason("Ngày sai").build();
        mockMvc.perform(post("/api/v1/landlord/contracts/{id}/amend", c1v1)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(badDates)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CTR_004"));

        // Amend hợp lệ c1v1 -> c1v2 -> thanh lý c1v2
        ContractAmendRequest goodAmend = ContractAmendRequest.builder()
                .startDate(start).endDate(start.plusMonths(9)).rentPrice(3_200_000L).amendmentReason("Tăng giá").build();
        Long c1v2 = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/contracts/{id}/amend", c1v1)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(goodAmend)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/v1/landlord/contracts/{id}/terminate", c1v2)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"alreadyRefunded\":true}"))
                .andExpect(status().isOk());

        // Ký hợp đồng hoàn toàn mới c2v1 cho Khách Đời 2 -> rootContractId = c2v1, version = 1 -> amend lên c2v2 thì version = 2 & history chỉ có 2 bản!
        Long c2v1 = apiCreateContract(roomId, rep2, List.of(rep2), start, start.plusMonths(6), 3_500_000L, 3_500_000L, List.of());
        Long c2v2 = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/contracts/{id}/amend", c2v1)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(goodAmend)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(2))
                .andExpect(jsonPath("$.rootContractId").value(c2v1))
                .andReturn().getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/v1/landlord/contracts/{id}/history", c2v2).with(asUser(landlordA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
        mockMvc.perform(get("/api/v1/landlord/contracts/{id}/history", c1v2).with(asUser(landlordA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    // ==================== 36. NGƯỜI DÙNG "NGU NGƠ" TẠO - SỬA - XÓA LOẠN XẠ MỌI THỨ ====================

    @Test
    @DisplayName("Người dùng ngu ngơ bấm loạn xạ: tạo tòa -> tạo/sửa/xóa phòng -> tạo/sửa/xóa dịch vụ -> ký HĐ -> bấm xóa bừa mọi thứ -> lập/thu/hủy nháp loạn trình tự -> thanh lý -> ký lại -> không bao giờ 500")
    void cluelessMonkey_RandomCreateEditDeleteOutOfOrderLoop_NeverReturns500() throws Exception {
        // 1. Tạo tòa -> sửa tên rỗng (400) -> sửa địa chỉ bậy (400) -> sửa hợp lệ
        Long b1 = apiCreateBuilding("Tòa Loạn 1");
        Long b2 = apiCreateBuilding("Tòa Loạn 2");
        BuildingRequest badBlank = new BuildingRequest();
        badBlank.setName("   ");
        badBlank.setProvinceId(HANOI_PROVINCE_ID);
        badBlank.setWardId(BA_DINH_WARD_ID);
        badBlank.setAddressDetail("123");
        badBlank.setNumFloors(2);
        mockMvc.perform(put("/api/v1/landlord/buildings/{id}", b1)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(badBlank)))
                .andExpect(status().isBadRequest());

        // 2. Tạo 2 dịch vụ -> tạo phòng gắn 2 dịch vụ -> bấm xóa ngay dịch vụ khi đang gắn phòng (400) -> xóa thẳng phòng (200 OK!) -> bây giờ xóa S2 (200 OK!)
        Long s1 = apiCreateService("Điện Loạn", "ELECTRICITY", "kWh", 3500L, BillingMethod.METER_INDEX);
        Long s2 = apiCreateService("Rác Loạn", "OTHER", "phòng", 30_000L, BillingMethod.FIXED_PER_ROOM);
        Long tempRoom = apiCreateRoom(b1, "P_XoaNgay", List.of(s1, s2), 2);
        mockMvc.perform(delete("/api/v1/landlord/services/{id}", s2).with(asUser(landlordA)))
                .andExpect(status().isBadRequest());
        mockMvc.perform(delete("/api/v1/landlord/rooms/{id}", tempRoom).with(asUser(landlordA)))
                .andExpect(status().isOk());
        flushAndClear();
        mockMvc.perform(delete("/api/v1/landlord/services/{id}", s2).with(asUser(landlordA)))
                .andExpect(status().isOk());

        // 3. Tạo phòng P_Chinh + khách K1 -> ký hợp đồng C1 -> bấm xóa bừa P_Chinh, b1, s1, K1 -> tất cả 400!
        Long roomId = apiCreateRoom(b1, "P_Chinh", List.of(s1), 2);
        Long k1 = apiCreateTenant("Khách Ngu Ngơ", "80");
        LocalDate start = LocalDate.now().withDayOfMonth(1);
        Long c1 = apiCreateContract(
                roomId, k1, List.of(k1), start, start.plusMonths(6), 3_000_000L, 3_000_000L,
                List.of(ContractServiceItemRequest.builder().serviceId(s1).initialIndex(10).build()));
        Long cs1 = csIdForService(c1, s1);

        mockMvc.perform(delete("/api/v1/landlord/rooms/{id}", roomId).with(asUser(landlordA))).andExpect(status().isBadRequest());
        mockMvc.perform(delete("/api/v1/landlord/buildings/{id}", b1).with(asUser(landlordA))).andExpect(status().isBadRequest());
        mockMvc.perform(delete("/api/v1/landlord/services/{id}", s1).with(asUser(landlordA))).andExpect(status().isBadRequest());
        mockMvc.perform(delete("/api/v1/landlord/tenants/{id}", k1).with(asUser(landlordA))).andExpect(status().isBadRequest());

        // 4. Bấm tạo hóa đơn ID hợp đồng ma / ID hóa đơn ma / thu tiền khi chưa có hóa đơn -> 404
        mockMvc.perform(get("/api/v1/landlord/invoices/{id}", 9999999L).with(asUser(landlordA)))
                .andExpect(status().isNotFound());
        mockMvc.perform(put("/api/v1/landlord/invoices/{id}", 9999999L)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/v1/landlord/contracts/{id}/terminate", 9999999L)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isNotFound());

        // 5. Tạo Nháp -> bấm thu tiền vào Nháp (400) -> bấm thanh lý khi còn Nháp (400) -> ban hành -> thu 1tr -> cố hủy (400) -> thu nốt 2tr -> thanh lý -> xóa P_Chinh vẫn 400 (ROOM_005)!
        CreateInvoiceRequest draft = new CreateInvoiceRequest();
        draft.setContractId(c1);
        draft.setBillingPeriod(start.format(PERIOD_FMT));
        draft.setDueDate(LocalDate.now().plusDays(5));
        draft.setIsDraft(true);
        draft.setItems(List.of(InvoiceItemRequest.builder().contractServiceId(cs1).currentIndex(10).build()));
        Long invId = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(draft)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/payment", invId)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentAmount\":1000}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/v1/landlord/contracts/{id}/terminate", c1)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(put("/api/v1/landlord/invoices/{id}/publish", invId).with(asUser(landlordA)))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/payment", invId)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentAmount\":1000000}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/cancel", invId)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cancelReason\":\"Ngu ngơ bấm hủy\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/payment", invId)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentAmount\":2000000}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/landlord/contracts/{id}/terminate", c1)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"alreadyRefunded\":true}"))
                .andExpect(status().isOk());

        // Chuyển phòng trống sang tòa khác sau thanh lý? Cho phép sửa tòa, nhưng KHÔNG được xóa b1 (vẫn còn hợp đồng cũ thuộc tòa? Thực tế b1 giờ không còn room nào nếu chuyển roomId sang b2!)
        // Ký lại C2 -> tạo nháp -> hủy nháp -> thanh lý lại thành công!
        Long c2 = apiCreateContract(roomId, k1, List.of(k1), start, start.plusMonths(6), 3_200_000L, 0L, List.of());
        CreateInvoiceRequest d2 = new CreateInvoiceRequest();
        d2.setContractId(c2);
        d2.setBillingPeriod(start.plusMonths(1).format(PERIOD_FMT));
        d2.setIsDraft(true);
        Long inv2Id = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(d2)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("id").asLong();
        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/cancel", inv2Id)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cancelReason\":\"Hủy nháp C2\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/landlord/contracts/{id}/terminate", c2)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());

        // Tòa b2 chưa từng có phòng nào -> xóa sạch 200 OK
        mockMvc.perform(delete("/api/v1/landlord/buildings/{id}", b2).with(asUser(landlordA)))
                .andExpect(status().isOk());
    }

    // ==================== 37. TÌM KIẾM CÔNG KHAI & ADMIN KIỂM DUYỆT PHÒNG (APPROVE / REJECT / AUDIT LOGS) ====================

    @Test
    @DisplayName("Tìm kiếm công khai & Kiểm duyệt Admin: chỉ hiển thị phòng AVAILABLE APPROVED; Admin reject -> biến mất khỏi search; approve -> hiện lại & lưu audit-logs")
    void publicSearchAndAdminRoomModeration_RejectHidesApproveRestoresAndAuditLogged() throws Exception {
        Long bId = apiCreateBuilding("Tòa Công Khai Search");
        Long rPublic = apiCreateRoom(bId, "Phòng Công Khai X1", List.of(), 2);
        Long rStopped = apiCreateRoom(bId, "Phòng Đóng X2", List.of(), 2);
        Long rOccupied = apiCreateRoom(bId, "Phòng Đang Thuê X3", List.of(), 2);

        RoomRequest stopReq = roomRequest(bId, "Phòng Đóng X2", List.of(), 2);
        stopReq.setStatus(RoomStatus.STOPPED);
        mockMvc.perform(put("/api/v1/landlord/rooms/{id}", rStopped)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(stopReq)))
                .andExpect(status().isOk());

        Long repId = apiCreateTenant("Khách Thuê X3", "81");
        apiCreateContract(rOccupied, repId, List.of(repId), LocalDate.now(), LocalDate.now().plusMonths(6),
                3_000_000L, 3_000_000L, List.of());

        // GET & POST public search lọc theo landlordId -> chỉ thấy rPublic!
        mockMvc.perform(get("/api/v1/public/rooms/search").param("landlordId", landlordA.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].id").value(rPublic));

        PublicRoomSearchRequest postSearch = PublicRoomSearchRequest.builder()
                .landlordId(landlordA.getId()).minPrice(1_000_000L).maxPrice(5_000_000L).build();
        mockMvc.perform(post("/api/v1/public/rooms/search")
                        .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(postSearch)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)));

        mockMvc.perform(get("/api/v1/public/landlords/{id}", landlordA.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableRoomsCount").value(1));

        // Admin reject rPublic -> biến mất khỏi search công khai!
        mockMvc.perform(post("/api/v1/admin/rooms/{id}/reject", rPublic)
                        .with(asUser(admin)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Ảnh mờ\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.moderationStatus").value("REJECTED"));

        mockMvc.perform(get("/api/v1/public/rooms/search").param("landlordId", landlordA.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(0)));

        // Admin approve lại -> xuất hiện trở lại & có audit log lịch sử!
        mockMvc.perform(post("/api/v1/admin/rooms/{id}/approve", rPublic).with(asUser(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.moderationStatus").value("APPROVED"));

        mockMvc.perform(get("/api/v1/public/rooms/search").param("landlordId", landlordA.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)));

        mockMvc.perform(get("/api/v1/admin/rooms/{id}/audit-logs", rPublic).with(asUser(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(3))));

        mockMvc.perform(get("/api/v1/admin/rooms/{id}/moderation-detail", rPublic).with(asUser(admin)))
                .andExpect(status().isOk());
    }

    // ==================== 38. THÔNG BÁO (NOTIFICATIONS) & XÁC MINH CHỦ TRỌ (VERIFICATION) ====================

    @Test
    @DisplayName("Thông báo & Xác minh chủ trọ: cấm outsider đọc/đánh dấu hộ thông báo (403); đếm unread & read-all; gửi xác minh thiếu ảnh -> 400; Admin reject/approve & chặn non-admin")
    void notificationsAndLandlordVerificationGuards_CrossUserReadBlockedAndAdminApprovalFlow() throws Exception {
        Long buildingId = apiCreateBuilding("Tòa Thông Báo");
        Long roomId = apiCreateRoom(buildingId, "P950", List.of(), 2);
        Long repId = apiCreateTenant("Khách Nhận TB", "82");
        Tenant t = tenantRepository.findById(repId).orElseThrow();
        t.setUser(tenantUser1);
        t.setLinkStatus(TenantLinkStatus.LINKED);
        tenantRepository.save(t);
        flushAndClear();

        LocalDate start = LocalDate.now().withDayOfMonth(1);
        Long cId = apiCreateContract(
                roomId, repId, List.of(repId), start, start.plusMonths(6), 3_000_000L, 3_000_000L, List.of());

        // Amend + tạo hóa đơn chính thức -> sinh ít nhất 2 notification cho tenantUser1
        ContractAmendRequest amend = ContractAmendRequest.builder()
                .startDate(start).endDate(start.plusMonths(7)).rentPrice(3_100_000L).amendmentReason("Sửa giá").build();
        Long v2Id = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/contracts/{id}/amend", cId)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(amend)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("id").asLong();

        CreateInvoiceRequest invReq = new CreateInvoiceRequest();
        invReq.setContractId(v2Id);
        invReq.setBillingPeriod(start.format(PERIOD_FMT));
        invReq.setDueDate(LocalDate.now().plusDays(5));
        invReq.setIsDraft(false);
        mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invReq)))
                .andExpect(status().isOk());

        long unread = Long.parseLong(mockMvc.perform(get("/api/v1/notifications/unread-count").with(asUser(tenantUser1)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertTrue(unread >= 2);

        String recentJson = mockMvc.perform(get("/api/v1/notifications/recent").with(asUser(tenantUser1)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        Long firstNotifId = objectMapper.readTree(recentJson).get(0).get("id").asLong();

        // outsider cố đọc trộm / đánh dấu đã đọc hộ -> 403!
        mockMvc.perform(patch("/api/v1/notifications/{id}/read", firstNotifId).with(asUser(outsiderUser)))
                .andExpect(status().isForbidden());

        // Đúng người nhận đánh dấu đọc 1 -> giảm 1 -> read-all -> về 0
        mockMvc.perform(patch("/api/v1/notifications/{id}/read", firstNotifId).with(asUser(tenantUser1)))
                .andExpect(status().isOk());
        long afterOne = Long.parseLong(mockMvc.perform(get("/api/v1/notifications/unread-count").with(asUser(tenantUser1)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertEquals(unread - 1, afterOne);

        mockMvc.perform(patch("/api/v1/notifications/read-all").with(asUser(tenantUser1)))
                .andExpect(status().isOk());
        long afterAll = Long.parseLong(mockMvc.perform(get("/api/v1/notifications/unread-count").with(asUser(tenantUser1)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertEquals(0L, afterAll);

        // Xác minh chủ trọ: status ban đầu UNVERIFIED; nộp file rỗng -> 400; người thường gọi API admin -> 403
        mockMvc.perform(get("/api/v1/landlord/verification/status").with(asUser(landlordA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UNVERIFIED"));

        MockMultipartFile emptyFile = new MockMultipartFile("files", "empty.jpg", "image/jpeg", new byte[0]);
        mockMvc.perform(multipart("/api/v1/landlord/verification/submit")
                        .file(emptyFile)
                        .param("verificationType", "OWNERSHIP_CERTIFICATE")
                        .with(asUser(landlordA)))
                .andExpect(status().isBadRequest());

        LandlordVerification pendingV = verificationRepository.save(LandlordVerification.builder()
                .user(landlordA)
                .verificationType(LandlordVerificationType.OWNERSHIP_CERTIFICATE)
                .propertyAddress("Số 1 Đội Cấn")
                .documentNumber("SD-12345")
                .status(LandlordVerificationStatus.PENDING)
                .build());
        flushAndClear();

        // Non-admin bấm approve/reject -> 403
        mockMvc.perform(post("/api/v1/admin/verifications/{id}/approve", pendingV.getId()).with(asUser(landlordA)))
                .andExpect(status().isForbidden());
        // Admin reject thiếu lý do -> 400; có lý do -> REJECTED; sau đó approve -> VERIFIED
        mockMvc.perform(post("/api/v1/admin/verifications/{id}/reject", pendingV.getId())
                        .with(asUser(admin)).contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"   \"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/v1/admin/verifications/{id}/reject", pendingV.getId())
                        .with(asUser(admin)).contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Mờ số sổ\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));
        mockMvc.perform(post("/api/v1/admin/verifications/{id}/approve", pendingV.getId()).with(asUser(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("VERIFIED"));
    }

    // ==================== 39. AUTH, ĐỔI MẬT KHẨU, KHÓA TÀI KHOẢN, REUSE REFRESH TOKEN & PROFILE ====================

    @Test
    @DisplayName("Auth & Profile: sai mật khẩu (AUTH_003), tài khoản LOCKED bị chặn login, dùng lại refreshToken sau logout bị chặn, đổi pass & cập nhật profile đồng bộ /auth/me")
    void authAndProfileChaos_WrongPasswordLockedUserRefreshLogoutAndProfileUpdate() throws Exception {
        String rawPass = "Secret123@";
        User realUser = userRepository.save(User.builder()
                .username("auth_chaos_" + uniqueSuffix())
                .password(passwordEncoder.encode(rawPass))
                .fullName("Auth Chaos User")
                .email("auth_" + uniqueSuffix() + "@test.vn")
                .phone("091" + String.format("%07d", Math.abs(uniqueSuffix().hashCode()) % 10_000_000))
                .role(Role.ROLE_TENANT)
                .status(UserStatus.ACTIVE)
                .enabled(true)
                .build());
        flushAndClear();

        // 1. Đăng nhập sai mật khẩu -> 400 AUTH_003
        LoginRequest badLogin = new LoginRequest();
        badLogin.setUsername(realUser.getUsername());
        badLogin.setPassword("WrongPass!");
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(badLogin)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("AUTH_003"));

        // 2. Đăng nhập đúng -> lấy accessToken & refreshToken
        LoginRequest goodLogin = new LoginRequest();
        goodLogin.setUsername(realUser.getUsername());
        goodLogin.setPassword(rawPass);
        String loginJson = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(goodLogin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        String refreshToken = objectMapper.readTree(loginJson).get("refreshToken").asText();

        // Refresh token rỗng -> 400
        mockMvc.perform(post("/api/v1/auth/refresh-token")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());

        // Logout thu hồi refresh token -> dùng lại refresh token đó phải bị chặn!
        mockMvc.perform(post("/api/v1/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RefreshTokenRequest(refreshToken))))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/auth/refresh-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RefreshTokenRequest(refreshToken))))
                .andExpect(status().is4xxClientError());

        // 3. Đổi mật khẩu sai pass cũ -> 400 AUTH_011; đổi đúng -> 200 OK
        mockMvc.perform(post("/api/v1/auth/change-password")
                        .with(asUser(realUser)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new ChangePasswordRequest("WrongOld", "NewPass123@", "NewPass123@"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("AUTH_011"));

        mockMvc.perform(post("/api/v1/auth/change-password")
                        .with(asUser(realUser)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new ChangePasswordRequest(rawPass, "NewPass123@", "NewPass123@"))))
                .andExpect(status().isOk());

        // 4. Cập nhật profile -> kiểm tra lại qua /api/v1/auth/me
        UpdateProfileRequest profReq = UpdateProfileRequest.builder()
                .fullName("Tên Mới Sau Sửa").smokes(true).hasPet(false).bio("Ở gọn gàng").build();
        mockMvc.perform(put("/api/v1/users/profile")
                        .with(asUser(realUser)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(profReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Tên Mới Sau Sửa"));

        mockMvc.perform(get("/api/v1/auth/me").with(asUser(realUser)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Tên Mới Sau Sửa"));

        // 5. Khóa user -> không cho đăng nhập nữa!
        ToggleLockUserRequest lockReq = new ToggleLockUserRequest();
        lockReq.setLocked(true);
        lockReq.setReason("Vi phạm");
        mockMvc.perform(post("/api/v1/admin/users/{id}/toggle-lock", realUser.getId())
                        .with(asUser(admin)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(lockReq)))
                .andExpect(status().isOk());

        LoginRequest lockedLogin = new LoginRequest();
        lockedLogin.setUsername(realUser.getUsername());
        lockedLogin.setPassword("NewPass123@");
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(lockedLogin)))
                .andExpect(status().is4xxClientError());
    }

    // ==================== 40. Ở GHÉP LOẠN XẠ: COMPLETE/CLOSE/REOPEN, KICK NHẦM BÀI, NỘP LẠI ĐƠN SAU KICK ====================

    @Test
    @DisplayName("Ở ghép bấm loạn xạ: ứng tuyển vào bài COMPLETED -> 400; tự kick chính mình -> 400; kick nhầm đơn bài khác -> 400; kick PENDING -> 400; bị kick xong vẫn nộp lại đơn mới được")
    void roommateMonkeyChaos_CompleteLockKickWrongIdsAndReapplyAfterKick() throws Exception {
        RoommatePostRequest reqA = RoommatePostRequest.builder()
                .title("Nhóm A").sharePrice(BigDecimal.valueOf(1_500_000)).neededRoommates(2).build();
        RoommatePostRequest reqB = RoommatePostRequest.builder()
                .title("Nhóm B").sharePrice(BigDecimal.valueOf(1_500_000)).neededRoommates(2).build();

        Long postA = objectMapper.readTree(mockMvc.perform(post("/api/v1/tenant/posts")
                        .with(asUser(tenantUser1)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reqA)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("id").asLong();
        Long postB = objectMapper.readTree(mockMvc.perform(post("/api/v1/tenant/posts")
                        .with(asUser(outsiderUser)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reqB)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("id").asLong();

        // Chưa từng nộp đơn mà bấm leave postA -> 400
        mockMvc.perform(post("/api/v1/tenant/posts/{id}/leave", postA).with(asUser(tenantUser2)))
                .andExpect(status().isBadRequest());

        // Hoàn thành (lock/complete) postA -> tenantUser2 cố nộp đơn -> 400
        mockMvc.perform(post("/api/v1/tenant/posts/{id}/complete", postA).with(asUser(tenantUser1)))
                .andExpect(status().isOk());
        RoommateApplicationRequest appReq = RoommateApplicationRequest.builder()
                .postId(postA).introMessage("Xin vào lúc đã khóa").build();
        mockMvc.perform(post("/api/v1/tenant/applications")
                        .with(asUser(tenantUser2)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(appReq)))
                .andExpect(status().isBadRequest());

        // Mở lại postA -> tenantUser2 nộp đơn vào postA và nộp thêm đơn vào postB
        mockMvc.perform(post("/api/v1/tenant/posts/{id}/reopen", postA).with(asUser(tenantUser1)))
                .andExpect(status().isOk());
        Long appAId = objectMapper.readTree(mockMvc.perform(post("/api/v1/tenant/applications")
                        .with(asUser(tenantUser2)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(appReq)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("id").asLong();

        Long appBId = objectMapper.readTree(mockMvc.perform(post("/api/v1/tenant/applications")
                        .with(asUser(tenantUser2)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                RoommateApplicationRequest.builder().postId(postB).introMessage("Vào B").build())))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("id").asLong();

        // Kick khi còn PENDING -> 400; kick nhầm appB trên postA -> 400
        mockMvc.perform(post("/api/v1/tenant/posts/{pid}/applications/{aid}/kick", postA, appAId).with(asUser(tenantUser1)))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/v1/tenant/posts/{pid}/applications/{aid}/kick", postA, appBId).with(asUser(tenantUser1)))
                .andExpect(status().isBadRequest());

        // Duyệt -> kick thật -> nộp lại đơn mới vào postA -> 200 OK!
        mockMvc.perform(post("/api/v1/tenant/applications/{id}/approve", appAId).with(asUser(tenantUser1)))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/tenant/posts/{pid}/applications/{aid}/kick", postA, appAId).with(asUser(tenantUser1)))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/tenant/applications")
                        .with(asUser(tenantUser2)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(appReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    // ==================== 41. FUZZING PHÂN TRANG & TỪ KHÓA ĐỘC HẠI TRÊN TOÀN BỘ API DANH SÁCH ====================

    @Test
    @DisplayName("Fuzzing page=-5, size=0, size=9999 & keyword chứa ký tự đặc biệt SQL/LIKE trên tất cả API danh sách: mọi API trả 200 OK và không bao giờ 500")
    void searchAndPaginationFuzzing_WeirdPagingAndSqlWildcardKeywords_Never500() throws Exception {
        String weirdKw = "  '%_\\; DROP TABLE rooms;--  ";
        List<String> landlordGets = List.of(
                "/api/v1/landlord/buildings",
                "/api/v1/landlord/rooms",
                "/api/v1/landlord/tenants",
                "/api/v1/landlord/contracts",
                "/api/v1/landlord/invoices",
                "/api/v1/landlord/complaints"
        );
        for (String url : landlordGets) {
            mockMvc.perform(get(url)
                            .param("page", "-5").param("size", "0").param("keyword", weirdKw)
                            .with(asUser(landlordA)))
                    .andExpect(status().isOk());
            mockMvc.perform(get(url)
                            .param("page", "0").param("size", "9999").param("keyword", weirdKw)
                            .with(asUser(landlordA)))
                    .andExpect(status().isOk());
        }

        for (String url : List.of(
                "/api/v1/tenant/contracts",
                "/api/v1/tenant/invoices",
                "/api/v1/tenant/complaints",
                "/api/v1/tenant/posts/search",
                "/api/v1/reports/my")) {
            mockMvc.perform(get(url)
                            .param("page", "-3").param("size", "0").param("keyword", weirdKw)
                            .with(asUser(tenantUser1)))
                    .andExpect(status().isOk());
        }

        mockMvc.perform(get("/api/v1/public/rooms/search")
                        .param("page", "-1").param("size", "0").param("keyword", weirdKw))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/public/landlords")
                        .param("page", "-1").param("size", "0").param("keyword", weirdKw))
                .andExpect(status().isOk());
    }

    // ==================== 42. ĐỊA CHỈ MA, BODY RỖNG {}, CONFIRM-REFUND KHÔNG BODY KHÔNG GÂY NPE / 500 ====================

    @Test
    @DisplayName("Payload oái oăm: tỉnh/phường ma hoặc lệch tỉnh -> 400; sửa hóa đơn với body {} rỗng -> giữ nguyên an toàn; confirm-refund không body -> tự sinh paymentNote")
    void malformedLocationAndEmptyOptionalPayloads_NeverThrowNullPointerException() throws Exception {
        // 1. Tạo tòa & phòng với provinceId/wardId ma hoặc phường lệch tỉnh -> 400 (không 500)
        BuildingRequest ghostLocation = new BuildingRequest();
        ghostLocation.setName("Tòa Ma");
        ghostLocation.setProvinceId(999999);
        ghostLocation.setWardId(999999);
        ghostLocation.setAddressDetail("Địa chỉ ma");
        ghostLocation.setNumFloors(3);
        mockMvc.perform(post("/api/v1/landlord/buildings")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(ghostLocation)))
                .andExpect(status().isBadRequest());

        RoomRequest mismatchWard = roomRequest(null, "Phòng Lệch Phường", List.of(), 2);
        mismatchWard.setProvinceId(HANOI_PROVINCE_ID);
        mismatchWard.setWardId(999999);
        mockMvc.perform(post("/api/v1/landlord/rooms")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(mismatchWard)))
                .andExpect(status().isBadRequest());

        // 2. Tạo hợp đồng & hóa đơn -> gửi PUT /invoices/{id} với body {} rỗng hoàn toàn -> không NPE!
        Long bId = apiCreateBuilding("Tòa Empty Payload");
        Long rId = apiCreateRoom(bId, "P999", List.of(), 2);
        Long repId = apiCreateTenant("Khách Empty", "83");
        LocalDate start = LocalDate.now().withDayOfMonth(1);
        Long cId = apiCreateContract(
                rId, repId, List.of(repId), start, start.plusMonths(6), 3_000_000L, 3_000_000L, List.of());

        CreateInvoiceRequest invReq = new CreateInvoiceRequest();
        invReq.setContractId(cId);
        invReq.setBillingPeriod(start.format(PERIOD_FMT));
        invReq.setDueDate(LocalDate.now().plusDays(5));
        invReq.setNote("Giữ ghi chú gốc");
        invReq.setIsDraft(false);
        Long invId = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invReq)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(put("/api/v1/landlord/invoices/{id}", invId)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.note").value("Giữ ghi chú gốc"))
                .andExpect(jsonPath("$.totalAmount").value(3_000_000));

        // Thu đủ rồi thanh lý (dư cọc) -> gọi confirm-refund KHÔNG cần body -> tự điền paymentNote!
        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/payment", invId)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentAmount\":3000000}"))
                .andExpect(status().isOk());

        Long termId = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/contracts/{id}/terminate", cId)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING_REFUND"))
                .andReturn().getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/confirm-refund", termId).with(asUser(landlordA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REFUND"))
                .andExpect(jsonPath("$.paymentNote").isNotEmpty());
    }

    // ==================== 43. PHÁ BẰNG JSON GÃY, SAI ENUM, SAI KIỂU DỮ LIỆU & PATH PARAM CHỮ ====================

    @Test
    @DisplayName("[Cố tình phá] Gửi JSON hỏng cú pháp, enum bịa, sai kiểu Long/LocalDate, hoặc truyền chữ vào {id}: phải trả 400 Bad Request, KHÔNG được văng 500")
    void sabotage_MalformedJsonInvalidEnumTypeMismatchAndBadPathParam_MustReturn400Not500() throws Exception {
        // 1. JSON gãy cú pháp
        mockMvc.perform(post("/api/v1/landlord/buildings")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"name\": \"Tòa Hỏng\", "))
                .andExpect(status().isBadRequest());

        // 2. Enum không tồn tại ("STEAL_MONEY", "HACKED")
        mockMvc.perform(post("/api/v1/landlord/services")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"S\",\"category\":\"C\",\"unit\":\"u\",\"unitPrice\":1000,\"billingMethod\":\"STEAL_MONEY\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contractId\":1,\"billingPeriod\":\"12/2026\",\"isDraft\":false,\"adjustments\":[{\"type\":\"HACK\",\"reason\":\"x\",\"amount\":100}]}"))
                .andExpect(status().isBadRequest());

        // 3. Sai kiểu dữ liệu ("rentPrice": "muoi trieu", "dueDate": "khong phai ngay")
        mockMvc.perform(post("/api/v1/landlord/contracts")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roomId\":1,\"representativeTenantId\":1,\"tenantIds\":[1],\"startDate\":\"2026-01-01\",\"endDate\":\"2026-12-01\",\"rentPrice\":\"muoi trieu\",\"depositAmount\":0}"))
                .andExpect(status().isBadRequest());

        // 4. Truyền chữ vào path variable {id}
        mockMvc.perform(get("/api/v1/landlord/contracts/not-a-number").with(asUser(landlordA)))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/landlord/invoices/abcxyz").with(asUser(landlordA)))
                .andExpect(status().isBadRequest());
    }

    // ==================== 44. PHÁ BẰNG MASS ASSIGNMENT / OVERPOSTING GIẢ MẠO TRẠNG THÁI PAID ====================

    @Test
    @DisplayName("[Cố tình phá] Chèn lén status=PAID, paidAmount=99999999, id=999999, landlordId=1 vào JSON khi tạo/sửa hóa đơn -> server phải lờ đi, giữ đúng UNPAID & paidAmount=0")
    void sabotage_MassAssignmentForgedStatusPaidAndPaidAmount_IgnoredByServer() throws Exception {
        Long bId = apiCreateBuilding("Tòa Chống Overposting");
        Long rId = apiCreateRoom(bId, "P_MASS", List.of(), 2);
        Long repId = apiCreateTenant("Khách Hacker", "90");
        LocalDate start = LocalDate.now().withDayOfMonth(1);
        Long cId = apiCreateContract(
                rId, repId, List.of(repId), start, start.plusMonths(6), 3_000_000L, 3_000_000L, List.of());

        String forgedCreateJson = String.format(
                "{\"id\":999999,\"contractId\":%d,\"billingPeriod\":\"%s\",\"dueDate\":\"%s\",\"isDraft\":false," +
                        "\"status\":\"PAID\",\"paidAmount\":99999999,\"depositApplied\":99999999,\"totalAmount\":1,\"roomPrice\":1,\"landlordId\":1}",
                cId, start.format(PERIOD_FMT), LocalDate.now().plusDays(5));

        String createdResp = mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON).content(forgedCreateJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UNPAID"))
                .andExpect(jsonPath("$.paidAmount").value(0))
                .andExpect(jsonPath("$.depositApplied").value(0))
                .andExpect(jsonPath("$.totalAmount").value(3_000_000))
                .andReturn().getResponse().getContentAsString();
        Long invId = objectMapper.readTree(createdResp).get("id").asLong();
        assertNotEquals(999999L, invId);

        String forgedUpdateJson = "{\"status\":\"PAID\",\"paidAmount\":3000000,\"totalAmount\":0,\"note\":\"Hack\"}";
        mockMvc.perform(put("/api/v1/landlord/invoices/{id}", invId)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON).content(forgedUpdateJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UNPAID"))
                .andExpect(jsonPath("$.paidAmount").value(0))
                .andExpect(jsonPath("$.totalAmount").value(3_000_000));
    }

    // ==================== 45. PHÁ TRÀN SỐ LONG OVERFLOW ĐỂ BIẾN TIỀN HÓA ĐƠN THÀNH SỐ ÂM / 0Đ ====================

    @Test
    @DisplayName("[Cố tình phá] Nhập đơn giá & sản lượng cực đại (Integer.MAX_VALUE * 10 tỷ) để tràn kiểu long thành số âm/0đ trốn tiền -> KHÔNG được thành số âm hay 0đ")
    void sabotage_LongOverflowUtilityCalculation_MustNotWrapToNegativeOrZero() throws Exception {
        Long bId = apiCreateBuilding("Tòa Chống Tràn Số");
        Long elecId = apiCreateService("Điện Tràn", "ELECTRICITY", "kWh", 5_000_000_000L, BillingMethod.METER_INDEX);
        Long roomId = apiCreateRoom(bId, "P_OVF", List.of(elecId), 2);
        Long repId = apiCreateTenant("Khách Tràn Số", "91");

        LocalDate start = LocalDate.now().withDayOfMonth(1);
        Long cId = apiCreateContract(
                roomId, repId, List.of(repId), start, start.plusMonths(6), 3_000_000L, 3_000_000L,
                List.of(ContractServiceItemRequest.builder().serviceId(elecId).appliedUnitPrice(5_000_000_000L).initialIndex(0).build()));
        Long csId = csIdForService(cId, elecId);

        CreateInvoiceRequest overflowReq = new CreateInvoiceRequest();
        overflowReq.setContractId(cId);
        overflowReq.setBillingPeriod(start.format(PERIOD_FMT));
        overflowReq.setDueDate(LocalDate.now().plusDays(5));
        overflowReq.setIsDraft(false);
        overflowReq.setItems(List.of(InvoiceItemRequest.builder().contractServiceId(csId).currentIndex(Integer.MAX_VALUE).build()));

        var res = mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(overflowReq)))
                .andReturn().getResponse();
        assertNotEquals(500, res.getStatus(), "Không được sập 500 nếu overflow");
        if (res.getStatus() == 200) {
            long servicesAmount = objectMapper.readTree(res.getContentAsString()).get("servicesAmount").asLong();
            long totalAmount = objectMapper.readTree(res.getContentAsString()).get("totalAmount").asLong();
            assertTrue(servicesAmount > 0, "Tràn số long biến servicesAmount thành âm/0: " + servicesAmount);
            assertTrue(totalAmount >= 3_000_000L, "Tràn số long làm giảm totalAmount dưới tiền phòng: " + totalAmount);
        }
    }

    // ==================== 46. TẤN CÔNG LEO THANG ĐẶC QUYỀN & MỜI LIÊN KẾT SAI ROLE ====================

    @Test
    @DisplayName("[Cố tình phá] Leo thang đặc quyền: Tenant & Outsider gọi toàn bộ API Admin/Landlord bị 403; Chủ trọ mời Admin/Landlord hoặc user LOCKED liên kết bị chặn 400")
    void sabotage_PrivilegeEscalationAndForbiddenRoleLinkInvites_AllBlocked() throws Exception {
        User landlordB = persistUserWithUniquePhone(Role.ROLE_LANDLORD, "Chủ B", 92);
        User lockedUser = persistUserWithUniquePhone(Role.ROLE_TENANT, "User Bị Khóa", 93);
        lockedUser.setStatus(UserStatus.LOCKED);
        lockedUser.setEnabled(false);
        userRepository.save(lockedUser);

        Long bId = apiCreateBuilding("Tòa Bảo Vệ Role");
        Long rId = apiCreateRoom(bId, "P_SEC", List.of(), 2);
        Long repId = apiCreateTenant("Khách Bảo Mật", "94");
        Tenant t = tenantRepository.findById(repId).orElseThrow();
        t.setUser(tenantUser1);
        t.setLinkStatus(TenantLinkStatus.LINKED);
        tenantRepository.save(t);

        Long unlinkedTenantId = apiCreateTenant("Khách Chưa Link", "95");
        Long cId = apiCreateContract(rId, repId, List.of(repId), LocalDate.now(), LocalDate.now().plusMonths(6),
                3_000_000L, 3_000_000L, List.of());

        // Tenant dù đang LINKED trong hợp đồng vẫn bị 403 trên mọi API Admin & Landlord!
        mockMvc.perform(get("/api/v1/admin/analytics").with(asUser(tenantUser1))).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/admin/users/{id}/toggle-lock", landlordA.getId())
                        .with(asUser(tenantUser1)).contentType(MediaType.APPLICATION_JSON).content("{\"locked\":true}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/admin/rooms/{id}/approve", rId).with(asUser(tenantUser1)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/landlord/contracts/{id}/terminate", cId)
                        .with(asUser(tenantUser1)).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(tenantUser1)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contractId\":" + cId + ",\"billingPeriod\":\"12/2026\",\"isDraft\":true}"))
                .andExpect(status().isForbidden());

        // Chưa đăng nhập gọi API riêng tư -> 401
        mockMvc.perform(get("/api/v1/auth/me")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/tenant/contracts")).andExpect(status().isUnauthorized());

        // Chủ trọ cố tình mời ADMIN / LANDLORD / USER LOCKED liên kết làm khách thuê -> 400!
        for (User illegalTarget : List.of(admin, landlordB, lockedUser)) {
            mockMvc.perform(post("/api/v1/landlord/tenants/{id}/invite-link", unlinkedTenantId)
                            .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"userId\":" + illegalTarget.getId() + "}"))
                    .andExpect(status().isBadRequest());
        }
    }

    // ==================== 47. PHÁ CHÉO DỊCH VỤ GIỮA 2 HỢP ĐỒNG, TRÙNG SERVICE TRONG HÓA ĐƠN, GIAN LẬN CÔNG TƠ ====================

    @Test
    @DisplayName("[Cố tình phá] Nhét contractServiceId của phòng khác / gửi đúp service / tụt công tơ ở cả 4 cửa create-update-publish-terminate; 2 tab cùng amend/terminate v1 -> tất cả bị chặn")
    void sabotage_StealOtherContractServiceDuplicateItemsMeterTamperingAndTwoTabStaleAmend() throws Exception {
        Long bId = apiCreateBuilding("Tòa Chống Tráo Dịch Vụ");
        Long elecId = apiCreateService("Điện", "ELECTRICITY", "kWh", 3500L, BillingMethod.METER_INDEX);
        Long r1 = apiCreateRoom(bId, "P_H1", List.of(elecId), 2);
        Long r2 = apiCreateRoom(bId, "P_H2", List.of(elecId), 2);
        Long t1 = apiCreateTenant("Khách H1", "96");
        Long t2 = apiCreateTenant("Khách H2", "97");

        LocalDate start = LocalDate.now().withDayOfMonth(1);
        LocalDate end = start.plusMonths(6);
        Long c1 = apiCreateContract(r1, t1, List.of(t1), start, end, 3_000_000L, 3_000_000L,
                List.of(ContractServiceItemRequest.builder().serviceId(elecId).initialIndex(100).build()));
        Long c2 = apiCreateContract(r2, t2, List.of(t2), start, end, 3_000_000L, 3_000_000L,
                List.of(ContractServiceItemRequest.builder().serviceId(elecId).initialIndex(500).build()));

        Long cs1 = csIdForService(c1, elecId);
        Long cs2 = csIdForService(c2, elecId);
        String period = start.format(PERIOD_FMT);

        // 1. Nhét cs2 (của hợp đồng c2) vào createInvoice của c1 -> 400
        CreateInvoiceRequest stealReq = new CreateInvoiceRequest();
        stealReq.setContractId(c1);
        stealReq.setBillingPeriod(period);
        stealReq.setDueDate(LocalDate.now().plusDays(5));
        stealReq.setIsDraft(false);
        stealReq.setItems(List.of(InvoiceItemRequest.builder().contractServiceId(cs2).currentIndex(550).build()));
        mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(stealReq)))
                .andExpect(status().isBadRequest());

        // 2. Gửi đúp cs2 2 lần trong cùng 1 hóa đơn trên c2 -> 400
        CreateInvoiceRequest dupItemReq = new CreateInvoiceRequest();
        dupItemReq.setContractId(c2);
        dupItemReq.setBillingPeriod(period);
        dupItemReq.setDueDate(LocalDate.now().plusDays(5));
        dupItemReq.setIsDraft(false);
        dupItemReq.setItems(List.of(
                InvoiceItemRequest.builder().contractServiceId(cs2).currentIndex(510).build(),
                InvoiceItemRequest.builder().contractServiceId(cs2).currentIndex(520).build()));
        mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dupItemReq)))
                .andExpect(status().isBadRequest());

        // 3. Tụt công tơ (currentIndex = 90 < 100) lúc create -> INV_004
        CreateInvoiceRequest backMeter = new CreateInvoiceRequest();
        backMeter.setContractId(c1);
        backMeter.setBillingPeriod(period);
        backMeter.setDueDate(LocalDate.now().plusDays(5));
        backMeter.setIsDraft(false);
        backMeter.setItems(List.of(InvoiceItemRequest.builder().contractServiceId(cs1).currentIndex(90).build()));
        mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(backMeter)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INV_004"));

        // Lập nháp hợp lệ rồi thử tụt công tơ / tráo cs2 lúc update -> đều bị chặn!
        CreateInvoiceRequest validDraft = new CreateInvoiceRequest();
        validDraft.setContractId(c1);
        validDraft.setBillingPeriod(period);
        validDraft.setDueDate(LocalDate.now().plusDays(5));
        validDraft.setIsDraft(true);
        validDraft.setItems(List.of(InvoiceItemRequest.builder().contractServiceId(cs1).currentIndex(120).build()));
        Long invId = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validDraft)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("id").asLong();

        InvoiceUpdateRequest updSteal = new InvoiceUpdateRequest();
        updSteal.setItems(List.of(InvoiceItemRequest.builder().contractServiceId(cs2).currentIndex(550).build()));
        mockMvc.perform(put("/api/v1/landlord/invoices/{id}", invId)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updSteal)))
                .andExpect(status().isBadRequest());

        InvoiceUpdateRequest updBackMeter = new InvoiceUpdateRequest();
        updBackMeter.setItems(List.of(InvoiceItemRequest.builder().contractServiceId(cs1).currentIndex(50).build()));
        mockMvc.perform(put("/api/v1/landlord/invoices/{id}", invId)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updBackMeter)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INV_004"));

        // Publish -> Thu đủ -> 2 tab cùng mở c1 bấm amend: tab 1 thành công lên v2, tab 2 dùng lại ID c1 bị chặn 400!
        mockMvc.perform(put("/api/v1/landlord/invoices/{id}/publish", invId).with(asUser(landlordA)))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/payment", invId)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentAmount\":" + (3_000_000L + 20 * 3500L) + "}"))
                .andExpect(status().isOk());

        ContractAmendRequest amendReq = ContractAmendRequest.builder()
                .startDate(start).endDate(end.plusMonths(1)).rentPrice(3_200_000L).amendmentReason("Tab 1").build();
        Long v2Id = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/contracts/{id}/amend", c1)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(amendReq)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("id").asLong();

        // Tab 2 bấm lại amend trên c1 -> 400!
        mockMvc.perform(post("/api/v1/landlord/contracts/{id}/amend", c1)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(amendReq)))
                .andExpect(status().isBadRequest());

        // Cố tình lập lại hóa đơn cho đúng kỳ đã thu trên v1 thông qua v2 -> 409 INV_003!
        CreateInvoiceRequest dupPeriodOnV2 = new CreateInvoiceRequest();
        dupPeriodOnV2.setContractId(v2Id);
        dupPeriodOnV2.setBillingPeriod(period);
        dupPeriodOnV2.setIsDraft(true);
        mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dupPeriodOnV2)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INV_003"));

        // Thử tráo cs2 hoặc tụt công tơ lúc terminate v2 -> chặn 400!
        ContractTerminateRequest badTerm = new ContractTerminateRequest();
        badTerm.setItems(List.of(InvoiceItemRequest.builder().contractServiceId(cs2).currentIndex(550).build()));
        mockMvc.perform(post("/api/v1/landlord/contracts/{id}/terminate", v2Id)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(badTerm)))
                .andExpect(status().isBadRequest());
    }

    // ==================== 48. PHÁ KHÓA BẢN QUYỀN ẢNH PHÒNG (LOCKED_STOLEN_IMAGES) & MỞ KHÓA ====================

    @Test
    @DisplayName("[Cố tình phá] Phòng bị khóa do trộm ảnh (LOCKED_STOLEN_IMAGES): chủ trọ tự sửa phòng để lách mở khóa bị 403 ROOM_009; chỉ Admin unlock xong mới sửa được")
    void sabotage_LockedStolenImagesRoomCannotBeSelfUnlockedByEditing_AdminUnlockRestores() throws Exception {
        Long bId = apiCreateBuilding("Tòa Chống Lách Bản Quyền");
        Long rId = apiCreateRoom(bId, "P_STOLEN", List.of(), 2);

        Room stolen = roomRepository.findById(rId).orElseThrow();
        stolen.setModerationStatus("LOCKED_STOLEN_IMAGES");
        stolen.setStatus(RoomStatus.STOPPED);
        stolen.setIsPublic(false);
        roomRepository.save(stolen);
        flushAndClear();

        // Chủ trọ cố tình PUT /rooms/{id} đổi ảnh mới & status AVAILABLE -> 403 ROOM_009
        RoomRequest bypassAttempt = roomRequest(bId, "P_STOLEN_FIX", List.of(), 2);
        bypassAttempt.setStatus(RoomStatus.AVAILABLE);
        mockMvc.perform(put("/api/v1/landlord/rooms/{id}", rId)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bypassAttempt)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ROOM_009"));

        // Người không phải Admin cố unlock -> 403; Admin unlock -> chủ trọ sửa bình thường 200 OK
        mockMvc.perform(post("/api/v1/admin/rooms/{id}/unlock", rId).with(asUser(landlordA)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/admin/rooms/{id}/unlock", rId).with(asUser(admin)))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/v1/landlord/rooms/{id}", rId)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bypassAttempt)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("P_STOLEN_FIX"));
    }

    // ==================== 49. TẤN CÔNG CHAT RỖNG, TRỘM TỆP XÁC MINH & PATH TRAVERSAL ====================

    @Test
    @DisplayName("[Cố tình phá] Chat gửi tin rỗng/chỉ dấu cách -> 400; mở chat user ma -> 404; xem file xác minh path traversal hoặc fileKey người khác -> 403/404")
    void sabotage_EmptyChatMessageAndVerificationDocumentPathTraversalBlocked() throws Exception {
        Long convId = objectMapper.readTree(mockMvc.perform(post("/api/v1/conversations/direct")
                        .with(asUser(tenantUser1)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new StartConversationRequest(landlordA.getId()))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("id").asLong();

        // Gửi tin nhắn trắng / rỗng -> 400
        mockMvc.perform(post("/api/v1/conversations/{id}/messages", convId)
                        .with(asUser(tenantUser1)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"   \",\"type\":\"TEXT\"}"))
                .andExpect(status().isBadRequest());

        // Mở chat tới userId không tồn tại -> 404
        mockMvc.perform(post("/api/v1/conversations/direct")
                        .with(asUser(tenantUser1)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetUserId\":99999999}"))
                .andExpect(status().isNotFound());

        // Path traversal / fileKey không tồn tại -> 404 (không bao giờ 200 hoặc 500)
        int traversalStatus = mockMvc.perform(get("/api/v1/landlord/verification/document/.._.._application.properties")
                        .with(asUser(outsiderUser)))
                .andReturn().getResponse().getStatus();
        assertTrue(traversalStatus == 404 || traversalStatus == 400, "Unexpected status: " + traversalStatus);
    }

    // ==================== 50. BƠM CHUỖI CỰC DÀI (5.000 KÝ TỰ) VÀO MỌI FIELD TEXT ĐỂ ÉP VỠ DB ====================

    @Test
    @DisplayName("[Cố tình phá] Bơm chuỗi 5.000 ký tự vào ghi chú/lý do/khiếu nại/báo xấu: hệ thống phải xử lý sạch (200 hoặc 400), KHÔNG được văng 500 vỡ cột VARCHAR DB")
    void sabotage_UltraLong5000CharStringsAcrossTextInputs_MustNotCrashDbWith500() throws Exception {
        String bomb5000 = "A".repeat(5000);
        Long bId = apiCreateBuilding("Tòa Chuỗi Dài");
        Long rId = apiCreateRoom(bId, "P_LONG", List.of(), 2);
        Long repId = apiCreateTenant("Khách Chuỗi Dài", "98");
        Tenant t = tenantRepository.findById(repId).orElseThrow();
        t.setUser(tenantUser1);
        t.setLinkStatus(TenantLinkStatus.LINKED);
        tenantRepository.save(t);
        flushAndClear();

        LocalDate start = LocalDate.now().withDayOfMonth(1);
        Long cId = apiCreateContract(rId, repId, List.of(repId), start, start.plusMonths(6), 3_000_000L, 3_000_000L, List.of());

        // 1. Bơm 5.000 ký tự vào note hóa đơn & cancelReason
        CreateInvoiceRequest longInv = new CreateInvoiceRequest();
        longInv.setContractId(cId);
        longInv.setBillingPeriod(start.format(PERIOD_FMT));
        longInv.setDueDate(LocalDate.now().plusDays(5));
        longInv.setNote(bomb5000);
        longInv.setIsDraft(false);
        var invRes = mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(longInv)))
                .andReturn().getResponse();
        assertNotEquals(500, invRes.getStatus(), "Hóa đơn note 5000 ký tự không được sập 500");

        if (invRes.getStatus() == 200) {
            Long invId = objectMapper.readTree(invRes.getContentAsString()).get("id").asLong();
            int cancelStatus = mockMvc.perform(post("/api/v1/landlord/invoices/{id}/cancel", invId)
                            .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"cancelReason\":\"" + bomb5000 + "\"}"))
                    .andReturn().getResponse().getStatus();
            assertNotEquals(500, cancelStatus, "cancelReason 5000 ký tự không được sập 500");
        }

        // 2. Bơm 5.000 ký tự vào amendmentReason
        ContractAmendRequest longAmend = ContractAmendRequest.builder()
                .startDate(start).endDate(start.plusMonths(7)).rentPrice(3_100_000L).amendmentReason(bomb5000).build();
        int amendStatus = mockMvc.perform(post("/api/v1/landlord/contracts/{id}/amend", cId)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(longAmend)))
                .andReturn().getResponse().getStatus();
        assertNotEquals(500, amendStatus, "amendmentReason 5000 ký tự không được sập 500");

        // 3. Bơm 5.000 ký tự vào báo xấu (vượt @Size(max=2000) -> phải 400)
        CreateReportRequest longReport = CreateReportRequest.builder()
                .landlordId(landlordA.getId()).violationType(ReportViolationType.OTHER).description(bomb5000).build();
        mockMvc.perform(post("/api/v1/reports")
                        .with(asUser(tenantUser1)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(longReport)))
                .andExpect(status().isBadRequest());

        // 4. Bơm 5.000 ký tự vào khiếu nại
        TenantComplaintRequest longCmp = TenantComplaintRequest.builder()
                .contractId(cId).type(ComplaintIncidentType.OTHER).title("Tiêu đề").content(bomb5000).build();
        int cmpStatus = mockMvc.perform(post("/api/v1/tenant/complaints")
                        .with(asUser(tenantUser1)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(longCmp)))
                .andReturn().getResponse().getStatus();
        assertNotEquals(500, cmpStatus, "Complaint content 5000 ký tự không được sập 500");
    }

    // ==================== 51. PHÁ NGHIỆP VỤ THỜI GIAN: AMEND THU HẸP NGÀY DƯỚI KỲ ĐÃ LẬP HÓA ĐƠN ====================

    @Test
    @DisplayName("[Nghiệp vụ + Thời gian] v1 lập & thu đủ hóa đơn tháng N+1 -> v2 amend đẩy startDate lên N+2: v2 vẫn bị chặn lập lùi N, vẫn giữ pending-contracts đúng hạn mới và chặn sửa hóa đơn cũ")
    void businessSabotage_AmendPushesStartDatePastPreviouslyBilledPeriod_StillEnforcesChronologyAndRange() throws Exception {
        Long bId = apiCreateBuilding("Tòa Phá Thời Gian Amend");
        Long roomId = apiCreateRoom(bId, "P_T1", List.of(), 2);
        Long repId = apiCreateTenant("Khách Thời Gian", "101");

        YearMonth ym = YearMonth.now();
        LocalDate v1Start = ym.minusMonths(1).atDay(1);
        LocalDate v1End = ym.plusMonths(4).atEndOfMonth();
        Long v1Id = apiCreateContract(roomId, repId, List.of(repId), v1Start, v1End, 3_000_000L, 3_000_000L, List.of());

        // Lập & thu đủ hóa đơn tháng N+1 trên v1
        CreateInvoiceRequest futureInv = new CreateInvoiceRequest();
        futureInv.setContractId(v1Id);
        futureInv.setBillingPeriod(ym.plusMonths(1).format(PERIOD_FMT));
        futureInv.setDueDate(LocalDate.now().plusDays(5));
        futureInv.setIsDraft(false);
        Long invNPlus1Id = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(futureInv)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/payment", invNPlus1Id)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentAmount\":3000000}"))
                .andExpect(status().isOk());

        // Amend v1 -> v2 đẩy startDate lên N+2 .. N+6
        ContractAmendRequest shrinkRange = ContractAmendRequest.builder()
                .startDate(ym.plusMonths(2).atDay(1))
                .endDate(ym.plusMonths(6).atEndOfMonth())
                .rentPrice(3_400_000L)
                .amendmentReason("Đẩy ngày bắt đầu v2 sang N+2")
                .build();
        Long v2Id = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/contracts/{id}/amend", v1Id)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(shrinkRange)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("id").asLong();

        // v2 không được lập tháng N (ngoài startDate v2 lẫn bị chặn bởi kỳ N+1 trên cùng rootContractId) -> 400
        CreateInvoiceRequest invN = new CreateInvoiceRequest();
        invN.setContractId(v2Id);
        invN.setBillingPeriod(ym.format(PERIOD_FMT));
        invN.setDueDate(LocalDate.now().plusDays(5));
        invN.setIsDraft(false);
        mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invN)))
                .andExpect(status().isBadRequest());

        // pending-contracts cho tháng N không hiện v2 (vì v2 bắt đầu từ N+2), nhưng tháng N+2 thì có v2!
        mockMvc.perform(get("/api/v1/landlord/invoices/pending-contracts")
                        .param("billingPeriod", ym.format(PERIOD_FMT))
                        .param("keyword", "P_T1")
                        .with(asUser(landlordA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(get("/api/v1/landlord/invoices/pending-contracts")
                        .param("billingPeriod", ym.plusMonths(2).format(PERIOD_FMT))
                        .param("keyword", "P_T1")
                        .with(asUser(landlordA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        // Lập tháng N+2 trên v2 thành công
        CreateInvoiceRequest invNPlus2 = new CreateInvoiceRequest();
        invNPlus2.setContractId(v2Id);
        invNPlus2.setBillingPeriod(ym.plusMonths(2).format(PERIOD_FMT));
        invNPlus2.setDueDate(LocalDate.now().plusDays(5));
        invNPlus2.setIsDraft(false);
        mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invNPlus2)))
                .andExpect(status().isOk());
    }

    // ==================== 52. HỢP ĐỒNG ĐÃ QUÁ HẠN ENDDATE + HẠN THANH TOÁN QUÁ KHỨ + GIA HẠN LẠI ====================

    @Test
    @DisplayName("[Nghiệp vụ + Thời gian] Hợp đồng hết hạn tháng N-1 nhưng chưa thanh lý: chặn lập tháng N và dueDate quá khứ; vẫn chốt được tháng N-1 rồi amend kéo dài sang N+6 để lập tiếp tháng N")
    void businessSabotage_ExpiredUnTerminatedContract_BlocksCurrentMonthAndPastDueDate_AllowsSettlingLastMonthThenExtend() throws Exception {
        Long bId = apiCreateBuilding("Tòa Hợp Đồng Hết Hạn");
        Long roomId = apiCreateRoom(bId, "P_EXP", List.of(), 2);
        Long repId = apiCreateTenant("Khách Quá Hạn", "102");

        YearMonth ym = YearMonth.now();
        LocalDate start = ym.minusMonths(3).atDay(1);
        LocalDate end = ym.minusMonths(1).atEndOfMonth(); // Đã hết hạn ở cuối tháng N-1
        Long cId = apiCreateContract(roomId, repId, List.of(repId), start, end, 3_000_000L, 3_000_000L, List.of());

        // 1. Tháng N đã quá endDate -> chặn 400
        CreateInvoiceRequest currentReq = new CreateInvoiceRequest();
        currentReq.setContractId(cId);
        currentReq.setBillingPeriod(ym.format(PERIOD_FMT));
        currentReq.setDueDate(LocalDate.now().plusDays(5));
        currentReq.setIsDraft(false);
        mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(currentReq)))
                .andExpect(status().isBadRequest());

        // 2. Tháng N-1 hợp lệ trong start..end nhưng dueDate ở quá khứ (chính thức) -> chặn 400
        CreateInvoiceRequest pastDueReq = new CreateInvoiceRequest();
        pastDueReq.setContractId(cId);
        pastDueReq.setBillingPeriod(ym.minusMonths(1).format(PERIOD_FMT));
        pastDueReq.setDueDate(LocalDate.now().minusDays(1));
        pastDueReq.setIsDraft(false);
        mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(pastDueReq)))
                .andExpect(status().isBadRequest());

        // 3. Chốt tháng N-1 với dueDate tương lai + thu đủ -> sau đó amend kéo dài endDate qua tháng N+6 -> lập tháng N thành công!
        pastDueReq.setDueDate(LocalDate.now().plusDays(5));
        Long lastMonthInvId = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(pastDueReq)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/payment", lastMonthInvId)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentAmount\":3000000}"))
                .andExpect(status().isOk());

        ContractAmendRequest extendReq = ContractAmendRequest.builder()
                .startDate(start).endDate(ym.plusMonths(6).atEndOfMonth()).rentPrice(3_200_000L)
                .amendmentReason("Gia hạn hợp đồng đã hết hạn").build();
        Long v2Id = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/contracts/{id}/amend", cId)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(extendReq)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("id").asLong();

        currentReq.setContractId(v2Id);
        mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(currentReq)))
                .andExpect(status().isOk());
    }

    // ==================== 53. BẪY VẮT GIAO NĂM 12/(Y-1) -> 01/Y -> 02/Y (NATIVE QUERY TO_DATE) ====================

    @Test
    @DisplayName("[Nghiệp vụ + Thời gian] Chuỗi hóa đơn vắt giao năm 12/(Y-1) -> 01/Y -> 02/Y: 01/Y phải lớn hơn 12/(Y-1); hủy 02/Y xong vẫn khóa sửa 12/(Y-1) cho tới khi hủy nốt 01/Y")
    void businessSabotage_CrossYearBillingOrdering_DecemberPrevYearVsJanuaryNextYear() throws Exception {
        Long bId = apiCreateBuilding("Tòa Vắt Giao Năm");
        Long elecId = apiCreateService("Điện Giao Năm", "ELECTRICITY", "kWh", 3500L, BillingMethod.METER_INDEX);
        Long roomId = apiCreateRoom(bId, "P_YEAR", List.of(elecId), 2);
        Long repId = apiCreateTenant("Khách Giao Năm", "103");

        int prevYear = YearMonth.now().getYear() - 1;
        YearMonth decPrev = YearMonth.of(prevYear, 12);
        YearMonth janCurr = YearMonth.of(prevYear + 1, 1);
        YearMonth febCurr = YearMonth.of(prevYear + 1, 2);

        Long cId = apiCreateContract(
                roomId, repId, List.of(repId), decPrev.atDay(1), febCurr.atEndOfMonth(),
                3_000_000L, 3_000_000L,
                List.of(ContractServiceItemRequest.builder().serviceId(elecId).initialIndex(100).build()));
        Long csElec = csIdForService(cId, elecId);

        // Lập 12/(Y-1) (100->150), 01/Y (150->220), 02/Y (220->270)
        Long iDec = createOfficialMeterInvoice(cId, csElec, decPrev.format(PERIOD_FMT), 150);
        Long iJan = createOfficialMeterInvoice(cId, csElec, janCurr.format(PERIOD_FMT), 220);
        Long iFeb = createOfficialMeterInvoice(cId, csElec, febCurr.format(PERIOD_FMT), 270);

        // Sửa 12/(Y-1) khi đã có 01/Y & 02/Y -> chặn 400!
        InvoiceUpdateRequest updDec = new InvoiceUpdateRequest();
        updDec.setNote("Cố sửa tháng 12 năm ngoái");
        mockMvc.perform(put("/api/v1/landlord/invoices/{id}", iDec)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updDec)))
                .andExpect(status().isBadRequest());

        // Hủy 02/Y -> vẫn còn 01/Y nên sửa 12/(Y-1) VẪN phải chặn 400!
        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/cancel", iFeb)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cancelReason\":\"Hủy T2\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/v1/landlord/invoices/{id}", iDec)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updDec)))
                .andExpect(status().isBadRequest());

        // Hủy nốt 01/Y -> bây giờ mới sửa được 12/(Y-1) thành 170!
        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/cancel", iJan)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cancelReason\":\"Hủy T1\"}"))
                .andExpect(status().isOk());

        updDec.setItems(List.of(InvoiceItemRequest.builder().contractServiceId(csElec).currentIndex(170).build()));
        mockMvc.perform(put("/api/v1/landlord/invoices/{id}", iDec)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updDec)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.servicesAmount").value(70 * 3500L));
    }

    private Long createOfficialMeterInvoice(Long contractId, Long csId, String period, int currentIndex) throws Exception {
        CreateInvoiceRequest req = new CreateInvoiceRequest();
        req.setContractId(contractId);
        req.setBillingPeriod(period);
        req.setDueDate(LocalDate.now().plusDays(5));
        req.setIsDraft(false);
        req.setItems(List.of(InvoiceItemRequest.builder().contractServiceId(csId).currentIndex(currentIndex).build()));
        return objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("id").asLong();
    }

    // ==================== 54. SỬA LOẠN MỌI THỰC THỂ LIÊN QUAN KHI HÓA ĐƠN DRAFT ĐANG TREO ====================

    @Test
    @DisplayName("[Nghiệp vụ + Thực thể] Khi DRAFT đang treo: sửa giá & cách tính Dịch vụ gốc + tăng giá Phòng + giảm maxCapacity + đổi thành viên + sửa tên Khách + đổi địa chỉ Tòa -> chốt & publish vẫn giữ đúng snapshot hợp đồng & tự đếm đúng 3 người")
    void businessSabotage_MutateServiceRoomBuildingAndTenantsMidDraft_DraftPreservesContractSnapshotAndUpdatesResidents() throws Exception {
        Long bId = apiCreateBuilding("Tòa Gốc");
        Long elecId = apiCreateService("Điện Gốc", "ELECTRICITY", "kWh", 3500L, BillingMethod.METER_INDEX);
        Long waterId = apiCreateService("Nước Đầu Người", "WATER", "người", 100_000L, BillingMethod.FIXED_PER_PERSON);
        Long roomId = apiCreateRoom(bId, "P_MID", List.of(elecId, waterId), 4);

        Long repA = apiCreateTenant("Đại Diện Cũ", "104");
        Long memB = apiCreateTenant("Thành Viên B", "105");
        Long memC = apiCreateTenant("Thành Viên C", "106");
        Long memD = apiCreateTenant("Thành Viên D", "107");

        LocalDate start = LocalDate.now().withDayOfMonth(1);
        Long cId = apiCreateContract(
                roomId, repA, List.of(repA, memB), start, start.plusMonths(6), 3_000_000L, 3_000_000L,
                List.of(
                        ContractServiceItemRequest.builder().serviceId(elecId).initialIndex(100).build(),
                        ContractServiceItemRequest.builder().serviceId(waterId).build()));
        Long csElec = csIdForService(cId, elecId);
        Long csWater = csIdForService(cId, waterId);

        // 1. Tạo DRAFT ban đầu (chưa chốt điện, 2 người -> Nước 200k)
        CreateInvoiceRequest draftReq = new CreateInvoiceRequest();
        draftReq.setContractId(cId);
        draftReq.setBillingPeriod(start.format(PERIOD_FMT));
        draftReq.setDueDate(LocalDate.now().plusDays(5));
        draftReq.setIsDraft(true);
        draftReq.setItems(List.of(
                InvoiceItemRequest.builder().contractServiceId(csElec).currentIndex(null).build(),
                InvoiceItemRequest.builder().contractServiceId(csWater).quantity(null).build()));
        Long draftId = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(draftReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.servicesAmount").value(200_000))
                .andReturn().getResponse().getContentAsString()).get("id").asLong();

        // 2. Phá loạn các thực thể liên quan ngay khi DRAFT đang tồn tại:
        // 2a. Đổi UtilityService gốc sang giá 9999 & FIXED_PER_ROOM
        UtilityServiceRequest mutateElec = new UtilityServiceRequest();
        mutateElec.setName("Điện Đã Đổi Bậy");
        mutateElec.setCategory("ELECTRICITY");
        mutateElec.setUnit("phòng");
        mutateElec.setUnitPrice(9999L);
        mutateElec.setBillingMethod(BillingMethod.FIXED_PER_ROOM);
        mockMvc.perform(put("/api/v1/landlord/services/{id}", elecId)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(mutateElec)))
                .andExpect(status().isOk());

        // 2b. Gỡ memB, thêm memC và memD -> thành 3 người ở (A, C, D)
        mockMvc.perform(delete("/api/v1/landlord/contracts/{cid}/tenants/{tid}", cId, memB).with(asUser(landlordA)))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/landlord/contracts/{cid}/tenants/{tid}", cId, memC).with(asUser(landlordA)))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/landlord/contracts/{cid}/tenants/{tid}", cId, memD).with(asUser(landlordA)))
                .andExpect(status().isOk());

        // 2c. Sửa thông tin repA
        String cccdA = tenantRepository.findById(repA).orElseThrow().getIdCardNumber();
        TenantRequest renameA = new TenantRequest();
        renameA.setFullName("Đại Diện Tên Mới");
        renameA.setPhone("0971234567");
        renameA.setIdCardNumber(cccdA);
        mockMvc.perform(put("/api/v1/landlord/tenants/{id}", repA)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(renameA)))
                .andExpect(status().isOk());

        // 2d. Sửa phòng tăng giá niêm yết 5tr & giảm maxCapacity = 1 (giữ status OCCUPIED) + đổi địa chỉ Tòa nhà
        RoomRequest mutateRoom = roomRequest(bId, "P_MID", List.of(), 1);
        mutateRoom.setListedPrice(5_000_000L);
        mutateRoom.setStatus(RoomStatus.OCCUPIED);
        mockMvc.perform(put("/api/v1/landlord/rooms/{id}", roomId)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(mutateRoom)))
                .andExpect(status().isOk());

        BuildingRequest moveB = new BuildingRequest();
        moveB.setName("Tòa Mới Đổi");
        moveB.setProvinceId(HANOI_PROVINCE_ID);
        moveB.setWardId(BA_DINH_WARD_ID);
        moveB.setAddressDetail("88 Nguyễn Chí Thanh");
        moveB.setNumFloors(5);
        mockMvc.perform(put("/api/v1/landlord/buildings/{id}", bId)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(moveB)))
                .andExpect(status().isOk());

        // 3. Quay lại cập nhật DRAFT chốt số điện 150 -> publish -> kiểm tra snapshot phòng (3tr), điện (50*3500=175k), nước (3*100k=300k), tên mới & địa chỉ mới!
        InvoiceUpdateRequest finalizeDraft = new InvoiceUpdateRequest();
        finalizeDraft.setItems(List.of(
                InvoiceItemRequest.builder().contractServiceId(csElec).currentIndex(150).build(),
                InvoiceItemRequest.builder().contractServiceId(csWater).quantity(null).build()));
        mockMvc.perform(put("/api/v1/landlord/invoices/{id}", draftId)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(finalizeDraft)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roomPrice").value(3_000_000))
                .andExpect(jsonPath("$.servicesAmount").value(50 * 3500L + 300_000L))
                .andExpect(jsonPath("$.totalAmount").value(3_475_000));

        mockMvc.perform(put("/api/v1/landlord/invoices/{id}/publish", draftId).with(asUser(landlordA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UNPAID"));

        mockMvc.perform(get("/api/v1/landlord/contracts/{id}", cId).with(asUser(landlordA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.representativeTenant.tenant.fullName").value("Đại Diện Tên Mới"))
                .andExpect(jsonPath("$.room.fullAddress", containsString("88 Nguyễn Chí Thanh")));
    }

    // ==================== 55. XÓA RỒI TẠO LẠI TRÙNG TÊN / TRÙNG CCCD / TRÙNG KỲ (3 LẦN HỦY) ====================

    @Test
    @DisplayName("[Nghiệp vụ + Thực thể] Xóa sạch Tòa/Phòng/Dịch vụ/Khách rồi tạo lại đúng tên & CCCD cũ đều 200; hủy hóa đơn cùng kỳ 2 lần lập lại lần 3 vẫn 200; thanh lý xong vẫn giữ lịch sử khách nhưng cho tạo hồ sơ mới trùng CCCD")
    void businessSabotage_DeleteAndRecreateSameNamesCccdAndCancelPeriodMultipleTimes() throws Exception {
        // 1. Tạo rồi xóa sạch trước khi có HĐ -> tạo lại y hệt tên & CCCD cũ -> 200 OK
        Long bOld = apiCreateBuilding("Ánh Dương");
        Long sOld = apiCreateService("Wifi Chung", "INTERNET", "phòng", 100_000L, BillingMethod.FIXED_PER_ROOM);
        Long rOld = apiCreateRoom(bOld, "P101", List.of(sOld), 2);
        Long kOld = apiCreateTenant("Khách Tái Sinh", "108");
        String recycledCccd = tenantRepository.findById(kOld).orElseThrow().getIdCardNumber();

        mockMvc.perform(delete("/api/v1/landlord/rooms/{id}", rOld).with(asUser(landlordA))).andExpect(status().isOk());
        mockMvc.perform(delete("/api/v1/landlord/buildings/{id}", bOld).with(asUser(landlordA))).andExpect(status().isOk());
        mockMvc.perform(delete("/api/v1/landlord/services/{id}", sOld).with(asUser(landlordA))).andExpect(status().isOk());
        mockMvc.perform(delete("/api/v1/landlord/tenants/{id}", kOld).with(asUser(landlordA))).andExpect(status().isOk());
        flushAndClear();

        Long bNew = apiCreateBuilding("Ánh Dương");
        Long sNew = apiCreateService("Wifi Chung", "INTERNET", "phòng", 120_000L, BillingMethod.FIXED_PER_ROOM);
        Long rNew = apiCreateRoom(bNew, "P101", List.of(sNew), 2);

        TenantRequest recreateK = new TenantRequest();
        recreateK.setFullName("Khách Tái Sinh Mới");
        recreateK.setPhone("0977776655");
        recreateK.setIdCardNumber(recycledCccd);
        Long kNew = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/tenants")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(recreateK)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("id").asLong();

        // 2. Ký HĐ -> lập & hủy cùng 1 kỳ 2 lần -> lần 3 vẫn tạo được!
        LocalDate start = LocalDate.now().withDayOfMonth(1);
        String period = start.format(PERIOD_FMT);
        Long c1 = apiCreateContract(rNew, kNew, List.of(kNew), start, start.plusMonths(6), 3_000_000L, 0L, List.of());

        for (int attempt = 1; attempt <= 2; attempt++) {
            CreateInvoiceRequest invReq = new CreateInvoiceRequest();
            invReq.setContractId(c1);
            invReq.setBillingPeriod(period);
            invReq.setDueDate(LocalDate.now().plusDays(5));
            invReq.setIsDraft(false);
            Long invId = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/invoices")
                            .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(invReq)))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("id").asLong();

            mockMvc.perform(post("/api/v1/landlord/invoices/{id}/cancel", invId)
                            .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"cancelReason\":\"Hủy lần " + attempt + "\"}"))
                    .andExpect(status().isOk());
        }

        CreateInvoiceRequest thirdTry = new CreateInvoiceRequest();
        thirdTry.setContractId(c1);
        thirdTry.setBillingPeriod(period);
        thirdTry.setDueDate(LocalDate.now().plusDays(5));
        thirdTry.setIsDraft(false);
        Long inv3Id = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(thirdTry)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/payment", inv3Id)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentAmount\":3000000}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/landlord/contracts/{id}/terminate", c1)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());

        // Sau thanh lý: vẫn cấm xóa kNew (có lịch sử HĐ), nhưng cho tạo hồ sơ kClone dùng lại CCCD cũ & ký hợp đồng c2 vào P101!
        mockMvc.perform(delete("/api/v1/landlord/tenants/{id}", kNew).with(asUser(landlordA)))
                .andExpect(status().isBadRequest());
        Long kClone = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/tenants")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(recreateK)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("id").asLong();
        apiCreateContract(rNew, kClone, List.of(kClone), start, start.plusMonths(6), 3_200_000L, 0L, List.of());
    }

    // ==================== 56. ĐỔI CHỦ PHÒNG QUA THANH LÝ: KHIẾU NẠI CŨ, BÀI Ở GHÉP & BẢO MẬT GIỮA KHÁCH CŨ/MỚI ====================

    @Test
    @DisplayName("[Nghiệp vụ + Thực thể] Thanh lý C1 khi còn khiếu nại PENDING & bài ở ghép OPEN -> post tự CLOSED, chủ vẫn xử lý nốt khiếu nại cũ; ký C2 cho khách mới không lộ hóa đơn/khiếu nại của C1")
    void businessSabotage_RoomHandoverOldComplaintResolvable_OldPostsClosed_NewTenantIsolatedFromOldContract() throws Exception {
        Long bId = apiCreateBuilding("Tòa Bàn Giao Phòng");
        Long roomId = apiCreateRoom(bId, "P_SWAP", List.of(), 2);

        Long rep1 = apiCreateTenant("Khách Cũ 1", "109");
        Tenant t1 = tenantRepository.findById(rep1).orElseThrow();
        t1.setUser(tenantUser1);
        t1.setLinkStatus(TenantLinkStatus.LINKED);
        tenantRepository.save(t1);

        Long rep2 = apiCreateTenant("Khách Mới 2", "110");
        Tenant t2 = tenantRepository.findById(rep2).orElseThrow();
        t2.setUser(tenantUser2);
        t2.setLinkStatus(TenantLinkStatus.LINKED);
        tenantRepository.save(t2);
        flushAndClear();

        LocalDate start = LocalDate.now().withDayOfMonth(1);
        Long c1 = apiCreateContract(roomId, rep1, List.of(rep1), start, start.plusMonths(6), 3_000_000L, 3_000_000L, List.of());

        // Khách 1 tạo bài ở ghép OPEN & gửi 1 khiếu nại PENDING + 1 hóa đơn PAID
        Long postId = objectMapper.readTree(mockMvc.perform(post("/api/v1/tenant/posts")
                        .with(asUser(tenantUser1)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(RoommatePostRequest.builder()
                                .title("Tìm ghép P_SWAP").roomId(roomId).sharePrice(BigDecimal.valueOf(1_500_000)).neededRoommates(1).build())))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("id").asLong();

        Long cmp1Id = objectMapper.readTree(mockMvc.perform(post("/api/v1/tenant/complaints")
                        .with(asUser(tenantUser1)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(TenantComplaintRequest.builder()
                                .contractId(c1).type(ComplaintIncidentType.WATER).title("Vòi nước rỉ").content("Hư van").build())))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("id").asLong();

        // Thanh lý C1 ngay lúc cmp1 đang PENDING -> post tự CLOSED; khách 1 vẫn xem được cmp1 & chủ trọ vẫn giải quyết RESOLVED được!
        mockMvc.perform(post("/api/v1/landlord/contracts/{id}/terminate", c1)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"alreadyRefunded\":true}"))
                .andExpect(status().isOk());

        flushAndClear();
        assertEquals(RoommatePostStatus.CLOSED, roommatePostRepository.findById(postId).orElseThrow().getStatus());

        ComplaintHandleRequest resolveOld = new ComplaintHandleRequest();
        resolveOld.setStatus(ComplaintStatus.RESOLVED);
        resolveOld.setResolutionNote("Đã sửa sau khi nhận lại phòng");
        mockMvc.perform(put("/api/v1/landlord/complaints/{id}/handle", cmp1Id)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(resolveOld)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"));

        // Khách mới ký C2 vào đúng P_SWAP -> không thấy khiếu nại cmp1, không thấy hóa đơn cũ của C1, không xem được history C1 (403)!
        apiCreateContract(roomId, rep2, List.of(rep2), start, start.plusMonths(6), 3_200_000L, 3_200_000L, List.of());

        mockMvc.perform(get("/api/v1/tenant/complaints/{id}", cmp1Id).with(asUser(tenantUser2)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/tenant/contracts/{id}/history", c1).with(asUser(tenantUser2)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/tenant/invoices").with(asUser(tenantUser2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(0)));
    }

    // ==================== 57. CHỦ TRỌ BỊ BAN GIỮA LÚC CÒN NỢ & CHỜ HOÀN CỌC: KHÁCH VẪN XEM ĐƯỢC LỊCH SỬ, CẤM MỌI HỢP ĐỒNG MỚI ====================

    @Test
    @DisplayName("[Nghiệp vụ + Thực thể] Chủ trọ bị Admin BAN_USER giữa lúc C1 còn UNPAID & C2 đang PENDING_REFUND: phòng bị STOPPED + biến khỏi public search, cấm ký mới, khách vẫn tra cứu được lịch sử hợp đồng/hóa đơn")
    void businessSabotage_LandlordBannedMidActiveAndPendingRefund_RoomsHiddenNewContractsBlockedHistoryPreserved() throws Exception {
        Long bId = apiCreateBuilding("Tòa Chủ Bị Ban");
        Long rActive = apiCreateRoom(bId, "P_B1", List.of(), 2);
        Long rFree = apiCreateRoom(bId, "P_B2", List.of(), 2);

        Long rep1 = apiCreateTenant("Khách Đang Thuê", "111");
        Tenant t1 = tenantRepository.findById(rep1).orElseThrow();
        t1.setUser(tenantUser1);
        t1.setLinkStatus(TenantLinkStatus.LINKED);
        tenantRepository.save(t1);
        Long repFree = apiCreateTenant("Khách Sắp Ký", "112");
        flushAndClear();

        LocalDate start = LocalDate.now().withDayOfMonth(1);
        Long c1 = apiCreateContract(rActive, rep1, List.of(rep1), start, start.plusMonths(6), 3_000_000L, 3_000_000L, List.of());

        CreateInvoiceRequest invReq = new CreateInvoiceRequest();
        invReq.setContractId(c1);
        invReq.setBillingPeriod(start.format(PERIOD_FMT));
        invReq.setDueDate(LocalDate.now().plusDays(5));
        invReq.setIsDraft(false);
        mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invReq)))
                .andExpect(status().isOk());

        // Khách báo xấu -> Admin BAN_USER chủ trọ A
        Long rptId = objectMapper.readTree(mockMvc.perform(post("/api/v1/reports")
                        .with(asUser(tenantUser1)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(CreateReportRequest.builder()
                                .landlordId(landlordA.getId()).violationType(ReportViolationType.HARASSMENT)
                                .description("Đe dọa khách").build())))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/v1/admin/reports/{id}/enforce", rptId)
                        .with(asUser(admin)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(EnforceReportRequest.builder()
                                .action(ReportEnforceAction.BAN_USER).conclusionNote("Khóa vĩnh viễn").build())))
                .andExpect(status().isOk());

        // Public search không còn thấy phòng rFree hay rActive nữa
        mockMvc.perform(get("/api/v1/public/rooms/search").param("landlordId", landlordA.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(0)));

        // Ký hợp đồng mới vào phòng rFree bị chặn vì phòng đã STOPPED (ROOM_003)
        mockMvc.perform(post("/api/v1/landlord/contracts")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                createContractPayload(rFree, repFree, List.of(repFree), start, start.plusMonths(6), 3_000_000L, 0L, List.of()))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ROOM_003"));

        // Khách tenantUser1 vẫn xem được hợp đồng & hóa đơn đang nợ để đối chiếu
        mockMvc.perform(get("/api/v1/tenant/contracts").with(asUser(tenantUser1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)));
        mockMvc.perform(get("/api/v1/tenant/invoices").with(asUser(tenantUser1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].status").value("UNPAID"));
    }

    // ==================== 58. ĂN GIAN TIỀN CỌC QUA AMEND & CÔ LẬP CỌC GIỮA 2 ĐỜI HỢP ĐỒNG ====================

    @Test
    @DisplayName("[Láo & Ảo] Chèn lén depositAmount=0 hoặc 50tr khi amend -> bị lờ đi, giữ nguyên cọc gốc 5tr; thanh lý hoàn cọc xong ký HĐ mới không bị dính cọc cũ")
    void absurd_CannotTamperDepositViaAmend_AndNewContractDepositCompletelyIsolatedFromOld() throws Exception {
        Long bId = apiCreateBuilding("Tòa Giữ Cọc");
        Long roomId = apiCreateRoom(bId, "P_DEP", List.of(), 2);
        Long rep1 = apiCreateTenant("Khách Cọc 5tr", "120");
        Long rep2 = apiCreateTenant("Khách Mới Cọc 2tr", "121");

        LocalDate start = LocalDate.now();
        Long v1 = apiCreateContract(roomId, rep1, List.of(rep1), start, start.plusMonths(6),
                3_000_000L, 5_000_000L, List.of());

        // Chèn lén depositAmount=0 và status=TERMINATED trong JSON amend
        String forgedAmend = String.format(
                "{\"startDate\":\"%s\",\"endDate\":\"%s\",\"rentPrice\":4000000,\"depositAmount\":0,\"status\":\"TERMINATED\",\"amendmentReason\":\"Lén xóa cọc\"}",
                start, start.plusMonths(8));
        Long v2 = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/contracts/{id}/amend", v1)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON).content(forgedAmend))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.depositAmount").value(5_000_000))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andReturn().getResponse().getContentAsString()).get("id").asLong();

        // Thanh lý v2 -> hoàn đúng 5tr cọc gốc (nếu phụ thu 1tr -> hoàn 4tr)
        ContractTerminateRequest termV2 = new ContractTerminateRequest();
        termV2.setAlreadyRefunded(true);
        termV2.setAdjustments(List.of(InvoiceAdjustmentRequest.builder()
                .type(AdjustmentType.SURCHARGE).reason("Trừ 1tr").amount(1_000_000L).build()));
        mockMvc.perform(post("/api/v1/landlord/contracts/{id}/terminate", v2)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(termV2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.depositApplied").value(5_000_000))
                .andExpect(jsonPath("$.refundAmount").value(4_000_000));

        // Ký hợp đồng mới cọc 2tr -> thanh lý sạch không dính 5tr cũ
        Long cNew = apiCreateContract(roomId, rep2, List.of(rep2), start, start.plusMonths(6),
                3_500_000L, 2_000_000L, List.of());
        mockMvc.perform(post("/api/v1/landlord/contracts/{id}/terminate", cNew)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"alreadyRefunded\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.depositApplied").value(2_000_000))
                .andExpect(jsonPath("$.refundAmount").value(2_000_000));
    }

    // ==================== 59. DU HÀNH THỜI GIAN NGƯỢC & CHUỖI 5 ĐỜI AMEND ====================

    @Test
    @DisplayName("[Láo & Ảo] Lập hóa đơn tháng N xong -> amend v2 kéo startDate ngược về N-2 để lén lập tháng N-2/N-1 -> vẫn bị chặn! Chuỗi 5 lần amend chỉ duy nhất v5 ACTIVE")
    void absurd_BackwardsTimeTravelAmendStartDateToPast_StillBlockedFromBackdatedInvoicing_AndFiveVersionChain() throws Exception {
        Long bId = apiCreateBuilding("Tòa Du Hành Thời Gian");
        Long roomId = apiCreateRoom(bId, "P_TIME", List.of(), 2);
        Long repId = apiCreateTenant("Khách Du Hành", "122");

        YearMonth ym = YearMonth.now();
        Long v1 = apiCreateContract(roomId, repId, List.of(repId), ym.atDay(1), ym.plusMonths(3).atEndOfMonth(),
                3_000_000L, 3_000_000L, List.of());

        CreateInvoiceRequest invN = new CreateInvoiceRequest();
        invN.setContractId(v1);
        invN.setBillingPeriod(ym.format(PERIOD_FMT));
        invN.setDueDate(LocalDate.now().plusDays(5));
        invN.setIsDraft(false);
        Long invNId = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invN)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("id").asLong();
        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/payment", invNId)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentAmount\":3000000}"))
                .andExpect(status().isOk());

        // Amend kéo ngược startDate về N-2, rồi tiếp tục amend liên tiếp lên v3, v4, v5
        Long currId = v1;
        for (int ver = 2; ver <= 5; ver++) {
            ContractAmendRequest timeTravel = ContractAmendRequest.builder()
                    .startDate(ym.minusMonths(2).atDay(1))
                    .endDate(ym.plusMonths(3 + ver).atEndOfMonth())
                    .rentPrice(3_000_000L + ver * 100_000L)
                    .amendmentReason("Du hành lần " + ver)
                    .build();
            currId = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/contracts/{id}/amend", currId)
                            .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(timeTravel)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.version").value(ver))
                    .andReturn().getResponse().getContentAsString()).get("id").asLong();
        }

        // Thử lén lập tháng N-1 trên v5 (nằm gọn trong [N-2 .. N+8] của v5) -> vẫn bị chặn vì đã có tháng N!
        CreateInvoiceRequest backdatedTry = new CreateInvoiceRequest();
        backdatedTry.setContractId(currId);
        backdatedTry.setBillingPeriod(ym.minusMonths(1).format(PERIOD_FMT));
        backdatedTry.setIsDraft(true);
        mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(backdatedTry)))
                .andExpect(status().isBadRequest());

        // History đủ 5 phiên bản (ORDER BY version ASC, id ASC): v1..v4 SUPERSEDED, v5 ACTIVE
        mockMvc.perform(get("/api/v1/landlord/contracts/{id}/history", v1).with(asUser(landlordA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(5)))
                .andExpect(jsonPath("$[0].status").value("SUPERSEDED"))
                .andExpect(jsonPath("$[3].status").value("SUPERSEDED"))
                .andExpect(jsonPath("$[4].status").value("ACTIVE"));
    }

    // ==================== 60. VE SẦU THOÁT XÁC: ĐUỔI THÀNH VIÊN KHỎI HĐ RỒI VẪN BẤM ACCEPT LỜI MỜI CŨ ====================

    @Test
    @DisplayName("[Láo & Ảo] Thành viên có lời mời PENDING -> amend v1->v2 lời mời chuyển sang v2 -> chủ gỡ khỏi v2 xong khách vẫn accept link tài khoản bình thường: không thấy v2 ACTIVE nhưng thấy v1 SUPERSEDED từng tham gia, bị chặn xem history qua v2")
    void absurd_PendingInviteMovesOnAmend_RemovedTenantAcceptsInvite_SeesOnlyPastV1NotV2() throws Exception {
        Long bId = apiCreateBuilding("Tòa Ve Sầu Thoát Xác");
        Long roomId = apiCreateRoom(bId, "P_GHOST", List.of(), 3);
        Long repA = apiCreateTenant("Đại Diện A", "123");
        Long memB = apiCreateTenant("Thành Viên Sắp Bị Đuổi", "124");

        Long v1 = apiCreateContract(roomId, repA, List.of(repA, memB), LocalDate.now(), LocalDate.now().plusMonths(6),
                3_000_000L, 3_000_000L, List.of());

        // Mời memB liên kết với tenantUser2 khi đang ở v1
        mockMvc.perform(post("/api/v1/landlord/tenants/{id}/invite-link", memB)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":" + tenantUser2.getId() + "}"))
                .andExpect(status().isOk());

        // Amend v1 -> v2 -> lời mời PENDING chỉ chứa thông tin liên kết tài khoản/hồ sơ khách (không phụ thuộc hợp đồng)
        ContractAmendRequest amend = ContractAmendRequest.builder()
                .startDate(LocalDate.now()).endDate(LocalDate.now().plusMonths(8))
                .rentPrice(3_100_000L).amendmentReason("Đổi sang v2").build();
        Long v2 = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/contracts/{id}/amend", v1)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(amend)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("id").asLong();

        Long inviteId = objectMapper.readTree(mockMvc.perform(
                        get("/api/v1/tenant/link-invitations/pending").with(asUser(tenantUser2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasPendingInvitation").value(true))
                .andExpect(jsonPath("$.invitation.tenantName").value("Thành Viên Sắp Bị Đuổi"))
                .andReturn().getResponse().getContentAsString()).get("invitation").get("id").asLong();

        // Chủ gỡ memB khỏi v2 -> lời mời link tài khoản vẫn giữ nguyên, tenantUser2 vẫn accept được (200 OK)
        mockMvc.perform(delete("/api/v1/landlord/contracts/{cid}/tenants/{tid}", v2, memB).with(asUser(landlordA)))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/tenant/link-invitations/{id}/accept", inviteId).with(asUser(tenantUser2)))
                .andExpect(status().isOk());
        flushAndClear();

        // Sau khi link: không thấy v2 ACTIVE, chỉ thấy v1 SUPERSEDED nơi memB từng đứng tên, và bị chặn 403 nếu xem history qua v2!
        mockMvc.perform(get("/api/v1/tenant/contracts").param("status", "ACTIVE").with(asUser(tenantUser2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(0)));
        mockMvc.perform(get("/api/v1/tenant/contracts").with(asUser(tenantUser2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].id").value(v1))
                .andExpect(jsonPath("$.items[0].status").value("SUPERSEDED"));
        mockMvc.perform(get("/api/v1/tenant/contracts/{id}/history", v2).with(asUser(tenantUser2)))
                .andExpect(status().isForbidden());
    }

    // ==================== 61. BÀI ĐĂNG Ở GHÉP KÝ SINH TRÊN PHÒNG TRÊN SÀN -> PHÒNG BỊ THUÊ -> THANH LÝ TỰ ĐÓNG ====================

    @Test
    @DisplayName("[Láo & Ảo] Outsider đăng bài ở ghép gắn vào phòng trống trên sàn (chưa thuê) -> người khác ký thuê phòng đó rồi thanh lý -> bài đăng của outsider tự CLOSED theo phòng")
    void absurd_OutsiderRoommatePostOnAvailableMarketplaceRoom_ClosesWhenRoomContractTerminates() throws Exception {
        Long bId = apiCreateBuilding("Tòa Phòng Trên Sàn");
        Long roomId = apiCreateRoom(bId, "P_MKT", List.of(), 2);
        Long actualTenant = apiCreateTenant("Khách Thuê Thật", "125");

        // outsiderUser chưa thuê phòng nhưng đăng bài ở ghép rủ người thuê chung P_MKT
        Long postId = objectMapper.readTree(mockMvc.perform(post("/api/v1/tenant/posts")
                        .with(asUser(outsiderUser)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(RoommatePostRequest.builder()
                                .title("Rủ thuê chung P_MKT").roomId(roomId).sharePrice(BigDecimal.valueOf(1_500_000))
                                .neededRoommates(1).build())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andReturn().getResponse().getContentAsString()).get("id").asLong();

        // Chủ trọ cho Khách Thuê Thật thuê P_MKT rồi thanh lý -> post gắn với P_MKT tự đóng CLOSED
        Long cId = apiCreateContract(roomId, actualTenant, List.of(actualTenant),
                LocalDate.now(), LocalDate.now().plusMonths(6), 3_000_000L, 3_000_000L, List.of());
        mockMvc.perform(post("/api/v1/landlord/contracts/{id}/terminate", cId)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"alreadyRefunded\":true}"))
                .andExpect(status().isOk());

        flushAndClear();
        assertEquals(RoommatePostStatus.CLOSED, roommatePostRepository.findById(postId).orElseThrow().getStatus());
    }

    // ==================== 62. CHƠI BẬP BÊNH HÓA ĐƠN: TĂNG -> THU -> GIẢM BẰNG PAID -> TĂNG LẠI -> GIẢM DƯỚI PAID -> CHỐT 0Đ ====================

    @Test
    @DisplayName("[Láo & Ảo] Bập bênh hóa đơn: 5tr -> thu 2tr -> tăng 8tr -> giảm 2tr (dư 0) -> tăng lại 4tr -> giảm 1.999tr bị chặn -> chốt lại 2tr -> xác nhận 0đ thành PAID -> khóa sửa")
    void absurd_InvoiceSeesawUpDownBelowPaidAndZeroConfirmLock() throws Exception {
        Long bId = apiCreateBuilding("Tòa Bập Bênh");
        Long roomId = apiCreateRoom(bId, "P_SEESAW", List.of(), 2);
        Long repId = apiCreateTenant("Khách Bập Bênh", "126");

        LocalDate start = LocalDate.now().withDayOfMonth(1);
        Long cId = apiCreateContract(roomId, repId, List.of(repId), start, start.plusMonths(6),
                5_000_000L, 5_000_000L, List.of());

        CreateInvoiceRequest req = new CreateInvoiceRequest();
        req.setContractId(cId);
        req.setBillingPeriod(start.format(PERIOD_FMT));
        req.setDueDate(LocalDate.now().plusDays(5));
        req.setIsDraft(false);
        Long invId = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("id").asLong();

        // Thu 2tr -> PARTIALLY_PAID (nợ 3tr)
        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/payment", invId)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentAmount\":2000000}"))
                .andExpect(status().isOk());

        // Tăng lên 8tr (SURCHARGE +3tr) -> nợ 6tr
        InvoiceUpdateRequest upTo8M = new InvoiceUpdateRequest();
        upTo8M.setAdjustments(List.of(InvoiceAdjustmentRequest.builder()
                .type(AdjustmentType.SURCHARGE).reason("Phụ thu 3tr").amount(3_000_000L).build()));
        mockMvc.perform(put("/api/v1/landlord/invoices/{id}", invId)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(upTo8M)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.remainingAmount").value(6_000_000))
                .andExpect(jsonPath("$.status").value("PARTIALLY_PAID"));

        // Giảm xuống đúng 2tr (DISCOUNT 3tr từ tiền phòng 5tr) -> remaining=0, giữ PARTIALLY_PAID
        InvoiceUpdateRequest downTo2M = new InvoiceUpdateRequest();
        downTo2M.setAdjustments(List.of(InvoiceAdjustmentRequest.builder()
                .type(AdjustmentType.DISCOUNT).reason("Giảm xuống 2tr").amount(3_000_000L).build()));
        mockMvc.perform(put("/api/v1/landlord/invoices/{id}", invId)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(downTo2M)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.remainingAmount").value(0))
                .andExpect(jsonPath("$.status").value("PARTIALLY_PAID"));

        // Đổi ý! Chưa xác nhận 0đ mà giảm lại còn DISCOUNT 1tr -> tổng lên 4tr -> remaining bật lại 2tr!
        InvoiceUpdateRequest backUpTo4M = new InvoiceUpdateRequest();
        backUpTo4M.setAdjustments(List.of(InvoiceAdjustmentRequest.builder()
                .type(AdjustmentType.DISCOUNT).reason("Giảm còn 4tr").amount(1_000_000L).build()));
        mockMvc.perform(put("/api/v1/landlord/invoices/{id}", invId)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(backUpTo4M)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.remainingAmount").value(2_000_000))
                .andExpect(jsonPath("$.status").value("PARTIALLY_PAID"));

        // Giảm xuống 1_999_999đ (< paidAmount 2tr) -> chặn 400!
        InvoiceUpdateRequest belowPaid = new InvoiceUpdateRequest();
        belowPaid.setAdjustments(List.of(InvoiceAdjustmentRequest.builder()
                .type(AdjustmentType.DISCOUNT).reason("Lố 1đ").amount(3_000_001L).build()));
        mockMvc.perform(put("/api/v1/landlord/invoices/{id}", invId)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(belowPaid)))
                .andExpect(status().isBadRequest());

        // Chốt lại đúng 2tr -> bấm payment 0đ -> PAID -> sửa nữa bị khóa INV_002
        mockMvc.perform(put("/api/v1/landlord/invoices/{id}", invId)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(downTo2M)))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/payment", invId)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentAmount\":0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"));
        mockMvc.perform(put("/api/v1/landlord/invoices/{id}", invId)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INV_002"));
    }

    // ==================== 63. PHÒNG ẨN KHÔNG ẢNH BẬT PUBLIC, PHÒNG ĐIỂM RỦI RO TRUNG BÌNH (30-60) CHỜ ADMIN DUYỆT ====================

    @Test
    @DisplayName("[Láo & Ảo] Tạo phòng ẩn (isPublic=false, 0 ảnh) OK -> sửa lén bật isPublic=true không thêm ảnh bị ROOM_010; phòng rủi ro 40đ tự vào PENDING_REVIEW ẩn khỏi sàn tới khi Admin duyệt")
    void absurd_HiddenRoomPublicToggleBlockedWithoutImages_AndMediumRiskGoesPendingReviewUntilApproved() throws Exception {
        Long bId = apiCreateBuilding("Tòa Ảo Ma Kiểm Duyệt");

        // 1. Tạo phòng ẩn với 0 ảnh -> 200 OK
        RoomRequest hiddenReq = roomRequest(bId, "Phòng Ẩn", List.of(), 2);
        hiddenReq.setIsPublic(false);
        hiddenReq.setImageUrls(List.of());
        Long hiddenId = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/rooms")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(hiddenReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isPublic").value(false))
                .andReturn().getResponse().getContentAsString()).get("id").asLong();

        // Sửa lén chuyển sang công khai nhưng vẫn 0 ảnh -> bị chặn ROOM_010
        hiddenReq.setIsPublic(true);
        mockMvc.perform(put("/api/v1/landlord/rooms/{id}", hiddenId)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(hiddenReq)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ROOM_010"));

        // 2. Tạo phòng công khai có giá niêm yết 400k (+30đ) + cọc 0đ (+10đ) = 40đ (vùng 30-60: PENDING_ADMIN_REVIEW)
        RoomRequest midRiskReq = roomRequest(bId, "Phòng Chờ Duyệt 40đ", List.of(), 2);
        midRiskReq.setListedPrice(400_000L);
        midRiskReq.setStandardDeposit(0L);
        Long midRiskId = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/rooms")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(midRiskReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.riskScore").value(40))
                .andExpect(jsonPath("$.isPublic").value(false))
                .andReturn().getResponse().getContentAsString()).get("id").asLong();

        // Đang chờ duyệt -> public search KHÔNG thấy; Admin approve -> hiện ngay trên public search!
        mockMvc.perform(get("/api/v1/public/rooms/search").param("landlordId", landlordA.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(0)));

        mockMvc.perform(post("/api/v1/admin/rooms/{id}/approve", midRiskId).with(asUser(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.moderationStatus").value("APPROVED"));

        mockMvc.perform(get("/api/v1/public/rooms/search").param("landlordId", landlordA.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].id").value(midRiskId));
    }

    // ==================== 64. BẮN NGƯỢC TOÀN BỘ LUỒNG TIỀN & ÂM ĐƠN GIÁ AMEND ====================

    @Test
    @DisplayName("[Láo & Ảo] Hóa đơn tháng bấm confirm-refund -> 400; hóa đơn PENDING_REFUND bấm confirm-payment & confirm-transferred -> 400; amend gửi appliedUnitPrice âm -> 400")
    void absurd_ReverseMoneyFlowsAndNegativeAmendPriceBlocked() throws Exception {
        Long bId = apiCreateBuilding("Tòa Ngược Đời");
        Long elecId = apiCreateService("Điện", "ELECTRICITY", "kWh", 3500L, BillingMethod.METER_INDEX);
        Long roomId = apiCreateRoom(bId, "P_REV", List.of(elecId), 2);
        Long repId = apiCreateTenant("Khách Ngược", "127");
        Tenant t = tenantRepository.findById(repId).orElseThrow();
        t.setUser(tenantUser1);
        t.setLinkStatus(TenantLinkStatus.LINKED);
        tenantRepository.save(t);
        flushAndClear();

        LocalDate start = LocalDate.now().withDayOfMonth(1);
        Long cId = apiCreateContract(roomId, repId, List.of(repId), start, start.plusMonths(6),
                3_000_000L, 3_000_000L, List.of());

        // Amend với appliedUnitPrice = -5000 -> bị chặn @Min(0) = 400!
        ContractAmendRequest negAmendSvc = ContractAmendRequest.builder()
                .startDate(start).endDate(start.plusMonths(7)).rentPrice(3_000_000L).amendmentReason("Giá điện âm")
                .services(List.of(ContractServiceItemRequest.builder().serviceId(elecId).appliedUnitPrice(-5000L).build()))
                .build();
        mockMvc.perform(post("/api/v1/landlord/contracts/{id}/amend", cId)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(negAmendSvc)))
                .andExpect(status().isBadRequest());

        // Hóa đơn MONTHLY UNPAID bấm confirm-refund -> 400
        CreateInvoiceRequest monthlyReq = new CreateInvoiceRequest();
        monthlyReq.setContractId(cId);
        monthlyReq.setBillingPeriod(start.format(PERIOD_FMT));
        monthlyReq.setDueDate(LocalDate.now().plusDays(5));
        monthlyReq.setIsDraft(false);
        Long monthlyId = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(monthlyReq)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/confirm-refund", monthlyId).with(asUser(landlordA)))
                .andExpect(status().isBadRequest());

        // Thu đủ rồi thanh lý (PENDING_REFUND) -> bấm payment (400), confirm-transferred (400)
        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/payment", monthlyId)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentAmount\":3000000}"))
                .andExpect(status().isOk());

        Long termId = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/contracts/{id}/terminate", cId)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING_REFUND"))
                .andReturn().getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/payment", termId)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentAmount\":0}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/v1/tenant/invoices/{id}/confirm-transferred", termId).with(asUser(tenantUser1)))
                .andExpect(status().isBadRequest());
    }

    // ==================== 65. 1 KHÁCH THUÊ CÙNG LÚC 3 PHÒNG: LIÊN KẾT 1 LẦN THẤY CẢ 3, BỊ ĐUỔI 1, THANH LÝ 1 ====================

    @Test
    @DisplayName("[Láo & Ảo] 1 hồ sơ khách thuê cùng lúc ký 3 hợp đồng ở 3 phòng -> accept lời mời 1 lần thấy cả 3 -> bị đuổi khỏi phòng 2 còn 2 -> thanh lý phòng 1 còn 1 ACTIVE & 1 TERMINATED")
    void absurd_OneTenantThreeSimultaneousContracts_SingleLinkAcceptSeesAll_RemoveAndTerminateScopedCorrectly() throws Exception {
        Long bId = apiCreateBuilding("Tòa Đại Gia 3 Phòng");
        Long r1 = apiCreateRoom(bId, "P_31", List.of(), 2);
        Long r2 = apiCreateRoom(bId, "P_32", List.of(), 2);
        Long r3 = apiCreateRoom(bId, "P_33", List.of(), 2);

        Long sharedTenant = apiCreateTenant("Đại Gia Thuê 3 Phòng", "128");
        Long rep2 = apiCreateTenant("Đại Diện P32", "129");
        Long rep3 = apiCreateTenant("Đại Diện P33", "130");

        LocalDate start = LocalDate.now().withDayOfMonth(1);
        Long c1 = apiCreateContract(r1, sharedTenant, List.of(sharedTenant), start, start.plusMonths(6), 3_000_000L, 0L, List.of());
        Long c2 = apiCreateContract(r2, rep2, List.of(rep2, sharedTenant), start, start.plusMonths(6), 3_000_000L, 0L, List.of());
        Long c3 = apiCreateContract(r3, rep3, List.of(rep3, sharedTenant), start, start.plusMonths(6), 3_000_000L, 0L, List.of());

        // Mời liên kết tài khoản tenantUser1 cho sharedTenant -> accept 1 lần duy nhất
        mockMvc.perform(post("/api/v1/landlord/tenants/{id}/invite-link", sharedTenant)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":" + tenantUser1.getId() + "}"))
                .andExpect(status().isOk());
        Long invId = objectMapper.readTree(mockMvc.perform(
                        get("/api/v1/tenant/link-invitations/pending").with(asUser(tenantUser1)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("invitation").get("id").asLong();
        mockMvc.perform(post("/api/v1/tenant/link-invitations/{id}/accept", invId).with(asUser(tenantUser1)))
                .andExpect(status().isOk());

        // Xem thấy cả 3 hợp đồng
        mockMvc.perform(get("/api/v1/tenant/contracts").with(asUser(tenantUser1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(3)));

        // Gỡ khỏi phòng 2 (c2) -> còn 2 hợp đồng
        mockMvc.perform(delete("/api/v1/landlord/contracts/{cid}/tenants/{tid}", c2, sharedTenant).with(asUser(landlordA)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/tenant/contracts").with(asUser(tenantUser1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(2)));

        // Thanh lý c1 -> lọc status ACTIVE chỉ còn c3 (1 cái), lọc TERMINATED có c1 (1 cái)!
        mockMvc.perform(post("/api/v1/landlord/contracts/{id}/terminate", c1)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/tenant/contracts").param("status", "ACTIVE").with(asUser(tenantUser1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].id").value(c3));
        mockMvc.perform(get("/api/v1/tenant/contracts").param("status", "TERMINATED").with(asUser(tenantUser1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].id").value(c1));
    }

    // ==================== 66. JOB SCHEDULE OVERDUE & TÍNH COMPUTED AMOUNT KHI BỎ CỘT AMOUNT ====================

    @Test
    @DisplayName("[Scheduler & InvoiceItem] Job OVERDUE chuyển đúng UNPAID/PARTIALLY_PAID quá hạn sang OVERDUE, bỏ qua DRAFT/PAID; sửa dueDate mới trả về UNPAID; item tự tính amount = qty * unitPrice")
    void overdueScheduler_MarksOnlyPastDueUnpaidAndPartiallyPaid_AndComputedItemAmountWorks() throws Exception {
        Long bId = apiCreateBuilding("Tòa Overdue Job");
        Long rUnpaid = apiCreateRoom(bId, "P_OD1", List.of(), 2);
        Long rPartial = apiCreateRoom(bId, "P_OD2", List.of(), 2);
        Long rDraft = apiCreateRoom(bId, "P_OD3", List.of(), 2);
        Long t1 = apiCreateTenant("Khách Overdue 1", "131");
        Long t2 = apiCreateTenant("Khách Overdue 2", "132");
        Long t3 = apiCreateTenant("Khách Draft 3", "133");

        YearMonth ym = YearMonth.now();
        Long c1 = apiCreateContract(rUnpaid, t1, List.of(t1), ym.atDay(1), ym.plusMonths(6).atEndOfMonth(), 3_000_000L, 0L, List.of());
        Long c2 = apiCreateContract(rPartial, t2, List.of(t2), ym.atDay(1), ym.plusMonths(6).atEndOfMonth(), 4_000_000L, 0L, List.of());
        Long c3 = apiCreateContract(rDraft, t3, List.of(t3), ym.atDay(1), ym.plusMonths(6).atEndOfMonth(), 2_000_000L, 0L, List.of());

        String period = ym.format(PERIOD_FMT);
        CreateInvoiceRequest req1 = new CreateInvoiceRequest();
        req1.setContractId(c1);
        req1.setBillingPeriod(period);
        req1.setDueDate(LocalDate.now().plusDays(5));
        req1.setIsDraft(false);
        req1.setAdjustments(List.of(InvoiceAdjustmentRequest.builder()
                .type(AdjustmentType.SURCHARGE).reason("Phí vệ sinh").amount(250_000L).build()));
        Long inv1Id = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAmount").value(3_250_000))
                .andExpect(jsonPath("$.items[0].amount").value(3_000_000))
                .andExpect(jsonPath("$.items[1].unitPrice").value(250_000))
                .andExpect(jsonPath("$.items[1].amount").value(250_000))
                .andReturn().getResponse().getContentAsString()).get("id").asLong();

        CreateInvoiceRequest req2 = new CreateInvoiceRequest();
        req2.setContractId(c2);
        req2.setBillingPeriod(period);
        req2.setDueDate(LocalDate.now().plusDays(5));
        req2.setIsDraft(false);
        Long inv2Id = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req2)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("id").asLong();
        mockMvc.perform(post("/api/v1/landlord/invoices/{id}/payment", inv2Id)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentAmount\":1000000}"))
                .andExpect(status().isOk());

        CreateInvoiceRequest req3 = new CreateInvoiceRequest();
        req3.setContractId(c3);
        req3.setBillingPeriod(period);
        req3.setDueDate(LocalDate.now().minusDays(2));
        req3.setIsDraft(true);
        Long inv3DraftId = objectMapper.readTree(mockMvc.perform(post("/api/v1/landlord/invoices")
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req3)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("id").asLong();

        // Lùi dueDate của inv1 và inv2 về quá khứ rồi kích hoạt scheduler
        Invoice i1 = invoiceRepository.findById(inv1Id).orElseThrow();
        i1.setDueDate(LocalDate.now().minusDays(1));
        invoiceRepository.save(i1);
        Invoice i2 = invoiceRepository.findById(inv2Id).orElseThrow();
        i2.setDueDate(LocalDate.now().minusDays(3));
        invoiceRepository.save(i2);
        flushAndClear();

        invoiceOverdueScheduler.markOverdueInvoices();
        flushAndClear();

        assertEquals(InvoiceStatus.OVERDUE, invoiceRepository.findById(inv1Id).orElseThrow().getStatus());
        assertEquals(InvoiceStatus.OVERDUE, invoiceRepository.findById(inv2Id).orElseThrow().getStatus());
        assertEquals(InvoiceStatus.DRAFT, invoiceRepository.findById(inv3DraftId).orElseThrow().getStatus());

        // Gia hạn dueDate cho inv1 -> tự chuyển về UNPAID
        InvoiceUpdateRequest extendDue = new InvoiceUpdateRequest();
        extendDue.setDueDate(LocalDate.now().plusDays(7));
        mockMvc.perform(put("/api/v1/landlord/invoices/{id}", inv1Id)
                        .with(asUser(landlordA)).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(extendDue)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UNPAID"));
    }
}
