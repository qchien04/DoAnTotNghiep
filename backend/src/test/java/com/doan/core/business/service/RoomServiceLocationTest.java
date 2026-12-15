package com.doan.core.business.service;

import com.doan.core.business.dto.room.RoomRequest;
import com.doan.core.business.dto.room.RoomResponse;
import com.doan.core.business.dto.room.RoomRiskEvaluationResult;
import com.doan.core.business.entity.Building;
import com.doan.core.business.entity.Role;
import com.doan.core.business.entity.Room;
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
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RoomServiceLocationTest {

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
    private Building building;
    private Room room;

    @BeforeEach
    void setUp() {
        landlord = User.builder()
                .username("landlord1")
                .fullName("Chủ Trọ A")
                .role(Role.ROLE_LANDLORD)
                .status(UserStatus.ACTIVE)
                .build();
        landlord.setId(2L);

        building = Building.builder()
                .name("Tòa Ánh Dương")
                .landlord(landlord)
                .provinceId(1)
                .wardId(116) // Legacy invalid wardId from old seed
                .addressDetail("Số 15 ngõ 68 Triều Khúc")
                .build();
        building.setId(10L);

        room = Room.builder()
                .name("Phòng 101")
                .building(building)
                .landlord(landlord)
                .provinceId(1)
                .wardId(116) // Legacy invalid wardId from old seed
                .area(BigDecimal.valueOf(25))
                .listedPrice(3500000L)
                .standardDeposit(3500000L)
                .maxCapacity(2)
                .status(RoomStatus.AVAILABLE)
                .moderationStatus("APPROVED")
                .isPublic(true)
                .build();
        room.setId(100L);

        UserPrincipal principal = UserPrincipal.create(landlord);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private RoomRequest baseUpdateRequest() {
        RoomRequest req = new RoomRequest();
        req.setName("Phòng 101");
        req.setFloor(1);
        req.setArea(BigDecimal.valueOf(25));
        req.setListedPrice(3500000L);
        req.setStandardDeposit(3500000L);
        req.setMaxCapacity(2);
        req.setImageUrls(List.of("img1.jpg", "img2.jpg", "img3.jpg"));
        return req;
    }

    private void mockEvaluationOk() {
        when(roomRiskScoringService.evaluateRoomRisk(any(), any(), any())).thenReturn(
                RoomRiskEvaluationResult.builder()
                        .totalRiskScore(0)
                        .moderationAction("APPROVED")
                        .roomStatus(RoomStatus.AVAILABLE)
                        .isPublic(true)
                        .hasStolenImages(false)
                        .build()
        );
    }

    @Test
    @DisplayName("Cập nhật phòng có wardId cũ không hợp lệ trong DB khi wardId request rỗng -> tự làm sạch thay vì lỗi 400")
    void updateRoom_WithLegacyInvalidWardInDbAndNullRequestWard_SucceedsAndClearsWard() {
        mockEvaluationOk();
        RoomRequest req = baseUpdateRequest();
        req.setBuildingId(10L);
        req.setProvinceId(1);
        req.setWardId(null);

        when(roomRepository.findByIdAndBuildingLandlordId(100L, 2L)).thenReturn(Optional.of(room));
        when(buildingRepository.findByIdAndLandlordId(10L, 2L)).thenReturn(Optional.of(building));
        when(roomRepository.existsByBuildingIdAndNameAndIdNot(10L, "Phòng 101", 100L)).thenReturn(false);
        when(roomRepository.save(any(Room.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.findById(2L)).thenReturn(Optional.of(landlord));

        RoomResponse response = roomService.updateRoom(100L, req);

        assertNotNull(response);
        assertNull(room.getWardId());
    }

    @Test
    @DisplayName("Đổi tỉnh của phòng độc lập mà không chọn phường mới -> xóa wardId cũ, không lỗi lệch tỉnh")
    void updateRoom_ChangeProvinceWithoutWard_ClearsOldWard() {
        mockEvaluationOk();
        room.setBuilding(null);
        room.setWardId(166); // Phường Cầu Giấy (Hà Nội, provinceId=1)

        RoomRequest req = baseUpdateRequest();
        req.setBuildingId(null);
        req.setProvinceId(79); // TP. Hồ Chí Minh
        req.setWardId(null);

        when(roomRepository.findByIdAndBuildingLandlordId(100L, 2L)).thenReturn(Optional.of(room));
        when(roomRepository.existsByBuildingIsNullAndLandlordIdAndNameAndIdNot(2L, "Phòng 101", 100L)).thenReturn(false);
        when(roomRepository.save(any(Room.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.findById(2L)).thenReturn(Optional.of(landlord));

        RoomResponse response = roomService.updateRoom(100L, req);

        assertNotNull(response);
        assertEquals(79, response.getProvinceId());
        assertNull(room.getWardId());
    }

    @Test
    @DisplayName("Gửi wardId sai rõ ràng trong request -> vẫn từ chối với 400")
    void updateRoom_ExplicitInvalidWardInRequest_ThrowsBadRequest() {
        mockEvaluationOk();
        RoomRequest req = baseUpdateRequest();
        req.setBuildingId(null);
        req.setProvinceId(1);
        req.setWardId(999999);

        when(roomRepository.findByIdAndBuildingLandlordId(100L, 2L)).thenReturn(Optional.of(room));
        when(roomRepository.existsByBuildingIsNullAndLandlordIdAndNameAndIdNot(2L, "Phòng 101", 100L)).thenReturn(false);

        assertThrows(BaseException.class, () -> roomService.updateRoom(100L, req));
        verify(roomRepository, never()).save(any());
    }
}
