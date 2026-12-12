package com.doan.core.business.dto.user;

import com.doan.core.business.dto.roommate.RoommatePostResponse;
import com.doan.core.business.enums.Gender;
import com.doan.core.business.enums.GenderPreference;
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
@Schema(description = "Thông tin công khai của người thuê và danh sách bài đăng tìm bạn ở ghép đang mở")
public class PublicTenantResponse {

    private Long id;
    private String fullName;
    private String avatarUrl;
    private Gender gender;
    private GenderPreference genderPreference;
    private Boolean smokes;
    private Boolean hasPet;
    private String bio;
    private LocalDateTime joinedAt;
    private long openPostsCount;
    private List<RoommatePostResponse> posts;
}
