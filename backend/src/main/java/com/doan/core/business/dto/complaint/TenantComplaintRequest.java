package com.doan.core.business.dto.complaint;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.doan.core.business.enums.ComplaintIncidentType;
import com.doan.core.business.enums.ComplaintSeverity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.util.List;
import java.util.stream.Collectors;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TenantComplaintRequest {

    @NotNull(message = "Vui lòng chọn phòng trọ / hợp đồng phát sinh sự cố!")
    private Long contractId;

    @NotNull(message = "Loại sự cố không được để trống!")
    private ComplaintIncidentType type; // ELECTRICITY, WATER, AIR_CONDITIONER, SECURITY, OTHER

    @NotBlank(message = "Tiêu đề không được để trống!")
    @Size(max = 200, message = "Tiêu đề tối đa 200 ký tự")
    private String title;

    @NotBlank(message = "Mô tả chi tiết không được để trống!")
    private String content;

    private ComplaintSeverity urgency; // LOW, MEDIUM, HIGH, URGENT

    private String images;

    @JsonSetter("images")
    public void setImagesFromJson(Object imagesObj) {
        if (imagesObj == null) {
            this.images = null;
        } else if (imagesObj instanceof List<?> list) {
            this.images = list.stream().map(Object::toString).collect(Collectors.joining(","));
        } else {
            this.images = imagesObj.toString();
        }
    }
}
