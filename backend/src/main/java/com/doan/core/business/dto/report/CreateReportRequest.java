package com.doan.core.business.dto.report;

import com.doan.core.business.enums.ReportViolationType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Yêu cầu gửi báo xấu chủ trọ")
public class CreateReportRequest {

    @NotNull(message = "Vui lòng xác định chủ trọ bị báo xấu")
    private Long landlordId;

    @Schema(description = "ID phòng trọ liên quan (tùy chọn)")
    private Long roomId;

    @NotNull(message = "Vui lòng chọn loại vi phạm")
    private ReportViolationType violationType;

    @NotBlank(message = "Vui lòng nhập mô tả chi tiết")
    @Size(max = 2000, message = "Mô tả chi tiết tối đa 2000 ký tự")
    private String description;

    @Size(max = 5, message = "Chỉ được đính kèm tối đa 5 ảnh bằng chứng")
    private List<String> evidenceImages;
}
