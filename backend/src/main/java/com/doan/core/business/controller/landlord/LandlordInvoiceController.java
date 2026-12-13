package com.doan.core.business.controller.landlord;

import com.doan.core.business.dto.invoice.*;
import com.doan.core.business.service.InvoiceService;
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
@RequestMapping("/api/v1/landlord/invoices")
@RequiredArgsConstructor
@SecurityRequirement(name = "BearerAuth")
@PreAuthorize("hasAnyRole('LANDLORD', 'ADMIN')")
@Tag(name = "7. Chủ trọ - Quản lý Hóa đơn & Thu tiền (UC 22 - 26)", description = "Xem hóa đơn, ghi chỉ số điện nước, điều chỉnh, hủy và xác nhận thanh toán")
public class LandlordInvoiceController {

    private final InvoiceService invoiceService;

    @GetMapping
    @Operation(summary = "UC 22: Xem danh sách hóa đơn tháng", description = "Lấy danh sách hóa đơn theo kỳ cước, tòa nhà, trạng thái, từ khóa và sắp xếp")
    public ResponseEntity<PageResponse<InvoiceResponse>> getInvoices(
            @ModelAttribute InvoiceFilterRequest filter) {
        PageResponse<InvoiceResponse> invoices = invoiceService.getInvoices(filter);
        return ResponseEntity.ok(invoices);
    }

    @GetMapping("/pending-contracts")
    @Operation(summary = "Danh sách hợp đồng cần lập hóa đơn trong kỳ", description = "Lấy các hợp đồng đang hiệu lực nhưng chưa lập hóa đơn tháng trong kỳ cước")
    public ResponseEntity<List<PendingBillingContractResponse>> getPendingBillingContracts(
            @RequestParam(required = false) String billingPeriod,
            @RequestParam(required = false) String keyword) {
        return ResponseEntity.ok(invoiceService.getPendingBillingContracts(billingPeriod, keyword));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Xem chi tiết hóa đơn", description = "Lấy chi tiết bảng chiết tính tiền phòng, điện nước và dịch vụ")
    public ResponseEntity<InvoiceResponse> getInvoiceById(
            @PathVariable Long id) {
        InvoiceResponse invoice = invoiceService.getInvoiceById(id);
        return ResponseEntity.ok(invoice);
    }

    @PostMapping({ "", "/meter-reading" })
    @Operation(summary = "UC 23: Ghi chỉ số công tơ và phát hành hóa đơn mới", description = "Nhập chỉ số điện nước mới, tự động tính tiền phòng + điện + nước + dịch vụ và xuất hóa đơn")
    public ResponseEntity<InvoiceResponse> createInvoice(
            @Valid @RequestBody CreateInvoiceRequest request) {
        InvoiceResponse created = invoiceService.createInvoice(request);
        return ResponseEntity.ok(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "UC 24: Cập nhật điều chỉnh hóa đơn", description = "Chỉnh sửa chỉ số điện nước hoặc phụ thu của hóa đơn chưa thanh toán")
    public ResponseEntity<InvoiceResponse> updateInvoice(
            @PathVariable Long id,
            @Valid @RequestBody InvoiceUpdateRequest request) {
        InvoiceResponse updated = invoiceService.updateInvoice(id, request);
        return ResponseEntity.ok(updated);
    }

    @PutMapping("/{id}/publish")
    @Operation(summary = "Ban hành hóa đơn từ bản nháp", description = "Chuyển trạng thái hóa đơn từ DRAFT sang UNPAID và gửi thông báo cho khách thuê")
    public ResponseEntity<InvoiceResponse> publishInvoice(
            @PathVariable Long id) {
        InvoiceResponse published = invoiceService.publishInvoice(id);
        return ResponseEntity.ok(published);
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "UC 25: Hủy hóa đơn", description = "Hủy hóa đơn lập sai kèm lý do hủy")
    public ResponseEntity<InvoiceResponse> cancelInvoice(
            @PathVariable Long id,
            @Valid @RequestBody InvoiceCancelRequest request) {
        InvoiceResponse cancelled = invoiceService.cancelInvoice(id, request);
        return ResponseEntity.ok(cancelled);
    }

    @PostMapping({ "/{id}/payment", "/{id}/confirm-payment" })
    @Operation(summary = "UC 26: Xác nhận thanh toán hóa đơn", description = "Ghi nhận thu tiền mặt / chuyển khoản ngân hàng và gạch nợ hóa đơn")
    public ResponseEntity<InvoiceResponse> confirmPayment(
            @PathVariable Long id,
            @Valid @RequestBody InvoicePaymentRequest request) {
        InvoiceResponse paid = invoiceService.confirmPayment(id, request);
        return ResponseEntity.ok(paid);
    }

    @PostMapping("/{id}/confirm-refund")
    @Operation(summary = "Xác nhận đã hoàn tiền cọc dư cho khách thuê", description = "Chuyển hóa đơn thanh lý từ trạng thái chủ còn nợ (PENDING_REFUND) sang đã hoàn tiền (REFUND)")
    public ResponseEntity<InvoiceResponse> confirmRefund(
            @PathVariable Long id,
            @RequestBody(required = false) InvoiceRefundRequest request) {
        InvoiceResponse refunded = invoiceService.confirmRefund(id,
                request != null ? request : new InvoiceRefundRequest());
        return ResponseEntity.ok(refunded);
    }
}
