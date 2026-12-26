package com.doan.core.business.dto.report;

import com.doan.core.business.entity.LandlordReport;
import com.doan.core.business.enums.ReportEnforceAction;
import com.doan.core.business.enums.ReportViolationType;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Thông tin cảnh báo xấu công khai trên trang cá nhân thành viên")
public class PublicWarningResponse {

    private Long id;
    private String code;
    private ReportViolationType violationType;
    private String description;
    private List<String> evidenceImages;
    private ReportEnforceAction adminAction;
    private String conclusionNote;
    private LocalDateTime handledAt;
    private LocalDateTime createdAt;

    public static PublicWarningResponse fromEntity(LandlordReport report, List<String> evidenceImages) {
        if (report == null) {
            return null;
        }
        return PublicWarningResponse.builder()
                .id(report.getId())
                .code(report.getCode())
                .violationType(report.getViolationType())
                .description(report.getDescription())
                .evidenceImages(evidenceImages)
                .adminAction(report.getAdminAction())
                .conclusionNote(report.getConclusionNote())
                .handledAt(report.getHandledAt())
                .createdAt(report.getCreatedAt())
                .build();
    }
}
