package com.doan.core.business.dto.roommate;

import com.doan.core.business.dto.user.UserSummary;
import com.doan.core.business.entity.Building;
import com.doan.core.business.entity.Room;
import com.doan.core.business.enums.GenderPreference;
import com.doan.core.business.enums.RoommateApplicationStatus;
import com.doan.core.business.enums.RoommatePostStatus;
import com.doan.core.business.enums.RoommatePostType;
import com.doan.core.common.constant.VietnamLocationConstants;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class RoommatePostResponse {

    private Long id;
    private String title;
    private String description;
    private RoommatePostType postType;

    private UserSummary author;
    private PostRoomInfo room; // Nullable nếu bài đăng tìm quanh khu vực bản đồ

    private String areaName;
    private String district;
    private String city;

    private BigDecimal sharePrice;
    private BigDecimal totalRoomPrice;
    private Integer neededRoommates;
    private Integer currentRoommates;

    private Double latitude;
    private Double longitude;
    private Double radiusKm;

    private GenderPreference genderPreference;
    private Boolean isNoSmoking;
    private Boolean isPetFriendly;
    private RoommatePostStatus status;
    private Boolean isAutoApprove;
    private List<String> amenities;
    private List<PostServiceDto> services;
    private List<String> imageUrls;
    private LocalDateTime expiresAt;
    private LocalDateTime createdAt;

    private RoommateApplicationStatus currentUserApplicationStatus;
    private Boolean isMember;
    private String rejectReason;
    private List<RoommateMemberDto> members;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class PostRoomInfo {
        private Long id;
        private String name;
        private String buildingName;
        private Integer floor;
        private BigDecimal area;
        private Long listedPrice;
        private Integer provinceId;
        private Integer wardId;
        private String addressDetail;
        private String fullAddress;

        public static PostRoomInfo fromEntity(Room room) {
            if (room == null) {
                return null;
            }
            Building building = room.getBuilding();
            Integer provId = room.getProvinceId() != null
                    ? room.getProvinceId()
                    : (building != null ? building.getProvinceId() : null);
            Integer wrdId = room.getWardId() != null
                    ? room.getWardId()
                    : (building != null ? building.getWardId() : null);
            String addr = room.getAddressDetail() != null
                    ? room.getAddressDetail()
                    : (building != null ? building.getAddressDetail() : null);

            return PostRoomInfo.builder()
                    .id(room.getId())
                    .name(room.getName())
                    .buildingName(building != null ? building.getName() : null)
                    .floor(room.getFloor())
                    .area(room.getArea())
                    .listedPrice(room.getListedPrice())
                    .provinceId(provId)
                    .wardId(wrdId)
                    .addressDetail(addr)
                    .fullAddress(VietnamLocationConstants.formatAddress(addr, wrdId, provId))
                    .build();
        }
    }
}
