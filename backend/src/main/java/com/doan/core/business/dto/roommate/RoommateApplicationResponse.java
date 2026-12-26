package com.doan.core.business.dto.roommate;

import com.doan.core.business.dto.user.UserSummary;
import com.doan.core.business.entity.RoommateApplication;
import com.doan.core.business.enums.Gender;
import com.doan.core.business.enums.RoommateApplicationStatus;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class RoommateApplicationResponse {

    private Long id;
    private Long postId;
    private String postTitle;

    private UserSummary applicant;

    private String introMessage;

    private Gender gender;
    private Boolean isSmoking;
    private Boolean isPet;

    private RoommateApplicationStatus status; // PENDING, APPROVED, REJECTED
    private String rejectReason;
    private LocalDateTime createdAt;

    public static RoommateApplicationResponse fromEntity(RoommateApplication app) {
        if (app == null) {
            return null;
        }
        return RoommateApplicationResponse.builder()
                .id(app.getId())
                .postId(app.getPost() != null ? app.getPost().getId() : null)
                .postTitle(app.getPost() != null ? app.getPost().getTitle() : null)
                .applicant(UserSummary.publicProfile(app.getApplicant()))
                .introMessage(app.getIntroMessage())
                .gender(app.getGender())
                .isSmoking(app.getIsSmoking())
                .isPet(app.getIsPet())
                .status(app.getStatus())
                .rejectReason(app.getRejectReason())
                .createdAt(app.getCreatedAt())
                .build();
    }
}
