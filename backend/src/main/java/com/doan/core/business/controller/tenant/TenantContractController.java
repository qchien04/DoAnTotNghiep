package com.doan.core.business.controller.tenant;

import com.doan.core.business.dto.contract.ContractResponse;
import com.doan.core.business.dto.contract.TenantContractFilterRequest;
import com.doan.core.business.service.ContractService;
import com.doan.core.common.data.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/tenant")
@RequiredArgsConstructor
@SecurityRequirement(name = "BearerAuth")
@PreAuthorize("isAuthenticated()")
@Tag(name = "12. Người thuê - Hợp đồng thuê phòng (UC 16)", description = "Tra cứu danh sách và lịch sử các phiên bản hợp đồng thuê")
public class TenantContractController {

    private final ContractService contractService;

    @GetMapping("/contracts")
    @Operation(summary = "UC 16: Tra cứu danh sách hợp đồng thuê phòng của tôi", description = "Lấy danh sách các hợp đồng hiện tại và hợp đồng trước đó kèm tìm kiếm và sắp xếp")
    public ResponseEntity<PageResponse<ContractResponse>> getMyContracts(
            @ModelAttribute TenantContractFilterRequest filter) {
        return ResponseEntity.ok(contractService.getMyContracts(filter));
    }

    @GetMapping("/contracts/{id}/history")
    @Operation(summary = "Xem lịch sử các phiên bản hợp đồng thuê", description = "Lấy toàn bộ chuỗi phiên bản hợp đồng (từ bản gốc đến các bản điều chỉnh) để đối chiếu minh bạch")
    public ResponseEntity<List<ContractResponse>> getMyContractHistory(@PathVariable Long id) {
        return ResponseEntity.ok(contractService.getMyContractHistory(id));
    }
}
