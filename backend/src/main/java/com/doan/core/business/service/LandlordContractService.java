package com.doan.core.business.service;

import com.doan.core.business.dto.landlord.contract.*;
import com.doan.core.common.data.PageResponse;

public interface LandlordContractService {

    PageResponse<ContractResponse> getContracts(ContractFilterRequest filter);

    ContractResponse getContractById(Long contractId);

    ContractResponse createContract(ContractCreateRequest request);

    ContractResponse updateContract(Long contractId, ContractUpdateRequest request);

    CheckoutCalculationResponse terminateContract(Long contractId, ContractTerminateRequest request);
}
