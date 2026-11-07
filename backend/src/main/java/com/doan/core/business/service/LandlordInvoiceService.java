package com.doan.core.business.service;

import com.doan.core.business.dto.landlord.invoice.*;
import com.doan.core.common.data.PageResponse;

public interface LandlordInvoiceService {

    PageResponse<InvoiceResponse> getInvoices(InvoiceFilterRequest filter);

    InvoiceResponse getInvoiceById(Long invoiceId);

    InvoiceResponse createInvoice(CreateInvoiceRequest request);

    InvoiceResponse updateInvoice(Long invoiceId, InvoiceUpdateRequest request);

    InvoiceResponse cancelInvoice(Long invoiceId, InvoiceCancelRequest request);

    InvoiceResponse confirmPayment(Long invoiceId, InvoicePaymentRequest request);

    InvoiceResponse publishInvoice(Long invoiceId);
}
