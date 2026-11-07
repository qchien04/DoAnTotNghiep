package com.doan.core.business.service;

import com.doan.core.business.dto.landlord.room.RoomFilterRequest;
import com.doan.core.business.dto.landlord.room.RoomRequest;
import com.doan.core.business.dto.landlord.room.RoomResponse;
import com.doan.core.common.data.PageResponse;

public interface LandlordRoomService {

    PageResponse<RoomResponse> getRooms(RoomFilterRequest filter);

    RoomResponse getRoomById(Long roomId);

    RoomResponse createRoom(RoomRequest request);

    RoomResponse updateRoom(Long roomId, RoomRequest request);

    void deleteRoom(Long roomId);
}
