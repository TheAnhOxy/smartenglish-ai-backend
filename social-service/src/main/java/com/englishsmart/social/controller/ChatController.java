package com.englishsmart.social.controller;

import com.englishsmart.social.dto.request.CreateConversationRequest;
import com.englishsmart.social.dto.request.SendMessageRequest;
import com.englishsmart.social.entity.ChatConversation;
import com.englishsmart.social.entity.ChatMessage;
import com.englishsmart.social.enums.MessageType;
import com.englishsmart.social.service.ChatService;
import com.englishsmart.social.security.AuthenticatedUser;
import com.englishsmart.social.security.JwtIdentityService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/social/conversations")
@RequiredArgsConstructor
@Tag(name = "Chat & Conversations", description = "API quản lý cuộc hội thoại, tin nhắn và chia sẻ bài viết")
public class ChatController {

    private final ChatService chatService;
    private final JwtIdentityService identityService;

    private Long resolveUserId(Long paramUserId, String authorization) {
        if (paramUserId != null) {
            return paramUserId;
        }
        if (authorization != null && authorization.startsWith("Bearer ")) {
            try {
                return identityService.requireUser(authorization).id();
            } catch (Exception ignored) {}
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Thiếu thông tin người dùng (userId hoặc token Authorization)");
    }

    @GetMapping
    @Operation(summary = "Lấy danh sách các cuộc trò chuyện của một người dùng")
    public ResponseEntity<Map<String, Object>> getUserConversations(
            @RequestParam(value = "userId", required = false) Long userIdParam,
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        Long userId = resolveUserId(userIdParam, authorization);
        List<ChatConversation> conversations = chatService.getUserConversations(userId);
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        res.put("data", conversations);
        return ResponseEntity.ok(res);
    }

    @GetMapping("/{conversationId}")
    @Operation(summary = "Lấy chi tiết một cuộc trò chuyện")
    public ResponseEntity<Map<String, Object>> getConversationById(
            @PathVariable String conversationId,
            @RequestParam(value = "userId", required = false) Long userIdParam,
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        Long userId = resolveUserId(userIdParam, authorization);
        requireMember(conversationId, userId);
        ChatConversation conversation = chatService.getConversationById(conversationId, userId);
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        res.put("data", conversation);
        return ResponseEntity.ok(res);
    }

    @PostMapping("/direct")
    @Operation(summary = "Mở hoặc tạo mới cuộc trò chuyện 1-1")
    public ResponseEntity<Map<String, Object>> getOrCreateDirectConversation(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestParam(required = false) Long myId,
            @RequestParam(required = false) String myName,
            @RequestParam(required = false) String myAvatar,
            @RequestParam Long friendId,
            @RequestParam(required = false) String friendName,
            @RequestParam(required = false) String friendAvatar
    ) {
        Long resolvedMyId = myId;
        String resolvedMyName = myName;
        if (authorization != null && authorization.startsWith("Bearer ")) {
            try {
                AuthenticatedUser actor = identityService.requireUser(authorization);
                if (resolvedMyId == null) resolvedMyId = actor.id();
                if (resolvedMyName == null || resolvedMyName.isBlank()) resolvedMyName = actor.displayName();
            } catch (Exception ignored) {}
        }
        if (resolvedMyId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Thiếu thông tin myId hoặc token Authorization");
        }
        if (resolvedMyName == null || resolvedMyName.isBlank()) {
            resolvedMyName = "Người dùng";
        }
        String resolvedFriendName = (friendName != null && !friendName.isBlank()) ? friendName : "Bạn học";
        ChatConversation conversation = chatService.getOrCreateDirectConversation(
                resolvedMyId, resolvedMyName, myAvatar, friendId, resolvedFriendName, friendAvatar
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
            @Valid @RequestBody CreateConversationRequest req) {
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
            @RequestParam(value = "userId", required = false) Long userIdParam,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "50") int size,
            @RequestParam(value = "before", required = false) String beforeStr,
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        Long userId = resolveUserId(userIdParam, authorization);
        requireMember(conversationId, userId);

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
            @RequestParam(value = "userId", required = false) Long userIdParam,
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @Valid @RequestBody SendMessageRequest req
    ) {
        Long userId = null;
        String userDisplayName = null;
        if (authorization != null && authorization.startsWith("Bearer ")) {
            try {
                AuthenticatedUser actor = identityService.requireUser(authorization);
                userId = actor.id();
                userDisplayName = actor.displayName();
            } catch (Exception ignored) {}
        }
        if (userId == null && userIdParam != null) {
            userId = userIdParam;
        }
        if (userId == null && req.getSenderId() != null) {
            userId = req.getSenderId();
        }
        if (userId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Thiếu thông tin người gửi");
        }
        requireMember(conversationId, userId);
        req.setSenderId(userId);
        if (req.getSenderName() == null || req.getSenderName().isBlank()) {
            req.setSenderName(userDisplayName != null ? userDisplayName : "Người dùng");
        }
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
            @RequestParam(required = false) Long senderId,
            @RequestParam(required = false) String senderName,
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
            @RequestParam(value = "userId", required = false) Long userIdParam,
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestParam String reactionType
    ) {
        Long userId = resolveUserId(userIdParam, authorization);
        requireMember(conversationId, userId);
        ChatMessage message = chatService.upsertReaction(conversationId, messageId, userId, reactionType);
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
            @RequestParam(value = "userId", required = false) Long userIdParam,
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        Long userId = resolveUserId(userIdParam, authorization);
        requireMember(conversationId, userId);
        ChatMessage message = chatService.recallMessage(conversationId, messageId, userId);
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
            @RequestParam(value = "userId", required = false) Long userIdParam,
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        Long userId = resolveUserId(userIdParam, authorization);
        requireMember(conversationId, userId);
        ChatMessage message = chatService.togglePinMessage(conversationId, messageId);
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        res.put("data", message);
        return ResponseEntity.ok(res);
    }

    @GetMapping("/unread-count")
    @Operation(summary = "Lấy tổng số lượng tin nhắn chưa đọc của người dùng")
    public ResponseEntity<Map<String, Object>> getUnreadCount(
            @RequestParam(value = "userId", required = false) Long userIdParam,
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        Long userId = resolveUserId(userIdParam, authorization);
        long count = chatService.getUnreadCount(userId);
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
            @RequestParam(value = "userId", required = false) Long userIdParam,
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        Long userId = resolveUserId(userIdParam, authorization);
        requireMember(conversationId, userId);
        chatService.markConversationAsRead(conversationId, userId);
        long unread = chatService.getUnreadCount(userId);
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
            @RequestParam(value = "userId", required = false) Long userIdParam,
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        Long userId = resolveUserId(userIdParam, authorization);
        requireMember(conversationId, userId);

        java.util.concurrent.ConcurrentHashMap<Long, TypingInfo> map = typingTracker.get(conversationId);
        List<Map<String, Object>> activeTypers = new ArrayList<>();
        if (map != null) {
            java.time.Instant cutoff = java.time.Instant.now().minusSeconds(4);
            map.entrySet().removeIf(e -> e.getValue().timestamp().isBefore(cutoff));
            for (TypingInfo info : map.values()) {
                if (!info.userId().equals(userId)) {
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
            @RequestParam(value = "userId", required = false) Long userIdParam,
            @RequestParam(value = "userName", required = false) String userNameParam,
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestParam Boolean isTyping
    ) {
        Long userId = null;
        String userName = userNameParam;
        if (userIdParam != null) {
            userId = userIdParam;
        } else if (authorization != null && authorization.startsWith("Bearer ")) {
            try {
                AuthenticatedUser actor = identityService.requireUser(authorization);
                userId = actor.id();
                if (userName == null || userName.isBlank()) {
                    userName = actor.displayName();
                }
            } catch (Exception ignored) {}
        }
        if (userId == null) {
            userId = 0L;
        }
        if (userName == null || userName.isBlank()) {
            userName = "Người dùng";
        }
        updateTypingTracker(conversationId, userId, userName, isTyping);
        chatService.broadcastTyping(conversationId, userId, userName, isTyping);
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        return ResponseEntity.ok(res);
    }

    @org.springframework.messaging.handler.annotation.MessageMapping("/chat.typing")
    public void handleWsChatTyping(Map<String, Object> payload) {
        processWsTyping(payload);
    }

    @org.springframework.messaging.handler.annotation.MessageMapping("/typing")
    public void handleWsTyping(Map<String, Object> payload) {
        processWsTyping(payload);
    }

    private void processWsTyping(Map<String, Object> payload) {
        if (payload == null) return;
        try {
            String conversationId = String.valueOf(payload.get("conversationId"));
            Long userId = Long.valueOf(payload.get("userId").toString());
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
