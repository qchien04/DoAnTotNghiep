package com.doan.core.business.service;

import com.doan.core.business.dto.room.RoomRequest;
import com.doan.core.business.dto.room.RoomResponse;
import com.doan.core.business.dto.room.RoomRiskEvaluationResult;
import com.doan.core.business.entity.Building;
import com.doan.core.business.entity.Role;
import com.doan.core.business.entity.Room;
import com.doan.core.business.entity.RoomImage;
import com.doan.core.business.entity.User;
import com.doan.core.business.enums.RoomStatus;
import com.doan.core.business.enums.UserStatus;
import com.doan.core.business.repository.BuildingRepository;
import com.doan.core.business.repository.ContractRepository;
import com.doan.core.business.repository.RoomAuditLogRepository;
import com.doan.core.business.repository.RoomImageRepository;
import com.doan.core.business.repository.RoomRepository;
import com.doan.core.business.repository.UserRepository;
import com.doan.core.business.repository.UtilityServiceRepository;
import com.doan.core.business.service.impl.RoomServiceImpl;
import com.doan.core.common.exception.BaseException;
import com.doan.core.common.exception.ErrorCode;
import com.doan.core.common.security.UserPrincipal;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RoomServicePostTest {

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
    private FileStorageService fileStorageService;
    @Mock
    private RoomAuditLogService roomAuditLogService;
    @Spy
    private ObjectMapper objectMapper = new ObjectMapper();

    @InjectMocks
    private RoomServiceImpl roomService;

    private User landlord;
    private Room room;

    @BeforeEach
    void setUp() {
        landlord = User.builder()
                .username("landlord1")
                .fullName("Chủ Trọ A")
                .email("landlord1@test.vn")
                .phone("0912345678")
                .role(Role.ROLE_LANDLORD)
                .status(UserStatus.ACTIVE)
                .build();
        landlord.setId(2L);

        Building building = Building.builder()
                .name("Tòa Ánh Dương")
                .landlord(landlord)
                .build();
        building.setId(10L);

        room = Room.builder()
                .name("Phòng 101")
                .building(building)
                .landlord(landlord)
                .area(BigDecimal.valueOf(25))
                .listedPrice(3500000L)
                .standardDeposit(3500000L)
                .status(RoomStatus.AVAILABLE)
                .moderationStatus("APPROVED")
                .isPublic(false)
                .build();
        room.setId(100L);
        room.setImages(List.of(
                RoomImage.builder().room(room).imageUrl("img1.jpg").imageHash("hash1").build(),
                RoomImage.builder().room(room).imageUrl("img2.jpg").imageHash("hash2").build(),
                RoomImage.builder().room(room).imageUrl("img3.jpg").imageHash("hash3").build()
        ));
        room.setCreatedAt(LocalDateTime.now().minusDays(2));
        room.setUpdatedAt(LocalDateTime.now().minusDays(2));

        UserPrincipal principal = UserPrincipal.create(landlord);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private RoomRiskEvaluationResult approvedResult() {
        return RoomRiskEvaluationResult.builder()
                .totalRiskScore(0)
                .moderationAction("APPROVED")
                .roomStatus(RoomStatus.AVAILABLE)
                .isPublic(true)
                .moderationReason("An toàn")
                .build();
    }

    @Test
    @DisplayName("Đăng phòng chạy lại đánh giá rủi ro thành công, bật isPublic = true và cập nhật updated_at, last_posted_at")
    void postRoom_FirstTime_EvaluatesRiskPublishesAndUpdatesTimestamps() {
        LocalDateTime before = LocalDateTime.now().minusSeconds(1);
        when(roomRepository.findByIdAndBuildingLandlordId(100L, 2L)).thenReturn(Optional.of(room));
        when(roomRiskScoringService.evaluateRoomRisk(eq(2L), eq(100L), any(RoomRequest.class)))
                .thenReturn(approvedResult());
        when(roomRepository.saveAndFlush(any(Room.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.findById(2L)).thenReturn(Optional.of(landlord));

        RoomResponse response = roomService.postRoom(100L);

        assertNotNull(response);
        assertEquals(Boolean.TRUE, response.getIsPublic());
        assertEquals("APPROVED", response.getModerationStatus());
        assertNotNull(response.getUpdatedAt());
        assertNotNull(response.getLastPostedAt());
        assertFalse(response.getUpdatedAt().isBefore(before));
        assertFalse(response.getLastPostedAt().isBefore(before));
        verify(roomRiskScoringService).evaluateRoomRisk(eq(2L), eq(100L), argThat(req ->
                Boolean.TRUE.equals(req.getIsPublic())
                        && req.getImageUrls().size() == 3
                        && req.getImageHashes().equals(List.of("hash1", "hash2", "hash3"))
        ));
        verify(roomRepository).saveAndFlush(room);
        verify(roomAuditLogService).logAction(
                eq(room),
                eq(landlord),
                eq("POSTED"),
                eq("AVAILABLE"),
                eq("AVAILABLE"),
                eq("APPROVED"),
                eq("APPROVED"),
                eq(0),
                eq("An toàn"),
                anyString()
        );
    }

    @Test
    @DisplayName("Đăng phòng đã đăng từ ngày hôm qua vẫn thành công")
    void postRoom_PostedYesterday_Succeeds() {
        room.setLastPostedAt(LocalDateTime.now().minusDays(1));
        when(roomRepository.findByIdAndBuildingLandlordId(100L, 2L)).thenReturn(Optional.of(room));
        when(roomRiskScoringService.evaluateRoomRisk(eq(2L), eq(100L), any(RoomRequest.class)))
                .thenReturn(approvedResult());
        when(roomRepository.saveAndFlush(any(Room.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.findById(2L)).thenReturn(Optional.of(landlord));

        RoomResponse response = roomService.postRoom(100L);

        assertEquals(Boolean.TRUE, response.getIsPublic());
        assertNotNull(response.getLastPostedAt());
        assertEquals(LocalDateTime.now().toLocalDate(), response.getLastPostedAt().toLocalDate());
        verify(roomRepository).saveAndFlush(room);
    }

    @Test
    @DisplayName("Đăng phòng quá 1 lần trong ngày bị chặn với ROOM_POST_DAILY_LIMIT")
    void postRoom_AlreadyPostedToday_ThrowsDailyLimit() {
        room.setLastPostedAt(LocalDateTime.now().minusHours(1));
        when(roomRepository.findByIdAndBuildingLandlordId(100L, 2L)).thenReturn(Optional.of(room));

        BaseException ex = assertThrows(BaseException.class, () -> roomService.postRoom(100L));

        assertEquals(ErrorCode.ROOM_POST_DAILY_LIMIT, ex.getErrorCode());
        verify(roomRiskScoringService, never()).evaluateRoomRisk(any(), any(), any());
        verify(roomRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("Đăng phòng có ảnh trùng với chủ trọ khác bị chặn với ROOM_STOLEN_IMAGES_DETECTED")
    void postRoom_DuplicateImages_ThrowsAndDoesNotPublish() {
        when(roomRepository.findByIdAndBuildingLandlordId(100L, 2L)).thenReturn(Optional.of(room));
        when(roomRiskScoringService.evaluateRoomRisk(eq(2L), eq(100L), any(RoomRequest.class)))
                .thenThrow(new BaseException(ErrorCode.ROOM_STOLEN_IMAGES_DETECTED));

        BaseException ex = assertThrows(BaseException.class, () -> roomService.postRoom(100L));

        assertEquals(ErrorCode.ROOM_STOLEN_IMAGES_DETECTED, ex.getErrorCode());
        assertFalse(Boolean.TRUE.equals(room.getIsPublic()));
        verify(roomRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("Đăng phòng điểm rủi ro > 60 bị từ chối với ROOM_CONTENT_RISK_REJECTED")
    void postRoom_HighRiskScore_ThrowsRejected() {
        when(roomRepository.findByIdAndBuildingLandlordId(100L, 2L)).thenReturn(Optional.of(room));
        when(roomRiskScoringService.evaluateRoomRisk(eq(2L), eq(100L), any(RoomRequest.class)))
                .thenReturn(RoomRiskEvaluationResult.builder()
                        .totalRiskScore(75)
                        .moderationAction("REJECTED")
                        .roomStatus(RoomStatus.STOPPED)
                        .isPublic(false)
                        .moderationReason("Điểm rủi ro cao")
                        .build());

        BaseException ex = assertThrows(BaseException.class, () -> roomService.postRoom(100L));

        assertEquals(ErrorCode.ROOM_CONTENT_RISK_REJECTED, ex.getErrorCode());
        verify(roomRepository, never()).saveAndFlush(any());
    }
}
