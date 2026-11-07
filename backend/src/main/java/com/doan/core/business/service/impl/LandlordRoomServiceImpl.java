package com.doan.core.business.service.impl;

import com.doan.core.business.dto.landlord.room.RoomFilterRequest;
import com.doan.core.business.dto.landlord.room.RoomRequest;
import com.doan.core.business.dto.landlord.room.RoomResponse;
import com.doan.core.business.entity.Building;
import com.doan.core.business.entity.Room;
import com.doan.core.business.entity.RoomImage;
import com.doan.core.business.entity.User;
import com.doan.core.business.entity.UtilityService;
import com.doan.core.business.enums.ContractStatus;
import com.doan.core.business.enums.RoomStatus;
import com.doan.core.business.repository.BuildingRepository;
import com.doan.core.business.repository.ContractRepository;
import com.doan.core.business.repository.RoomRepository;
import com.doan.core.business.repository.UserRepository;
import com.doan.core.business.repository.UtilityServiceRepository;
import com.doan.core.business.service.LandlordRoomService;
import com.doan.core.common.constant.RoomAmenityConstants;
import com.doan.core.common.constant.VietnamLocationConstants;
import com.doan.core.common.data.PageResponse;
import com.doan.core.common.exception.BaseException;
import com.doan.core.common.exception.ErrorCode;
import com.doan.core.common.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class LandlordRoomServiceImpl implements LandlordRoomService {

    private final RoomRepository roomRepository;
    private final BuildingRepository buildingRepository;
    private final ContractRepository contractRepository;
    private final UtilityServiceRepository utilityServiceRepository;
    private final UserRepository userRepository;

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

        User landlord = userRepository.findById(landlordId)
                .orElse(building != null ? building.getLandlord() : null);

        int amenitiesMask = (request.getAmenities() != null && !request.getAmenities().isEmpty())
                ? RoomAmenityConstants.encode(request.getAmenities())
                : 0;

        List<UtilityService> services = new ArrayList<>();
        if (request.getServiceIds() != null && !request.getServiceIds().isEmpty()) {
            services = utilityServiceRepository.findAllByIdInAndLandlordId(request.getServiceIds(), landlordId);
        }

        BigDecimal lat = request.getLatitude();
        BigDecimal lng = request.getLongitude();
        if (building != null) {
            if (lat == null) {
                lat = building.getLatitude();
            }
            if (lng == null) {
                lng = building.getLongitude();
            }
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
                .maxCapacity(request.getMaxCapacity())
                .currentOccupancy(0)
                .furnishingLevel(request.getFurnishingLevel() != null ? request.getFurnishingLevel() : "BASIC")
                .services(services)
                .description(request.getDescription())
                .status(RoomStatus.AVAILABLE)
                .coverImageUrl(cover)
                .latitude(lat)
                .longitude(lng)
                .isPublic(request.getIsPublic() == null || Boolean.TRUE.equals(request.getIsPublic()))
                .build();

        if (request.getImageUrls() != null && !request.getImageUrls().isEmpty()) {
            List<RoomImage> images = new ArrayList<>();
            for (int i = 0; i < request.getImageUrls().size(); i++) {
                images.add(RoomImage.builder()
                        .room(room)
                        .imageUrl(request.getImageUrls().get(i))
                        .displayOrder(i)
                        .build());
            }
            room.setImages(images);
        }

        Room saved = roomRepository.save(room);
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
        if (newStatus != null) {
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

        if (request.getIsPublic() != null) {
            room.setIsPublic(request.getIsPublic());
        }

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
            for (int i = 0; i < request.getImageUrls().size(); i++) {
                room.getImages().add(RoomImage.builder()
                        .room(room)
                        .imageUrl(request.getImageUrls().get(i))
                        .displayOrder(i)
                        .build());
            }
        }

        Room updated = roomRepository.save(room);
        return RoomResponse.fromEntity(updated);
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
}
