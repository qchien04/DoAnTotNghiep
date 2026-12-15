package com.doan.core.business.dto.room;

import com.doan.core.business.dto.service.UtilityServiceResponse;
import com.doan.core.business.dto.user.UserSummary;
import com.doan.core.business.entity.Building;
import com.doan.core.business.entity.Room;
import com.doan.core.business.entity.RoomImage;
import com.doan.core.business.entity.User;
import com.doan.core.business.entity.UtilityService;
import com.doan.core.business.enums.RoomStatus;
import com.doan.core.common.constant.RoomAmenityConstants;
import com.doan.core.common.constant.VietnamLocationConstants;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Thông tin chi tiết phòng trọ")
public class RoomResponse {

    private Long id;
    private Long buildingId;
    private String buildingName;
    private String name;
    private Integer floor;
    private BigDecimal area;
    private Long listedPrice;
    private Long standardDeposit;
    private Integer maxCapacity;
    private Integer currentOccupancy;
    private String furnishingLevel;
    private List<String> amenities;
    private List<UtilityServiceResponse> services;
    private String description;
    private RoomStatus status;
    private Integer provinceId;
    private Integer wardId;
    private String province;
    private String ward;
    private String addressDetail;
    private String fullAddress;
    private String coverImageUrl;
    private List<String> imageUrls;
    private List<String> watermarkedImageUrls;
    private Double latitude;
    private Double longitude;
    private UserSummary landlord;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime lastPostedAt;

    // Nhóm trường quản trị & kiểm duyệt (chỉ điền ở fromEntity, null ở publicView)
    private Integer amenitiesMask;
    private List<Long> serviceIds;
    private Boolean isPublic;
    private Integer riskScore;
    private String riskEvaluationDetails;
    private String moderationStatus;
    private String moderationReason;
    private LocalDateTime moderatedAt;
    private String moderatedByName;

    public static RoomResponse fromEntity(Room room) {
        if (room == null) {
            return null;
        }
        int mask = room.getAmenitiesMask() != null ? room.getAmenitiesMask() : 0;
        List<Long> sIds = room.getServices() != null
                ? room.getServices().stream().map(UtilityService::getId).collect(Collectors.toList())
                : List.of();

        return baseBuilder(room)
                .amenitiesMask(mask)
                .serviceIds(sIds)
                .isPublic(room.getIsPublic())
                .riskScore(room.getRiskScore())
                .riskEvaluationDetails(room.getRiskEvaluationDetails())
                .moderationStatus(room.getModerationStatus())
                .moderationReason(room.getModerationReason())
                .moderatedAt(room.getModeratedAt())
                .moderatedByName(room.getModeratedBy() != null ? room.getModeratedBy().getFullName() : null)
                .lastPostedAt(room.getLastPostedAt())
                .build();
    }

    public static RoomResponse publicView(Room room) {
        if (room == null) {
            return null;
        }
        return baseBuilder(room).build();
    }

    public static RoomResponse brief(Room room) {
        if (room == null) {
            return null;
        }
        return RoomResponse.builder()
                .id(room.getId())
                .name(room.getName())
                .buildingName(room.getBuilding() != null ? room.getBuilding().getName() : null)
                .build();
    }

    public static RoomResponse forContract(Room room) {
        if (room == null) {
            return null;
        }
        Building building = room.getBuilding();
        Integer provId = room.getProvinceId() != null ? room.getProvinceId()
                : (building != null ? building.getProvinceId() : null);
        Integer wrdId = room.getWardId() != null ? room.getWardId()
                : (building != null ? building.getWardId() : null);
        String addr = room.getAddressDetail() != null ? room.getAddressDetail()
                : (building != null ? building.getAddressDetail() : null);

        return RoomResponse.builder()
                .id(room.getId())
                .buildingId(building != null ? building.getId() : null)
                .buildingName(building != null ? building.getName() : null)
                .name(room.getName())
                .floor(room.getFloor())
                .area(room.getArea())
                .listedPrice(room.getListedPrice())
                .standardDeposit(room.getStandardDeposit())
                .maxCapacity(room.getMaxCapacity())
                .currentOccupancy(room.getCurrentOccupancy())
                .status(room.getStatus())
                .fullAddress(VietnamLocationConstants.formatAddress(addr, wrdId, provId))
                .build();
    }

