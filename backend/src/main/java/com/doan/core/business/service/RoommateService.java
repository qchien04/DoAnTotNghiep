package com.doan.core.business.service;

import com.doan.core.business.dto.roommate.RoommateApplicationRequest;
import com.doan.core.business.dto.roommate.RoommateApplicationResponse;
import com.doan.core.business.dto.roommate.RoommatePostRequest;
import com.doan.core.business.dto.roommate.RoommatePostResponse;
import com.doan.core.business.enums.GenderPreference;
import com.doan.core.business.enums.RoommatePostStatus;
import com.doan.core.common.data.PageResponse;

import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import com.doan.core.business.dto.roommate.RoommatePostSearchRequest;
import com.doan.core.business.dto.roommate.TenantMyRoommatePostFilterRequest;
import com.doan.core.business.dto.roommate.TenantRejectApplicationRequest;

import java.util.List;

public interface RoommateService {

        // UC 11: Tìm kiếm bài đăng ở ghép
        PageResponse<RoommatePostResponse> searchPosts(RoommatePostSearchRequest request);

        // Chi tiết bài đăng
        RoommatePostResponse getPostById(Long id);

        // Danh sách bài đăng của bản thân
        PageResponse<RoommatePostResponse> getMyPosts(TenantMyRoommatePostFilterRequest filter);

// Hợp nhất đăng bài tìm bạn ở ghép
        RoommatePostResponse createPost(RoommatePostRequest request);

        // Đóng bài đăng
        void closePost(Long postId);

        // Mở lại bài đăng đã đóng
        void reopenPost(Long postId);

        // UC 15: Chốt nhóm khi đã đủ người (2/2)
        void lockGroup(Long postId);

        // UC 14: Gửi đơn ứng tuyển ở ghép & tính Matching Score
        RoommateApplicationResponse applyToGroup(RoommateApplicationRequest request);

        // UC 15: Lấy danh sách ứng viên chờ duyệt của bài đăng
        List<RoommateApplicationResponse> getPostApplications(Long postId);

        // UC 15: Duyệt ứng viên vào nhóm
        void approveApplication(Long applicationId);

        // UC 15: Từ chối ứng viên
        void rejectApplication(Long applicationId, TenantRejectApplicationRequest request);

        // Rời khỏi bài đăng / nhóm ở ghép
        void leavePost(Long postId);

        // Kick / Mời 1 thành viên rời khỏi nhóm
        void kickMember(Long postId, Long applicationId);
}
