package com.doan.core.business.dto.user;

import com.doan.core.business.dto.room.RoomResponse;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Thông tin công khai của chủ trọ và danh sách phòng đang cho thuê")
public class PublicLandlordResponse {

    private Long id;
    private String fullName;
    private String avatarUrl;
    private String phone;
    private String bio;
    private Boolean verified;
    private Boolean hasBadWarning;
    private Integer warningCount;
    private String warningNote;
    private LocalDateTime verifiedAt;
    private LocalDateTime joinedAt;
    private long buildingCount;
    private long availableRoomsCount;
    private List<String> areas;
    private List<RoomResponse> rooms;
}
