package com.doan.core.business.controller.tenant;

import com.doan.core.business.dto.landlord.invoice.InvoiceResponse;
import com.doan.core.business.dto.tenant.TenantInvoiceFilterRequest;
import com.doan.core.business.service.TenantInvoiceService;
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
@Tag(name = "13. Người thuê - Quản lý Hóa đơn & Thanh toán (UC 17)", description = "Tra cứu hóa đơn và gửi xác nhận chuyển khoản thanh toán")
public class TenantInvoiceController {

    private final TenantInvoiceService tenantInvoiceService;

    @GetMapping("/invoices")
    @Operation(summary = "UC 17: Xem danh sách hóa đơn tiền phòng", description = "Lịch sử hóa đơn điện nước hàng tháng và trạng thái thanh toán kèm tìm kiếm và sắp xếp")
    public ResponseEntity<PageResponse<InvoiceResponse>> getMyInvoices(
            @ModelAttribute TenantInvoiceFilterRequest filter) {
        PageResponse<InvoiceResponse> list = tenantInvoiceService.getMyInvoices(filter);
        return ResponseEntity.ok(list);
    }

    @PostMapping("/invoices/{id}/confirm-transferred")
    @Operation(summary = "UC 17: Xác nhận đã chuyển khoản", description = "Gửi thông báo nhắc chủ nhà kiểm tra tài khoản và gạch nợ")
    public ResponseEntity<Void> confirmTransferred(@PathVariable Long id) {
        tenantInvoiceService.confirmTransferred(id);
        return ResponseEntity.ok().build();
    }
}
