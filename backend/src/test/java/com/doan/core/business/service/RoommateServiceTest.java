package com.doan.core.business.service;

import com.doan.core.business.dto.roommate.RoommateApplicationRequest;
import com.doan.core.business.dto.roommate.RoommateApplicationResponse;
import com.doan.core.business.dto.roommate.RoommatePostRequest;
import com.doan.core.business.dto.roommate.RoommatePostResponse;
import com.doan.core.business.enums.Role;
import com.doan.core.business.entity.Room;
import com.doan.core.business.entity.RoommateApplication;
import com.doan.core.business.entity.RoommatePost;
import com.doan.core.business.entity.User;
import com.doan.core.business.entity.UtilityService;
import com.doan.core.business.enums.BillingMethod;
import com.doan.core.business.enums.Gender;
import com.doan.core.business.enums.GenderPreference;
import com.doan.core.business.enums.RoomStatus;
import com.doan.core.business.enums.RoommateApplicationStatus;
import com.doan.core.business.enums.RoommatePostStatus;
import com.doan.core.business.enums.RoommatePostType;
import com.doan.core.business.enums.TenantLinkStatus;
import com.doan.core.business.enums.UserStatus;
import com.doan.core.business.repository.ContractRepository;
import com.doan.core.business.repository.RoomRepository;
import com.doan.core.business.repository.RoommateApplicationRepository;
import com.doan.core.business.repository.RoommatePostImageRepository;
import com.doan.core.business.repository.RoommatePostRepository;
import com.doan.core.business.repository.UserRepository;
import com.doan.core.business.service.impl.RoommateServiceImpl;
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
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RoommateServiceTest {

    @Mock
    private RoommatePostRepository postRepository;
    @Mock
    private RoommatePostImageRepository postImageRepository;
    @Mock
    private RoommateApplicationRepository applicationRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private RoomRepository roomRepository;
    @Mock
    private ContractRepository contractRepository;
    @Mock
    private ConversationService conversationService;

    @Spy
    private ObjectMapper objectMapper = new ObjectMapper();

    @InjectMocks
    private RoommateServiceImpl roommateService;

    private User author;
    private User applicant;
    private RoommatePost post;

    @BeforeEach
    void setUp() {
        author = User.builder()
                .username("author")
                .fullName("Chủ bài")
                .email("author@test.vn")
                .role(Role.ROLE_TENANT)
                .status(UserStatus.ACTIVE)
                .build();
        author.setId(1L);

        applicant = User.builder()
                .username("applicant")
                .fullName("Ứng viên")
                .email("applicant@test.vn")
                .gender(Gender.MALE)
                .smokes(false)
                .hasPet(false)
                .role(Role.ROLE_TENANT)
                .status(UserStatus.ACTIVE)
                .build();
        applicant.setId(2L);

        post = RoommatePost.builder()
                .author(author)
                .title("Tìm bạn ở ghép Cầu Giấy")
                .postType(RoommatePostType.SEARCHING_ROOM)
                .sharePrice(BigDecimal.valueOf(2500000))
                .neededRoommates(1)
                .currentRoommates(1)
                .status(RoommatePostStatus.OPEN)
                .isAutoApprove(false)
                .build();
        post.setId(10L);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void mockAuthUser(User user) {
        UserPrincipal principal = UserPrincipal.create(user);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
    }

    @Test
    @DisplayName("Tự động duyệt đạt đủ số lượng vẫn giữ trạng thái OPEN cho tới khi chủ bài hoàn thành")
    void applyToGroup_AutoApproveFullCapacity_KeepsOpenStatus() {
        post.setIsAutoApprove(true);
        mockAuthUser(applicant);
        when(userRepository.findById(2L)).thenReturn(Optional.of(applicant));
        when(postRepository.findById(10L)).thenReturn(Optional.of(post));
        when(applicationRepository.existsByPostIdAndApplicantIdAndStatus(10L, 2L, RoommateApplicationStatus.PENDING))
                .thenReturn(false);
        when(applicationRepository.findByPostIdAndApplicantId(10L, 2L)).thenReturn(Optional.empty());
        when(postRepository.save(any(RoommatePost.class))).thenAnswer(inv -> inv.getArgument(0));
        when(applicationRepository.save(any(RoommateApplication.class))).thenAnswer(inv -> {
            RoommateApplication a = inv.getArgument(0);
            a.setId(100L);
            return a;
        });

        RoommateApplicationResponse response = roommateService.applyToGroup(RoommateApplicationRequest.builder()
                .postId(10L)
                .introMessage("Xin tham gia")
                .build());

        assertEquals(RoommateApplicationStatus.APPROVED, response.getStatus());
        assertEquals(2, post.getCurrentRoommates());
        assertEquals(RoommatePostStatus.OPEN, post.getStatus());
    }

    @Test
    @DisplayName("Chủ bài duyệt thủ công đạt đủ số lượng vẫn giữ trạng thái OPEN")
    void approveApplication_FullCapacity_KeepsOpenStatus() {
        RoommateApplication app = RoommateApplication.builder()
                .post(post)
                .applicant(applicant)
                .status(RoommateApplicationStatus.PENDING)
                .build();
        app.setId(200L);

        mockAuthUser(author);
        when(applicationRepository.findById(200L)).thenReturn(Optional.of(app));
        when(applicationRepository.save(any(RoommateApplication.class))).thenAnswer(inv -> inv.getArgument(0));
        when(postRepository.save(any(RoommatePost.class))).thenAnswer(inv -> inv.getArgument(0));

        roommateService.approveApplication(200L);

        assertEquals(RoommateApplicationStatus.APPROVED, app.getStatus());
        assertEquals(2, post.getCurrentRoommates());
        assertEquals(RoommatePostStatus.OPEN, post.getStatus());
    }

    @Test
    @DisplayName("Chủ bài chủ động hoàn thành chuyển trạng thái sang COMPLETED")
    void lockGroup_ByAuthor_SetsCompletedStatus() {
        mockAuthUser(author);
        when(postRepository.findById(10L)).thenReturn(Optional.of(post));
        when(postRepository.save(any(RoommatePost.class))).thenAnswer(inv -> inv.getArgument(0));

        roommateService.lockGroup(10L);

        assertEquals(RoommatePostStatus.COMPLETED, post.getStatus());
    }

    @Test
    @DisplayName("Kick thành viên khỏi bài COMPLETED hoặc CLOSED không tự mở lại bài đăng")
    void kickMember_FromCompletedOrClosedPost_DoesNotReopenPost() {
        post.setCurrentRoommates(2);
        post.setStatus(RoommatePostStatus.COMPLETED);
        RoommateApplication app = RoommateApplication.builder()
                .post(post)
                .applicant(applicant)
                .status(RoommateApplicationStatus.APPROVED)
                .build();
        app.setId(300L);

        mockAuthUser(author);
        when(applicationRepository.findById(300L)).thenReturn(Optional.of(app));
        when(applicationRepository.save(any(RoommateApplication.class))).thenAnswer(inv -> inv.getArgument(0));
        when(postRepository.save(any(RoommatePost.class))).thenAnswer(inv -> inv.getArgument(0));

        roommateService.kickMember(10L, 300L);

        assertEquals(RoommateApplicationStatus.REJECTED, app.getStatus());
        assertEquals(1, post.getCurrentRoommates());
        assertEquals(RoommatePostStatus.COMPLETED, post.getStatus());

        post.setCurrentRoommates(2);
        post.setStatus(RoommatePostStatus.CLOSED);
        app.setStatus(RoommateApplicationStatus.APPROVED);

        roommateService.kickMember(10L, 300L);

        assertEquals(RoommateApplicationStatus.REJECTED, app.getStatus());
        assertEquals(1, post.getCurrentRoommates());
        assertEquals(RoommatePostStatus.CLOSED, post.getStatus());
    }

    @Test
    @DisplayName("Tạo bài đăng với phòng trên sàn lưu snapshot JSON dịch vụ và đọc lại qua RoommatePostResponse.fromEntity")
    void createPost_PlatformRoom_SavesServiceJsonSnapshotOnce() {
        UtilityService electric = UtilityService.builder()
                .name("Điện sinh hoạt")
                .unitPrice(3500L)
                .unit("kWh")
                .billingMethod(BillingMethod.METER_INDEX)
                .build();
        Room room = Room.builder()
                .name("Phòng 302")
                .listedPrice(4500000L)
                .addressDetail("12 Xuân Thủy, Cầu Giấy")
                .services(List.of(electric))
                .build();
        room.setId(55L);

        mockAuthUser(author);
        when(userRepository.findById(1L)).thenReturn(Optional.of(author));
        when(roomRepository.findById(55L)).thenReturn(Optional.of(room));
        when(contractRepository.findActiveContractByUserIdAndRoomId(1L, TenantLinkStatus.LINKED, 55L))
                .thenReturn(Optional.empty());
        when(postRepository.save(any(RoommatePost.class))).thenAnswer(inv -> {
            RoommatePost p = inv.getArgument(0);
            p.setId(99L);
            return p;
        });

        RoommatePostResponse res = roommateService.createPost(RoommatePostRequest.builder()
                .title("Tìm 2 bạn ở ghép phòng 302 Xuân Thủy")
                .description("Phòng rộng, đủ đồ")
                .roomId(55L)
                .neededRoommates(2)
                .sharePrice(BigDecimal.valueOf(1500000))
                .build());

        verify(postRepository, times(1)).save(any(RoommatePost.class));
        assertNotNull(res.getServices());
        assertEquals(1, res.getServices().size());
        assertEquals("Điện sinh hoạt", res.getServices().get(0).getName());
        assertEquals(BigDecimal.valueOf(4500000L), res.getTotalRoomPrice());
        assertEquals(RoommatePostType.HAS_ROOM, res.getPostType());
    }

    @Test
    @DisplayName("Không cho mở lại bài đăng đã đóng sau khi hợp đồng thuê phòng bị thanh lý")
    void reopenPost_TerminatedContractPost_ThrowsBadRequest() {
        Room room = Room.builder().name("Phòng 101").status(RoomStatus.AVAILABLE).build();
        room.setId(55L);
        post.setRoom(room);
        post.setStatus(RoommatePostStatus.CLOSED);
        post.setCreatedAt(LocalDateTime.now().minusDays(5));

        mockAuthUser(author);
        when(postRepository.findById(10L)).thenReturn(Optional.of(post));
        when(contractRepository.findActiveContractByUserIdAndRoomId(1L, TenantLinkStatus.LINKED, 55L))
                .thenReturn(Optional.empty());
        when(contractRepository.existsTerminatedContractByUserIdAndRoomIdSince(
                eq(1L), eq(TenantLinkStatus.LINKED), eq(55L), any(LocalDateTime.class)))
                .thenReturn(true);

        assertThrows(BaseException.class, () -> roommateService.reopenPost(10L));
        verify(postRepository, never()).save(any(RoommatePost.class));
        assertEquals(RoommatePostStatus.CLOSED, post.getStatus());
    }

    @Test
    @DisplayName("Không cho mở lại bài đăng phòng trên sàn nếu phòng đã có người khác thuê")
    void reopenPost_PlatformRoomOccupiedByOther_ThrowsBadRequest() {
        Room room = Room.builder().name("Phòng 102").status(RoomStatus.OCCUPIED).build();
        room.setId(56L);
        post.setRoom(room);
        post.setStatus(RoommatePostStatus.CLOSED);
        post.setCreatedAt(LocalDateTime.now().minusDays(2));

        mockAuthUser(author);
        when(postRepository.findById(10L)).thenReturn(Optional.of(post));
        when(contractRepository.findActiveContractByUserIdAndRoomId(1L, TenantLinkStatus.LINKED, 56L))
                .thenReturn(Optional.empty());
        when(contractRepository.existsTerminatedContractByUserIdAndRoomIdSince(
                eq(1L), eq(TenantLinkStatus.LINKED), eq(56L), any(LocalDateTime.class)))
                .thenReturn(false);

        assertThrows(BaseException.class, () -> roommateService.reopenPost(10L));
        verify(postRepository, never()).save(any(RoommatePost.class));
    }

    @Test
    @DisplayName("Cho phép mở lại bài đăng phòng trên sàn khi phòng vẫn đang trống (AVAILABLE)")
    void reopenPost_PlatformRoomStillAvailable_ReopensSuccessfully() {
        Room room = Room.builder().name("Phòng 103").status(RoomStatus.AVAILABLE).build();
        room.setId(57L);
        post.setRoom(room);
        post.setStatus(RoommatePostStatus.CLOSED);
        post.setCreatedAt(LocalDateTime.now().minusDays(2));

        mockAuthUser(author);
        when(postRepository.findById(10L)).thenReturn(Optional.of(post));
        when(contractRepository.findActiveContractByUserIdAndRoomId(1L, TenantLinkStatus.LINKED, 57L))
                .thenReturn(Optional.empty());
        when(contractRepository.existsTerminatedContractByUserIdAndRoomIdSince(
                eq(1L), eq(TenantLinkStatus.LINKED), eq(57L), any(LocalDateTime.class)))
                .thenReturn(false);
        when(postRepository.save(any(RoommatePost.class))).thenAnswer(inv -> inv.getArgument(0));

        roommateService.reopenPost(10L);

        assertEquals(RoommatePostStatus.OPEN, post.getStatus());
        verify(postRepository, times(1)).save(post);
    }

    @Test
    @DisplayName("Chặn ứng tuyển khi giới tính ứng viên không khớp genderPreference của bài đăng")
    void applyToGroup_GenderMismatch_ThrowsBadRequest() {
        post.setGenderPreference(GenderPreference.FEMALE_ONLY);
        applicant.setGender(Gender.MALE);
        mockAuthUser(applicant);
        when(userRepository.findById(2L)).thenReturn(Optional.of(applicant));
        when(postRepository.findById(10L)).thenReturn(Optional.of(post));
        when(applicationRepository.existsByPostIdAndApplicantIdAndStatus(10L, 2L, RoommateApplicationStatus.PENDING))
                .thenReturn(false);

        assertThrows(BaseException.class, () -> roommateService.applyToGroup(RoommateApplicationRequest.builder()
                .postId(10L)
                .introMessage("Xin vào")
                .build()));
        verify(applicationRepository, never()).save(any(RoommateApplication.class));
    }

    @Test
    @DisplayName("Chặn ứng tuyển khi bài đăng không hút thuốc nhưng hồ sơ ứng viên có hút thuốc")
    void applyToGroup_NoSmokingViolatedByProfile_ThrowsBadRequest() {
        post.setIsNoSmoking(true);
        applicant.setSmokes(true);
        mockAuthUser(applicant);
        when(userRepository.findById(2L)).thenReturn(Optional.of(applicant));
        when(postRepository.findById(10L)).thenReturn(Optional.of(post));
        when(applicationRepository.existsByPostIdAndApplicantIdAndStatus(10L, 2L, RoommateApplicationStatus.PENDING))
                .thenReturn(false);

        assertThrows(BaseException.class, () -> roommateService.applyToGroup(RoommateApplicationRequest.builder()
                .postId(10L)
                .introMessage("Xin vào")
                .build()));
        verify(applicationRepository, never()).save(any(RoommateApplication.class));
    }

    @Test
    @DisplayName("Chặn ứng tuyển khi bài đăng không cho nuôi thú cưng nhưng ứng viên có thú cưng")
    void applyToGroup_PetPolicyViolated_ThrowsBadRequest() {
        post.setIsPetFriendly(false);
        mockAuthUser(applicant);
        when(userRepository.findById(2L)).thenReturn(Optional.of(applicant));
        when(postRepository.findById(10L)).thenReturn(Optional.of(post));
        when(applicationRepository.existsByPostIdAndApplicantIdAndStatus(10L, 2L, RoommateApplicationStatus.PENDING))
                .thenReturn(false);

        assertThrows(BaseException.class, () -> roommateService.applyToGroup(RoommateApplicationRequest.builder()
                .postId(10L)
                .introMessage("Xin vào")
                .isPet(true)
                .build()));
        verify(applicationRepository, never()).save(any(RoommateApplication.class));
    }

    @Test
    @DisplayName("Gia hạn bài đăng còn hạn không được vượt quá tối đa 30 ngày kể từ hiện tại")
    void renewPost_RemainingTime_CapsAt30DaysFromNow() {
        LocalDateTime beforeCall = LocalDateTime.now();
        post.setExpiresAt(beforeCall.plusDays(20));

        mockAuthUser(author);
        when(postRepository.findById(10L)).thenReturn(Optional.of(post));
        when(postRepository.save(any(RoommatePost.class))).thenAnswer(inv -> inv.getArgument(0));

        roommateService.renewPost(10L);

        LocalDateTime afterCall = LocalDateTime.now();
        assertNotNull(post.getExpiresAt());
        assertEquals(true, !post.getExpiresAt().isAfter(afterCall.plusDays(30).plusSeconds(1)));
        assertEquals(true, !post.getExpiresAt().isBefore(beforeCall.plusDays(29)));
    }
}
