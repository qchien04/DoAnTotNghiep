package com.doan.core.business.service.impl;

import com.doan.core.business.dto.landlord.invoice.InvoiceResponse;
import com.doan.core.business.dto.tenant.TenantInvoiceFilterRequest;
import com.doan.core.business.entity.Invoice;
import com.doan.core.business.enums.InvoiceStatus;
import com.doan.core.business.repository.InvoiceRepository;
import com.doan.core.business.service.TenantInvoiceService;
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

@Slf4j
@Service
@RequiredArgsConstructor
public class TenantInvoiceServiceImpl implements TenantInvoiceService {

    private final InvoiceRepository invoiceRepository;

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
    @Transactional
    public void confirmTransferred(Long invoiceId) {
        Long userId = SecurityUtils.getCurrentUserId();
        Invoice invoice = invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new BaseException(ErrorCode.NOT_FOUND, "Không tìm thấy hóa đơn"));

        if (invoice.getStatus() == InvoiceStatus.PAID) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Hóa đơn này đã được xác nhận thanh toán rồi");
        }

        log.info("Người thuê userId={} xác nhận đã chuyển khoản cho hóa đơn {}", userId, invoiceId);
    }
}
