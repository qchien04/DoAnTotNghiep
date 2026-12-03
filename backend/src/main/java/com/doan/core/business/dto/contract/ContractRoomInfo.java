package com.doan.core.business.dto.contract;

import com.doan.core.business.entity.Building;
import com.doan.core.business.entity.Room;
import com.doan.core.business.enums.RoomStatus;
import com.doan.core.common.constant.VietnamLocationConstants;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = "Thông tin phòng trọ dành riêng cho ngữ cảnh Hợp đồng")
public class ContractRoomInfo {

    private Long id;
    private Long buildingId;
    private String buildingName;
    private String name;
    private Integer floor;
    private BigDecimal area;
    private Long listedPrice;
    private Long standardDeposit;
    private Integer maxCapacity;
    private Integer currentOccupancy;
    private RoomStatus status;
    private String fullAddress;

    public static ContractRoomInfo fromEntity(Room room) {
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

        return ContractRoomInfo.builder()
                .id(room.getId())
                .buildingId(building != null ? building.getId() : null)
                .buildingName(building != null ? building.getName() : null)
                .name(room.getName())
                .floor(room.getFloor())
                .area(room.getArea())
                .listedPrice(room.getListedPrice())
                .standardDeposit(room.getStandardDeposit())
                .maxCapacity(room.getMaxCapacity())
                .currentOccupancy(room.getCurrentOccupancy())
                .status(room.getStatus())
                .fullAddress(VietnamLocationConstants.formatAddress(addr, wrdId, provId))
                .build();
    }
}
