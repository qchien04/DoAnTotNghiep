package com.doan.core.business.service;

import com.doan.core.business.dto.landlord.dashboard.LandlordDashboardFilterRequest;
import com.doan.core.business.dto.landlord.dashboard.LandlordDashboardResponse;

public interface LandlordDashboardService {

    LandlordDashboardResponse getDashboardStats(LandlordDashboardFilterRequest filter);
}
