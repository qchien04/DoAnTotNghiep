package com.doan.core.business.dto.invoice;

import com.doan.core.business.enums.InvoiceStatus;
import com.doan.core.business.enums.InvoiceType;
import com.doan.core.common.data.PagingRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "Bộ lọc và phân trang danh sách hóa đơn tháng")
public class InvoiceFilterRequest extends PagingRequest {

    @Schema(description = "Lọc theo mã tòa nhà")
    private Long buildingId;

    @Schema(description = "Lọc theo kỳ cước (Định dạng YYYY-MM)")
    private String billingPeriod;

    @Schema(description = "Lọc theo loại hóa đơn (MONTHLY, TERMINATION)")
    private InvoiceType invoiceType;

    @Schema(description = "Lọc theo trạng thái hóa đơn")
    private InvoiceStatus status;

    @Schema(description = "Từ khóa tìm kiếm (tên phòng, tòa nhà, khách thuê, số điện thoại, mã INV)")
    private String keyword;

    @Override
    public Pageable toPageable() {
        Sort.Direction direction = "asc".equalsIgnoreCase(getSortDirection())
                ? Sort.Direction.ASC
                : Sort.Direction.DESC;
        String sortProperty = switch (getSortBy() != null ? getSortBy().toLowerCase() : "id") {
            case "billingperiod" -> "billingPeriod";
            case "totalamount" -> "totalAmount";
            case "duedate" -> "dueDate";
            case "status" -> "status";
            default -> "id";
        };
        int pageNumber = Math.max(0, getPage());
        int pageSize = getSize() > 0 ? getSize() : 10;
        return PageRequest.of(pageNumber, pageSize, Sort.by(direction, sortProperty));
    }
}
