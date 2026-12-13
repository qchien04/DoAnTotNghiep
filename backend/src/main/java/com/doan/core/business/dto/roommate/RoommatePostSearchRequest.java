package com.doan.core.business.dto.roommate;

import com.doan.core.business.enums.GenderPreference;
import com.doan.core.common.data.PagingRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "Bộ lọc và phân trang tìm kiếm bài đăng ở ghép")
public class RoommatePostSearchRequest extends PagingRequest {

    @Schema(description = "Từ khóa tìm kiếm")
    private String keyword;

    @Schema(description = "Lọc theo ID tác giả bài đăng")
    private Long authorId;

    @Schema(description = "Quận / Huyện / Khu vực")
    private String district;

    @Schema(description = "Lọc bài có phòng sẵn (true) hoặc tìm quanh khu vực (false)")
    private Boolean hasRoom;

    @Schema(description = "Ngân sách tối thiểu (VNĐ)")
    private BigDecimal minPrice;

    @Schema(description = "Ngân sách tối đa (VNĐ)")
    private BigDecimal maxPrice;

    @Schema(description = "Yêu cầu giới tính (ANY, MALE_ONLY, FEMALE_ONLY)")
    private GenderPreference genderPreference;

    @Schema(description = "Yêu cầu không hút thuốc")
    private Boolean noSmoking;

    public GenderPreference getGender() {
        return genderPreference;
    }

    public void setGender(GenderPreference gender) {
        this.genderPreference = gender;
    }

    @Override
    public Pageable toPageable() {
        Sort.Direction direction = "asc".equalsIgnoreCase(getSortDirection())
                ? Sort.Direction.ASC
                : Sort.Direction.DESC;
        String sortProperty = switch (getSortBy() != null ? getSortBy().toLowerCase() : "id") {
            case "createdat" -> "createdAt";
            case "shareprice" -> "sharePrice";
            default -> "id";
        };
        int pageNumber = Math.max(0, getPage());
        int pageSize = getSize() > 0 ? getSize() : 10;
        return PageRequest.of(pageNumber, pageSize, Sort.by(direction, sortProperty));
    }
}
