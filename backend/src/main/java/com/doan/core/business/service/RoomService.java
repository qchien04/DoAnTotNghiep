package com.doan.core.business.service;

import com.doan.core.business.dto.room.PublicRoomSearchRequest;
import com.doan.core.business.dto.room.RoomFilterRequest;
import com.doan.core.business.dto.room.RoomImageUploadResponse;
import com.doan.core.business.dto.room.RoomRequest;
import com.doan.core.business.dto.room.RoomResponse;
import com.doan.core.common.data.PageResponse;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface RoomService {

    PageResponse<RoomResponse> getRooms(RoomFilterRequest filter);

    RoomResponse getRoomById(Long roomId);

    RoomResponse createRoom(RoomRequest request);

    RoomResponse updateRoom(Long roomId, RoomRequest request);

    void deleteRoom(Long roomId);

    List<RoomImageUploadResponse> uploadRoomImages(Long landlordId, MultipartFile[] files);

    PageResponse<RoomResponse> searchRooms(PublicRoomSearchRequest request);

    RoomResponse getRoomDetail(Long id);
}
