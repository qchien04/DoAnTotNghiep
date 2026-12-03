package com.doan.core.business.dto.user;

import com.doan.core.business.entity.Role;
import jakarta.validation.constraints.Email;
import lombok.Data;

@Data
public class UpdateAdminUserRequest {

    private String fullName;

    @Email(message = "Email không hợp lệ")
    private String email;

    private String phone;

    private Role role;

    private Boolean enabled;
}
