package com.doan.core.business.service.impl;

import com.doan.core.business.dto.report.PublicUserProfileResponse;
import com.doan.core.business.dto.user.CreateAdminUserRequest;
import com.doan.core.business.dto.user.ToggleLockUserRequest;
import com.doan.core.business.dto.user.UpdateAdminUserRequest;
import com.doan.core.business.dto.user.UpdateProfileRequest;
import com.doan.core.business.dto.user.UserFilterRequest;
import com.doan.core.business.dto.user.UserDto;
import com.doan.core.business.entity.Room;
import com.doan.core.business.entity.User;
import com.doan.core.business.enums.RoomStatus;
import com.doan.core.business.enums.UserStatus;
import com.doan.core.business.repository.RefreshTokenRepository;
import com.doan.core.business.repository.RoomRepository;
import com.doan.core.business.repository.UserRepository;
import com.doan.core.business.service.ReportService;
import com.doan.core.business.service.UserService;
import com.doan.core.common.data.PageResponse;
import com.doan.core.common.exception.BaseException;
import com.doan.core.common.exception.ErrorCode;
import com.doan.core.common.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final RoomRepository roomRepository;
    private final ReportService reportService;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<UserDto> getUsers(UserFilterRequest filter) {
        if (filter == null) {
            filter = new UserFilterRequest();
        }
        Page<User> userPage = userRepository.filterUsers(
                filter.getRole(),
                filter.getStatus(),
                filter.getResolvedKeyword(),
                filter.toPageable());
        Page<UserDto> dtoPage = userPage.map(UserDto::fromEntity);
        return PageResponse.from(dtoPage);
    }

    @Override
    @Transactional(readOnly = true)
    public UserDto getUserById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new BaseException(ErrorCode.USER_NOT_FOUND));
        return UserDto.fromEntity(user);
    }

    @Override
    @Transactional
    public UserDto updateProfile(UpdateProfileRequest request) {
        Long userId = SecurityUtils.getCurrentUserId();
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BaseException(ErrorCode.USER_NOT_FOUND));

        if (request.getFullName() != null && !request.getFullName().isBlank()) {
            user.setFullName(request.getFullName().trim());
        }
        if (request.getPhone() != null) {
            user.setPhone(request.getPhone().trim());
        }
        if (request.getDateOfBirth() != null) {
            user.setDateOfBirth(request.getDateOfBirth());
        }
        if (request.getGender() != null) {
            user.setGender(request.getGender());
        }
        if (request.getGenderPreference() != null) {
            user.setGenderPreference(request.getGenderPreference());
        }
        if (request.getSmokes() != null) {
            user.setSmokes(request.getSmokes());
        }
        if (request.getHasPet() != null) {
            user.setHasPet(request.getHasPet());
        }
        if (request.getBio() != null) {
            user.setBio(request.getBio());
        }
        if (request.getAvatarUrl() != null && !request.getAvatarUrl().isBlank()) {
            user.setAvatarUrl(request.getAvatarUrl());
        }

        User saved = userRepository.save(user);
        log.info("Cập nhật thông tin người dùng id={}", saved.getId());
        return UserDto.fromEntity(saved);
    }

    @Override
    @Transactional
    public UserDto createUserByAdmin(CreateAdminUserRequest request) {
        String username = request.getUsername().trim();
        String email = request.getEmail().trim();

        if (userRepository.existsByUsername(username)) {
            throw new BaseException(ErrorCode.USERNAME_ALREADY_EXISTS);
        }
        if (userRepository.existsByEmail(email)) {
            throw new BaseException(ErrorCode.EMAIL_ALREADY_EXISTS);
        }
        String phone = request.getPhone() != null && !request.getPhone().isBlank() ? request.getPhone().trim() : null;
        if (phone != null && userRepository.existsByPhone(phone)) {
            throw new BaseException(ErrorCode.CONFLICT, "Số điện thoại đã tồn tại trong hệ thống");
        }

        User user = User.builder()
                .username(username)
                .password(passwordEncoder.encode(request.getPassword()))
                .fullName(request.getFullName().trim())
                .email(email)
                .phone(phone)
                .role(request.getRole())
                .status(UserStatus.ACTIVE)
                .enabled(request.getEnabled() == null || Boolean.TRUE.equals(request.getEnabled()))
                .failedLoginAttempts(0)
                .build();

        User saved = userRepository.save(user);
        log.info("Admin tạo mới người dùng id={}, username={}", saved.getId(), saved.getUsername());
        return UserDto.fromEntity(saved);
    }

    @Override
    @Transactional
    public UserDto updateUserByAdmin(Long id, UpdateAdminUserRequest request) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new BaseException(ErrorCode.USER_NOT_FOUND));

        if (request.getFullName() != null && !request.getFullName().isBlank()) {
            user.setFullName(request.getFullName().trim());
        }
        if (request.getEmail() != null && !request.getEmail().isBlank()) {
            String email = request.getEmail().trim();
            userRepository.findByEmail(email)
                    .filter(existing -> !Objects.equals(existing.getId(), id))
                    .ifPresent(existing -> {
                        throw new BaseException(ErrorCode.EMAIL_ALREADY_EXISTS);
                    });
            user.setEmail(email);
        }
        if (request.getPhone() != null) {
            String phone = request.getPhone().trim();
            if (!phone.isEmpty()) {
                userRepository.findByPhone(phone)
                        .filter(existing -> !Objects.equals(existing.getId(), id))
                        .ifPresent(existing -> {
                            throw new BaseException(ErrorCode.CONFLICT, "Số điện thoại đã được sử dụng");
                        });
                user.setPhone(phone);
            } else {
                user.setPhone(null);
            }
        }
        if (request.getRole() != null) {
            user.setRole(request.getRole());
        }
        if (request.getEnabled() != null) {
            user.setEnabled(request.getEnabled());
        }

        User saved = userRepository.save(user);
        log.info("Admin cập nhật người dùng id={}", saved.getId());
        return UserDto.fromEntity(saved);
    }

    @Override
    @Transactional
    public UserDto toggleLockUserByAdmin(Long id, ToggleLockUserRequest request) {
        Long currentAdminId = SecurityUtils.getCurrentUserId();
        if (Objects.equals(currentAdminId, id) && request.isLocked()) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Không thể tự khóa tài khoản quản trị viên đang đăng nhập");
        }

        User user = userRepository.findById(id)
                .orElseThrow(() -> new BaseException(ErrorCode.USER_NOT_FOUND));

        if (request.isLocked()) {
            user.setStatus(UserStatus.LOCKED);
            user.setEnabled(false);
            user.setLockedReason(request.getReason() != null && !request.getReason().isBlank()
                    ? request.getReason().trim()
                    : "Bị khóa bởi quản trị viên");
            if ("TEMPORARY".equalsIgnoreCase(request.getDuration())) {
                user.setLockedUntil(Instant.now().plus(Duration.ofDays(30)));
            } else {
                user.setLockedUntil(null);
            }
            refreshTokenRepository.revokeAllByUserId(user.getId());

            List<Room> rooms = roomRepository.findAllByLandlordId(user.getId());
            if (rooms != null && !rooms.isEmpty()) {
                rooms.forEach(r -> {
                    r.setIsPublic(false);
                    if (r.getStatus() == RoomStatus.AVAILABLE) {
                        r.setStatus(RoomStatus.STOPPED);
                    }
                });
                roomRepository.saveAll(rooms);
            }
        } else {
            user.setStatus(UserStatus.ACTIVE);
            user.setEnabled(true);
            user.setLockedReason(null);
            user.setLockedUntil(null);
            user.setFailedLoginAttempts(0);
        }

        User saved = userRepository.save(user);
        log.info("Admin [{}] cập nhật trạng thái khóa user id={} -> locked={}", currentAdminId, id, request.isLocked());
        return UserDto.fromEntity(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PublicUserProfileResponse getPublicUserProfile(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BaseException(ErrorCode.USER_NOT_FOUND));

        return PublicUserProfileResponse.builder()
                .user(UserDto.forPublicProfile(user))
                .warningHistory(reportService.getResolvedWarningsForUser(userId))
                .build();
    }
}
