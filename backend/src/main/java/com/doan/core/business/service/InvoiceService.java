package com.doan.core.business.service;

import com.doan.core.business.dto.contract.BlockingInvoiceItem;
import com.doan.core.business.dto.contract.BlockingInvoiceItem;
import com.doan.core.business.dto.contract.ContractTerminateRequest;
import com.doan.core.business.dto.invoice.*;
import com.doan.core.business.entity.Contract;
import com.doan.core.common.data.PageResponse;

import java.util.List;

public interface InvoiceService {

    PageResponse<InvoiceResponse> getInvoices(InvoiceFilterRequest filter);

    List<PendingBillingContractResponse> getPendingBillingContracts(String billingPeriod, String keyword);

    InvoiceResponse getInvoiceById(Long invoiceId);

    InvoiceResponse createInvoice(CreateInvoiceRequest request);

    InvoiceResponse updateInvoice(Long invoiceId, InvoiceUpdateRequest request);

    InvoiceResponse cancelInvoice(Long invoiceId, InvoiceCancelRequest request);

    InvoiceResponse confirmPayment(Long invoiceId, InvoicePaymentRequest request);

    InvoiceResponse confirmRefund(Long invoiceId, InvoiceRefundRequest request);

    InvoiceResponse publishInvoice(Long invoiceId);

    PageResponse<InvoiceResponse> getMyInvoices(TenantInvoiceFilterRequest filter);

    void confirmTransferred(Long invoiceId);

    InvoiceResponse createTerminationInvoice(Contract contract, ContractTerminateRequest request);

    List<BlockingInvoiceItem> getUnfinishedInvoices(Long rootContractId);

    boolean hasMonthlyInvoice(Long rootContractId, String billingPeriod);
}
