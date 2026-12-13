package com.doan.core.business.service;

import com.doan.core.business.dto.chat.ConversationResponse;
import com.doan.core.business.dto.chat.MessageResponse;
import com.doan.core.business.entity.RoommatePost;
import com.doan.core.business.entity.User;
import com.doan.core.business.enums.MessageType;

import java.util.List;

public interface ConversationService {

    List<ConversationResponse> getMyConversations();

    ConversationResponse openOrCreateDirect(Long targetUserId);

    ConversationResponse openOrCreateRoommateGroup(Long postId);

    List<MessageResponse> getMessages(Long conversationId);

    MessageResponse sendMessage(Long conversationId, String content, MessageType type);

    void markAsRead(Long conversationId);

    void syncGroupParticipant(RoommatePost post, User user);

    void removeGroupParticipant(Long postId, Long userId);
}
