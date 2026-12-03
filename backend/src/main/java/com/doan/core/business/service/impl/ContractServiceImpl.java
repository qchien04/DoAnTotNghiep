package com.doan.core.business.service.impl;

import com.doan.core.business.dto.contract.*;
import com.doan.core.business.dto.invoice.InvoiceResponse;
import com.doan.core.business.dto.tenant.TenantRejectRoomLinkRequest;
import com.doan.core.business.dto.tenant.TenantRoomInvitationResponse;
import com.doan.core.business.dto.tenant.TenantSummary;
import com.doan.core.business.dto.user.UserSummary;
import com.doan.core.business.entity.Building;
import com.doan.core.business.entity.Contract;
import com.doan.core.business.entity.ContractTenant;
import com.doan.core.business.entity.Notification;
import com.doan.core.business.entity.Room;
import com.doan.core.business.entity.RoommatePost;
import com.doan.core.business.entity.Tenant;
import com.doan.core.business.entity.TenantLinkInvitation;
import com.doan.core.business.entity.User;
import com.doan.core.business.entity.UtilityService;
import com.doan.core.business.enums.BillingMethod;
import com.doan.core.business.enums.ContractStatus;
import com.doan.core.business.enums.InvitationStatus;
import com.doan.core.business.enums.InvoiceStatus;
import com.doan.core.business.enums.NotificationType;
import com.doan.core.business.enums.RoomStatus;
import com.doan.core.business.enums.RoommatePostStatus;
import com.doan.core.business.enums.TenantLinkStatus;
import com.doan.core.business.repository.*;
import com.doan.core.business.service.ContractService;
import com.doan.core.business.service.InvoiceService;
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
import java.time.LocalDate;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ContractServiceImpl implements ContractService {

    private final ContractRepository contractRepository;
    private final ContractServiceRepository contractServiceRepository;
    private final RoomRepository roomRepository;
    private final TenantRepository tenantRepository;
    private final UserRepository userRepository;
    private final UtilityServiceRepository utilityServiceRepository;
    private final ContractTenantRepository contractTenantRepository;
    private final TenantLinkInvitationRepository invitationRepository;
    private final RoommatePostRepository roommatePostRepository;
    private final NotificationRepository notificationRepository;
    private final InvoiceService invoiceService;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ContractResponse> getContracts(ContractFilterRequest filter) {
        Long landlordId = SecurityUtils.getCurrentUserId();
        ContractFilterRequest safeFilter = filter != null ? filter : new ContractFilterRequest();
        String kw = (safeFilter.getKeyword() != null && !safeFilter.getKeyword().trim().isBlank())
                ? safeFilter.getKeyword().trim()
                : null;
        Pageable pageable = safeFilter.toPageable();

        log.info("Lấy danh sách hợp đồng cho chủ trọ id: {}, tòa: {}, status: {}, keyword: {}, pageable: {}",
                landlordId, safeFilter.getBuildingId(), safeFilter.getStatus(), kw, pageable);

        Page<Contract> contracts = contractRepository.filterContracts(landlordId, safeFilter.getBuildingId(),
                safeFilter.getStatus(), kw, pageable);

        Page<ContractResponse> dtoPage = contracts.map(ContractResponse::fromEntity);
        return PageResponse.from(dtoPage);
    }

    @Override
    @Transactional(readOnly = true)
    public ContractResponse getContractById(Long contractId) {
        Long landlordId = SecurityUtils.getCurrentUserId();
        log.info("Lấy chi tiết hợp đồng id: {} cho chủ trọ: {}", contractId, landlordId);

        Contract contract = contractRepository.findByIdAndLandlordId(contractId, landlordId)
                .orElseThrow(() -> new BaseException(ErrorCode.CONTRACT_NOT_FOUND));

        ContractResponse response = ContractResponse.fromEntity(contract);
        if (contract.getStatus() == ContractStatus.TERMINATED) {
            invoiceService.findTerminationInvoice(contract.getId())
                    .ifPresent(response::setTerminationInvoice);
        }
        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ContractResponse> getContractHistory(Long contractId) {
        Long landlordId = SecurityUtils.getCurrentUserId();
        log.info("Lấy lịch sử phiên bản hợp đồng id: {} cho chủ trọ: {}", contractId, landlordId);

        Contract contract = contractRepository.findByIdAndLandlordId(contractId, landlordId)
                .orElseThrow(() -> new BaseException(ErrorCode.CONTRACT_NOT_FOUND));

        return contractRepository.findHistoryByRootId(contract.getRootContractId()).stream()
                .map(ContractResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public ContractResponse createContract(ContractCreateRequest request) {
        Long landlordId = SecurityUtils.getCurrentUserId();
        log.info("Tạo hợp đồng mới cho chủ trọ: {}, phòng: {}, Đại diện: {}",
                landlordId, request.getRoomId(), request.getRepresentativeTenantId());

        LocalDate endDate = request.getEndDate();
        if (endDate == null || !endDate.isAfter(request.getStartDate())) {
            throw new BaseException(ErrorCode.INVALID_CONTRACT_DATES);
        }

        Room room = roomRepository.findByIdAndBuildingLandlordId(request.getRoomId(), landlordId)
                .orElseThrow(() -> new BaseException(ErrorCode.ROOM_NOT_FOUND));

        if (room.getStatus() != RoomStatus.AVAILABLE) {
            throw new BaseException(ErrorCode.ROOM_NOT_AVAILABLE);
        }

        // 1. Xác thực và phân tách đại diện hợp đồng vs khách thực tế ở trong phòng
        Set<Long> residentIds = resolveResidentIds(request);
        List<Tenant> contractTenants = validateAndGetTenants(landlordId, room, request, residentIds);

        // 2. Khởi tạo và lưu Hợp đồng chính
        User landlord = userRepository.getReferenceById(landlordId);
        Contract contract = Contract.builder()
                .room(room)
                .landlord(landlord)
                .startDate(request.getStartDate())
                .endDate(endDate)
                .rentPrice(request.getRentPrice())
                .depositAmount(request.getDepositAmount())
                .paymentCycleDay(request.getPaymentCycleDay() != null ? request.getPaymentCycleDay() : 5)
                .termsAndConditions(request.getTermsAndConditions())
                .status(ContractStatus.ACTIVE)
                .version(1)
                .build();
        Contract savedContract = contractRepository.save(contract);
        savedContract.setRootContractId(savedContract.getId());
        savedContract = contractRepository.save(savedContract);

        // 3. Liên kết khách thuê vào hợp đồng (đánh dấu rõ đại diện & người thực ở)
        List<ContractTenant> ctList = linkTenantsToContract(
                savedContract, contractTenants, request.getRepresentativeTenantId(), residentIds);
        savedContract.setContractTenants(ctList);

        // 4. Liên kết danh sách dịch vụ tiện ích vào hợp đồng (bảng contract_services)
        List<com.doan.core.business.entity.ContractService> csList = attachServicesToContract(
                landlordId, savedContract, request.getServices());
        savedContract.setContractServices(csList);

        // 5. Cập nhật trạng thái phòng sang ĐANG THUÊ và lưu đúng số người thực tế cư trú
        updateRoomOccupancy(room, residentIds.size());

        // 6. Thông báo cho khách thuê đã liên kết tài khoản
        notifyTenantsForCreation(savedContract, contractTenants);

        return ContractResponse.fromEntity(savedContract);
    }

    private Set<Long> resolveResidentIds(ContractCreateRequest request) {
        Set<Long> residentIds = new LinkedHashSet<>();
        if (request.getTenantIds() != null) {
            request.getTenantIds().stream()
                    .filter(Objects::nonNull)
                    .forEach(residentIds::add);
            if (residentIds.isEmpty()) {
                throw new BaseException(ErrorCode.BAD_REQUEST,
                        "Vui lòng chọn ít nhất 1 khách thuê thực tế ở trong phòng");
            }
        } else if (request.getRepresentativeTenantId() != null) {
            residentIds.add(request.getRepresentativeTenantId());
        }
        return residentIds;
    }

    /**
     * Xác thực thông tin khách thuê: kiểm tra sức chứa theo số người thực ở và quyền quản lý của chủ trọ
     */
    private List<Tenant> validateAndGetTenants(Long landlordId,
                                               Room room,
                                               ContractCreateRequest request,
                                               Set<Long> residentIds) {
        if (room.getMaxCapacity() != null && residentIds.size() > room.getMaxCapacity()) {
            throw new BaseException(ErrorCode.BAD_REQUEST,
                    "Số lượng khách thuê ở trong phòng (" + residentIds.size()
                            + " người) vượt quá sức chứa tối đa của phòng (" + room.getMaxCapacity() + " người)");
        }

        Set<Long> allTenantIds = new LinkedHashSet<>(residentIds);
        if (request.getRepresentativeTenantId() != null) {
            allTenantIds.add(request.getRepresentativeTenantId());
        }

        List<Tenant> contractTenants = tenantRepository.findAllByIdsAndLandlordId(allTenantIds, landlordId);
        if (contractTenants.size() != allTenantIds.size()) {
            throw new BaseException(ErrorCode.TENANT_NOT_FOUND,
                    "Một hoặc nhiều khách thuê không tồn tại hoặc không thuộc quyền quản lý của bạn");
        }
        return contractTenants;
    }

    /**
     * Lưu danh sách khách thuê liên kết với hợp đồng (tách vai trò đại diện và người ở thực tế)
     */
    private List<ContractTenant> linkTenantsToContract(Contract contract,
                                                       List<Tenant> tenants,
                                                       Long representativeTenantId,
                                                       Set<Long> residentIds) {
        List<ContractTenant> ctList = new ArrayList<>();
        for (Tenant t : tenants) {
            boolean isRep = t.getId().equals(representativeTenantId);
            boolean isRes = residentIds.contains(t.getId());
            ContractTenant ct = ContractTenant.builder()
                    .contract(contract)
                    .tenant(t)
                    .isRepresentative(isRep)
                    .isResident(isRes)
                    .build();
            ctList.add(ct);
        }
        return contractTenantRepository.saveAll(ctList);
    }

    /**
     * Gắn danh sách dịch vụ tiện ích vào hợp đồng (batch query tối ưu tránh N+1)
     */
    private List<com.doan.core.business.entity.ContractService> attachServicesToContract(Long landlordId, Contract contract,
            List<ContractServiceItemRequest> serviceRequests) {
        if (serviceRequests == null || serviceRequests.isEmpty()) {
            return Collections.emptyList();
        }

        Set<Long> serviceIds = serviceRequests.stream()
                .map(ContractServiceItemRequest::getServiceId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        if (serviceIds.isEmpty()) {
            return Collections.emptyList();
        }

        Map<Long, UtilityService> serviceMap = utilityServiceRepository
                .findAllByIdInAndLandlordId(serviceIds, landlordId).stream()
                .collect(Collectors.toMap(UtilityService::getId, Function.identity()));

        List<com.doan.core.business.entity.ContractService> csList = new ArrayList<>();
        for (ContractServiceItemRequest item : serviceRequests) {
            UtilityService us = serviceMap.get(item.getServiceId());
            if (us == null) {
                throw new BaseException(ErrorCode.SERVICE_NOT_FOUND,
                        "Dịch vụ tiện ích (ID: " + item.getServiceId()
                                + ") không tồn tại hoặc không thuộc quyền quản lý của bạn");
            }

            BillingMethod method = us.getBillingMethod();
            long price = item.getAppliedUnitPrice() != null ? item.getAppliedUnitPrice() : us.getUnitPrice();
            int initIndex = (method == BillingMethod.METER_INDEX && item.getInitialIndex() != null)
                    ? item.getInitialIndex()
                    : 0;

            com.doan.core.business.entity.ContractService cs = com.doan.core.business.entity.ContractService.builder()
                    .contract(contract)
                    .service(us)
                    .serviceName(us.getName())
                    .unit(us.getUnit())
                    .appliedUnitPrice(price)
                    .billingMethod(method)
                    .lastIndex(initIndex)
                    .build();
            csList.add(cs);
        }

        return csList.isEmpty() ? Collections.emptyList() : contractServiceRepository.saveAll(csList);
    }

    /**
     * Chuyển trạng thái phòng sang ĐANG THUÊ (OCCUPIED) và lưu số lượng khách đang
     * ở
     */
    private void updateRoomOccupancy(Room room, int occupancy) {
        room.setStatus(RoomStatus.OCCUPIED);
        room.setCurrentOccupancy(occupancy);
        roomRepository.save(room);
    }

    @Override
    @Transactional
    public ContractResponse amendContract(Long contractId, ContractAmendRequest request) {
        Long landlordId = SecurityUtils.getCurrentUserId();
        log.info("Điều chỉnh/clone hợp đồng id: {} của chủ trọ: {}", contractId, landlordId);

        Contract activeContract = contractRepository.findByIdAndLandlordIdWithDetails(contractId, landlordId)
                .orElseThrow(() -> new BaseException(ErrorCode.CONTRACT_NOT_FOUND));

        if (activeContract.getStatus() != ContractStatus.ACTIVE) {
            throw new BaseException(ErrorCode.BAD_REQUEST,
                    "Chỉ có thể điều chỉnh từ hợp đồng đang có hiệu lực (ACTIVE)");
        }

        Long rootId = activeContract.getRootContractId();

        LocalDate newStartDate = request.getStartDate() != null ? request.getStartDate() : LocalDate.now();
        LocalDate newEndDate = request.getEndDate();
        if (newEndDate == null || !newEndDate.isAfter(newStartDate)) {
            throw new BaseException(ErrorCode.INVALID_CONTRACT_DATES);
        }

        List<Contract> history = contractRepository.findHistoryByRootId(rootId);
        int nextVersion = history.stream()
                .mapToInt(Contract::getVersion)
                .max()
                .orElse(1) + 1;

        // 1. Chuyển bản hợp đồng hiện tại sang SUPERSEDED (lưu giữ nguyên lịch sử và
        // hóa đơn cũ)
        activeContract.setStatus(ContractStatus.SUPERSEDED);
        contractRepository.save(activeContract);

        // 2. Tạo bản hợp đồng mới (ACTIVE) kế thừa thông tin và chuỗi lịch sử
        Contract clonedContract = Contract.builder()
                .room(activeContract.getRoom())
                .landlord(activeContract.getLandlord())
                .startDate(newStartDate)
                .endDate(newEndDate)
                .rentPrice(request.getRentPrice())
                .depositAmount(activeContract.getDepositAmount())
                .paymentCycleDay(activeContract.getPaymentCycleDay())
                .termsAndConditions(request.getTermsAndConditions() != null
                        ? request.getTermsAndConditions()
                        : activeContract.getTermsAndConditions())
                .status(ContractStatus.ACTIVE)
                .rootContractId(rootId)
                .parentContractId(activeContract.getId())
                .version(nextVersion)
                .amendmentReason(request.getAmendmentReason().trim())
                .build();

        Contract savedClone = contractRepository.save(clonedContract);

        // 3. Clone toàn bộ khách thuê (đại diện + thành viên) sang bản mới
        List<ContractTenant> clonedTenants = cloneTenantsForAmendment(activeContract, savedClone);
        savedClone.setContractTenants(clonedTenants);

        // 4. Clone hoặc cập nhật danh sách dịch vụ tiện ích (kế thừa chỉ số công tơ cũ)
        List<com.doan.core.business.entity.ContractService> clonedServices = cloneServicesForAmendment(
                landlordId, activeContract, savedClone, request.getServices());
        savedClone.setContractServices(clonedServices);

        // Chuyển các lời mời liên kết phòng đang chờ (PENDING) từ bản cũ sang bản mới
        List<TenantLinkInvitation> pendingInvites = invitationRepository.findByContractIdAndStatus(
                activeContract.getId(), InvitationStatus.PENDING);
        if (!pendingInvites.isEmpty()) {
            pendingInvites.forEach(inv -> inv.setContract(savedClone));
            invitationRepository.saveAll(pendingInvites);
        }

        // 5. Tự động gửi thông báo công khai cho tất cả khách thuê đã liên kết tài
        // khoản
        notifyTenantsForAmendment(activeContract, savedClone);

        return ContractResponse.fromEntity(savedClone);
    }

    private List<ContractTenant> cloneTenantsForAmendment(Contract source, Contract target) {
        if (source.getContractTenants() == null || source.getContractTenants().isEmpty()) {
            return Collections.emptyList();
        }
        List<ContractTenant> list = new ArrayList<>();
        for (ContractTenant ct : source.getContractTenants()) {
            list.add(ContractTenant.builder()
                    .contract(target)
                    .tenant(ct.getTenant())
                    .isRepresentative(ct.getIsRepresentative())
                    .isResident(ct.getIsResident())
                    .build());
        }
        return contractTenantRepository.saveAll(list);
    }

    private List<com.doan.core.business.entity.ContractService> cloneServicesForAmendment(
            Long landlordId,
            Contract source,
            Contract target,
            List<ContractAmendRequest.AmendServiceItem> requestedServices) {

        List<com.doan.core.business.entity.ContractService> existingServices = source.getContractServices() != null
                ? source.getContractServices()
                : Collections.emptyList();

        // Nếu không truyền danh sách services -> giữ nguyên toàn bộ dịch vụ của hợp
        // đồng hiện tại
        if (requestedServices == null) {
            if (existingServices.isEmpty()) {
                return Collections.emptyList();
            }
            List<com.doan.core.business.entity.ContractService> cloned = new ArrayList<>();
            for (com.doan.core.business.entity.ContractService cs : existingServices) {
                cloned.add(com.doan.core.business.entity.ContractService.builder()
                        .contract(target)
                        .service(cs.getService())
                        .serviceName(cs.getServiceName())
                        .unit(cs.getUnit())
                        .appliedUnitPrice(cs.getAppliedUnitPrice())
                        .billingMethod(cs.getBillingMethod())
                        .lastIndex(cs.getLastIndex())
                        .build());
            }
            return contractServiceRepository.saveAll(cloned);
        }

        if (requestedServices.isEmpty()) {
            return Collections.emptyList();
        }

        Map<Long, com.doan.core.business.entity.ContractService> parentByCsId = existingServices.stream()
                .filter(cs -> cs.getId() != null)
                .collect(Collectors.toMap(com.doan.core.business.entity.ContractService::getId, Function.identity(), (a, b) -> a));
        Map<Long, com.doan.core.business.entity.ContractService> parentByServiceId = existingServices.stream()
                .filter(cs -> cs.getService() != null && cs.getService().getId() != null)
                .collect(Collectors.toMap(cs -> cs.getService().getId(), Function.identity(), (a, b) -> a));

        Set<Long> masterIdsToFetch = requestedServices.stream()
                .map(ContractAmendRequest.AmendServiceItem::getServiceId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<Long, UtilityService> masterMap = masterIdsToFetch.isEmpty()
                ? Collections.emptyMap()
                : utilityServiceRepository.findAllByIdInAndLandlordId(masterIdsToFetch, landlordId).stream()
                        .collect(Collectors.toMap(UtilityService::getId, Function.identity()));

        List<com.doan.core.business.entity.ContractService> result = new ArrayList<>();
        for (ContractAmendRequest.AmendServiceItem item : requestedServices) {
            com.doan.core.business.entity.ContractService parentCs = null;
            if (item.getContractServiceId() != null) {
                parentCs = parentByCsId.get(item.getContractServiceId());
            } else if (item.getServiceId() != null) {
                parentCs = parentByServiceId.get(item.getServiceId());
            }

            if (parentCs != null) {
                BillingMethod method = parentCs.getBillingMethod();
                long price = item.getAppliedUnitPrice() != null
                        ? item.getAppliedUnitPrice()
                        : parentCs.getAppliedUnitPrice();
                int initIdx = (method == BillingMethod.METER_INDEX)
                        ? (item.getInitialIndex() != null ? item.getInitialIndex() : parentCs.getLastIndex())
                        : 0;

                result.add(com.doan.core.business.entity.ContractService.builder()
                        .contract(target)
                        .service(parentCs.getService())
                        .serviceName(parentCs.getServiceName())
                        .unit(parentCs.getUnit())
                        .appliedUnitPrice(price)
                        .billingMethod(method)
                        .lastIndex(initIdx)
                        .build());
            } else if (item.getServiceId() != null) {
                UtilityService us = masterMap.get(item.getServiceId());
                if (us == null) {
                    throw new BaseException(ErrorCode.SERVICE_NOT_FOUND,
                            "Dịch vụ tiện ích (ID: " + item.getServiceId()
                                    + ") không tồn tại hoặc không thuộc quyền quản lý của bạn");
                }
                BillingMethod method = us.getBillingMethod();
                long price = item.getAppliedUnitPrice() != null ? item.getAppliedUnitPrice() : us.getUnitPrice();
                int initIdx = (method == BillingMethod.METER_INDEX && item.getInitialIndex() != null)
                        ? item.getInitialIndex()
                        : 0;

                result.add(com.doan.core.business.entity.ContractService.builder()
                        .contract(target)
                        .service(us)
                        .serviceName(us.getName())
                        .unit(us.getUnit())
                        .appliedUnitPrice(price)
                        .billingMethod(method)
                        .lastIndex(initIdx)
                        .build());
            } else {
                throw new BaseException(ErrorCode.BAD_REQUEST,
                        "Thông tin dịch vụ điều chỉnh phải có serviceId hoặc contractServiceId");
            }
        }
        return contractServiceRepository.saveAll(result);
    }

    private void notifyTenantsForCreation(Contract contract, List<Tenant> tenants) {
        if (tenants == null || tenants.isEmpty()) {
            return;
        }
        String roomName = contract.getRoom() != null ? contract.getRoom().getName() : "";
        Set<Long> notifiedUserIds = new HashSet<>();
        for (Tenant tenant : tenants) {
            if (tenant != null && tenant.getUser() != null && tenant.getLinkStatus() == TenantLinkStatus.LINKED) {
                Long userId = tenant.getUser().getId();
                if (!notifiedUserIds.add(userId)) {
                    continue;
                }
                Notification notification = Notification.builder()
                        .user(tenant.getUser())
                        .title("Bạn có hợp đồng thuê phòng " + roomName + " mới")
                        .content("Hợp đồng thuê phòng " + roomName + " đã được tạo (từ "
                                + contract.getStartDate() + " đến " + contract.getEndDate() + ").")
                        .notificationType(NotificationType.CONTRACT)
                        .relatedEntityType("CONTRACT")
                        .relatedEntityId(contract.getId())
                        .isRead(false)
                        .build();
                notificationRepository.save(notification);
            }
        }
    }

    private void notifyTenantsForAmendment(Contract previousContract, Contract newContract) {
        if (previousContract.getContractTenants() == null) {
            return;
        }
        String roomName = previousContract.getRoom() != null ? previousContract.getRoom().getName() : "";
        String priceDiffNote = !Objects.equals(previousContract.getRentPrice(), newContract.getRentPrice())
                ? String.format(" Giá thuê: %,d đ → %,d đ/tháng.",
                        previousContract.getRentPrice(), newContract.getRentPrice())
                : "";
        Set<Long> notifiedUserIds = new HashSet<>();
        for (ContractTenant ct : previousContract.getContractTenants()) {
            Tenant tenant = ct.getTenant();
            if (tenant != null && tenant.getUser() != null && tenant.getLinkStatus() == TenantLinkStatus.LINKED) {
                Long userId = tenant.getUser().getId();
                if (!notifiedUserIds.add(userId)) {
                    continue;
                }
                Notification notification = Notification.builder()
                        .user(tenant.getUser())
                        .title("Hợp đồng phòng " + roomName + " đã được cập nhật (v" + newContract.getVersion() + ")")
                        .content("Chủ trọ vừa điều chỉnh hợp đồng sang phiên bản v" + newContract.getVersion()
                                + " (áp dụng từ " + newContract.getStartDate() + " đến " + newContract.getEndDate()
                                + ")."
                                + priceDiffNote
                                + " Lý do: " + newContract.getAmendmentReason() + ".")
                        .notificationType(NotificationType.CONTRACT)
                        .relatedEntityType("CONTRACT")
                        .relatedEntityId(newContract.getId())
                        .isRead(false)
                        .build();
                notificationRepository.save(notification);
            }
        }
    }

    @Override
    @Transactional(readOnly = true)
    public TerminationPreviewResponse getTerminationPreview(Long contractId) {
        Long landlordId = SecurityUtils.getCurrentUserId();
        Contract contract = contractRepository.findByIdAndLandlordIdWithDetails(contractId, landlordId)
                .orElseThrow(() -> new BaseException(ErrorCode.CONTRACT_NOT_FOUND));

        if (contract.getStatus() != ContractStatus.ACTIVE) {
            throw new BaseException(ErrorCode.BAD_REQUEST,
                    "Chỉ có thể thanh lý hợp đồng đang có hiệu lực (ACTIVE)");
        }

        List<TerminationPreviewResponse.BlockingInvoiceItem> blockingItems =
                invoiceService.getUnfinishedInvoices(contract.getRootContractId());

        LocalDate today = LocalDate.now();
        String currentPeriod = String.format("%02d/%d", today.getMonthValue(), today.getYear());
        boolean monthlyExists = invoiceService.hasMonthlyInvoice(contract.getRootContractId(), currentPeriod);

        ContractResponse mapped = ContractResponse.fromEntity(contract);
        long residentCount = contractTenantRepository.countByContractIdAndIsResidentTrue(contract.getId());

        return TerminationPreviewResponse.builder()
                .contractId(contract.getId())
                .roomName(mapped.getRoom() != null ? mapped.getRoom().getName() : null)
                .buildingName(mapped.getRoom() != null ? mapped.getRoom().getBuildingName() : null)
                .representativeName(mapped.getRepresentativeTenant() != null ? mapped.getRepresentativeTenant().getFullName() : null)
                .depositAmount(contract.getDepositAmount())
                .canTerminate(blockingItems.isEmpty())
                .blockingInvoices(blockingItems)
                .monthlyInvoiceExists(monthlyExists)
                .residentCount(residentCount)
                .services(mapped.getServices())
                .build();
    }

    @Override
    @Transactional
    public InvoiceResponse terminateContract(Long contractId,
            ContractTerminateRequest request) {
        Long landlordId = SecurityUtils.getCurrentUserId();
        log.info("Thanh lý hợp đồng id: {} của chủ trọ: {}", contractId, landlordId);

        Contract contract = contractRepository.findByIdAndLandlordIdWithDetails(contractId, landlordId)
                .orElseThrow(() -> new BaseException(ErrorCode.CONTRACT_NOT_FOUND));

        if (contract.getStatus() != ContractStatus.ACTIVE) {
            throw new BaseException(ErrorCode.BAD_REQUEST,
                    "Chỉ có thể thanh lý hợp đồng đang có hiệu lực (ACTIVE)");
        }

        InvoiceResponse savedInvoice = invoiceService.createTerminationInvoice(contract, request);
        long refundAmount = savedInvoice.getRefundAmount() != null ? savedInvoice.getRefundAmount() : 0L;
        long totalAmount = savedInvoice.getTotalAmount() != null ? savedInvoice.getTotalAmount() : 0L;
        long deposit = contract.getDepositAmount();

        contract.setDepositRefundAmount(refundAmount);
        contract.setTerminatedAt(Instant.now());
        contract.setStatus(ContractStatus.TERMINATED);
        contractRepository.save(contract);

        Room room = contract.getRoom();
        room.setStatus(RoomStatus.AVAILABLE);
        room.setCurrentOccupancy(0);
        roomRepository.save(room);

        // Đóng các bài đăng tìm bạn ở ghép đang mở gắn với phòng vừa trả
        List<RoommatePost> openPosts = roommatePostRepository.findByRoomIdAndStatus(
                room.getId(), RoommatePostStatus.OPEN);
        if (!openPosts.isEmpty()) {
            openPosts.forEach(p -> p.setStatus(RoommatePostStatus.CLOSED));
            roommatePostRepository.saveAll(openPosts);
        }

        if (contract.getContractTenants() != null) {
            String roomName = room.getName() != null ? room.getName() : "#" + room.getId();
            String summaryText;
            if (refundAmount > 0) {
                summaryText = savedInvoice.getStatus() == InvoiceStatus.REFUND
                        ? "Chủ trọ đã hoàn trả " + refundAmount + " VNĐ tiền cọc dư."
                        : "Chủ trọ cần hoàn trả lại bạn " + refundAmount + " VNĐ tiền cọc dư (Hóa đơn #" + savedInvoice.getId() + ").";
            } else if (totalAmount > deposit) {
                long owed = totalAmount - deposit;
                summaryText = "Sau khi trừ cọc, bạn cần thanh toán thêm " + owed + " VNĐ (Hóa đơn #" + savedInvoice.getId() + ").";
            } else {
                summaryText = "Tiền dịch vụ và phát sinh đã khấu trừ vừa đủ vào tiền cọc.";
            }

            contract.getContractTenants().stream()
                    .map(ContractTenant::getTenant)
                    .filter(t -> t != null && t.getLinkStatus() == TenantLinkStatus.LINKED && t.getUser() != null)
                    .forEach(t -> notificationRepository.save(Notification.builder()
                            .user(t.getUser())
                            .title("Hợp đồng phòng " + roomName + " đã được thanh lý")
                            .content("Hợp đồng thuê phòng " + roomName + " đã hoàn tất thanh lý. " + summaryText)
                            .notificationType(NotificationType.CONTRACT)
                            .relatedEntityType("CONTRACT")
                            .relatedEntityId(contract.getId())
                            .isRead(false)
                            .build()));
        }

        return savedInvoice;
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

        String reason = (request != null && request.getReason() != null && !request.getReason().trim().isBlank())
                ? request.getReason().trim()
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

        return contractRepository.findHistoryByRootId(contract.getRootContractId()).stream()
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

        List<TenantSummary> tenantList = contract.getContractTenants() != null
                ? contract.getContractTenants().stream()
                        .map(TenantSummary::fromContractTenant)
                        .collect(Collectors.toList())
                : List.of();

        ContractTenant repCt = contract.getContractTenants() != null
                ? contract.getContractTenants().stream()
                        .filter(item -> Boolean.TRUE.equals(item.getIsRepresentative()))
                        .findFirst()
                        .orElse(null)
                : null;
        TenantSummary repTenant = TenantSummary.fromContractTenant(repCt);

        boolean isCurrent = tenant != null
                && tenant.getLinkStatus() == TenantLinkStatus.LINKED
                && contract.getStatus() == ContractStatus.ACTIVE;

        InvoiceResponse terminationInvoice = contract.getStatus() == ContractStatus.TERMINATED
                ? invoiceService.findTerminationInvoice(contract.getId()).orElse(null)
                : null;

        return TenantContractResponse.builder()
                .id(contract.getId())
                .status(contract.getStatus())
                .rootContractId(contract.getRootContractId())
                .parentContractId(contract.getParentContractId())
                .version(contract.getVersion())
                .amendmentReason(contract.getAmendmentReason())
                .createdAt(contract.getCreatedAt())
                .isCurrent(isCurrent)
                .isRepresentative(ct != null && Boolean.TRUE.equals(ct.getIsRepresentative()))
                .startDate(contract.getStartDate())
                .endDate(contract.getEndDate())
                .rentPrice(contract.getRentPrice())
                .depositAmount(contract.getDepositAmount())
                .depositRefundAmount(contract.getDepositRefundAmount())
                .terminatedAt(contract.getTerminatedAt())
                .terminationInvoice(terminationInvoice)
                .paymentCycleDay(contract.getPaymentCycleDay())
                .termsAndConditions(contract.getTermsAndConditions())
                .room(ContractRoomInfo.fromEntity(room))
                .landlord(UserSummary.withContact(landlord))
                .representativeTenant(repTenant)
                .tenants(tenantList)
                .services(contractServices)
                .build();
    }
}
