package com.doan.core.business.controller.tenant;

import com.doan.core.business.dto.complaint.ComplaintResponse;
import com.doan.core.business.dto.complaint.TenantComplaintFilterRequest;
import com.doan.core.business.dto.complaint.TenantComplaintRequest;
import com.doan.core.business.service.ComplaintService;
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
@Tag(name = "Khiếu nại của tôi", description = "Gửi phản ánh sự cố điện nước, điều hòa tới chủ nhà")
public class TenantComplaintController {

    private final ComplaintService complaintService;

    @GetMapping
    @Operation(summary = "Xem danh sách khiếu nại của tôi", description = "Lịch sử các phản ánh sự cố và tiến độ xử lý từ chủ trọ kèm tìm kiếm và sắp xếp")
    public ResponseEntity<PageResponse<ComplaintResponse>> getMyComplaints(
            @ModelAttribute TenantComplaintFilterRequest filter) {
        PageResponse<ComplaintResponse> list = complaintService.getMyComplaints(filter);
        return ResponseEntity.ok(list);
    }

    @PostMapping
    @Operation(summary = "Tạo khiếu nại mới", description = "Gửi sự cố thiết bị kèm phân loại, mức độ khẩn cấp, mô tả và ảnh hiện trạng")
    public ResponseEntity<ComplaintResponse> createComplaint(
            @Valid @RequestBody TenantComplaintRequest request) {
        ComplaintResponse response = complaintService.createComplaint(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Xem chi tiết khiếu nại", description = "Lấy chi tiết phản ánh sự cố và ghi chú từ chủ trọ")
    public ResponseEntity<ComplaintResponse> getComplaintById(
            @PathVariable Long id) {
        ComplaintResponse response = complaintService.getComplaintForTenant(id);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Xóa khiếu nại báo hỏng", description = "Xóa phản ánh sự cố khi đang ở trạng thái chờ tiếp nhận")
    public ResponseEntity<Void> deleteComplaint(@PathVariable Long id) {
        complaintService.deleteComplaint(id);
        return ResponseEntity.noContent().build();
    }
}
