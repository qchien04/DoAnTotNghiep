package com.doan.core.business.controller.tenant;

import com.doan.core.business.dto.tenant.TenantContractFilterRequest;
import com.doan.core.business.dto.tenant.TenantContractResponse;
import com.doan.core.business.dto.tenant.TenantRejectRoomLinkRequest;
import com.doan.core.business.dto.tenant.TenantRoomInvitationResponse;
import com.doan.core.business.service.TenantContractService;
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
@Tag(name = "12. Người thuê - Hợp đồng & Lời mời liên kết (UC 16)", description = "Quản lý hợp đồng thuê và phản hồi lời mời liên kết phòng")
public class TenantContractController {

    private final TenantContractService tenantContractService;

    @GetMapping("/contracts")
    @Operation(summary = "UC 16: Tra cứu danh sách hợp đồng thuê phòng của tôi", description = "Lấy danh sách các hợp đồng hiện tại và hợp đồng trước đó kèm tìm kiếm và sắp xếp")
    public ResponseEntity<PageResponse<TenantContractResponse>> getMyContracts(
            @ModelAttribute TenantContractFilterRequest filter) {
        PageResponse<TenantContractResponse> list = tenantContractService.getMyContracts(filter);
        return ResponseEntity.ok(list);
    }

    @GetMapping("/contracts/{id}/history")
    @Operation(summary = "Xem lịch sử các phiên bản hợp đồng thuê", description = "Lấy toàn bộ chuỗi phiên bản hợp đồng (từ bản gốc đến các bản điều chỉnh) để đối chiếu minh bạch")
    public ResponseEntity<List<TenantContractResponse>> getMyContractHistory(@PathVariable Long id) {
        List<TenantContractResponse> history = tenantContractService.getMyContractHistory(id);
        return ResponseEntity.ok(history);
    }

    @GetMapping("/room-links/pending")
    @Operation(summary = "UC 16: Kiểm tra lời mời liên kết phòng đang chờ", description = "Kiểm tra xem người thuê có lời mời liên kết phòng nào đang chờ phản hồi hay không")
    public ResponseEntity<TenantRoomInvitationResponse> getPendingRoomInvitation() {
        TenantRoomInvitationResponse response = tenantContractService.getPendingRoomInvitation();
        return ResponseEntity.ok(response);
    }

    @PostMapping("/room-links/{id}/accept")
    @Operation(summary = "UC 16: Chấp nhận lời mời liên kết phòng", description = "Xác nhận liên kết tài khoản với phòng trọ và hợp đồng thuê")
    public ResponseEntity<Void> acceptRoomLink(@PathVariable Long id) {
        tenantContractService.acceptRoomLink(id);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/room-links/{id}/reject")
    @Operation(summary = "UC 16: Từ chối lời mời liên kết phòng", description = "Hủy lời mời liên kết kèm lý do")
    public ResponseEntity<Void> rejectRoomLink(
            @PathVariable Long id,
            @RequestBody(required = false) TenantRejectRoomLinkRequest request) {
        tenantContractService.rejectRoomLink(id, request);
        return ResponseEntity.ok().build();
    }
}
