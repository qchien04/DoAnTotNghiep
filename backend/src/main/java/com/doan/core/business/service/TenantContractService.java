package com.doan.core.business.service;

import com.doan.core.business.dto.tenant.TenantContractFilterRequest;
import com.doan.core.business.dto.tenant.TenantContractResponse;
import com.doan.core.business.dto.tenant.TenantRejectRoomLinkRequest;
import com.doan.core.business.dto.tenant.TenantRoomInvitationResponse;
import com.doan.core.common.data.PageResponse;

import java.util.List;

public interface TenantContractService {

    // UC 16: Kiểm tra lời mời liên kết phòng trọ đang chờ phản hồi
    TenantRoomInvitationResponse getPendingRoomInvitation();

    // UC 16: Tiếp nhận & Chấp nhận liên kết phòng trọ từ chủ trọ
    void acceptRoomLink(Long invitationId);

    // UC 16: Từ chối lời mời liên kết phòng
    void rejectRoomLink(Long invitationId, TenantRejectRoomLinkRequest request);

    // UC 16: Tra cứu danh sách hợp đồng thuê phòng của người thuê (ACTIVE, SUPERSEDED, TERMINATED)
    PageResponse<TenantContractResponse> getMyContracts(TenantContractFilterRequest filter);

    // Xem lịch sử các phiên bản hợp đồng (công khai minh bạch)
    List<TenantContractResponse> getMyContractHistory(Long contractId);
}
