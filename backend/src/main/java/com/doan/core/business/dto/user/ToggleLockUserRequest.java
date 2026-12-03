package com.doan.core.business.dto.user;

import lombok.Data;

@Data
public class ToggleLockUserRequest {

    private boolean locked;
    private String reason;
    private String duration; // PERMANENT | TEMPORARY
}
