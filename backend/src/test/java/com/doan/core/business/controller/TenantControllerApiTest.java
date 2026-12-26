package com.doan.core.business.controller;

import com.doan.core.business.dto.building.BuildingRequest;
import com.doan.core.business.dto.complaint.TenantComplaintRequest;
import com.doan.core.business.dto.contract.ContractCreateRequest;
import com.doan.core.business.dto.room.RoomRequest;
import com.doan.core.business.dto.tenant.TenantRequest;
import com.doan.core.business.entity.User;
import com.doan.core.business.enums.ComplaintIncidentType;
import com.doan.core.business.enums.ComplaintSeverity;
import com.doan.core.business.enums.Role;
import com.doan.core.business.enums.TenantLinkStatus;
import com.doan.core.business.repository.ComplaintRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class TenantControllerApiTest extends ContractInvoiceApiTestSupport {

    private static final int HANOI_PROVINCE_ID = 1;
    private static final int BA_DINH_WARD_ID = 4;

    @Autowired
    private ComplaintRepository complaintRepository;

    private User landlordA;
    private User tenantUser1;
    private User tenantUser2;

    @BeforeEach
    void setUp() {
        landlordA = persistUserWithUniquePhone(Role.ROLE_LANDLORD, "Chủ trọ API", 91);
        tenantUser1 = persistUserWithUniquePhone(Role.ROLE_TENANT, "Người thuê API 1", 92);
        tenantUser2 = persistUserWithUniquePhone(Role.ROLE_TENANT, "Người thuê API 2", 93);
    }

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

    private Long apiCreateRoom(Long buildingId, String name) throws Exception {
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
        req.setMaxCapacity(3);
        req.setFurnishingLevel("FULL");
        req.setDescription("Phòng sạch sẽ thoáng mát");
        req.setServiceIds(List.of());
        req.setIsPublic(true);
        req.setImageUrls(List.of(
                "https://cdn.test/u1-" + uniqueSuffix() + ".jpg",
                "https://cdn.test/u2-" + uniqueSuffix() + ".jpg",
                "https://cdn.test/u3-" + uniqueSuffix() + ".jpg"));

        String json = mockMvc.perform(post("/api/v1/landlord/rooms")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(json).get("id").asLong();
    }

    private Long apiCreateLinkedTenant(User targetUser, String localPhone) throws Exception {
        TenantRequest req = new TenantRequest();
        req.setFullName(targetUser.getFullName());
        req.setPhone(localPhone);
        req.setIdCardNumber("00120001" + uniqueSuffix().substring(0, 4));
        req.setLinkUserId(targetUser.getId());

        String createdJson = mockMvc.perform(post("/api/v1/landlord/tenants")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.linkStatus").value("PENDING"))
                .andReturn().getResponse().getContentAsString();
        Long tenantId = objectMapper.readTree(createdJson).get("id").asLong();

        String pendingJson = mockMvc.perform(get("/api/v1/tenant/link-invitations/pending")
                        .with(asUser(targetUser)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasPendingInvitation").value(true))
                .andReturn().getResponse().getContentAsString();
        Long invitationId = objectMapper.readTree(pendingJson).get("invitation").get("id").asLong();

        mockMvc.perform(post("/api/v1/tenant/link-invitations/" + invitationId + "/accept")
                        .with(asUser(targetUser)))
                .andExpect(status().isOk());

        return tenantId;
    }

    @Test
    @DisplayName("API tìm kiếm tài khoản liên kết không trả phone và không tìm bằng SĐT")
    void searchLinkableUsers_NoPhoneReturnedAndNoPhoneSearch() throws Exception {
        flushAndClear();

        mockMvc.perform(get("/api/v1/landlord/tenants/linkable-users")
                        .with(asUser(landlordA))
                        .param("keyword", tenantUser1.getUsername()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].username").value(tenantUser1.getUsername()))
                .andExpect(jsonPath("$.items[0].phone").doesNotExist());

        mockMvc.perform(get("/api/v1/landlord/tenants/linkable-users")
                        .with(asUser(landlordA))
                        .param("keyword", tenantUser1.getPhone()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[?(@.id == " + tenantUser1.getId() + ")]").isEmpty());
    }

    @Test
    @DisplayName("API tạo khách thuê kèm linkUserId -> người thuê chấp nhận -> chủ trọ xóa hồ sơ qua API thành công")
    void createWithLinkUser_ThenAccept_ThenDeleteTenant_ViaApi() throws Exception {
        Long tenantId = apiCreateLinkedTenant(tenantUser1, "0901234567");
        flushAndClear();

        assertEquals(TenantLinkStatus.LINKED, tenantRepository.findById(tenantId).orElseThrow().getLinkStatus());

        mockMvc.perform(delete("/api/v1/landlord/tenants/" + tenantId)
                        .with(asUser(landlordA)))
                .andExpect(status().isOk());
        flushAndClear();

        assertTrue(tenantRepository.findById(tenantId).isEmpty());
        assertTrue(invitationRepository.findByTenantId(tenantId).isEmpty());
        assertTrue(userRepository.findById(tenantUser1.getId()).isPresent());
    }

    @Test
    @DisplayName("API full luồng: tạo hợp đồng -> thêm thành viên -> gửi khiếu nại -> gỡ khỏi hợp đồng -> xóa khách thuê")
    void fullApiWorkflow_CreateContract_AddMember_Complaint_RemoveMember_DeleteTenant() throws Exception {
        Long buildingId = apiCreateBuilding("Tòa Test API");
        Long roomId = apiCreateRoom(buildingId, "P101");
        Long repTenantId = apiCreateLinkedTenant(tenantUser1, "0901111111");
        Long memberTenantId = apiCreateLinkedTenant(tenantUser2, "0902222222");

        ContractCreateRequest contractReq = new ContractCreateRequest();
        contractReq.setRoomId(roomId);
        contractReq.setRepresentativeTenantId(repTenantId);
        contractReq.setTenantIds(List.of(repTenantId));
        contractReq.setStartDate(LocalDate.now());
        contractReq.setEndDate(LocalDate.now().plusMonths(6));
        contractReq.setRentPrice(3_000_000L);
        contractReq.setDepositAmount(3_000_000L);
        contractReq.setPaymentCycleDay(5);
        contractReq.setServices(List.of());

        String contractJson = mockMvc.perform(post("/api/v1/landlord/contracts")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(contractReq)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        Long contractId = objectMapper.readTree(contractJson).get("id").asLong();

        // Thêm thành viên qua API hợp đồng
        mockMvc.perform(post("/api/v1/landlord/contracts/" + contractId + "/tenants/" + memberTenantId)
                        .with(asUser(landlordA)))
                .andExpect(status().isOk());

        // Thành viên gửi khiếu nại qua API người thuê
        TenantComplaintRequest complaintReq = TenantComplaintRequest.builder()
                .contractId(contractId)
                .type(ComplaintIncidentType.AIR_CONDITIONER)
                .urgency(ComplaintSeverity.MEDIUM)
                .title("Hỏng điều hòa")
                .content("Điều hòa không mát")
                .build();

        String complaintJson = mockMvc.perform(post("/api/v1/tenant/complaints")
                        .with(asUser(tenantUser2))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(complaintReq)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        Long complaintId = objectMapper.readTree(complaintJson).get("id").asLong();
        flushAndClear();

        // Đang trong hợp đồng -> xóa khách thuê bị chặn 400
        mockMvc.perform(delete("/api/v1/landlord/tenants/" + memberTenantId)
                        .with(asUser(landlordA)))
                .andExpect(status().isBadRequest());

        // Gỡ thành viên khỏi hợp đồng ACTIVE qua API
        mockMvc.perform(delete("/api/v1/landlord/contracts/" + contractId + "/tenants/" + memberTenantId)
                        .with(asUser(landlordA)))
                .andExpect(status().isOk());
        flushAndClear();

        // Xóa hồ sơ khách thuê qua API -> cascade khiếu nại sạch sẽ trên PostgreSQL
        mockMvc.perform(delete("/api/v1/landlord/tenants/" + memberTenantId)
                        .with(asUser(landlordA)))
                .andExpect(status().isOk());
        flushAndClear();

        assertTrue(tenantRepository.findById(memberTenantId).isEmpty());
        assertTrue(complaintRepository.findById(complaintId).isEmpty());
        assertTrue(contractRepository.findById(contractId).isPresent());
        assertTrue(userRepository.findById(tenantUser2.getId()).isPresent());
    }
}
