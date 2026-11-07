package com.doan.core.business.controller.landlord;

import com.doan.core.business.dto.landlord.contract.*;
import com.doan.core.business.service.LandlordContractService;
import com.doan.core.business.service.LandlordTenantService;
import com.doan.core.common.data.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/landlord/contracts")
@RequiredArgsConstructor
@SecurityRequirement(name = "BearerAuth")
@PreAuthorize("hasAnyRole('LANDLORD', 'ADMIN')")
@Tag(name = "6. Chủ trọ - Quản lý Hợp đồng (UC 18 - 21)", description = "Xem danh sách hợp đồng, tạo mới, gia hạn điều khoản, nghiệm thu trả phòng thanh lý cọc")
public class LandlordContractController {

    private final LandlordContractService contractService;
    private final LandlordTenantService tenantService;

    @GetMapping
    @Operation(summary = "UC 18: Xem danh sách hợp đồng thuê phòng", description = "Lấy danh sách hợp đồng, lọc theo từ khóa, tòa nhà, trạng thái (ACTIVE, TERMINATED) và sắp xếp")
    public ResponseEntity<PageResponse<ContractResponse>> getContracts(
            @ModelAttribute ContractFilterRequest filter) {
        PageResponse<ContractResponse> contracts = contractService.getContracts(filter);
        return ResponseEntity.ok(contracts);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Xem chi tiết hợp đồng", description = "Lấy thông tin chi tiết hợp đồng thuê phòng theo ID")
    public ResponseEntity<ContractResponse> getContractById(@PathVariable Long id) {
        ContractResponse contract = contractService.getContractById(id);
        return ResponseEntity.ok(contract);
    }

    @PostMapping
    @Operation(summary = "UC 19: Tạo hợp đồng thuê phòng mới", description = "Tạo hợp đồng thuê phòng mới, tự động cập nhật phòng sang 'Đang thuê' và gán khách đại diện")
    public ResponseEntity<ContractResponse> createContract(@Valid @RequestBody ContractCreateRequest request) {
        ContractResponse created = contractService.createContract(request);
        return ResponseEntity.ok(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "UC 20: Cập nhật điều khoản hoặc gia hạn hợp đồng", description = "Cập nhật thời hạn kết thúc hoặc điều chỉnh giá thuê thỏa thuận")
    public ResponseEntity<ContractResponse> updateContract(
            @PathVariable Long id,
            @Valid @RequestBody ContractUpdateRequest request) {
        ContractResponse updated = contractService.updateContract(id, request);
        return ResponseEntity.ok(updated);
    }

    @PostMapping("/{id}/terminate")
    @Operation(summary = "UC 21: Thanh lý hợp đồng và xử lý trả phòng", description = "Nghiệm thu điện nước ngày trả phòng, kiểm kê đền bù hư hỏng, hoàn cọc và chuyển phòng về Còn trống")
    public ResponseEntity<CheckoutCalculationResponse> terminateContract(
            @PathVariable Long id,
            @Valid @RequestBody ContractTerminateRequest request) {
        CheckoutCalculationResponse calculation = contractService.terminateContract(id, request);
        return ResponseEntity.ok(calculation);
    }

    @DeleteMapping("/{contractId}/tenants/{tenantId}")
    @Operation(summary = "Gỡ khách thuê khỏi hợp đồng", description = "Chuyển khách thuê thành viên ra khỏi hợp đồng cụ thể (yêu cầu khách không phải đại diện)")
    public ResponseEntity<Void> removeTenantFromContract(
            @PathVariable Long contractId,
            @PathVariable Long tenantId) {
        tenantService.removeTenantFromContract(tenantId, contractId);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{contractId}/tenants/{tenantId}")
    @Operation(summary = "Thêm thành viên vào hợp đồng", description = "Thêm một khách thuê vào danh sách thành viên của hợp đồng")
    public ResponseEntity<Void> addTenantToContract(
            @PathVariable Long contractId,
            @PathVariable Long tenantId) {
        tenantService.addTenantToContract(tenantId, contractId);
        return ResponseEntity.ok().build();
    }
}
