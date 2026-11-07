package com.doan.core.business.controller.tenant;

import com.doan.core.business.dto.landlord.complaint.ComplaintResponse;
import com.doan.core.business.dto.tenant.TenantComplaintFilterRequest;
import com.doan.core.business.dto.tenant.TenantComplaintRequest;
import com.doan.core.business.service.TenantComplaintService;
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
@RequestMapping("/api/v1/tenant/complaints")
@RequiredArgsConstructor
@SecurityRequirement(name = "BearerAuth")
@PreAuthorize("isAuthenticated()")
@Tag(name = "13. Người thuê - Khiếu nại & Báo hỏng (UC 18)", description = "Gửi phản ánh sự cố điện nước, điều hòa tới chủ nhà")
public class TenantComplaintController {

    private final TenantComplaintService complaintService;

    @GetMapping
    @Operation(summary = "UC 18: Xem danh sách khiếu nại của tôi", description = "Lịch sử các phản ánh sự cố và tiến độ xử lý từ chủ trọ kèm tìm kiếm và sắp xếp")
    public ResponseEntity<PageResponse<ComplaintResponse>> getMyComplaints(
            @ModelAttribute TenantComplaintFilterRequest filter) {
        PageResponse<ComplaintResponse> list = complaintService.getMyComplaints(filter);
        return ResponseEntity.ok(list);
    }

    @PostMapping
    @Operation(summary = "UC 18: Tạo khiếu nại / Báo hỏng mới", description = "Gửi sự cố thiết bị kèm phân loại, mức độ khẩn cấp, mô tả và ảnh hiện trạng")
    public ResponseEntity<ComplaintResponse> createComplaint(
            @Valid @RequestBody TenantComplaintRequest request) {
        ComplaintResponse response = complaintService.createComplaint(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Xem chi tiết khiếu nại", description = "Lấy chi tiết phản ánh sự cố và ghi chú từ chủ trọ")
    public ResponseEntity<ComplaintResponse> getComplaintById(
            @PathVariable Long id) {
        ComplaintResponse response = complaintService.getComplaintById(id);
        return ResponseEntity.ok(response);
    }
}
