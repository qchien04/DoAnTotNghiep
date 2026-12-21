package com.doan.core.business.service;

import com.doan.core.business.dto.room.RoomRequest;
import com.doan.core.business.dto.room.RoomRiskEvaluationResult;
import com.doan.core.business.entity.Building;
import com.doan.core.business.entity.Notification;
import com.doan.core.business.entity.Role;
import com.doan.core.business.entity.Room;
import com.doan.core.business.entity.RoomImage;
import com.doan.core.business.entity.User;
import com.doan.core.business.enums.NotificationType;
import com.doan.core.business.enums.RoomStatus;
import com.doan.core.business.enums.UserStatus;
import com.doan.core.business.repository.BuildingRepository;
import com.doan.core.business.repository.ContractRepository;
import com.doan.core.business.repository.NotificationRepository;
import com.doan.core.business.repository.RoomAuditLogRepository;
import com.doan.core.business.repository.RoomImageRepository;
import com.doan.core.business.repository.RoomRepository;
import com.doan.core.business.repository.UserRepository;
import com.doan.core.business.repository.UtilityServiceRepository;
import com.doan.core.business.service.impl.RoomServiceImpl;
import com.doan.core.common.security.UserPrincipal;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RoomServiceModerationNotificationTest {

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
    @Mock
    private NotificationRepository notificationRepository;
    @Spy
    private ObjectMapper objectMapper = new ObjectMapper();

    @InjectMocks
    private RoomServiceImpl roomService;

    private User admin;
    private User landlord;
    private Building building;
    private Room room;

    @BeforeEach
    void setUp() {
        admin = User.builder()
                .username("admin1")
                .fullName("Quản Trị Viên")
                .role(Role.ROLE_ADMIN)
                .status(UserStatus.ACTIVE)
                .enabled(true)
                .build();
        admin.setId(1L);

        landlord = User.builder()
                .username("landlord1")
                .fullName("Chủ Trọ A")
                .role(Role.ROLE_LANDLORD)
                .status(UserStatus.ACTIVE)
                .enabled(true)
                .build();
        landlord.setId(2L);

        building = Building.builder()
                .name("Tòa Ánh Dương")
                .landlord(landlord)
                .build();
        building.setId(10L);

        room = Room.builder()
                .name("Phòng 301")
                .building(building)
                .landlord(landlord)
                .area(BigDecimal.valueOf(25))
                .listedPrice(3500000L)
                .standardDeposit(3500000L)
                .status(RoomStatus.AVAILABLE)
                .moderationStatus("PENDING_REVIEW")
                .isPublic(false)
                .riskScore(40)
                .build();
        room.setId(100L);
        room.setImages(List.of(RoomImage.builder().room(room).imageUrl("img1.jpg").imageHash("h1").build()));

        setAuthenticatedUser(admin);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void setAuthenticatedUser(User user) {
        UserPrincipal principal = UserPrincipal.create(user);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
    }

    @Test
    @DisplayName("Admin duyệt phòng gửi thông báo APPROVED tới chủ trọ")
    void approveRoom_SendsApprovalNotificationToLandlord() {
        when(roomRepository.findById(100L)).thenReturn(Optional.of(room));
        when(userRepository.findById(1L)).thenReturn(Optional.of(admin));
        when(roomRepository.save(any(Room.class))).thenAnswer(inv -> inv.getArgument(0));

        roomService.approveRoom(100L);

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());

        Notification sent = captor.getValue();
        assertEquals(landlord, sent.getUser());
        assertEquals(NotificationType.SYSTEM, sent.getNotificationType());
        assertEquals("ROOM", sent.getRelatedEntityType());
        assertEquals(100L, sent.getRelatedEntityId());
        assertEquals(Boolean.FALSE, sent.getIsRead());
        assertTrue(sent.getTitle().contains("đã được duyệt"));
        assertTrue(sent.getContent().contains("Phòng 301"));
    }

    @Test
    @DisplayName("Admin từ chối phòng gửi thông báo REJECTED kèm lý do tới chủ trọ (kể cả phòng độc lập)")
    void rejectRoom_IndependentRoom_SendsRejectionNotificationWithReason() {
        room.setBuilding(null);
        when(roomRepository.findById(100L)).thenReturn(Optional.of(room));
        when(userRepository.findById(1L)).thenReturn(Optional.of(admin));
        when(roomRepository.save(any(Room.class))).thenAnswer(inv -> inv.getArgument(0));

        roomService.rejectRoom(100L, "Ảnh phòng không khớp mô tả");

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());

        Notification sent = captor.getValue();
        assertEquals(landlord, sent.getUser());
        assertEquals(NotificationType.SYSTEM, sent.getNotificationType());
        assertEquals("ROOM", sent.getRelatedEntityType());
        assertEquals(100L, sent.getRelatedEntityId());
        assertTrue(sent.getTitle().contains("từ chối"));
        assertTrue(sent.getContent().contains("Ảnh phòng không khớp mô tả"));
    }

    @Test
    @DisplayName("Đăng phòng chuyển sang PENDING_REVIEW gửi thông báo cho cả chủ trọ và admin")
    @SuppressWarnings("unchecked")
    void postRoom_TransitionsToPendingReview_NotifiesLandlordAndAdmins() {
        setAuthenticatedUser(landlord);
        room.setModerationStatus("APPROVED");

        when(roomRepository.findByIdAndBuildingLandlordId(100L, 2L)).thenReturn(Optional.of(room));
        when(roomRiskScoringService.evaluateRoomRisk(eq(2L), eq(100L), any(RoomRequest.class)))
                .thenReturn(RoomRiskEvaluationResult.builder()
                        .totalRiskScore(45)
                        .moderationAction("PENDING_REVIEW")
                        .roomStatus(RoomStatus.AVAILABLE)
                        .isPublic(false)
                        .moderationReason("Giá thuê chênh lệch bất thường")
                        .build());
        when(roomRepository.saveAndFlush(any(Room.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.findById(2L)).thenReturn(Optional.of(landlord));
        when(userRepository.findByRoleAndStatusAndEnabledTrue(Role.ROLE_ADMIN, UserStatus.ACTIVE))
                .thenReturn(List.of(admin));

        roomService.postRoom(100L);

        ArgumentCaptor<List<Notification>> captor = ArgumentCaptor.forClass(List.class);
        verify(notificationRepository).saveAll(captor.capture());

        List<Notification> sentList = captor.getValue();
        assertEquals(2, sentList.size());
        assertTrue(sentList.stream().anyMatch(n ->
                n.getUser().equals(landlord)
                        && "ROOM".equals(n.getRelatedEntityType())
                        && n.getTitle().contains("chờ kiểm duyệt")));
        assertTrue(sentList.stream().anyMatch(n ->
                n.getUser().equals(admin)
                        && "ROOM".equals(n.getRelatedEntityType())
                        && n.getTitle().contains("cần kiểm duyệt")));
    }

    @Test
    @DisplayName("Đăng phòng đã ở PENDING_REVIEW không gửi trùng thông báo chờ duyệt")
    void postRoom_AlreadyPendingReview_DoesNotDuplicateNotifications() {
        setAuthenticatedUser(landlord);
        room.setModerationStatus("PENDING_REVIEW");

        when(roomRepository.findByIdAndBuildingLandlordId(100L, 2L)).thenReturn(Optional.of(room));
        when(roomRiskScoringService.evaluateRoomRisk(eq(2L), eq(100L), any(RoomRequest.class)))
                .thenReturn(RoomRiskEvaluationResult.builder()
                        .totalRiskScore(40)
                        .moderationAction("PENDING_REVIEW")
                        .roomStatus(RoomStatus.AVAILABLE)
                        .isPublic(false)
                        .moderationReason("Chờ duyệt")
                        .build());
        when(roomRepository.saveAndFlush(any(Room.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.findById(2L)).thenReturn(Optional.of(landlord));

        roomService.postRoom(100L);

        verify(notificationRepository, never()).saveAll(any());
        verify(notificationRepository, never()).save(any());
    }
}
