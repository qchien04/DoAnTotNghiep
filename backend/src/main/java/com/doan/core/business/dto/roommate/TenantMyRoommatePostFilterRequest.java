package com.doan.core.business.dto.roommate;

import com.doan.core.business.enums.RoommatePostStatus;
import com.doan.core.common.data.PagingRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "Bộ lọc và phân trang bài đăng ở ghép của tôi")
public class TenantMyRoommatePostFilterRequest extends PagingRequest {

    @Schema(description = "Lọc theo trạng thái bài đăng (OPEN, COMPLETED, CLOSED)")
    private RoommatePostStatus status;

    @Schema(description = "Lọc bài có phòng sẵn (true) hoặc tìm quanh khu vực (false)")
    private Boolean hasRoom;

    @Schema(description = "Từ khóa tìm kiếm (tiêu đề, địa chỉ, mô tả)")
    private String keyword;

    @Schema(description = "Từ khóa tìm kiếm bổ sung")
    private String search;

    public String getResolvedKeyword() {
        if (keyword != null && !keyword.isBlank()) {
            return keyword.trim();
        }
        if (search != null && !search.isBlank()) {
            return search.trim();
        }
        return null;
    }

    @Override
    public Pageable toPageable() {
        Sort.Direction direction = "asc".equalsIgnoreCase(getSortDirection())
                ? Sort.Direction.ASC
                : Sort.Direction.DESC;
        String sortProperty = switch (getSortBy() != null ? getSortBy().toLowerCase() : "id") {
            case "createdat" -> "createdAt";
            case "shareprice" -> "sharePrice";
            case "status" -> "status";
            default -> "id";
        };
        int pageNumber = Math.max(0, getPage());
        int pageSize = getSize() > 0 ? getSize() : 10;
        return PageRequest.of(pageNumber, pageSize, Sort.by(direction, sortProperty));
    }
}
