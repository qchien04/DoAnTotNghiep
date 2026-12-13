package com.doan.core.business.service;

import com.doan.core.business.dto.dashboard.AdminAnalyticsResponse;
import com.doan.core.business.dto.dashboard.LandlordDashboardFilterRequest;
import com.doan.core.business.dto.dashboard.LandlordDashboardResponse;

public interface DashboardService {

    LandlordDashboardResponse getDashboardStats(LandlordDashboardFilterRequest filter);

    AdminAnalyticsResponse getAdminAnalytics();
}
