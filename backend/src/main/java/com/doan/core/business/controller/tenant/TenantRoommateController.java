package com.doan.core.business.controller.tenant;

import com.doan.core.business.dto.roommate.*;
import com.doan.core.business.enums.GenderPreference;
import com.doan.core.business.enums.RoommatePostStatus;
import com.doan.core.business.service.RoommateGroupChatService;
import com.doan.core.business.service.RoommateService;
import com.doan.core.common.data.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/tenant")
@RequiredArgsConstructor
@Tag(name = "11. Người thuê - Tìm kiếm & Ghép phòng (UC 11 - 15)", description = "Tìm kiếm phòng, đăng bài ở ghép, nộp đơn ứng tuyển, duyệt thành viên nhóm")
public class TenantRoommateController {

    private final RoommateService roommateService;
    private final RoommateGroupChatService chatService;

    @GetMapping("/posts/search")
    @Operation(summary = "UC 11: Tìm kiếm bài đăng ở ghép", description = "Tìm kiếm theo từ khóa khu vực, khoảng giá và các tiêu chí sinh hoạt")
    public ResponseEntity<PageResponse<RoommatePostResponse>> searchPosts(
            @ModelAttribute RoommatePostSearchRequest request) {
        PageResponse<RoommatePostResponse> result = roommateService.searchPosts(request);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/posts/{id}")
    @Operation(summary = "Xem chi tiết bài đăng ở ghép", description = "Lấy toàn bộ thông tin bài đăng, album ảnh và bảng khảo sát sinh hoạt")
    public ResponseEntity<RoommatePostResponse> getPostById(@PathVariable Long id) {
        RoommatePostResponse response = roommateService.getPostById(id);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/posts/my-posts")
    @SecurityRequirement(name = "BearerAuth")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "UC 15: Xem danh sách bài đăng ở ghép của tôi", description = "Xem các bài đăng của bản thân và tiến độ thành viên trong nhóm kèm tìm kiếm và sắp xếp")
    public ResponseEntity<PageResponse<RoommatePostResponse>> getMyPosts(
            @ModelAttribute TenantMyRoommatePostFilterRequest filter) {
        PageResponse<RoommatePostResponse> list = roommateService.getMyPosts(filter);
        return ResponseEntity.ok(list);
    }

    @PostMapping("/posts")
    @SecurityRequirement(name = "BearerAuth")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Đăng bài tìm bạn ở ghép", description = "Tạo bài đăng tìm bạn ở ghép, hỗ trợ liên kết phòng trọ (phòng đang ở hoặc phòng trên sàn) hoặc tìm quanh khu vực trên bản đồ")
    public ResponseEntity<RoommatePostResponse> createPost(
            @Valid @RequestBody RoommatePostRequest request) {
        RoommatePostResponse response = roommateService.createPost(request);
        return ResponseEntity.ok(response);
    }

    @RequestMapping(value = { "/posts/{id}/close" }, method = { RequestMethod.PUT, RequestMethod.POST })
    @SecurityRequirement(name = "BearerAuth")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Đóng bài đăng tìm bạn", description = "Chuyển bài đăng sang trạng thái đã đóng")
    public ResponseEntity<Void> closePost(@PathVariable Long id) {
        roommateService.closePost(id);
        return ResponseEntity.ok().build();
    }

    @RequestMapping(value = { "/posts/{id}/reopen" }, method = { RequestMethod.PUT, RequestMethod.POST })
    @SecurityRequirement(name = "BearerAuth")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Mở lại bài đăng tìm bạn", description = "Chuyển bài đăng từ CLOSED hoặc COMPLETED về OPEN để tiếp tục tìm người")
    public ResponseEntity<Void> reopenPost(@PathVariable Long id) {
        roommateService.reopenPost(id);
        return ResponseEntity.ok().build();
    }

    @RequestMapping(value = { "/posts/{id}/lock", "/posts/{id}/complete" }, method = { RequestMethod.PUT,
            RequestMethod.POST })
    @SecurityRequirement(name = "BearerAuth")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "UC 15: Hoàn thành bài đăng ở ghép", description = "Chủ bài đăng chủ động chuyển bài đăng sang Hoàn thành và ngừng nhận đơn mới")
    public ResponseEntity<Void> lockGroup(@PathVariable Long id) {
        roommateService.lockGroup(id);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/applications")
    @SecurityRequirement(name = "BearerAuth")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "UC 14: Xin gia nhập nhóm ở ghép", description = "Gửi đơn ứng tuyển kèm bảng trả lời khảo sát sinh hoạt để tính Matching Score")
    public ResponseEntity<RoommateApplicationResponse> applyToGroup(
            @Valid @RequestBody RoommateApplicationRequest request) {
        RoommateApplicationResponse response = roommateService.applyToGroup(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/posts/{id}/applications")
    @SecurityRequirement(name = "BearerAuth")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "UC 15: Xem danh sách ứng viên chờ duyệt", description = "Chủ phòng xem danh sách các đơn ứng tuyển và điểm tương thích sinh hoạt")
    public ResponseEntity<List<RoommateApplicationResponse>> getPostApplications(
            @PathVariable Long id) {
        List<RoommateApplicationResponse> list = roommateService.getPostApplications(id);
        return ResponseEntity.ok(list);
    }

    @RequestMapping(value = { "/applications/{id}/approve" }, method = { RequestMethod.PUT, RequestMethod.POST })
    @SecurityRequirement(name = "BearerAuth")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "UC 15: Duyệt ứng viên vào nhóm", description = "Chấp thuận ứng viên phù hợp tiêu chí sinh hoạt vào nhóm chính thức")
    public ResponseEntity<Void> approveApplication(@PathVariable Long id) {
        roommateService.approveApplication(id);
        return ResponseEntity.ok().build();
    }

