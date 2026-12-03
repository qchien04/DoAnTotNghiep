package com.doan.core.business.service;

import com.doan.core.business.dto.roommate.ChatMessageResponse;

import java.util.List;

public interface RoommateGroupChatService {

    /**
     * Lấy toàn bộ lịch sử tin nhắn của một nhóm ở ghép (chỉ cho phép chủ phòng và thành viên APPROVED)
     */
    List<ChatMessageResponse> getGroupMessages(Long postId);

    /**
     * Lưu tin nhắn vào CSDL và phát broadcast qua WebSocket topic (tự lấy senderId từ SecurityContext)
     */
    ChatMessageResponse saveAndBroadcastMessage(Long postId, String content);

    /**
     * Lưu tin nhắn vào CSDL và phát broadcast qua WebSocket topic (nhận senderId rõ ràng từ WebSocket STOMP payload)
     */
    ChatMessageResponse saveAndBroadcastMessage(Long senderId, Long postId, String content);

    /**
     * Gia hạn tin đăng thêm 30 ngày
     */
    void renewPost(Long postId);

    /**
     * Kiểm tra người dùng có phải là thành viên hợp lệ của nhóm hay không
     */
    boolean isMemberOfGroup(Long userId, Long postId);
}
