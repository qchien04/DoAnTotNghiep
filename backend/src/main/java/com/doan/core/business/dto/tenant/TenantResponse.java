package com.doan.core.business.dto.tenant;

import com.doan.core.business.dto.user.UserSummary;
import com.doan.core.business.entity.Tenant;
import com.doan.core.business.enums.Gender;
import com.doan.core.business.enums.TenantLinkStatus;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Thông tin khách thuê phòng")
public class TenantResponse {

    private Long id;
    private UserSummary user;
    private String fullName;
    private String phone;
    private String idCardNumber;
    private Gender gender;
    private LocalDate dateOfBirth;
    private String hometown;
    private TenantLinkStatus linkStatus;
    private LocalDateTime createdAt;

    public static TenantResponse fromEntity(Tenant tenant) {
        if (tenant == null)
            return null;

        return TenantResponse.builder()
                .id(tenant.getId())
                .user(UserSummary.accountRef(tenant.getUser()))
                .fullName(tenant.getFullName())
                .phone(tenant.getPhone())
                .idCardNumber(tenant.getIdCardNumber())
                .gender(tenant.getGender())
                .dateOfBirth(tenant.getDateOfBirth())
                .hometown(tenant.getHometown())
                .linkStatus(tenant.getLinkStatus())
                .createdAt(tenant.getCreatedAt())
                .build();
    }
}
