package com.doan.core.business.service.impl;

import com.doan.core.business.dto.room.PublicRoomSearchRequest;
import com.doan.core.business.dto.room.RoomAuditLogResponse;
import com.doan.core.business.dto.room.RoomFilterRequest;
import com.doan.core.business.dto.room.RoomImageUploadResponse;
import com.doan.core.business.dto.room.RoomModerationDetailResponse;
import com.doan.core.business.dto.room.RoomRequest;
import com.doan.core.business.dto.room.RoomResponse;
import com.doan.core.business.dto.storage.StoredFileInfo;
import com.doan.core.business.dto.room.RoomRiskEvaluationResult;
import com.doan.core.business.entity.Building;
import com.doan.core.business.entity.Notification;
import com.doan.core.business.entity.Room;
import com.doan.core.business.entity.RoomImage;
import com.doan.core.business.entity.Role;
import com.doan.core.business.entity.User;
import com.doan.core.business.entity.UtilityService;
import com.doan.core.business.enums.ContractStatus;
import com.doan.core.business.enums.NotificationType;
import com.doan.core.business.enums.RoomStatus;
import com.doan.core.business.enums.UserStatus;
import com.doan.core.business.repository.BuildingRepository;
import com.doan.core.business.repository.ContractRepository;
import com.doan.core.business.repository.NotificationRepository;
import com.doan.core.business.repository.RoomAuditLogRepository;
import com.doan.core.business.repository.RoomImageRepository;
import com.doan.core.business.repository.RoomRepository;
import com.doan.core.business.repository.UserRepository;
import com.doan.core.business.repository.UtilityServiceRepository;
import com.doan.core.business.service.FileStorageService;
import com.doan.core.business.service.RoomService;
import com.doan.core.business.service.RoomAuditLogService;
import com.doan.core.common.constant.RoomAmenityConstants;
import com.doan.core.business.service.RoomRiskScoringService;
import com.doan.core.common.constant.VietnamLocationConstants;
import com.doan.core.common.data.PageResponse;
import com.doan.core.common.exception.BaseException;
import com.doan.core.common.exception.ErrorCode;
import com.doan.core.common.security.SecurityUtils;
import com.doan.core.common.util.ImageHashUtil;
import com.doan.core.common.util.ImageWatermarkUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class RoomServiceImpl implements RoomService {

    private final RoomRepository roomRepository;
    private final BuildingRepository buildingRepository;
    private final ContractRepository contractRepository;
    private final UtilityServiceRepository utilityServiceRepository;
    private final UserRepository userRepository;
    private final RoomImageRepository roomImageRepository;
    private final RoomAuditLogRepository roomAuditLogRepository;
    private final RoomRiskScoringService roomRiskScoringService;
    private final FileStorageService fileStorageService;
    private final ObjectMapper objectMapper;
    private final RoomAuditLogService roomAuditLogService;
    private final NotificationRepository notificationRepository;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<RoomResponse> getRooms(RoomFilterRequest filter) {
        Long landlordId = SecurityUtils.getCurrentUserId();
        if (filter == null) {
            filter = new RoomFilterRequest();
        }
        String kw = filter.getResolvedKeyword();
        Pageable pageable = filter.toPageable();

        log.info("Lấy danh sách phòng cho chủ trọ id: {}, tòa: {}, tầng: {}, trạng thái: {}, keyword: {}, pageable: {}",
                landlordId, filter.getBuildingId(), filter.getFloor(), filter.getStatus(), kw, pageable);
        Page<Room> rooms = roomRepository.filterRooms(landlordId, filter.getBuildingId(), filter.getFloor(),
                filter.getStatus(), kw, pageable);

        Page<RoomResponse> dtoPage = rooms.map(RoomResponse::fromEntity);
        return PageResponse.from(dtoPage);
    }

    @Override
    @Transactional(readOnly = true)
    public RoomResponse getRoomById(Long roomId) {
        Long landlordId = SecurityUtils.getCurrentUserId();
        Room room = roomRepository.findByIdAndBuildingLandlordId(roomId, landlordId)
                .orElseThrow(() -> new BaseException(ErrorCode.ROOM_NOT_FOUND));

        return RoomResponse.fromEntity(room);
    }

    @Override
    @Transactional(noRollbackFor = BaseException.class)
    public RoomResponse createRoom(RoomRequest request) {
        Long landlordId = SecurityUtils.getCurrentUserId();
        log.info("Tạo mới phòng trọ: {} tại tòa: {} cho chủ trọ: {}", request.getName(), request.getBuildingId(),
                landlordId);

        User landlord = userRepository.findById(landlordId)
                .orElseThrow(() -> new BaseException(ErrorCode.USER_NOT_FOUND));

        Building building = null;
        String addressDetail = request.getAddressDetail();
        Integer provinceId = request.getProvinceId();
        Integer wardId = request.getWardId();

        if (request.getBuildingId() != null) {
            building = buildingRepository.findByIdAndLandlordId(request.getBuildingId(), landlordId)
                    .orElseThrow(() -> new BaseException(ErrorCode.BUILDING_NOT_FOUND));

            if (roomRepository.existsByBuildingIdAndName(request.getBuildingId(), request.getName().trim())) {
                throw new BaseException(ErrorCode.ROOM_CODE_EXISTS);
            }

            // Tự động fill địa chỉ từ tòa nhà nếu phòng chưa có địa chỉ riêng
            if (addressDetail == null || addressDetail.isBlank()) {
                addressDetail = building.getAddressDetail();
            }
            if (provinceId == null) {
                provinceId = building.getProvinceId();
            }
            if (wardId == null && building.getWardId() != null
                    && VietnamLocationConstants.isValidWardOfProvince(building.getWardId(), provinceId)) {
                wardId = building.getWardId();
            }
        } else {
            // Phòng trọ độc lập
            if (roomRepository.existsByBuildingIsNullAndLandlordIdAndName(landlordId, request.getName().trim())) {
                throw new BaseException(ErrorCode.ROOM_CODE_EXISTS);
            }
        }

        VietnamLocationConstants.validateLocation(provinceId, wardId);

        int amenitiesMask = (request.getAmenities() != null && !request.getAmenities().isEmpty())
                ? RoomAmenityConstants.encode(request.getAmenities())
                : 0;

        List<UtilityService> services = new ArrayList<>();
        if (request.getServiceIds() != null && !request.getServiceIds().isEmpty()) {
            services = utilityServiceRepository.findAllByIdInAndLandlordId(request.getServiceIds(), landlordId);
        }

        Double lat = request.getLatitude();
        Double lng = request.getLongitude();
        if (building != null) {
            if (lat == null) {
                lat = building.getLatitude();
            }
            if (lng == null) {
                lng = building.getLongitude();
            }
        }

        // Đánh giá điểm rủi ro tin đăng phòng trọ (Rule-based risk score & đối soát
        // dHash trộm ảnh)
        RoomRiskEvaluationResult riskResult = roomRiskScoringService.evaluateRoomRisk(landlordId, null, request);

        String riskDetailsJson = null;
        try {
            riskDetailsJson = objectMapper.writeValueAsString(riskResult);
        } catch (Exception e) {
            log.error("Không thể tuần tự hóa kết quả đánh giá rủi ro", e);
        }

        String cover = request.getCoverImageUrl();
        if ((cover == null || cover.isBlank()) && request.getImageUrls() != null && !request.getImageUrls().isEmpty()) {
            cover = request.getImageUrls().get(0);
        }

        String safeModerationReason = truncateReason(riskResult.getModerationReason());

        Room room = Room.builder()
                .building(building)
                .landlord(landlord)
                .provinceId(provinceId)
                .wardId(wardId)
                .amenitiesMask(amenitiesMask)
                .addressDetail(addressDetail)
                .name(request.getName().trim())
                .floor(request.getFloor())
                .area(request.getArea())
                .listedPrice(request.getListedPrice())
                .standardDeposit(request.getStandardDeposit())
                .riskScore(riskResult.getTotalRiskScore())
                .riskEvaluationDetails(riskDetailsJson)
                .moderationStatus(riskResult.getModerationAction())
                .moderationReason(safeModerationReason)
                .maxCapacity(request.getMaxCapacity())
                .currentOccupancy(0)
                .furnishingLevel(request.getFurnishingLevel() != null ? request.getFurnishingLevel() : "BASIC")
                .services(services)
                .description(request.getDescription())
                .status(riskResult.getRoomStatus())
                .coverImageUrl(cover)
                .latitude(lat)
                .longitude(lng)
                .isPublic(riskResult.isPublic())
                .build();

        Room saved = roomRepository.save(room);

        List<RoomImage> initialImages = buildRoomImages(saved, request.getImageUrls(), request.getImageHashes());
        saved.setImages(roomImageRepository.saveAll(initialImages));

        // Ghi Audit Log khởi tạo tin đăng
        String createSummary = String.format("Khởi tạo phòng %s: Giá thuê %s đ, Cọc %s đ (%d ảnh)",
                saved.getName(), saved.getListedPrice(), saved.getStandardDeposit(),
                request.getImageUrls() != null ? request.getImageUrls().size() : 0);
        roomAuditLogService.logAction(
                saved,
                landlord,
                "CREATED",
                null,
                saved.getStatus() != null ? saved.getStatus().name() : null,
                null,
                saved.getModerationStatus(),
                saved.getRiskScore(),
                saved.getModerationReason(),
                createSummary);

        // Trường hợp điểm rủi ro quá cao (> 60 điểm): Từ chối duyệt và thông báo lỗi
        if (riskResult.getTotalRiskScore() > 60) {
            log.warn("TỪ CHỐI TIN ĐĂNG DO ĐIỂM RỦI RO CAO: RoomId={}, Score={}", saved.getId(),
                    riskResult.getTotalRiskScore());
            throw new BaseException(ErrorCode.ROOM_CONTENT_RISK_REJECTED, riskResult.getModerationReason());
        }

        notifyPendingModerationIfNeeded(saved, null);

        return RoomResponse.fromEntity(saved);
    }

    @Override
    @Transactional(noRollbackFor = BaseException.class)
    public RoomResponse updateRoom(Long roomId, RoomRequest request) {
        Long landlordId = SecurityUtils.getCurrentUserId();
        log.info("Cập nhật phòng trọ id: {} của chủ trọ: {}", roomId, landlordId);

        Room room = roomRepository.findByIdAndBuildingLandlordId(roomId, landlordId)
                .orElseThrow(() -> new BaseException(ErrorCode.ROOM_NOT_FOUND));

        String oldStatus = room.getStatus() != null ? room.getStatus().name() : null;
        String oldModStatus = room.getModerationStatus();
        Long oldPrice = room.getListedPrice();
        String oldName = room.getName();

        List<String> resolvedHashes = resolveImageHashes(room, request.getImageUrls(), request.getImageHashes());
        request.setImageHashes(resolvedHashes);

        // Đánh giá lại rủi ro khi cập nhật thông tin phòng
        RoomRiskEvaluationResult riskResult = roomRiskScoringService.evaluateRoomRisk(landlordId, roomId, request);
        String riskDetailsJson = null;
        try {
            riskDetailsJson = objectMapper.writeValueAsString(riskResult);
        } catch (Exception e) {
            log.error("Không thể tuần tự hóa kết quả đánh giá rủi ro", e);
        }

        Building building = null;
        if (request.getBuildingId() != null) {
            building = buildingRepository.findByIdAndLandlordId(request.getBuildingId(), landlordId)
                    .orElseThrow(() -> new BaseException(ErrorCode.BUILDING_NOT_FOUND));

            if (roomRepository.existsByBuildingIdAndNameAndIdNot(request.getBuildingId(), request.getName().trim(),
                    roomId)) {
                throw new BaseException(ErrorCode.ROOM_CODE_EXISTS);
            }
        } else {
            if (roomRepository.existsByBuildingIsNullAndLandlordIdAndNameAndIdNot(landlordId, request.getName().trim(),
                    roomId)) {
                throw new BaseException(ErrorCode.ROOM_CODE_EXISTS);
            }
        }

        RoomStatus newStatus = request.getStatus();
        Long oldBuildingId = room.getBuilding() != null ? room.getBuilding().getId() : null;
        Long newBuildingId = building != null ? building.getId() : null;

        // Phòng đang có hợp đồng hiệu lực thì không được đổi trạng thái hoặc chuyển tòa
        // nhà / tách độc lập
        boolean statusChanged = newStatus != null && newStatus != room.getStatus();
        boolean buildingChanged = !Objects.equals(oldBuildingId, newBuildingId);
        if (statusChanged || buildingChanged) {
            boolean hasActiveContract = contractRepository.existsByRoomIdAndStatus(roomId, ContractStatus.ACTIVE);
            if (hasActiveContract) {
                throw new BaseException(ErrorCode.ROOM_HAS_ACTIVE_CONTRACT);
            }
        }

        boolean provinceExplicitlyChanged = request.getProvinceId() != null
                && !Objects.equals(request.getProvinceId(), room.getProvinceId());
        boolean buildingChangedToAnotherProvince = building != null
                && building.getProvinceId() != null
                && !Objects.equals(building.getProvinceId(), room.getProvinceId());

        Integer provinceId = request.getProvinceId();
        Integer wardId = request.getWardId();
        if (building != null) {
            if (provinceId == null) {
                provinceId = building.getProvinceId();
            }
            Integer effectiveProvinceId = provinceId != null ? provinceId : room.getProvinceId();
            if (wardId == null && building.getWardId() != null
                    && VietnamLocationConstants.isValidWardOfProvince(building.getWardId(), effectiveProvinceId)) {
                wardId = building.getWardId();
            }
        }

        Integer targetProvinceId = provinceId != null ? provinceId : room.getProvinceId();
        Integer targetWardId = wardId;
        if (targetWardId == null && !provinceExplicitlyChanged && !buildingChangedToAnotherProvince
                && room.getWardId() != null
                && VietnamLocationConstants.isValidWardOfProvince(room.getWardId(), targetProvinceId)) {
            targetWardId = room.getWardId();
        }
        VietnamLocationConstants.validateLocation(targetProvinceId, targetWardId);

        room.setBuilding(building);

        if (provinceId != null) {
            room.setProvinceId(provinceId);
        }
        if (targetWardId != null) {
            room.setWardId(targetWardId);
        } else if (provinceExplicitlyChanged || buildingChangedToAnotherProvince
                || (room.getWardId() != null
                        && !VietnamLocationConstants.isValidWardOfProvince(room.getWardId(), targetProvinceId))) {
            room.setWardId(null);
        }

        if (request.getAddressDetail() != null && !request.getAddressDetail().isBlank()) {
            room.setAddressDetail(request.getAddressDetail());
        } else if (building != null) {
            room.setAddressDetail(building.getAddressDetail());
        }

        room.setName(request.getName().trim());
        room.setFloor(request.getFloor());
        room.setArea(request.getArea());
        room.setListedPrice(request.getListedPrice());
        room.setStandardDeposit(request.getStandardDeposit());
        room.setRiskScore(riskResult.getTotalRiskScore());
        room.setRiskEvaluationDetails(riskDetailsJson);
        room.setModerationStatus(riskResult.getModerationAction());
        room.setModerationReason(truncateReason(riskResult.getModerationReason()));
        room.setMaxCapacity(request.getMaxCapacity());
        if (request.getFurnishingLevel() != null) {
            room.setFurnishingLevel(request.getFurnishingLevel());
        }

        if (request.getAmenities() != null) {
            room.setAmenitiesMask(RoomAmenityConstants.encode(request.getAmenities()));
        }

        if (request.getServiceIds() != null) {
            List<UtilityService> updatedServices = utilityServiceRepository
                    .findAllByIdInAndLandlordId(request.getServiceIds(), landlordId);
            room.setServices(updatedServices);
        }
        room.setDescription(request.getDescription());
        if (riskResult.getRoomStatus() == RoomStatus.STOPPED) {
            room.setStatus(RoomStatus.STOPPED);
        } else if (newStatus != null) {
            room.setStatus(newStatus);
        }
        if (request.getLatitude() != null) {
            room.setLatitude(request.getLatitude());
        } else if (building != null && room.getLatitude() == null) {
            room.setLatitude(building.getLatitude());
        }

        if (request.getLongitude() != null) {
            room.setLongitude(request.getLongitude());
        } else if (building != null && room.getLongitude() == null) {
            room.setLongitude(building.getLongitude());
        }

        room.setIsPublic(riskResult.isPublic());

        String updatedCover = request.getCoverImageUrl();
        if ((updatedCover == null || updatedCover.isBlank()) && request.getImageUrls() != null
                && !request.getImageUrls().isEmpty()) {
            updatedCover = request.getImageUrls().get(0);
        }
        if (updatedCover != null) {
            room.setCoverImageUrl(updatedCover);
        }

        Room updated = roomRepository.save(room);

        if (request.getImageUrls() != null) {
            roomImageRepository.deleteByRoomId(updated.getId());
            List<RoomImage> newImages = buildRoomImages(updated, request.getImageUrls(), request.getImageHashes());
            updated.setImages(roomImageRepository.saveAll(newImages));
        }

        // Ghi Audit Log cập nhật tin đăng
        User actor = userRepository.findById(landlordId).orElse(null);
        String updateSummary = String.format("Chỉnh sửa phòng %s (Giá cũ: %s đ -> Mới: %s đ, Cọc: %s đ)",
                oldName, oldPrice, updated.getListedPrice(), updated.getStandardDeposit());
        if (actor != null) {
            roomAuditLogService.logAction(
                    updated,
                    actor,
                    "UPDATED",
                    oldStatus,
                    updated.getStatus() != null ? updated.getStatus().name() : null,
                    oldModStatus,
                    updated.getModerationStatus(),
                    updated.getRiskScore(),
                    updated.getModerationReason(),
                    updateSummary);
        }

        // Trường hợp điểm rủi ro quá cao (> 60 điểm): Từ chối duyệt và thông báo lỗi
        if (riskResult.getTotalRiskScore() > 60) {
            log.warn("CẬP NHẬT: TỪ CHỐI TIN ĐĂNG DO ĐIỂM RỦI RO CAO: RoomId={}, Score={}", updated.getId(),
                    riskResult.getTotalRiskScore());
            throw new BaseException(ErrorCode.ROOM_CONTENT_RISK_REJECTED, riskResult.getModerationReason());
        }

        notifyPendingModerationIfNeeded(updated, oldModStatus);

        return RoomResponse.fromEntity(updated);
    }

    @Override
    @Transactional
    public RoomResponse postRoom(Long roomId) {
        Long landlordId = SecurityUtils.getCurrentUserId();
        log.info("Đăng phòng trọ id: {} của chủ trọ: {}", roomId, landlordId);

        Room room = roomRepository.findByIdAndBuildingLandlordId(roomId, landlordId)
                .orElseThrow(() -> new BaseException(ErrorCode.ROOM_NOT_FOUND));

        LocalDateTime now = LocalDateTime.now();
        LocalDate today = now.toLocalDate();
        if (room.getLastPostedAt() != null && room.getLastPostedAt().toLocalDate().equals(today)) {
            throw new BaseException(ErrorCode.ROOM_POST_DAILY_LIMIT);
        }

        List<String> imageUrls = room.getImages() != null
                ? room.getImages().stream().map(RoomImage::getImageUrl).filter(Objects::nonNull).toList()
                : List.of();
        if (imageUrls.isEmpty() && room.getCoverImageUrl() != null && !room.getCoverImageUrl().isBlank()) {
            imageUrls = List.of(room.getCoverImageUrl());
        }
        List<String> imageHashes = room.getImages() != null
                ? room.getImages().stream().map(img -> img.getImageHash() != null ? img.getImageHash() : "").toList()
                : List.of();

        RoomRequest evalRequest = new RoomRequest();
        evalRequest.setBuildingId(room.getBuilding() != null ? room.getBuilding().getId() : null);
        evalRequest.setName(room.getName());
        evalRequest.setFloor(room.getFloor());
        evalRequest.setArea(room.getArea());
        evalRequest.setListedPrice(room.getListedPrice());
        evalRequest.setStandardDeposit(room.getStandardDeposit());
        evalRequest.setMaxCapacity(room.getMaxCapacity());
        evalRequest.setFurnishingLevel(room.getFurnishingLevel());
        evalRequest.setDescription(room.getDescription());
        evalRequest.setAddressDetail(room.getAddressDetail());
        evalRequest.setProvinceId(room.getProvinceId());
        evalRequest.setWardId(room.getWardId());
        evalRequest.setIsPublic(true);
        evalRequest.setImageUrls(imageUrls);
        evalRequest.setImageHashes(imageHashes);

        RoomRiskEvaluationResult riskResult = roomRiskScoringService.evaluateRoomRisk(landlordId, roomId, evalRequest);

        if (riskResult.getTotalRiskScore() > 60) {
            log.warn("ĐĂNG PHÒNG: TỪ CHỐI TIN ĐĂNG DO ĐIỂM RỦI RO CAO: RoomId={}, Score={}",
                    room.getId(), riskResult.getTotalRiskScore());
            throw new BaseException(ErrorCode.ROOM_CONTENT_RISK_REJECTED, riskResult.getModerationReason());
        }

        String riskDetailsJson = null;
        try {
            riskDetailsJson = objectMapper.writeValueAsString(riskResult);
        } catch (Exception e) {
            log.error("Không thể tuần tự hóa kết quả đánh giá rủi ro", e);
        }

        String oldStatus = room.getStatus() != null ? room.getStatus().name() : null;
        String oldModStatus = room.getModerationStatus();

        room.setRiskScore(riskResult.getTotalRiskScore());
        room.setRiskEvaluationDetails(riskDetailsJson);
        room.setModerationStatus(riskResult.getModerationAction());
        room.setModerationReason(truncateReason(riskResult.getModerationReason()));
        if (riskResult.getRoomStatus() == RoomStatus.STOPPED) {
            room.setStatus(RoomStatus.STOPPED);
        } else if (room.getStatus() != RoomStatus.OCCUPIED) {
            room.setStatus(riskResult.getRoomStatus());
        }
        room.setIsPublic(riskResult.isPublic());
        room.setLastPostedAt(now);
        room.setUpdatedAt(now);

        Room saved = roomRepository.saveAndFlush(room);

        User actor = userRepository.findById(landlordId).orElse(null);
        if (actor != null) {
            roomAuditLogService.logAction(
                    saved,
                    actor,
                    "POSTED",
                    oldStatus,
                    saved.getStatus() != null ? saved.getStatus().name() : null,
                    oldModStatus,
                    saved.getModerationStatus(),
                    saved.getRiskScore(),
                    saved.getModerationReason(),
                    String.format("Đăng phòng %s (công khai: %s, điểm rủi ro: %d)",
                            saved.getName(), saved.getIsPublic(), saved.getRiskScore()));
        }

        notifyPendingModerationIfNeeded(saved, oldModStatus);

        return RoomResponse.fromEntity(saved);
    }

    private List<String> resolveImageHashes(Room existingRoom, List<String> urls, List<String> incomingHashes) {
        if (urls == null || urls.isEmpty()) {
            return incomingHashes;
        }
        java.util.Map<String, String> existingHashByUrl = new java.util.HashMap<>();
        if (existingRoom.getImages() != null) {
            for (RoomImage img : existingRoom.getImages()) {
                if (img.getImageUrl() != null && img.getImageHash() != null && !img.getImageHash().isBlank()) {
                    existingHashByUrl.putIfAbsent(img.getImageUrl(), img.getImageHash());
                }
            }
        }
        List<String> resolved = new ArrayList<>(urls.size());
        for (int i = 0; i < urls.size(); i++) {
            String hash = (incomingHashes != null && i < incomingHashes.size()) ? incomingHashes.get(i) : null;
            if (hash == null || hash.isBlank()) {
                hash = existingHashByUrl.getOrDefault(urls.get(i), "");
            }
            resolved.add(hash);
        }
        return resolved;
    }

    @Override
    @Transactional(readOnly = true)
    public List<RoomImageUploadResponse> uploadRoomImages(Long landlordId, MultipartFile[] files) {
        log.info("Xử lý tải lên {} ảnh phòng trọ cho chủ trọ ID: {}", files != null ? files.length : 0, landlordId);

        if (files == null || files.length == 0) {
            throw new BaseException(ErrorCode.FILE_EMPTY, "Vui lòng chọn ít nhất một hình ảnh để tải lên");
        }

        List<RoomImageUploadResponse> results = new ArrayList<>();
        List<RoomImage> otherLandlordImages = roomImageRepository.findImagesOfOtherLandlords(landlordId);

        for (MultipartFile file : files) {
            if (file.isEmpty())
                continue;

            // 1. Tính mã băm dHash (Difference Hash) 64-bit
            String dHash = null;
            try (InputStream is = file.getInputStream()) {
                dHash = ImageHashUtil.computeDHash(is);
            } catch (IOException e) {
                log.error("Không thể đọc tệp để tính dHash: {}", file.getOriginalFilename(), e);
            }

            // 2. Lưu trữ file an toàn vào private secure storage
            StoredFileInfo fileInfo = fileStorageService.storeSecureFile(file, "rooms");

            // 3. Đối soát dHash chống trộm ảnh của các chủ trọ khác
            boolean isDuplicate = false;
            String warningMsg = null;
            if (dHash != null) {
                for (RoomImage otherImg : otherLandlordImages) {
                    if (otherImg.getImageHash() == null)
                        continue;
                    int distance = ImageHashUtil.calculateHammingDistance(dHash, otherImg.getImageHash());
                    if (distance <= ImageHashUtil.DUPLICATE_HAMMING_THRESHOLD) {
                        isDuplicate = true;
                        String owner = (otherImg.getRoom() != null && otherImg.getRoom().getLandlord() != null)
                                ? otherImg.getRoom().getLandlord().getFullName()
                                : "Chủ trọ khác";
                        warningMsg = String.format("CẢNH BÁO: Hình ảnh trùng khớp với tin của %s",
                                owner, distance);
                        log.warn("Upload ảnh trùng lặp: file={}, hash={}, duplicateWithImgId={}",
                                file.getOriginalFilename(), dHash, otherImg.getId());
                        break;
                    }
                }
            }

            String fileKey = fileInfo.getStoredFilename();
            String watermarkedUrl = "/api/v1/public/rooms/images/file/" + fileKey + "/watermarked";

            results.add(RoomImageUploadResponse.builder()
                    .fileKey(fileKey)
                    .originalFilename(fileInfo.getOriginalFilename())
                    .storagePath(fileInfo.getStoragePath())
                    .watermarkedUrl(watermarkedUrl)
                    .imageHash(dHash)
                    .duplicateWithOtherLandlord(isDuplicate)
                    .duplicateWarningMessage(warningMsg)
                    .build());
        }

        return results;
    }

    @Override
    @Transactional
    public void deleteRoom(Long roomId) {
        Long landlordId = SecurityUtils.getCurrentUserId();
        log.info("Xóa phòng trọ id: {} của chủ trọ: {}", roomId, landlordId);

        Room room = roomRepository.findByIdAndBuildingLandlordId(roomId, landlordId)
                .orElseThrow(() -> new BaseException(ErrorCode.ROOM_NOT_FOUND));

        // Kiểm tra lịch sử hợp đồng
        boolean hasContracts = contractRepository.existsByRoomIdAndStatus(roomId, ContractStatus.ACTIVE);
        if (hasContracts || !contractRepository.findByRoomId(roomId).isEmpty()) {
            throw new BaseException(ErrorCode.ROOM_HAS_HISTORY);
        }

        // Xóa dữ liệu phụ thuộc (audit log, ảnh, dịch vụ gắn phòng) trước khi xóa phòng
        // để tránh TransientObjectException
        roomAuditLogRepository.deleteByRoomId(roomId);
        roomImageRepository.deleteByRoomId(roomId);
        if (room.getImages() != null) {
            room.getImages().clear();
        }
        if (room.getServices() != null) {
            room.getServices().clear();
        }

        roomRepository.delete(room);
    }

    private List<RoomImage> buildRoomImages(Room room, List<String> urls, List<String> hashes) {
        if (urls == null || urls.isEmpty()) {
            return List.of();
        }
        List<RoomImage> images = new ArrayList<>(urls.size());
        for (int i = 0; i < urls.size(); i++) {
            String imgUrl = urls.get(i);
            String hash = (hashes != null && i < hashes.size()) ? hashes.get(i) : null;
            String fileKey = null;
            String storagePath = null;

            if (imgUrl.contains("/rooms/images/file/")) {
                int start = imgUrl.indexOf("/rooms/images/file/") + "/rooms/images/file/".length();
                int end = imgUrl.indexOf("/watermarked", start);
                if (end > start) {
                    fileKey = imgUrl.substring(start, end);
                    storagePath = "rooms/" + fileKey;
                }
            }

            images.add(RoomImage.builder()
                    .room(room)
                    .imageUrl(imgUrl)
                    .displayOrder(i)
                    .imageHash(hash)
                    .fileKey(fileKey)
                    .storagePath(storagePath)
                    .build());
        }
        return images;
    }

    private String truncateReason(String reason) {
        if (reason == null || reason.length() <= 500) {
            return reason;
        }
        return reason.substring(0, 497) + "...";
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<RoomResponse> searchRooms(PublicRoomSearchRequest request) {
        Pageable pageable = request.toPageable();

        Page<Room> roomPage = roomRepository.searchPublicRooms(request, pageable);
        Page<RoomResponse> responsePage = roomPage.map(RoomResponse::publicView);
        return PageResponse.from(responsePage);
    }

    @Override
    @Transactional(readOnly = true)
    public RoomResponse getRoomDetail(Long id) {
        Room room = roomRepository.findById(id)
                .orElseThrow(() -> new BaseException(ErrorCode.ROOM_NOT_FOUND, "Không tìm thấy thông tin phòng trọ"));

        if (!Boolean.TRUE.equals(room.getIsPublic())) {
            throw new BaseException(ErrorCode.ROOM_NOT_FOUND, "Phòng trọ này hiện chưa được mở công khai");
        }

        var landlord = room.getBuilding() != null ? room.getBuilding().getLandlord() : room.getLandlord();
        if (landlord != null && (landlord.getStatus() == com.doan.core.business.enums.UserStatus.LOCKED
                || !Boolean.TRUE.equals(landlord.getEnabled()))) {
            throw new BaseException(ErrorCode.ROOM_NOT_FOUND, "Phòng trọ này hiện không khả dụng");
        }

        return RoomResponse.publicView(room);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RoomResponse> getModerationRooms(String moderationStatus, Integer minRiskScore) {
        return roomRepository.findModerationRooms(moderationStatus, minRiskScore)
                .stream()
                .map(RoomResponse::fromEntity)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public RoomModerationDetailResponse getRoomModerationDetail(Long roomId) {
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new BaseException(ErrorCode.ROOM_NOT_FOUND));

        RoomRiskEvaluationResult riskEvaluation = null;
        if (room.getRiskEvaluationDetails() != null && !room.getRiskEvaluationDetails().isBlank()) {
            try {
                riskEvaluation = objectMapper.readValue(room.getRiskEvaluationDetails(),
                        RoomRiskEvaluationResult.class);
            } catch (Exception e) {
                log.warn("Không thể giải mã riskEvaluationDetails của phòng ID: {}", roomId, e);
            }
        }

        return RoomModerationDetailResponse.builder()
                .room(RoomResponse.fromEntity(room))
                .riskEvaluation(riskEvaluation)
                .auditLogs(roomAuditLogService.getRoomAuditLogs(roomId))
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<RoomAuditLogResponse> getRoomAuditLogs(Long roomId) {
        return roomAuditLogService.getRoomAuditLogs(roomId);
    }

    @Override
    @Transactional
    public RoomResponse approveRoom(Long roomId) {
        return applyModerationDecision(
                roomId,
                "APPROVED",
                RoomStatus.AVAILABLE,
                true,
                "Quản trị viên đã phê duyệt tin đăng hợp lệ",
                "MODERATION_APPROVED",
                "Phê duyệt công khai hiển thị trên toàn sàn");
    }

    @Override
    @Transactional
    public RoomResponse rejectRoom(Long roomId, String reason) {
        String resolvedReason = (reason != null && !reason.isBlank())
                ? reason.trim()
                : "Tin đăng vi phạm tiêu chuẩn cộng đồng hoặc có dấu hiệu rủi ro cao";
        return applyModerationDecision(
                roomId,
                "REJECTED",
                RoomStatus.STOPPED,
                false,
                resolvedReason,
                "MODERATION_REJECTED",
                "Quản trị viên từ chối tin đăng: " + resolvedReason);
    }

    private RoomResponse applyModerationDecision(
            Long roomId,
            String moderationStatus,
            RoomStatus targetStatus,
            boolean isPublic,
            String reason,
            String auditAction,
            String auditNote) {
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new BaseException(ErrorCode.ROOM_NOT_FOUND));

        Long currentUserId = SecurityUtils.getCurrentUserId();
        User admin = userRepository.findById(currentUserId).orElse(null);

        String oldStatus = room.getStatus() != null ? room.getStatus().name() : null;
        String oldModStatus = room.getModerationStatus();

        room.setModerationStatus(moderationStatus);
        room.setModerationReason(reason);
        room.setStatus(targetStatus);
        room.setIsPublic(isPublic);
        room.setModeratedAt(java.time.LocalDateTime.now());
        room.setModeratedBy(admin);

        Room saved = roomRepository.save(room);

        if (admin != null) {
            roomAuditLogService.logAction(
                    saved,
                    admin,
                    auditAction,
                    oldStatus,
                    saved.getStatus() != null ? saved.getStatus().name() : null,
                    oldModStatus,
                    saved.getModerationStatus(),
                    saved.getRiskScore(),
                    reason,
                    auditNote);
        }

        notifyModerationDecision(saved, moderationStatus, reason);

        log.info("Admin ID [{}] thực hiện {} cho phòng ID [{}]", currentUserId, auditAction, roomId);
        return RoomResponse.fromEntity(saved);
    }

    private void notifyPendingModerationIfNeeded(Room room, String previousModerationStatus) {
        if (notificationRepository == null || room == null || room.getId() == null) {
            return;
        }
        if (!"PENDING_REVIEW".equals(room.getModerationStatus())
                || "PENDING_REVIEW".equals(previousModerationStatus)) {
            return;
        }

        List<Notification> notifications = new ArrayList<>();
        User landlord = resolveRoomLandlord(room);
        String reasonSuffix = (room.getModerationReason() != null && !room.getModerationReason().isBlank())
                ? " Chi tiết: " + room.getModerationReason()
                : "";

        if (landlord != null) {
            notifications.add(buildRoomNotification(
                    landlord,
                    "Phòng " + room.getName() + " đang chờ kiểm duyệt",
                    String.format(
                            "Tin đăng phòng \"%s\" đã được chuyển sang hàng chờ Quản trị viên kiểm duyệt trước khi hiển thị công khai.%s",
                            room.getName(), reasonSuffix),
                    room.getId()));
        }

        List<User> admins = userRepository.findByRoleAndStatusAndEnabledTrue(Role.ROLE_ADMIN, UserStatus.ACTIVE);
        if (admins != null && !admins.isEmpty()) {
            int riskScore = room.getRiskScore() != null ? room.getRiskScore() : 0;
            String adminTitle = "Phòng trọ mới cần kiểm duyệt: " + room.getName();
            String adminContent = String.format(
                    "Phòng \"%s\" (điểm rủi ro: %d/100) đang chờ Quản trị viên kiểm duyệt.%s",
                    room.getName(), riskScore, reasonSuffix);
            for (User admin : admins) {
                notifications.add(buildRoomNotification(admin, adminTitle, adminContent, room.getId()));
            }
        }

        if (!notifications.isEmpty()) {
            notificationRepository.saveAll(notifications);
        }
    }

    private void notifyModerationDecision(Room room, String moderationStatus, String reason) {
        if (notificationRepository == null || room == null || room.getId() == null) {
            return;
        }
        User landlord = resolveRoomLandlord(room);
        if (landlord == null) {
            return;
        }

        boolean isApproved = "APPROVED".equals(moderationStatus);
        String title = isApproved
                ? "Phòng " + room.getName() + " đã được duyệt"
                : "Phòng " + room.getName() + " bị từ chối kiểm duyệt";
        String content = isApproved
                ? String.format("Tin đăng phòng \"%s\" đã được Quản trị viên phê duyệt và hiển thị công khai trên sàn.",
                        room.getName())
                : String.format("Tin đăng phòng \"%s\" đã bị Quản trị viên từ chối kiểm duyệt. Lý do: %s",
                        room.getName(), reason);

        notificationRepository.save(buildRoomNotification(landlord, title, content, room.getId()));
    }

    private User resolveRoomLandlord(Room room) {
        if (room.getLandlord() != null) {
            return room.getLandlord();
        }
        return room.getBuilding() != null ? room.getBuilding().getLandlord() : null;
    }

    private Notification buildRoomNotification(User recipient, String title, String content, Long roomId) {
        return Notification.builder()
                .user(recipient)
                .title(title)
                .content(content)
                .notificationType(NotificationType.SYSTEM)
                .relatedEntityType("ROOM")
                .relatedEntityId(roomId)
                .isRead(false)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] getWatermarkedImageByFileKey(String fileKey) {
        log.debug("Yêu cầu xem ảnh watermarked theo fileKey: {}", fileKey);

        RoomImage roomImage = roomImageRepository.findByFileKey(fileKey).orElse(null);
        String storagePath = (roomImage != null && roomImage.getStoragePath() != null)
                ? roomImage.getStoragePath()
                : "rooms/" + fileKey;

        return renderWatermarkedImage(storagePath);
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] getWatermarkedImageById(Long id) {
        log.debug("Yêu cầu xem ảnh watermarked theo ID: {}", id);

        RoomImage roomImage = roomImageRepository.findById(id)
                .orElseThrow(() -> new BaseException(ErrorCode.FILE_NOT_FOUND, "Không tìm thấy hình ảnh phòng"));

        String storagePath = roomImage.getStoragePath();
        if (storagePath == null || storagePath.isBlank()) {
            if (roomImage.getImageUrl() != null && roomImage.getImageUrl().startsWith("http")) {
                try (InputStream in = new java.net.URI(roomImage.getImageUrl()).toURL().openStream()) {
                    return ImageWatermarkUtil.applyWatermark(in);
                } catch (Exception e) {
                    log.error("Không thể tải và watermark ảnh từ URL ngoài: {}", roomImage.getImageUrl(), e);
                    throw new BaseException(ErrorCode.FILE_NOT_FOUND, "Không thể đọc tệp tin hình ảnh");
                }
            }
            throw new BaseException(ErrorCode.FILE_NOT_FOUND, "Đường dẫn tệp tin không tồn tại");
        }

        return renderWatermarkedImage(storagePath);
    }

    private byte[] renderWatermarkedImage(String storagePath) {
        try {
            Resource resource = fileStorageService.loadSecureFileAsResource(storagePath);
            if (!resource.exists() || !resource.isReadable()) {
                log.warn("Không tìm thấy tệp ảnh vật lý tại: {}", storagePath);
                throw new BaseException(ErrorCode.FILE_NOT_FOUND, "Tệp ảnh không tồn tại trên hệ thống");
            }

            try (InputStream is = resource.getInputStream()) {
                return ImageWatermarkUtil.applyWatermark(is);
            }
        } catch (BaseException be) {
            throw be;
        } catch (Exception e) {
            log.error("Lỗi khi xử lý đóng dấu watermark cho tệp: {}", storagePath, e);
            throw new BaseException(ErrorCode.FILE_STORAGE_ERROR, "Không thể xử lý đóng dấu bản quyền cho ảnh");
        }
    }
}
