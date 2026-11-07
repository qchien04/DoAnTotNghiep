package com.doan.core.business.service;

import com.doan.core.business.dto.landlord.invoice.InvoiceResponse;
import com.doan.core.business.dto.tenant.TenantContractFilterRequest;
import com.doan.core.business.dto.tenant.TenantContractHistoryResponse;
import com.doan.core.business.dto.tenant.TenantInvoiceFilterRequest;
import com.doan.core.business.dto.tenant.TenantRejectRoomLinkRequest;
import com.doan.core.business.dto.tenant.TenantRoomResponse;
import com.doan.core.common.data.PageResponse;

public interface TenantRoomService {

    // UC 16: Lấy thông tin phòng trọ đang ở và hợp đồng
    TenantRoomResponse getMyRoomDetails();

    // UC 16: Tiếp nhận & Chấp nhận liên kết phòng trọ từ chủ trọ
    void acceptRoomLink(Long invitationId);

    // UC 16: Từ chối lời mời liên kết phòng
    void rejectRoomLink(Long invitationId, TenantRejectRoomLinkRequest request);

    // UC 17: Xem danh sách các hóa đơn tiền phòng hàng tháng
    PageResponse<InvoiceResponse> getMyInvoices(TenantInvoiceFilterRequest filter);

    // UC 17: Người thuê xác nhận đã chuyển khoản
    void confirmTransferred(Long invoiceId);

    // Quản lý hợp đồng: Xem danh sách hợp đồng hiện tại và lịch sử hợp đồng trước đó
    PageResponse<TenantContractHistoryResponse> getMyContracts(TenantContractFilterRequest filter);
}
