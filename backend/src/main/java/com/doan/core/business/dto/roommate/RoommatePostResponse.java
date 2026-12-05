package com.doan.core.business.dto.roommate;

import com.doan.core.business.dto.user.UserSummary;
import com.doan.core.business.entity.Building;
import com.doan.core.business.entity.Room;
import com.doan.core.business.entity.RoomImage;
import com.doan.core.business.entity.RoommatePost;
import com.doan.core.business.entity.RoommatePostImage;
import com.doan.core.business.enums.GenderPreference;
import com.doan.core.business.enums.RoommateApplicationStatus;
import com.doan.core.business.enums.RoommatePostStatus;
import com.doan.core.business.enums.RoommatePostType;
import com.doan.core.common.constant.RoomAmenityConstants;
import com.doan.core.common.constant.VietnamLocationConstants;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.*;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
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

    private static final ObjectMapper SERVICE_OBJECT_MAPPER = new ObjectMapper();

    public static RoommatePostResponse fromEntity(RoommatePost post) {
        if (post == null) {
            return null;
        }
        List<PostServiceDto> services = parseServices(post);
        Room room = post.getRoom();
        List<String> imageUrls = resolveImages(post, room);
        List<String> amenities = room != null
                ? RoomAmenityConstants.decode(room.getAmenitiesMask() != null ? room.getAmenitiesMask() : 0)
                : List.of();
        Double lat = resolveCoordinate(post.getLatitude(), room != null ? room.getLatitude() : null,
                room != null && room.getBuilding() != null ? room.getBuilding().getLatitude() : null);
        Double lng = resolveCoordinate(post.getLongitude(), room != null ? room.getLongitude() : null,
                room != null && room.getBuilding() != null ? room.getBuilding().getLongitude() : null);

        RoommatePostType resolvedType = post.getPostType() != null
                ? post.getPostType()
                : (room != null ? RoommatePostType.HAS_ROOM : RoommatePostType.SEARCHING_ROOM);

        return RoommatePostResponse.builder()
                .id(post.getId())
                .title(post.getTitle())
                .description(post.getDescription())
                .postType(resolvedType)
                .author(UserSummary.publicProfile(post.getAuthor()))
                .room(PostRoomInfo.fromEntity(room))
                .areaName(post.getAreaName())
                .district(post.getDistrict())
                .city(post.getCity())
                .sharePrice(post.getSharePrice())
                .totalRoomPrice(post.getTotalRoomPrice())
                .neededRoommates(post.getNeededRoommates())
                .currentRoommates(post.getCurrentRoommates())
                .latitude(lat)
                .longitude(lng)
                .radiusKm(post.getRadiusKm())
                .genderPreference(post.getGenderPreference())
                .isNoSmoking(post.getIsNoSmoking())
                .isPetFriendly(post.getIsPetFriendly())
                .status(post.getStatus())
                .isAutoApprove(post.getIsAutoApprove())
                .amenities(amenities)
                .services(services)
                .imageUrls(imageUrls)
                .expiresAt(post.getExpiresAt())
                .createdAt(post.getCreatedAt())
                .build();
    }

    private static List<PostServiceDto> parseServices(RoommatePost post) {
        if (post.getServiceDetails() == null || post.getServiceDetails().isBlank()) {
            return List.of();
        }
        try {
            return SERVICE_OBJECT_MAPPER.readValue(post.getServiceDetails(), new TypeReference<List<PostServiceDto>>() {});
        } catch (Exception e) {
            log.warn("Lỗi parse service_details của bài đăng {}: {}", post.getId(), e.getMessage());
            return List.of();
        }
    }

    private static List<String> resolveImages(RoommatePost post, Room room) {
        if (post.getImages() != null && !post.getImages().isEmpty()) {
            return post.getImages().stream().map(RoommatePostImage::getImageUrl).collect(Collectors.toList());
        }
        if (room != null && room.getImages() != null) {
            return room.getImages().stream().map(RoomImage::getImageUrl).collect(Collectors.toList());
        }
        return List.of();
    }

    private static Double resolveCoordinate(Double postCoord, BigDecimal roomCoord, BigDecimal buildingCoord) {
        if (postCoord != null) {
            return postCoord;
        }
        BigDecimal fallback = roomCoord != null ? roomCoord : buildingCoord;
        return fallback != null ? fallback.doubleValue() : null;
    }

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
