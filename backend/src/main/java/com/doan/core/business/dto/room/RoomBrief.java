package com.doan.core.business.dto.room;

import com.doan.core.business.entity.Room;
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
@Schema(description = "Thông tin nhận diện phòng trọ ngắn gọn (dùng trong hóa đơn, khiếu nại)")
public class RoomBrief {

    private Long id;
    private String name;
    private String buildingName;

    public static RoomBrief fromEntity(Room room) {
        if (room == null) {
            return null;
        }
        return RoomBrief.builder()
                .id(room.getId())
                .name(room.getName())
                .buildingName(room.getBuilding() != null ? room.getBuilding().getName() : null)
                .build();
    }
}
