package com.doan.core.business.service.impl;

import com.doan.core.business.dto.landlord.invoice.InvoiceResponse;
import com.doan.core.business.dto.landlord.tenant.TenantResponse;
import com.doan.core.business.dto.tenant.TenantContractFilterRequest;
import com.doan.core.business.dto.tenant.TenantContractHistoryResponse;
import com.doan.core.business.dto.tenant.TenantInvoiceFilterRequest;
import com.doan.core.business.dto.tenant.TenantRejectRoomLinkRequest;
import com.doan.core.business.dto.tenant.TenantRoomResponse;
import com.doan.core.business.entity.*;
import com.doan.core.business.enums.*;
import com.doan.core.business.repository.ContractRepository;
import com.doan.core.business.repository.InvoiceRepository;
import com.doan.core.business.repository.TenantLinkInvitationRepository;
import com.doan.core.business.repository.TenantRepository;
import com.doan.core.business.service.TenantRoomService;
import com.doan.core.common.constant.RoomAmenityConstants;
import com.doan.core.common.constant.VietnamLocationConstants;
import com.doan.core.common.data.PageResponse;
import com.doan.core.common.exception.BaseException;
import com.doan.core.common.exception.ErrorCode;
import com.doan.core.common.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class TenantRoomServiceImpl implements TenantRoomService {

        private final TenantRepository tenantRepository;
        private final TenantLinkInvitationRepository invitationRepository;
        private final InvoiceRepository invoiceRepository;
        private final ContractRepository contractRepository;

        @Override
        @Transactional(readOnly = true)
        public TenantRoomResponse getMyRoomDetails() {
                Long userId = SecurityUtils.getCurrentUserId();
                log.info("Lấy thông tin phòng trọ của người thuê userId={}", userId);

                List<Tenant> activeTenants = tenantRepository.findActiveLinkedTenants(userId, TenantLinkStatus.LINKED);
                Tenant tenant = activeTenants.isEmpty() ? null : activeTenants.get(0);
                ContractTenant activeCt = (tenant != null && tenant.getContractTenants() != null)
                                ? tenant.getContractTenants().stream()
                                                .filter(ct -> ct.getContract() != null && ct.getContract()
                                                                .getStatus() == ContractStatus.ACTIVE)
                                                .findFirst()
                                                .orElse(null)
                                : null;
                if (tenant != null && activeCt != null && activeCt.getContract() != null
                                && activeCt.getContract().getRoom() != null
                                && tenant.getLinkStatus() == TenantLinkStatus.LINKED) {
                        Contract contract = activeCt.getContract();
                        Room room = contract.getRoom();
                        Building building = room.getBuilding();
                        User landlord = (building != null) ? building.getLandlord() : null;

                        List<ContractTenant> contractTenants = contract.getContractTenants() != null
                                        ? contract.getContractTenants()
                                        : List.of();
                        List<TenantRoomResponse.RoommateInfo> roommates = contractTenants.stream()
                                        .filter(ct -> ct.getTenant() != null)
                                        .map(ct -> TenantRoomResponse.RoommateInfo.builder()
                                                        .name(ct.getTenant().getFullName())
                                                        .role(Boolean.TRUE.equals(ct.getIsRepresentative())
                                                                        ? "Đại diện hợp đồng"
                                                                        : "Thành viên")
                                                        .phone(ct.getTenant().getPhone())
                                                        .avatar("https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=100")
                                                        .build())
                                        .collect(Collectors.toList());

                        List<String> amenities = room.getAmenitiesMask() != null
                                        ? RoomAmenityConstants
                                                        .decode(room.getAmenitiesMask())
                                        : new ArrayList<>();

                        String buildingAddress = null;
                        if (building != null) {
                                buildingAddress = VietnamLocationConstants.formatAddress(
                                                building.getAddressDetail(), building.getWardId(),
                                                building.getProvinceId());
                        }

                        TenantRoomResponse.LandlordDetailDto landlordDto = TenantRoomResponse.LandlordDetailDto
                                        .builder()
                                        .name(landlord != null ? landlord.getFullName() : "Chủ trọ")
                                        .phone(landlord != null ? landlord.getPhone() : "")
                                        .bankAccount(TenantRoomResponse.BankAccountDto.builder()
                                                        .bankName("MB Bank (Quân Đội)")
                                                        .accountNumber("0912345678999")
                                                        .accountHolder(landlord != null
                                                                        && landlord.getFullName() != null
                                                                                        ? landlord.getFullName()
                                                                                                        .toUpperCase()
                                                                                        : "CHU TRO")
                                                        .build())
                                        .build();

                        TenantRoomResponse.RoomDetailDto roomDto = TenantRoomResponse.RoomDetailDto.builder()
                                        .id(String.valueOf(room.getId()))
                                        .name(room.getName())
                                        .buildingName(building != null ? building.getName() : "Phòng riêng")
                                        .address(buildingAddress)
                                        .monthlyRent(BigDecimal.valueOf(room.getListedPrice()))
                                        .deposit(BigDecimal.valueOf(room.getStandardDeposit()))
                                        .area(room.getArea().doubleValue())
                                        .amenities(amenities)
                                        .landlord(landlordDto)
                                        .roommates(roommates)
                                        .build();

                        List<TenantRoomResponse.ContractServiceDto> contractServices = new ArrayList<>();
                        if (contract.getContractServices() != null) {
                                contractServices = contract.getContractServices().stream()
                                                .map(cs -> TenantRoomResponse.ContractServiceDto.builder()
                                                                .id(cs.getId())
                                                                .serviceName(cs.getServiceName())
                                                                .appliedUnitPrice(cs.getAppliedUnitPrice())
                                                                .unit(cs.getUnit())
                                                                .billingMethod(cs.getBillingMethod())
                                                                .lastIndex(cs.getLastIndex())
                                                                .build())
                                                .collect(Collectors.toList());
                        }

                        TenantRoomResponse.ContractDetailDto contractDto = TenantRoomResponse.ContractDetailDto
                                        .builder()
                                        .contractNumber("HD" + contract.getId())
                                        .startDate(contract.getStartDate())
                                        .endDate(contract.getEndDate())
                                        .monthlyRent(contract.getRentPrice())
                                        .depositAmount(contract.getDepositAmount())
                                        .paymentCycleDay(contract.getPaymentCycleDay())
                                        .services(contractServices)
                                        .build();

                        return TenantRoomResponse.builder()
                                        .hasLinkedRoom(true)
                                        .hasPendingInvitation(false)
                                        .room(roomDto)
                                        .contract(contractDto)
                                        .build();
                }

                // Chưa liên kết phòng: Kiểm tra xem có lời mời nào đang chờ (PENDING) cho user
                // này không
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
                                String bAddr = VietnamLocationConstants.formatAddress(
                                                building.getAddressDetail(), building.getWardId(),
                                                building.getProvinceId());
                                addressStr = (room != null && room.getName() != null ? room.getName() + ", " : "")
                                                + bAddr;
                        }

                        boolean isRep = false;
                        if (contract != null && invite.getTenant() != null && contract.getContractTenants() != null) {
                                isRep = contract.getContractTenants().stream()
                                                .anyMatch(ct -> ct.getTenant() != null
                                                                && ct.getTenant().getId()
                                                                                .equals(invite.getTenant().getId())
                                                                && Boolean.TRUE.equals(ct.getIsRepresentative()));
                        }

                        BigDecimal rentPrice = BigDecimal.ZERO;
                        if (contract != null) {
                                rentPrice = BigDecimal.valueOf(contract.getRentPrice());
                        } else if (room != null) {
                                rentPrice = BigDecimal.valueOf(room.getListedPrice());
                        }

                        TenantRoomResponse.RoomLinkInvitationDto invitationDto = TenantRoomResponse.RoomLinkInvitationDto
                                        .builder()
                                        .id(String.valueOf(invite.getId()))
                                        .landlordName(landlord != null ? landlord.getFullName() : "Nguyễn Văn Thành")
                                        .landlordPhone(landlord != null ? landlord.getPhone() : "0912345678")
                                        .buildingName(building != null ? building.getName() : "Tòa nhà Ánh Dương")
                                        .roomName(room != null ? room.getName() : "P102")
                                        .address(addressStr)
                                        .monthlyRent(rentPrice)
                                        .roleInRoom(isRep ? "REPRESENTATIVE" : "MEMBER")
                                        .status(invite.getStatus())
                                        .build();

                        return TenantRoomResponse.builder()
                                        .hasLinkedRoom(false)
                                        .hasPendingInvitation(true)
                                        .invitation(invitationDto)
                                        .build();
                }

                // Không có phòng và cũng không có lời mời nào
                return TenantRoomResponse.builder()
                                .hasLinkedRoom(false)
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
                        throw new BaseException(ErrorCode.FORBIDDEN, "Lời mời liên kết này không dành cho bạn");
                }

                invitation.setStatus(InvitationStatus.ACCEPTED);
                invitation.setRespondedAt(Instant.now());
                invitationRepository.save(invitation);

                Tenant tenant = invitation.getTenant();
                if (tenant != null) {
                        tenant.setUser(invitation.getUser());
                        tenant.setLinkStatus(TenantLinkStatus.LINKED);
                        tenantRepository.save(tenant);
                }

                log.info("Chấp nhận liên kết phòng thành công cho user={}", userId);
        }

        @Override
        @Transactional
        public void rejectRoomLink(Long invitationId, TenantRejectRoomLinkRequest request) {
                Long userId = SecurityUtils.getCurrentUserId();
                TenantLinkInvitation invitation = invitationRepository.findById(invitationId)
                                .orElseThrow(() -> new BaseException(ErrorCode.NOT_FOUND,
                                                "Không tìm thấy lời mời liên kết phòng"));

                if (!invitation.getUser().getId().equals(userId)) {
                        throw new BaseException(ErrorCode.FORBIDDEN, "Lời mời liên kết này không dành cho bạn");
                }

                String reason = (request != null && request.getReason() != null && !request.getReason().trim().isBlank())
                                ? request.getReason().trim()
                                : "Tôi không thuê phòng này";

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
        public PageResponse<InvoiceResponse> getMyInvoices(TenantInvoiceFilterRequest filter) {
                Long userId = SecurityUtils.getCurrentUserId();
                TenantInvoiceFilterRequest safeFilter = filter != null ? filter : new TenantInvoiceFilterRequest();
                String bp = (safeFilter.getBillingPeriod() != null && !safeFilter.getBillingPeriod().trim().isBlank())
                                ? safeFilter.getBillingPeriod().trim()
                                : null;
                String kw = (safeFilter.getKeyword() != null && !safeFilter.getKeyword().trim().isBlank())
                                ? safeFilter.getKeyword().trim()
                                : null;
                Pageable pageable = safeFilter.toPageable();

                log.info(
                                "Lấy danh sách hóa đơn cho người thuê userId: {}, status: {}, billingPeriod: {}, keyword: {}, pageable: {}",
                                userId, safeFilter.getStatus(), bp, kw, pageable);
                Page<Invoice> invoices = invoiceRepository.filterTenantInvoices(userId, safeFilter.getStatus(), bp, kw, pageable);
                Page<InvoiceResponse> dtoPage = invoices.map(InvoiceResponse::fromEntity);
                return PageResponse.from(dtoPage);
        }

        @Override
        @Transactional(readOnly = true)
        public PageResponse<TenantContractHistoryResponse> getMyContracts(TenantContractFilterRequest filter) {
                Long userId = SecurityUtils.getCurrentUserId();
                log.info("Lấy lịch sử danh sách hợp đồng của người thuê userId={}", userId);
                TenantContractFilterRequest safeFilter = filter != null ? filter : new TenantContractFilterRequest();
                String kw = (safeFilter.getKeyword() != null && !safeFilter.getKeyword().trim().isBlank())
                                ? safeFilter.getKeyword().trim()
                                : null;
                Pageable pageable = safeFilter.toPageable();

                Page<Contract> contracts = contractRepository.filterTenantContracts(userId, safeFilter.getStatus(), kw, pageable);
                List<TenantContractHistoryResponse> result = new ArrayList<>();

                for (Contract contract : contracts.getContent()) {
                        ContractTenant ct = contract.getContractTenants() != null ? contract.getContractTenants()
                                        .stream()
                                        .filter(item -> item.getTenant() != null && item.getTenant().getUser() != null
                                                        && item.getTenant().getUser().getId().equals(userId))
                                        .findFirst().orElse(null) : null;
                        if (ct == null)
                                continue;
                        Tenant tenant = ct.getTenant();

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

                        List<TenantRoomResponse.ContractServiceDto> contractServices = new ArrayList<>();
                        if (contract.getContractServices() != null) {
                                contractServices = contract.getContractServices().stream()
                                                .map(cs -> TenantRoomResponse.ContractServiceDto.builder()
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

                        boolean isCurrent = tenant.getLinkStatus() == TenantLinkStatus.LINKED
                                        && contract.getStatus() == ContractStatus.ACTIVE;

                        result.add(TenantContractHistoryResponse.builder()
                                        .id(contract.getId())
                                        .status(contract.getStatus())
                                        .isCurrent(isCurrent)
                                        .isRepresentative(Boolean.TRUE.equals(ct.getIsRepresentative()))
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
                                        .roomName(room != null ? room.getName() : null)
                                        .buildingName(building != null ? building.getName() : null)
                                        .buildingAddress(buildingAddress)
                                        .roomArea(room != null ? room.getArea().doubleValue() : null)
                                        .landlordName(landlord != null ? landlord.getFullName() : null)
                                        .landlordPhone(landlord != null ? landlord.getPhone() : null)
                                        .representativeTenant(repTenant)
                                        .tenants(tenantList)
                                        .services(contractServices)
                                        .build());
                }

                Page<TenantContractHistoryResponse> dtoPage = new PageImpl<>(result, pageable,
                                contracts.getTotalElements());
                return PageResponse.from(dtoPage);
        }

        @Override
        @Transactional
        public void confirmTransferred(Long invoiceId) {
                Long userId = SecurityUtils.getCurrentUserId();
                Invoice invoice = invoiceRepository.findById(invoiceId)
                                .orElseThrow(() -> new BaseException(ErrorCode.NOT_FOUND, "Không tìm thấy hóa đơn"));

                // Phân quyền: Kiểm tra người dùng có phải là khách thuê của hợp đồng này không
                // (Fail-close)
                Contract contract = invoice.getContract();
                boolean isTenantOfContract = false;
                if (contract != null && contract.getContractTenants() != null) {
                        isTenantOfContract = contract.getContractTenants().stream()
                                        .anyMatch(ct -> ct.getTenant() != null && ct.getTenant().getUser() != null
                                                        && ct.getTenant().getUser().getId().equals(userId)
                                                        && ct.getTenant().getLinkStatus() == TenantLinkStatus.LINKED);
                }
                if (!isTenantOfContract) {
                        throw new BaseException(ErrorCode.FORBIDDEN, "Bạn không có quyền thực hiện thao tác này");
                }

                if (invoice.getStatus() == InvoiceStatus.PAID) {
                        throw new BaseException(ErrorCode.INVOICE_ALREADY_PAID);
                }
                if (invoice.getStatus() == InvoiceStatus.CANCELLED) {
                        throw new BaseException(ErrorCode.BAD_REQUEST, "Hóa đơn đã bị hủy, không thể thanh toán");
                }

                invoice.setPaymentNote("Khách thuê đã chuyển khoản, đang chờ chủ trọ xác nhận gạch nợ.");
                invoice.setPaymentMethod("BANK_TRANSFER");
                invoiceRepository.save(invoice);
                log.info("Khách thuê userId={} xác nhận đã chuyển khoản hóa đơn id={}", userId, invoiceId);
        }
}
