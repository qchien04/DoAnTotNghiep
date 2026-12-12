package com.doan.core.business.service.impl;

import com.doan.core.business.dto.roommate.RoommatePostResponse;
import com.doan.core.business.dto.user.PublicTenantResponse;
import com.doan.core.business.entity.RoommatePost;
import com.doan.core.business.entity.User;
import com.doan.core.business.enums.RoommatePostStatus;
import com.doan.core.business.repository.RoommatePostRepository;
import com.doan.core.business.repository.UserRepository;
import com.doan.core.business.service.PublicTenantService;
import com.doan.core.common.exception.BaseException;
import com.doan.core.common.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PublicTenantServiceImpl implements PublicTenantService {

    private final UserRepository userRepository;
    private final RoommatePostRepository roommatePostRepository;

    @Override
    public PublicTenantResponse getTenantProfile(Long id) {
        User tenant = userRepository.findPublicTenantById(id)
                .orElseThrow(() -> new BaseException(ErrorCode.USER_NOT_FOUND, "Không tìm thấy thông tin người thuê"));

        List<RoommatePost> openPosts = roommatePostRepository.findByAuthorIdAndStatusOrderByCreatedAtDesc(
                tenant.getId(), RoommatePostStatus.OPEN);
        List<RoommatePostResponse> postResponses = openPosts.stream()
                .map(RoommatePostResponse::fromEntity)
                .toList();

        return PublicTenantResponse.builder()
                .id(tenant.getId())
                .fullName(tenant.getFullName())
                .avatarUrl(tenant.getAvatarUrl())
                .gender(tenant.getGender())
                .genderPreference(tenant.getGenderPreference())
                .smokes(tenant.getSmokes())
                .hasPet(tenant.getHasPet())
                .bio(tenant.getBio())
                .joinedAt(tenant.getCreatedAt())
                .openPostsCount(postResponses.size())
                .posts(postResponses)
                .build();
    }
}
