package com.doan.core.business.dto.complaint;

import com.doan.core.business.dto.room.RoomResponse;
import com.doan.core.business.entity.Complaint;
import com.doan.core.business.entity.Contract;
import com.doan.core.business.enums.ComplaintIncidentType;
import com.doan.core.business.enums.ComplaintSeverity;
import com.doan.core.business.enums.ComplaintStatus;
import com.fasterxml.jackson.annotation.JsonInclude;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Thông tin chi tiết khiếu nại báo hỏng thiết bị (lồng tối đa 1 cấp)")
public class ComplaintResponse {

    private Long id;
    private Long contractId;
    private RoomResponse room;
    private String title;
    private String content;
    private ComplaintIncidentType incidentType;
    private ComplaintSeverity severity;
    private String images;
    private ComplaintStatus status;
    private String resolutionNote;
    private Instant resolvedAt;
    private LocalDateTime createdAt;

    public static ComplaintResponse fromEntity(Complaint complaint) {
        if (complaint == null)
            return null;

        Contract contract = complaint.getContract();

        return ComplaintResponse.builder()
                .id(complaint.getId())
                .contractId(contract != null ? contract.getId() : null)
                .room(contract != null ? RoomResponse.brief(contract.getRoom()) : null)
                .title(complaint.getTitle())
                .content(complaint.getContent())
                .incidentType(complaint.getIncidentType())
                .severity(complaint.getSeverity())
                .images(complaint.getImages())
                .status(complaint.getStatus())
                .resolutionNote(complaint.getResolutionNote())
                .resolvedAt(complaint.getResolvedAt())
                .createdAt(complaint.getCreatedAt())
                .build();
    }
}
