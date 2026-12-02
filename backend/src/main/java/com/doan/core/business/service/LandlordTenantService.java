package com.doan.core.business.service;

import com.doan.core.business.dto.landlord.tenant.LandlordTenantFilterRequest;
import com.doan.core.business.dto.landlord.tenant.LinkableUserResponse;
import com.doan.core.business.dto.landlord.tenant.TenantLinkInviteRequest;
import com.doan.core.business.dto.landlord.tenant.TenantRequest;
import com.doan.core.business.dto.landlord.tenant.TenantResponse;
import com.doan.core.common.data.PageResponse;
import java.util.List;

public interface LandlordTenantService {

    PageResponse<TenantResponse> searchTenants(LandlordTenantFilterRequest filter);

    TenantResponse getTenantById(Long tenantId);

    List<TenantResponse.TenantContractSummaryResponse> getTenantContracts(Long tenantId);

    TenantResponse addTenant(TenantRequest request);

    TenantResponse updateTenant(Long tenantId, TenantRequest request);

    void deleteTenant(Long tenantId);

    void removeTenantFromContract(Long tenantId);

    void removeTenantFromContract(Long tenantId, Long contractId);

    void addTenantToContract(Long tenantId, Long contractId);

    void removeTenant(Long tenantId);

    PageResponse<LinkableUserResponse> searchLinkableUsers(String keyword, int page, int size);

    void inviteUserLink(Long tenantId, TenantLinkInviteRequest request);

    void cancelInvitation(Long tenantId);
}