    private static RoomResponseBuilder baseBuilder(Room room) {
        List<String> images = room.getImages() != null
                ? room.getImages().stream().map(RoomImage::getImageUrl).collect(Collectors.toList())
                : List.of();

        List<String> watermarkedImages = room.getImages() != null
                ? room.getImages().stream().map(img -> {
                    if (img.getId() != null) {
                        return "/api/v1/public/rooms/images/" + img.getId() + "/watermarked";
                    }
                    if (img.getFileKey() != null) {
                        return "/api/v1/public/rooms/images/file/" + img.getFileKey() + "/watermarked";
                    }
                    return img.getImageUrl();
                }).collect(Collectors.toList())
                : List.of();

        String cover = room.getCoverImageUrl();
        if ((cover == null || cover.isBlank()) && !images.isEmpty()) {
            cover = images.get(0);
        }
        if (images.isEmpty() && cover != null && !cover.isBlank()) {
            images = List.of(cover);
        }

        int mask = room.getAmenitiesMask() != null ? room.getAmenitiesMask() : 0;
        List<String> amenityList = RoomAmenityConstants.decode(mask);

        List<UtilityServiceResponse> serviceResponses = room.getServices() != null
                ? room.getServices().stream()
                        .map(UtilityServiceResponse::fromEntity)
                        .collect(Collectors.toList())
                : List.of();

        Building building = room.getBuilding();
        Integer provId = room.getProvinceId() != null ? room.getProvinceId()
                : (building != null ? building.getProvinceId() : null);
        Integer wrdId = room.getWardId() != null ? room.getWardId()
                : (building != null ? building.getWardId() : null);
        String addr = room.getAddressDetail() != null ? room.getAddressDetail()
                : (building != null ? building.getAddressDetail() : null);

        String prov = VietnamLocationConstants.getProvinceName(provId);
        String wrd = VietnamLocationConstants.getWardName(wrdId);
        String fullAddress = VietnamLocationConstants.formatAddress(addr, wrdId, provId);

        Double lat = room.getLatitude() != null ? room.getLatitude()
                : (building != null ? building.getLatitude() : null);
        Double lng = room.getLongitude() != null ? room.getLongitude()
                : (building != null ? building.getLongitude() : null);

        User landlord = building != null ? building.getLandlord() : room.getLandlord();

        return RoomResponse.builder()
                .id(room.getId())
                .buildingId(building != null ? building.getId() : null)
                .buildingName(building != null ? building.getName() : null)
                .name(room.getName())
                .floor(room.getFloor())
                .area(room.getArea())
                .listedPrice(room.getListedPrice())
                .standardDeposit(room.getStandardDeposit())
                .maxCapacity(room.getMaxCapacity())
                .currentOccupancy(room.getCurrentOccupancy())
                .furnishingLevel(room.getFurnishingLevel())
                .amenities(amenityList)
                .services(serviceResponses)
                .description(room.getDescription())
                .status(room.getStatus())
                .provinceId(provId)
                .wardId(wrdId)
                .province(prov)
                .ward(wrd)
                .addressDetail(addr)
                .fullAddress(fullAddress)
                .coverImageUrl(cover)
                .imageUrls(images)
                .watermarkedImageUrls(watermarkedImages)
                .latitude(lat)
                .longitude(lng)
                .landlord(UserSummary.landlordPublic(landlord))
                .createdAt(room.getCreatedAt())
                .updatedAt(room.getUpdatedAt());
    }
}
