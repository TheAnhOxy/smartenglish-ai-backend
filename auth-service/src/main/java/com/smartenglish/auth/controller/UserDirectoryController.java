package com.smartenglish.auth.controller;

import com.smartenglish.auth.dto.response.ApiResponse;
import com.smartenglish.auth.entity.User;
import com.smartenglish.auth.enums.UserRole;
import com.smartenglish.auth.repository.UserRepository;
import com.smartenglish.auth.security.JwtProvider;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Danh bạ người dùng cho trang cộng đồng (gợi ý kết bạn, tạo nhóm chat) dành cho mọi tài khoản đã đăng nhập.
 * Chỉ trả thông tin công khai — không lộ email, số điện thoại, gói dịch vụ.
 */
@RestController
@RequestMapping("/users/directory")
@RequiredArgsConstructor
@Tag(name = "User Directory", description = "Danh bạ công khai cho cộng đồng học tập")
public class UserDirectoryController {

    private static final List<UserRole> VISIBLE_ROLES = List.of(UserRole.STUDENT, UserRole.TEACHER);

    private final UserRepository userRepository;
    private final JwtProvider jwtProvider;

    @Operation(summary = "Danh sách người dùng công khai (học viên, giáo viên) để kết bạn / nhắn tin")
    @GetMapping
    public ResponseEntity<ApiResponse> getDirectory(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestParam(name = "search", required = false) String search,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "50") int size
    ) {
        Long me = jwtProvider.extractUserId(authorization);
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Direction.ASC, "displayName"));
        Page<User> users = (search != null && !search.isBlank())
                ? userRepository.findByIsActiveTrueAndRoleInAndIdNotAndDisplayNameContainingIgnoreCase(VISIBLE_ROLES, me, search.trim(), pageable)
                : userRepository.findByIsActiveTrueAndRoleInAndIdNot(VISIBLE_ROLES, me, pageable);

        List<Map<String, Object>> items = users.getContent().stream().map(u -> {
            Map<String, Object> m = new HashMap<>();
            m.put("id", u.getId());
            m.put("displayName", u.getDisplayName() != null ? u.getDisplayName() : u.getUsername());
            m.put("username", u.getUsername());
            m.put("avatarUrl", u.getAvatarUrl());
            m.put("role", u.getRole() != null ? u.getRole().name() : null);
            return m;
        }).toList();

        Map<String, Object> data = new HashMap<>();
        data.put("items", items);
        data.put("total", users.getTotalElements());
        data.put("page", users.getNumber());
        data.put("size", users.getSize());
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh bạ người dùng thành công")
                .data(data)
                .build());
    }
}
