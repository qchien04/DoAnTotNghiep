package com.doan.core.business.dto.complaint;

import com.doan.core.business.enums.ComplaintSeverity;
import com.doan.core.business.enums.ComplaintStatus;
import com.doan.core.common.data.PagingRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "Bộ lọc và phân trang danh sách khiếu nại của người thuê")
public class TenantComplaintFilterRequest extends PagingRequest {

    @Schema(description = "Lọc theo trạng thái (PENDING, PROCESSING, RESOLVED, REJECTED)")
    private ComplaintStatus status;

    @Schema(description = "Lọc theo mức độ nghiêm trọng (LOW, MEDIUM, HIGH, URGENT)")
    private ComplaintSeverity severity;

    @Schema(description = "Từ khóa tìm kiếm (tiêu đề, nội dung, phòng)")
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
            case "status" -> "status";
            case "severity" -> "severity";
            default -> "id";
        };
        int pageNumber = Math.max(0, getPage());
        int pageSize = getSize() > 0 ? getSize() : 10;
        return PageRequest.of(pageNumber, pageSize, Sort.by(direction, sortProperty));
    }
}
