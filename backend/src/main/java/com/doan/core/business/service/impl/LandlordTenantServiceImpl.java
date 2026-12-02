package com.doan.core.business.service.impl;

import com.doan.core.business.dto.landlord.tenant.LandlordTenantFilterRequest;
import com.doan.core.business.dto.landlord.tenant.LinkableUserResponse;
import com.doan.core.business.dto.landlord.tenant.TenantLinkInviteRequest;
import com.doan.core.business.dto.landlord.tenant.TenantRequest;
import com.doan.core.business.dto.landlord.tenant.TenantResponse;
import com.doan.core.business.entity.*;
import com.doan.core.business.enums.*;
import com.doan.core.business.repository.*;
import com.doan.core.business.service.LandlordTenantService;
import com.doan.core.common.data.PageResponse;
import com.doan.core.common.exception.BaseException;
import com.doan.core.common.exception.ErrorCode;
import com.doan.core.common.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class LandlordTenantServiceImpl implements LandlordTenantService {

    private final TenantRepository tenantRepository;
    private final RoomRepository roomRepository;
    private final UserRepository userRepository;
    private final TenantLinkInvitationRepository invitationRepository;
    private final NotificationRepository notificationRepository;
    private final ContractTenantRepository contractTenantRepository;
    private final ContractRepository contractRepository;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<TenantResponse> searchTenants(LandlordTenantFilterRequest filter) {
        Long landlordId = SecurityUtils.getCurrentUserId();
        if (filter == null) {
            filter = new LandlordTenantFilterRequest();
        }
        String kw = filter.getResolvedKeyword();
        Pageable pageable = filter.toPageable();

        log.info("Tìm kiếm khách thuê của chủ trọ id: {}, tòa: {}, phòng: {}, keyword: {}, pageable: {}",
                landlordId, filter.getBuildingId(), filter.getRoomId(), kw, pageable);

        Page<Tenant> tenantsPage = tenantRepository.filterTenants(landlordId, filter.getBuildingId(),
                filter.getRoomId(), kw, pageable);
        Page<TenantResponse> dtoPage = tenantsPage.map(TenantResponse::fromEntity);
        return PageResponse.from(dtoPage);
    }

    @Override
    @Transactional(readOnly = true)
    public TenantResponse getTenantById(Long tenantId) {
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new BaseException(ErrorCode.TENANT_NOT_FOUND));

        return TenantResponse.fromEntity(tenant);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TenantResponse.TenantContractSummaryResponse> getTenantContracts(Long tenantId) {
        Long landlordId = SecurityUtils.getCurrentUserId();
        Tenant tenant = tenantRepository.findByIdAndLandlordId(tenantId, landlordId)
                .orElseThrow(() -> new BaseException(ErrorCode.TENANT_NOT_FOUND));

        TenantResponse res = TenantResponse.fromEntity(tenant);
        return res != null && res.getContracts() != null ? res.getContracts() : java.util.Collections.emptyList();
    }

    @Override
    @Transactional
    public TenantResponse addTenant(TenantRequest request) {
        Long landlordId = SecurityUtils.getCurrentUserId();
        log.info("Thêm khách thuê: {} cho chủ trọ: {}", request.getFullName(), landlordId);

        User landlord = userRepository.findById(landlordId)
                .orElseThrow(() -> new BaseException(ErrorCode.USER_NOT_FOUND));

        if (tenantRepository.existsActiveByLandlordIdAndIdCardNumber(landlordId, request.getIdCardNumber().trim())) {
            throw new BaseException(ErrorCode.TENANT_ID_CARD_EXISTS);
        }

        Tenant tenant = Tenant.builder()
                .landlord(landlord)
                .fullName(request.getFullName().trim())
                .phone(request.getPhone().trim())
                .idCardNumber(request.getIdCardNumber().trim())
                .gender(request.getGender())
                .dateOfBirth(request.getDateOfBirth())
                .hometown(request.getHometown())
                .idCardPhotoFront(request.getIdCardPhotoFront())
                .idCardPhotoBack(request.getIdCardPhotoBack())
                .linkStatus(TenantLinkStatus.NOT_LINKED)
                .build();

        Tenant saved = tenantRepository.save(tenant);
        if (request.getContractId() != null) {
            addTenantToContract(saved.getId(), request.getContractId());
            saved = tenantRepository.findById(saved.getId()).orElse(saved);
        }
        return TenantResponse.fromEntity(saved);
    }

    @Override
    @Transactional
    public TenantResponse updateTenant(Long tenantId, TenantRequest request) {
        Long landlordId = SecurityUtils.getCurrentUserId();
        log.info("Cập nhật thông tin khách thuê id: {} của chủ trọ: {}", tenantId, landlordId);

        Tenant tenant = tenantRepository.findByIdAndLandlordId(tenantId, landlordId)
                .orElseThrow(() -> new BaseException(ErrorCode.TENANT_NOT_FOUND));

        if (request.getIdCardNumber() != null
                && !request.getIdCardNumber().trim().equalsIgnoreCase(tenant.getIdCardNumber())) {
            if (tenantRepository.existsActiveByLandlordIdAndIdCardNumberAndIdNot(landlordId,
                    request.getIdCardNumber().trim(), tenantId)) {
                throw new BaseException(ErrorCode.TENANT_ID_CARD_EXISTS);
            }
        }

        tenant.setFullName(request.getFullName().trim());
        tenant.setPhone(request.getPhone().trim());
        tenant.setIdCardNumber(request.getIdCardNumber().trim());
        if (request.getGender() != null) {
            tenant.setGender(request.getGender());
        }
        tenant.setDateOfBirth(request.getDateOfBirth());
        tenant.setHometown(request.getHometown());
        tenant.setIdCardPhotoFront(request.getIdCardPhotoFront());
        tenant.setIdCardPhotoBack(request.getIdCardPhotoBack());

        List<ContractTenant> activeCts = contractTenantRepository.findActiveByTenantId(tenantId);
        if (request.getIsRepresentative() != null || request.getRoleInRoom() != null) {
            boolean isRep = request.getIsRepresentative() != null
                    ? request.getIsRepresentative()
                    : (request.getRoleInRoom() == TenantRoleInRoom.REPRESENTATIVE);
            for (ContractTenant ct : activeCts) {
                ct.setIsRepresentative(isRep);
                contractTenantRepository.save(ct);
            }
        }

        Tenant updated = tenantRepository.save(tenant);
        return TenantResponse.fromEntity(updated);
    }

    @Override
    @Transactional
    public void deleteTenant(Long tenantId) {
        Long landlordId = SecurityUtils.getCurrentUserId();
        log.info("Xóa hồ sơ khách thuê id: {} của chủ trọ: {}", tenantId, landlordId);

        Tenant tenant = tenantRepository.findByIdAndLandlordId(tenantId, landlordId)
                .orElseThrow(() -> new BaseException(ErrorCode.TENANT_NOT_FOUND));

        List<ContractTenant> activeCts = contractTenantRepository.findActiveByTenantId(tenantId);
        if (!activeCts.isEmpty()) {
            throw new BaseException(ErrorCode.BAD_REQUEST,
                    "Không thể xóa khách thuê vì đang tham gia vào " + activeCts.size() +
                            " hợp đồng thuê phòng đang có hiệu lực! Vui lòng chuyển khách ra khỏi hợp đồng hoặc thanh lý hợp đồng trước khi xóa hồ sơ.");
        }

        List<TenantLinkInvitation> invitations = invitationRepository.findByTenantId(tenantId);
        if (!invitations.isEmpty()) {
            invitationRepository.deleteAll(invitations);
        }

        List<ContractTenant> pastCts = contractTenantRepository.findByTenantId(tenantId);
        if (!pastCts.isEmpty()) {
            contractTenantRepository.deleteAll(pastCts);
        }

        tenantRepository.delete(tenant);
        log.info("Đã xóa hoàn toàn hồ sơ khách thuê id: {} của chủ trọ: {}", tenantId, landlordId);
    }

    @Override
    @Transactional
    public void removeTenantFromContract(Long tenantId) {
        removeTenantFromContract(tenantId, null);
    }

    @Override
    @Transactional
    public void removeTenantFromContract(Long tenantId, Long contractId) {
        Long landlordId = SecurityUtils.getCurrentUserId();
        log.info("Chuyển khách thuê id: {} ra khỏi hợp đồng id: {} của chủ trọ: {}", tenantId, contractId, landlordId);

        Tenant tenant = tenantRepository.findByIdAndLandlordId(tenantId, landlordId)
                .orElseThrow(() -> new BaseException(ErrorCode.TENANT_NOT_FOUND));

        ContractTenant ct;
        if (contractId != null) {
            ct = contractTenantRepository.findByContractIdAndTenantId(contractId, tenantId)
                    .orElseThrow(() -> new BaseException(ErrorCode.BAD_REQUEST,
                            "Khách thuê không thuộc hợp đồng được chỉ định"));
        } else {
            List<ContractTenant> activeList = contractTenantRepository.findActiveByTenantId(tenantId);
            if (activeList.isEmpty()) {
                throw new BaseException(ErrorCode.BAD_REQUEST,
                        "Khách thuê này hiện không ở trong phòng nào có hợp đồng hiệu lực.");
            }
            if (activeList.size() > 1) {
                throw new BaseException(ErrorCode.BAD_REQUEST,
                        "Khách thuê đang tham gia vào " + activeList.size()
                                + " hợp đồng hiệu lực. Vui lòng chỉ định rõ hợp đồng cần chuyển khách ra!");
            }
            ct = activeList.get(0);
        }

        if (Boolean.TRUE.equals(ct.getIsRepresentative())) {
            throw new BaseException(ErrorCode.TENANT_IS_REPRESENTATIVE);
        }

        Contract contract = ct.getContract();
        contractTenantRepository.delete(ct);

        if (contract != null && contract.getRoom() != null) {
            Room room = contract.getRoom();
            long remaining = contractTenantRepository.countByContractId(contract.getId());
            room.setCurrentOccupancy((int) remaining);
            roomRepository.save(room);
        }
        log.info("Đã chuyển khách thuê id: {} ra khỏi hợp đồng id: {} (hồ sơ khách vẫn được giữ nguyên)",
                tenantId, contract != null ? contract.getId() : null);
    }

    @Override
    @Transactional
    public void addTenantToContract(Long tenantId, Long contractId) {
        Long landlordId = SecurityUtils.getCurrentUserId();
        log.info("Thêm khách thuê id: {} vào hợp đồng id: {} của chủ trọ: {}", tenantId, contractId, landlordId);

        Tenant tenant = tenantRepository.findByIdAndLandlordId(tenantId, landlordId)
                .orElseThrow(() -> new BaseException(ErrorCode.TENANT_NOT_FOUND));

        Contract contract = contractRepository.findByIdAndLandlordId(contractId, landlordId)
                .orElseThrow(() -> new BaseException(ErrorCode.CONTRACT_NOT_FOUND));

        if (contract.getStatus() != ContractStatus.ACTIVE) {
            throw new BaseException(ErrorCode.CONTRACT_ALREADY_TERMINATED,
                    "Chỉ có thể thêm thành viên vào hợp đồng đang có hiệu lực");
        }

        boolean alreadyInContract = contractTenantRepository.existsByContractIdAndTenantId(contractId, tenantId);
        if (alreadyInContract) {
            throw new BaseException(ErrorCode.TENANT_ALREADY_IN_CONTRACT);
        }

        Room room = contract.getRoom();
        long currentCount = contractTenantRepository.countByContractId(contract.getId());
        if (room != null && room.getMaxCapacity() != null && currentCount >= room.getMaxCapacity()) {
            throw new BaseException(ErrorCode.ROOM_MAX_OCCUPANCY_REACHED,
                    "Phòng " + room.getName() + " đã đạt sức chứa tối đa (" + room.getMaxCapacity() + " người)");
        }

        ContractTenant ct = ContractTenant.builder()
                .contract(contract)
                .tenant(tenant)
                .isRepresentative(false)
                .build();
        contractTenantRepository.save(ct);

        if (room != null) {
            room.setCurrentOccupancy((int) (currentCount + 1));
            room.setStatus(RoomStatus.OCCUPIED);
            roomRepository.save(room);
        }

        log.info("Đã thêm thành công khách thuê {} vào hợp đồng {} (phòng {})",
                tenant.getFullName(), contract.getId(), room != null ? room.getName() : "");
    }

    @Override
    @Transactional
    public void removeTenant(Long tenantId) {
        deleteTenant(tenantId);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<LinkableUserResponse> searchLinkableUsers(String keyword, int page, int size) {
        Long landlordId = SecurityUtils.getCurrentUserId();
        String trimmed = keyword != null ? keyword.trim() : "";
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 20);
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.ASC, "fullName"));

        if (trimmed.isEmpty()) {
            return PageResponse.from(Page.empty(pageable));
        }

        Page<User> users = userRepository.searchLinkableUsers(trimmed, landlordId, pageable);
        return PageResponse.from(users.map(LinkableUserResponse::fromEntity));
    }

    @Override
    @Transactional
    public void inviteUserLink(Long tenantId, TenantLinkInviteRequest request) {
        Long landlordId = SecurityUtils.getCurrentUserId();
        Tenant tenant = tenantRepository.findByIdAndLandlordId(tenantId, landlordId)
                .orElseThrow(() -> new BaseException(ErrorCode.TENANT_NOT_FOUND));

        if (tenant.getLinkStatus() == TenantLinkStatus.LINKED) {
            throw new BaseException(ErrorCode.TENANT_ALREADY_LINKED);
        }

        User targetUser = userRepository.findById(request.getUserId())
                .orElseThrow(() -> new BaseException(ErrorCode.USER_NOT_FOUND));
        if (targetUser.getStatus() != UserStatus.ACTIVE
                || !Boolean.TRUE.equals(targetUser.getEnabled())
                || (targetUser.getRole() != Role.ROLE_TENANT && targetUser.getRole() != Role.ROLE_USER)) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Tài khoản được chọn không hợp lệ để liên kết khách thuê");
        }

        User landlord = userRepository.findById(landlordId)
                .orElseThrow(() -> new BaseException(ErrorCode.USER_NOT_FOUND));

        List<ContractTenant> activeCts = contractTenantRepository.findActiveByTenantId(tenantId);
        Contract activeContract = !activeCts.isEmpty() ? activeCts.get(0).getContract() : null;
        Room activeRoom = activeContract != null ? activeContract.getRoom() : null;

        TenantLinkInvitation invitation = TenantLinkInvitation.builder()
                .tenant(tenant)
                .user(targetUser)
                .contract(activeContract)
                .invitedBy(landlord)
                .status(InvitationStatus.PENDING)
                .build();
        invitationRepository.save(invitation);

        tenant.setLinkStatus(TenantLinkStatus.PENDING);
        tenantRepository.save(tenant);

        // Bắn thông báo đẩy cho user
        Notification notification = Notification.builder()
                .user(targetUser)
                .title("Lời mời liên kết phòng trọ từ chủ nhà " + landlord.getFullName())
                .content("Chủ trọ đã gửi lời mời xác nhận bạn đang thuê phòng " +
                        (activeRoom != null ? activeRoom.getName() : "") +
                        ". Vui lòng xác nhận để xem hợp đồng và hóa đơn.")
                .notificationType(NotificationType.ROOM_LINK)
                .relatedEntityType("TENANT_INVITATION")
                .relatedEntityId(invitation.getId())
                .isRead(false)
                .build();
        notificationRepository.save(notification);
    }

    @Override
    @Transactional
    public void cancelInvitation(Long tenantId) {
        Long landlordId = SecurityUtils.getCurrentUserId();
        log.info("Hủy lời mời liên kết tài khoản cho khách thuê id: {}", tenantId);

        Tenant tenant = tenantRepository.findByIdAndLandlordId(tenantId, landlordId)
                .orElseThrow(() -> new BaseException(ErrorCode.TENANT_NOT_FOUND));

        if (tenant.getLinkStatus() != TenantLinkStatus.PENDING) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Khách thuê này không có lời mời đang chờ xử lý");
        }

        // Xóa tất cả lời mời PENDING của tenant này
        List<TenantLinkInvitation> pendingInvitations = invitationRepository.findByTenantId(tenantId);
        pendingInvitations.stream()
                .filter(inv -> inv.getStatus() == InvitationStatus.PENDING)
                .forEach(inv -> {
                    inv.setStatus(InvitationStatus.CANCELLED);
                    inv.setRespondedAt(Instant.now());
                    invitationRepository.save(inv);
                });

        tenant.setLinkStatus(TenantLinkStatus.NOT_LINKED);
        tenant.setUser(null);
        tenantRepository.save(tenant);

        log.info("Đã hủy lời mời liên kết tài khoản cho khách thuê id={}", tenantId);
    }
}
