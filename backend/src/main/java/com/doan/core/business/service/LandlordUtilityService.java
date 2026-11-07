package com.doan.core.business.service;

import com.doan.core.business.dto.landlord.service.UtilityServiceRequest;
import com.doan.core.business.dto.landlord.service.UtilityServiceResponse;

import java.util.List;

public interface LandlordUtilityService {

    List<UtilityServiceResponse> getServices();

    UtilityServiceResponse getServiceById(Long serviceId);

    UtilityServiceResponse createService(UtilityServiceRequest request);

    UtilityServiceResponse updateService(Long serviceId, UtilityServiceRequest request);

    void deleteService(Long serviceId);
}
