package com.doan.core.business.service;

import com.doan.core.business.dto.tenant.TenantRequest;
import com.doan.core.business.dto.tenant.TenantResponse;
import com.doan.core.business.dto.user.LinkableUserResponse;
import com.doan.core.business.entity.Contract;
import com.doan.core.business.entity.ContractTenant;
import com.doan.core.business.entity.Notification;
import com.doan.core.business.entity.Tenant;
import com.doan.core.business.entity.TenantLinkInvitation;
import com.doan.core.business.entity.User;
import com.doan.core.business.enums.ContractStatus;
import com.doan.core.business.enums.InvitationStatus;
import com.doan.core.business.enums.NotificationType;
import com.doan.core.business.enums.Role;
import com.doan.core.business.enums.TenantLinkStatus;
import com.doan.core.business.enums.UserStatus;
import com.doan.core.business.repository.ContractRepository;
import com.doan.core.business.repository.ContractTenantRepository;
import com.doan.core.business.repository.NotificationRepository;
import com.doan.core.business.repository.TenantLinkInvitationRepository;
import com.doan.core.business.repository.TenantRepository;
import com.doan.core.business.repository.UserRepository;
import com.doan.core.business.service.impl.TenantServiceImpl;
import com.doan.core.common.data.PageResponse;
import com.doan.core.common.exception.BaseException;
import com.doan.core.common.exception.ErrorCode;
import com.doan.core.common.security.UserPrincipal;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TenantServiceTest {

        @Mock
        private TenantRepository tenantRepository;
        @Mock
        private UserRepository userRepository;
        @Mock
        private TenantLinkInvitationRepository invitationRepository;
        @Mock
        private NotificationRepository notificationRepository;
        @Mock
        private ContractTenantRepository contractTenantRepository;
        @Mock
        private ContractRepository contractRepository;

        @InjectMocks
        private TenantServiceImpl tenantService;

        private User landlord;
        private User tenantAccount;

        @BeforeEach
        void setUp() {
                landlord = User.builder()
                                .username("landlord1")
                                .fullName("Chủ Trọ A")
                                .email("landlord1@test.vn")
                                .phone("0912345678")
                                .role(Role.ROLE_LANDLORD)
                                .status(UserStatus.ACTIVE)
                                .enabled(true)
                                .build();
                landlord.setId(2L);

                tenantAccount = User.builder()
                                .username("tenant1")
                                .fullName("Người Thuê B")
                                .email("tenant1@test.vn")
                                .phone("0987654321")
                                .role(Role.ROLE_TENANT)
                                .status(UserStatus.ACTIVE)
                                .enabled(true)
                                .build();
                tenantAccount.setId(3L);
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
        @DisplayName("Thêm khách thuê kèm linkUserId: tạo hồ sơ PENDING, lời mời liên kết và thông báo")
        void addTenant_WithLinkUserId_CreatesInvitationAndNotification() {
                mockAuthUser(landlord);
                when(userRepository.findById(2L)).thenReturn(Optional.of(landlord));
                when(userRepository.findById(3L)).thenReturn(Optional.of(tenantAccount));
                when(tenantRepository.existsActiveByLandlordIdAndIdCardNumber(2L, "001200009999")).thenReturn(false);
                when(tenantRepository.save(any(Tenant.class))).thenAnswer(inv -> {
                        Tenant t = inv.getArgument(0);
                        if (t.getId() == null) {
                                t.setId(10L);
                        }
                        return t;
                });
                when(invitationRepository.save(any(TenantLinkInvitation.class))).thenAnswer(inv -> {
                        TenantLinkInvitation i = inv.getArgument(0);
                        if (i.getId() == null) {
                                i.setId(20L);
                        }
                        return i;
                });

                TenantRequest req = new TenantRequest();
                req.setFullName("Người Thuê B");
                req.setPhone("0905111222");
                req.setIdCardNumber("001200009999");
                req.setLinkUserId(3L);

                TenantResponse res = tenantService.addTenant(req);

                assertEquals(TenantLinkStatus.PENDING, res.getLinkStatus());
                ArgumentCaptor<TenantLinkInvitation> invCaptor = ArgumentCaptor.forClass(TenantLinkInvitation.class);
                verify(invitationRepository).save(invCaptor.capture());
                assertEquals(InvitationStatus.PENDING, invCaptor.getValue().getStatus());
                assertEquals(3L, invCaptor.getValue().getUser().getId());

                ArgumentCaptor<Notification> notifCaptor = ArgumentCaptor.forClass(Notification.class);
                verify(notificationRepository).save(notifCaptor.capture());
                assertEquals(NotificationType.ROOM_LINK, notifCaptor.getValue().getNotificationType());
                assertEquals(20L, notifCaptor.getValue().getRelatedEntityId());
        }

        @Test
        @DisplayName("Thêm khách thuê kèm linkUserId tự trỏ chính chủ trọ hoặc user bị khóa bị chặn")
        void addTenant_WithInvalidLinkUser_ThrowsBadRequest() {
                mockAuthUser(landlord);
                when(userRepository.findById(2L)).thenReturn(Optional.of(landlord));
                when(tenantRepository.existsActiveByLandlordIdAndIdCardNumber(2L, "001200009999")).thenReturn(false);
                when(tenantRepository.save(any(Tenant.class))).thenAnswer(inv -> {
                        Tenant t = inv.getArgument(0);
                        t.setId(10L);
                        return t;
                });

                TenantRequest req = new TenantRequest();
                req.setFullName("Tự link");
                req.setPhone("0905111222");
                req.setIdCardNumber("001200009999");
                req.setLinkUserId(2L);

                BaseException ex = assertThrows(BaseException.class, () -> tenantService.addTenant(req));
                assertEquals(ErrorCode.BAD_REQUEST, ex.getErrorCode());
                verify(invitationRepository, never()).save(any());
                verify(notificationRepository, never()).save(any());
        }

        @Test
        @DisplayName("Tìm tài khoản liên kết trả LinkableUserResponse chỉ gồm thông tin cơ bản, không chứa SĐT")
        void searchLinkableUsers_ReturnsUsersWithoutPhoneField() {
                mockAuthUser(landlord);
                when(userRepository.searchLinkableUsers(eq("tenant1"), eq(2L), any()))
                                .thenReturn(new PageImpl<>(List.of(tenantAccount)));

                PageResponse<LinkableUserResponse> res = tenantService.searchLinkableUsers("tenant1", 0, 8);

                assertEquals(1, res.getItems().size());
                LinkableUserResponse user = res.getItems().get(0);
                assertEquals("tenant1@test.vn", user.getEmail());
                assertEquals("tenant1", user.getUsername());
                assertThrows(NoSuchFieldException.class, () -> LinkableUserResponse.class.getDeclaredField("phone"));
        }

        @Test
        @DisplayName("Xóa khách thuê đã link nhưng chưa tham gia hợp đồng: dọn lời mời rồi xóa hồ sơ thành công")
        void deleteTenant_LinkedButNoContracts_DeletesInvitationsAndTenant() {
                mockAuthUser(landlord);
                Tenant tenant = Tenant.builder()
                                .landlord(landlord)
                                .user(tenantAccount)
                                .fullName("Người Thuê B")
                                .phone("0905111222")
                                .idCardNumber("001200009999")
                                .linkStatus(TenantLinkStatus.LINKED)
                                .build();
                tenant.setId(10L);

                TenantLinkInvitation inv = TenantLinkInvitation.builder()
                                .tenant(tenant)
                                .user(tenantAccount)
                                .invitedBy(landlord)
                                .status(InvitationStatus.ACCEPTED)
                                .build();

                when(tenantRepository.findByIdAndLandlordId(10L, 2L)).thenReturn(Optional.of(tenant));
                when(contractTenantRepository.findByTenantId(10L)).thenReturn(List.of());
                when(invitationRepository.findByTenantId(10L)).thenReturn(List.of(inv));

                tenantService.deleteTenant(10L);

                verify(invitationRepository).deleteAll(List.of(inv));
                verify(tenantRepository).delete(tenant);
        }

        @Test
        @DisplayName("Xóa khách thuê từng nằm trong hợp đồng (kể cả SUPERSEDED/TERMINATED) bị chặn")
        void deleteTenant_HasContractHistory_ThrowsBadRequest() {
                mockAuthUser(landlord);
                Tenant tenant = Tenant.builder().landlord(landlord).fullName("Khách Cũ").build();
                tenant.setId(10L);
                Contract superseded = Contract.builder().status(ContractStatus.SUPERSEDED).build();
                ContractTenant ct = ContractTenant.builder().contract(superseded).tenant(tenant).build();

                when(tenantRepository.findByIdAndLandlordId(10L, 2L)).thenReturn(Optional.of(tenant));
                when(contractTenantRepository.findByTenantId(10L)).thenReturn(List.of(ct));

                BaseException ex = assertThrows(BaseException.class, () -> tenantService.deleteTenant(10L));
                assertEquals(ErrorCode.BAD_REQUEST, ex.getErrorCode());
                verify(tenantRepository, never()).delete(any());
        }

        @Test
        @DisplayName("Không thể gỡ người đại diện hợp đồng ra khỏi hợp đồng")
        void removeTenantFromContract_Representative_ThrowsError() {
                mockAuthUser(landlord);
                Tenant rep = Tenant.builder().landlord(landlord).fullName("Đại diện").build();
                rep.setId(10L);
                Contract active = Contract.builder().status(ContractStatus.ACTIVE).build();
                active.setId(50L);
                ContractTenant ct = ContractTenant.builder()
                                .contract(active)
                                .tenant(rep)
                                .isRepresentative(true)
                                .isResident(true)
                                .build();

                when(tenantRepository.findByIdAndLandlordId(10L, 2L)).thenReturn(Optional.of(rep));
                when(contractTenantRepository.findByContractIdAndTenantId(50L, 10L)).thenReturn(Optional.of(ct));

                BaseException ex = assertThrows(BaseException.class,
                                () -> tenantService.removeTenantFromContract(10L, 50L));
                assertEquals(ErrorCode.TENANT_IS_REPRESENTATIVE, ex.getErrorCode());
                verify(contractTenantRepository, never()).delete(any());
        }

        @Test
        @DisplayName("Không thể gỡ thành viên khỏi hợp đồng cũ SUPERSEDED hoặc đã thanh lý")
        void removeTenantFromContract_NonActiveContract_ThrowsBadRequest() {
                mockAuthUser(landlord);
                Tenant member = Tenant.builder().landlord(landlord).fullName("Thành viên").build();
                member.setId(11L);
                Contract oldContract = Contract.builder().status(ContractStatus.SUPERSEDED).build();
                oldContract.setId(49L);
                ContractTenant ct = ContractTenant.builder()
                                .contract(oldContract)
                                .tenant(member)
                                .isRepresentative(false)
                                .isResident(true)
                                .build();

                when(tenantRepository.findByIdAndLandlordId(11L, 2L)).thenReturn(Optional.of(member));
                when(contractTenantRepository.findByContractIdAndTenantId(49L, 11L)).thenReturn(Optional.of(ct));

                BaseException ex = assertThrows(BaseException.class,
                                () -> tenantService.removeTenantFromContract(11L, 49L));
                assertEquals(ErrorCode.BAD_REQUEST, ex.getErrorCode());
                verify(contractTenantRepository, never()).delete(any());
        }

        @Test
        @DisplayName("Thành viên không phải đại diện trên hợp đồng ACTIVE gỡ khỏi hợp đồng thành công")
        void removeTenantFromContract_NonRepresentativeOnActiveContract_Succeeds() {
                mockAuthUser(landlord);
                Tenant resident = Tenant.builder().landlord(landlord).fullName("Người ở").build();
                resident.setId(12L);
                Contract active = Contract.builder().status(ContractStatus.ACTIVE).build();
                active.setId(50L);
                ContractTenant ct = ContractTenant.builder()
                                .contract(active)
                                .tenant(resident)
                                .isRepresentative(false)
                                .isResident(true)
                                .build();

                when(tenantRepository.findByIdAndLandlordId(12L, 2L)).thenReturn(Optional.of(resident));
                when(contractTenantRepository.findByContractIdAndTenantId(50L, 12L)).thenReturn(Optional.of(ct));

                tenantService.removeTenantFromContract(12L, 50L);

                verify(contractTenantRepository).delete(ct);
        }
}
