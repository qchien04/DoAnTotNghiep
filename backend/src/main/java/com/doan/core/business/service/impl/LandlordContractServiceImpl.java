package com.doan.core.business.service.impl;

import com.doan.core.business.dto.landlord.contract.*;
import com.doan.core.business.entity.*;
import com.doan.core.business.enums.BillingMethod;
import com.doan.core.business.enums.ContractStatus;
import com.doan.core.business.enums.NotificationType;
import com.doan.core.business.enums.RoomStatus;
import com.doan.core.business.enums.TenantLinkStatus;
import com.doan.core.business.repository.*;
import com.doan.core.business.service.LandlordContractService;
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

import java.time.LocalDate;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class LandlordContractServiceImpl implements LandlordContractService {

    private final ContractRepository contractRepository;
    private final ContractServiceRepository contractServiceRepository;
    private final RoomRepository roomRepository;
    private final TenantRepository tenantRepository;
    private final UserRepository userRepository;
    private final UtilityServiceRepository utilityServiceRepository;
    private final ContractTenantRepository contractTenantRepository;
    private final NotificationRepository notificationRepository;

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

        return ContractResponse.fromEntity(contract);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ContractResponse> getContractHistory(Long contractId) {
        Long landlordId = SecurityUtils.getCurrentUserId();
        log.info("Lấy lịch sử phiên bản hợp đồng id: {} cho chủ trọ: {}", contractId, landlordId);

        Contract contract = contractRepository.findByIdAndLandlordId(contractId, landlordId)
                .orElseThrow(() -> new BaseException(ErrorCode.CONTRACT_NOT_FOUND));

        Long rootId = contract.getRootContractId() != null ? contract.getRootContractId() : contract.getId();
        return contractRepository.findHistoryByRootId(rootId).stream()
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

        // 1. Xác thực và gom danh sách khách thuê hợp lệ
        List<Tenant> contractTenants = validateAndGetTenants(landlordId, room, request);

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

        // 3. Liên kết danh sách khách thuê vào hợp đồng (bảng trung gian
        // contract_tenants)
        List<ContractTenant> ctList = linkTenantsToContract(savedContract, contractTenants,
                request.getRepresentativeTenantId());
        savedContract.setContractTenants(ctList);

        // 4. Liên kết danh sách dịch vụ tiện ích vào hợp đồng (bảng contract_services)
        List<ContractService> csList = attachServicesToContract(landlordId, savedContract, request.getServices());
        savedContract.setContractServices(csList);

        // 5. Cập nhật trạng thái phòng sang ĐANG THUÊ và cập nhật số người ở thực tế
        updateRoomOccupancy(room, contractTenants.size());

        return ContractResponse.fromEntity(savedContract);
    }

    /**
     * Xác thực thông tin khách thuê: kiểm tra sức chứa phòng và quyền quản lý của
     * chủ trọ
     */
    private List<Tenant> validateAndGetTenants(Long landlordId, Room room, ContractCreateRequest request) {
        Set<Long> allTenantIds = new LinkedHashSet<>();
        allTenantIds.add(request.getRepresentativeTenantId());
        if (request.getTenantIds() != null) {
            allTenantIds.addAll(request.getTenantIds());
        }

        if (allTenantIds.size() > room.getMaxCapacity()) {
            throw new BaseException(ErrorCode.BAD_REQUEST,
                    "Số lượng khách thuê (" + allTenantIds.size() + " người) vượt quá sức chứa tối đa của phòng ("
                            + room.getMaxCapacity() + " người)");
        }

        List<Tenant> contractTenants = tenantRepository.findAllByIdsAndLandlordId(allTenantIds, landlordId);
        if (contractTenants.size() != allTenantIds.size()) {
            throw new BaseException(ErrorCode.TENANT_NOT_FOUND,
                    "Một hoặc nhiều khách thuê không tồn tại hoặc không thuộc quyền quản lý của bạn");
        }
        return contractTenants;
    }

    /**
     * Lưu danh sách khách thuê liên kết với hợp đồng (bảng trung gian
     * contract_tenants)
     */
    private List<ContractTenant> linkTenantsToContract(Contract contract, List<Tenant> tenants,
            Long representativeTenantId) {
        List<ContractTenant> ctList = new ArrayList<>();
        for (Tenant t : tenants) {
            boolean isRep = t.getId().equals(representativeTenantId);
            ContractTenant ct = ContractTenant.builder()
                    .contract(contract)
                    .tenant(t)
                    .isRepresentative(isRep)
                    .build();
            ctList.add(ct);
        }
        return contractTenantRepository.saveAll(ctList);
    }

    /**
     * Gắn danh sách dịch vụ tiện ích vào hợp đồng (batch query tối ưu tránh N+1)
     */
    private List<ContractService> attachServicesToContract(Long landlordId, Contract contract,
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

        List<ContractService> csList = new ArrayList<>();
        for (ContractServiceItemRequest item : serviceRequests) {
            UtilityService us = serviceMap.get(item.getServiceId());
            if (us == null) {
                throw new BaseException(ErrorCode.SERVICE_NOT_FOUND,
                        "Dịch vụ tiện ích (ID: " + item.getServiceId()
                                + ") không tồn tại hoặc không thuộc quyền quản lý của bạn");
            }

            BillingMethod method = us.getBillingMethod();
            int initIndex = (method == BillingMethod.METER_INDEX && item.getInitialIndex() != null)
                    ? item.getInitialIndex()
                    : 0;

            ContractService cs = ContractService.builder()
                    .contract(contract)
                    .service(us)
                    .serviceName(us.getName())
                    .unit(us.getUnit())
                    .appliedUnitPrice(us.getUnitPrice())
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

        Long rootId = activeContract.getRootContractId() != null
                ? activeContract.getRootContractId()
                : activeContract.getId();
        if (activeContract.getRootContractId() == null) {
            activeContract.setRootContractId(rootId);
        }

        LocalDate newStartDate = request.getStartDate() != null ? request.getStartDate() : LocalDate.now();
        LocalDate newEndDate = request.getEndDate();
        if (newEndDate == null || !newEndDate.isAfter(newStartDate)) {
            throw new BaseException(ErrorCode.INVALID_CONTRACT_DATES);
        }

        List<Contract> history = contractRepository.findHistoryByRootId(rootId);
        int nextVersion = history.stream()
                .mapToInt(c -> c.getVersion() != null ? c.getVersion() : 1)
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
                .depositAmount(request.getDepositAmount() != null
                        ? request.getDepositAmount()
                        : activeContract.getDepositAmount())
                .paymentCycleDay(request.getPaymentCycleDay() != null
                        ? request.getPaymentCycleDay()
                        : activeContract.getPaymentCycleDay())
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
        List<ContractService> clonedServices = cloneServicesForAmendment(
                landlordId, activeContract, savedClone, request.getServices());
        savedClone.setContractServices(clonedServices);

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
                    .build());
        }
        return contractTenantRepository.saveAll(list);
    }

    private List<ContractService> cloneServicesForAmendment(
            Long landlordId,
            Contract source,
            Contract target,
            List<ContractAmendRequest.AmendServiceItem> requestedServices) {

        List<ContractService> existingServices = source.getContractServices() != null
                ? source.getContractServices()
                : Collections.emptyList();

        // Nếu không truyền danh sách services -> giữ nguyên toàn bộ dịch vụ của hợp
        // đồng hiện tại
        if (requestedServices == null) {
            if (existingServices.isEmpty()) {
                return Collections.emptyList();
            }
            List<ContractService> cloned = new ArrayList<>();
            for (ContractService cs : existingServices) {
                cloned.add(ContractService.builder()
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

        Map<Long, ContractService> parentByCsId = existingServices.stream()
                .filter(cs -> cs.getId() != null)
                .collect(Collectors.toMap(ContractService::getId, Function.identity(), (a, b) -> a));
        Map<Long, ContractService> parentByServiceId = existingServices.stream()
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

        List<ContractService> result = new ArrayList<>();
        for (ContractAmendRequest.AmendServiceItem item : requestedServices) {
            ContractService parentCs = null;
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

                result.add(ContractService.builder()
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

                result.add(ContractService.builder()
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
    @Transactional
    public CheckoutCalculationResponse terminateContract(Long contractId,
            ContractTerminateRequest request) {
        Long landlordId = SecurityUtils.getCurrentUserId();
        log.info("Thanh lý hợp đồng id: {} của chủ trọ: {}", contractId, landlordId);

        Contract contract = contractRepository.findByIdAndLandlordId(contractId, landlordId)
                .orElseThrow(() -> new BaseException(ErrorCode.CONTRACT_NOT_FOUND));

        if (contract.getStatus() != ContractStatus.ACTIVE) {
            throw new BaseException(ErrorCode.BAD_REQUEST,
                    "Chỉ có thể thanh lý hợp đồng đang có hiệu lực (ACTIVE)");
        }

        // Quyết toán tài chính khi trả phòng căn cứ theo billingMethod của từng dịch vụ
        // trong hợp đồng
        long totalUtilityCost = 0L;
        List<CheckoutCalculationResponse.ServiceSettlementItem> settlements = new ArrayList<>();

        Map<Long, Integer> readingMap = new HashMap<>();
        if (request.getMeterReadings() != null) {
            for (ContractTerminateRequest.MeterReadingItem item : request.getMeterReadings()) {
                if (item.getContractServiceId() != null && item.getFinalIndex() != null) {
                    readingMap.put(item.getContractServiceId(), item.getFinalIndex());
                }
            }
        }

        if (contract.getContractServices() != null) {
            for (ContractService cs : contract.getContractServices()) {
                BillingMethod method = cs.getBillingMethod();

                // Chỉ dịch vụ có billingMethod = METER_INDEX mới tính toán theo chỉ số công tơ
                if (method == BillingMethod.METER_INDEX) {
                    if (!readingMap.containsKey(cs.getId())) {
                        throw new BaseException(ErrorCode.BAD_REQUEST,
                                "Vui lòng nhập chỉ số công tơ chốt ngày trả phòng cho dịch vụ: " + cs.getServiceName());
                    }

                    int startIdx = cs.getLastIndex();
                    int endIdx = readingMap.get(cs.getId());

                    if (endIdx < startIdx) {
                        throw new BaseException(ErrorCode.INVALID_METER_READING,
                                "Chỉ số chốt ngày trả phòng (" + endIdx + ") không được nhỏ hơn chỉ số trước đó ("
                                        + startIdx + ") cho dịch vụ: " + cs.getServiceName());
                    }

                    int consumed = endIdx - startIdx;
                    long unitPrice = cs.getAppliedUnitPrice();
                    long amount = (long) consumed * unitPrice;
                    totalUtilityCost += amount;
                    cs.setLastIndex(endIdx);

                    settlements.add(CheckoutCalculationResponse.ServiceSettlementItem.builder()
                            .contractServiceId(cs.getId())
                            .serviceName(cs.getServiceName())
                            .unit(cs.getUnit())
                            .startIndex(startIdx)
                            .endIndex(endIdx)
                            .consumed(consumed)
                            .unitPrice(unitPrice)
                            .amount(amount)
                            .build());
                }
            }
            contractServiceRepository.saveAll(contract.getContractServices());
        }

        long initialDeposit = contract.getDepositAmount();
        long damageCost = request.getDamageCost() != null ? request.getDamageCost() : 0L;
        if (damageCost < 0) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Chi phí bồi thường hư hỏng không được là số âm");
        }

        long netRefund = initialDeposit - totalUtilityCost - damageCost;

        contract.setDepositRefundAmount(netRefund);
        contract.setStatus(ContractStatus.TERMINATED);
        contractRepository.save(contract);

        Room room = contract.getRoom();
        room.setStatus(RoomStatus.AVAILABLE);
        room.setCurrentOccupancy(0);
        roomRepository.save(room);

        return CheckoutCalculationResponse.builder()
                .initialDeposit(initialDeposit)
                .totalUtilityCost(totalUtilityCost)
                .settlements(settlements)
                .damageCost(damageCost)
                .damageNote(request.getDamageNote())
                .netRefundAmount(netRefund)
                .build();
    }
}
