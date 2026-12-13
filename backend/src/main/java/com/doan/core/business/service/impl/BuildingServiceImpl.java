package com.doan.core.business.service.impl;

import com.doan.core.business.dto.building.BuildingFilterRequest;
import com.doan.core.business.dto.building.BuildingRequest;
import com.doan.core.business.dto.building.BuildingResponse;
import com.doan.core.business.entity.Building;
import com.doan.core.business.entity.Room;
import com.doan.core.business.enums.ContractStatus;
import com.doan.core.business.enums.RoomStatus;
import com.doan.core.business.entity.User;
import java.util.List;
import com.doan.core.business.repository.BuildingRepository;
import com.doan.core.business.repository.ContractRepository;
import com.doan.core.business.repository.RoomRepository;
import com.doan.core.business.repository.UserRepository;
import com.doan.core.business.service.BuildingService;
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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class BuildingServiceImpl implements BuildingService {

    private final BuildingRepository buildingRepository;
    private final RoomRepository roomRepository;
    private final ContractRepository contractRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<BuildingResponse> getBuildings(BuildingFilterRequest filter) {
        Long landlordId = SecurityUtils.getCurrentUserId();
        if (filter == null) {
            filter = new BuildingFilterRequest();
        }
        String kw = filter.getResolvedKeyword();
        log.info("Lấy danh sách tòa nhà cho chủ trọ id: {}, từ khóa: {}", landlordId, kw);

        Pageable pageable = filter.toPageable();
        Page<Building> buildingsPage = buildingRepository.filterBuildings(landlordId, kw, pageable);

        Page<BuildingResponse> dtoPage = buildingsPage.map(this::mapToResponse);
        return PageResponse.from(dtoPage);
    }

    @Override
    @Transactional(readOnly = true)
    public BuildingResponse getBuildingById(Long buildingId) {
        Long landlordId = SecurityUtils.getCurrentUserId();
        log.info("Lấy chi tiết tòa nhà id: {} cho chủ trọ id: {}", buildingId, landlordId);

        Building building = buildingRepository.findByIdAndLandlordId(buildingId, landlordId)
                .orElseThrow(() -> new BaseException(ErrorCode.BUILDING_NOT_FOUND));

        return mapToResponse(building);
    }

    @Override
    @Transactional
    public BuildingResponse createBuilding(BuildingRequest request) {
        Long landlordId = SecurityUtils.getCurrentUserId();
        log.info("Tạo mới tòa nhà tên: {} cho chủ trọ id: {}", request.getName(), landlordId);

        if (request.getName() == null || request.getName().trim().isBlank()) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Tên tòa nhà không được để trống");
        }
        if (request.getAddressDetail() == null || request.getAddressDetail().trim().isBlank()) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Địa chỉ chi tiết không được để trống");
        }
        if (request.getNumFloors() != null && request.getNumFloors() <= 0) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Số tầng tòa nhà phải lớn hơn 0");
        }

        VietnamLocationConstants.validateLocation(request.getProvinceId(), request.getWardId());

        User landlord = userRepository.findById(landlordId)
                .orElseThrow(() -> new BaseException(ErrorCode.USER_NOT_FOUND));

        Building building = Building.builder()
                .landlord(landlord)
                .name(request.getName().trim())
                .provinceId(request.getProvinceId())
                .wardId(request.getWardId())
                .addressDetail(request.getAddressDetail().trim())
                .numFloors(request.getNumFloors())
                .generalRules(request.getGeneralRules())
                .latitude(request.getLatitude())
                .longitude(request.getLongitude())
                .build();

        Building saved = buildingRepository.save(building);
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public BuildingResponse updateBuilding(Long buildingId, BuildingRequest request) {
        Long landlordId = SecurityUtils.getCurrentUserId();
        log.info("Cập nhật tòa nhà id: {} cho chủ trọ id: {}", buildingId, landlordId);

        if (request.getName() == null || request.getName().trim().isBlank()) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Tên tòa nhà không được để trống");
        }
        if (request.getAddressDetail() == null || request.getAddressDetail().trim().isBlank()) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Địa chỉ chi tiết không được để trống");
        }
        if (request.getNumFloors() != null && request.getNumFloors() <= 0) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Số tầng tòa nhà phải lớn hơn 0");
        }

        Building building = buildingRepository.findByIdAndLandlordId(buildingId, landlordId)
                .orElseThrow(() -> new BaseException(ErrorCode.BUILDING_NOT_FOUND));

        VietnamLocationConstants.validateLocation(request.getProvinceId(), request.getWardId());

        building.setName(request.getName().trim());
        building.setProvinceId(request.getProvinceId());
        building.setWardId(request.getWardId());
        building.setAddressDetail(request.getAddressDetail().trim());
        building.setNumFloors(request.getNumFloors());
        building.setGeneralRules(request.getGeneralRules());
        if (request.getLatitude() != null) {
            building.setLatitude(request.getLatitude());
        }
        if (request.getLongitude() != null) {
            building.setLongitude(request.getLongitude());
        }

        Building updated = buildingRepository.save(building);

        // Tự động đồng bộ địa chỉ và tọa độ mới của tòa nhà sang tất cả các phòng trọ
        // trực thuộc
        List<Room> rooms = roomRepository.findByBuildingId(buildingId);
        for (Room room : rooms) {
            room.setProvinceId(building.getProvinceId());
            room.setWardId(building.getWardId());
            room.setAddressDetail(building.getAddressDetail());
            if (building.getLatitude() != null) {
                room.setLatitude(building.getLatitude());
            }
            if (building.getLongitude() != null) {
                room.setLongitude(building.getLongitude());
            }
        }
        roomRepository.saveAll(rooms);
        log.info("Đã đồng bộ địa chỉ mới của tòa nhà id: {} sang {} phòng trọ trực thuộc", buildingId, rooms.size());

        return mapToResponse(updated);
    }

    @Override
    @Transactional
    public void deleteBuilding(Long buildingId) {
        Long landlordId = SecurityUtils.getCurrentUserId();
        log.info("Xóa tòa nhà id: {} của chủ trọ: {}", buildingId, landlordId);

        Building building = buildingRepository.findByIdAndLandlordId(buildingId, landlordId)
                .orElseThrow(() -> new BaseException(ErrorCode.BUILDING_NOT_FOUND));

        // Kiểm tra xem tòa nhà có phòng đang có khách thuê hoặc hợp đồng hiệu lực hay
        // không
        long occupiedCount = roomRepository.countByBuildingIdAndStatus(buildingId, RoomStatus.OCCUPIED);
        if (occupiedCount > 0
                || contractRepository.existsByRoomBuildingIdAndStatus(buildingId, ContractStatus.ACTIVE)) {
            throw new BaseException(ErrorCode.BUILDING_HAS_ACTIVE_ROOMS);
        }

        // Kiểm tra lịch sử hợp đồng của các phòng thuộc tòa nhà (tránh lỗi khóa ngoại
        // DB)
        if (contractRepository.existsByRoomBuildingId(buildingId)) {
            throw new BaseException(ErrorCode.BAD_REQUEST,
                    "Tòa nhà có phòng đã từng phát sinh hợp đồng thuê, không thể xóa vĩnh viễn");
        }

        // Chặn xóa khi tòa nhà vẫn còn phòng trực thuộc (DB ràng buộc ON DELETE
        // RESTRICT)
        if (roomRepository.countByBuildingId(buildingId) > 0) {
            throw new BaseException(ErrorCode.BUILDING_HAS_ACTIVE_ROOMS);
        }

        buildingRepository.delete(building);
    }

    private BuildingResponse mapToResponse(Building building) {
        long totalRooms = roomRepository.countByBuildingId(building.getId());
        long occupiedRooms = roomRepository.countByBuildingIdAndStatus(building.getId(), RoomStatus.OCCUPIED);
        long availableRooms = roomRepository.countByBuildingIdAndStatus(building.getId(), RoomStatus.AVAILABLE);

        return BuildingResponse.fromEntity(building, totalRooms, occupiedRooms, availableRooms);
    }
}
