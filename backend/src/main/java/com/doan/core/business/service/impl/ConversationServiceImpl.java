package com.doan.core.business.service.impl;

import com.doan.core.business.dto.chat.ConversationResponse;
import com.doan.core.business.dto.chat.MessageResponse;
import com.doan.core.business.dto.user.UserSummary;
import com.doan.core.business.entity.ChatMessage;
import com.doan.core.business.entity.Conversation;
import com.doan.core.business.entity.ConversationParticipant;
import com.doan.core.business.entity.RoommatePost;
import com.doan.core.business.entity.User;
import com.doan.core.business.enums.ConversationType;
import com.doan.core.business.enums.MessageType;
import com.doan.core.business.enums.RoommateApplicationStatus;
import com.doan.core.business.repository.ChatMessageRepository;
import com.doan.core.business.repository.ConversationParticipantRepository;
import com.doan.core.business.repository.ConversationRepository;
import com.doan.core.business.repository.RoommateApplicationRepository;
import com.doan.core.business.repository.RoommatePostRepository;
import com.doan.core.business.repository.UserRepository;
import com.doan.core.business.service.ConversationService;
import com.doan.core.common.exception.BaseException;
import com.doan.core.common.exception.ErrorCode;
import com.doan.core.common.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ConversationServiceImpl implements ConversationService {

    private final ConversationRepository conversationRepository;
    private final ConversationParticipantRepository participantRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final UserRepository userRepository;
    private final RoommatePostRepository roommatePostRepository;
    private final RoommateApplicationRepository roommateApplicationRepository;
    private final SimpMessagingTemplate messagingTemplate;

    @Override
    @Transactional(readOnly = true)
    public List<ConversationResponse> getMyConversations() {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        List<Conversation> conversations = conversationRepository.findUserConversations(currentUserId);

        if (conversations.isEmpty()) {
            return Collections.emptyList();
        }

        List<Long> convIds = conversations.stream()
                .map(Conversation::getId)
                .collect(Collectors.toList());

        Map<Long, List<ConversationParticipant>> participantsByConv = participantRepository
                .findByConversationIdInWithUser(convIds)
                .stream()
                .collect(Collectors.groupingBy(cp -> cp.getConversation().getId()));

        Map<Long, Long> unreadByConv = new HashMap<>();
        for (Object[] row : chatMessageRepository.countUnreadMessagesByConversation(currentUserId)) {
            if (row != null && row.length >= 2 && row[0] instanceof Long convId && row[1] instanceof Number count) {
                unreadByConv.put(convId, count.longValue());
            }
        }

        Map<Long, ChatMessage> latestMessageByConv = chatMessageRepository
                .findLatestMessagesByConversationIds(convIds)
                .stream()
                .collect(Collectors.toMap(
                        m -> m.getConversation().getId(),
                        m -> m,
                        (a, b) -> a.getId() >= b.getId() ? a : b
                ));

        List<ConversationResponse> results = new ArrayList<>(conversations.size());
        for (Conversation conv : conversations) {
            User partner = null;
            if (conv.getType() == ConversationType.DIRECT) {
                List<ConversationParticipant> members = participantsByConv.getOrDefault(conv.getId(), Collections.emptyList());
                partner = members.stream()
                        .map(ConversationParticipant::getUser)
                        .filter(u -> u != null && !u.getId().equals(currentUserId))
                        .findFirst()
                        .orElse(null);
                if (partner == null) {
                    continue;
                }
            }

            ChatMessage latestMsg = latestMessageByConv.get(conv.getId());
            results.add(buildConversationResponse(
                    conv,
                    partner,
                    latestMsg != null ? toMessageResponse(latestMsg) : null,
                    unreadByConv.getOrDefault(conv.getId(), 0L)
            ));
        }

        return results;
    }

    @Override
    @Transactional
    public ConversationResponse openOrCreateDirect(Long targetUserId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        if (targetUserId == null) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Thiếu thông tin người nhận");
        }
        if (currentUserId.equals(targetUserId)) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Không thể tự nhắn tin với chính mình");
        }

        User currentUser = userRepository.findById(currentUserId)
                .orElseThrow(() -> new BaseException(ErrorCode.USER_NOT_FOUND));
        User targetUser = userRepository.findById(targetUserId)
                .orElseThrow(() -> new BaseException(ErrorCode.USER_NOT_FOUND, "Không tìm thấy người dùng muốn nhắn tin"));

        String directKey = buildDirectKey(currentUserId, targetUserId);
        Conversation conversation = conversationRepository.findByDirectKey(directKey)
                .orElseGet(() -> conversationRepository.save(
                        Conversation.builder()
                                .type(ConversationType.DIRECT)
                                .directKey(directKey)
                                .build()
                ));

        ensureParticipant(conversation, currentUser, LocalDateTime.now());
        ensureParticipant(conversation, targetUser, null);

        List<ChatMessage> latestList = chatMessageRepository.findLatestMessagesByConversationIds(List.of(conversation.getId()));
        MessageResponse latestMsg = latestList.isEmpty() ? null : toMessageResponse(latestList.get(0));

        return buildConversationResponse(conversation, targetUser, latestMsg, 0L);
    }

    @Override
    @Transactional
    public ConversationResponse openOrCreateRoommateGroup(Long postId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        RoommatePost post = roommatePostRepository.findById(postId)
                .orElseThrow(() -> new BaseException(ErrorCode.NOT_FOUND, "Không tìm thấy bài đăng ở ghép"));

        if (!isRoommateGroupMember(currentUserId, post)) {
            throw new BaseException(ErrorCode.FORBIDDEN, "Bạn không phải thành viên được duyệt của nhóm ở ghép này");
        }

        User currentUser = userRepository.findById(currentUserId)
                .orElseThrow(() -> new BaseException(ErrorCode.USER_NOT_FOUND));

        Conversation conversation = getOrCreateGroupConversation(post);
        if (post.getAuthor() != null) {
            ensureParticipant(conversation, post.getAuthor(), post.getAuthor().getId().equals(currentUserId) ? LocalDateTime.now() : null);
        }
        roommateApplicationRepository.findByPostIdOrderByCreatedAtDesc(postId).stream()
                .filter(app -> app.getStatus() == RoommateApplicationStatus.APPROVED && app.getApplicant() != null)
                .forEach(app -> ensureParticipant(
                        conversation,
                        app.getApplicant(),
                        app.getApplicant().getId().equals(currentUserId) ? LocalDateTime.now() : null
                ));
        ensureParticipant(conversation, currentUser, LocalDateTime.now());

        List<ChatMessage> latestList = chatMessageRepository.findLatestMessagesByConversationIds(List.of(conversation.getId()));
        MessageResponse latestMsg = latestList.isEmpty() ? null : toMessageResponse(latestList.get(0));

        return buildConversationResponse(conversation, null, latestMsg, 0L);
    }

    @Override
    @Transactional
    public List<MessageResponse> getMessages(Long conversationId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        Conversation conversation = validateMemberAndGet(conversationId, currentUserId);
        touchReadAt(conversation.getId(), currentUserId);

        return chatMessageRepository.findByConversationIdOrderByCreatedAtAsc(conversation.getId())
                .stream()
                .map(this::toMessageResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public MessageResponse sendMessage(Long conversationId, String content, MessageType type) {
        Long senderId = SecurityUtils.getCurrentUserId();
        if (content == null || content.trim().isEmpty()) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Nội dung tin nhắn không được để trống");
        }

        MessageType resolvedType = type != null ? type : MessageType.TEXT;
        String trimmedContent = content.trim();
        if (resolvedType == MessageType.IMAGE && !isValidImageLink(trimmedContent)) {
            throw new BaseException(ErrorCode.BAD_REQUEST, "Đường dẫn hình ảnh không hợp lệ");
        }

        Conversation conversation = validateMemberAndGet(conversationId, senderId);
        User sender = userRepository.findById(senderId)
                .orElseThrow(() -> new BaseException(ErrorCode.USER_NOT_FOUND));

        ChatMessage saved = chatMessageRepository.save(ChatMessage.builder()
                .conversation(conversation)
                .sender(sender)
                .type(resolvedType)
                .content(trimmedContent)
                .build());

        conversation.setLastMessageAt(saved.getCreatedAt() != null ? saved.getCreatedAt() : LocalDateTime.now());
        conversationRepository.save(conversation);
        touchReadAt(conversation.getId(), senderId);

        MessageResponse response = toMessageResponse(saved);
        broadcastMessage(conversationId, response);
        return response;
    }

    @Override
    @Transactional
    public void markAsRead(Long conversationId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        validateMemberAndGet(conversationId, currentUserId);
        touchReadAt(conversationId, currentUserId);
    }

    @Override
    @Transactional
    public void syncGroupParticipant(RoommatePost post, User user) {
        if (post == null || post.getId() == null || user == null || user.getId() == null) {
            return;
        }
        Conversation conversation = getOrCreateGroupConversation(post);
        if (post.getAuthor() != null) {
            ensureParticipant(conversation, post.getAuthor(), LocalDateTime.now());
        }
        ensureParticipant(conversation, user, LocalDateTime.now());
    }

    @Override
    @Transactional
    public void removeGroupParticipant(Long postId, Long userId) {
        if (postId == null || userId == null) {
            return;
        }
        conversationRepository.findByPostId(postId)
                .ifPresent(conv -> participantRepository.deleteByConversationIdAndUserId(conv.getId(), userId));
    }

    private Conversation getOrCreateGroupConversation(RoommatePost post) {
        return conversationRepository.findByPostId(post.getId())
                .orElseGet(() -> conversationRepository.save(
                        Conversation.builder()
                                .type(ConversationType.ROOMMATE_GROUP)
                                .post(post)
                                .build()
                ));
    }

    private Conversation validateMemberAndGet(Long conversationId, Long userId) {
        Conversation conversation = conversationRepository.findByIdWithPost(conversationId)
                .orElseThrow(() -> new BaseException(ErrorCode.NOT_FOUND, "Không tìm thấy cuộc hội thoại"));

        if (conversation.getType() == ConversationType.ROOMMATE_GROUP) {
            RoommatePost post = conversation.getPost();
            if (post == null || !isRoommateGroupMember(userId, post)) {
                throw new BaseException(ErrorCode.FORBIDDEN, "Bạn không phải thành viên của nhóm ở ghép này");
            }
            if (!participantRepository.existsByConversationIdAndUserId(conversationId, userId)) {
                userRepository.findById(userId).ifPresent(user -> ensureParticipant(conversation, user, LocalDateTime.now()));
            }
            return conversation;
        }

        if (!participantRepository.existsByConversationIdAndUserId(conversationId, userId)) {
            throw new BaseException(ErrorCode.FORBIDDEN, "Bạn không phải thành viên của cuộc hội thoại này");
        }

        return conversation;
    }

    private void touchReadAt(Long conversationId, Long userId) {
        participantRepository.findByConversationIdAndUserId(conversationId, userId)
                .ifPresent(cp -> {
                    cp.setLastReadAt(LocalDateTime.now());
                    participantRepository.save(cp);
                });
    }

    private void broadcastMessage(Long conversationId, MessageResponse response) {
        try {
            messagingTemplate.convertAndSend("/topic/chat." + conversationId, response);
            for (Long participantUserId : participantRepository.findParticipantUserIds(conversationId)) {
                messagingTemplate.convertAndSend("/topic/chat.user." + participantUserId, response);
            }
        } catch (Exception e) {
            log.error("Lỗi khi phát WebSocket tin nhắn convId={}: {}", conversationId, e.getMessage(), e);
        }
    }

    private MessageResponse toMessageResponse(ChatMessage m) {
        return MessageResponse.builder()
                .id(m.getId())
                .conversationId(m.getConversation() != null ? m.getConversation().getId() : null)
                .sender(UserSummary.chatParticipant(m.getSender()))
                .type(m.getType() != null ? m.getType() : MessageType.TEXT)
                .content(m.getContent())
                .createdAt(m.getCreatedAt())
                .build();
    }

    private boolean isValidImageLink(String url) {
        return url.startsWith("/uploads/")
                || url.startsWith("http://")
                || url.startsWith("https://");
    }

    private boolean isRoommateGroupMember(Long userId, RoommatePost post) {
        if (userId == null || post == null) {
            return false;
        }
        if (post.getAuthor() != null && post.getAuthor().getId().equals(userId)) {
            return true;
        }
        return roommateApplicationRepository.existsByPostIdAndApplicantIdAndStatus(
                post.getId(), userId, RoommateApplicationStatus.APPROVED);
    }

    private void ensureParticipant(Conversation conversation, User user, LocalDateTime initialReadAt) {
        var existing = participantRepository.findByConversationIdAndUserId(conversation.getId(), user.getId());
        if (existing.isPresent()) {
            if (initialReadAt != null) {
                ConversationParticipant cp = existing.get();
                cp.setLastReadAt(initialReadAt);
                participantRepository.save(cp);
            }
            return;
        }
        participantRepository.save(ConversationParticipant.builder()
                .conversation(conversation)
                .user(user)
                .lastReadAt(initialReadAt)
                .build());
    }

    private String buildDirectKey(Long userA, Long userB) {
        long min = Math.min(userA, userB);
        long max = Math.max(userA, userB);
        return min + "_" + max;
    }

    private ConversationResponse buildConversationResponse(
            Conversation conv,
            User partner,
            MessageResponse lastMessage,
            long unreadCount) {
        LocalDateTime updated = conv.getLastMessageAt() != null
                ? conv.getLastMessageAt()
                : conv.getCreatedAt();

        Long postId = conv.getPost() != null ? conv.getPost().getId() : null;
        String title = partner != null
                ? partner.getFullName()
                : (conv.getPost() != null ? conv.getPost().getTitle() : "Nhóm trò chuyện");

        return ConversationResponse.builder()
                .id(conv.getId())
                .type(conv.getType())
                .postId(postId)
                .title(title)
                .participant(UserSummary.chatParticipant(partner))
                .lastMessage(lastMessage)
                .unreadCount(unreadCount)
                .updatedAt(updated)
                .build();
    }
}
