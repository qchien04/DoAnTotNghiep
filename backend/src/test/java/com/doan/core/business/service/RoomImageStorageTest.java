package com.doan.core.business.service;

import com.doan.core.business.dto.room.RoomImageUploadResponse;
import com.doan.core.business.entity.RoomImage;
import com.doan.core.business.repository.BuildingRepository;
import com.doan.core.business.repository.ContractRepository;
import com.doan.core.business.repository.NotificationRepository;
import com.doan.core.business.repository.RoomAuditLogRepository;
import com.doan.core.business.repository.RoomImageRepository;
import com.doan.core.business.repository.RoomRepository;
import com.doan.core.business.repository.UserRepository;
import com.doan.core.business.repository.UtilityServiceRepository;
import com.doan.core.business.service.impl.FileStorageServiceImpl;
import com.doan.core.business.service.impl.RoomServiceImpl;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RoomImageStorageTest {

    @TempDir
    Path tempDir;

    @Mock
    private RoomRepository roomRepository;
    @Mock
    private BuildingRepository buildingRepository;
    @Mock
    private ContractRepository contractRepository;
    @Mock
    private UtilityServiceRepository utilityServiceRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private RoomImageRepository roomImageRepository;
    @Mock
    private RoomAuditLogRepository roomAuditLogRepository;
    @Mock
    private RoomRiskScoringService roomRiskScoringService;
    @Mock
    private RoomAuditLogService roomAuditLogService;
    @Mock
    private NotificationRepository notificationRepository;

    private FileStorageServiceImpl fileStorageService;
    private RoomServiceImpl roomService;

    @BeforeEach
    void setUp() {
        fileStorageService = new FileStorageServiceImpl();
        ReflectionTestUtils.setField(fileStorageService, "uploadDir", tempDir.resolve("public").toString());
        ReflectionTestUtils.setField(fileStorageService, "baseSecureDir", tempDir.resolve("secure").toString());
        fileStorageService.init();

        roomService = new RoomServiceImpl(
                roomRepository,
                buildingRepository,
                contractRepository,
                utilityServiceRepository,
                userRepository,
                roomImageRepository,
                roomAuditLogRepository,
                roomRiskScoringService,
                fileStorageService,
                new ObjectMapper(),
                roomAuditLogService,
                notificationRepository
        );
    }

    private byte[] createSamplePngBytes() throws Exception {
        BufferedImage img = new BufferedImage(120, 90, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(30, 144, 255));
        g.fillRect(0, 0, 120, 90);
        g.dispose();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(img, "png", baos);
        return baos.toByteArray();
    }

    @Test
    @DisplayName("Upload ảnh PNG trả về watermarkedUrl và xem preview theo fileKey đọc đúng file .png thật")
    void uploadAndPreviewPngRoomImage_LoadsActualUploadedPngWithWatermark() throws Exception {
        byte[] pngBytes = createSamplePngBytes();
        MockMultipartFile file = new MockMultipartFile("files", "my-room.png", "image/png", pngBytes);

        when(roomImageRepository.findImagesOfOtherLandlords(2L)).thenReturn(List.of());

        List<RoomImageUploadResponse> uploaded = roomService.uploadRoomImages(2L, new MultipartFile[]{file});
        assertEquals(1, uploaded.size());
        String fileKey = uploaded.get(0).getFileKey();
        assertTrue(uploaded.get(0).getStoragePath().endsWith(".png"));

        when(roomImageRepository.findByFileKey(fileKey)).thenReturn(Optional.empty());

        byte[] watermarkedBytes = roomService.getWatermarkedImageByFileKey(fileKey);
        assertNotNull(watermarkedBytes);
        assertTrue(watermarkedBytes.length > 0);

        BufferedImage decoded = ImageIO.read(new ByteArrayInputStream(watermarkedBytes));
        assertNotNull(decoded);
        assertEquals(120, decoded.getWidth());
        assertEquals(90, decoded.getHeight());
        // Center-left pixel should preserve the uploaded blue color rather than falling back to Unsplash
        Color sampled = new Color(decoded.getRGB(10, 10));
        assertTrue(sampled.getBlue() > 200 && sampled.getRed() < 60, "Expected uploaded blue pixel, got: " + sampled);
    }
}
