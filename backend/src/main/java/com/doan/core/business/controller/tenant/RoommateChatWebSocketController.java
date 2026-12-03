package com.doan.core.business.controller.tenant;

import com.doan.core.business.dto.roommate.SendChatMessageRequest;
import com.doan.core.business.service.RoommateGroupChatService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Controller;

import java.security.Principal;

@Slf4j
@Controller
@RequiredArgsConstructor
public class RoommateChatWebSocketController {

    private final RoommateGroupChatService chatService;

    @MessageMapping("/roommate-group.send.{postId}")
    public void handleGroupMessage(
            @DestinationVariable Long postId,
            @Payload SendChatMessageRequest request,
            Principal principal) {
        log.info("Nhận tin nhắn STOMP cho postId={}, senderId={}", postId, request.getSenderId());
        Long senderId = request.getSenderId();
        if (senderId != null && request.getContent() != null && !request.getContent().trim().isEmpty()) {
            chatService.saveAndBroadcastMessage(senderId, postId, request.getContent());
        } else {
            log.warn("Bỏ qua tin nhắn STOMP postId={} do thiếu senderId hoặc nội dung rỗng", postId);
        }
    }
}
