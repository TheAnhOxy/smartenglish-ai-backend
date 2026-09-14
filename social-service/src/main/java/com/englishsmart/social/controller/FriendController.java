package com.englishsmart.social.controller;

import com.englishsmart.social.dto.request.FriendRequestDto;
import com.englishsmart.social.dto.request.FriendRespondDto;
import com.englishsmart.social.entity.Friendship;
import com.englishsmart.social.service.FriendshipService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/social/friends")
@CrossOrigin(origins = "*", allowedHeaders = "*")
@RequiredArgsConstructor
@Tag(name = "Friendships", description = "API quản lý bạn bè và lời mời kết bạn")
public class FriendController {

    private final FriendshipService friendshipService;

    @GetMapping
    @Operation(summary = "Lấy danh sách bạn bè của người dùng")
    public ResponseEntity<Map<String, Object>> getFriends(@RequestParam Long userId) {
        List<Friendship> friends = friendshipService.getFriends(userId);
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        res.put("data", friends);
        return ResponseEntity.ok(res);
    }

    @GetMapping("/requests")
    @Operation(summary = "Lấy danh sách lời mời kết bạn đang chờ")
    public ResponseEntity<Map<String, Object>> getPendingRequests(@RequestParam Long userId) {
        List<Friendship> requests = friendshipService.getPendingRequests(userId);
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        res.put("data", requests);
        return ResponseEntity.ok(res);
    }

    @GetMapping("/sent-requests")
    @Operation(summary = "Lấy danh sách lời mời kết bạn đã gửi")
    public ResponseEntity<Map<String, Object>> getSentRequests(@RequestParam Long userId) {
        List<Friendship> sent = friendshipService.getSentRequests(userId);
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        res.put("data", sent);
        return ResponseEntity.ok(res);
    }

    @PostMapping("/request")
    @Operation(summary = "Gửi lời mời kết bạn")
    public ResponseEntity<Map<String, Object>> sendFriendRequest(@RequestBody FriendRequestDto req) {
        Friendship f = friendshipService.sendFriendRequest(req);
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        res.put("data", f);
        return ResponseEntity.ok(res);
    }

    @PostMapping("/respond")
    @Operation(summary = "Phản hồi lời mời kết bạn (chấp nhận hoặc từ chối)")
    public ResponseEntity<Map<String, Object>> respondFriendRequest(@RequestBody FriendRespondDto req) {
        Friendship f = friendshipService.respondFriendRequest(req);
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        res.put("data", f);
        res.put("message", req.isAccept() ? "Đã chấp nhận kết bạn" : "Đã từ chối kết bạn");
        return ResponseEntity.ok(res);
    }

    @DeleteMapping("/{friendId}")
    @Operation(summary = "Hủy kết bạn")
    public ResponseEntity<Map<String, Object>> removeFriend(
            @PathVariable Long friendId,
            @RequestParam Long currentUserId
    ) {
        friendshipService.removeFriend(currentUserId, friendId);
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        res.put("message", "Đã hủy kết bạn");
        return ResponseEntity.ok(res);
    }
}
