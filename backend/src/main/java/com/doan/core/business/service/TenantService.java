package com.doan.core.business.service;

import com.doan.core.business.dto.contract.ContractResponse;
import com.doan.core.business.dto.tenant.LandlordTenantFilterRequest;
import com.doan.core.business.dto.user.LinkableUserResponse;
import com.doan.core.business.dto.tenant.TenantLinkInviteRequest;
import com.doan.core.business.dto.tenant.TenantRejectRoomLinkRequest;
import com.doan.core.business.dto.tenant.TenantRequest;
import com.doan.core.business.dto.tenant.TenantResponse;
import com.doan.core.business.dto.tenant.TenantRoomInvitationResponse;
import com.doan.core.common.data.PageResponse;

import java.util.List;

public interface TenantService {

    PageResponse<TenantResponse> searchTenants(LandlordTenantFilterRequest filter);

    TenantResponse getTenantById(Long tenantId);

    List<ContractResponse> getTenantContracts(Long tenantId);

    TenantResponse addTenant(TenantRequest request);

    TenantResponse updateTenant(Long tenantId, TenantRequest request);

    void deleteTenant(Long tenantId);

    void removeTenantFromContract(Long tenantId, Long contractId);

    void addTenantToContract(Long tenantId, Long contractId);

    PageResponse<LinkableUserResponse> searchLinkableUsers(String keyword, int page, int size);

    void inviteUserLink(Long tenantId, TenantLinkInviteRequest request);

    void cancelInvitation(Long tenantId);

    TenantRoomInvitationResponse getPendingRoomInvitation();

    void acceptRoomLink(Long invitationId);

    void rejectRoomLink(Long invitationId, TenantRejectRoomLinkRequest request);
}
