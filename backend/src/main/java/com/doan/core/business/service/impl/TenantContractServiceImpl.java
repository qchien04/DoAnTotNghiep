package com.doan.core.business.service.impl;

import com.doan.core.business.dto.landlord.tenant.TenantResponse;
import com.doan.core.business.dto.tenant.TenantContractFilterRequest;
import com.doan.core.business.dto.tenant.TenantContractResponse;
import com.doan.core.business.dto.tenant.TenantContractServiceDto;
import com.doan.core.business.dto.tenant.TenantRejectRoomLinkRequest;
import com.doan.core.business.dto.tenant.TenantRoomInvitationResponse;
import com.doan.core.business.entity.*;
import com.doan.core.business.enums.ContractStatus;
import com.doan.core.business.enums.InvitationStatus;
import com.doan.core.business.enums.TenantLinkStatus;
import com.doan.core.business.repository.ContractRepository;
import com.doan.core.business.repository.TenantLinkInvitationRepository;
import com.doan.core.business.repository.TenantRepository;
import com.doan.core.business.service.TenantContractService;
import com.doan.core.common.constant.VietnamLocationConstants;
import com.doan.core.common.data.PageResponse;
import com.doan.core.common.exception.BaseException;
import com.doan.core.common.exception.ErrorCode;
import com.doan.core.common.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class TenantContractServiceImpl implements TenantContractService {

    private final TenantLinkInvitationRepository invitationRepository;
    private final TenantRepository tenantRepository;
    private final ContractRepository contractRepository;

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
            User landlord = invite.getInvitedBy();
            if (landlord == null && building != null) {
                landlord = building.getLandlord();
            }

            String addressStr = "";
            if (building != null) {
                addressStr = VietnamLocationConstants.formatAddress(
                        building.getAddressDetail(), building.getWardId(),
                        building.getProvinceId());
                if (room != null && room.getName() != null) {
                    addressStr = room.getName() + ", " + addressStr;
                }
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

            TenantRoomInvitationResponse.RoomLinkInvitationDto invitationDto = TenantRoomInvitationResponse.RoomLinkInvitationDto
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

        invitation.setStatus(InvitationStatus.ACCEPTED);
        invitation.setRespondedAt(Instant.now());
        invitationRepository.save(invitation);

        Tenant tenant = invitation.getTenant();
        if (tenant != null) {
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

        String reason = (request != null && request.getReason() != null) ? request.getReason()
                : "Người thuê từ chối không rõ lý do";
        invitation.setStatus(InvitationStatus.REJECTED);
        invitation.setRejectReason(reason);
        invitation.setRespondedAt(Instant.now());
        invitationRepository.save(invitation);

        Tenant tenant = invitation.getTenant();
        if (tenant != null) {
            tenant.setLinkStatus(TenantLinkStatus.REJECTED);
            tenantRepository.save(tenant);
        }

        log.info("Từ chối liên kết phòng user={}, lý do={}", userId, reason);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<TenantContractResponse> getMyContracts(TenantContractFilterRequest filter) {
        Long userId = SecurityUtils.getCurrentUserId();
        log.info("Lấy danh sách hợp đồng của người thuê userId={}", userId);
        TenantContractFilterRequest safeFilter = filter != null ? filter : new TenantContractFilterRequest();
        String kw = (safeFilter.getKeyword() != null && !safeFilter.getKeyword().trim().isBlank())
                ? safeFilter.getKeyword().trim()
                : null;
        Pageable pageable = safeFilter.toPageable();

        Page<Contract> contracts = contractRepository.filterTenantContracts(userId, safeFilter.getStatus(), kw, pageable);
        List<TenantContractResponse> result = new ArrayList<>();

        for (Contract contract : contracts.getContent()) {
            TenantContractResponse mapped = mapToTenantContractResponse(contract, userId, true);
            if (mapped != null) {
                result.add(mapped);
            }
        }

        Page<TenantContractResponse> responsePage = new org.springframework.data.domain.PageImpl<>(
                result, pageable, contracts.getTotalElements());
        return PageResponse.from(responsePage);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TenantContractResponse> getMyContractHistory(Long contractId) {
        Long userId = SecurityUtils.getCurrentUserId();
        log.info("Lấy lịch sử phiên bản hợp đồng contractId={} cho userId={}", contractId, userId);

        Contract contract = contractRepository.findByIdWithDetails(contractId)
                .orElseThrow(() -> new BaseException(ErrorCode.CONTRACT_NOT_FOUND));

        boolean isParticipant = contract.getContractTenants() != null && contract.getContractTenants().stream()
                .anyMatch(ct -> ct.getTenant() != null
                        && ct.getTenant().getUser() != null
                        && ct.getTenant().getUser().getId().equals(userId));
        if (!isParticipant) {
            throw new BaseException(ErrorCode.FORBIDDEN, "Bạn không có quyền xem lịch sử hợp đồng này");
        }

        Long rootId = contract.getRootContractId() != null ? contract.getRootContractId() : contract.getId();
        return contractRepository.findHistoryByRootId(rootId).stream()
                .map(c -> mapToTenantContractResponse(c, userId, false))
                .collect(Collectors.toList());
    }

    private TenantContractResponse mapToTenantContractResponse(Contract contract, Long userId, boolean requireUserMatch) {
        ContractTenant ct = contract.getContractTenants() != null ? contract.getContractTenants()
                .stream()
                .filter(item -> item.getTenant() != null && item.getTenant().getUser() != null
                        && item.getTenant().getUser().getId().equals(userId))
                .findFirst().orElse(null) : null;
        if (requireUserMatch && ct == null) {
            return null;
        }
        Tenant tenant = ct != null ? ct.getTenant() : null;

        Room room = contract.getRoom();
        Building building = room != null ? room.getBuilding() : null;
        User landlord = (building != null && building.getLandlord() != null) ? building.getLandlord()
                : contract.getLandlord();

        String buildingAddress = null;
        if (building != null) {
            buildingAddress = VietnamLocationConstants.formatAddress(
                    building.getAddressDetail(), building.getWardId(),
                    building.getProvinceId());
        }

        List<TenantContractServiceDto> contractServices = new ArrayList<>();
        if (contract.getContractServices() != null) {
            contractServices = contract.getContractServices().stream()
                    .map(cs -> TenantContractServiceDto.builder()
                            .id(cs.getId())
                            .serviceName(cs.getServiceName())
                            .appliedUnitPrice(cs.getAppliedUnitPrice())
                            .unit(cs.getUnit())
                            .billingMethod(cs.getBillingMethod())
                            .lastIndex(cs.getLastIndex())
                            .build())
                    .collect(Collectors.toList());
        }

        List<TenantResponse> tenantList = contract.getContractTenants() != null
                ? contract.getContractTenants().stream()
                        .map(TenantResponse::fromContractTenant)
                        .collect(Collectors.toList())
                : List.of();

        ContractTenant repCt = contract.getContractTenants() != null
                ? contract.getContractTenants().stream()
                        .filter(item -> Boolean.TRUE.equals(item.getIsRepresentative()))
                        .findFirst()
                        .orElse(null)
                : null;
        TenantResponse repTenant = repCt != null
                ? TenantResponse.fromContractTenant(repCt)
                : null;

        boolean isCurrent = tenant != null
                && tenant.getLinkStatus() == TenantLinkStatus.LINKED
                && contract.getStatus() == ContractStatus.ACTIVE;

        return TenantContractResponse.builder()
                .id(contract.getId())
                .status(contract.getStatus())
                .rootContractId(contract.getRootContractId() != null ? contract.getRootContractId() : contract.getId())
                .parentContractId(contract.getParentContractId())
                .version(contract.getVersion() != null ? contract.getVersion() : 1)
                .amendmentReason(contract.getAmendmentReason())
                .createdAt(contract.getCreatedAt())
                .isCurrent(isCurrent)
                .isRepresentative(ct != null && Boolean.TRUE.equals(ct.getIsRepresentative()))
                .startDate(contract.getStartDate())
                .endDate(contract.getEndDate())
                .monthlyRent(BigDecimal.valueOf(contract.getRentPrice()))
                .depositAmount(BigDecimal.valueOf(contract.getDepositAmount()))
                .depositRefundAmount(contract.getDepositRefundAmount() != null
                        ? BigDecimal.valueOf(contract.getDepositRefundAmount())
                        : null)
                .paymentCycleDay(contract.getPaymentCycleDay())
                .termsAndConditions(contract.getTermsAndConditions())
                .pdfFileUrl(contract.getPdfFileUrl())
                .roomId(room != null ? room.getId() : null)
                .roomName(room != null ? room.getName() : "Phòng")
                .buildingName(building != null ? building.getName() : null)
                .buildingAddress(buildingAddress)
                .roomArea(room != null && room.getArea() != null ? room.getArea().doubleValue() : null)
                .landlordName(landlord != null ? landlord.getFullName() : null)
                .landlordPhone(landlord != null ? landlord.getPhone() : null)
                .representativeTenant(repTenant)
                .tenants(tenantList)
                .services(contractServices)
                .build();
    }
}
