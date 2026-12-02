package com.doan.core.business.controller.landlord;

import com.doan.core.business.dto.landlord.tenant.LandlordTenantFilterRequest;
import com.doan.core.business.dto.landlord.tenant.LinkableUserResponse;
import com.doan.core.business.dto.landlord.tenant.TenantLinkInviteRequest;
import com.doan.core.business.dto.landlord.tenant.TenantRequest;
import com.doan.core.business.dto.landlord.tenant.TenantResponse;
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

import java.util.List;

@RestController
@RequestMapping("/api/v1/landlord/tenants")
@RequiredArgsConstructor
@SecurityRequirement(name = "BearerAuth")
@PreAuthorize("hasAnyRole('LANDLORD', 'ADMIN')")
@Tag(name = "5. Chủ trọ - Quản lý Khách thuê (UC 13 - 17)", description = "Xem danh sách khách thuê, thêm vào phòng, sửa thông tin, rời phòng, mời liên kết tài khoản")
public class LandlordTenantController {

    private final LandlordTenantService tenantService;

    @GetMapping
    @Operation(summary = "UC 13: Xem danh sách khách đang thuê phòng", description = "Lấy danh sách khách thuê tại các phòng, lọc theo tòa/phòng và tìm kiếm theo họ tên/SĐT/CCCD")
    public ResponseEntity<PageResponse<TenantResponse>> getTenants(
            @ModelAttribute LandlordTenantFilterRequest filter) {
        PageResponse<TenantResponse> tenants = tenantService.searchTenants(filter);
        return ResponseEntity.ok(tenants);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Xem chi tiết hồ sơ khách thuê", description = "Lấy thông tin chi tiết một khách thuê theo ID")
    public ResponseEntity<TenantResponse> getTenantById(@PathVariable Long id) {
        TenantResponse tenant = tenantService.getTenantById(id);
        return ResponseEntity.ok(tenant);
    }

    @GetMapping("/{id}/contracts")
    @Operation(summary = "Xem danh sách hợp đồng của khách thuê", description = "Lấy danh sách toàn bộ các hợp đồng mà khách thuê này tham gia")
    public ResponseEntity<List<TenantResponse.TenantContractSummaryResponse>> getTenantContracts(@PathVariable Long id) {
        List<TenantResponse.TenantContractSummaryResponse> contracts = tenantService.getTenantContracts(id);
        return ResponseEntity.ok(contracts);
    }

    @PostMapping
    @Operation(summary = "UC 14: Thêm khách thuê vào phòng", description = "Tạo mới hồ sơ khách thuê và gán vào đúng phòng trọ")
    public ResponseEntity<TenantResponse> addTenant(@Valid @RequestBody TenantRequest request) {
        TenantResponse created = tenantService.addTenant(request);
        return ResponseEntity.ok(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "UC 15: Cập nhật thông tin khách thuê", description = "Sửa đổi thông tin cá nhân, CCCD, ảnh hoặc số điện thoại của khách")
    public ResponseEntity<TenantResponse> updateTenant(
            @PathVariable Long id,
            @Valid @RequestBody TenantRequest request) {
        TenantResponse updated = tenantService.updateTenant(id, request);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "UC 16: Xóa hồ sơ khách thuê khỏi hệ thống", description = "Xóa hoàn toàn hồ sơ khách thuê khỏi cơ sở dữ liệu (yêu cầu khách không có hợp đồng đang hiệu lực)")
    public ResponseEntity<Void> deleteTenant(@PathVariable Long id) {
        tenantService.deleteTenant(id);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{id}/contract")
    @Operation(summary = "UC 16b: Chuyển khách thuê ra khỏi phòng/hợp đồng", description = "Gỡ khách thuê khỏi phòng đang thuê nhưng vẫn lưu giữ hồ sơ khách (yêu cầu khách không phải đại diện hợp đồng)")
    public ResponseEntity<Void> removeTenantFromContract(
            @PathVariable Long id,
            @RequestParam(required = false) Long contractId) {
        tenantService.removeTenantFromContract(id, contractId);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{id}/contracts/{contractId}")
    @Operation(summary = "Thêm khách thuê vào hợp đồng", description = "Gán khách thuê vào hợp đồng đang hoạt động với vai trò thành viên")
    public ResponseEntity<Void> addTenantToContract(
            @PathVariable Long id,
            @PathVariable Long contractId) {
        tenantService.addTenantToContract(id, contractId);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/linkable-users")
    @Operation(summary = "Tìm kiếm tài khoản người dùng để mời liên kết", description = "Tìm các tài khoản khớp với tên, SĐT, email hoặc username để chọn mời liên kết")
    public ResponseEntity<PageResponse<LinkableUserResponse>> searchLinkableUsers(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "8") int size) {
        return ResponseEntity.ok(tenantService.searchLinkableUsers(keyword, page, size));
    }

    @PostMapping("/{id}/invite-link")
    @Operation(summary = "UC 17: Mời liên kết tài khoản khách thuê", description = "Tìm kiếm tài khoản người dùng theo SĐT/Email và gửi lời mời kết nối tài khoản")
    public ResponseEntity<Void> inviteUserLink(
            @PathVariable Long id,
            @Valid @RequestBody TenantLinkInviteRequest request) {
        tenantService.inviteUserLink(id, request);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{id}/cancel-invitation")
    @Operation(summary = "UC 17: Hủy lời mời liên kết tài khoản", description = "Hủy lời mời liên kết đang chờ xử lý của khách thuê")
    public ResponseEntity<Void> cancelInvitation(@PathVariable Long id) {
        tenantService.cancelInvitation(id);
        return ResponseEntity.ok().build();
    }
}
