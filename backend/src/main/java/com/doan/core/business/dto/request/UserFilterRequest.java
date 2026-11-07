package com.doan.core.business.dto.request;

import com.doan.core.business.entity.Role;
import com.doan.core.business.enums.UserStatus;
import com.doan.core.common.data.PagingRequest;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UserFilterRequest extends PagingRequest {

    private String keyword;
    private Role role;
    private UserStatus status;

    public String getResolvedKeyword() {
        if (keyword != null && !keyword.trim().isBlank()) {
            return keyword.trim();
        }
        return null;
    }
}
