package com.doan.core.business.dto.verification;

import com.doan.core.business.dto.user.UserSummary;
import com.doan.core.business.entity.LandlordVerification;
import com.doan.core.business.entity.LandlordVerificationStatus;
import com.doan.core.business.entity.LandlordVerificationType;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Chi tiết hồ sơ xác minh quyền chủ trọ")
public class LandlordVerificationResponse {

    private Long id;
    private UserSummary landlord;

    private LandlordVerificationType verificationType;
    private String verificationTypeDisplay;

    private String propertyAddress;
    private String documentNumber;
    private String notes;

    private LandlordVerificationStatus status;
    private String rejectionReason;

    private LocalDateTime verifiedAt;
    private String verifiedByName;

    private List<LandlordVerificationDocumentResponse> documents;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static LandlordVerificationResponse fromEntity(LandlordVerification verification, String baseUrl) {
        if (verification == null) return null;

        String typeDisplay = verification.getVerificationType() == LandlordVerificationType.OWNERSHIP_CERTIFICATE
                ? "Giấy tờ sở hữu nhà/đất (Sổ đỏ / Sổ hồng)"
                : "Hợp đồng ủy quyền quản lý / cho thuê";

        List<LandlordVerificationDocumentResponse> docs = verification.getDocuments() != null
                ? verification.getDocuments().stream()
                        .map(doc -> LandlordVerificationDocumentResponse.fromEntity(doc, baseUrl))
                        .collect(Collectors.toList())
                : List.of();

        return LandlordVerificationResponse.builder()
                .id(verification.getId())
                .landlord(UserSummary.withVerificationContact(verification.getUser()))
                .verificationType(verification.getVerificationType())
                .verificationTypeDisplay(typeDisplay)
                .propertyAddress(verification.getPropertyAddress())
                .documentNumber(verification.getDocumentNumber())
                .notes(verification.getNotes())
                .status(verification.getStatus())
                .rejectionReason(verification.getRejectionReason())
                .verifiedAt(verification.getVerifiedAt())
                .verifiedByName(verification.getVerifiedBy() != null ? verification.getVerifiedBy().getFullName() : null)
                .documents(docs)
                .createdAt(verification.getCreatedAt())
                .updatedAt(verification.getUpdatedAt())
                .build();
    }
}
