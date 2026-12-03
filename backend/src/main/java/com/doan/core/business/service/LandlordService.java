package com.doan.core.business.service;

import com.doan.core.business.dto.user.PublicLandlordResponse;
import com.doan.core.common.data.PageResponse;

public interface LandlordService {

    PageResponse<PublicLandlordResponse> searchLandlords(String keyword, Boolean verifiedOnly, int page, int size);

    PublicLandlordResponse getLandlordProfile(Long id);
}
