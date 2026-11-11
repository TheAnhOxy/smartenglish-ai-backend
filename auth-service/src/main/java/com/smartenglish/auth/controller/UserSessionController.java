package com.smartenglish.auth.controller;

import com.smartenglish.auth.dto.response.ApiResponse;
import com.smartenglish.auth.entity.RefreshToken;
import com.smartenglish.auth.repository.RefreshTokenRepository;
import com.smartenglish.auth.security.JwtProvider;
import com.smartenglish.auth.security.SessionRevocationStore;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Quản lý phiên & thiết bị đăng nhập (UC-04): xem các thiết bị đang đăng nhập, đăng xuất từ xa một thiết bị
 * hoặc tất cả thiết bị khác. Phiên bị đăng xuất không làm mới token được nữa và bị Gateway chặn ngay.
 */
@RestController
@RequestMapping("/users/me/sessions")
@RequiredArgsConstructor
@Tag(name = "User Sessions", description = "Phiên và thiết bị đăng nhập của người dùng")
public class UserSessionController {

    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtProvider jwtProvider;
    private final SessionRevocationStore sessionRevocationStore;

    @Operation(summary = "Danh sách thiết bị đang đăng nhập")
    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse> listSessions(@RequestHeader(value = "Authorization", required = false) String authorization) {
        Long userId = jwtProvider.extractUserId(authorization);
        Long currentSid = jwtProvider.extractSessionId(authorization);
        List<Map<String, Object>> items = refreshTokenRepository
                .findByUser_IdAndRevokedAtIsNullAndExpiresAtAfterOrderByLastUsedAtDesc(userId, OffsetDateTime.now())
                .stream().map(t -> toItem(t, currentSid)).toList();
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách phiên đăng nhập thành công")
                .data(items)
                .build());
    }

    @Operation(summary = "Đăng xuất tất cả thiết bị khác thiết bị hiện tại")
    @DeleteMapping("/others")
    @Transactional
    public ResponseEntity<ApiResponse> revokeOtherSessions(@RequestHeader(value = "Authorization", required = false) String authorization) {
        Long userId = jwtProvider.extractUserId(authorization);
        Long currentSid = jwtProvider.extractSessionId(authorization);
        if (currentSid == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Phiên hiện tại chưa hỗ trợ thao tác này, vui lòng đăng nhập lại");
        }
        List<Long> otherIds = refreshTokenRepository
                .findByUser_IdAndRevokedAtIsNullAndExpiresAtAfterOrderByLastUsedAtDesc(userId, OffsetDateTime.now())
                .stream().map(RefreshToken::getId).filter(id -> !id.equals(currentSid)).toList();
        int revoked = refreshTokenRepository.revokeAllForUserExcept(userId, currentSid, OffsetDateTime.now());
        sessionRevocationStore.markRevoked(otherIds);
        Map<String, Object> data = new HashMap<>();
        data.put("revoked", revoked);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Đã đăng xuất " + revoked + " thiết bị khác")
                .data(data)
                .build());
    }

    @Operation(summary = "Đăng xuất một thiết bị")
    @DeleteMapping("/{id:\\d+}")
    @Transactional
    public ResponseEntity<ApiResponse> revokeSession(@RequestHeader(value = "Authorization", required = false) String authorization,
                                                     @PathVariable("id") Long id) {
        Long userId = jwtProvider.extractUserId(authorization);
        RefreshToken token = refreshTokenRepository.findByIdAndUser_Id(id, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy phiên đăng nhập"));
        if (token.getRevokedAt() == null) {
            token.setRevokedAt(OffsetDateTime.now());
            refreshTokenRepository.save(token);
        }
        sessionRevocationStore.markRevoked(List.of(token.getId()));
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Đã đăng xuất thiết bị")
                .build());
    }

    private Map<String, Object> toItem(RefreshToken t, Long currentSid) {
        Map<String, Object> m = new HashMap<>();
        Object name = t.getDeviceInfo() != null ? t.getDeviceInfo().get("name") : null;
        m.put("id", t.getId());
        m.put("deviceName", name);
        m.put("userAgent", t.getUserAgent());
        m.put("ipAddress", t.getIpAddress());
        m.put("createdAt", t.getCreatedAt());
        m.put("lastUsedAt", t.getLastUsedAt());
        m.put("current", currentSid != null && currentSid.equals(t.getId()));
        return m;
    }
}
