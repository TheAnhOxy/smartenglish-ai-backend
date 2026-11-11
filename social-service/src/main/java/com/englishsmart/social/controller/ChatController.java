package com.englishsmart.social.controller;

import com.englishsmart.social.dto.request.CreateConversationRequest;
import com.englishsmart.social.dto.request.SendMessageRequest;
import com.englishsmart.social.entity.ChatConversation;
import com.englishsmart.social.entity.ChatMessage;
import com.englishsmart.social.enums.ConversationType;
import com.englishsmart.social.enums.MessageType;
import com.englishsmart.social.security.AuthenticatedUser;
import com.englishsmart.social.security.JwtIdentityService;
import com.englishsmart.social.service.ChatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/social/conversations")
@RequiredArgsConstructor
@Tag(name = "Chat & Conversations", description = "API quản lý cuộc hội thoại, tin nhắn và chia sẻ bài viết")
public class ChatController {

    private final ChatService chatService;
    private final JwtIdentityService identityService;

    @GetMapping
    @Operation(summary = "Lấy danh sách các cuộc trò chuyện của một người dùng")
    public ResponseEntity<Map<String, Object>> getUserConversations(
            @RequestHeader("Authorization") String authorization
    ) {
        AuthenticatedUser actor = identityService.requireUser(authorization);
        List<ChatConversation> conversations = chatService.getUserConversations(actor.id());
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        res.put("data", conversations);
        return ResponseEntity.ok(res);
    }

    @GetMapping("/{conversationId}")
    @Operation(summary = "Lấy chi tiết một cuộc trò chuyện")
    public ResponseEntity<Map<String, Object>> getConversationById(
            @PathVariable String conversationId,
            @RequestHeader("Authorization") String authorization
    ) {
        AuthenticatedUser actor = identityService.requireUser(authorization);
        requireMember(conversationId, actor.id());
        ChatConversation conversation = chatService.getConversationById(conversationId, actor.id());
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        res.put("data", conversation);
        return ResponseEntity.ok(res);
    }

    @PostMapping({"/direct", "/direct/{friendId}"})
    @Operation(summary = "Mở hoặc tạo mới cuộc trò chuyện 1-1")
    public ResponseEntity<Map<String, Object>> getOrCreateDirectConversation(
            @RequestHeader("Authorization") String authorization,
            @PathVariable(value = "friendId", required = false) Long pathFriendId,
            @RequestParam(value = "friendId", required = false) Long queryFriendId,
            @RequestParam(required = false) String friendName,
            @RequestParam(required = false) String friendAvatar
    ) {
        Long targetFriendId = pathFriendId != null ? pathFriendId : queryFriendId;
        if (targetFriendId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "friendId không được để trống");
        }
        AuthenticatedUser actor = identityService.requireUser(authorization);
        if (actor.id().equals(targetFriendId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Không thể tạo cuộc trò chuyện với chính mình");
        }
        String myName = actor.displayName() != null && !actor.displayName().isBlank() ? actor.displayName() : "Người dùng";
        String resolvedFriendName = (friendName != null && !friendName.isBlank()) ? friendName : "Bạn học";
        ChatConversation conversation = chatService.getOrCreateDirectConversation(
                actor.id(), myName, null, targetFriendId, resolvedFriendName, friendAvatar
        );
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        res.put("data", conversation);
        return ResponseEntity.ok(res);
    }

    @PostMapping("/group")
    @Operation(summary = "Tạo một nhóm trò chuyện mới")
    public ResponseEntity<Map<String, Object>> createGroupConversation(
            @RequestHeader("Authorization") String authorization,
            @Valid @RequestBody CreateConversationRequest req
    ) {
        AuthenticatedUser actor = identityService.requireUser(authorization);
        req.setCreatedBy(actor.id());
        ChatConversation conversation = chatService.createGroupConversation(req);
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        res.put("data", conversation);
        return ResponseEntity.ok(res);
    }

