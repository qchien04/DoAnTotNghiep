package com.doan.core.business.service.impl;

import com.doan.core.business.dto.contract.BlockingInvoiceItem;
import com.doan.core.business.dto.contract.ContractTerminateRequest;
import com.doan.core.business.dto.invoice.*;
import com.doan.core.business.entity.*;
import com.doan.core.business.enums.*;
import com.doan.core.business.repository.*;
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
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class InvoiceServiceImpl implements InvoiceService {

    private final InvoiceRepository invoiceRepository;
    private final InvoiceItemRepository invoiceItemRepository;
    private final ContractUtilityServiceRepository contractUtilityServiceRepository;
    private final ContractRepository contractRepository;
    private final ContractTenantRepository contractTenantRepository;
    private final NotificationRepository notificationRepository;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<InvoiceResponse> getInvoices(InvoiceFilterRequest filter) {
        Long landlordId = SecurityUtils.getCurrentUserId();
        InvoiceFilterRequest safeFilter = filter != null ? filter : new InvoiceFilterRequest();
        String kw = (safeFilter.getKeyword() != null && !safeFilter.getKeyword().trim().isBlank())
                ? safeFilter.getKeyword().trim()
                : null;
        Pageable pageable = safeFilter.toPageable();

        log.info(
                "Lấy danh sách hóa đơn cho chủ trọ id: {}, tòa: {}, kỳ cước: {}, loại: {}, trạng thái: {}, keyword: {}, pageable: {}",
                landlordId, safeFilter.getBuildingId(), safeFilter.getBillingPeriod(), safeFilter.getInvoiceType(),
                safeFilter.getStatus(), kw, pageable);
        Page<Invoice> invoices = invoiceRepository.filterInvoices(landlordId, safeFilter.getBuildingId(),
                safeFilter.getBillingPeriod(), safeFilter.getInvoiceType(), safeFilter.getStatus(), kw, pageable);

        Page<InvoiceResponse> dtoPage = invoices.map(InvoiceResponse::fromEntity);
        return PageResponse.from(dtoPage);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PendingBillingContractResponse> getPendingBillingContracts(
            String billingPeriod,
            String keyword) {
        Long landlordId = SecurityUtils.getCurrentUserId();
        YearMonth currentMonth = YearMonth.now();
        YearMonth targetMonth = parseBillingPeriodOrDefault(billingPeriod, currentMonth);
        String resolvedPeriod = targetMonth.format(DateTimeFormatter.ofPattern("MM/yyyy"));

        LocalDate periodStart = targetMonth.atDay(1);
        LocalDate periodEnd = targetMonth.atEndOfMonth();

        List<Contract> activeContracts = contractRepository.findActiveContractsWithDetailsByLandlordId(landlordId);
        if (activeContracts.isEmpty()) {
            return Collections.emptyList();
        }

        Set<Long> billedRootIds = new HashSet<>(
                invoiceRepository.findBilledRootContractIds(landlordId, resolvedPeriod));

        String cleanKeyword = keyword != null ? keyword.trim().toLowerCase() : "";

        List<PendingBillingContractResponse> result = new ArrayList<>();
        for (Contract c : activeContracts) {
            Long rootId = c.getRootContractId() != null ? c.getRootContractId() : c.getId();
            if (billedRootIds.contains(rootId)) {
                continue;
            }
            if (c.getStartDate() != null && c.getStartDate().isAfter(periodEnd)) {
                continue;
            }
            if (c.getEndDate() != null && c.getEndDate().isBefore(periodStart)) {
                continue;
            }

            int cycleDay = c.getPaymentCycleDay() != null && c.getPaymentCycleDay() >= 1
                    ? c.getPaymentCycleDay()
                    : 5;
            int effectiveDay = Math.min(cycleDay, targetMonth.lengthOfMonth());

            Room room = c.getRoom();
            String roomName = room != null ? room.getName() : "";
            String buildingName = (room != null && room.getBuilding() != null) ? room.getBuilding().getName() : "";

            Tenant repTenant = null;
            if (c.getContractTenants() != null) {
                repTenant = c.getContractTenants().stream()
                        .filter(ct -> Boolean.TRUE.equals(ct.getIsRepresentative()))
                        .map(ContractTenant::getTenant)
                        .filter(Objects::nonNull)
                        .findFirst()
                        .orElseGet(() -> c.getContractTenants().stream()
                                .map(ContractTenant::getTenant)
                                .filter(Objects::nonNull)
                                .findFirst()
                                .orElse(null));
            }
            String repName = repTenant != null ? repTenant.getFullName() : "";
            String repPhone = repTenant != null ? repTenant.getPhone() : "";

            if (!cleanKeyword.isEmpty()) {
                String contractCode = "hd" + c.getId();
                boolean matches = contractCode.contains(cleanKeyword)
                        || (roomName != null && roomName.toLowerCase().contains(cleanKeyword))
                        || (buildingName != null && buildingName.toLowerCase().contains(cleanKeyword))
                        || (repName != null && repName.toLowerCase().contains(cleanKeyword))
                        || (repPhone != null && repPhone.toLowerCase().contains(cleanKeyword));
                if (!matches) {
                    continue;
                }
            }

            result.add(PendingBillingContractResponse.builder()
                    .contractId(c.getId())
                    .rootContractId(rootId)
                    .roomId(room != null ? room.getId() : null)
                    .roomName(roomName)
                    .buildingName(buildingName)
                    .representativeName(repName)
                    .representativePhone(repPhone)
                    .rentPrice(c.getRentPrice())
                    .paymentCycleDay(cycleDay)
                    .effectiveCycleDay(effectiveDay)
                    .startDate(c.getStartDate())
                    .endDate(c.getEndDate())
                    .billingPeriod(resolvedPeriod)
                    .build());
        }

        result.sort(Comparator
                .comparingInt((PendingBillingContractResponse item) -> item.getEffectiveCycleDay() != null
                        ? item.getEffectiveCycleDay()
                        : 99)
                .thenComparing(PendingBillingContractResponse::getContractId));

        return result;
    }

    private YearMonth parseBillingPeriodOrDefault(String billingPeriod, YearMonth fallback) {
        if (billingPeriod == null || billingPeriod.trim().isEmpty()) {
            return fallback;
        }
        try {
            return YearMonth.parse(billingPeriod.trim(), DateTimeFormatter.ofPattern("MM/yyyy"));
        } catch (Exception e) {
            return fallback;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public InvoiceResponse getInvoiceById(Long invoiceId) {
        Long landlordId = SecurityUtils.getCurrentUserId();
        Invoice invoice = invoiceRepository.findByIdAndContractLandlordId(invoiceId, landlordId)
                .orElseThrow(() -> new BaseException(ErrorCode.INVOICE_NOT_FOUND));

        return InvoiceResponse.fromEntity(invoice);
    }

    @Override
    @Transactional
    public InvoiceResponse createInvoice(CreateInvoiceRequest request) {
        Long landlordId = SecurityUtils.getCurrentUserId();
        log.info("Lập hóa đơn kỳ: {} cho hợp đồng: {} của chủ trọ: {}",
                request.getBillingPeriod(), request.getContractId(), landlordId);

        // 1. Phân giải hợp đồng (Fetch toàn bộ chi tiết phòng, tòa nhà, khách thuê và
        // dịch vụ trong 1 query duy nhất)
        Contract contract = contractRepository.findByIdAndLandlordIdWithDetails(request.getContractId(), landlordId)
                .orElseThrow(() -> new BaseException(ErrorCode.CONTRACT_NOT_FOUND));

        if (contract.getStatus() != ContractStatus.ACTIVE) {
            throw new BaseException(ErrorCode.BAD_REQUEST,
                    "Chỉ có thể lập hóa đơn cho hợp đồng đang có hiệu lực (ACTIVE)");
        }

        String billingPeriod = request.getBillingPeriod().trim();
        YearMonth targetMonth;
        try {
            targetMonth = YearMonth.parse(billingPeriod, DateTimeFormatter.ofPattern("MM/yyyy"));
        } catch (Exception e) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Kỳ cước không đúng định dạng MM/yyyy");
        }

        LocalDate periodStart = targetMonth.atDay(1);
        LocalDate periodEnd = targetMonth.atEndOfMonth();
        if (contract.getStartDate().isAfter(periodEnd)
                || contract.getEndDate().isBefore(periodStart)) {
            throw new BaseException(ErrorCode.BAD_REQUEST,
                    "Kỳ cước " + billingPeriod + " nằm ngoài thời hạn hiệu lực của hợp đồng ("
                            + contract.getStartDate() + " đến " + contract.getEndDate() + ")");
        }

        if (invoiceRepository.existsByContractRootContractIdAndBillingPeriodAndInvoiceTypeAndStatusNot(
                contract.getRootContractId(), billingPeriod, InvoiceType.MONTHLY, InvoiceStatus.CANCELLED)) {
            throw new BaseException(ErrorCode.INVOICE_ALREADY_EXISTS);
        }
        if (invoiceRepository.existsLaterMonthlyInvoice(contract.getRootContractId(), billingPeriod)) {
            throw new BaseException(ErrorCode.BAD_REQUEST,
                    "Đã có hóa đơn của kỳ cước mới hơn, không thể lập lùi về kỳ " + billingPeriod);
        }

        boolean isDraft = Boolean.TRUE.equals(request.getIsDraft());

        // Validate hạn nộp tiền
        LocalDate dueDate;
        if (!isDraft) {
            if (request.getDueDate() == null) {
                throw new BaseException(ErrorCode.BAD_REQUEST, "Vui lòng chọn hạn thanh toán cho hóa đơn chính thức");
            }
            if (request.getDueDate().isBefore(LocalDate.now())) {
                throw new BaseException(ErrorCode.BAD_REQUEST, "Hạn thanh toán không được ở quá khứ");
            }
            dueDate = request.getDueDate();
        } else {
            dueDate = request.getDueDate() != null ? request.getDueDate() : LocalDate.now().plusDays(10);
        }

        List<InvoiceItem> items = new ArrayList<>();

        // 2. Khoản mục tiền thuê phòng cố định từ hợp đồng
        items.add(InvoiceItem.builder()
                .itemType(InvoiceItemType.ROOM_RENT)
                .itemName("Tiền thuê phòng " + contract.getRoom().getName())
                .quantity(1)
                .unitPrice(contract.getRentPrice())
                .note("1 tháng")
                .build());

        List<ContractUtilityService> updatedMeterServices = new ArrayList<>();

        // 3. Xử lý danh sách khoản mục dịch vụ
        long servicesAmount = appendServiceItems(
                contract, null, request.getItems(), Collections.emptyMap(), isDraft, true, items, updatedMeterServices);
        contractUtilityServiceRepository.saveAll(updatedMeterServices);

        // 4. Các khoản phụ thu & giảm trừ phát sinh
        long adjustmentTotal = appendAdjustmentItems(null, request.getAdjustments(), items);

        long totalAmount = Math.max(0L, safeAdd(safeAdd(contract.getRentPrice(), servicesAmount), adjustmentTotal));

        String invoiceNote = (request.getNote() != null && !request.getNote().trim().isBlank())
                ? request.getNote().trim()
                : null;

        Invoice invoice = Invoice.builder()
                .contract(contract)
                .invoiceType(InvoiceType.MONTHLY)
                .billingPeriod(billingPeriod)
                .dueDate(dueDate)
                .roomPrice(contract.getRentPrice())
                .servicesAmount(servicesAmount)
                .totalAmount(totalAmount)
                .paidAmount(0L)
                .depositApplied(0L)
                .refundAmount(0L)
                .status(isDraft ? InvoiceStatus.DRAFT : InvoiceStatus.UNPAID)
                .note(invoiceNote)
                .build();

        Invoice savedInvoice = invoiceRepository.save(invoice);

        for (InvoiceItem item : items) {
            item.setInvoice(savedInvoice);
        }
        invoiceItemRepository.saveAll(items);
        savedInvoice.setItems(items);

        // Bắn thông báo phát hành hóa đơn cho khách thuê đã liên kết
        if (!isDraft) {
            notifyContractTenants(
                    contract,
                    "Hóa đơn tiền phòng kỳ " + invoice.getBillingPeriod() + " đã phát hành",
                    "Hóa đơn kỳ " + invoice.getBillingPeriod() + " với tổng số tiền " + totalAmount
                            + " VNĐ. Hạn nộp: " + invoice.getDueDate(),
                    savedInvoice.getId());
        }

        return InvoiceResponse.fromEntity(savedInvoice);
    }

    @Override
    @Transactional
    public InvoiceResponse updateInvoice(Long invoiceId, InvoiceUpdateRequest request) {
        Long landlordId = SecurityUtils.getCurrentUserId();
        log.info("Điều chỉnh hóa đơn id: {} của chủ trọ: {}", invoiceId, landlordId);

        Invoice invoice = invoiceRepository.findByIdAndContractLandlordId(invoiceId, landlordId)
                .orElseThrow(() -> new BaseException(ErrorCode.INVOICE_NOT_FOUND));

        if (invoice.getInvoiceType() == InvoiceType.TERMINATION) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Hóa đơn thanh lý hợp đồng không thể chỉnh sửa trực tiếp");
        }
        if (invoice.getStatus() == InvoiceStatus.PAID || invoice.getStatus() == InvoiceStatus.PENDING_REFUND
                || invoice.getStatus() == InvoiceStatus.REFUND) {
            throw new BaseException(ErrorCode.INVOICE_ALREADY_PAID);
        }
        if (invoice.getStatus() == InvoiceStatus.CANCELLED) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Hóa đơn đã bị hủy, không thể chỉnh sửa");
        }
        validateNoLaterMonthlyInvoice(invoice, "chỉnh sửa");

        if (request.getDueDate() != null) {
            invoice.setDueDate(request.getDueDate());
            if (invoice.getStatus() == InvoiceStatus.OVERDUE && !request.getDueDate().isBefore(LocalDate.now())) {
                invoice.setStatus(InvoiceStatus.UNPAID);
            }
        }
        if (request.getNote() != null) {
            String trimmedNote = request.getNote().trim();
            invoice.setNote(trimmedNote.isEmpty() ? null : trimmedNote);
        }

        // Lưu lại chỉ số gốc trước hóa đơn này để cho phép sửa giảm/tăng công tơ chính
        // xác
        Map<Long, Integer> preservedPrevIndexMap = new HashMap<>();
        if (invoice.getItems() != null) {
            for (InvoiceItem existingItem : invoice.getItems()) {
                if (existingItem.getContractService() != null
                        && existingItem.getContractService().getId() != null
                        && existingItem.getPreviousIndex() != null) {
                    preservedPrevIndexMap.put(
                            existingItem.getContractService().getId(),
                            existingItem.getPreviousIndex());
                }
            }
        }

        boolean isDraft = invoice.getStatus() == InvoiceStatus.DRAFT;
        List<InvoiceItem> items = new ArrayList<>();

        Contract contract = invoice.getContract();
        List<ContractUtilityService> updatedMeterServices = new ArrayList<>();

        // Tiền thuê phòng cố định
        items.add(InvoiceItem.builder()
                .invoice(invoice)
                .itemType(InvoiceItemType.ROOM_RENT)
                .itemName("Tiền thuê phòng " + contract.getRoom().getName())
                .quantity(1)
                .unitPrice(invoice.getRoomPrice())
                .note("1 tháng")
                .build());

        long servicesAmount = appendServiceItems(
                contract, invoice, request.getItems(), preservedPrevIndexMap, isDraft, true, items,
                updatedMeterServices);

        contractUtilityServiceRepository.saveAll(updatedMeterServices);

        long adjustmentTotal = appendAdjustmentItems(invoice, request.getAdjustments(), items);

        long grandTotal = Math.max(0L, safeAdd(safeAdd(invoice.getRoomPrice(), servicesAmount), adjustmentTotal));
        if (grandTotal < invoice.getPaidAmount()) {
            throw new BaseException(ErrorCode.BAD_REQUEST,
                    "Tổng tiền sau điều chỉnh (" + grandTotal + " VNĐ) không được nhỏ hơn số tiền đã thanh toán ("
                            + invoice.getPaidAmount() + " VNĐ)");
        }

        invoice.setServicesAmount(servicesAmount);
        invoice.setTotalAmount(grandTotal);

        Invoice updated = invoiceRepository.save(invoice);
        invoiceItemRepository.deleteByInvoiceId(updated.getId());
        updated.setItems(invoiceItemRepository.saveAll(items));
        if (!isDraft) {
            notifyContractTenants(
                    updated.getContract(),
                    "Hóa đơn tiền phòng kỳ " + updated.getBillingPeriod() + " đã được cập nhật",
                    "Chủ trọ vừa điều chỉnh hóa đơn #" + updated.getId() + " (kỳ " + updated.getBillingPeriod()
                            + "). Tổng tiền mới: " + updated.getTotalAmount() + " VNĐ. Hạn nộp: "
                            + updated.getDueDate(),
                    updated.getId());
        }
        return InvoiceResponse.fromEntity(updated);
    }

    @Override
    @Transactional
    public InvoiceResponse cancelInvoice(Long invoiceId, InvoiceCancelRequest request) {
        Long landlordId = SecurityUtils.getCurrentUserId();
        log.info("Hủy hóa đơn id: {} của chủ trọ: {}", invoiceId, landlordId);

        Invoice invoice = invoiceRepository.findByIdAndContractLandlordId(invoiceId, landlordId)
                .orElseThrow(() -> new BaseException(ErrorCode.INVOICE_NOT_FOUND));

        if (invoice.getInvoiceType() == InvoiceType.TERMINATION
                || invoice.getStatus() == InvoiceStatus.PENDING_REFUND
                || invoice.getStatus() == InvoiceStatus.REFUND) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Không thể hủy hóa đơn thanh lý hợp đồng");
        }
        if (invoice.getStatus() == InvoiceStatus.PAID) {
            throw new BaseException(ErrorCode.INVOICE_ALREADY_PAID);
        }
        if (invoice.getStatus() == InvoiceStatus.PARTIALLY_PAID || invoice.getPaidAmount() > 0) {
            throw new BaseException(ErrorCode.BAD_REQUEST,
                    "Hóa đơn đã thu một phần tiền, không thể hủy ngang. Vui lòng điều chỉnh hóa đơn thay vì hủy");
        }
        if (invoice.getStatus() == InvoiceStatus.CANCELLED) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Hóa đơn này đã được hủy trước đó");
        }
        validateNoLaterMonthlyInvoice(invoice, "hủy");

        boolean wasPublished = invoice.getStatus() != InvoiceStatus.DRAFT;
        invoice.setStatus(InvoiceStatus.CANCELLED);
        invoice.setCancelReason(request.getCancelReason().trim());

        // Hoàn trả chỉ số công tơ về chỉ số cũ nếu hóa đơn này là lần chốt gần nhất
        if (invoice.getItems() != null) {
            for (InvoiceItem item : invoice.getItems()) {
                if (item.getContractService() != null
                        && item.getContractService().getBillingMethod() == BillingMethod.METER_INDEX
                        && item.getPreviousIndex() != null
                        && item.getCurrentIndex() != null) {
                    ContractUtilityService cs = item.getContractService();
                    if (Objects.equals(cs.getLastIndex(), item.getCurrentIndex())) {
                        cs.setLastIndex(item.getPreviousIndex());
                        contractUtilityServiceRepository.save(cs);
                    }
                }
            }
        }

        Invoice updated = invoiceRepository.save(invoice);
        if (wasPublished) {
            notifyContractTenants(
                    updated.getContract(),
                    "Hóa đơn tiền phòng kỳ " + updated.getBillingPeriod() + " đã bị hủy",
                    "Hóa đơn #" + updated.getId() + " (kỳ " + updated.getBillingPeriod()
                            + ") đã bị hủy. Lý do: " + updated.getCancelReason(),
                    updated.getId());
        }
        return InvoiceResponse.fromEntity(updated);
    }

    private void validateNoLaterMonthlyInvoice(Invoice invoice, String action) {
        if (invoice.getBillingPeriod() != null
                && invoice.getBillingPeriod().matches("^(0[1-9]|1[0-2])/\\d{4}$")
                && invoiceRepository.existsLaterMonthlyInvoice(
                        invoice.getContract().getRootContractId(), invoice.getBillingPeriod())) {
            throw new BaseException(ErrorCode.BAD_REQUEST,
                    "Đã phát sinh hóa đơn kỳ cước mới hơn, không thể " + action
                            + " hóa đơn kỳ " + invoice.getBillingPeriod());
        }
    }

    @Override
    @Transactional
    public InvoiceResponse confirmPayment(Long invoiceId, InvoicePaymentRequest request) {
        Long landlordId = SecurityUtils.getCurrentUserId();
        log.info("Xác nhận thu tiền hóa đơn id: {} với số tiền: {}", invoiceId, request.getPaymentAmount());

        Invoice invoice = invoiceRepository.findByIdAndContractLandlordId(invoiceId, landlordId)
                .orElseThrow(() -> new BaseException(ErrorCode.INVOICE_NOT_FOUND));

        if (invoice.getStatus() == InvoiceStatus.PAID) {
            throw new BaseException(ErrorCode.INVOICE_ALREADY_PAID);
        }
        if (invoice.getStatus() == InvoiceStatus.PENDING_REFUND || invoice.getStatus() == InvoiceStatus.REFUND) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Hóa đơn hoàn tiền cọc không sử dụng luồng thu tiền");
        }
        if (invoice.getStatus() == InvoiceStatus.DRAFT) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Vui lòng ban hành hóa đơn trước khi thu tiền");
        }
        if (invoice.getStatus() == InvoiceStatus.CANCELLED) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Hóa đơn đã bị hủy, không thể thu tiền");
        }

        long currentPaid = invoice.getPaidAmount();
        long remaining = Math.max(0L, invoice.getTotalAmount() - currentPaid);

        if (request.getPaymentAmount() > remaining) {
            throw new BaseException(ErrorCode.BAD_REQUEST,
                    "Số tiền thu (" + request.getPaymentAmount() + " VNĐ) vượt quá số tiền còn nợ (" + remaining
                            + " VNĐ)");
        }

        long newTotalPaid = currentPaid + request.getPaymentAmount();

        invoice.setPaidAmount(newTotalPaid);
        if (request.getPaymentNote() != null && !request.getPaymentNote().trim().isBlank()) {
            invoice.setPaymentNote(request.getPaymentNote().trim());
        }

        if (newTotalPaid >= invoice.getTotalAmount()) {
            invoice.setStatus(InvoiceStatus.PAID);
            invoice.setPaidAt(LocalDateTime.now());
        } else {
            invoice.setStatus(InvoiceStatus.PARTIALLY_PAID);
        }

        Invoice updated = invoiceRepository.save(invoice);
        return InvoiceResponse.fromEntity(updated);
    }

    @Override
    @Transactional
    public InvoiceResponse confirmRefund(Long invoiceId, InvoiceRefundRequest request) {
        Long landlordId = SecurityUtils.getCurrentUserId();
        log.info("Xác nhận hoàn cọc cho hóa đơn thanh lý id: {} của chủ trọ: {}", invoiceId, landlordId);

        Invoice invoice = invoiceRepository.findByIdAndContractLandlordId(invoiceId, landlordId)
                .orElseThrow(() -> new BaseException(ErrorCode.INVOICE_NOT_FOUND));

        if (invoice.getStatus() != InvoiceStatus.PENDING_REFUND) {
            throw new BaseException(ErrorCode.BAD_REQUEST,
                    "Chỉ có thể xác nhận hoàn cọc cho hóa đơn đang ở trạng thái chủ còn nợ (PENDING_REFUND)");
        }

        String note = (request.getPaymentNote() != null && !request.getPaymentNote().isBlank())
                ? request.getPaymentNote().trim()
                : "Chủ trọ đã hoàn trả tiền cọc dư " + invoice.getRefundAmount() + " VNĐ";

        invoice.setStatus(InvoiceStatus.REFUND);
        invoice.setPaymentNote(note);
        invoice.setPaidAt(LocalDateTime.now());

        Invoice updated = invoiceRepository.save(invoice);

        Contract contract = updated.getContract();
        String roomName = (contract != null && contract.getRoom() != null)
                ? contract.getRoom().getName()
                : (contract != null ? "#" + contract.getId() : "");
        notifyContractTenants(
                contract,
                "Đã hoàn trả tiền cọc phòng " + roomName,
                "Chủ trọ đã xác nhận hoàn trả " + updated.getRefundAmount()
                        + " VNĐ tiền cọc dư cho hóa đơn thanh lý #" + updated.getId() + ".",
                updated.getId());

        return InvoiceResponse.fromEntity(updated);
    }

    @Override
    @Transactional
    public InvoiceResponse publishInvoice(Long invoiceId) {
        Long landlordId = SecurityUtils.getCurrentUserId();
        log.info("Chính thức ban hành hóa đơn nháp id: {} của chủ trọ: {}", invoiceId, landlordId);

        Invoice invoice = invoiceRepository.findByIdAndContractLandlordId(invoiceId, landlordId)
                .orElseThrow(() -> new BaseException(ErrorCode.INVOICE_NOT_FOUND));

        if (invoice.getStatus() != InvoiceStatus.DRAFT) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Hóa đơn này không ở trạng thái lưu nháp (DRAFT)");
        }

        // Kiểm tra xem các dịch vụ METER_INDEX đã được chốt chỉ số chưa
        if (invoice.getItems() != null) {
            for (InvoiceItem item : invoice.getItems()) {
                ContractUtilityService cs = item.getContractService();
                if (cs != null && cs.getBillingMethod() == BillingMethod.METER_INDEX) {
                    if (item.getCurrentIndex() == null || item.getPreviousIndex() == null) {
                        throw new BaseException(ErrorCode.INVALID_METER_READING,
                                "Chưa chốt chỉ số công tơ cho dịch vụ: " + item.getItemName());
                    }
                    if (item.getCurrentIndex() < item.getPreviousIndex()) {
                        throw new BaseException(ErrorCode.INVALID_METER_READING,
                                "Chỉ số mới không được nhỏ hơn chỉ số cũ cho dịch vụ: " + item.getItemName());
                    }
                }
            }
        }

        invoice.setStatus(InvoiceStatus.UNPAID);
        Invoice saved = invoiceRepository.save(invoice);

        // Bắn thông báo phát hành hóa đơn cho khách thuê đã liên kết
        notifyContractTenants(
                saved.getContract(),
                "Hóa đơn tiền phòng kỳ " + saved.getBillingPeriod() + " đã phát hành",
                "Hóa đơn kỳ " + saved.getBillingPeriod() + " với tổng số tiền " + saved.getTotalAmount()
                        + " VNĐ. Hạn nộp: " + saved.getDueDate(),
                saved.getId());

        return InvoiceResponse.fromEntity(saved);
    }

    private void notifyContractTenants(Contract contract, String title, String content, Long invoiceId) {
        if (contract == null || contract.getContractTenants() == null) {
            return;
        }
        List<Notification> notifications = new ArrayList<>();
        for (ContractTenant ct : contract.getContractTenants()) {
            Tenant tenant = ct.getTenant();
            if (tenant == null || tenant.getLinkStatus() != TenantLinkStatus.LINKED || tenant.getUser() == null) {
                continue;
            }
            User user = tenant.getUser();
            notifications.add(Notification.builder()
                    .user(user)
                    .title(title)
                    .content(content)
                    .notificationType(NotificationType.INVOICE)
                    .relatedEntityType("INVOICE")
                    .relatedEntityId(invoiceId)
                    .isRead(false)
                    .build());
        }
        notificationRepository.saveAll(notifications);
    }

    private static final List<InvoiceStatus> UNFINISHED_INVOICE_STATUSES = List.of(
            InvoiceStatus.DRAFT,
            InvoiceStatus.UNPAID,
            InvoiceStatus.PARTIALLY_PAID,
            InvoiceStatus.OVERDUE);

    @Override
    @Transactional(readOnly = true)
    public List<BlockingInvoiceItem> getUnfinishedInvoices(Long rootContractId) {
        return invoiceRepository.findByContractRootContractIdAndStatusInOrderByIdDesc(
                rootContractId, UNFINISHED_INVOICE_STATUSES).stream()
                .map(inv -> BlockingInvoiceItem.builder()
                        .id(inv.getId())
                        .billingPeriod(inv.getBillingPeriod())
                        .totalAmount(inv.getTotalAmount())
                        .paidAmount(inv.getPaidAmount())
                        .remainingAmount(Math.max(0L, inv.getTotalAmount() - inv.getPaidAmount()))
                        .status(inv.getStatus())
                        .build())
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasMonthlyInvoice(Long rootContractId, String billingPeriod) {
        return invoiceRepository.existsByContractRootContractIdAndBillingPeriodAndInvoiceTypeAndStatusNot(
                rootContractId, billingPeriod, InvoiceType.MONTHLY, InvoiceStatus.CANCELLED);
    }

    @Override
    @Transactional
    public InvoiceResponse createTerminationInvoice(Contract contract, ContractTerminateRequest request) {
        List<Invoice> unfinished = invoiceRepository.findByContractRootContractIdAndStatusInOrderByIdDesc(
                contract.getRootContractId(), UNFINISHED_INVOICE_STATUSES);
        if (!unfinished.isEmpty()) {
            throw new BaseException(ErrorCode.BAD_REQUEST,
                    "Hợp đồng vẫn còn " + unfinished.size()
                            + " hóa đơn chưa hoàn tất thanh toán/xử lý. Vui lòng hoàn tất hoặc hủy bản nháp trước khi thanh lý.");
        }

        LocalDate today = LocalDate.now();
        String billingPeriod = String.format("%02d/%d", today.getMonthValue(), today.getYear());

        List<InvoiceItem> items = new ArrayList<>();
        long servicesAmount = appendServiceItems(
                contract, null, request.getItems(), Collections.emptyMap(), false, false, items, new ArrayList<>());
        long adjustmentTotal = appendAdjustmentItems(null, request.getAdjustments(), items);

        long totalAmount = Math.max(0L, safeAdd(servicesAmount, adjustmentTotal));
        long deposit = contract.getDepositAmount();
        long paidAmount = Math.min(deposit, totalAmount);
        long refundAmount = Math.max(0L, deposit - totalAmount);

        InvoiceStatus invoiceStatus;
        LocalDateTime paidAt = null;
        String invoiceNote = (request.getNote() != null && !request.getNote().isBlank()) ? request.getNote().trim()
                : null;
        String paymentNote = null;

        if (deposit > totalAmount) {
            if (Boolean.TRUE.equals(request.getAlreadyRefunded())) {
                invoiceStatus = InvoiceStatus.REFUND;
                paidAt = LocalDateTime.now();
                paymentNote = "Chủ trọ đã hoàn trả tiền cọc dư " + refundAmount + " VNĐ lúc thanh lý";
            } else {
                invoiceStatus = InvoiceStatus.PENDING_REFUND;
            }
        } else if (deposit == totalAmount) {
            invoiceStatus = InvoiceStatus.PAID;
            paidAt = LocalDateTime.now();
            paymentNote = "Đã khấu trừ vừa đủ từ tiền cọc khi thanh lý hợp đồng";
        } else {
            invoiceStatus = deposit > 0 ? InvoiceStatus.PARTIALLY_PAID : InvoiceStatus.UNPAID;
        }

        Invoice terminationInvoice = Invoice.builder()
                .contract(contract)
                .invoiceType(InvoiceType.TERMINATION)
                .billingPeriod(billingPeriod)
                .dueDate(today)
                .roomPrice(0L)
                .servicesAmount(servicesAmount)
                .totalAmount(totalAmount)
                .paidAmount(paidAmount)
                .depositApplied(deposit)
                .refundAmount(refundAmount)
                .status(invoiceStatus)
                .paidAt(paidAt)
                .paymentNote(paymentNote)
                .note(invoiceNote)
                .build();

        Invoice savedInvoice = invoiceRepository.save(terminationInvoice);
        for (InvoiceItem item : items) {
            item.setInvoice(savedInvoice);
        }
        invoiceItemRepository.saveAll(items);
        savedInvoice.setItems(items);

        return InvoiceResponse.fromEntity(savedInvoice);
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
        Page<Invoice> invoices = invoiceRepository.filterTenantInvoices(userId, safeFilter.getStatus(), bp, kw,
                pageable);
        Page<InvoiceResponse> dtoPage = invoices.map(InvoiceResponse::fromEntity);
        return PageResponse.from(dtoPage);
    }

    @Override
    @Transactional
    public void confirmTransferred(Long invoiceId) {
        Long userId = SecurityUtils.getCurrentUserId();
        Invoice invoice = invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new BaseException(ErrorCode.NOT_FOUND, "Không tìm thấy hóa đơn"));

        Contract contract = invoice.getContract();
        boolean isParticipant = contract != null
                && contract.getContractTenants() != null
                && contract.getContractTenants().stream()
                        .anyMatch(ct -> ct.getTenant() != null
                                && ct.getTenant().getLinkStatus() == TenantLinkStatus.LINKED
                                && ct.getTenant().getUser() != null
                                && userId.equals(ct.getTenant().getUser().getId()));
        if (!isParticipant) {
            throw new BaseException(ErrorCode.FORBIDDEN, "Bạn không có quyền thao tác trên hóa đơn này");
        }

        if (invoice.getStatus() == InvoiceStatus.PAID) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Hóa đơn này đã được xác nhận thanh toán rồi");
        }
        if (invoice.getStatus() == InvoiceStatus.PENDING_REFUND || invoice.getStatus() == InvoiceStatus.REFUND
                || invoice.getStatus() == InvoiceStatus.DRAFT || invoice.getStatus() == InvoiceStatus.CANCELLED) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Trạng thái hóa đơn hiện tại không hỗ trợ báo chuyển khoản");
        }

        User landlord = contract.getLandlord();
        if (landlord != null) {
            String roomName = contract.getRoom() != null && contract.getRoom().getName() != null
                    ? contract.getRoom().getName()
                    : "phòng #" + contract.getId();
            long remaining = Math.max(0L, invoice.getTotalAmount() - invoice.getPaidAmount());
            notificationRepository.save(Notification.builder()
                    .user(landlord)
                    .title("Khách thuê báo đã chuyển khoản hóa đơn #" + invoice.getId())
                    .content("Khách thuê tại " + roomName + " đã báo chuyển khoản cho hóa đơn kỳ "
                            + invoice.getBillingPeriod() + " (số tiền cần thu: " + remaining
                            + " VNĐ). Vui lòng kiểm tra tài khoản và xác nhận thu tiền.")
                    .notificationType(NotificationType.INVOICE)
                    .relatedEntityType("INVOICE")
                    .relatedEntityId(invoice.getId())
                    .isRead(false)
                    .build());
        }

        log.info("Người thuê userId={} xác nhận đã chuyển khoản cho hóa đơn {}", userId, invoiceId);
    }

    /**
     * Tính toán và bổ sung các khoản mục dịch vụ theo từng phương thức tính phí của
     * hợp đồng.
     */
    private long appendServiceItems(Contract contract,
            Invoice invoice,
            List<InvoiceItemRequest> itemRequests,
            Map<Long, Integer> preservedPrevIndexMap,
            boolean isDraft,
            boolean updateLastIndex,
            List<InvoiceItem> items,
            List<ContractUtilityService> updatedMeterServices) {
        if (itemRequests == null || itemRequests.isEmpty()) {
            return 0L;
        }

        List<ContractUtilityService> contractServices = contractUtilityServiceRepository.findByContractId(contract.getId());
        Map<Long, ContractUtilityService> contractServiceMap = contractServices.stream()
                .filter(s -> s.getId() != null)
                .collect(Collectors.toMap(ContractUtilityService::getId, Function.identity(), (a, b) -> a));

        Set<Long> seenCsIds = new HashSet<>();
        long servicesAmount = 0L;

        for (InvoiceItemRequest itemReq : itemRequests) {
            if (!seenCsIds.add(itemReq.getContractServiceId())) {
                throw new BaseException(ErrorCode.BAD_REQUEST,
                        "Dịch vụ tiện ích (id=" + itemReq.getContractServiceId() + ") bị trùng lặp trong hóa đơn");
            }
            ContractUtilityService cs = contractServiceMap.get(itemReq.getContractServiceId());
            if (cs == null) {
                throw new BaseException(ErrorCode.BAD_REQUEST,
                        "Dịch vụ tiện ích (id=" + itemReq.getContractServiceId() + ") không thuộc về hợp đồng này");
            }

            long price = cs.getAppliedUnitPrice();
            int qty = 0;
            Integer pIdx = null;
            Integer cIdx = null;
            String note = cs.getUnit();
            BillingMethod method = cs.getBillingMethod();

            if (method == BillingMethod.METER_INDEX) {
                pIdx = preservedPrevIndexMap.getOrDefault(cs.getId(), cs.getLastIndex());
                cIdx = itemReq.getCurrentIndex();

                if (cIdx != null) {
                    if (cIdx < pIdx) {
                        throw new BaseException(ErrorCode.INVALID_METER_READING,
                                "Chỉ số mới (" + cIdx + ") không được nhỏ hơn chỉ số cũ (" + pIdx
                                        + ") cho dịch vụ: " + cs.getServiceName());
                    }
                    qty = cIdx - pIdx;
                    if (updateLastIndex && !Objects.equals(cs.getLastIndex(), cIdx)) {
                        cs.setLastIndex(cIdx);
                        updatedMeterServices.add(cs);
                    }
                    note = qty + " " + cs.getUnit() + " (Từ số " + pIdx + " đến " + cIdx + ")";
                } else {
                    if (!isDraft) {
                        throw new BaseException(ErrorCode.INVALID_METER_READING,
                                "Vui lòng nhập chỉ số mới cho dịch vụ: " + cs.getServiceName());
                    }
                    qty = 0;
                    cIdx = null;
                    note = "Chưa chốt số mới (số cũ: " + pIdx + ")";
                    if (updateLastIndex && preservedPrevIndexMap.containsKey(cs.getId())
                            && !Objects.equals(cs.getLastIndex(), pIdx)) {
                        cs.setLastIndex(pIdx);
                        updatedMeterServices.add(cs);
                    }
                }
            } else if (method == BillingMethod.FIXED_PER_PERSON) {
                if (itemReq.getQuantity() != null) {
                    qty = itemReq.getQuantity();
                } else {
                    long stayingCount = contractTenantRepository.countByContractIdAndIsResidentTrue(contract.getId());
                    qty = stayingCount > 0 ? (int) stayingCount : 1;
                }
                note = qty + " người";
            } else if (method == BillingMethod.FIXED_PER_UNIT) {
                qty = itemReq.getQuantity() != null ? itemReq.getQuantity() : 0;
                note = qty + " " + cs.getUnit();
            } else {
                qty = 1;
                note = "Cố định / phòng";
            }

            long amount = safeMultiply(qty, price);
            servicesAmount = safeAdd(servicesAmount, amount);

            items.add(InvoiceItem.builder()
                    .invoice(invoice)
                    .contractService(cs)
                    .itemType(InvoiceItemType.SERVICE)
                    .itemName(cs.getServiceName())
                    .previousIndex(pIdx)
                    .currentIndex(cIdx)
                    .quantity(qty)
                    .unitPrice(price)
                    .note(note)
                    .build());
        }

        return servicesAmount;
    }

    /**
     * Tính tổng cộng/trừ và bổ sung các khoản mục phụ thu hoặc giảm trừ phát sinh.
     */
    private long appendAdjustmentItems(Invoice invoice,
            List<InvoiceAdjustmentRequest> adjustments,
            List<InvoiceItem> items) {
        if (adjustments == null || adjustments.isEmpty()) {
            return 0L;
        }
        long adjustmentTotal = 0L;
        for (InvoiceAdjustmentRequest adjReq : adjustments) {
            InvoiceItemType itemType = (adjReq.getType() == AdjustmentType.DISCOUNT)
                    ? InvoiceItemType.DISCOUNT
                    : InvoiceItemType.SURCHARGE;

            long rawUnitPrice = adjReq.getUnitPrice() != null ? adjReq.getUnitPrice() : 0L;
            int qty;
            long unitPrice;
            if (rawUnitPrice > 0) {
                qty = (adjReq.getQuantity() != null && adjReq.getQuantity() > 0)
                        ? adjReq.getQuantity()
                        : 1;
                unitPrice = rawUnitPrice;
            } else {
                qty = 1;
                unitPrice = adjReq.getAmount() != null ? adjReq.getAmount() : 0L;
            }
            long amount = safeMultiply(qty, unitPrice);

            if (itemType == InvoiceItemType.DISCOUNT) {
                adjustmentTotal = safeSubtract(adjustmentTotal, amount);
            } else {
                adjustmentTotal = safeAdd(adjustmentTotal, amount);
            }

            items.add(InvoiceItem.builder()
                    .invoice(invoice)
                    .contractService(null)
                    .itemType(itemType)
                    .itemName(adjReq.getReason().trim())
                    .quantity(qty)
                    .unitPrice(unitPrice)
                    .note(adjReq.getNote())
                    .build());
        }
        return adjustmentTotal;
    }

    private long safeMultiply(long a, long b) {
        try {
            return Math.multiplyExact(a, b);
        } catch (ArithmeticException ex) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Giá trị tính toán tiền vượt quá giới hạn cho phép");
        }
    }

    private long safeAdd(long a, long b) {
        try {
            return Math.addExact(a, b);
        } catch (ArithmeticException ex) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Tổng tiền hóa đơn vượt quá giới hạn cho phép");
        }
    }

    private long safeSubtract(long a, long b) {
        try {
            return Math.subtractExact(a, b);
        } catch (ArithmeticException ex) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Tổng tiền điều chỉnh vượt quá giới hạn cho phép");
        }
    }
}
