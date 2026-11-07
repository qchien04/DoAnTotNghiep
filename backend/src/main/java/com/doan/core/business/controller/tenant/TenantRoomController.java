package com.doan.core.business.controller.tenant;

import com.doan.core.business.dto.landlord.invoice.InvoiceResponse;
import com.doan.core.business.dto.tenant.TenantContractFilterRequest;
import com.doan.core.business.dto.tenant.TenantContractHistoryResponse;
import com.doan.core.business.dto.tenant.TenantInvoiceFilterRequest;
import com.doan.core.business.dto.tenant.TenantRejectRoomLinkRequest;
import com.doan.core.business.dto.tenant.TenantRoomResponse;
import com.doan.core.business.service.TenantRoomService;
import com.doan.core.common.data.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/tenant")
@RequiredArgsConstructor
@SecurityRequirement(name = "BearerAuth")
@PreAuthorize("isAuthenticated()")
@Tag(name = "12. Người thuê - Phòng trọ & Hóa đơn (UC 16 - 17)", description = "Liên kết phòng trọ, xem hợp đồng và tra cứu hóa đơn")
public class TenantRoomController {

    private final TenantRoomService tenantRoomService;

    @GetMapping("/my-room")
    @Operation(summary = "UC 16: Xem thông tin phòng trọ của tôi", description = "Lấy chi tiết phòng đang thuê, hợp đồng hiện tại và danh sách bạn cùng phòng")
    public ResponseEntity<TenantRoomResponse> getMyRoomDetails() {
        TenantRoomResponse response = tenantRoomService.getMyRoomDetails();
        return ResponseEntity.ok(response);
    }

    @GetMapping({ "/my-contracts", "/contracts" })
    @Operation(summary = "Xem lịch sử hợp đồng thuê phòng của tôi", description = "Lấy danh sách các hợp đồng hiện tại và hợp đồng trước đó kèm tìm kiếm và sắp xếp")
    public ResponseEntity<PageResponse<TenantContractHistoryResponse>> getMyContracts(
            @ModelAttribute TenantContractFilterRequest filter) {
        PageResponse<TenantContractHistoryResponse> list = tenantRoomService.getMyContracts(filter);
        return ResponseEntity.ok(list);
    }

    @PostMapping("/room-links/{id}/accept")
    @Operation(summary = "UC 16: Chấp nhận lời mời liên kết phòng", description = "Xác nhận liên kết tài khoản với phòng trọ và hợp đồng thuê")
    public ResponseEntity<Void> acceptRoomLink(@PathVariable Long id) {
        tenantRoomService.acceptRoomLink(id);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/room-links/{id}/reject")
    @Operation(summary = "UC 16: Từ chối lời mời liên kết phòng", description = "Hủy lời mời liên kết kèm lý do")
    public ResponseEntity<Void> rejectRoomLink(
            @PathVariable Long id,
            @RequestBody(required = false) TenantRejectRoomLinkRequest request) {
        tenantRoomService.rejectRoomLink(id, request);
        return ResponseEntity.ok().build();
    }

    @GetMapping({ "/my-invoices", "/my-bills" })
    @Operation(summary = "UC 17: Xem danh sách hóa đơn tiền phòng", description = "Lịch sử hóa đơn điện nước hàng tháng và trạng thái thanh toán kèm tìm kiếm và sắp xếp")
    public ResponseEntity<PageResponse<InvoiceResponse>> getMyInvoices(
            @ModelAttribute TenantInvoiceFilterRequest filter) {
        PageResponse<InvoiceResponse> list = tenantRoomService.getMyInvoices(filter);
        return ResponseEntity.ok(list);
    }

    @PostMapping({ "/my-invoices/{id}/confirm-paid", "/my-bills/{id}/pay-completed" })
    @Operation(summary = "UC 17: Xác nhận đã chuyển khoản", description = "Gửi thông báo nhắc chủ nhà kiểm tra tài khoản và gạch nợ")
    public ResponseEntity<Void> confirmTransferred(@PathVariable Long id) {
        tenantRoomService.confirmTransferred(id);
        return ResponseEntity.ok().build();
    }
}
