package com.doan.core.business.service.helper;

import com.doan.core.business.dto.invoice.CreateInvoiceRequest;
import com.doan.core.business.entity.Contract;
import com.doan.core.business.entity.ContractService;
import com.doan.core.business.entity.Invoice;
import com.doan.core.business.entity.InvoiceItem;
import com.doan.core.business.enums.AdjustmentType;
import com.doan.core.business.enums.BillingMethod;
import com.doan.core.business.enums.InvoiceItemType;
import com.doan.core.business.repository.ContractServiceRepository;
import com.doan.core.business.repository.ContractTenantRepository;
import com.doan.core.common.exception.BaseException;
import com.doan.core.common.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Helper dùng chung logic tính tiền dịch vụ và phụ thu/giảm trừ cho hóa đơn định kỳ và hóa đơn thanh lý.
 */
@Component
@RequiredArgsConstructor
public class InvoiceCalculationHelper {

    private final ContractServiceRepository contractServiceRepository;
    private final ContractTenantRepository contractTenantRepository;

    public long appendServiceItems(Contract contract,
                                   Invoice invoice,
                                   List<CreateInvoiceRequest.InvoiceItemRequest> itemRequests,
                                   Map<Long, Integer> preservedPrevIndexMap,
                                   boolean isDraft,
                                   boolean updateLastIndex,
                                   List<InvoiceItem> items,
                                   List<ContractService> updatedMeterServices) {
        if (itemRequests == null || itemRequests.isEmpty()) {
            return 0L;
        }

        List<ContractService> contractServices = contractServiceRepository.findByContractId(contract.getId());
        Map<Long, ContractService> contractServiceMap = contractServices.stream()
                .filter(s -> s.getId() != null)
                .collect(Collectors.toMap(ContractService::getId, Function.identity(), (a, b) -> a));

        Set<Long> seenCsIds = new HashSet<>();
        long servicesAmount = 0L;

        for (CreateInvoiceRequest.InvoiceItemRequest itemReq : itemRequests) {
            if (itemReq.getContractServiceId() == null) {
                throw new BaseException(ErrorCode.BAD_REQUEST, "Vui lòng chọn dịch vụ hợp đồng");
            }
            if (!seenCsIds.add(itemReq.getContractServiceId())) {
                throw new BaseException(ErrorCode.BAD_REQUEST,
                        "Dịch vụ tiện ích (id=" + itemReq.getContractServiceId() + ") bị trùng lặp trong hóa đơn");
            }
            ContractService cs = contractServiceMap.get(itemReq.getContractServiceId());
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
                    if (updateLastIndex && preservedPrevIndexMap.containsKey(cs.getId()) && !Objects.equals(cs.getLastIndex(), pIdx)) {
                        cs.setLastIndex(pIdx);
                        updatedMeterServices.add(cs);
                    }
                }
            } else if (method == BillingMethod.FIXED_PER_PERSON) {
                long stayingCount = contractTenantRepository.countByContractIdAndIsResidentTrue(contract.getId());
                int defaultOccupancy = stayingCount > 0 ? (int) stayingCount : 1;
                qty = (itemReq.getQuantity() != null && itemReq.getQuantity() > 0)
                        ? itemReq.getQuantity()
                        : defaultOccupancy;
                note = qty + " người";
            } else if (method == BillingMethod.FIXED_PER_UNIT) {
                qty = itemReq.getQuantity() != null ? itemReq.getQuantity() : 0;
                note = qty + " " + cs.getUnit();
            } else {
                qty = 1;
                note = "Cố định / phòng";
            }

            long amount = (long) qty * price;
            servicesAmount += amount;

            items.add(InvoiceItem.builder()
                    .invoice(invoice)
                    .contractService(cs)
                    .itemType(InvoiceItemType.SERVICE)
                    .itemName(cs.getServiceName())
                    .previousIndex(pIdx)
                    .currentIndex(cIdx)
                    .quantity(qty)
                    .unitPrice(price)
                    .amount(amount)
                    .note(note)
                    .build());
        }

        return servicesAmount;
    }

    public long appendAdjustmentItems(Invoice invoice,
                                      List<CreateInvoiceRequest.InvoiceAdjustmentRequest> adjustments,
                                      List<InvoiceItem> items) {
        if (adjustments == null || adjustments.isEmpty()) {
            return 0L;
        }
        long adjustmentTotal = 0L;
        for (CreateInvoiceRequest.InvoiceAdjustmentRequest adjReq : adjustments) {
            InvoiceItemType itemType = (adjReq.getType() == AdjustmentType.DISCOUNT)
                    ? InvoiceItemType.DISCOUNT
                    : InvoiceItemType.SURCHARGE;

            int qty = (adjReq.getQuantity() != null && adjReq.getQuantity() > 0)
                    ? adjReq.getQuantity()
                    : 1;
            long unitPrice = adjReq.getUnitPrice() != null ? adjReq.getUnitPrice() : 0L;
            long amount = unitPrice > 0
                    ? (long) qty * unitPrice
                    : (adjReq.getAmount() != null ? adjReq.getAmount() : 0L);

            if (itemType == InvoiceItemType.DISCOUNT) {
                adjustmentTotal -= amount;
            } else {
                adjustmentTotal += amount;
            }

            items.add(InvoiceItem.builder()
                    .invoice(invoice)
                    .contractService(null)
                    .itemType(itemType)
                    .itemName(adjReq.getReason().trim())
                    .quantity(qty)
                    .unitPrice(unitPrice)
                    .amount(amount)
                    .note(adjReq.getNote())
                    .build());
        }
        return adjustmentTotal;
    }
}
