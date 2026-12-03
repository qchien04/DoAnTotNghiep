package com.doan.core.business.controller.admin;

import com.doan.core.business.dto.user.CreateAdminUserRequest;
import com.doan.core.business.dto.user.ToggleLockUserRequest;
import com.doan.core.business.dto.user.UpdateAdminUserRequest;
import com.doan.core.business.dto.user.UserFilterRequest;
import com.doan.core.business.dto.user.UserDto;
import com.doan.core.business.service.UserService;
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
@RequestMapping({"/api/admin/users", "/api/v1/admin/users"})
@RequiredArgsConstructor
@SecurityRequirement(name = "BearerAuth")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Quản trị viên - Quản lý Người dùng", description = "Xem, thêm, sửa và khóa/mở khóa tài khoản người dùng")
public class AdminUserController {

    private final UserService userService;

    @GetMapping
    @Operation(summary = "Danh sách người dùng có lọc và phân trang")
    public ResponseEntity<PageResponse<UserDto>> getUsers(@ModelAttribute UserFilterRequest filter) {
        return ResponseEntity.ok(userService.getUsers(filter));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Xem chi tiết người dùng theo ID")
    public ResponseEntity<UserDto> getUserById(@PathVariable Long id) {
        return ResponseEntity.ok(userService.getUserById(id));
    }

    @PostMapping
    @Operation(summary = "Tạo tài khoản người dùng mới")
    public ResponseEntity<UserDto> createUser(@Valid @RequestBody CreateAdminUserRequest request) {
        return ResponseEntity.ok(userService.createUserByAdmin(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Cập nhật thông tin và phân quyền người dùng")
    public ResponseEntity<UserDto> updateUser(
            @PathVariable Long id,
            @Valid @RequestBody UpdateAdminUserRequest request) {
        return ResponseEntity.ok(userService.updateUserByAdmin(id, request));
    }

    @PostMapping("/{id}/toggle-lock")
    @Operation(summary = "Khóa hoặc mở khóa tài khoản người dùng")
    public ResponseEntity<UserDto> toggleLockUser(
            @PathVariable Long id,
            @RequestBody ToggleLockUserRequest request) {
        return ResponseEntity.ok(userService.toggleLockUserByAdmin(id, request));
    }
}
