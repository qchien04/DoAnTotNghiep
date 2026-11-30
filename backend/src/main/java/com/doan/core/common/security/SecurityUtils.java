package com.doan.core.common.security;

import com.doan.core.common.exception.BaseException;
import com.doan.core.common.exception.ErrorCode;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

/**
 * Tiện ích truy xuất thông tin người dùng hiện tại từ Spring Security Context
 */
public final class SecurityUtils {

    private SecurityUtils() {
    }

    /**
     * Lấy ID của người dùng hiện tại đang đăng nhập trong SecurityContext
     */
    public static Long getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof UserPrincipal userPrincipal) {
            return userPrincipal.getId();
        }
        throw new BaseException(ErrorCode.UNAUTHORIZED, "Người dùng chưa đăng nhập hoặc phiên xác thực không hợp lệ");
    }

    /**
     * Lấy Optional ID của người dùng hiện tại (nếu có đăng nhập, ngược lại trả về Optional.empty())
     */
    public static Optional<Long> getCurrentUserIdOptional() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof UserPrincipal userPrincipal) {
            return Optional.ofNullable(userPrincipal.getId());
        }
        return Optional.empty();
    }

    /**
     * Lấy thông tin UserPrincipal hiện tại đang đăng nhập trong SecurityContext
     */
    public static UserPrincipal getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof UserPrincipal userPrincipal) {
            return userPrincipal;
        }
        throw new BaseException(ErrorCode.UNAUTHORIZED, "Người dùng chưa đăng nhập hoặc phiên xác thực không hợp lệ");
    }

    /**
     * Lấy Role dạng chuỗi (VD: ROLE_ADMIN, ROLE_LANDLORD, ROLE_TENANT) của người dùng hiện tại
     */
    public static String getCurrentUserRole() {
        return getCurrentUser().getRole();
    }
}
