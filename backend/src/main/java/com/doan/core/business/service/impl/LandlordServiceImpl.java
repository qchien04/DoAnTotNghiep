package com.doan.core.business.service.impl;

import com.doan.core.business.dto.room.RoomResponse;
import com.doan.core.business.dto.user.PublicLandlordResponse;
import com.doan.core.business.entity.Room;
import com.doan.core.business.entity.User;
import com.doan.core.business.repository.BuildingRepository;
import com.doan.core.business.repository.RoomRepository;
import com.doan.core.business.repository.UserRepository;
import com.doan.core.business.service.LandlordService;
import com.doan.core.common.constant.VietnamLocationConstants;
import com.doan.core.common.data.PageResponse;
import com.doan.core.common.exception.BaseException;
import com.doan.core.common.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LandlordServiceImpl implements LandlordService {

    private final UserRepository userRepository;
    private final RoomRepository roomRepository;
    private final BuildingRepository buildingRepository;

    @Override
    public PageResponse<PublicLandlordResponse> searchLandlords(String keyword, Boolean verifiedOnly, int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 50);
        Pageable pageable = PageRequest.of(
                safePage,
                safeSize,
                Sort.by(Sort.Order.desc("landlordVerified"), Sort.Order.desc("id"))
        );

        String cleanKeyword = keyword != null ? keyword.trim() : null;
        Page<User> landlordPage = userRepository.filterPublicLandlords(cleanKeyword, verifiedOnly, pageable);

        List<Long> landlordIds = landlordPage.getContent().stream()
                .map(User::getId)
                .toList();

        if (landlordIds.isEmpty()) {
            return PageResponse.from(landlordPage.map(u -> toResponse(u, 0L, 0L, Collections.emptyList(), null)));
        }

        Map<Long, Long> roomCountMap = loadAvailableRoomCounts(landlordIds);
        Map<Long, BuildingAggregate> buildingMap = loadBuildingAggregates(landlordIds);

        Page<PublicLandlordResponse> dtoPage = landlordPage.map(user -> {
            long availableCount = roomCountMap.getOrDefault(user.getId(), 0L);
            BuildingAggregate agg = buildingMap.get(user.getId());
            long buildingCount = agg != null ? agg.buildingCount : 0L;
            List<String> areas = agg != null ? new ArrayList<>(agg.areas) : Collections.emptyList();
            return toResponse(user, buildingCount, availableCount, areas, null);
        });

        return PageResponse.from(dtoPage);
    }

    @Override
    public PublicLandlordResponse getLandlordProfile(Long id) {
        User landlord = userRepository.findPublicLandlordById(id)
                .orElseThrow(() -> new BaseException(ErrorCode.USER_NOT_FOUND, "Không tìm thấy thông tin chủ trọ"));

        List<Long> singleId = List.of(landlord.getId());
        Map<Long, BuildingAggregate> buildingMap = loadBuildingAggregates(singleId);
        BuildingAggregate agg = buildingMap.get(landlord.getId());
        long buildingCount = agg != null ? agg.buildingCount : 0L;
        List<String> areas = agg != null ? new ArrayList<>(agg.areas) : Collections.emptyList();

        List<Room> publicRooms = roomRepository.findPublicAvailableRoomsByLandlordId(landlord.getId());
        List<RoomResponse> roomResponses = publicRooms.stream()
                .map(RoomResponse::publicView)
                .collect(Collectors.toList());

        return toResponse(landlord, buildingCount, roomResponses.size(), areas, roomResponses);
    }

    private Map<Long, Long> loadAvailableRoomCounts(List<Long> landlordIds) {
        Map<Long, Long> map = new HashMap<>();
        for (Object[] row : roomRepository.countPublicAvailableRoomsByLandlordIds(landlordIds)) {
            if (row != null && row.length >= 2 && row[0] != null && row[1] != null) {
                map.put(((Number) row[0]).longValue(), ((Number) row[1]).longValue());
            }
        }
        return map;
    }

    private Map<Long, BuildingAggregate> loadBuildingAggregates(List<Long> landlordIds) {
        Map<Long, BuildingAggregate> map = new HashMap<>();
        for (Object[] row : buildingRepository.findBuildingAreasByLandlordIds(landlordIds)) {
            if (row == null || row.length < 3 || row[0] == null) {
                continue;
            }
            Long llId = ((Number) row[0]).longValue();
            Integer provinceId = row[1] != null ? ((Number) row[1]).intValue() : null;
            Integer wardId = row[2] != null ? ((Number) row[2]).intValue() : null;

            BuildingAggregate agg = map.computeIfAbsent(llId, k -> new BuildingAggregate());
            agg.buildingCount++;
            String areaLabel = formatArea(wardId, provinceId);
            if (areaLabel != null && agg.areas.size() < 4) {
                agg.areas.add(areaLabel);
            }
        }
        return map;
    }

    private String formatArea(Integer wardId, Integer provinceId) {
        String ward = VietnamLocationConstants.getWardName(wardId);
        String province = VietnamLocationConstants.getProvinceName(provinceId);
        if (ward != null && province != null) {
            return ward + ", " + province;
        }
        return province != null ? province : ward;
    }

    private PublicLandlordResponse toResponse(User user,
                                              long buildingCount,
                                              long availableRoomsCount,
                                              List<String> areas,
                                              List<RoomResponse> rooms) {
        return PublicLandlordResponse.builder()
                .id(user.getId())
                .fullName(user.getFullName())
                .avatarUrl(user.getAvatarUrl())
                .phone(user.getPhone())
                .bio(user.getBio())
                .verified(Boolean.TRUE.equals(user.getLandlordVerified()))
                .hasBadWarning(user.getHasBadWarning())
                .warningCount(user.getWarningCount())
                .warningNote(user.getWarningNote())
                .verifiedAt(user.getLandlordVerifiedAt())
                .joinedAt(user.getCreatedAt())
                .buildingCount(buildingCount)
                .availableRoomsCount(availableRoomsCount)
                .areas(areas)
                .rooms(rooms)
                .build();
    }

    private static class BuildingAggregate {
        long buildingCount = 0L;
        final Set<String> areas = new LinkedHashSet<>();
    }
}
