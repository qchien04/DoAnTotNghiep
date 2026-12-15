package com.doan.core.business.controller;

import com.doan.core.business.dto.room.RoomRequest;
import com.doan.core.business.entity.Building;
import com.doan.core.business.entity.Role;
import com.doan.core.business.entity.Room;
import com.doan.core.business.entity.User;
import com.doan.core.business.enums.RoomStatus;
import com.doan.core.business.enums.UserStatus;
import com.doan.core.business.repository.*;
import com.doan.core.common.security.UserPrincipal;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Kiểm thử trực tiếp hành vi API (không bọc @Transactional ở lớp test để quan sát đúng commit/rollback thực tế)
 * cho các tình huống tạo/sửa 2 phòng có ảnh giống nhau / sao chép ảnh / lách kiểm duyệt.
 */
@SpringBootTest
@AutoConfigureMockMvc
class RoomDuplicateImageApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BuildingRepository buildingRepository;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private RoomImageRepository roomImageRepository;

    @Autowired
    private RoomAuditLogRepository roomAuditLogRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final List<Long> createdRoomIds = new ArrayList<>();
    private final List<Long> createdBuildingIds = new ArrayList<>();
    private final List<Long> createdUserIds = new ArrayList<>();
    private final List<Path> createdFiles = new ArrayList<>();

    private User landlordA;
    private User landlordB;
    private User adminUser;
    private Building buildingA;
    private Building buildingB;

    @BeforeEach
    void setUp() {
        adminUser = createUser(Role.ROLE_ADMIN, "Admin Test");
        landlordA = createUser(Role.ROLE_LANDLORD, "Chủ trọ A");
        landlordB = createUser(Role.ROLE_LANDLORD, "Chủ trọ B");
        buildingA = createBuilding(landlordA, "Tòa nhà A");
        buildingB = createBuilding(landlordB, "Tòa nhà B");
    }

    @AfterEach
    void tearDown() {
        for (Long rid : createdRoomIds) {
            jdbcTemplate.update("DELETE FROM room_audit_logs WHERE room_id = ?", rid);
            jdbcTemplate.update("DELETE FROM room_images WHERE room_id = ?", rid);
            jdbcTemplate.update("DELETE FROM room_services WHERE room_id = ?", rid);
            jdbcTemplate.update("DELETE FROM rooms WHERE id = ?", rid);
        }
        for (Long bid : createdBuildingIds) {
            jdbcTemplate.update("DELETE FROM buildings WHERE id = ?", bid);
        }
        for (Long uid : createdUserIds) {
            jdbcTemplate.update("DELETE FROM users WHERE id = ?", uid);
        }
        for (Path p : createdFiles) {
            try {
                Files.deleteIfExists(p);
            } catch (Exception ignored) {
            }
        }
        createdRoomIds.clear();
        createdBuildingIds.clear();
        createdUserIds.clear();
        createdFiles.clear();
    }

    private String uid() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 8);
    }

    private User createUser(Role role, String fullName) {
        String s = uid();
        String digits = String.format("%08d", Math.abs(s.hashCode()) % 100_000_000);
        User u = userRepository.save(User.builder()
                .username("imgtest_" + s)
                .password("$2a$10$dummyhashfortestingonly1234567890123456789012")
                .fullName(fullName)
                .email("imgtest_" + s + "@test.vn")
                .phone("09" + digits)
                .role(role)
                .status(UserStatus.ACTIVE)
                .enabled(true)
                .build());
        createdUserIds.add(u.getId());
        return u;
    }

    private Building createBuilding(User landlord, String name) {
        Building b = buildingRepository.save(Building.builder()
                .landlord(landlord)
                .name(name + " " + uid())
                .provinceId(1)
                .wardId(367)
                .addressDetail("Số 15 Ngõ 68 Triều Khúc")
                .numFloors(5)
                .build());
        createdBuildingIds.add(b.getId());
        return b;
    }

    private RequestPostProcessor asUser(User user) {
        return SecurityMockMvcRequestPostProcessors.user(UserPrincipal.create(user));
    }

    private byte[] renderPatternJpeg(int seed, int width, int height) throws Exception {
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        if (seed >= 80) {
            // Họa tiết sọc dọc + hình tròn ngược hoàn toàn để dHash cách xa (> 25 bits) với gradient ngang/chính
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, width, height);
            g.setColor(Color.BLACK);
            int stripes = 5 + (seed % 4);
            for (int i = 0; i < stripes; i++) {
                if ((i + seed) % 2 == 0) {
                    g.fillRect((i * width) / stripes, 0, width / (stripes * 2), height);
                }
            }
            g.fillRect(0, (seed % 3) * (height / 4), width, height / 6);
        } else {
            GradientPaint gp = new GradientPaint(
                    0, 0, new Color((seed * 53) % 255, (seed * 97) % 255, (seed * 131) % 255),
                    width, height, new Color((seed * 179 + 40) % 255, (seed * 211 + 70) % 255, (seed * 29 + 110) % 255));
            g.setPaint(gp);
            g.fillRect(0, 0, width, height);

            g.setColor(Color.WHITE);
            g.fillRect(width / 6 + (seed % 3) * 30, height / 5, width / 3, height / 3);
            g.setColor(Color.DARK_GRAY);
            g.fillOval(width / 2, height / 2 - (seed % 2) * 40, width / 4, height / 4);
        }
        g.dispose();

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(img, "jpg", baos);
        return baos.toByteArray();
    }

    private byte[] renderSolidColorJpeg(Color color, int width, int height) throws Exception {
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(color);
        g.fillRect(0, 0, width, height);
        g.dispose();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(img, "jpg", baos);
        return baos.toByteArray();
    }

    private JsonNode uploadRoomImages(User landlord, List<byte[]> imagesBytes) throws Exception {
        MockMultipartHttpServletRequestBuilder req = multipart("/api/v1/landlord/rooms/upload-images");
        for (int i = 0; i < imagesBytes.size(); i++) {
            req.file(new MockMultipartFile("files", "room_" + i + ".jpg", "image/jpeg", imagesBytes.get(i)));
        }
        MvcResult res = mockMvc.perform(req.with(asUser(landlord)))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode arr = objectMapper.readTree(res.getResponse().getContentAsString());
        for (JsonNode item : arr) {
            if (item.hasNonNull("fileKey")) {
                createdFiles.add(Paths.get("uploads/secure/rooms", item.get("fileKey").asText() + ".jpg").toAbsolutePath());
            }
        }
        return arr;
    }

    private RoomRequest buildRoomRequest(Long buildingId, String name, JsonNode uploadedArr, boolean includeHashes) {
        List<String> urls = new ArrayList<>();
        List<String> hashes = new ArrayList<>();
        for (JsonNode item : uploadedArr) {
            urls.add(item.get("watermarkedUrl").asText());
            hashes.add(item.get("imageHash").asText());
        }
        RoomRequest req = new RoomRequest();
        req.setBuildingId(buildingId);
        req.setName(name);
        req.setFloor(2);
        req.setArea(BigDecimal.valueOf(25.0));
        req.setListedPrice(3_500_000L);
        req.setStandardDeposit(3_500_000L);
        req.setMaxCapacity(2);
        req.setDescription("Phòng sạch sẽ thoáng mát khu vực Thanh Xuân gần đại học.");
        req.setImageUrls(urls);
        if (includeHashes) {
            req.setImageHashes(hashes);
        }
        req.setIsPublic(true);
        return req;
    }

    private Long trackRoomId(String responseJson) throws Exception {
        long id = objectMapper.readTree(responseJson).get("id").asLong();
        createdRoomIds.add(id);
        return id;
    }

    @Test
    @DisplayName("Case 1: Cùng 1 chủ trọ tạo 2 phòng dùng y hệt 3 ảnh giống nhau -> KHÔNG bị khóa")
    void sameLandlordTwoRoomsSameImages_allowed() throws Exception {
        List<byte[]> imgs = List.of(
                renderPatternJpeg(1, 600, 400),
                renderPatternJpeg(2, 600, 400),
                renderPatternJpeg(3, 600, 400)
        );
        JsonNode up1 = uploadRoomImages(landlordA, imgs);
        MvcResult r1 = mockMvc.perform(post("/api/v1/landlord/rooms")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                buildRoomRequest(buildingA.getId(), "Phòng 101-" + uid(), up1, true))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.moderationStatus").value("APPROVED"))
                .andExpect(jsonPath("$.isPublic").value(true))
                .andReturn();
        trackRoomId(r1.getResponse().getContentAsString());

        // Cùng chủ trọ A upload lại 3 ảnh giống hệt cho Phòng 102
        JsonNode up2 = uploadRoomImages(landlordA, imgs);
        for (JsonNode item : up2) {
            assertFalse(item.get("duplicateWithOtherLandlord").asBoolean(), "Cùng chủ trọ dùng lại ảnh của chính mình không bị cảnh báo trùng");
        }

        MvcResult r2 = mockMvc.perform(post("/api/v1/landlord/rooms")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                buildRoomRequest(buildingA.getId(), "Phòng 102-" + uid(), up2, true))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.moderationStatus").value("APPROVED"))
                .andExpect(jsonPath("$.isPublic").value(true))
                .andExpect(jsonPath("$.riskScore").value(0))
                .andReturn();
        trackRoomId(r2.getResponse().getContentAsString());
    }

    @Test
    @DisplayName("Case 2: Chủ trọ B tạo phòng lấy y hệt ảnh của Chủ trọ A -> upload cảnh báo, tạo phòng báo 403 NHƯNG DB bị @Transactional rollback mất bản ghi khóa!")
    void otherLandlordStolenExactImages_api403AndObserveRollback() throws Exception {
        List<byte[]> imgs = List.of(
                renderPatternJpeg(10, 600, 400),
                renderPatternJpeg(11, 600, 400),
                renderPatternJpeg(12, 600, 400)
        );
        JsonNode upA = uploadRoomImages(landlordA, imgs);
        MvcResult rA = mockMvc.perform(post("/api/v1/landlord/rooms")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                buildRoomRequest(buildingA.getId(), "Phòng Gốc A-" + uid(), upA, true))))
                .andExpect(status().isOk())
                .andReturn();
        trackRoomId(rA.getResponse().getContentAsString());

        // Chủ trọ B upload đúng 3 ảnh đó -> phải cảnh báo sớm duplicateWithOtherLandlord = true
        JsonNode upB = uploadRoomImages(landlordB, imgs);
        assertTrue(upB.get(0).get("duplicateWithOtherLandlord").asBoolean());
        assertNotNull(upB.get(0).get("duplicateWarningMessage").asText());

        String roomBName = "Phòng Copy B-" + uid();
        // Chủ trọ B vẫn cố gửi tạo phòng -> trả 403 ROOM_007
        mockMvc.perform(post("/api/v1/landlord/rooms")
                        .with(asUser(landlordB))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                buildRoomRequest(buildingB.getId(), roomBName, upB, true))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ROOM_007"));

        // KIỂM TRA THỰC TẾ TRONG DB: @Transactional của createRoom đã ROLLBACK sạch hay có lưu LOCKED_STOLEN_IMAGES?
        List<Room> persistedB = roomRepository.findAll().stream()
                .filter(r -> roomBName.equals(r.getName()))
                .toList();
        persistedB.forEach(r -> createdRoomIds.add(r.getId()));

        System.out.println("[OBS-CASE-2] Số bản ghi phòng B còn lại trong DB sau 403 ROOM_007 = " + persistedB.size());
        // Thực tế hiện tại trong code: bị @Transactional rollback nên size == 0!
        assertEquals(0, persistedB.size(),
                "XÁC NHẬN BUG THỰC TẾ: Do createRoom dùng @Transactional mặc định (rollback RuntimeException), khi ném BaseException 403 toàn bộ bản ghi LOCKED_STOLEN_IMAGES và AuditLog bị rollback mất sạch!");
    }

    @Test
    @DisplayName("Case 3: Chủ trọ B tải ảnh resize/re-compress từ ảnh của A -> dHash Hamming <= 8 vẫn phát hiện trùng")
    void otherLandlordResizedImages_stillDetected() throws Exception {
        List<byte[]> origImgs = List.of(
                renderPatternJpeg(21, 800, 600),
                renderPatternJpeg(22, 800, 600),
                renderPatternJpeg(23, 800, 600)
        );
        JsonNode upA = uploadRoomImages(landlordA, origImgs);
        MvcResult rA = mockMvc.perform(post("/api/v1/landlord/rooms")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                buildRoomRequest(buildingA.getId(), "Phòng Gốc 800x600-" + uid(), upA, true))))
                .andExpect(status().isOk())
                .andReturn();
        trackRoomId(rA.getResponse().getContentAsString());

        // B resize xuống 400x300 rồi upload
        List<byte[]> resizedImgs = List.of(
                renderPatternJpeg(21, 400, 300),
                renderPatternJpeg(22, 400, 300),
                renderPatternJpeg(23, 400, 300)
        );
        JsonNode upB = uploadRoomImages(landlordB, resizedImgs);
        assertTrue(upB.get(0).get("duplicateWithOtherLandlord").asBoolean(), "Ảnh resize cùng nội dung vẫn bị dHash phát hiện trùng");
    }

    @Test
    @DisplayName("Case 4: Chủ trọ B LÁCH LUẬT bằng cách upload ảnh của A rồi bỏ trống imageHashes lúc tạo phòng -> VẪN ĐĂNG PUBLIC THÀNH CÔNG!")
    void otherLandlordBypassByOmittingImageHashes_succeedsInCurrentCode() throws Exception {
        List<byte[]> imgs = List.of(
                renderPatternJpeg(31, 600, 400),
                renderPatternJpeg(32, 600, 400),
                renderPatternJpeg(33, 600, 400)
        );
        JsonNode upA = uploadRoomImages(landlordA, imgs);
        MvcResult rA = mockMvc.perform(post("/api/v1/landlord/rooms")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                buildRoomRequest(buildingA.getId(), "Phòng Gốc Bypass-" + uid(), upA, true))))
                .andExpect(status().isOk())
                .andReturn();
        trackRoomId(rA.getResponse().getContentAsString());

        JsonNode upB = uploadRoomImages(landlordB, imgs);
        assertTrue(upB.get(0).get("duplicateWithOtherLandlord").asBoolean());

        // B cố tình gửi request KHÔNG kèm imageHashes (hoặc gửi hash giả)
        RoomRequest bypassReq = buildRoomRequest(buildingB.getId(), "Phòng Lách Hash-" + uid(), upB, false);
        bypassReq.setImageHashes(null);

        MvcResult rB = mockMvc.perform(post("/api/v1/landlord/rooms")
                        .with(asUser(landlordB))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bypassReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.moderationStatus").value("APPROVED"))
                .andExpect(jsonPath("$.isPublic").value(true))
                .andReturn();
        trackRoomId(rB.getResponse().getContentAsString());
        System.out.println("[OBS-CASE-4] Chủ trọ B bỏ imageHashes đã lách qua check trùng ảnh và được APPROVED công khai!");
    }

    @Test
    @DisplayName("Case 5: Chủ trọ B tạo phòng sạch trước rồi UPDATE sửa ảnh trùng của A -> API trả 403 nhưng DB rollback, phòng B vẫn APPROVED công khai!")
    void otherLandlordUpdateExistingRoomWithStolenImage_rollbackLeavesRoomApproved() throws Exception {
        List<byte[]> imgsA = List.of(
                renderPatternJpeg(41, 600, 400),
                renderPatternJpeg(42, 600, 400),
                renderPatternJpeg(43, 600, 400)
        );
        JsonNode upA = uploadRoomImages(landlordA, imgsA);
        MvcResult rA = mockMvc.perform(post("/api/v1/landlord/rooms")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                buildRoomRequest(buildingA.getId(), "Phòng A-" + uid(), upA, true))))
                .andExpect(status().isOk())
                .andReturn();
        trackRoomId(rA.getResponse().getContentAsString());

        // B tạo phòng ban đầu bằng ảnh sạch khác hẳn
        List<byte[]> cleanB = List.of(
                renderPatternJpeg(81, 600, 400),
                renderPatternJpeg(82, 600, 400),
                renderPatternJpeg(83, 600, 400)
        );
        JsonNode upCleanB = uploadRoomImages(landlordB, cleanB);
        String roomBName = "Phòng B Sạch-" + uid();
        MvcResult rB = mockMvc.perform(post("/api/v1/landlord/rooms")
                        .with(asUser(landlordB))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                buildRoomRequest(buildingB.getId(), roomBName, upCleanB, true))))
                .andExpect(status().isOk())
                .andReturn();
        Long roomBId = trackRoomId(rB.getResponse().getContentAsString());

        // B sửa phòng bằng cách thay bằng ảnh trộm của A
        JsonNode upStolenB = uploadRoomImages(landlordB, imgsA);
        mockMvc.perform(put("/api/v1/landlord/rooms/" + roomBId)
                        .with(asUser(landlordB))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                buildRoomRequest(buildingB.getId(), roomBName, upStolenB, true))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ROOM_007"));

        Room roomAfterUpdate = roomRepository.findById(roomBId).orElseThrow();
        System.out.println("[OBS-CASE-5] Sau PUT 403 ROOM_007, moderationStatus thực tế trong DB = "
                + roomAfterUpdate.getModerationStatus() + ", isPublic = " + roomAfterUpdate.getIsPublic());
        assertEquals("APPROVED", roomAfterUpdate.getModerationStatus(),
                "XÁC NHẬN BUG THỰC TẾ: updateRoom ném 403 trong @Transactional làm rollback nên phòng B không hề bị chuyển sang LOCKED_STOLEN_IMAGES!");
    }

    @Test
    @DisplayName("Case 6: Hai ảnh đơn sắc khác màu (Trắng vs Đỏ trơn) của 2 chủ trọ khác nhau -> dHash cùng = 0000000000000000 nên bị báo trùng oan!")
    void solidColorDifferentColors_falsePositiveDuplicate() throws Exception {
        List<byte[]> whiteImgs = List.of(
                renderSolidColorJpeg(Color.WHITE, 400, 300),
                renderSolidColorJpeg(Color.WHITE, 400, 300),
                renderSolidColorJpeg(Color.WHITE, 400, 300)
        );
        JsonNode upA = uploadRoomImages(landlordA, whiteImgs);
        MvcResult rA = mockMvc.perform(post("/api/v1/landlord/rooms")
                        .with(asUser(landlordA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                buildRoomRequest(buildingA.getId(), "Phòng Trắng A-" + uid(), upA, true))))
                .andExpect(status().isOk())
                .andReturn();
        trackRoomId(rA.getResponse().getContentAsString());

        List<byte[]> redImgs = List.of(
                renderSolidColorJpeg(Color.RED, 400, 300),
                renderSolidColorJpeg(Color.BLUE, 400, 300),
                renderSolidColorJpeg(Color.GREEN, 400, 300)
        );
        JsonNode upB = uploadRoomImages(landlordB, redImgs);
        assertEquals("0000000000000000", upA.get(0).get("imageHash").asText());
        assertEquals("0000000000000000", upB.get(0).get("imageHash").asText());
        assertTrue(upB.get(0).get("duplicateWithOtherLandlord").asBoolean(),
                "Ảnh đơn sắc khác màu hoàn toàn vẫn có dHash=0 nên bị nhận nhầm là ảnh trùng!");
    }
}
