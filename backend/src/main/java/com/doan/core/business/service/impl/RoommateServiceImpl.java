package com.doan.core.business.service.impl;

import com.doan.core.business.dto.roommate.*;
import com.doan.core.business.dto.user.UserSummary;
import com.doan.core.business.entity.*;
import com.doan.core.business.enums.*;
import com.doan.core.business.repository.*;
import com.doan.core.business.service.ConversationService;
import com.doan.core.business.service.RoommateService;
import com.doan.core.common.data.PageResponse;
import com.doan.core.common.exception.BaseException;
import com.doan.core.common.exception.ErrorCode;
import com.doan.core.common.security.SecurityUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class RoommateServiceImpl implements RoommateService {

    private static final double DEFAULT_LAT = 21.0285;
    private static final double DEFAULT_LNG = 105.8048;
    private static final double DEFAULT_RADIUS_KM = 3.0;

    private final RoommatePostRepository postRepository;
    private final RoommatePostImageRepository postImageRepository;
    private final RoommateApplicationRepository applicationRepository;
    private final UserRepository userRepository;
    private final RoomRepository roomRepository;
    private final ContractRepository contractRepository;
    private final ConversationService conversationService;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<RoommatePostResponse> searchPosts(RoommatePostSearchRequest request) {
        if (request == null) {
            request = new RoommatePostSearchRequest();
        }
        Long currentUserId = SecurityUtils.getCurrentUserIdOptional().orElse(null);
        String keyword = request.getKeyword();
        String district = request.getDistrict();
        Boolean hasRoom = request.getHasRoom();
        BigDecimal minPrice = request.getMinPrice();
        BigDecimal maxPrice = request.getMaxPrice();
        GenderPreference gender = request.getGender();
        Boolean noSmoking = request.getNoSmoking();
        Pageable pageable = request.toPageable();

        log.info(
                "Tìm kiếm bài đăng ở ghép: currentUserId={}, keyword={}, district={}, hasRoom={}, minPrice={}, maxPrice={}",
                currentUserId, keyword, district, hasRoom, minPrice, maxPrice);

        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new BaseException(ErrorCode.BAD_REQUEST,
                    "Khoảng giá không hợp lệ (Giá tối thiểu lớn hơn giá tối đa)");
        }

        Page<RoommatePost> page = postRepository.searchPosts(
                request.getAuthorId(),
                (keyword != null && !keyword.isBlank()) ? keyword.trim() : null,
                (district != null && !district.isBlank()) ? district.trim() : null,
                hasRoom,
                minPrice,
                maxPrice,
                gender,
                noSmoking,
                pageable);

        return PageResponse.from(page.map(RoommatePostResponse::fromEntity));
    }

    @Override
    @Transactional(readOnly = true)
    public RoommatePostResponse getPostById(Long id) {
        Long currentUserId = SecurityUtils.getCurrentUserIdOptional().orElse(null);
        RoommatePost post = findPostOrThrow(id);
        RoommatePostResponse res = enrichWithUserContext(post, currentUserId);

        List<RoommateMemberDto> memberList = new ArrayList<>();
        RoommateMemberDto authorMember = RoommateMemberDto.fromAuthor(post);
        if (authorMember != null) {
            memberList.add(authorMember);
        }

        applicationRepository.findByPostIdOrderByCreatedAtDesc(id).stream()
                .filter(a -> a.getStatus() == RoommateApplicationStatus.APPROVED)
                .filter(a -> a.getApplicant() != null
                        && (post.getAuthor() == null || !a.getApplicant().getId().equals(post.getAuthor().getId())))
                .map(RoommateMemberDto::fromApplication)
                .forEach(memberList::add);

        res.setMembers(memberList);
        return res;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<RoommatePostResponse> getMyPosts(TenantMyRoommatePostFilterRequest filter) {
        Long userId = SecurityUtils.getCurrentUserId();
        TenantMyRoommatePostFilterRequest safeFilter = filter != null ? filter : new TenantMyRoommatePostFilterRequest();
        String kw = safeFilter.getResolvedKeyword();
        Pageable pageable = safeFilter.toPageable();

        log.info("Lấy danh sách bài đăng của người thuê userId={}, status={}, hasRoom={}, keyword={}, pageable={}",
                userId, safeFilter.getStatus(), safeFilter.getHasRoom(), kw, pageable);

        Page<RoommatePost> postsPage = postRepository.filterUserPosts(
                userId, safeFilter.getStatus(), safeFilter.getHasRoom(), kw, pageable);
        return PageResponse.from(postsPage.map(p -> enrichWithUserContext(p, userId)));
    }

    @Override
    @Transactional
    public RoommatePostResponse createPost(RoommatePostRequest request) {
        Long userId = SecurityUtils.getCurrentUserId();
        User author = userRepository.findById(userId)
                .orElseThrow(() -> new BaseException(ErrorCode.USER_NOT_FOUND));

        Room room = null;
        String serviceDetailsJson = null;
        String areaName = request.getRoomAddress();
        BigDecimal totalRoomPrice = request.getTotalRoomPrice();
        Double lat = request.getLatitude();
        Double lng = request.getLongitude();
        Double radius = request.getRadiusKm();

        if (request.getRoomId() != null) {
            room = roomRepository.findById(request.getRoomId())
                    .orElseThrow(() -> new BaseException(ErrorCode.NOT_FOUND, "Không tìm thấy phòng trọ"));

            Contract activeContract = contractRepository
                    .findActiveContractByUserIdAndRoomId(userId, TenantLinkStatus.LINKED, room.getId())
                    .orElse(null);

            List<PostServiceDto> serviceDtos = buildServiceSnapshots(activeContract, room);
            serviceDetailsJson = serializeServices(room.getId(), serviceDtos);

            if (activeContract != null) {
                totalRoomPrice = BigDecimal.valueOf(activeContract.getRentPrice());
            } else {
                totalRoomPrice = room.getListedPrice() != null ? BigDecimal.valueOf(room.getListedPrice()) : null;
            }

            if (areaName == null || areaName.isBlank()) {
                if (room.getAddressDetail() != null && !room.getAddressDetail().isBlank()) {
                    areaName = room.getAddressDetail();
                } else if (room.getBuilding() != null) {
                    areaName = room.getBuilding().getAddressDetail();
                }
            }
            if (lat == null && room.getLatitude() != null) {
                lat = room.getLatitude();
            }
            if (lng == null && room.getLongitude() != null) {
                lng = room.getLongitude();
            }
        } else {
            if (lat == null) lat = DEFAULT_LAT;
            if (lng == null) lng = DEFAULT_LNG;
            if (radius == null) radius = DEFAULT_RADIUS_KM;
        }

        if (totalRoomPrice != null && request.getSharePrice().compareTo(totalRoomPrice) > 0) {
            throw new BaseException(ErrorCode.BAD_REQUEST,
                    "Giá đóng góp mỗi người không được vượt quá tổng tiền thuê phòng gốc!");
        }

        int needed = request.getNeededRoommates() != null ? request.getNeededRoommates() : 1;
        BigDecimal resolvedTotalPrice = totalRoomPrice != null
                ? totalRoomPrice
                : request.getSharePrice().multiply(BigDecimal.valueOf(needed + 1L));

        RoommatePostType postType = (room != null)
                ? RoommatePostType.HAS_ROOM
                : (request.getPostType() != null ? request.getPostType() : RoommatePostType.SEARCHING_ROOM);

        RoommatePost post = RoommatePost.builder()
                .author(author)
                .title(request.getTitle())
                .description(request.getDescription())
                .postType(postType)
                .room(room)
                .areaName(areaName)
                .district(request.getDistrict())
                .city(request.getCity() != null ? request.getCity() : "Hà Nội")
                .sharePrice(request.getSharePrice())
                .totalRoomPrice(resolvedTotalPrice)
                .neededRoommates(needed)
                .currentRoommates(1)
                .latitude(lat)
                .longitude(lng)
                .radiusKm(radius)
                .genderPreference(request.getGenderPreference() != null ? request.getGenderPreference() : GenderPreference.ANY)
                .isNoSmoking(request.getIsNoSmoking() != null ? request.getIsNoSmoking() : true)
                .isPetFriendly(request.getIsPetFriendly() != null ? request.getIsPetFriendly() : false)
                .isAutoApprove(Boolean.TRUE.equals(request.getIsAutoApprove()))
                .serviceDetails(serviceDetailsJson)
                .expiresAt(LocalDateTime.now().plusDays(30))
                .status(RoommatePostStatus.OPEN)
                .build();

        RoommatePost saved = postRepository.save(post);
        if (request.getImageUrls() != null && !request.getImageUrls().isEmpty()) {
            List<RoommatePostImage> postImages = new ArrayList<>();
            int order = 0;
            for (String url : request.getImageUrls()) {
                if (url != null && !url.isBlank()) {
                    postImages.add(RoommatePostImage.builder()
                            .post(saved)
                            .imageUrl(url.trim())
                            .displayOrder(order++)
                            .build());
                }
            }
            saved.setImages(postImageRepository.saveAll(postImages));
        }
        conversationService.syncGroupParticipant(saved, author);
        log.info("Tạo bài đăng ở ghép thành công: id={}, postType={}, hasRoom={}",
                saved.getId(), saved.getPostType(), saved.getRoom() != null);
        return RoommatePostResponse.fromEntity(saved);
    }

    @Override
    @Transactional
    public void closePost(Long postId) {
        Long userId = SecurityUtils.getCurrentUserId();
        RoommatePost post = findPostOrThrow(postId);
        verifyAuthor(post, userId, "Bạn không có quyền đóng bài đăng này");
        post.setStatus(RoommatePostStatus.CLOSED);
        postRepository.save(post);
    }

    @Override
    @Transactional
    public void reopenPost(Long postId) {
        Long userId = SecurityUtils.getCurrentUserId();
        RoommatePost post = findPostOrThrow(postId);
        verifyAuthor(post, userId, "Bạn không có quyền mở lại bài đăng này");
        if (post.getStatus() != RoommatePostStatus.CLOSED && post.getStatus() != RoommatePostStatus.COMPLETED) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Chỉ bài đăng đang đóng mới có thể mở lại");
        }
        validateCanReopenRoomPost(post, userId, contractRepository);
        post.setStatus(RoommatePostStatus.OPEN);
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime maxExpiry = now.plusDays(30);
        if (post.getExpiresAt() == null || post.getExpiresAt().isBefore(now) || post.getExpiresAt().isAfter(maxExpiry)) {
            post.setExpiresAt(maxExpiry);
        }
        postRepository.save(post);
        log.info("Chủ bài đăng userId={} đã mở lại bài đăng postId={}", userId, postId);
    }

    static void validateCanReopenRoomPost(RoommatePost post, Long userId, ContractRepository contractRepository) {
        if (post.getRoom() == null) {
            return;
        }
        Room room = post.getRoom();
        boolean hasActiveContract = contractRepository
                .findActiveContractByUserIdAndRoomId(userId, TenantLinkStatus.LINKED, room.getId())
                .isPresent();
        if (hasActiveContract) {
            return;
        }
        LocalDateTime since = post.getCreatedAt() != null
                ? post.getCreatedAt()
                : LocalDateTime.of(1970, 1, 1, 0, 0);
        boolean terminatedSincePostCreated = contractRepository
                .existsTerminatedContractByUserIdAndRoomIdSince(
                        userId, TenantLinkStatus.LINKED, room.getId(), since);
        if (terminatedSincePostCreated) {
            throw new BaseException(ErrorCode.BAD_REQUEST,
                    "Hợp đồng thuê phòng này đã thanh lý, bạn không thể mở lại bài đăng đã đóng");
        }
        if (room.getStatus() != RoomStatus.AVAILABLE) {
            throw new BaseException(ErrorCode.BAD_REQUEST,
                    "Phòng này hiện không còn trống hoặc đã có người thuê, không thể mở lại bài đăng tìm bạn ở ghép");
        }
    }

    @Override
    @Transactional
    public void lockGroup(Long postId) {
        Long userId = SecurityUtils.getCurrentUserId();
        RoommatePost post = findPostOrThrow(postId);
        verifyAuthor(post, userId, "Bạn không có quyền hoàn thành bài đăng này");
        post.setStatus(RoommatePostStatus.COMPLETED);
        postRepository.save(post);
        log.info("Chủ bài đăng userId={} đã hoàn thành bài đăng postId={}", userId, postId);
    }

    @Override
    @Transactional
    public RoommateApplicationResponse applyToGroup(RoommateApplicationRequest request) {
        Long userId = SecurityUtils.getCurrentUserId();
        User applicant = userRepository.findById(userId)
                .orElseThrow(() -> new BaseException(ErrorCode.USER_NOT_FOUND));
        RoommatePost post = findPostOrThrow(request.getPostId());

        if (post.getStatus() != RoommatePostStatus.OPEN) {
            throw new BaseException(ErrorCode.BAD_REQUEST,
                    post.getStatus() == RoommatePostStatus.COMPLETED
                            ? "Nhóm ở ghép đã hoàn thành danh sách, không nhận thêm đơn ứng tuyển!"
                            : "Bài đăng này đã đóng, không nhận thêm đơn ứng tuyển!");
        }

        if (post.getAuthor().getId().equals(userId)) {
            throw new BaseException(ErrorCode.BAD_REQUEST,
                    "Bạn là chủ bài đăng này, không thể tự ứng tuyển vào nhóm của mình");
        }

        if (applicationRepository.existsByPostIdAndApplicantIdAndStatus(
                post.getId(), userId, RoommateApplicationStatus.PENDING)) {
            throw new BaseException(ErrorCode.CONFLICT,
                    "Bạn đã gửi đơn xin gia nhập trước đó, vui lòng chờ chủ phòng phản hồi");
        }

        Gender appGender = request.getGender() != null ? request.getGender() : applicant.getGender();
        boolean appSmokes = request.getIsSmoking() != null
                ? Boolean.TRUE.equals(request.getIsSmoking())
                : Boolean.TRUE.equals(applicant.getSmokes());
        boolean appHasPet = request.getIsPet() != null
                ? Boolean.TRUE.equals(request.getIsPet())
                : Boolean.TRUE.equals(applicant.getHasPet());

        validateApplicationDealbreakers(post, appGender, appSmokes, appHasPet);

        int maxCapacity = (post.getNeededRoommates() != null ? post.getNeededRoommates() : 1) + 1;
        boolean isFull = post.getCurrentRoommates() >= maxCapacity;
        RoommateApplicationStatus initialStatus = RoommateApplicationStatus.PENDING;

        // Kể cả khi đủ số lượng người, bài đăng vẫn giữ nguyên trạng thái OPEN cho tới khi chủ bài hoàn thành
        if (Boolean.TRUE.equals(post.getIsAutoApprove()) && !isFull) {
            initialStatus = RoommateApplicationStatus.APPROVED;
            post.setCurrentRoommates(post.getCurrentRoommates() + 1);
            postRepository.save(post);
            log.info("Tự động duyệt ứng viên userId={} vào bài đăng postId={}", userId, post.getId());
        }

        var existingOpt = applicationRepository.findByPostIdAndApplicantId(post.getId(), userId);
        if (existingOpt.isPresent()) {
            RoommateApplication existing = existingOpt.get();
            if (existing.getStatus() == RoommateApplicationStatus.APPROVED) {
                throw new BaseException(ErrorCode.BAD_REQUEST, "Bạn đã là thành viên chính thức của nhóm ở ghép này");
            }
            if (existing.getStatus() == RoommateApplicationStatus.PENDING) {
                throw new BaseException(ErrorCode.CONFLICT,
                        "Bạn đã gửi đơn xin gia nhập trước đó, vui lòng chờ chủ phòng phản hồi");
            }
            existing.setIntroMessage(request.getIntroMessage());
            existing.setGender(appGender);
            existing.setIsSmoking(appSmokes);
            existing.setIsPet(appHasPet);
            existing.setStatus(initialStatus);
            existing.setRejectReason(null);
            RoommateApplication saved = applicationRepository.save(existing);
            if (initialStatus == RoommateApplicationStatus.APPROVED) {
                conversationService.syncGroupParticipant(post, applicant);
            }
            log.info("Nộp lại đơn xin vào nhóm thành công: appId={}, postId={}", saved.getId(), post.getId());
            return RoommateApplicationResponse.fromEntity(saved);
        }

        RoommateApplication app = RoommateApplication.builder()
                .post(post)
                .applicant(applicant)
                .introMessage(request.getIntroMessage())
                .gender(appGender)
                .isSmoking(appSmokes)
                .isPet(appHasPet)
                .status(initialStatus)
                .build();

        RoommateApplication saved = applicationRepository.save(app);
        if (initialStatus == RoommateApplicationStatus.APPROVED) {
            conversationService.syncGroupParticipant(post, applicant);
        }
        log.info("Nộp đơn xin vào nhóm thành công: appId={}, postId={}", saved.getId(), post.getId());
        return RoommateApplicationResponse.fromEntity(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RoommateApplicationResponse> getPostApplications(Long postId) {
        Long userId = SecurityUtils.getCurrentUserId();
        RoommatePost post = findPostOrThrow(postId);
        boolean isAuthor = post.getAuthor().getId().equals(userId);
        boolean isApprovedMember = applicationRepository.existsByPostIdAndApplicantIdAndStatus(
                postId, userId, RoommateApplicationStatus.APPROVED);

        if (!isAuthor && !isApprovedMember) {
            throw new BaseException(ErrorCode.FORBIDDEN,
                    "Bạn không có quyền xem danh sách thành viên của bài đăng này");
        }

        return applicationRepository.findByPostIdOrderByCreatedAtDesc(postId).stream()
                .map(RoommateApplicationResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void approveApplication(Long applicationId) {
        Long userId = SecurityUtils.getCurrentUserId();
        RoommateApplication app = findApplicationOrThrow(applicationId);
        RoommatePost post = app.getPost();
        verifyAuthor(post, userId, "Bạn không phải chủ bài đăng để duyệt đơn này");

        if (post.getStatus() != RoommatePostStatus.OPEN) {
            throw new BaseException(ErrorCode.BAD_REQUEST,
                    "Bài đăng đang đóng, vui lòng mở lại bài đăng trước khi duyệt đơn");
        }

        if (app.getStatus() == RoommateApplicationStatus.APPROVED) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Ứng viên này đã là thành viên chính thức của nhóm");
        }

        int maxCapacity = (post.getNeededRoommates() != null ? post.getNeededRoommates() : 1) + 1;
        if (post.getCurrentRoommates() >= maxCapacity) {
            throw new BaseException(ErrorCode.BAD_REQUEST,
                    "Nhóm ở ghép đã đủ số lượng thành viên (" + post.getCurrentRoommates() + "/" + maxCapacity
                            + " người)! Bạn phải kick (mời ra) 1 thành viên hiện tại trước khi có thể duyệt thành viên mới.");
        }

        app.setStatus(RoommateApplicationStatus.APPROVED);
        applicationRepository.save(app);

        post.setCurrentRoommates(post.getCurrentRoommates() + 1);
        postRepository.save(post);
        conversationService.syncGroupParticipant(post, app.getApplicant());
        log.info("Duyệt ứng viên {} vào nhóm bài đăng {}", app.getApplicant().getFullName(), post.getId());
    }

    @Override
    @Transactional
    public void rejectApplication(Long applicationId, TenantRejectApplicationRequest request) {
        Long userId = SecurityUtils.getCurrentUserId();
        RoommateApplication app = findApplicationOrThrow(applicationId);
        RoommatePost post = app.getPost();
        verifyAuthor(post, userId, "Bạn không phải chủ bài đăng để từ chối đơn này");

        if (post.getStatus() != RoommatePostStatus.OPEN) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Bài đăng đang đóng, không thể từ chối đơn nữa");
        }

        String reason = (request != null && request.getReason() != null && !request.getReason().trim().isBlank())
                ? request.getReason().trim()
                : "Tiêu chí sinh hoạt chưa phù hợp";

        app.setStatus(RoommateApplicationStatus.REJECTED);
        app.setRejectReason(reason);
        applicationRepository.save(app);
        log.info("Từ chối ứng viên {} của bài đăng {}: lý do={}", app.getApplicant().getFullName(), post.getId(), reason);
    }

    @Override
    @Transactional
    public void leavePost(Long postId) {
        Long userId = SecurityUtils.getCurrentUserId();
        RoommatePost post = findPostOrThrow(postId);

        if (post.getAuthor().getId().equals(userId)) {
            post.setStatus(RoommatePostStatus.CLOSED);
            postRepository.save(post);
            log.info("Chủ bài đăng userId={} đã đóng/rời khỏi bài đăng postId={}", userId, postId);
            return;
        }

        RoommateApplication app = applicationRepository.findByPostIdAndApplicantId(postId, userId)
                .orElseThrow(() -> new BaseException(ErrorCode.BAD_REQUEST,
                        "Bạn chưa từng gửi đơn hoặc tham gia bài đăng ở ghép này"));

        if (app.getStatus() == RoommateApplicationStatus.APPROVED) {
            post.setCurrentRoommates(Math.max(1, post.getCurrentRoommates() - 1));
            postRepository.save(post);
            conversationService.removeGroupParticipant(postId, userId);
        }

        applicationRepository.delete(app);
        log.info("Người dùng userId={} đã hủy đơn/rời khỏi nhóm ở ghép postId={}", userId, postId);
    }

    @Override
    @Transactional
    public void kickMember(Long postId, Long applicationId) {
        Long authorId = SecurityUtils.getCurrentUserId();
        RoommateApplication app = findApplicationOrThrow(applicationId);
        RoommatePost post = app.getPost();

        if (!post.getId().equals(postId)) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Đơn ứng tuyển không thuộc bài đăng này");
        }
        verifyAuthor(post, authorId, "Chỉ chủ bài đăng mới có quyền kick thành viên khỏi nhóm");

        if (app.getStatus() != RoommateApplicationStatus.APPROVED) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Ứng viên này chưa phải thành viên chính thức của nhóm");
        }
        if (app.getApplicant().getId().equals(authorId)) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Bạn là chủ bài đăng, không thể tự kick chính mình");
        }

        app.setStatus(RoommateApplicationStatus.REJECTED);
        app.setRejectReason("Chủ bài đăng đã mời bạn rời khỏi nhóm để nhường chỗ cho thành viên khác.");
        applicationRepository.save(app);

        post.setCurrentRoommates(Math.max(1, post.getCurrentRoommates() - 1));
        postRepository.save(post);
        conversationService.removeGroupParticipant(postId, app.getApplicant().getId());

        log.info("Chủ bài đăng authorId={} đã kick thành viên userId={} (appId={}) khỏi bài đăng postId={}",
                authorId, app.getApplicant().getId(), applicationId, postId);
    }

    @Override
    @Transactional
    public void renewPost(Long postId) {
        Long userId = SecurityUtils.getCurrentUserId();
        RoommatePost post = findPostOrThrow(postId);
        verifyAuthor(post, userId, "Chỉ chủ bài đăng mới có quyền gia hạn tin!");

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime maxExpiry = now.plusDays(30);
        LocalDateTime currentExpiry = post.getExpiresAt();
        LocalDateTime baseTime = (currentExpiry != null && currentExpiry.isAfter(now))
                ? currentExpiry
                : now;

        LocalDateTime candidateExpiry = baseTime.plusDays(30);
        post.setExpiresAt(candidateExpiry.isAfter(maxExpiry) ? maxExpiry : candidateExpiry);

        if (post.getStatus() == RoommatePostStatus.CLOSED) {
            validateCanReopenRoomPost(post, userId, contractRepository);
            post.setStatus(RoommatePostStatus.OPEN);
        }

        postRepository.save(post);
        log.info("Chủ bài đăng userId={} đã gia hạn bài đăng postId={} (hạn mới: {})",
                userId, postId, post.getExpiresAt());
    }

    private RoommatePost findPostOrThrow(Long postId) {
        return postRepository.findById(postId)
                .orElseThrow(() -> new BaseException(ErrorCode.NOT_FOUND, "Không tìm thấy bài đăng ở ghép"));
    }

    private RoommateApplication findApplicationOrThrow(Long applicationId) {
        return applicationRepository.findById(applicationId)
                .orElseThrow(() -> new BaseException(ErrorCode.NOT_FOUND, "Không tìm thấy đơn ứng tuyển"));
    }

    private void validateApplicationDealbreakers(
            RoommatePost post,
            Gender appGender,
            boolean appSmokes,
            boolean appHasPet) {
        if (post.getGenderPreference() == GenderPreference.MALE_ONLY && appGender != Gender.MALE) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Bài đăng này chỉ nhận thành viên Nam");
        }
        if (post.getGenderPreference() == GenderPreference.FEMALE_ONLY && appGender != Gender.FEMALE) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Bài đăng này chỉ nhận thành viên Nữ");
        }
        if (Boolean.TRUE.equals(post.getIsNoSmoking()) && appSmokes) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Bài đăng này yêu cầu không hút thuốc");
        }
        if (!Boolean.TRUE.equals(post.getIsPetFriendly()) && appHasPet) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Bài đăng này không cho phép nuôi thú cưng");
        }
    }

    private void verifyAuthor(RoommatePost post, Long userId, String message) {
        if (post.getAuthor() == null || !post.getAuthor().getId().equals(userId)) {
            throw new BaseException(ErrorCode.FORBIDDEN, message);
        }
    }

    private List<PostServiceDto> buildServiceSnapshots(Contract activeContract, Room room) {
        List<PostServiceDto> serviceDtos = new ArrayList<>();
        if (activeContract != null && activeContract.getContractServices() != null
                && !activeContract.getContractServices().isEmpty()) {
            for (ContractUtilityService cs : activeContract.getContractServices()) {
                serviceDtos.add(PostServiceDto.builder()
                        .name(cs.getServiceName())
                        .unitPrice(cs.getAppliedUnitPrice())
                        .unit(cs.getUnit())
                        .billingMethod(cs.getBillingMethod())
                        .build());
            }
        } else if (room.getServices() != null) {
            for (UtilityService us : room.getServices()) {
                serviceDtos.add(PostServiceDto.builder()
                        .name(us.getName())
                        .unitPrice(us.getUnitPrice())
                        .unit(us.getUnit())
                        .billingMethod(us.getBillingMethod())
                        .build());
            }
        }
        return serviceDtos;
    }

    private String serializeServices(Long roomId, List<PostServiceDto> serviceDtos) {
        if (serviceDtos.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(serviceDtos);
        } catch (Exception e) {
            log.error("Lỗi serialize serviceDetails cho bài đăng phòng {}: {}", roomId, e.getMessage());
            return null;
        }
    }

    private RoommatePostResponse enrichWithUserContext(RoommatePost post, Long userId) {
        RoommatePostResponse res = RoommatePostResponse.fromEntity(post);
        if (userId == null) {
            res.setIsMember(false);
            return res;
        }

        boolean isAuthor = post.getAuthor() != null && post.getAuthor().getId().equals(userId);
        if (isAuthor) {
            res.setIsMember(true);
        } else {
            var appOpt = applicationRepository.findByPostIdAndApplicantId(post.getId(), userId);
            if (appOpt.isPresent()) {
                RoommateApplication app = appOpt.get();
                res.setCurrentUserApplicationStatus(app.getStatus());
                res.setIsMember(app.getStatus() == RoommateApplicationStatus.APPROVED);
                res.setRejectReason(app.getRejectReason());
            } else {
                res.setIsMember(false);
            }
        }

        return res;
    }
}
