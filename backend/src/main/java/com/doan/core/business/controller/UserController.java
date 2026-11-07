package com.doan.core.business.controller;

import com.doan.core.business.dto.request.UpdateProfileRequest;
import com.doan.core.business.dto.request.UserFilterRequest;
import com.doan.core.business.dto.response.UserDto;
import com.doan.core.business.service.UserService;
import com.doan.core.common.data.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping({ "/api/v1/users", "/api/admin/users" })
@RequiredArgsConstructor
@SecurityRequirement(name = "BearerAuth")
@Tag(name = "2. Quản lý Người dùng (Users)", description = "Các API quản lý danh sách người dùng hệ thống")
public class UserController {

    private final UserService userService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
    @Operation(summary = "Danh sách người dùng có phân trang và bộ lọc", description = "Lọc theo từ khóa (họ tên, email, sđt, username), vai trò, trạng thái và sắp xếp phân trang")
    public ResponseEntity<PageResponse<UserDto>> getUsers(@ModelAttribute UserFilterRequest filter) {
        PageResponse<UserDto> users = userService.getUsers(filter);
        return ResponseEntity.ok(users);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
    @Operation(summary = "Xem chi tiết người dùng theo ID")
    public ResponseEntity<UserDto> getUserById(@PathVariable Long id) {
        UserDto userDto = userService.getUserById(id);
        return ResponseEntity.ok(userDto);
    }

    @PutMapping("/profile")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Cập nhật thông tin cá nhân của người dùng hiện tại")
    public ResponseEntity<UserDto> updateProfile(@RequestBody UpdateProfileRequest request) {
        UserDto userDto = userService.updateProfile(request);
        return ResponseEntity.ok(userDto);
    }
}
