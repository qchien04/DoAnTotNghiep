package com.doan.core.business.controller;

import com.doan.core.business.dto.chat.ConversationResponse;
import com.doan.core.business.dto.chat.MessageResponse;
import com.doan.core.business.dto.chat.SendMessageRequest;
import com.doan.core.business.dto.chat.StartConversationRequest;
import com.doan.core.business.service.ConversationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/conversations")
@RequiredArgsConstructor
public class ConversationController {

    private final ConversationService conversationService;

    @GetMapping
    public ResponseEntity<List<ConversationResponse>> getMyConversations() {
        return ResponseEntity.ok(conversationService.getMyConversations());
    }

    @PostMapping("/direct")
    public ResponseEntity<ConversationResponse> openOrCreateDirect(
            @Valid @RequestBody StartConversationRequest request) {
        return ResponseEntity.ok(conversationService.openOrCreateDirect(request.getTargetUserId()));
    }

    @GetMapping("/roommate-group/{postId}")
    public ResponseEntity<ConversationResponse> openOrGetRoommateGroup(@PathVariable Long postId) {
        return ResponseEntity.ok(conversationService.openOrCreateRoommateGroup(postId));
    }

    @GetMapping("/{conversationId}/messages")
    public ResponseEntity<List<MessageResponse>> getMessages(@PathVariable Long conversationId) {
        return ResponseEntity.ok(conversationService.getMessages(conversationId));
    }

    @PostMapping("/{conversationId}/messages")
    public ResponseEntity<MessageResponse> sendMessage(
            @PathVariable Long conversationId,
            @Valid @RequestBody SendMessageRequest request) {
        return ResponseEntity.ok(conversationService.sendMessage(
                conversationId, request.getContent(), request.getType()));
    }

    @PostMapping("/{conversationId}/read")
    public ResponseEntity<Void> markAsRead(@PathVariable Long conversationId) {
        conversationService.markAsRead(conversationId);
        return ResponseEntity.noContent().build();
    }
}
