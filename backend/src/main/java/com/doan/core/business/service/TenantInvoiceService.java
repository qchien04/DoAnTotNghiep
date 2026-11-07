package com.doan.core.business.service;

import com.doan.core.business.dto.landlord.invoice.InvoiceResponse;
import com.doan.core.business.dto.tenant.TenantInvoiceFilterRequest;
import com.doan.core.common.data.PageResponse;

public interface TenantInvoiceService {

    // UC 17: Xem danh sách các hóa đơn tiền phòng hàng tháng
    PageResponse<InvoiceResponse> getMyInvoices(TenantInvoiceFilterRequest filter);

    // UC 17: Người thuê xác nhận đã chuyển khoản thanh toán
    void confirmTransferred(Long invoiceId);
}