    @RequestMapping(value = { "/applications/{id}/reject" }, method = { RequestMethod.PUT, RequestMethod.POST })
    @SecurityRequirement(name = "BearerAuth")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "UC 15: Từ chối ứng viên", description = "Từ chối đơn ứng tuyển kèm lý do lịch sự")
    public ResponseEntity<Void> rejectApplication(
            @PathVariable Long id,
            @RequestBody(required = false) TenantRejectApplicationRequest request) {
        roommateService.rejectApplication(id, request);
        return ResponseEntity.ok().build();
    }

    @RequestMapping(value = { "/posts/{postId}/applications/{applicationId}/kick", "/applications/{applicationId}/kick" }, method = { RequestMethod.PUT, RequestMethod.POST, RequestMethod.DELETE })
    @SecurityRequirement(name = "BearerAuth")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Kick thành viên khỏi nhóm ở ghép", description = "Chủ phòng kick thành viên đã duyệt để nhường chỗ cho người khác")
    public ResponseEntity<Void> kickMember(
            @PathVariable(required = false) Long postId,
            @PathVariable Long applicationId) {
        Long targetPostId = postId;
        if (targetPostId == null) {
            targetPostId = applicationId; // fallback nếu route chỉ có applicationId
        }
        roommateService.kickMember(targetPostId, applicationId);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/posts/{id}/messages")
    @SecurityRequirement(name = "BearerAuth")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Lấy lịch sử tin nhắn nhóm ở ghép", description = "Chủ phòng và thành viên đã duyệt được xem tin nhắn")
    public ResponseEntity<List<ChatMessageResponse>> getGroupMessages(@PathVariable Long id) {
        List<ChatMessageResponse> messages = chatService.getGroupMessages(id);
        return ResponseEntity.ok(messages);
    }

    @PostMapping("/posts/{id}/messages")
    @SecurityRequirement(name = "BearerAuth")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Gửi tin nhắn vào nhóm ở ghép", description = "Lưu và phát broadcast tin nhắn vào nhóm")
    public ResponseEntity<ChatMessageResponse> sendGroupMessage(
            @PathVariable Long id,
            @Valid @RequestBody SendChatMessageRequest request) {
        ChatMessageResponse response = chatService.saveAndBroadcastMessage(id, request.getContent());
        return ResponseEntity.ok(response);
    }

    @PostMapping("/posts/{id}/renew")
    @SecurityRequirement(name = "BearerAuth")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Gia hạn tin đăng tìm bạn ở ghép", description = "Chủ bài đăng gia hạn thêm 30 ngày và mở lại tin nếu đã đóng")
    public ResponseEntity<Void> renewPost(@PathVariable Long id) {
        chatService.renewPost(id);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/posts/{id}/leave")
    @SecurityRequirement(name = "BearerAuth")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Rời khỏi bài đăng / nhóm ở ghép", description = "Chủ phòng đóng tin hoặc thành viên rút khỏi nhóm")
    public ResponseEntity<Void> leavePost(@PathVariable Long id) {
        roommateService.leavePost(id);
        return ResponseEntity.ok().build();
    }
}
