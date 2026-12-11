package com.doan.core.business.service.impl;

import com.doan.core.business.dto.user.UserSummary;
import com.doan.core.business.dto.roommate.*;
import com.doan.core.business.entity.*;
import com.doan.core.business.enums.*;
import com.doan.core.business.repository.*;
import com.doan.core.business.service.RoommateService;
import com.doan.core.common.constant.RoomAmenityConstants;
import com.doan.core.common.data.PageResponse;
import com.doan.core.common.exception.BaseException;
import com.doan.core.common.exception.ErrorCode;
import com.doan.core.common.security.SecurityUtils;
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
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

@Slf4j
@Service
@RequiredArgsConstructor
public class RoommateServiceImpl implements RoommateService {

    private final RoommatePostRepository postRepository;
    private final RoommateApplicationRepository applicationRepository;
    private final UserRepository userRepository;
    private final RoomRepository roomRepository;
    private final TenantRepository tenantRepository;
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
                (keyword != null && !keyword.isBlank()) ? keyword.trim() : null,
                (district != null && !district.isBlank()) ? district.trim() : null,
                hasRoom,
                minPrice,
                maxPrice,
                gender,
                noSmoking,
                pageable);

        Page<RoommatePostResponse> dtoPage = page.map(this::mapToPostResponse);
        return PageResponse.from(dtoPage);
    }

    @Override
    @Transactional(readOnly = true)
    public RoommatePostResponse getPostById(Long id) {
        Long currentUserId = SecurityUtils.getCurrentUserIdOptional().orElse(null);
        RoommatePost post = postRepository.findById(id)
                .orElseThrow(() -> new BaseException(ErrorCode.NOT_FOUND, "Không tìm thấy bài đăng ở ghép"));
        RoommatePostResponse res = mapToPostResponse(post);

        // Danh sách thành viên chính thức của nhóm (Chủ bài + các ứng viên APPROVED)
        List<RoommateMemberDto> memberList = new ArrayList<>();
        if (post.getAuthor() != null) {
            memberList.add(RoommateMemberDto.builder()
                    .userId(post.getAuthor().getId())
                    .username(post.getAuthor().getUsername())
                    .fullName(post.getAuthor().getFullName())
                    .avatarUrl(post.getAuthor().getAvatarUrl())
                    .isAuthor(true)
                    .hasBadWarning(post.getAuthor().getHasBadWarning())
                    .warningCount(post.getAuthor().getWarningCount())
                    .warningNote(post.getAuthor().getWarningNote())
                    .joinedAt(post.getCreatedAt())
                    .build());
        }

        List<RoommateApplication> approvedApps = applicationRepository.findByPostIdOrderByCreatedAtDesc(id).stream()
                .filter(a -> a.getStatus() == RoommateApplicationStatus.APPROVED)
                .toList();

        for (RoommateApplication a : approvedApps) {
            if (a.getApplicant() != null && (post.getAuthor() == null || !a.getApplicant().getId().equals(post.getAuthor().getId()))) {
                memberList.add(RoommateMemberDto.builder()
                        .userId(a.getApplicant().getId())
                        .username(a.getApplicant().getUsername())
                        .fullName(a.getApplicant().getFullName())
                        .avatarUrl(a.getApplicant().getAvatarUrl())
                        .isAuthor(false)
                        .hasBadWarning(a.getApplicant().getHasBadWarning())
                        .warningCount(a.getApplicant().getWarningCount())
                        .warningNote(a.getApplicant().getWarningNote())
                        .joinedAt(a.getCreatedAt())
                        .build());
            }
        }
        res.setMembers(memberList);

        // Xác định trạng thái của người dùng hiện tại
        if (currentUserId != null) {
            boolean isAuthor = post.getAuthor() != null && post.getAuthor().getId().equals(currentUserId);
            var appOpt = applicationRepository.findByPostIdAndApplicantId(id, currentUserId);
            if (appOpt.isPresent()) {
                RoommateApplicationStatus appStatus = appOpt.get().getStatus();
                res.setCurrentUserApplicationStatus(appStatus);
                res.setIsMember(isAuthor || appStatus == RoommateApplicationStatus.APPROVED);
                res.setRejectReason(appOpt.get().getRejectReason());
            } else {
                res.setCurrentUserApplicationStatus(null);
                res.setIsMember(isAuthor);
            }
        } else {
            res.setIsMember(false);
            res.setCurrentUserApplicationStatus(null);
        }

        return res;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<RoommatePostResponse> getMyPosts(TenantMyRoommatePostFilterRequest filter) {
        Long userId = SecurityUtils.getCurrentUserId();
        if (filter == null) {
            filter = new TenantMyRoommatePostFilterRequest();
        }
        String kw = filter.getResolvedKeyword();
        Pageable pageable = filter.toPageable();

        log.info(
                "Lấy danh sách bài đăng của người thuê userId: {}, status: {}, hasRoom: {}, keyword: {}, pageable: {}",
                userId, filter.getStatus(), filter.getHasRoom(), kw, pageable);
        Page<RoommatePost> postsPage = postRepository.filterUserPosts(userId, filter.getStatus(), filter.getHasRoom(), kw, pageable);
        Page<RoommatePostResponse> dtoPage = postsPage.map(p -> mapToPostResponseWithUser(p, userId));
        return PageResponse.from(dtoPage);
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

            // 1. Kiểm tra xem người đăng có đang thuê phòng này với hợp đồng ACTIVE không
            List<Tenant> activeTenants = tenantRepository.findActiveLinkedTenants(userId, TenantLinkStatus.LINKED);
            Tenant tenant = activeTenants.isEmpty() ? null : activeTenants.get(0);
            final Long targetRoomId = room.getId();
            ContractTenant activeCt = (tenant != null && tenant.getContractTenants() != null)
                    ? tenant.getContractTenants().stream()
                            .filter(ct -> ct.getContract() != null
                                    && ct.getContract().getStatus() == ContractStatus.ACTIVE
                                    && ct.getContract().getRoom() != null
                                    && ct.getContract().getRoom().getId().equals(targetRoomId))
                            .findFirst()
                            .orElse(null)
                    : null;

            List<PostServiceDto> serviceDtos = new ArrayList<>();
            if (activeCt != null && activeCt.getContract().getContractServices() != null && !activeCt.getContract().getContractServices().isEmpty()) {
                // Nguồn 1: Lấy 100% nguyên bản từ dịch vụ và giá trong Hợp đồng
                for (ContractService cs : activeCt.getContract().getContractServices()) {
                    serviceDtos.add(PostServiceDto.builder()
                            .name(cs.getServiceName())
                            .unitPrice(cs.getAppliedUnitPrice())
                            .unit(cs.getUnit())
                            .billingMethod(cs.getBillingMethod())
                            .build());
                }
                // Giá phòng bắt buộc lấy theo hợp đồng, không nhận giá từ client
                totalRoomPrice = BigDecimal.valueOf(activeCt.getContract().getRentPrice());
            } else {
                // Nguồn 2: Lấy 100% nguyên bản từ danh sách dịch vụ của phòng trọ trên sàn
                if (room.getServices() != null) {
                    for (UtilityService us : room.getServices()) {
                        serviceDtos.add(PostServiceDto.builder()
                                .name(us.getName())
                                .unitPrice(us.getUnitPrice())
                                .unit(us.getUnit())
                                .billingMethod(us.getBillingMethod())
                                .build());
                    }
                }
                // Giá phòng bắt buộc lấy theo giá niêm yết, không nhận giá từ client
                totalRoomPrice = room.getListedPrice() != null ? BigDecimal.valueOf(room.getListedPrice()) : null;
            }

            // Serialize dịch vụ sang JSON string
            if (!serviceDtos.isEmpty()) {
                try {
                    serviceDetailsJson = objectMapper.writeValueAsString(serviceDtos);
                } catch (Exception e) {
                    log.error("Lỗi serialize serviceDetails cho bài đăng phòng {}: {}", room.getId(), e.getMessage());
                }
            }

            // Tự động điền địa chỉ & toạ độ từ phòng nếu request chưa có
            if (areaName == null || areaName.isBlank()) {
                if (room.getAddressDetail() != null && !room.getAddressDetail().isBlank()) {
                    areaName = room.getAddressDetail();
                } else if (room.getBuilding() != null) {
                    areaName = room.getBuilding().getAddressDetail();
                }
            }
            if (lat == null && room.getLatitude() != null) {
                lat = room.getLatitude().doubleValue();
            }
            if (lng == null && room.getLongitude() != null) {
                lng = room.getLongitude().doubleValue();
            }
        } else {
            // Nguồn 3: Không chọn phòng trọ -> Tìm bạn cùng thuê quanh khu vực
            if (lat == null) lat = 21.0056;
            if (lng == null) lng = 105.8433;
            if (radius == null) radius = 3.0;
        }

        if (totalRoomPrice != null && request.getSharePrice().compareTo(totalRoomPrice) > 0) {
            throw new BaseException(ErrorCode.BAD_REQUEST,
                    "Giá đóng góp mỗi người không được vượt quá tổng tiền thuê phòng gốc!");
        }

        GenderPreference genderPref = request.getGenderPreference() != null
                ? request.getGenderPreference()
                : GenderPreference.ANY;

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
                .totalRoomPrice(totalRoomPrice != null ? totalRoomPrice : request.getSharePrice().multiply(BigDecimal.valueOf(2)))
                .neededRoommates(request.getNeededRoommates() != null ? request.getNeededRoommates() : 1)
                .currentRoommates(1)
                .latitude(lat)
                .longitude(lng)
                .radiusKm(radius)
                .genderPreference(genderPref)
                .isNoSmoking(request.getIsNoSmoking() != null ? request.getIsNoSmoking() : true)
                .isPetFriendly(request.getIsPetFriendly() != null ? request.getIsPetFriendly() : false)
                .isAutoApprove(Boolean.TRUE.equals(request.getIsAutoApprove()))
                .serviceDetails(serviceDetailsJson)
                .expiresAt(LocalDateTime.now().plusDays(30))
                .status(RoommatePostStatus.OPEN)
                .build();

        RoommatePost saved = postRepository.save(post);
        if (request.getImageUrls() != null && !request.getImageUrls().isEmpty()) {
            int order = 0;
            for (String url : request.getImageUrls()) {
                if (url != null && !url.isBlank()) {
                    saved.addImage(url.trim(), order++);
                }
            }
            saved = postRepository.save(saved);
        }

        log.info("Tạo bài đăng ở ghép thành công: id={}, postType={}, hasRoom={}",
                saved.getId(), saved.getPostType(), saved.getRoom() != null);
        return mapToPostResponse(saved);
    }

    @Override
    @Transactional
    public void closePost(Long postId) {
        Long userId = SecurityUtils.getCurrentUserId();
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
    public void reopenPost(Long postId) {
        Long userId = SecurityUtils.getCurrentUserId();
        RoommatePost post = postRepository.findById(postId)
                .orElseThrow(() -> new BaseException(ErrorCode.NOT_FOUND, "Không tìm thấy bài đăng"));
        if (!post.getAuthor().getId().equals(userId)) {
            throw new BaseException(ErrorCode.FORBIDDEN, "Bạn không có quyền mở lại bài đăng này");
        }
        if (post.getStatus() != RoommatePostStatus.CLOSED && post.getStatus() != RoommatePostStatus.COMPLETED) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Chỉ bài đăng đang đóng mới có thể mở lại");
        }
        post.setStatus(RoommatePostStatus.OPEN);
        if (post.getExpiresAt() == null || post.getExpiresAt().isBefore(LocalDateTime.now())) {
            post.setExpiresAt(LocalDateTime.now().plusDays(30));
        }
        postRepository.save(post);
        log.info("Chủ bài đăng userId={} đã mở lại bài đăng postId={}", userId, postId);
    }

    @Override
    @Transactional
    public void lockGroup(Long postId) {
        closePost(postId);
    }

    @Override
    @Transactional
    public RoommateApplicationResponse applyToGroup(RoommateApplicationRequest request) {
        Long userId = SecurityUtils.getCurrentUserId();
        User applicant = userRepository.findById(userId)
                .orElseThrow(() -> new BaseException(ErrorCode.USER_NOT_FOUND));

        RoommatePost post = postRepository.findById(request.getPostId())
                .orElseThrow(() -> new BaseException(ErrorCode.NOT_FOUND, "Không tìm thấy bài đăng"));

        if (post.getStatus() != RoommatePostStatus.OPEN) {
            throw new BaseException(ErrorCode.BAD_REQUEST,
                    post.getStatus() == RoommatePostStatus.COMPLETED
                            ? "Nhóm ở ghép đã chốt danh sách, không nhận thêm đơn ứng tuyển!"
                            : "Bài đăng này đã đóng, không nhận thêm đơn ứng tuyển!");
        }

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
        int maxCapacity = (post.getNeededRoommates() != null ? post.getNeededRoommates() : 1) + 1;
        boolean isFull = post.getCurrentRoommates() >= maxCapacity;

        // Nếu nhóm chưa đủ người và bật tự động duyệt -> APPROVED ngay; Nếu nhóm đã đủ người -> Luôn giữ PENDING (đang chờ duyệt)
        if (Boolean.TRUE.equals(post.getIsAutoApprove()) && !isFull) {
            initialStatus = RoommateApplicationStatus.APPROVED;
            post.setCurrentRoommates(post.getCurrentRoommates() + 1);
            if (post.getCurrentRoommates() >= maxCapacity) {
                post.setStatus(RoommatePostStatus.COMPLETED);
            }
            postRepository.save(post);
            log.info("Tự động duyệt ứng viên userId={} vào bài đăng postId={}", userId, post.getId());
        }

        // Kiểm tra xem ứng viên đã từng nộp đơn trước đó chưa
        var existingOpt = applicationRepository.findByPostIdAndApplicantId(post.getId(), userId);
        if (existingOpt.isPresent()) {
            RoommateApplication existing = existingOpt.get();
            if (existing.getStatus() == RoommateApplicationStatus.APPROVED) {
                throw new BaseException(ErrorCode.BAD_REQUEST, "Bạn đã là thành viên chính thức của nhóm ở ghép này");
            }
            if (existing.getStatus() == RoommateApplicationStatus.PENDING) {
                throw new BaseException(ErrorCode.CONFLICT, "Bạn đã gửi đơn xin gia nhập trước đó, vui lòng chờ chủ phòng phản hồi");
            }
            // Nếu đã từng bị từ chối / kick trước đó, cập nhật lại đơn cũ để nộp lại
            existing.setIntroMessage(request.getIntroMessage());
            existing.setGender(appGender);
            existing.setIsSmoking(appSmokes);
            existing.setIsPet(appHasPet);
            existing.setStatus(initialStatus);
            existing.setRejectReason(null);
            RoommateApplication saved = applicationRepository.save(existing);
            log.info("Nộp lại đơn xin vào nhóm thành công: appId={}, postId={}", saved.getId(), post.getId());
            return mapToApplicationResponse(saved);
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

        log.info("Nộp đơn xin vào nhóm thành công: appId={}, postId={}", saved.getId(), post.getId());

        return mapToApplicationResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RoommateApplicationResponse> getPostApplications(Long postId) {
        Long userId = SecurityUtils.getCurrentUserId();
        RoommatePost post = postRepository.findById(postId)
                .orElseThrow(() -> new BaseException(ErrorCode.NOT_FOUND, "Không tìm thấy bài đăng"));
        boolean isAuthor = post.getAuthor().getId().equals(userId);
        boolean isApprovedMember = applicationRepository.existsByPostIdAndApplicantIdAndStatus(
                postId, userId, RoommateApplicationStatus.APPROVED);

        if (!isAuthor && !isApprovedMember) {
            throw new BaseException(ErrorCode.FORBIDDEN, "Bạn không có quyền xem danh sách thành viên của bài đăng này");
        }

        return applicationRepository.findByPostIdOrderByCreatedAtDesc(postId).stream()
                .map(this::mapToApplicationResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void approveApplication(Long applicationId) {
        Long userId = SecurityUtils.getCurrentUserId();
        RoommateApplication app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new BaseException(ErrorCode.NOT_FOUND, "Không tìm thấy đơn ứng tuyển"));

        RoommatePost post = app.getPost();
        if (!post.getAuthor().getId().equals(userId)) {
            throw new BaseException(ErrorCode.FORBIDDEN, "Bạn không phải chủ bài đăng để duyệt đơn này");
        }

        if (post.getStatus() != RoommatePostStatus.OPEN) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Bài đăng đang đóng, vui lòng mở lại bài đăng trước khi duyệt đơn");
        }

        if (app.getStatus() == RoommateApplicationStatus.APPROVED) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Ứng viên này đã là thành viên chính thức của nhóm");
        }

        int maxCapacity = (post.getNeededRoommates() != null ? post.getNeededRoommates() : 1) + 1;
        if (post.getCurrentRoommates() >= maxCapacity) {
            throw new BaseException(ErrorCode.BAD_REQUEST,
                    "Nhóm ở ghép đã đủ số lượng thành viên (" + post.getCurrentRoommates() + "/" + maxCapacity + " người)! Bạn phải kick (mời ra) 1 thành viên hiện tại trước khi có thể duyệt thành viên mới.");
        }

        app.setStatus(RoommateApplicationStatus.APPROVED);
        applicationRepository.save(app);

        // Tăng số người hiện tại trong nhóm
        post.setCurrentRoommates(post.getCurrentRoommates() + 1);
        if (post.getCurrentRoommates() >= maxCapacity) {
            post.setStatus(RoommatePostStatus.CLOSED);
        }
        postRepository.save(post);
        log.info("Duyệt ứng viên {} vào nhóm bài đăng {}", app.getApplicant().getFullName(), post.getId());
    }

    @Override
    @Transactional
    public void rejectApplication(Long applicationId, TenantRejectApplicationRequest request) {
        Long userId = SecurityUtils.getCurrentUserId();
        RoommateApplication app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new BaseException(ErrorCode.NOT_FOUND, "Không tìm thấy đơn ứng tuyển"));

        RoommatePost post = app.getPost();
        if (!post.getAuthor().getId().equals(userId)) {
            throw new BaseException(ErrorCode.FORBIDDEN, "Bạn không phải chủ bài đăng để từ chối đơn này");
        }

        if (post.getStatus() != RoommatePostStatus.OPEN) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Bài đăng đang đóng, không thể từ chối đơn nữa");
        }

        String reason = (request != null && request.getReason() != null && !request.getReason().trim().isBlank())
                ? request.getReason().trim()
                : "Tiêu chí sinh hoạt chưa phù hợp";

        app.setStatus(RoommateApplicationStatus.REJECTED);
        app.setRejectReason(reason);
        applicationRepository.save(app);
        log.info("Từ chối ứng viên {} của bài đăng {}: lý do={}", app.getApplicant().getFullName(), post.getId(),
                reason);
    }

    @Override
    @Transactional
    public void leavePost(Long postId) {
        Long userId = SecurityUtils.getCurrentUserId();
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
            postRepository.save(post);
        }

        applicationRepository.delete(app);
        log.info("Người dùng userId={} đã hủy đơn/rời khỏi nhóm ở ghép postId={}", userId, postId);
    }

    @Override
    @Transactional
    public void kickMember(Long postId, Long applicationId) {
        Long authorId = SecurityUtils.getCurrentUserId();
        RoommateApplication app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new BaseException(ErrorCode.NOT_FOUND, "Không tìm thấy đơn ứng tuyển của thành viên"));

        RoommatePost post = app.getPost();
        if (!post.getId().equals(postId)) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Đơn ứng tuyển không thuộc bài đăng này");
        }

        if (!post.getAuthor().getId().equals(authorId)) {
            throw new BaseException(ErrorCode.FORBIDDEN, "Chỉ chủ bài đăng mới có quyền kick thành viên khỏi nhóm");
        }

        if (post.getStatus() != RoommatePostStatus.OPEN) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Bài đăng đang đóng, không thể kick thành viên!");
        }

        if (app.getStatus() != RoommateApplicationStatus.APPROVED) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Ứng viên này chưa phải thành viên chính thức của nhóm");
        }

        if (app.getApplicant().getId().equals(authorId)) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Bạn là chủ bài đăng, không thể tự kick chính mình");
        }

        // Đổi trạng thái đơn thành REJECTED kèm lý do rõ ràng
        app.setStatus(RoommateApplicationStatus.REJECTED);
        app.setRejectReason("Chủ bài đăng đã mời bạn rời khỏi nhóm để nhường chỗ cho thành viên khác.");
        applicationRepository.save(app);

        // Giảm số người hiện tại trong nhóm (tối thiểu 1 người là chủ bài)
        int updatedCount = Math.max(1, post.getCurrentRoommates() - 1);
        post.setCurrentRoommates(updatedCount);
        postRepository.save(post);

        log.info("Chủ bài đăng authorId={} đã kick thành viên userId={} (appId={}) khỏi bài đăng postId={}",
                authorId, app.getApplicant().getId(), applicationId, postId);
    }

    private RoommatePostResponse mapToPostResponse(RoommatePost p) {
        List<PostServiceDto> services = new ArrayList<>();
        if (p.getServiceDetails() != null && !p.getServiceDetails().isBlank()) {
            try {
                services = objectMapper.readValue(p.getServiceDetails(), new TypeReference<List<PostServiceDto>>() {});
            } catch (Exception e) {
                log.warn("Lỗi parse service_details của bài đăng {}: {}", p.getId(), e.getMessage());
            }
        }

        List<String> imageUrls = new ArrayList<>();
        if (p.getImages() != null && !p.getImages().isEmpty()) {
            imageUrls = p.getImages().stream().map(RoommatePostImage::getImageUrl).collect(Collectors.toList());
        } else if (p.getRoom() != null && p.getRoom().getImages() != null) {
            imageUrls = p.getRoom().getImages().stream().map(RoomImage::getImageUrl).collect(Collectors.toList());
        }

        List<String> amenities = List.of();
        Double lat = p.getLatitude();
        Double lng = p.getLongitude();
        if (p.getRoom() != null) {
            int mask = p.getRoom().getAmenitiesMask() != null ? p.getRoom().getAmenitiesMask() : 0;
            amenities = RoomAmenityConstants.decode(mask);
            Building roomBuilding = p.getRoom().getBuilding();
            if (lat == null) {
                BigDecimal roomLat = p.getRoom().getLatitude() != null
                        ? p.getRoom().getLatitude()
                        : (roomBuilding != null ? roomBuilding.getLatitude() : null);
                lat = roomLat != null ? roomLat.doubleValue() : null;
            }
            if (lng == null) {
                BigDecimal roomLng = p.getRoom().getLongitude() != null
                        ? p.getRoom().getLongitude()
                        : (roomBuilding != null ? roomBuilding.getLongitude() : null);
                lng = roomLng != null ? roomLng.doubleValue() : null;
            }
        }

        return RoommatePostResponse.builder()
                .id(p.getId())
                .title(p.getTitle())
                .description(p.getDescription())
                .postType(p.getPostType() != null ? p.getPostType() : (p.getRoom() != null ? RoommatePostType.HAS_ROOM : RoommatePostType.SEARCHING_ROOM))
                .author(UserSummary.publicProfile(p.getAuthor()))
                .room(RoommatePostResponse.PostRoomInfo.fromEntity(p.getRoom()))
                .areaName(p.getAreaName())
                .district(p.getDistrict())
                .city(p.getCity())
                .sharePrice(p.getSharePrice())
                .totalRoomPrice(p.getTotalRoomPrice())
                .neededRoommates(p.getNeededRoommates())
                .currentRoommates(p.getCurrentRoommates())
                .latitude(lat)
                .longitude(lng)
                .radiusKm(p.getRadiusKm())
                .genderPreference(p.getGenderPreference())
                .isNoSmoking(p.getIsNoSmoking())
                .isPetFriendly(p.getIsPetFriendly())
                .status(p.getStatus())
                .isAutoApprove(p.getIsAutoApprove())
                .amenities(amenities)
                .services(services)
                .imageUrls(imageUrls)
                .expiresAt(p.getExpiresAt())
                .createdAt(p.getCreatedAt())
                .build();
    }

    private RoommatePostResponse mapToPostResponseWithUser(RoommatePost p, Long userId) {
        RoommatePostResponse res = mapToPostResponse(p);
        if (userId != null) {
            boolean isAuthor = p.getAuthor() != null && p.getAuthor().getId().equals(userId);
            if (isAuthor) {
                res.setIsMember(true);
            } else {
                var appOpt = applicationRepository.findByPostIdAndApplicantId(p.getId(), userId);
                if (appOpt.isPresent()) {
                    res.setCurrentUserApplicationStatus(appOpt.get().getStatus());
                    res.setIsMember(appOpt.get().getStatus() == RoommateApplicationStatus.APPROVED);
                } else {
                    res.setIsMember(false);
                }
            }
            if (Boolean.TRUE.equals(res.getIsMember()) && p.getAuthor() != null) {
                res.setAuthor(UserSummary.withContact(p.getAuthor()));
            }
        }
        return res;
    }

    private RoommateApplicationResponse mapToApplicationResponse(RoommateApplication a) {
        return RoommateApplicationResponse.builder()
                .id(a.getId())
                .postId(a.getPost().getId())
                .postTitle(a.getPost().getTitle())
                .applicant(UserSummary.withContact(a.getApplicant()))
                .introMessage(a.getIntroMessage())
                .gender(a.getGender())
                .isSmoking(a.getIsSmoking())
                .isPet(a.getIsPet())
                .status(a.getStatus())
                .rejectReason(a.getRejectReason())
                .createdAt(a.getCreatedAt())
                .build();
    }
}

