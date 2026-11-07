package com.doan.core.business.service;

import com.doan.core.business.dto.landlord.building.BuildingFilterRequest;
import com.doan.core.business.dto.landlord.building.BuildingRequest;
import com.doan.core.business.dto.landlord.building.BuildingResponse;
import com.doan.core.common.data.PageResponse;

public interface LandlordBuildingService {

    PageResponse<BuildingResponse> getBuildings(BuildingFilterRequest filter);

    BuildingResponse getBuildingById(Long buildingId);

    BuildingResponse createBuilding(BuildingRequest request);

    BuildingResponse updateBuilding(Long buildingId, BuildingRequest request);

    void deleteBuilding(Long buildingId);
}
