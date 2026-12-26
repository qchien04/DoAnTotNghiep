package com.doan.core.business.dto.report;

import com.doan.core.business.dto.user.UserDto;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Hồ sơ công khai của thành viên kèm lịch sử cảnh báo xấu đã được Admin duyệt")
public class PublicUserProfileResponse {

    private UserDto user;
    private List<PublicWarningResponse> warningHistory;
}
