package com.doan.core.business.service;

import com.doan.core.business.dto.building.BuildingFilterRequest;
import com.doan.core.business.dto.building.BuildingRequest;
import com.doan.core.business.dto.building.BuildingResponse;
import com.doan.core.common.data.PageResponse;

public interface BuildingService {

    PageResponse<BuildingResponse> getBuildings(BuildingFilterRequest filter);

    BuildingResponse getBuildingById(Long buildingId);

    BuildingResponse createBuilding(BuildingRequest request);

    BuildingResponse updateBuilding(Long buildingId, BuildingRequest request);

    void deleteBuilding(Long buildingId);
}
