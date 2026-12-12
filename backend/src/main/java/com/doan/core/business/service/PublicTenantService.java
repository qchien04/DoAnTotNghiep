package com.doan.core.business.service;

import com.doan.core.business.dto.user.PublicTenantResponse;

public interface PublicTenantService {
    PublicTenantResponse getTenantProfile(Long id);
}
