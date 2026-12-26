package com.doan.core.business.service;

import com.doan.core.business.dto.complaint.ComplaintHandleRequest;
import com.doan.core.business.dto.notification.NotificationResponse;
import com.doan.core.business.entity.Complaint;
import com.doan.core.business.entity.Contract;
import com.doan.core.business.entity.Notification;
import com.doan.core.business.enums.Role;
import com.doan.core.business.entity.Tenant;
import com.doan.core.business.entity.User;
import com.doan.core.business.enums.ComplaintStatus;
import com.doan.core.business.enums.NotificationType;
import com.doan.core.business.repository.ComplaintRepository;
import com.doan.core.business.repository.ContractTenantRepository;
import com.doan.core.business.repository.NotificationRepository;
import com.doan.core.business.service.impl.ComplaintServiceImpl;
import com.doan.core.business.service.impl.NotificationServiceImpl;
import com.doan.core.common.data.PageResponse;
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
import org.springframework.data.domain.Pageable;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ComplaintNotificationTest {

    @Mock
    private ComplaintRepository complaintRepository;
    @Mock
    private ContractTenantRepository contractTenantRepository;
    @Mock
    private NotificationRepository notificationRepository;

    @InjectMocks
    private ComplaintServiceImpl complaintService;

    @InjectMocks
    private NotificationServiceImpl notificationService;

    private User landlord;
    private User tenantUser;
    private Complaint complaint;

    @BeforeEach
    void setUp() {
        landlord = User.builder().username("landlord").fullName("Chủ Trọ").role(Role.ROLE_LANDLORD).build();
        landlord.setId(2L);

        tenantUser = User.builder().username("tenant").fullName("Khách Thuê").role(Role.ROLE_TENANT).build();
        tenantUser.setId(3L);

        Contract contract = Contract.builder().landlord(landlord).build();
        contract.setId(10L);

        Tenant tenant = Tenant.builder().landlord(landlord).user(tenantUser).fullName("Khách Thuê").build();
        tenant.setId(20L);

        complaint = Complaint.builder()
                .contract(contract)
                .tenant(tenant)
                .title("Hỏng điều hòa")
                .content("Không mát")
                .status(ComplaintStatus.PENDING)
                .build();
        complaint.setId(50L);

        UserPrincipal principal = UserPrincipal.create(landlord);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Xử lý khiếu nại với trạng thái REJECTED gửi thông báo tiếng Việt 'Từ chối'")
    void handleComplaint_Rejected_SendsVietnameseNotification() {
        when(complaintRepository.findByIdAndContractLandlordId(50L, 2L)).thenReturn(Optional.of(complaint));
        when(complaintRepository.save(any(Complaint.class))).thenAnswer(inv -> inv.getArgument(0));

        ComplaintHandleRequest req = new ComplaintHandleRequest();
        req.setStatus(ComplaintStatus.REJECTED);
        req.setResolutionNote("Không thuộc phạm vi bảo hành thiết bị phòng");

        complaintService.handleComplaint(50L, req);

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());

        Notification sent = captor.getValue();
        assertTrue(sent.getContent().contains("Trạng thái mới: Từ chối"));
        assertFalse(sent.getContent().contains("REJECTED"));
        assertTrue(sent.getContent().contains("Không thuộc phạm vi bảo hành thiết bị phòng"));
    }

    @Test
    @DisplayName("API lấy tất cả thông báo phân trang trả về đúng dữ liệu")
    void getMyNotifications_ReturnsPaginatedResults() {
        Notification n = Notification.builder()
                .user(landlord)
                .title("Thông báo test")
                .content("Nội dung")
                .notificationType(NotificationType.SYSTEM)
                .isRead(false)
                .build();
        n.setId(99L);

        when(notificationRepository.findUserNotifications(eq(2L), eq(true), eq(NotificationType.SYSTEM), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(n)));

        PageResponse<NotificationResponse> res = notificationService.getMyNotifications(true, NotificationType.SYSTEM, 0, 15);
        assertEquals(1, res.getItems().size());
        assertEquals("Thông báo test", res.getItems().get(0).getTitle());
    }

    @Test
    @DisplayName("Khách thuê xóa báo hỏng ở trạng thái PENDING thành công")
    void deleteComplaint_PendingOwnedByTenant_DeletesSuccessfully() {
        UserPrincipal tenantPrincipal = UserPrincipal.create(tenantUser);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(tenantPrincipal, null, tenantPrincipal.getAuthorities()));

        when(complaintRepository.findById(50L)).thenReturn(Optional.of(complaint));

        complaintService.deleteComplaint(50L);

        verify(complaintRepository).delete(complaint);
    }

    @Test
    @DisplayName("Không cho xóa báo hỏng đã chuyển trạng thái PROCESSING")
    void deleteComplaint_NonPendingStatus_ThrowsBadRequest() {
        UserPrincipal tenantPrincipal = UserPrincipal.create(tenantUser);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(tenantPrincipal, null, tenantPrincipal.getAuthorities()));
        complaint.setStatus(ComplaintStatus.PROCESSING);

        when(complaintRepository.findById(50L)).thenReturn(Optional.of(complaint));

        com.doan.core.common.exception.BaseException ex = assertThrows(
                com.doan.core.common.exception.BaseException.class,
                () -> complaintService.deleteComplaint(50L));
        assertEquals(com.doan.core.common.exception.ErrorCode.BAD_REQUEST, ex.getErrorCode());
        verify(complaintRepository, never()).delete(any());
    }

    @Test
    @DisplayName("Người dùng khác không được xóa báo hỏng của khách thuê")
    void deleteComplaint_NotOwner_ThrowsForbidden() {
        when(complaintRepository.findById(50L)).thenReturn(Optional.of(complaint));

        com.doan.core.common.exception.BaseException ex = assertThrows(
                com.doan.core.common.exception.BaseException.class,
                () -> complaintService.deleteComplaint(50L));
        assertEquals(com.doan.core.common.exception.ErrorCode.FORBIDDEN, ex.getErrorCode());
        verify(complaintRepository, never()).delete(any());
    }
}
