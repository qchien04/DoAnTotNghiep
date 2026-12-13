package com.doan.core.business.controller.admin;

import com.doan.core.business.dto.room.RoomAuditLogResponse;
import com.doan.core.business.dto.room.RoomModerationDetailResponse;
import com.doan.core.business.dto.room.RoomResponse;
import com.doan.core.business.service.RoomService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin/rooms")
@RequiredArgsConstructor
@SecurityRequirement(name = "BearerAuth")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "17. Quản trị viên - Kiểm duyệt & Xử lý Rủi ro Phòng trọ", description = "Kiểm duyệt phòng chờ duyệt, xem điểm rủi ro, phát hiện trộm ảnh và xử lý phê duyệt/từ chối/khóa phòng")
public class AdminRoomModerationController {

    private final RoomService roomService;

    @GetMapping("/moderation")
    @Operation(summary = "Xem danh sách phòng trọ cần kiểm duyệt hoặc có rủi ro")
    public ResponseEntity<List<RoomResponse>> getModerationRooms(
            @Parameter(description = "Trạng thái kiểm duyệt (PENDING_REVIEW, REJECTED, LOCKED_STOLEN_IMAGES, APPROVED)")
            @RequestParam(required = false) String moderationStatus,
            @Parameter(description = "Điểm rủi ro tối thiểu cần lọc (ví dụ 30)")
            @RequestParam(required = false) Integer minRiskScore) {
        return ResponseEntity.ok(roomService.getModerationRooms(moderationStatus, minRiskScore));
    }

    @GetMapping("/{id}/moderation-detail")
    @Operation(summary = "Xem chi tiết kiểm duyệt phòng trọ")
    public ResponseEntity<RoomModerationDetailResponse> getRoomModerationDetail(@PathVariable Long id) {
        return ResponseEntity.ok(roomService.getRoomModerationDetail(id));
    }

    @GetMapping("/{id}/audit-logs")
    @Operation(summary = "Xem lịch sử chỉnh sửa & kiểm duyệt của phòng trọ")
    public ResponseEntity<List<RoomAuditLogResponse>> getRoomAuditLogs(@PathVariable Long id) {
        return ResponseEntity.ok(roomService.getRoomAuditLogs(id));
    }

    @PostMapping("/{id}/approve")
    @Operation(summary = "Phê duyệt tin đăng phòng trọ")
    public ResponseEntity<RoomResponse> approveRoom(@PathVariable Long id) {
        return ResponseEntity.ok(roomService.approveRoom(id));
    }

    @PostMapping("/{id}/reject")
    @Operation(summary = "Từ chối tin đăng phòng trọ kèm lý do")
    public ResponseEntity<RoomResponse> rejectRoom(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, String> body) {
        String reason = body != null ? body.get("reason") : null;
        return ResponseEntity.ok(roomService.rejectRoom(id, reason));
    }

    @PostMapping("/{id}/unlock")
    @Operation(summary = "Mở khóa phòng trọ bị khóa do bản quyền ảnh")
    public ResponseEntity<RoomResponse> unlockRoom(@PathVariable Long id) {
        return ResponseEntity.ok(roomService.unlockRoom(id));
    }
}
