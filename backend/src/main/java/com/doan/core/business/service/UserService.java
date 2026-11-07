package com.doan.core.business.service;

import com.doan.core.business.dto.request.UpdateProfileRequest;
import com.doan.core.business.dto.response.UserDto;
import com.doan.core.business.dto.request.UserFilterRequest;
import com.doan.core.common.data.PageResponse;

public interface UserService {

    PageResponse<UserDto> getUsers(UserFilterRequest filter);

    UserDto getUserById(Long id);

    UserDto updateProfile(UpdateProfileRequest request);

    long countUsers();
}
