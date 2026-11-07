package com.doan.core.business.dto.landlord.room;

import com.doan.core.business.enums.RoomStatus;
import com.doan.core.common.data.PagingRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "Bộ lọc và phân trang danh sách phòng trọ")
public class RoomFilterRequest extends PagingRequest {

    @Schema(description = "Lọc theo mã tòa nhà")
    private Long buildingId;

    @Schema(description = "Lọc theo số tầng")
    private Integer floor;

    @Schema(description = "Lọc theo trạng thái phòng (AVAILABLE, OCCUPIED, UNDER_MAINTENANCE, STOPPED)")
    private RoomStatus status;

    @Schema(description = "Từ khóa tìm kiếm (tên phòng, mô tả)")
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
            case "name" -> "name";
            case "listedprice", "price" -> "listedPrice";
            case "area" -> "area";
            case "floor" -> "floor";
            case "status" -> "status";
            case "createdat" -> "createdAt";
            default -> "id";
        };
        int pageNumber = Math.max(0, getPage());
        int pageSize = getSize() > 0 ? getSize() : 10;
        return PageRequest.of(pageNumber, pageSize, Sort.by(direction, sortProperty));
    }
}
