package com.doan.core.business.service;

import com.doan.core.business.dto.contract.*;
import com.doan.core.business.dto.invoice.InvoiceResponse;
import com.doan.core.business.dto.tenant.TenantRejectRoomLinkRequest;
import com.doan.core.business.dto.tenant.TenantRoomInvitationResponse;
import com.doan.core.common.data.PageResponse;

import java.util.List;

public interface ContractService {

    PageResponse<ContractResponse> getContracts(ContractFilterRequest filter);

    ContractResponse getContractById(Long contractId);

    List<ContractResponse> getContractHistory(Long contractId);

    ContractResponse createContract(ContractCreateRequest request);

    ContractResponse amendContract(Long contractId, ContractAmendRequest request);

    TerminationPreviewResponse getTerminationPreview(Long contractId);

    InvoiceResponse terminateContract(Long contractId, ContractTerminateRequest request);

    TenantRoomInvitationResponse getPendingRoomInvitation();

    void acceptRoomLink(Long invitationId);

    void rejectRoomLink(Long invitationId, TenantRejectRoomLinkRequest request);

    PageResponse<TenantContractResponse> getMyContracts(TenantContractFilterRequest filter);

    List<TenantContractResponse> getMyContractHistory(Long contractId);
}
