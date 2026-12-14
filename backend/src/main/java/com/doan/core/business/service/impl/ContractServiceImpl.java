package com.doan.core.business.service.impl;

import com.doan.core.business.dto.contract.*;
import com.doan.core.business.dto.invoice.InvoiceResponse;
import com.doan.core.business.entity.Contract;
import com.doan.core.business.entity.ContractTenant;
import com.doan.core.business.entity.ContractUtilityService;
import com.doan.core.business.entity.Notification;
import com.doan.core.business.entity.Room;
import com.doan.core.business.entity.RoommatePost;
import com.doan.core.business.entity.Tenant;
import com.doan.core.business.entity.User;
import com.doan.core.business.entity.UtilityService;
import com.doan.core.business.enums.BillingMethod;
import com.doan.core.business.enums.ContractStatus;
import com.doan.core.business.enums.InvoiceStatus;
import com.doan.core.business.enums.NotificationType;
import com.doan.core.business.enums.RoomStatus;
import com.doan.core.business.enums.RoommatePostStatus;
import com.doan.core.business.enums.TenantLinkStatus;
import com.doan.core.business.repository.*;
import com.doan.core.business.service.ContractService;
import com.doan.core.business.service.InvoiceService;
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
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ContractServiceImpl implements ContractService {

    private final ContractRepository contractRepository;
    private final ContractUtilityServiceRepository contractUtilityServiceRepository;
    private final RoomRepository roomRepository;
    private final TenantRepository tenantRepository;
    private final UserRepository userRepository;
    private final UtilityServiceRepository utilityServiceRepository;
    private final ContractTenantRepository contractTenantRepository;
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
                safeFilter.getTenantId(), safeFilter.getStatus(), kw, pageable);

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
        if (!endDate.isAfter(request.getStartDate())) {
            throw new BaseException(ErrorCode.INVALID_CONTRACT_DATES);
        }

        Room room = roomRepository.findByIdAndBuildingLandlordId(request.getRoomId(), landlordId)
                .orElseThrow(() -> new BaseException(ErrorCode.ROOM_NOT_FOUND));

        if (room.getStatus() != RoomStatus.AVAILABLE) {
            throw new BaseException(ErrorCode.ROOM_NOT_AVAILABLE);
        }
        if (contractRepository.existsByRoomIdAndStatus(room.getId(), ContractStatus.ACTIVE)) {
            throw new BaseException(ErrorCode.ROOM_HAS_ACTIVE_CONTRACT);
        }

        // 1. Xác thực và phân tách đại diện hợp đồng vs khách thực tế ở trong phòng
        Set<Long> residentIds = new LinkedHashSet<>();
        if (request.getTenantIds() != null) {
            request.getTenantIds().stream()
                    .filter(Objects::nonNull)
                    .forEach(residentIds::add);
            if (residentIds.isEmpty()) {
                throw new BaseException(ErrorCode.BAD_REQUEST,
                        "Vui lòng chọn ít nhất 1 khách thuê thực tế ở trong phòng");
            }
        } else {
            residentIds.add(request.getRepresentativeTenantId());
        }

        Set<Long> allTenantIds = new LinkedHashSet<>(residentIds);
        allTenantIds.add(request.getRepresentativeTenantId());

        List<Tenant> contractTenants = tenantRepository.findAllByIdsAndLandlordId(allTenantIds, landlordId);
        if (contractTenants.size() != allTenantIds.size()) {
            throw new BaseException(ErrorCode.TENANT_NOT_FOUND,
                    "Một hoặc nhiều khách thuê không tồn tại hoặc không thuộc quyền quản lý của bạn");
        }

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
        List<ContractTenant> ctList = new ArrayList<>();
        for (Tenant t : contractTenants) {
            boolean isRep = t.getId().equals(request.getRepresentativeTenantId());
            boolean isRes = residentIds.contains(t.getId());
            ContractTenant ct = ContractTenant.builder()
                    .contract(savedContract)
                    .tenant(t)
                    .isRepresentative(isRep)
                    .isResident(isRes)
                    .build();
            ctList.add(ct);
        }
        ctList = contractTenantRepository.saveAll(ctList);
        savedContract.setContractTenants(ctList);

        // 4. Liên kết danh sách dịch vụ tiện ích vào hợp đồng (bảng contract_services)
        List<ContractUtilityService> csList = createContractServices(savedContract, landlordId, request.getServices());
        savedContract.setContractServices(csList);

        // 5. Cập nhật trạng thái phòng sang ĐANG THUÊ và lưu đúng số người thực tế cư
        // trú
        room.setStatus(RoomStatus.OCCUPIED);
        room.setCurrentOccupancy(residentIds.size());
        roomRepository.save(room);

        // 6. Thông báo cho khách thuê đã liên kết tài khoản
        String roomName = savedContract.getRoom() != null ? savedContract.getRoom().getName() : "";
        notifyContractTenants(
                savedContract,
                "Bạn có hợp đồng thuê phòng " + roomName + " mới",
                "Hợp đồng thuê phòng " + roomName + " đã được tạo (từ "
                        + savedContract.getStartDate() + " đến " + savedContract.getEndDate() + ").");

        return ContractResponse.fromEntity(savedContract);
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
        List<BlockingInvoiceItem> unfinishedInvoices = invoiceService.getUnfinishedInvoices(rootId);
        if (!unfinishedInvoices.isEmpty()) {
            throw new BaseException(ErrorCode.BAD_REQUEST,
                    "Hợp đồng vẫn còn " + unfinishedInvoices.size()
                            + " hóa đơn đang hoạt động. Vui lòng hoàn tất thanh toán hoặc hủy bản nháp trước khi điều chỉnh hợp đồng.");
        }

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
        List<ContractTenant> clonedTenants = Collections.emptyList();
        if (activeContract.getContractTenants() != null && !activeContract.getContractTenants().isEmpty()) {
            List<ContractTenant> tenantList = new ArrayList<>();
            for (ContractTenant ct : activeContract.getContractTenants()) {
                tenantList.add(ContractTenant.builder()
                        .contract(savedClone)
                        .tenant(ct.getTenant())
                        .isRepresentative(ct.getIsRepresentative())
                        .isResident(ct.getIsResident())
                        .build());
            }
            clonedTenants = contractTenantRepository.saveAll(tenantList);
        }
        savedClone.setContractTenants(clonedTenants);

        // 4. Lưu danh sách dịch vụ tiện ích theo cấu hình gửi lên cho phiên bản hợp đồng mới
        List<ContractUtilityService> updatedServices = createContractServices(
                savedClone, landlordId, request.getServices());
        savedClone.setContractServices(updatedServices);

        // 5. Tự động gửi thông báo công khai cho tất cả khách thuê đã liên kết tài khoản
        String roomName = activeContract.getRoom() != null ? activeContract.getRoom().getName() : "";
        String priceDiffNote = !Objects.equals(activeContract.getRentPrice(), savedClone.getRentPrice())
                ? String.format(" Giá thuê: %,d đ → %,d đ/tháng.",
                        activeContract.getRentPrice(), savedClone.getRentPrice())
                : "";
        notifyContractTenants(
                savedClone,
                "Hợp đồng phòng " + roomName + " đã được cập nhật (v" + savedClone.getVersion() + ")",
                "Chủ trọ vừa điều chỉnh hợp đồng sang phiên bản v" + savedClone.getVersion()
                        + " (áp dụng từ " + savedClone.getStartDate() + " đến " + savedClone.getEndDate()
                        + ")."
                        + priceDiffNote
                        + " Lý do: " + savedClone.getAmendmentReason() + ".");

        return ContractResponse.fromEntity(savedClone);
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

        List<BlockingInvoiceItem> blockingItems = invoiceService.getUnfinishedInvoices(contract.getRootContractId());

        LocalDate today = LocalDate.now();
        String currentPeriod = String.format("%02d/%d", today.getMonthValue(), today.getYear());
        boolean monthlyExists = invoiceService.hasMonthlyInvoice(contract.getRootContractId(), currentPeriod);

        ContractResponse mapped = ContractResponse.fromEntity(contract);
        long residentCount = contractTenantRepository.countByContractIdAndIsResidentTrue(contract.getId());

        return TerminationPreviewResponse.builder()
                .contractId(contract.getId())
                .roomName(mapped.getRoom() != null ? mapped.getRoom().getName() : null)
                .buildingName(mapped.getRoom() != null ? mapped.getRoom().getBuildingName() : null)
                .representativeName(mapped.getRepresentativeTenant() != null
                        && mapped.getRepresentativeTenant().getTenant() != null
                                ? mapped.getRepresentativeTenant().getTenant().getFullName()
                                : null)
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
        contract.setTerminatedAt(LocalDateTime.now());
        contract.setStatus(ContractStatus.TERMINATED);
        contractRepository.save(contract);

        Room room = contract.getRoom();
        room.setStatus(RoomStatus.AVAILABLE);
        room.setCurrentOccupancy(0);
        roomRepository.save(room);

        // Đóng các bài đăng tìm bạn ở ghép đang mở gắn với phòng vừa trả
        List<RoommatePost> openPosts = roommatePostRepository.findByRoomIdAndStatus(
                room.getId(), RoommatePostStatus.OPEN);
        openPosts.forEach(p -> p.setStatus(RoommatePostStatus.CLOSED));
        roommatePostRepository.saveAll(openPosts);

        String roomName = room.getName() != null ? room.getName() : "#" + room.getId();
        String summaryText;
        if (refundAmount > 0) {
            summaryText = savedInvoice.getStatus() == InvoiceStatus.REFUND
                    ? "Chủ trọ đã hoàn trả " + refundAmount + " VNĐ tiền cọc dư."
                    : "Chủ trọ cần hoàn trả lại bạn " + refundAmount + " VNĐ tiền cọc dư (Hóa đơn #"
                            + savedInvoice.getId() + ").";
        } else if (totalAmount > deposit) {
            long owed = totalAmount - deposit;
            summaryText = "Sau khi trừ cọc, bạn cần thanh toán thêm " + owed + " VNĐ (Hóa đơn #"
                    + savedInvoice.getId() + ").";
        } else {
            summaryText = "Tiền dịch vụ và phát sinh đã khấu trừ vừa đủ vào tiền cọc.";
        }
        notifyContractTenants(
                contract,
                "Hợp đồng phòng " + roomName + " đã được thanh lý",
                "Hợp đồng thuê phòng " + roomName + " đã hoàn tất thanh lý. " + summaryText);

        return savedInvoice;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ContractResponse> getMyContracts(TenantContractFilterRequest filter) {
        Long userId = SecurityUtils.getCurrentUserId();
        log.info("Lấy danh sách hợp đồng của người thuê userId={}", userId);
        TenantContractFilterRequest safeFilter = filter != null ? filter : new TenantContractFilterRequest();
        String kw = (safeFilter.getKeyword() != null && !safeFilter.getKeyword().trim().isBlank())
                ? safeFilter.getKeyword().trim()
                : null;
        Pageable pageable = safeFilter.toPageable();

        Page<Contract> contracts = contractRepository.filterTenantContracts(userId, safeFilter.getStatus(), kw,
                pageable);
        return PageResponse.from(contracts.map(ContractResponse::fromEntity));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ContractResponse> getMyContractHistory(Long contractId) {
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
                .map(ContractResponse::fromEntity)
                .collect(Collectors.toList());
    }

    private List<ContractUtilityService> createContractServices(
            Contract contract,
            Long landlordId,
            List<ContractServiceItemRequest> serviceRequests) {
        if (serviceRequests == null || serviceRequests.isEmpty()) {
            return Collections.emptyList();
        }

        Set<Long> serviceIds = serviceRequests.stream()
                .map(ContractServiceItemRequest::getServiceId)
                .collect(Collectors.toSet());

        Map<Long, UtilityService> serviceMap = utilityServiceRepository
                .findAllByIdInAndLandlordId(serviceIds, landlordId).stream()
                .collect(Collectors.toMap(UtilityService::getId, Function.identity()));

        List<ContractUtilityService> createdServices = new ArrayList<>();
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

            createdServices.add(ContractUtilityService.builder()
                    .contract(contract)
                    .service(us)
                    .serviceName(us.getName())
                    .unit(us.getUnit())
                    .appliedUnitPrice(price)
                    .billingMethod(method)
                    .lastIndex(initIndex)
                    .build());
        }
        return contractUtilityServiceRepository.saveAll(createdServices);
    }

    private void notifyContractTenants(Contract contract, String title, String content) {
        if (contract == null || contract.getContractTenants() == null) {
            return;
        }
        Set<Long> notifiedUserIds = new HashSet<>();
        List<Notification> notifications = new ArrayList<>();
        for (ContractTenant ct : contract.getContractTenants()) {
            Tenant tenant = ct.getTenant();
            if (tenant == null || tenant.getLinkStatus() != TenantLinkStatus.LINKED || tenant.getUser() == null) {
                continue;
            }
            User user = tenant.getUser();
            if (!notifiedUserIds.add(user.getId())) {
                continue;
            }
            notifications.add(Notification.builder()
                    .user(user)
                    .title(title)
                    .content(content)
                    .notificationType(NotificationType.CONTRACT)
                    .relatedEntityType("CONTRACT")
                    .relatedEntityId(contract.getId())
                    .isRead(false)
                    .build());
        }
        notificationRepository.saveAll(notifications);
    }
}
