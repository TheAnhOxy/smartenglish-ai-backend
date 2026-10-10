package com.englishsmart.social.controller;

import com.englishsmart.social.service.PresenceService;
import com.englishsmart.social.security.JwtIdentityService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.security.Principal;

@RestController
@RequestMapping("/social/presence")
@RequiredArgsConstructor
@Tag(name = "Presence & Online Status", description = "API quản lý trạng thái online/offline thời gian thực")
public class PresenceController {

    private final PresenceService presenceService;
    private final JwtIdentityService identityService;

    @PostMapping("/heartbeat")
    @Operation(summary = "Gửi tín hiệu duy trì trạng thái online (Heartbeat)")
    public ResponseEntity<Map<String, Object>> heartbeat(
            @RequestHeader("Authorization") String authorization,
            @RequestParam(required = false) Long userId) {
        userId = identityService.requireUser(authorization).id();
        presenceService.heartbeat(userId);
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        res.put("userId", userId);
        res.put("online", true);
        res.put("onlineUserIds", presenceService.getOnlineUserIds());
        return ResponseEntity.ok(res);
    }

    @PostMapping("/offline")
    @Operation(summary = "Khai báo người dùng vừa offline (khi đăng xuất hoặc đóng app)")
    public ResponseEntity<Map<String, Object>> setOffline(
            @RequestHeader("Authorization") String authorization,
            @RequestParam(required = false) Long userId) {
        userId = identityService.requireUser(authorization).id();
        presenceService.setOffline(userId);
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        res.put("userId", userId);
        res.put("online", false);
        return ResponseEntity.ok(res);
    }

    @GetMapping({"/online-users", "/online"})
    @Operation(summary = "Lấy danh sách ID các người dùng đang online")
    public ResponseEntity<Map<String, Object>> getOnlineUsers(
            @RequestHeader("Authorization") String authorization) {
        identityService.requireUser(authorization);
        Set<Long> onlineIds = presenceService.getOnlineUserIds();
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        res.put("data", onlineIds);
        return ResponseEntity.ok(res);
    }

    @GetMapping("/status")
    @Operation(summary = "Kiểm tra xem một người dùng có đang online hay không")
    public ResponseEntity<Map<String, Object>> getUserStatus(
            @RequestHeader("Authorization") String authorization,
            @RequestParam Long userId) {
        identityService.requireUser(authorization);
        boolean isOnline = presenceService.isUserOnline(userId);
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        res.put("userId", userId);
        res.put("online", isOnline);
        return ResponseEntity.ok(res);
    }

    // Cho phép client gửi heartbeat trực tiếp qua WebSocket STOMP: destination /app/presence.heartbeat
    @MessageMapping("/presence.heartbeat")
    public void handleWsHeartbeat(Principal principal) {
        if (principal != null) {
            presenceService.heartbeat(Long.valueOf(principal.getName()));
        }
    }
}
