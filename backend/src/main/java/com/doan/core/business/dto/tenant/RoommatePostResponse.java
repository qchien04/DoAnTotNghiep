package com.doan.core.business.dto.tenant;

import com.doan.core.business.dto.landlord.room.RoomResponse;
import com.doan.core.business.dto.response.UserDto;
import com.doan.core.business.enums.GenderPreference;
import com.doan.core.business.enums.RoommateApplicationStatus;
import com.doan.core.business.enums.RoommatePostStatus;
import com.doan.core.business.enums.RoommatePostType;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoommatePostResponse {

    private Long id;
    private String title;
    private String description;
    private RoommatePostType postType;

    // Đối tượng liên kết phân cấp (Strict OOP Composition)
    private UserDto author;
    private RoomResponse room; // Nullable nếu bài đăng tìm quanh khu vực bản đồ

    // Vị trí tìm kiếm (khi chưa có phòng hoặc mô tả khu vực)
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
    private List<PostServiceDto> services;
    private List<String> imageUrls;
    private LocalDateTime expiresAt;
    private LocalDateTime createdAt;

    // Trạng thái thành viên & đơn xin gia nhập của người đang đăng nhập
    private RoommateApplicationStatus currentUserApplicationStatus;
    private Boolean isMember;
    private String rejectReason;
    private List<RoommateMemberDto> members;
}