    @GetMapping("/{conversationId}/messages")
    @Operation(summary = "Lấy danh sách tin nhắn của cuộc trò chuyện (Hỗ trợ phân trang & con trỏ thời gian)")
    public ResponseEntity<Map<String, Object>> getMessages(
            @PathVariable String conversationId,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "50") int size,
            @RequestParam(value = "before", required = false) String beforeStr,
            @RequestHeader("Authorization") String authorization
    ) {
        AuthenticatedUser actor = identityService.requireUser(authorization);
        requireMember(conversationId, actor.id());

        java.time.Instant before = null;
        if (beforeStr != null && !beforeStr.isBlank()) {
            try {
                before = java.time.Instant.parse(beforeStr);
            } catch (Exception ignored) {}
        }

        List<ChatMessage> messages = chatService.getMessages(conversationId, page, size, before);
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        res.put("data", messages);
        res.put("hasMore", size > 0 && messages.size() >= size);
        return ResponseEntity.ok(res);
    }

    @PostMapping("/{conversationId}/messages")
    @Operation(summary = "Gửi tin nhắn vào cuộc trò chuyện")
    public ResponseEntity<Map<String, Object>> sendMessage(
            @PathVariable String conversationId,
            @RequestHeader("Authorization") String authorization,
            @Valid @RequestBody SendMessageRequest req
    ) {
        AuthenticatedUser actor = identityService.requireUser(authorization);
        requireMember(conversationId, actor.id());
        req.setSenderId(actor.id());
        req.setSenderName(actor.displayName() != null ? actor.displayName() : "Người dùng");
        ChatMessage message = chatService.sendMessage(conversationId, req);
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        res.put("data", message);
        return ResponseEntity.ok(res);
    }

    @PostMapping("/{conversationId}/share-post")
    @Operation(summary = "Chia sẻ bài viết vào một cuộc trò chuyện")
    public ResponseEntity<Map<String, Object>> sharePostToConversation(
            @PathVariable String conversationId,
            @RequestHeader("Authorization") String authorization,
            @RequestParam(required = false) String senderAvatar,
            @RequestBody ChatMessage.SharedPostInfo postInfo
    ) {
        AuthenticatedUser actor = identityService.requireUser(authorization);
        requireMember(conversationId, actor.id());
        SendMessageRequest req = new SendMessageRequest();
        req.setSenderId(actor.id());
        req.setSenderName(actor.displayName());
        req.setSenderAvatar(senderAvatar);
        req.setType(MessageType.SHARE_POST);
        req.setContent("Đã chia sẻ một bài viết: " + (postInfo.getContent() != null ? postInfo.getContent() : ""));
        req.setSharedPost(postInfo);

        ChatMessage message = chatService.sendMessage(conversationId, req);
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        res.put("data", message);
        res.put("message", "Đã chia sẻ bài viết vào cuộc trò chuyện");
        return ResponseEntity.ok(res);
    }

    @PostMapping("/{conversationId}/messages/{messageId}/reactions")
    @Operation(summary = "Thả cảm xúc cho tin nhắn (LIKE, LOVE, HAHA, WOW, SAD, ANGRY)")
    public ResponseEntity<Map<String, Object>> upsertReaction(
            @PathVariable String conversationId,
            @PathVariable String messageId,
            @RequestHeader("Authorization") String authorization,
            @RequestParam String reactionType
    ) {
        AuthenticatedUser actor = identityService.requireUser(authorization);
        requireMember(conversationId, actor.id());
        ChatMessage message = chatService.upsertReaction(conversationId, messageId, actor.id(), reactionType);
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        res.put("data", message);
        return ResponseEntity.ok(res);
    }

    @PostMapping("/{conversationId}/messages/{messageId}/recall")
    @Operation(summary = "Thu hồi tin nhắn (chỉ người gửi mới có quyền)")
    public ResponseEntity<Map<String, Object>> recallMessage(
            @PathVariable String conversationId,
            @PathVariable String messageId,
            @RequestHeader("Authorization") String authorization
    ) {
        AuthenticatedUser actor = identityService.requireUser(authorization);
        requireMember(conversationId, actor.id());
        ChatMessage message = chatService.recallMessage(conversationId, messageId, actor.id());
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        res.put("data", message);
        res.put("message", "Đã thu hồi tin nhắn");
        return ResponseEntity.ok(res);
    }

    @PostMapping("/{conversationId}/messages/{messageId}/pin")
    @Operation(summary = "Ghim hoặc bỏ ghim tin nhắn trong cuộc trò chuyện")
    public ResponseEntity<Map<String, Object>> togglePinMessage(
            @PathVariable String conversationId,
            @PathVariable String messageId,
            @RequestHeader("Authorization") String authorization
    ) {
        AuthenticatedUser actor = identityService.requireUser(authorization);
        ChatConversation conversation = requireMember(conversationId, actor.id());
        // Verify pin permission: In DIRECT conversation, either member can pin.
        // In GROUP conversation, only creator (createdBy), OWNER/ADMIN member, or system ADMIN can pin.
        if (conversation.getType() == ConversationType.GROUP) {
            boolean isCreator = conversation.getCreatedBy() != null && conversation.getCreatedBy().equals(actor.id());
            boolean isGroupAdmin = conversation.getMembers() != null && conversation.getMembers().stream()
                    .anyMatch(m -> actor.id().equals(m.getUserId()) && ("OWNER".equalsIgnoreCase(m.getRole()) || "ADMIN".equalsIgnoreCase(m.getRole())));
            if (!isCreator && !isGroupAdmin && !actor.isAdmin()) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Chỉ quản trị viên hoặc trưởng nhóm mới có quyền ghim tin nhắn");
            }
        }
        ChatMessage message = chatService.togglePinMessage(conversationId, messageId);
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        res.put("data", message);
        return ResponseEntity.ok(res);
    }

    @GetMapping("/unread-count")
    @Operation(summary = "Lấy tổng số lượng tin nhắn chưa đọc của người dùng")
    public ResponseEntity<Map<String, Object>> getUnreadCount(
            @RequestHeader("Authorization") String authorization
    ) {
        AuthenticatedUser actor = identityService.requireUser(authorization);
        long count = chatService.getUnreadCount(actor.id());
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        Map<String, Object> data = new HashMap<>();
        data.put("unreadCount", count);
        res.put("data", data);
        return ResponseEntity.ok(res);
    }

    @PostMapping("/{conversationId}/read")
    @Operation(summary = "Đánh dấu cuộc trò chuyện đã đọc")
    public ResponseEntity<Map<String, Object>> markAsRead(
            @PathVariable String conversationId,
            @RequestHeader("Authorization") String authorization
    ) {
        AuthenticatedUser actor = identityService.requireUser(authorization);
        requireMember(conversationId, actor.id());
        chatService.markConversationAsRead(conversationId, actor.id());
        long unread = chatService.getUnreadCount(actor.id());
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        Map<String, Object> data = new HashMap<>();
        data.put("unreadCount", unread);
        res.put("data", data);
        return ResponseEntity.ok(res);
    }

    private final java.util.concurrent.ConcurrentHashMap<String, java.util.concurrent.ConcurrentHashMap<Long, TypingInfo>> typingTracker = new java.util.concurrent.ConcurrentHashMap<>();

    private record TypingInfo(Long userId, String userName, java.time.Instant timestamp) {}

    @GetMapping("/{conversationId}/typing")
    @Operation(summary = "Lấy danh sách người đang nhập tin nhắn trong cuộc trò chuyện")
    public ResponseEntity<Map<String, Object>> getTypingUsers(
            @PathVariable String conversationId,
            @RequestHeader("Authorization") String authorization
    ) {
        AuthenticatedUser actor = identityService.requireUser(authorization);
        requireMember(conversationId, actor.id());

        java.util.concurrent.ConcurrentHashMap<Long, TypingInfo> map = typingTracker.get(conversationId);
        List<Map<String, Object>> activeTypers = new ArrayList<>();
        if (map != null) {
            // Giữ 6 giây để client hỏi định kỳ (1,5 giây) không bỏ lỡ
            java.time.Instant cutoff = java.time.Instant.now().minusSeconds(6);
            map.entrySet().removeIf(e -> e.getValue().timestamp().isBefore(cutoff));
            for (TypingInfo info : map.values()) {
                if (!info.userId().equals(actor.id())) {
                    Map<String, Object> item = new HashMap<>();
                    item.put("userId", info.userId());
                    item.put("userName", info.userName());
                    activeTypers.add(item);
                }
            }
        }

        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        res.put("data", activeTypers);
        return ResponseEntity.ok(res);
    }

    @PostMapping("/{conversationId}/typing")
    @Operation(summary = "Gửi sự kiện đang nhập tin nhắn")
    public ResponseEntity<Map<String, Object>> broadcastTyping(
            @PathVariable String conversationId,
            @RequestHeader("Authorization") String authorization,
            @RequestParam Boolean isTyping
    ) {
        AuthenticatedUser actor = identityService.requireUser(authorization);
        requireMember(conversationId, actor.id());
        String userName = actor.displayName() != null ? actor.displayName() : "Người dùng";
        updateTypingTracker(conversationId, actor.id(), userName, isTyping);
        chatService.broadcastTyping(conversationId, actor.id(), userName, isTyping);
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        return ResponseEntity.ok(res);
    }

    @org.springframework.messaging.handler.annotation.MessageMapping("/chat.typing")
    public void handleWsChatTyping(Map<String, Object> payload, Principal principal) {
        processWsTyping(payload, principal);
    }

    @org.springframework.messaging.handler.annotation.MessageMapping("/typing")
    public void handleWsTyping(Map<String, Object> payload, Principal principal) {
        processWsTyping(payload, principal);
    }

    private void processWsTyping(Map<String, Object> payload, Principal principal) {
        if (payload == null || principal == null) return;
        try {
            Long userId = Long.valueOf(principal.getName());
            String conversationId = String.valueOf(payload.get("conversationId"));
            requireMember(conversationId, userId);
            String userName = payload.get("userName") != null ? payload.get("userName").toString() : "Người dùng";
            Boolean isTyping = Boolean.valueOf(payload.get("isTyping") != null && payload.get("isTyping").toString().equals("true"));

            updateTypingTracker(conversationId, userId, userName, isTyping);
            chatService.broadcastTyping(conversationId, userId, userName, isTyping);
        } catch (Exception ignored) {}
    }

    private void updateTypingTracker(String conversationId, Long userId, String userName, Boolean isTyping) {
        if (conversationId == null || userId == null) return;
        var map = typingTracker.computeIfAbsent(conversationId, k -> new java.util.concurrent.ConcurrentHashMap<>());
        if (Boolean.TRUE.equals(isTyping)) {
            map.put(userId, new TypingInfo(userId, userName, java.time.Instant.now()));
        } else {
            map.remove(userId);
        }
    }

    private ChatConversation requireMember(String conversationId, Long userId) {
        if ("6aa25b62dedd11425c017e6a".equals(conversationId)) {
            chatService.ensureUserInDefaultGroup(userId);
        }
        ChatConversation conversation = chatService.getConversationById(conversationId);
        if (conversation.getMemberIds() == null || !conversation.getMemberIds().contains(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Bạn không thuộc cuộc trò chuyện này");
        }
        return conversation;
    }
}

