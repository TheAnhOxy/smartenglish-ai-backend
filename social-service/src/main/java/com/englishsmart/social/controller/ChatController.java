package com.englishsmart.social.controller;

import com.englishsmart.social.dto.request.CreateConversationRequest;
import com.englishsmart.social.dto.request.SendMessageRequest;
import com.englishsmart.social.entity.ChatConversation;
import com.englishsmart.social.entity.ChatMessage;
import com.englishsmart.social.enums.MessageType;
import com.englishsmart.social.service.ChatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/social/conversations")
@CrossOrigin(origins = "*", allowedHeaders = "*")
@RequiredArgsConstructor
@Tag(name = "Chat & Conversations", description = "API quản lý cuộc hội thoại, tin nhắn và chia sẻ bài viết")
public class ChatController {

    private final ChatService chatService;

    @GetMapping
    @Operation(summary = "Lấy danh sách các cuộc trò chuyện của một người dùng")
    public ResponseEntity<Map<String, Object>> getUserConversations(@RequestParam Long userId) {
        List<ChatConversation> conversations = chatService.getUserConversations(userId);
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        res.put("data", conversations);
        return ResponseEntity.ok(res);
    }

    @GetMapping("/{conversationId}")
    @Operation(summary = "Lấy chi tiết một cuộc trò chuyện")
    public ResponseEntity<Map<String, Object>> getConversationById(@PathVariable String conversationId) {
        ChatConversation conversation = chatService.getConversationById(conversationId);
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        res.put("data", conversation);
        return ResponseEntity.ok(res);
    }

    @PostMapping("/direct")
    @Operation(summary = "Mở hoặc tạo mới cuộc trò chuyện 1-1")
    public ResponseEntity<Map<String, Object>> getOrCreateDirectConversation(
            @RequestParam Long myId,
            @RequestParam String myName,
            @RequestParam(required = false) String myAvatar,
            @RequestParam Long friendId,
            @RequestParam String friendName,
            @RequestParam(required = false) String friendAvatar
    ) {
        ChatConversation conversation = chatService.getOrCreateDirectConversation(
                myId, myName, myAvatar, friendId, friendName, friendAvatar
        );
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        res.put("data", conversation);
        return ResponseEntity.ok(res);
    }

    @PostMapping("/group")
    @Operation(summary = "Tạo một nhóm trò chuyện mới")
    public ResponseEntity<Map<String, Object>> createGroupConversation(@RequestBody CreateConversationRequest req) {
        ChatConversation conversation = chatService.createGroupConversation(req);
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        res.put("data", conversation);
        return ResponseEntity.ok(res);
    }

    @GetMapping("/{conversationId}/messages")
    @Operation(summary = "Lấy danh sách tin nhắn của cuộc trò chuyện")
    public ResponseEntity<Map<String, Object>> getMessages(@PathVariable String conversationId) {
        List<ChatMessage> messages = chatService.getMessages(conversationId);
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        res.put("data", messages);
        return ResponseEntity.ok(res);
    }

    @PostMapping("/{conversationId}/messages")
    @Operation(summary = "Gửi tin nhắn vào cuộc trò chuyện")
    public ResponseEntity<Map<String, Object>> sendMessage(
            @PathVariable String conversationId,
            @RequestBody SendMessageRequest req
    ) {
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
            @RequestParam Long senderId,
            @RequestParam String senderName,
            @RequestParam(required = false) String senderAvatar,
            @RequestBody ChatMessage.SharedPostInfo postInfo
    ) {
        SendMessageRequest req = new SendMessageRequest();
        req.setSenderId(senderId);
        req.setSenderName(senderName);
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
            @RequestParam Long userId,
            @RequestParam String reactionType
    ) {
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
            @RequestParam Long userId
    ) {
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
            @PathVariable String messageId
    ) {
        ChatMessage message = chatService.togglePinMessage(conversationId, messageId);
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        res.put("data", message);
        return ResponseEntity.ok(res);
    }

    @GetMapping("/unread-count")
    @Operation(summary = "Lấy tổng số lượng tin nhắn chưa đọc của người dùng")
    public ResponseEntity<Map<String, Object>> getUnreadCount(@RequestParam Long userId) {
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
            @RequestParam Long userId
    ) {
        chatService.markConversationAsRead(conversationId, userId);
        long unread = chatService.getUnreadCount(userId);
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        Map<String, Object> data = new HashMap<>();
        data.put("unreadCount", unread);
        res.put("data", data);
        return ResponseEntity.ok(res);
    }

    @PostMapping("/{conversationId}/typing")
    @Operation(summary = "Gửi sự kiện đang nhập tin nhắn")
    public ResponseEntity<Map<String, Object>> broadcastTyping(
            @PathVariable String conversationId,
            @RequestParam Long userId,
            @RequestParam String userName,
            @RequestParam Boolean isTyping
    ) {
        chatService.broadcastTyping(conversationId, userId, userName, isTyping);
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        return ResponseEntity.ok(res);
    }

    @org.springframework.messaging.handler.annotation.MessageMapping("/chat.typing")
    public void handleTypingWs(Map<String, Object> payload) {
        if (payload != null && payload.containsKey("conversationId")) {
            String conversationId = String.valueOf(payload.get("conversationId"));
            Long userId = payload.get("userId") != null ? Long.valueOf(payload.get("userId").toString()) : 0L;
            String userName = payload.get("userName") != null ? String.valueOf(payload.get("userName")) : "Người dùng";
            Boolean isTyping = payload.get("isTyping") != null && Boolean.parseBoolean(payload.get("isTyping").toString());
            chatService.broadcastTyping(conversationId, userId, userName, isTyping);
        }
    }
}
