package com.doan.core.business.dto.invoice;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Hợp đồng đang hiệu lực nhưng chưa lập hóa đơn hàng tháng trong kỳ cước")
public class PendingBillingContractResponse {

    private Long contractId;
    private Long rootContractId;
    private Long roomId;
    private String roomName;
    private String buildingName;
    private String representativeName;
    private String representativePhone;
    private Long rentPrice;
    private Integer paymentCycleDay;
    private Integer effectiveCycleDay;
    private LocalDate startDate;
    private LocalDate endDate;
    private String billingPeriod;
}
