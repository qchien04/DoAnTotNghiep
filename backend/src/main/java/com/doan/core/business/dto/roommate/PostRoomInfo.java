package com.doan.core.business.dto.roommate;

import com.doan.core.business.entity.Building;
import com.doan.core.business.entity.Room;
import com.doan.core.common.constant.VietnamLocationConstants;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PostRoomInfo {
    private Long id;
    private String name;
    private String buildingName;
    private Integer floor;
    private BigDecimal area;
    private Long listedPrice;
    private Integer provinceId;
    private Integer wardId;
    private String addressDetail;
    private String fullAddress;

    public static PostRoomInfo fromEntity(Room room) {
        if (room == null) {
            return null;
        }
        Building building = room.getBuilding();
        Integer provId = room.getProvinceId() != null
                ? room.getProvinceId()
                : (building != null ? building.getProvinceId() : null);
        Integer wrdId = room.getWardId() != null
                ? room.getWardId()
                : (building != null ? building.getWardId() : null);
        String addr = room.getAddressDetail() != null
                ? room.getAddressDetail()
                : (building != null ? building.getAddressDetail() : null);

        return PostRoomInfo.builder()
                .id(room.getId())
                .name(room.getName())
                .buildingName(building != null ? building.getName() : null)
                .floor(room.getFloor())
                .area(room.getArea())
                .listedPrice(room.getListedPrice())
                .provinceId(provId)
                .wardId(wrdId)
                .addressDetail(addr)
                .fullAddress(VietnamLocationConstants.formatAddress(addr, wrdId, provId))
                .build();
    }
}
