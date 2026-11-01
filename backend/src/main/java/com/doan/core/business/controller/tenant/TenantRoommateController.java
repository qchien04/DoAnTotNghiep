package com.doan.core.business.controller.tenant;

import com.doan.core.business.dto.tenant.*;
import com.doan.core.business.enums.GenderPreference;
import com.doan.core.business.enums.RoommatePostStatus;
import com.doan.core.business.enums.RoommatePostType;
import com.doan.core.business.service.TenantRoommateService;
import com.doan.core.common.data.PageResponse;
import com.doan.core.common.data.ResponseData;
import com.doan.core.common.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/tenant")
@RequiredArgsConstructor
@Tag(name = "11. Người thuê - Tìm kiếm & Ghép phòng (UC 11 - 15)", description = "Tìm kiếm phòng, đăng bài ở ghép, nộp đơn ứng tuyển, duyệt thành viên nhóm")
public class TenantRoommateController {

    private final TenantRoommateService roommateService;
    private final com.doan.core.business.service.RoommateGroupChatService chatService;

    @GetMapping("/posts/search")
    @Operation(summary = "UC 11: Tìm kiếm bài đăng ở ghép", description = "Tìm kiếm theo từ khóa khu vực, khoảng giá và các tiêu chí sinh hoạt")
    public ResponseEntity<ResponseData<PageResponse<RoommatePostResponse>>> searchPosts(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String district,
            @RequestParam(required = false) RoommatePostType postType,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) GenderPreference gender,
            @RequestParam(required = false) Boolean noSmoking,
            @RequestParam(required = false) String sleepTime,
            @PageableDefault(size = 10) Pageable pageable) {

        Long currentUserId = principal != null ? principal.getId() : null;
        PageResponse<RoommatePostResponse> result = roommateService.searchPosts(
                currentUserId, keyword, district, postType, minPrice, maxPrice, gender, noSmoking, sleepTime, pageable);
        return ResponseEntity.ok(ResponseData.success(result));
    }

    @GetMapping("/posts/{id}")
    @Operation(summary = "Xem chi tiết bài đăng ở ghép", description = "Lấy toàn bộ thông tin bài đăng, album ảnh và bảng khảo sát sinh hoạt")
    public ResponseEntity<ResponseData<RoommatePostResponse>> getPostById(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        Long currentUserId = principal != null ? principal.getId() : null;
        RoommatePostResponse response = roommateService.getPostById(id, currentUserId);
        return ResponseEntity.ok(ResponseData.success(response));
    }

    @GetMapping("/posts/my-posts")
    @SecurityRequirement(name = "BearerAuth")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "UC 15: Xem danh sách bài đăng ở ghép của tôi", description = "Xem các bài đăng của bản thân và tiến độ thành viên trong nhóm kèm tìm kiếm và sắp xếp")
    public ResponseEntity<ResponseData<PageResponse<RoommatePostResponse>>> getMyPosts(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) RoommatePostStatus status,
            @RequestParam(required = false) RoommatePostType postType,
            @RequestParam(required = false, defaultValue = "0") int page,
            @RequestParam(required = false, defaultValue = "10") int size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false, defaultValue = "desc") String sortDirection) {
        PageResponse<RoommatePostResponse> list = roommateService.getMyPosts(principal.getId(), keyword, status,
                postType, page, size, sortBy, sortDirection);
        return ResponseEntity.ok(ResponseData.success(list));
    }

    @PostMapping({ "/posts/existing-room", "/posts/has-room" })
    @SecurityRequirement(name = "BearerAuth")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "UC 12: Đăng bài tìm người ở ghép - Có phòng trọ", description = "Chọn phòng liên kết trên hệ thống hoặc tạo phòng ảo đại diện")
    public ResponseEntity<ResponseData<RoommatePostResponse>> createPostWithRoom(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody RoommatePostRequest request) {
        if (request.getPostType() == null) {
            request.setPostType(RoommatePostType.HAS_ROOM);
        }
        RoommatePostResponse response = roommateService.createPostWithRoom(principal.getId(), request);
        return ResponseEntity.ok(ResponseData.success("Đăng bài tìm bạn ở ghép thành công!", response));
    }

    @PostMapping({ "/posts/virtual-room", "/posts/searching-room" })
    @SecurityRequirement(name = "BearerAuth")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "UC 13: Đăng bài tìm người ở ghép - Chưa có phòng trọ", description = "Ghim vị trí điểm mốc trên bản đồ số và chọn bán kính tìm kiếm km")
    public ResponseEntity<ResponseData<RoommatePostResponse>> createPostWithoutRoom(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody RoommatePostRequest request) {
        if (request.getPostType() == null) {
            request.setPostType(RoommatePostType.SEARCHING_ROOM);
        }
        RoommatePostResponse response = roommateService.createPostWithoutRoom(principal.getId(), request);
        return ResponseEntity.ok(ResponseData.success("Đăng bài tìm nhóm thành công!", response));
    }

    @RequestMapping(value = { "/posts/{id}/close" }, method = { RequestMethod.PUT, RequestMethod.POST })
    @SecurityRequirement(name = "BearerAuth")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Đóng bài đăng tìm bạn", description = "Chuyển bài đăng sang trạng thái đã đóng")
    public ResponseEntity<ResponseData<Void>> closePost(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        roommateService.closePost(principal.getId(), id);
        return ResponseEntity.ok(ResponseData.success("Đã đóng bài đăng thành công!", null));
    }

    @RequestMapping(value = { "/posts/{id}/lock", "/posts/{id}/complete" }, method = { RequestMethod.PUT,
            RequestMethod.POST })
    @SecurityRequirement(name = "BearerAuth")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "UC 15: Chốt nhóm khi đã đủ người (2/2)", description = "Chuyển bài đăng sang Hoàn thành và đóng nhận đơn mới")
    public ResponseEntity<ResponseData<Void>> lockGroup(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        roommateService.lockGroup(principal.getId(), id);
        return ResponseEntity.ok(ResponseData.success("Chốt nhóm thành công!", null));
    }

    @PostMapping("/applications")
    @SecurityRequirement(name = "BearerAuth")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "UC 14: Xin gia nhập nhóm ở ghép", description = "Gửi đơn ứng tuyển kèm bảng trả lời khảo sát sinh hoạt để tính Matching Score")
    public ResponseEntity<ResponseData<RoommateApplicationResponse>> applyToGroup(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody RoommateApplicationRequest request) {
        RoommateApplicationResponse response = roommateService.applyToGroup(principal.getId(), request);
        return ResponseEntity.ok(ResponseData.success("Đã gửi đơn xin gia nhập nhóm thành công!", response));
    }

    @GetMapping("/posts/{id}/applications")
    @SecurityRequirement(name = "BearerAuth")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "UC 15: Xem danh sách ứng viên chờ duyệt", description = "Chủ phòng xem danh sách các đơn ứng tuyển và điểm tương thích sinh hoạt")
    public ResponseEntity<ResponseData<List<RoommateApplicationResponse>>> getPostApplications(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        List<RoommateApplicationResponse> list = roommateService.getPostApplications(principal.getId(), id);
        return ResponseEntity.ok(ResponseData.success(list));
    }

    @RequestMapping(value = { "/applications/{id}/approve" }, method = { RequestMethod.PUT, RequestMethod.POST })
    @SecurityRequirement(name = "BearerAuth")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "UC 15: Duyệt ứng viên vào nhóm", description = "Chấp thuận ứng viên phù hợp tiêu chí sinh hoạt vào nhóm chính thức")
    public ResponseEntity<ResponseData<Void>> approveApplication(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        roommateService.approveApplication(principal.getId(), id);
        return ResponseEntity.ok(ResponseData.success("Đã chấp thuận thành viên vào nhóm thành công!", null));
    }

    @RequestMapping(value = { "/applications/{id}/reject" }, method = { RequestMethod.PUT, RequestMethod.POST })
    @SecurityRequirement(name = "BearerAuth")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "UC 15: Từ chối ứng viên", description = "Từ chối đơn ứng tuyển kèm lý do lịch sự")
    public ResponseEntity<ResponseData<Void>> rejectApplication(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @RequestParam(required = false, defaultValue = "Tiêu chí sinh hoạt chưa phù hợp") String reason) {
        roommateService.rejectApplication(principal.getId(), id, reason);
        return ResponseEntity.ok(ResponseData.success("Đã từ chối đơn ứng tuyển!", null));
    }

    @GetMapping("/posts/{id}/messages")
    @SecurityRequirement(name = "BearerAuth")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Lấy lịch sử tin nhắn nhóm ở ghép", description = "Chủ phòng và thành viên đã duyệt được xem tin nhắn")
    public ResponseEntity<ResponseData<List<ChatMessageResponse>>> getGroupMessages(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        List<ChatMessageResponse> messages = chatService.getGroupMessages(principal.getId(), id);
        return ResponseEntity.ok(ResponseData.success(messages));
    }

    @PostMapping("/posts/{id}/messages")
    @SecurityRequirement(name = "BearerAuth")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Gửi tin nhắn vào nhóm ở ghép", description = "Lưu và phát broadcast tin nhắn vào nhóm")
    public ResponseEntity<ResponseData<ChatMessageResponse>> sendGroupMessage(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody SendChatMessageRequest request) {
        ChatMessageResponse response = chatService.saveAndBroadcastMessage(principal.getId(), id, request.getContent());
        return ResponseEntity.ok(ResponseData.success("Đã gửi tin nhắn thành công!", response));
    }

    @PostMapping("/posts/{id}/renew")
    @SecurityRequirement(name = "BearerAuth")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Gia hạn tin đăng tìm bạn ở ghép", description = "Chủ bài đăng gia hạn thêm 30 ngày và mở lại tin nếu đã đóng")
    public ResponseEntity<ResponseData<Void>> renewPost(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        chatService.renewPost(principal.getId(), id);
        return ResponseEntity.ok(ResponseData.success("Đã gia hạn bài đăng thêm 30 ngày thành công!", null));
    }

    @PostMapping("/posts/{id}/leave")
    @SecurityRequirement(name = "BearerAuth")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Rời khỏi bài đăng / nhóm ở ghép", description = "Chủ phòng đóng tin hoặc thành viên rút khỏi nhóm")
    public ResponseEntity<ResponseData<Void>> leavePost(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        roommateService.leavePost(principal.getId(), id);
        return ResponseEntity.ok(ResponseData.success("Đã rời khỏi nhóm ở ghép thành công!", null));
    }
}
