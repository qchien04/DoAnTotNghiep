package com.doan.core.business.dto.room;

import com.doan.core.common.data.PagingRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Yêu cầu tìm kiếm phòng trọ công khai đa chiều")
public class PublicRoomSearchRequest extends PagingRequest {

    @Schema(description = "Từ khóa tìm kiếm (tên phòng, địa chỉ, tòa nhà)")
    private String keyword;

    @Schema(description = "Lọc theo ID chủ trọ")
    private Long landlordId;

    @Schema(description = "Mã Tỉnh / Thành phố")
    private Integer provinceId;

    @Schema(description = "Mã Phường / Xã")
    private Integer wardId;

    @Schema(description = "Danh sách tên hoặc mã tiện ích yêu cầu (ví dụ: [\"AIR_CONDITIONER\", \"WIFI\"] hoặc [\"Điều hòa\", \"Wi-Fi\"])")
    private List<String> amenities;

    @Schema(description = "Giá thuê tối thiểu (VNĐ)")
    private Long minPrice;

    @Schema(description = "Giá thuê tối đa (VNĐ)")
    private Long maxPrice;

    @Schema(description = "Diện tích tối thiểu (m2)")
    private BigDecimal minArea;

    @Schema(description = "Diện tích tối đa (m2)")
    private BigDecimal maxArea;

    @Schema(description = "Danh sách các vùng tròn khoanh trên bản đồ")
    @Builder.Default
    private List<CircleZoneDto> zones = new ArrayList<>();

    @Override
    public Pageable toPageable() {
        Sort.Direction direction = "asc".equalsIgnoreCase(getSortDirection())
                ? Sort.Direction.ASC
                : Sort.Direction.DESC;
        String sortProperty = switch (getSortBy() != null ? getSortBy().toLowerCase() : "id") {
            case "price", "listedprice" -> "listedPrice";
            case "area" -> "area";
            case "createdat" -> "createdAt";
            case "updatedat" -> "updatedAt";
            default -> "id";
        };
        int pageNumber = Math.max(0, getPage());
        int pageSize = getSize() > 0 ? getSize() : 12;
        return PageRequest.of(pageNumber, pageSize, Sort.by(direction, sortProperty));
    }
}
