package com.doan.core.business.dto.dashboard;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminAnalyticsResponse {

    private long totalUsers;
    private long newUsersThisMonth;
    private long totalLandlords;
    private long totalTenants;
    private long totalBuildings;
    private long newBuildingsThisMonth;
    private long totalRoommatePosts;
    private long newPostsThisMonth;
    private double successfulMatchRate;
    private long successfulGroupsCount;
    private List<TopAreaDemand> topAreas;
    private List<MonthlyGrowthPoint> monthlyGrowthTrend;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TopAreaDemand {
        private String district;
        private String city;
        private long postCount;
        private int percentage;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MonthlyGrowthPoint {
        private String month;
        private long users;
        private long posts;
        private long successfulMatches;
    }
}
