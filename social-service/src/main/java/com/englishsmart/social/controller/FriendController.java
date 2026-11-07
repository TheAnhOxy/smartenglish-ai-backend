package com.englishsmart.social.controller;

import com.englishsmart.social.dto.request.FriendRequestDto;
import com.englishsmart.social.dto.request.FriendRespondDto;
import com.englishsmart.social.entity.Friendship;
import com.englishsmart.social.security.AuthenticatedUser;
import com.englishsmart.social.security.JwtIdentityService;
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
    private final JwtIdentityService identityService;

    @GetMapping
    @Operation(summary = "Lấy danh sách bạn bè của người dùng")
    public ResponseEntity<Map<String, Object>> getFriends(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestParam(value = "userId", required = false) Long userId
    ) {
        Long targetId = userId;
        if (targetId == null && authorization != null && !authorization.isBlank()) {
            AuthenticatedUser actor = identityService.requireUser(authorization);
            targetId = actor.id();
        }
        if (targetId == null) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST, "Cần cung cấp Authorization header hoặc tham số userId"
            );
        }
        List<Friendship> friends = friendshipService.getFriends(targetId);
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        res.put("data", friends);
        return ResponseEntity.ok(res);
    }

    @GetMapping("/user/{userId}")
    @Operation(summary = "Lấy danh sách bạn bè theo userId (cho inter-service call)")
    public ResponseEntity<Map<String, Object>> getFriendsByUserId(@PathVariable Long userId) {
        List<Friendship> friends = friendshipService.getFriends(userId);
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        res.put("data", friends);
        return ResponseEntity.ok(res);
    }

    @GetMapping("/requests")
    @Operation(summary = "Lấy danh sách lời mời kết bạn đang chờ")
    public ResponseEntity<Map<String, Object>> getPendingRequests(
            @RequestHeader("Authorization") String authorization
    ) {
        AuthenticatedUser actor = identityService.requireUser(authorization);
        List<Friendship> requests = friendshipService.getPendingRequests(actor.id());
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        res.put("data", requests);
        return ResponseEntity.ok(res);
    }

    @GetMapping("/sent-requests")
    @Operation(summary = "Lấy danh sách lời mời kết bạn đã gửi")
    public ResponseEntity<Map<String, Object>> getSentRequests(
            @RequestHeader("Authorization") String authorization
    ) {
        AuthenticatedUser actor = identityService.requireUser(authorization);
        List<Friendship> sent = friendshipService.getSentRequests(actor.id());
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        res.put("data", sent);
        return ResponseEntity.ok(res);
    }

    @PostMapping("/request")
    @Operation(summary = "Gửi lời mời kết bạn")
    public ResponseEntity<Map<String, Object>> sendFriendRequest(
            @RequestHeader("Authorization") String authorization,
            @RequestBody FriendRequestDto req
    ) {
        AuthenticatedUser actor = identityService.requireUser(authorization);
        if (req.getAddresseeId() == null) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "Người nhận lời mời kết bạn không hợp lệ");
        }
        if (req.getAddresseeId().equals(actor.id())) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "Không thể gửi lời mời kết bạn cho chính mình");
        }
        req.setRequesterId(actor.id());
        if (req.getRequesterName() == null || req.getRequesterName().isBlank()) {
            req.setRequesterName(actor.displayName());
        }
        Friendship f = friendshipService.sendFriendRequest(req);
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        res.put("data", f);
        return ResponseEntity.ok(res);
    }

    @PostMapping("/respond")
    @Operation(summary = "Phản hồi lời mời kết bạn (chấp nhận hoặc từ chối)")
    public ResponseEntity<Map<String, Object>> respondFriendRequest(
            @RequestHeader("Authorization") String authorization,
            @RequestBody FriendRespondDto req
    ) {
        AuthenticatedUser actor = identityService.requireUser(authorization);
        req.setCurrentUserId(actor.id());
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
            @RequestHeader("Authorization") String authorization
    ) {
        AuthenticatedUser actor = identityService.requireUser(authorization);
        friendshipService.removeFriend(actor.id(), friendId);
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        res.put("message", "Đã hủy kết bạn");
        return ResponseEntity.ok(res);
    }
}

