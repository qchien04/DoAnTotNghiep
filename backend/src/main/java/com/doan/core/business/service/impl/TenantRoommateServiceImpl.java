package com.doan.core.business.service.impl;

import com.doan.core.business.dto.tenant.*;
import com.doan.core.business.entity.*;
import com.doan.core.business.enums.*;
import com.doan.core.business.repository.*;
import com.doan.core.business.service.TenantRoommateService;
import com.doan.core.common.data.PageResponse;
import com.doan.core.common.exception.BaseException;
import com.doan.core.common.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class TenantRoommateServiceImpl implements TenantRoommateService {

    private final RoommatePostRepository postRepository;
    private final RoommateApplicationRepository applicationRepository;
    private final UserRepository userRepository;
    private final RoomRepository roomRepository;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<RoommatePostResponse> searchPosts(
            Long currentUserId,
            String keyword,
            String district,
            RoommatePostType postType,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            GenderPreference gender,
            Boolean noSmoking,
            String sleepTime,
            Pageable pageable) {

        log.info(
                "Tìm kiếm bài đăng ở ghép: currentUserId={}, keyword={}, district={}, postType={}, minPrice={}, maxPrice={}",
                currentUserId, keyword, district, postType, minPrice, maxPrice);

        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new BaseException(ErrorCode.BAD_REQUEST,
                    "Khoảng giá không hợp lệ (Giá tối thiểu lớn hơn giá tối đa)");
        }

        // Lấy vector sinh hoạt của người đang tìm kiếm (nếu đã đăng nhập)
        String userVector = null;
        if (currentUserId != null) {
            userVector = userRepository.findById(currentUserId)
                    .map(User::getLifestyleVector)
                    .orElse(null);
        }

        Page<RoommatePost> page = postRepository.searchPosts(
                (keyword != null && !keyword.isBlank()) ? keyword.trim() : null,
                (district != null && !district.isBlank()) ? district.trim() : null,
                postType,
                minPrice,
                maxPrice,
                pageable);

        final GenderPreference targetPref = gender;
        List<RoommatePostResponse> filtered = page.getContent().stream()
                .filter(p -> {
                    if (targetPref == null || targetPref == GenderPreference.ANY) {
                        return true;
                    }
                    GenderPreference postPref = p.getGenderPreference();
                    if (postPref == null || postPref == GenderPreference.ANY) {
                        return true;
                    }
                    return postPref == targetPref;
                })
                .filter(p -> noSmoking == null || !noSmoking || Boolean.TRUE.equals(p.getIsNoSmoking()))
                .map(p -> {
                    RoommatePostResponse res = mapToPostResponse(p);
                    res.setMatchPercentage(null);
                    return res;
                })
                .collect(Collectors.toList());

        return PageResponse.from(new PageImpl<>(filtered, pageable, page.getTotalElements()));
    }

    @Override
    @Transactional(readOnly = true)
    public RoommatePostResponse getPostById(Long id) {
        return getPostById(id, null);
    }

    @Override
    @Transactional(readOnly = true)
    public RoommatePostResponse getPostById(Long id, Long currentUserId) {
        RoommatePost post = postRepository.findById(id)
                .orElseThrow(() -> new BaseException(ErrorCode.NOT_FOUND, "Không tìm thấy bài đăng ở ghép"));
        RoommatePostResponse res = mapToPostResponse(post);
        res.setMatchPercentage(null);
        return res;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<RoommatePostResponse> getMyPosts(Long userId, String keyword, RoommatePostStatus status,
            RoommatePostType postType, int page, int size, String sortBy, String sortDirection) {
        String kw = (keyword != null && !keyword.trim().isBlank()) ? keyword.trim() : null;

        Sort sort;
        if (sortBy != null && !sortBy.isBlank()) {
            Sort.Direction direction = "asc".equalsIgnoreCase(sortDirection)
                    ? Sort.Direction.ASC
                    : Sort.Direction.DESC;
            String sortProperty = switch (sortBy.toLowerCase()) {
                case "createdat" -> "createdAt";
                case "shareprice" -> "sharePrice";
                case "status" -> "status";
                default -> "id";
            };
            sort = Sort.by(direction, sortProperty);
        } else {
            sort = Sort.by(Sort.Direction.DESC,
                    "createdAt");
        }

        int pageNumber = Math.max(0, page);
        int pageSize = size > 0 ? size : 10;
        Pageable pageable = PageRequest.of(pageNumber, pageSize, sort);

        log.info(
                "Lấy danh sách bài đăng của người thuê userId: {}, status: {}, postType: {}, keyword: {}, pageable: {}",
                userId, status, postType, kw, pageable);
        Page<RoommatePost> postsPage = postRepository.filterAuthorPosts(userId, status, postType, kw, pageable);
        Page<RoommatePostResponse> dtoPage = postsPage.map(this::mapToPostResponse);
        return PageResponse.from(dtoPage);
    }

    @Override
    @Transactional
    public RoommatePostResponse createPostWithRoom(Long userId, RoommatePostRequest request) {
        User author = userRepository.findById(userId)
                .orElseThrow(() -> new BaseException(ErrorCode.USER_NOT_FOUND));

        if (request.getTotalRoomPrice() != null && request.getSharePrice().compareTo(request.getTotalRoomPrice()) > 0) {
            throw new BaseException(ErrorCode.BAD_REQUEST,
                    "Giá đóng góp mỗi người không được vượt quá tổng tiền thuê phòng gốc!");
        }

        Room room = null;
        if (request.getRoomId() != null) {
            room = roomRepository.findById(request.getRoomId()).orElse(null);
        }

        GenderPreference genderPref = request.getGenderPreference() != null
                ? request.getGenderPreference()
                : GenderPreference.ANY;

        RoommatePost post = RoommatePost.builder()
                .author(author)
                .title(request.getTitle())
                .description(request.getDescription())
                .postType(RoommatePostType.HAS_ROOM)
                .room(room)
                .areaName(request.getRoomAddress() != null ? request.getRoomAddress()
                        : (room != null && room.getBuilding() != null ? room.getBuilding().getAddressDetail() : null))
                .district(request.getDistrict())
                .city(request.getCity() != null ? request.getCity() : "Hà Nội")
                .sharePrice(request.getSharePrice())
                .totalRoomPrice(request.getTotalRoomPrice() != null ? request.getTotalRoomPrice()
                        : request.getSharePrice().multiply(BigDecimal.valueOf(2)))
                .neededRoommates(request.getNeededRoommates() != null ? request.getNeededRoommates() : 1)
                .currentRoommates(1)
                .genderPreference(genderPref)
                .isNoSmoking(request.getIsNoSmoking() != null ? request.getIsNoSmoking() : true)
                .isPetFriendly(request.getIsPetFriendly() != null ? request.getIsPetFriendly() : false)
                .isAutoApprove(Boolean.TRUE.equals(request.getIsAutoApprove()))
                .expiresAt(java.time.LocalDateTime.now().plusDays(30))
                .status(RoommatePostStatus.OPEN)
                .build();

        RoommatePost saved = postRepository.save(post);
        log.info("Tạo bài đăng ở ghép có phòng thành công: id={}", saved.getId());
        return mapToPostResponse(saved);
    }

    @Override
    @Transactional
    public RoommatePostResponse createPostWithoutRoom(Long userId, RoommatePostRequest request) {
        User author = userRepository.findById(userId)
                .orElseThrow(() -> new BaseException(ErrorCode.USER_NOT_FOUND));

        GenderPreference genderPref = request.getGenderPreference() != null
                ? request.getGenderPreference()
                : GenderPreference.ANY;

        RoommatePost post = RoommatePost.builder()
                .author(author)
                .title(request.getTitle())
                .description(request.getDescription())
                .postType(RoommatePostType.SEARCHING_ROOM)
                .areaName(request.getRoomAddress())
                .district(request.getDistrict())
                .city(request.getCity() != null ? request.getCity() : "Hà Nội")
                .sharePrice(request.getSharePrice())
                .neededRoommates(request.getNeededRoommates() != null ? request.getNeededRoommates() : 2)
                .currentRoommates(1)
                .latitude(request.getLatitude() != null ? request.getLatitude() : 21.0056)
                .longitude(request.getLongitude() != null ? request.getLongitude() : 105.8433)
                .radiusKm(request.getRadiusKm() != null ? request.getRadiusKm() : 3.0)
                .genderPreference(genderPref)
                .isNoSmoking(request.getIsNoSmoking() != null ? request.getIsNoSmoking() : true)
                .isPetFriendly(request.getIsPetFriendly() != null ? request.getIsPetFriendly() : true)
                .isAutoApprove(Boolean.TRUE.equals(request.getIsAutoApprove()))
                .expiresAt(java.time.LocalDateTime.now().plusDays(30))
                .status(RoommatePostStatus.OPEN)
                .build();

        RoommatePost saved = postRepository.save(post);
        log.info("Tạo bài đăng ở ghép chưa có phòng thành công: id={}", saved.getId());
        return mapToPostResponse(saved);
    }

    @Override
    @Transactional
    public void closePost(Long userId, Long postId) {
        RoommatePost post = postRepository.findById(postId)
                .orElseThrow(() -> new BaseException(ErrorCode.NOT_FOUND, "Không tìm thấy bài đăng"));
        if (!post.getAuthor().getId().equals(userId)) {
            throw new BaseException(ErrorCode.FORBIDDEN, "Bạn không có quyền đóng bài đăng này");
        }
        post.setStatus(RoommatePostStatus.CLOSED);
        postRepository.save(post);
    }

    @Override
    @Transactional
    public void lockGroup(Long userId, Long postId) {
        RoommatePost post = postRepository.findById(postId)
                .orElseThrow(() -> new BaseException(ErrorCode.NOT_FOUND, "Không tìm thấy bài đăng"));
        if (!post.getAuthor().getId().equals(userId)) {
            throw new BaseException(ErrorCode.FORBIDDEN, "Bạn không có quyền chốt nhóm của bài đăng này");
        }
        post.setStatus(RoommatePostStatus.COMPLETED);
        postRepository.save(post);
        log.info("Chốt nhóm thành công cho bài đăng: id={}", post.getId());
    }

    @Override
    @Transactional
    public RoommateApplicationResponse applyToGroup(Long userId, RoommateApplicationRequest request) {
        User applicant = userRepository.findById(userId)
                .orElseThrow(() -> new BaseException(ErrorCode.USER_NOT_FOUND));

        RoommatePost post = postRepository.findById(request.getPostId())
                .orElseThrow(() -> new BaseException(ErrorCode.NOT_FOUND, "Không tìm thấy bài đăng"));

        if (post.getAuthor().getId().equals(userId)) {
            throw new BaseException(ErrorCode.BAD_REQUEST,
                    "Bạn là chủ bài đăng này, không thể tự ứng tuyển vào nhóm của mình");
        }

        if (applicationRepository.existsByPostIdAndApplicantIdAndStatus(post.getId(), userId,
                RoommateApplicationStatus.PENDING)) {
            throw new BaseException(ErrorCode.CONFLICT,
                    "Bạn đã gửi đơn xin gia nhập trước đó, vui lòng chờ chủ phòng phản hồi");
        }

        Gender appGender = request.getGender() != null ? request.getGender() : applicant.getGender();
        boolean appSmokes = Boolean.TRUE.equals(request.getIsSmoking()) || Boolean.TRUE.equals(applicant.getSmokes());
        boolean appHasPet = Boolean.TRUE.equals(request.getIsPet()) || Boolean.TRUE.equals(applicant.getHasPet());

        RoommateApplicationStatus initialStatus = RoommateApplicationStatus.PENDING;
        if (Boolean.TRUE.equals(post.getIsAutoApprove())) {
            if (post.getCurrentRoommates() >= post.getNeededRoommates() + 1) {
                throw new BaseException(ErrorCode.BAD_REQUEST, "Nhóm ở ghép đã đủ số lượng thành viên");
            }
            initialStatus = RoommateApplicationStatus.APPROVED;
            post.setCurrentRoommates(post.getCurrentRoommates() + 1);
            if (post.getCurrentRoommates() >= post.getNeededRoommates() + 1) {
                post.setStatus(RoommatePostStatus.COMPLETED);
            }
            postRepository.save(post);
            log.info("Tự động duyệt ứng viên userId={} vào bài đăng postId={}", userId, post.getId());
        }

        RoommateApplication app = RoommateApplication.builder()
                .post(post)
                .applicant(applicant)
                .introMessage(request.getIntroMessage())
                .gender(appGender)
                .isSmoking(appSmokes)
                .isPet(appHasPet)
                .lifestyleVector(null)
                .compatibilityScore(null)
                .isCustomized(false)
                .status(initialStatus)
                .build();

        RoommateApplication saved = applicationRepository.save(app);

        log.info("Nộp đơn xin vào nhóm thành công: appId={}, postId={}", saved.getId(), post.getId());

        return mapToApplicationResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RoommateApplicationResponse> getPostApplications(Long userId, Long postId) {
        RoommatePost post = postRepository.findById(postId)
                .orElseThrow(() -> new BaseException(ErrorCode.NOT_FOUND, "Không tìm thấy bài đăng"));
        if (!post.getAuthor().getId().equals(userId)) {
            throw new BaseException(ErrorCode.FORBIDDEN, "Bạn không có quyền xem danh sách ứng viên của bài đăng này");
        }

        return applicationRepository.findByPostIdOrderByCreatedAtDesc(postId).stream()
                .map(this::mapToApplicationResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void approveApplication(Long userId, Long applicationId) {
        RoommateApplication app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new BaseException(ErrorCode.NOT_FOUND, "Không tìm thấy đơn ứng tuyển"));

        RoommatePost post = app.getPost();
        if (!post.getAuthor().getId().equals(userId)) {
            throw new BaseException(ErrorCode.FORBIDDEN, "Bạn không phải chủ bài đăng để duyệt đơn này");
        }

        app.setStatus(RoommateApplicationStatus.APPROVED);
        applicationRepository.save(app);

        // Tăng số người hiện tại trong nhóm
        post.setCurrentRoommates(post.getCurrentRoommates() + 1);
        if (post.getCurrentRoommates() >= post.getNeededRoommates() + 1) {
            post.setStatus(RoommatePostStatus.COMPLETED);
        }
        postRepository.save(post);
        log.info("Duyệt ứng viên {} vào nhóm bài đăng {}", app.getApplicant().getFullName(), post.getId());
    }

    @Override
    @Transactional
    public void rejectApplication(Long userId, Long applicationId, String reason) {
        RoommateApplication app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new BaseException(ErrorCode.NOT_FOUND, "Không tìm thấy đơn ứng tuyển"));

        RoommatePost post = app.getPost();
        if (!post.getAuthor().getId().equals(userId)) {
            throw new BaseException(ErrorCode.FORBIDDEN, "Bạn không phải chủ bài đăng để từ chối đơn này");
        }

        app.setStatus(RoommateApplicationStatus.REJECTED);
        app.setRejectReason(reason);
        applicationRepository.save(app);
        log.info("Từ chối ứng viên {} của bài đăng {}: lý do={}", app.getApplicant().getFullName(), post.getId(),
                reason);
    }

    @Override
    @Transactional
    public void leavePost(Long userId, Long postId) {
        RoommatePost post = postRepository.findById(postId)
                .orElseThrow(() -> new BaseException(ErrorCode.NOT_FOUND, "Không tìm thấy bài đăng ở ghép"));

        if (post.getAuthor().getId().equals(userId)) {
            post.setStatus(RoommatePostStatus.CLOSED);
            postRepository.save(post);
            log.info("Chủ bài đăng userId={} đã đóng/rời khỏi bài đăng postId={}", userId, postId);
            return;
        }

        RoommateApplication app = applicationRepository.findByPostIdAndApplicantId(postId, userId)
                .orElseThrow(() -> new BaseException(ErrorCode.BAD_REQUEST, "Bạn chưa từng gửi đơn hoặc tham gia bài đăng ở ghép này"));

        if (app.getStatus() == RoommateApplicationStatus.APPROVED) {
            post.setCurrentRoommates(Math.max(1, post.getCurrentRoommates() - 1));
            if (post.getStatus() == RoommatePostStatus.COMPLETED) {
                post.setStatus(RoommatePostStatus.OPEN);
            }
            postRepository.save(post);
        }

        applicationRepository.delete(app);
        log.info("Người dùng userId={} đã hủy đơn/rời khỏi nhóm ở ghép postId={}", userId, postId);
    }

    private RoommatePostResponse mapToPostResponse(RoommatePost p) {
        List<String> images = new ArrayList<>();
        if (p.getRoom() != null) {
            if (p.getRoom().getCoverImageUrl() != null && !p.getRoom().getCoverImageUrl().isBlank()) {
                images.add(p.getRoom().getCoverImageUrl());
            }
            if (p.getRoom().getImages() != null) {
                p.getRoom().getImages().stream()
                        .map(RoomImage::getImageUrl)
                        .filter(url -> !images.contains(url))
                        .forEach(images::add);
            }
        }

        return RoommatePostResponse.builder()
                .id(p.getId())
                .title(p.getTitle())
                .description(p.getDescription())
                .postType(p.getPostType())
                .authorId(p.getAuthor() != null ? p.getAuthor().getId() : null)
                .authorName(p.getAuthor() != null ? p.getAuthor().getFullName() : null)
                .authorAvatar(p.getAuthor() != null ? p.getAuthor().getAvatarUrl() : null)
                .roomId(p.getRoom() != null ? p.getRoom().getId() : null)
                .roomName(p.getRoom() != null ? p.getRoom().getName() : null)
                .areaName(p.getAreaName())
                .district(p.getDistrict())
                .city(p.getCity())
                .sharePrice(p.getSharePrice())
                .totalRoomPrice(p.getTotalRoomPrice())
                .neededRoommates(p.getNeededRoommates())
                .currentRoommates(p.getCurrentRoommates())
                .latitude(p.getLatitude())
                .longitude(p.getLongitude())
                .radiusKm(p.getRadiusKm())
                .genderPreference(p.getGenderPreference())
                .isNoSmoking(p.getIsNoSmoking())
                .isPetFriendly(p.getIsPetFriendly())
                .lifestyleVector(null)
                .lifestyleAnswers(Collections.emptyList())
                .matchPercentage(null)
                .status(p.getStatus())
                .isAutoApprove(p.getIsAutoApprove())
                .roomImages(images)
                .expiresAt(p.getExpiresAt())
                .createdAt(p.getCreatedAt())
                .build();
    }

    private RoommateApplicationResponse mapToApplicationResponse(RoommateApplication a) {
        return RoommateApplicationResponse.builder()
                .id(a.getId())
                .postId(a.getPost().getId())
                .postTitle(a.getPost().getTitle())
                .applicantId(a.getApplicant().getId())
                .applicantName(a.getApplicant().getFullName())
                .applicantPhone(a.getApplicant().getPhone())
                .applicantAvatar(a.getApplicant().getAvatarUrl())
                .introMessage(a.getIntroMessage())
                .gender(a.getGender())
                .isSmoking(a.getIsSmoking())
                .isPet(a.getIsPet())
                .lifestyleVector(null)
                .isCustomized(false)
                .lifestyleAnswers(Collections.emptyList())
                .compatibilityScore(null)
                .status(a.getStatus())
                .rejectReason(a.getRejectReason())
                .createdAt(a.getCreatedAt())
                .build();
    }
}

