package com.doan.core.business.service;

import com.doan.core.business.dto.landlord.contract.*;
import com.doan.core.common.data.PageResponse;

import java.util.List;

public interface LandlordContractService {

    PageResponse<ContractResponse> getContracts(ContractFilterRequest filter);

    ContractResponse getContractById(Long contractId);

    List<ContractResponse> getContractHistory(Long contractId);

    ContractResponse createContract(ContractCreateRequest request);

    ContractResponse amendContract(Long contractId, ContractAmendRequest request);

    CheckoutCalculationResponse terminateContract(Long contractId, ContractTerminateRequest request);
}
