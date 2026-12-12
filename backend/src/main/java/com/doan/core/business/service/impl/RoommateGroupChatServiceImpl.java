package com.doan.core.business.service.impl;

import com.doan.core.business.dto.roommate.ChatMessageResponse;
import com.doan.core.business.entity.RoommateChatMessage;
import com.doan.core.business.entity.RoommatePost;
import com.doan.core.business.entity.User;
import com.doan.core.business.enums.RoommateApplicationStatus;
import com.doan.core.business.enums.RoommatePostStatus;
import com.doan.core.business.repository.ContractRepository;
import com.doan.core.business.repository.RoommateApplicationRepository;
import com.doan.core.business.repository.RoommateChatMessageRepository;
import com.doan.core.business.repository.RoommatePostRepository;
import com.doan.core.business.repository.UserRepository;
import com.doan.core.business.service.RoommateGroupChatService;
import com.doan.core.common.exception.BaseException;
import com.doan.core.common.exception.ErrorCode;
import com.doan.core.common.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class RoommateGroupChatServiceImpl implements RoommateGroupChatService {

    private final RoommateChatMessageRepository chatMessageRepository;
    private final RoommatePostRepository postRepository;
    private final RoommateApplicationRepository applicationRepository;
    private final UserRepository userRepository;
    private final ContractRepository contractRepository;
    private final SimpMessagingTemplate messagingTemplate;

    @Override
    @Transactional(readOnly = true)
    public boolean isMemberOfGroup(Long userId, Long postId) {
        if (userId == null || postId == null) {
            return false;
        }

        RoommatePost post = postRepository.findById(postId).orElse(null);
        if (post == null) {
            return false;
        }

        // 1. Tác giả bài đăng
        if (post.getAuthor() != null && post.getAuthor().getId().equals(userId)) {
            return true;
        }

        // 2. Ứng viên đã được duyệt (APPROVED)
        return applicationRepository.existsByPostIdAndApplicantIdAndStatus(
                postId, userId, RoommateApplicationStatus.APPROVED);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChatMessageResponse> getGroupMessages(Long postId) {
        Long userId = SecurityUtils.getCurrentUserId();
        RoommatePost post = postRepository.findById(postId)
                .orElseThrow(() -> new BaseException(ErrorCode.NOT_FOUND, "Không tìm thấy bài đăng ở ghép"));

        if (!isMemberOfGroup(userId, postId)) {
            throw new BaseException(ErrorCode.FORBIDDEN, "Bạn không phải thành viên được duyệt của nhóm ở ghép này");
        }

        List<RoommateChatMessage> messages = chatMessageRepository.findByPostIdOrderByCreatedAtAsc(postId);
        return messages.stream()
                .map(m -> ChatMessageResponse.builder()
                        .id(m.getId())
                        .postId(postId)
                        .senderId(m.getSender().getId())
                        .senderName(m.getSender().getFullName())
                        .senderAvatar(m.getSender().getAvatarUrl())
                        .content(m.getContent())
                        .createdAt(m.getCreatedAt())
                        .build())
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public ChatMessageResponse saveAndBroadcastMessage(Long postId, String content) {
        Long userId = SecurityUtils.getCurrentUserId();
        return saveAndBroadcastMessage(userId, postId, content);
    }

    @Override
    @Transactional
    public ChatMessageResponse saveAndBroadcastMessage(Long senderId, Long postId, String content) {
        if (content == null || content.trim().isEmpty()) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Nội dung tin nhắn không được để trống");
        }

        RoommatePost post = postRepository.findById(postId)
                .orElseThrow(() -> new BaseException(ErrorCode.NOT_FOUND, "Không tìm thấy bài đăng ở ghép"));

        if (!isMemberOfGroup(senderId, postId)) {
            throw new BaseException(ErrorCode.FORBIDDEN, "Bạn không có quyền gửi tin nhắn trong nhóm này");
        }

        User sender = userRepository.findById(senderId)
                .orElseThrow(() -> new BaseException(ErrorCode.USER_NOT_FOUND));

        RoommateChatMessage message = RoommateChatMessage.builder()
                .post(post)
                .sender(sender)
                .content(content.trim())
                .build();

        RoommateChatMessage saved = chatMessageRepository.save(message);

        ChatMessageResponse response = ChatMessageResponse.builder()
                .id(saved.getId())
                .postId(postId)
                .senderId(sender.getId())
                .senderName(sender.getFullName())
                .senderAvatar(sender.getAvatarUrl())
                .content(saved.getContent())
                .createdAt(saved.getCreatedAt())
                .build();

        // Broadcast realtime tới kênh WebSocket của nhóm
        String destination = "/topic/roommate-group." + postId;
        try {
            messagingTemplate.convertAndSend(destination, response);
            log.info("Đã phát tin nhắn nhóm {} tới destination {}: senderId={}", postId, destination, senderId);
        } catch (Exception e) {
            log.error("Lỗi khi phát broadcast tin nhắn WebSocket: {}", e.getMessage(), e);
        }

        return response;
    }

    @Override
    @Transactional
    public void renewPost(Long postId) {
        Long userId = SecurityUtils.getCurrentUserId();
        RoommatePost post = postRepository.findById(postId)
                .orElseThrow(() -> new BaseException(ErrorCode.NOT_FOUND, "Không tìm thấy bài đăng ở ghép"));

        if (!post.getAuthor().getId().equals(userId)) {
            throw new BaseException(ErrorCode.FORBIDDEN, "Chỉ chủ bài đăng mới có quyền gia hạn tin!");
        }

        LocalDateTime currentExpiry = post.getExpiresAt();
        LocalDateTime baseTime = (currentExpiry != null && currentExpiry.isAfter(LocalDateTime.now()))
                ? currentExpiry
                : LocalDateTime.now();

        post.setExpiresAt(baseTime.plusDays(30));

        // Nếu bài đăng đang bị đóng (do hết hạn), kiểm tra điều kiện phòng/hợp đồng trước khi mở lại OPEN
        if (post.getStatus() == RoommatePostStatus.CLOSED) {
            RoommateServiceImpl.validateCanReopenRoomPost(post, userId, contractRepository);
            post.setStatus(RoommatePostStatus.OPEN);
        }

        postRepository.save(post);
        log.info("Chủ bài đăng userId={} đã gia hạn bài đăng postId={} thêm 30 ngày (hạn mới: {})",
                userId, postId, post.getExpiresAt());
    }
}
