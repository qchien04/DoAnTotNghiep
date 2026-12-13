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
import com.doan.core.business.entity.Room;
import com.doan.core.business.entity.RoomImage;
import com.doan.core.business.entity.User;
import com.doan.core.business.entity.UtilityService;
import com.doan.core.business.enums.ContractStatus;
import com.doan.core.business.enums.RoomStatus;
import com.doan.core.business.repository.BuildingRepository;
import com.doan.core.business.repository.ContractRepository;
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
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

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
    private final RoomRiskScoringService roomRiskScoringService;
    private final FileStorageService fileStorageService;
    private final ObjectMapper objectMapper;
    private final RoomAuditLogService roomAuditLogService;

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
        Page<Room> rooms = roomRepository.filterRooms(landlordId, filter.getBuildingId(), filter.getFloor(), filter.getStatus(), kw, pageable);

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
    @Transactional
    public RoomResponse createRoom(RoomRequest request) {
        Long landlordId = SecurityUtils.getCurrentUserId();
        log.info("Tạo mới phòng trọ: {} tại tòa: {} cho chủ trọ: {}", request.getName(), request.getBuildingId(),
                landlordId);

        if (request.getName() == null || request.getName().trim().isBlank()) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Tên phòng không được để trống");
        }
        if (request.getListedPrice() == null || request.getListedPrice() <= 0) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Giá thuê phòng phải lớn hơn 0");
        }
        if (request.getStandardDeposit() != null && request.getStandardDeposit() < 0) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Tiền cọc phòng không được là số âm");
        }
        if (request.getMaxCapacity() != null && request.getMaxCapacity() <= 0) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Sức chứa tối đa của phòng phải lớn hơn 0");
        }
        if (request.getArea() != null && request.getArea().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Diện tích phòng phải lớn hơn 0");
        }

        com.doan.core.business.entity.User landlord = userRepository.findById(landlordId)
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
            if (wardId == null) {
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

        // Đánh giá điểm rủi ro tin đăng phòng trọ (Rule-based risk score & đối soát dHash trộm ảnh)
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

        Room room = Room.builder()
                .building(building)
                .landlord(landlord)
                .provinceId(provinceId)
                .wardId(wardId)
                .amenitiesMask(amenitiesMask)
                .addressDetail(addressDetail)
                .name(request.getName().trim())
                .floor(request.getFloor() != null ? request.getFloor() : 1)
                .area(request.getArea())
                .listedPrice(request.getListedPrice())
                .standardDeposit(request.getStandardDeposit())
                .riskScore(riskResult.getTotalRiskScore())
                .riskEvaluationDetails(riskDetailsJson)
                .moderationStatus(riskResult.getModerationAction())
                .moderationReason(riskResult.getModerationReason())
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

        if (request.getImageUrls() != null && !request.getImageUrls().isEmpty()) {
            List<RoomImage> images = new ArrayList<>();
            List<String> urls = request.getImageUrls();
            List<String> hashes = request.getImageHashes();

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
                        storagePath = "rooms/" + fileKey + ".jpg";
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
            room.setImages(images);
        }

        Room saved = roomRepository.save(room);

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
                createSummary
        );

        // Trường hợp phát hiện trộm ảnh chủ trọ khác: Khóa tin B ngay lập tức và ném lỗi 403 Forbidden
        if (riskResult.isHasStolenImages()) {
            log.warn("KHÓA TIN ĐĂNG B DO TRỘM ẢNH: RoomId={}, LandlordId={}", saved.getId(), landlordId);
            throw new BaseException(ErrorCode.ROOM_STOLEN_IMAGES_DETECTED, riskResult.getModerationReason());
        }

        // Trường hợp điểm rủi ro quá cao (> 60 điểm): Từ chối duyệt và thông báo lỗi
        if (riskResult.getTotalRiskScore() > 60) {
            log.warn("TỪ CHỐI TIN ĐĂNG DO ĐIỂM RỦI RO CAO: RoomId={}, Score={}", saved.getId(), riskResult.getTotalRiskScore());
            throw new BaseException(ErrorCode.ROOM_CONTENT_RISK_REJECTED, riskResult.getModerationReason());
        }

        return RoomResponse.fromEntity(saved);
    }

    @Override
    @Transactional
    public RoomResponse updateRoom(Long roomId, RoomRequest request) {
        Long landlordId = SecurityUtils.getCurrentUserId();
        log.info("Cập nhật phòng trọ id: {} của chủ trọ: {}", roomId, landlordId);

        if (request.getName() == null || request.getName().trim().isBlank()) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Tên phòng không được để trống");
        }
        if (request.getListedPrice() != null && request.getListedPrice() <= 0) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Giá thuê phòng phải lớn hơn 0");
        }
        if (request.getStandardDeposit() != null && request.getStandardDeposit() < 0) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Tiền cọc phòng không được là số âm");
        }
        if (request.getMaxCapacity() != null && request.getMaxCapacity() <= 0) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Sức chứa tối đa của phòng phải lớn hơn 0");
        }
        if (request.getArea() != null && request.getArea().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Diện tích phòng phải lớn hơn 0");
        }

        Room room = roomRepository.findByIdAndBuildingLandlordId(roomId, landlordId)
                .orElseThrow(() -> new BaseException(ErrorCode.ROOM_NOT_FOUND));

        String oldStatus = room.getStatus() != null ? room.getStatus().name() : null;
        String oldModStatus = room.getModerationStatus();
        Long oldPrice = room.getListedPrice();
        String oldName = room.getName();

        // Kiểm tra nếu phòng bị khóa do trộm ảnh vi phạm bản quyền
        if ("LOCKED_STOLEN_IMAGES".equalsIgnoreCase(room.getModerationStatus())) {
            log.warn("Chủ trọ ID [{}] cố gắng chỉnh sửa phòng bị khóa vi phạm bản quyền ID [{}]", landlordId, roomId);
            throw new BaseException(ErrorCode.ROOM_LOCKED_MODERATION,
                    "Phòng trọ này đang bị khóa do vi phạm sao chép ảnh của chủ trọ khác. Vui lòng liên hệ Quản trị viên để được hỗ trợ.");
        }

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

        // Ngoại lệ: Phòng đang có hợp đồng hiệu lực thì không được chuyển sang trạng
        // thái "AVAILABLE"
        if (newStatus == RoomStatus.AVAILABLE && room.getStatus() != RoomStatus.AVAILABLE) {
            boolean hasActiveContract = contractRepository.existsByRoomIdAndStatus(roomId, ContractStatus.ACTIVE);
            if (hasActiveContract) {
                throw new BaseException(ErrorCode.ROOM_HAS_ACTIVE_CONTRACT);
            }
        }

        room.setBuilding(building);

        Integer provinceId = request.getProvinceId();
        Integer wardId = request.getWardId();
        if (building != null) {
            if (provinceId == null) {
                provinceId = building.getProvinceId();
            }
            if (wardId == null) {
                wardId = building.getWardId();
            }
        }

        Integer targetProvinceId = provinceId != null ? provinceId : room.getProvinceId();
        Integer targetWardId = wardId != null ? wardId : room.getWardId();
        VietnamLocationConstants.validateLocation(targetProvinceId, targetWardId);

        if (provinceId != null) {
            room.setProvinceId(provinceId);
        }
        if (wardId != null) {
            room.setWardId(wardId);
        }

        if (request.getAddressDetail() != null && !request.getAddressDetail().isBlank()) {
            room.setAddressDetail(request.getAddressDetail());
        } else if (building != null) {
            room.setAddressDetail(building.getAddressDetail());
        }

        room.setName(request.getName().trim());
        room.setFloor(request.getFloor() != null ? request.getFloor() : 1);
        room.setArea(request.getArea());
        room.setListedPrice(request.getListedPrice());
        room.setStandardDeposit(request.getStandardDeposit());
        room.setRiskScore(riskResult.getTotalRiskScore());
        room.setRiskEvaluationDetails(riskDetailsJson);
        room.setModerationStatus(riskResult.getModerationAction());
        room.setModerationReason(riskResult.getModerationReason());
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

        if (request.getImageUrls() != null) {
            room.getImages().clear();
            List<String> urls = request.getImageUrls();
            List<String> hashes = request.getImageHashes();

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
                        storagePath = "rooms/" + fileKey + ".jpg";
                    }
                }

                room.getImages().add(RoomImage.builder()
                        .room(room)
                        .imageUrl(imgUrl)
                        .displayOrder(i)
                        .imageHash(hash)
                        .fileKey(fileKey)
                        .storagePath(storagePath)
                        .build());
            }
        }

        Room updated = roomRepository.save(room);

        // Ghi Audit Log cập nhật tin đăng
        com.doan.core.business.entity.User actor = userRepository.findById(landlordId).orElse(null);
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
                    updateSummary
            );
        }

        // Trường hợp phát hiện trộm ảnh chủ trọ khác: Khóa tin B ngay lập tức và ném lỗi 403 Forbidden
        if (riskResult.isHasStolenImages()) {
            log.warn("CẬP NHẬT: KHÓA TIN ĐĂNG B DO TRỘM ẢNH: RoomId={}, LandlordId={}", updated.getId(), landlordId);
            throw new BaseException(ErrorCode.ROOM_STOLEN_IMAGES_DETECTED, riskResult.getModerationReason());
        }

        // Trường hợp điểm rủi ro quá cao (> 60 điểm): Từ chối duyệt và thông báo lỗi
        if (riskResult.getTotalRiskScore() > 60) {
            log.warn("CẬP NHẬT: TỪ CHỐI TIN ĐĂNG DO ĐIỂM RỦI RO CAO: RoomId={}, Score={}", updated.getId(), riskResult.getTotalRiskScore());
            throw new BaseException(ErrorCode.ROOM_CONTENT_RISK_REJECTED, riskResult.getModerationReason());
        }

        return RoomResponse.fromEntity(updated);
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
            if (file.isEmpty()) continue;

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
                    if (otherImg.getImageHash() == null) continue;
                    int distance = ImageHashUtil.calculateHammingDistance(dHash, otherImg.getImageHash());
                    if (distance <= ImageHashUtil.DUPLICATE_HAMMING_THRESHOLD) {
                        isDuplicate = true;
                        String owner = (otherImg.getRoom() != null && otherImg.getRoom().getLandlord() != null)
                                ? otherImg.getRoom().getLandlord().getFullName() : "Chủ trọ khác";
                        warningMsg = String.format("CẢNH BÁO: Hình ảnh trùng khớp với tin của %s (Hamming: %d). Nếu đăng tin, bài sẽ bị khóa do vi phạm bản quyền!",
                                owner, distance);
                        log.warn("Upload ảnh trùng lặp: file={}, hash={}, duplicateWithImgId={}",
                                file.getOriginalFilename(), dHash, otherImg.getId());
                        break;
                    }
                }
            }

            String watermarkedUrl = "/api/v1/public/rooms/images/file/" + fileInfo.getFileKey() + "/watermarked";

            results.add(RoomImageUploadResponse.builder()
                    .fileKey(fileInfo.getFileKey())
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

        roomRepository.delete(room);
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
                riskEvaluation = objectMapper.readValue(room.getRiskEvaluationDetails(), RoomRiskEvaluationResult.class);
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
                "Phê duyệt công khai hiển thị trên toàn sàn"
        );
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
                "Quản trị viên từ chối tin đăng: " + resolvedReason
        );
    }

    @Override
    @Transactional
    public RoomResponse unlockRoom(Long roomId) {
        return applyModerationDecision(
                roomId,
                "APPROVED",
                RoomStatus.AVAILABLE,
                true,
                "Quản trị viên đã xác minh và mở khóa hình ảnh chính chủ",
                "MODERATION_UNLOCKED",
                "Đã xác minh chính chủ và mở khóa hiển thị tin đăng"
        );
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
                    auditNote
            );
        }

        log.info("Admin ID [{}] thực hiện {} cho phòng ID [{}]", currentUserId, auditAction, roomId);
        return RoomResponse.fromEntity(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] getWatermarkedImageByFileKey(String fileKey) {
        log.debug("Yêu cầu xem ảnh watermarked theo fileKey: {}", fileKey);

        RoomImage roomImage = roomImageRepository.findByFileKey(fileKey).orElse(null);
        String storagePath = (roomImage != null && roomImage.getStoragePath() != null)
                ? roomImage.getStoragePath()
                : "rooms/" + fileKey + ".jpg";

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
