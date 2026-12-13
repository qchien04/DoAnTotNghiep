package com.doan.core.business.service;

import com.doan.core.business.dto.report.PublicUserProfileResponse;
import com.doan.core.business.dto.user.CreateAdminUserRequest;
import com.doan.core.business.dto.user.ToggleLockUserRequest;
import com.doan.core.business.dto.user.UpdateAdminUserRequest;
import com.doan.core.business.dto.user.UpdateProfileRequest;
import com.doan.core.business.dto.user.UserDto;
import com.doan.core.business.dto.user.UserFilterRequest;
import com.doan.core.common.data.PageResponse;

public interface UserService {

    PageResponse<UserDto> getUsers(UserFilterRequest filter);

    UserDto getUserById(Long id);

    UserDto updateProfile(UpdateProfileRequest request);

    UserDto createUserByAdmin(CreateAdminUserRequest request);

    UserDto updateUserByAdmin(Long id, UpdateAdminUserRequest request);

    UserDto toggleLockUserByAdmin(Long id, ToggleLockUserRequest request);

    PublicUserProfileResponse getPublicUserProfile(Long userId);
}
