package com.doan.core.business.dto.invoice;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
@Schema(description = "Yêu cầu lập hóa đơn tiền phòng & ghi nhận chi phí theo hợp đồng")
public class CreateInvoiceRequest {

    @NotNull(message = "ID hợp đồng thuê không được để trống")
    @Schema(description = "ID hợp đồng thuê phòng", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long contractId;

    @NotBlank(message = "Kỳ cước không được để trống")
    @Schema(description = "Kỳ cước thu tiền (Tháng/Năm)", example = "10/2026")
    private String billingPeriod;

    @Schema(description = "Hạn nộp tiền phòng (nếu để trống mặc định sau 10 ngày)", example = "2026-11-05")
    private LocalDate dueDate;

    @Schema(description = "Lưu dưới dạng bản nháp (DRAFT) chưa gửi cho người thuê", example = "false")
    private Boolean isDraft;

    @Schema(description = "Ghi chú thêm cho hóa đơn", example = "Vui lòng chuyển khoản kèm nội dung: P101 T12")
    private String note;

    @Valid
    @Schema(description = "Danh sách chi tiết các khoản mục dịch vụ trong hóa đơn (Invoice Items)")
    private List<InvoiceItemRequest> items;

    @Valid
    @Schema(description = "Danh sách các khoản phụ thu & giảm trừ phát sinh (Adjustments)")
    private List<InvoiceAdjustmentRequest> adjustments;
}
