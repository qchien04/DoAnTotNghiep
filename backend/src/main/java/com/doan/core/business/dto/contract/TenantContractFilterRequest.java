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
@Schema(description = "Bộ lọc và phân trang hợp đồng phía người thuê")
public class TenantContractFilterRequest extends PagingRequest {

    @Schema(description = "Từ khóa tìm kiếm (tên phòng, tòa nhà, chủ trọ, mã HĐ)")
    private String keyword;

    @Schema(description = "Trạng thái hợp đồng (ACTIVE, TERMINATED)")
    private ContractStatus status;

    @Override
    public Pageable toPageable() {
        Sort sort;
        if (getSortBy() != null && !getSortBy().isBlank()) {
            Sort.Direction direction = "asc".equalsIgnoreCase(getSortDirection())
                    ? Sort.Direction.ASC
                    : Sort.Direction.DESC;
            String sortProperty = switch (getSortBy().toLowerCase()) {
                case "startdate" -> "startDate";
                case "enddate" -> "endDate";
                case "monthlyrent", "rentprice" -> "rentPrice";
                case "depositamount" -> "depositAmount";
                case "status" -> "status";
                default -> "id";
            };
            sort = Sort.by(direction, sortProperty);
        } else {
            sort = Sort.by(Sort.Direction.DESC, "startDate", "id");
        }

        int pageNumber = Math.max(0, getPage());
        int pageSize = getSize() > 0 ? getSize() : 10;
        return PageRequest.of(pageNumber, pageSize, sort);
    }
}
