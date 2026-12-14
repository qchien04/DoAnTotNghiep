package com.doan.core.business.controller.tenant;

import com.doan.core.business.dto.tenant.TenantLinkPendingResponse;
import com.doan.core.business.dto.tenant.TenantLinkRejectRequest;
import com.doan.core.business.service.TenantService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/tenant/link-invitations")
@RequiredArgsConstructor
@SecurityRequirement(name = "BearerAuth")
@PreAuthorize("isAuthenticated()")
@Tag(name = "12b. Người thuê - Lời mời liên kết tài khoản", description = "Kiểm tra, chấp nhận hoặc từ chối lời mời liên kết tài khoản với hồ sơ khách thuê")
public class TenantLinkInvitationController {

    private final TenantService tenantService;

    @GetMapping("/pending")
    @Operation(summary = "Kiểm tra lời mời liên kết tài khoản đang chờ", description = "Kiểm tra xem người dùng có lời mời liên kết tài khoản nào đang chờ phản hồi hay không")
    public ResponseEntity<TenantLinkPendingResponse> getPendingTenantLink() {
        return ResponseEntity.ok(tenantService.getPendingTenantLink());
    }

    @PostMapping("/{id}/accept")
    @Operation(summary = "Chấp nhận lời mời liên kết tài khoản", description = "Xác nhận liên kết tài khoản hệ thống với hồ sơ khách thuê")
    public ResponseEntity<Void> acceptTenantLink(@PathVariable Long id) {
        tenantService.acceptTenantLink(id);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{id}/reject")
    @Operation(summary = "Từ chối lời mời liên kết tài khoản", description = "Từ chối lời mời liên kết tài khoản kèm lý do")
    public ResponseEntity<Void> rejectTenantLink(
            @PathVariable Long id,
            @RequestBody(required = false) TenantLinkRejectRequest request) {
        tenantService.rejectTenantLink(id, request);
        return ResponseEntity.ok().build();
    }
}
