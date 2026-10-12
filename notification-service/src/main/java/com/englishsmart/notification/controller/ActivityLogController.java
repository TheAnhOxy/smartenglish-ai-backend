package com.englishsmart.notification.controller;

import com.englishsmart.notification.dto.request.LogActivityRequest;
import com.englishsmart.notification.dto.response.ActivityLogResponse;
import com.englishsmart.notification.dto.response.ApiResponse;
import com.englishsmart.notification.security.AuthenticatedUser;
import com.englishsmart.notification.security.JwtIdentityService;
import com.englishsmart.notification.service.ActivityLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping({"/api/v1/notifications/activities", "/notifications/activities", "/api/notification/activities", "/notification/activities"})
@RequiredArgsConstructor
@Tag(name = "Activity Log APIs", description = "Quản lý và ghi nhận lịch sử hoạt động của người dùng")
public class ActivityLogController {

    private final ActivityLogService activityLogService;
    private final JwtIdentityService jwtIdentityService;

    @GetMapping
    @Operation(summary = "Lấy lịch sử hoạt động của người dùng (Phân trang)")
    public ResponseEntity<ApiResponse> getUserActivities(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestParam(name = "userId", required = false) Long userId,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size
    ) {
        AuthenticatedUser currentUser = jwtIdentityService.requireUser(authorization);

        Long targetUserId = currentUser.id();
        if (userId != null && !userId.equals(currentUser.id())) {
            if (!"ADMIN".equalsIgnoreCase(currentUser.role())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Bạn không có quyền xem nhật ký hoạt động của người dùng khác");
            }
            targetUserId = userId;
        }

        int validPage = Math.max(page, 0);
        int validSize = Math.min(Math.max(size, 1), 100);

        Pageable pageable = PageRequest.of(validPage, validSize);
        Page<ActivityLogResponse> result = activityLogService.getUserActivities(targetUserId, pageable);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy lịch sử hoạt động thành công")
                .data(result)
                .build());
    }

    @PostMapping
    @Operation(summary = "Ghi nhận một hoạt động thành công (Đăng nhập, làm bài, thanh toán...)")
    public ResponseEntity<ApiResponse> logActivity(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestBody LogActivityRequest request
    ) {
        AuthenticatedUser currentUser = jwtIdentityService.requireUser(authorization);
        // Bảo vệ không cho giả mạo userId của người khác
        if (!"ADMIN".equalsIgnoreCase(currentUser.role()) || request.getUserId() == null) {
            request.setUserId(currentUser.id());
        }

        ActivityLogResponse res = activityLogService.logActivity(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.builder()
                .status(HttpStatus.CREATED.value())
                .message("Đã ghi nhận lịch sử hoạt động thành công")
                .data(res)
                .build());
    }
}
