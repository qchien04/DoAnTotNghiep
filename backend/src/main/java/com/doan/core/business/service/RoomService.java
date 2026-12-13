package com.doan.core.business.service;

import com.doan.core.business.dto.room.PublicRoomSearchRequest;
import com.doan.core.business.dto.room.RoomAuditLogResponse;
import com.doan.core.business.dto.room.RoomFilterRequest;
import com.doan.core.business.dto.room.RoomImageUploadResponse;
import com.doan.core.business.dto.room.RoomModerationDetailResponse;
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

    List<RoomResponse> getModerationRooms(String moderationStatus, Integer minRiskScore);

    RoomModerationDetailResponse getRoomModerationDetail(Long roomId);

    List<RoomAuditLogResponse> getRoomAuditLogs(Long roomId);

    RoomResponse approveRoom(Long roomId);

    RoomResponse rejectRoom(Long roomId, String reason);

    RoomResponse unlockRoom(Long roomId);

    byte[] getWatermarkedImageByFileKey(String fileKey);

    byte[] getWatermarkedImageById(Long id);
}
