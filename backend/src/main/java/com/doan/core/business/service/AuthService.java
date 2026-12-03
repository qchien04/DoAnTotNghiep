package com.doan.core.business.service;

import com.doan.core.business.dto.auth.ChangePasswordRequest;
import com.doan.core.business.dto.auth.LoginRequest;
import com.doan.core.business.dto.auth.RefreshTokenRequest;
import com.doan.core.business.dto.auth.RegisterRequest;
import com.doan.core.business.dto.auth.ResetPasswordRequest;
import com.doan.core.business.dto.auth.AuthResponse;
import com.doan.core.business.dto.user.UserDto;

public interface AuthService {

    AuthResponse login(LoginRequest request);

    UserDto register(RegisterRequest request);

    AuthResponse refreshToken(RefreshTokenRequest request);

    void logout(String refreshToken);

    void logoutAll();

    void changePassword(ChangePasswordRequest request);

    void resetPassword(ResetPasswordRequest request);

    UserDto getMe();
}
