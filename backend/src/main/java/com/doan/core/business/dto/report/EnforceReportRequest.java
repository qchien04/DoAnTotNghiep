package com.doan.core.business.dto.report;

import com.doan.core.business.enums.ReportEnforceAction;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Yêu cầu xử lý báo xấu của quản trị viên")
public class EnforceReportRequest {

    @NotNull(message = "Vui lòng chọn biện pháp xử lý")
    private ReportEnforceAction action;

    @NotBlank(message = "Vui lòng nhập kết luận xử lý")
    @Size(max = 2000, message = "Kết luận xử lý tối đa 2000 ký tự")
    private String conclusionNote;
}
