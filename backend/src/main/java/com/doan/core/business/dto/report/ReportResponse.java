package com.doan.core.business.dto.report;

import com.doan.core.business.dto.user.UserSummary;
import com.doan.core.business.enums.ReportEnforceAction;
import com.doan.core.business.enums.ReportStatus;
import com.doan.core.business.enums.ReportViolationType;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Thông tin chi tiết đơn báo xấu chủ trọ")
public class ReportResponse {

    private Long id;
    private String code;

    private UserSummary reporter;
    private ReportedLandlordSummary landlord;
    private RoomReportInfo room;

    private ReportViolationType violationType;
    private String description;
    private List<String> evidenceImages;

    private ReportStatus status;
    private ReportEnforceAction adminAction;
    private String conclusionNote;
    private String handledByName;
    private LocalDateTime handledAt;
    private LocalDateTime createdAt;

    @Data
    @EqualsAndHashCode(callSuper = true)
    @SuperBuilder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ReportedLandlordSummary extends UserSummary {
        private String status;
        private long reportCount;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class RoomReportInfo {
        private Long id;
        private String name;
        private Boolean isPublic;
        private String buildingName;
        private Long listedPrice;
        private Long standardDeposit;
        private String addressDetail;
    }
}
