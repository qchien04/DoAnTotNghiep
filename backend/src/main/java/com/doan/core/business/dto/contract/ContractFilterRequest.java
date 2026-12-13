package com.doan.core.business.dto.contract;

import com.doan.core.business.enums.ContractStatus;
import com.doan.core.common.data.PagingRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "Bộ lọc và phân trang danh sách hợp đồng")
public class ContractFilterRequest extends PagingRequest {

    @Schema(description = "Lọc theo mã tòa nhà")
    private Long buildingId;

    @Schema(description = "Lọc theo mã khách thuê")
    private Long tenantId;

    @Schema(description = "Lọc theo trạng thái hợp đồng (ACTIVE, TERMINATED)")
    private ContractStatus status;

    @Schema(description = "Từ khóa tìm kiếm (tên phòng, tòa nhà, khách thuê, số điện thoại, mã HĐ)")
    private String keyword;

    @Override
    public Pageable toPageable() {
        Sort.Direction direction = "asc".equalsIgnoreCase(getSortDirection())
                ? Sort.Direction.ASC
                : Sort.Direction.DESC;
        String sortProperty = switch (getSortBy() != null ? getSortBy().toLowerCase() : "id") {
            case "startdate" -> "startDate";
            case "enddate" -> "endDate";
            case "rentprice" -> "rentPrice";
            case "depositamount" -> "depositAmount";
            case "status" -> "status";
            default -> "id";
        };
        int pageNumber = Math.max(0, getPage());
        int pageSize = getSize() > 0 ? getSize() : 10;
        return PageRequest.of(pageNumber, pageSize, Sort.by(direction, sortProperty));
    }
}
