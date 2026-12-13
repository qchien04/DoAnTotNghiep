package com.doan.core.business.service.impl;

import com.doan.core.business.dto.contract.ContractResponse;
import com.doan.core.business.dto.tenant.LandlordTenantFilterRequest;
import com.doan.core.business.dto.tenant.RoomLinkInvitationDto;
import com.doan.core.business.dto.user.LinkableUserResponse;
import com.doan.core.business.dto.tenant.TenantLinkInviteRequest;
import com.doan.core.business.dto.tenant.TenantRejectRoomLinkRequest;
import com.doan.core.business.dto.tenant.TenantRequest;
import com.doan.core.business.dto.tenant.TenantResponse;
import com.doan.core.business.dto.tenant.TenantRoomInvitationResponse;
import com.doan.core.business.entity.*;
import com.doan.core.business.enums.*;
import com.doan.core.business.repository.*;
import com.doan.core.business.service.TenantService;
import com.doan.core.common.constant.VietnamLocationConstants;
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

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class TenantServiceImpl implements TenantService {

    private final TenantRepository tenantRepository;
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
        Long landlordId = SecurityUtils.getCurrentUserId();
        Tenant tenant = tenantRepository.findByIdAndLandlordId(tenantId, landlordId)
                .orElseThrow(() -> new BaseException(ErrorCode.TENANT_NOT_FOUND));

        return TenantResponse.fromEntity(tenant);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ContractResponse> getTenantContracts(Long tenantId) {
        Long landlordId = SecurityUtils.getCurrentUserId();
        Tenant tenant = tenantRepository.findByIdAndLandlordId(tenantId, landlordId)
                .orElseThrow(() -> new BaseException(ErrorCode.TENANT_NOT_FOUND));

        return contractRepository
                .filterContracts(
                        landlordId,
                        null,
                        tenant.getId(),
                        null,
                        null,
                        PageRequest.of(0, 100, Sort.by(Sort.Direction.DESC, "id")))
                .getContent()
                .stream()
                .map(ContractResponse::fromEntity)
                .toList();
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
                .linkStatus(TenantLinkStatus.NOT_LINKED)
                .build();

        Tenant saved = tenantRepository.save(tenant);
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

        List<ContractTenant> contractTenants = contractTenantRepository.findByTenantId(tenantId);
        if (!contractTenants.isEmpty()) {
            throw new BaseException(ErrorCode.BAD_REQUEST,
                    "Không thể xóa hồ sơ khách thuê vì khách đang có tên trong " + contractTenants.size()
                            + " hợp đồng thuê phòng! Chỉ có thể xóa khách thuê chưa từng tham gia hợp đồng nào.");
        }

        List<TenantLinkInvitation> invitations = invitationRepository.findByTenantId(tenantId);

        invitationRepository.deleteAll(invitations);

        tenantRepository.delete(tenant);
        log.info("Đã xóa hoàn toàn hồ sơ khách thuê id: {} của chủ trọ: {}", tenantId, landlordId);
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
        if (contract == null || contract.getStatus() != ContractStatus.ACTIVE) {
            throw new BaseException(ErrorCode.BAD_REQUEST,
                    "Chỉ có thể gỡ khách thuê khỏi hợp đồng đang có hiệu lực (ACTIVE)");
        }
        contractTenantRepository.delete(ct);
        log.info("Đã chuyển khách thuê id: {} ra khỏi hợp đồng id: {} (hồ sơ khách vẫn được giữ nguyên)",
                tenantId, contract.getId());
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

        ContractTenant ct = ContractTenant.builder()
                .contract(contract)
                .tenant(tenant)
                .isRepresentative(false)
                .isResident(true)
                .build();
        contractTenantRepository.save(ct);

        log.info("Đã thêm thành công khách thuê {} vào hợp đồng {}",
                tenant.getFullName(), contract.getId());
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
        if (tenant.getLinkStatus() == TenantLinkStatus.PENDING) {
            throw new BaseException(ErrorCode.BAD_REQUEST,
                    "Khách thuê này đang có lời mời liên kết chờ phản hồi. Vui lòng hủy lời mời cũ trước khi gửi lại.");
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
                    inv.setRespondedAt(LocalDateTime.now());
                    invitationRepository.save(inv);
                });

        tenant.setLinkStatus(TenantLinkStatus.NOT_LINKED);
        tenant.setUser(null);
        tenantRepository.save(tenant);

        log.info("Đã hủy lời mời liên kết tài khoản cho khách thuê id={}", tenantId);
    }

    @Override
    @Transactional(readOnly = true)
    public TenantRoomInvitationResponse getPendingRoomInvitation() {
        Long userId = SecurityUtils.getCurrentUserId();
        log.info("Kiểm tra lời mời liên kết phòng của người thuê userId={}", userId);

        List<TenantLinkInvitation> pendingInvites = invitationRepository.findByUserIdAndStatus(userId,
                InvitationStatus.PENDING);
        if (!pendingInvites.isEmpty()) {
            TenantLinkInvitation invite = pendingInvites.get(0);
            Contract contract = invite.getContract();
            Room room = (contract != null) ? contract.getRoom() : null;
            Building building = (room != null) ? room.getBuilding() : null;
            User landlord = invite.getTenant() != null ? invite.getTenant().getLandlord() : null;
            if (landlord == null && building != null) {
                landlord = building.getLandlord();
            }

            String addressStr = "";
            if (building != null) {
                addressStr = VietnamLocationConstants.formatAddress(
                        building.getAddressDetail(), building.getWardId(),
                        building.getProvinceId());
            } else if (room != null) {
                addressStr = VietnamLocationConstants.formatAddress(
                        room.getAddressDetail(), room.getWardId(),
                        room.getProvinceId());
            }
            if (room != null && room.getName() != null) {
                addressStr = addressStr.isBlank() ? room.getName() : room.getName() + ", " + addressStr;
            }

            boolean isRep = false;
            if (contract != null && invite.getTenant() != null && contract.getContractTenants() != null) {
                isRep = contract.getContractTenants().stream()
                        .anyMatch(ct -> ct.getTenant() != null
                                && ct.getTenant().getId().equals(invite.getTenant().getId())
                                && Boolean.TRUE.equals(ct.getIsRepresentative()));
            }

            BigDecimal rentPrice = BigDecimal.ZERO;
            if (contract != null && contract.getRentPrice() != null) {
                rentPrice = BigDecimal.valueOf(contract.getRentPrice());
            } else if (room != null && room.getListedPrice() != null) {
                rentPrice = BigDecimal.valueOf(room.getListedPrice());
            }

            RoomLinkInvitationDto invitationDto = RoomLinkInvitationDto
                    .builder()
                    .id(String.valueOf(invite.getId()))
                    .landlordName(landlord != null ? landlord.getFullName() : "Chủ trọ")
                    .landlordPhone(landlord != null ? landlord.getPhone() : "")
                    .buildingName(building != null ? building.getName() : "")
                    .roomName(room != null ? room.getName() : "")
                    .address(addressStr)
                    .monthlyRent(rentPrice)
                    .roleInRoom(isRep ? "REPRESENTATIVE" : "MEMBER")
                    .status(invite.getStatus())
                    .inviteDate(invite.getCreatedAt() != null ? invite.getCreatedAt().toString() : null)
                    .build();

            return TenantRoomInvitationResponse.builder()
                    .hasPendingInvitation(true)
                    .invitation(invitationDto)
                    .build();
        }

        return TenantRoomInvitationResponse.builder()
                .hasPendingInvitation(false)
                .build();
    }

    @Override
    @Transactional
    public void acceptRoomLink(Long invitationId) {
        Long userId = SecurityUtils.getCurrentUserId();
        TenantLinkInvitation invitation = invitationRepository.findById(invitationId)
                .orElseThrow(() -> new BaseException(ErrorCode.NOT_FOUND,
                        "Không tìm thấy lời mời liên kết phòng"));

        if (!invitation.getUser().getId().equals(userId)) {
            throw new BaseException(ErrorCode.FORBIDDEN, "Bạn không có quyền thực hiện hành động này");
        }

        if (invitation.getStatus() != InvitationStatus.PENDING) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Lời mời này đã được xử lý trước đó");
        }

        Tenant tenant = invitation.getTenant();
        if (tenant != null && tenant.getLinkStatus() == TenantLinkStatus.LINKED) {
            throw new BaseException(ErrorCode.TENANT_ALREADY_LINKED);
        }

        invitation.setStatus(InvitationStatus.ACCEPTED);
        invitation.setRespondedAt(LocalDateTime.now());
        invitationRepository.save(invitation);

        if (tenant != null) {
            tenant.setUser(invitation.getUser());
            tenant.setLinkStatus(TenantLinkStatus.LINKED);
            tenantRepository.save(tenant);
        }

        log.info("Chấp nhận liên kết phòng thành công user={}, invitationId={}", userId, invitationId);
    }

    @Override
    @Transactional
    public void rejectRoomLink(Long invitationId, TenantRejectRoomLinkRequest request) {
        Long userId = SecurityUtils.getCurrentUserId();
        TenantLinkInvitation invitation = invitationRepository.findById(invitationId)
                .orElseThrow(() -> new BaseException(ErrorCode.NOT_FOUND,
                        "Không tìm thấy lời mời liên kết phòng"));

        if (!invitation.getUser().getId().equals(userId)) {
            throw new BaseException(ErrorCode.FORBIDDEN, "Bạn không có quyền từ chối lời mời này");
        }

        if (invitation.getStatus() != InvitationStatus.PENDING) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Lời mời này đã được xử lý trước đó");
        }

        String reason = (request != null && request.getReason() != null && !request.getReason().trim().isBlank())
                ? request.getReason().trim()
                : "Người thuê từ chối không rõ lý do";
        invitation.setStatus(InvitationStatus.REJECTED);
        invitation.setRejectReason(reason);
        invitation.setRespondedAt(LocalDateTime.now());
        invitationRepository.save(invitation);

        Tenant tenant = invitation.getTenant();
        if (tenant != null) {
            tenant.setUser(null);
            tenant.setLinkStatus(TenantLinkStatus.REJECTED);
            tenantRepository.save(tenant);
        }

        log.info("Từ chối liên kết phòng user={}, lý do={}", userId, reason);
    }
}
