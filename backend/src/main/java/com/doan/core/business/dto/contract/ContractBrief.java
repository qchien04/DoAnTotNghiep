package com.doan.core.business.dto.contract;

import com.doan.core.business.entity.Contract;
import com.doan.core.business.enums.ContractStatus;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Tham chiếu gọn tới hợp đồng (cấp 1, không lồng tiếp object con)")
public class ContractBrief {

    private Long id;
    private ContractStatus status;

    public static ContractBrief fromEntity(Contract contract) {
        if (contract == null) {
            return null;
        }
        return ContractBrief.builder()
                .id(contract.getId())
                .status(contract.getStatus())
                .build();
    }
}
