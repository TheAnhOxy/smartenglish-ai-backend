package com.englishsmart.notification.controller;

import com.englishsmart.notification.dto.request.LogActivityRequest;
import com.englishsmart.notification.dto.response.ActivityLogResponse;
import com.englishsmart.notification.dto.response.ApiResponse;
import com.englishsmart.notification.service.ActivityLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping({"/api/v1/notifications/activities", "/notifications/activities", "/api/notification/activities", "/notification/activities"})
@RequiredArgsConstructor
@Tag(name = "Activity Log APIs", description = "Quản lý và ghi nhận lịch sử hoạt động của người dùng")
public class ActivityLogController {

    private final ActivityLogService activityLogService;

    @GetMapping
    @Operation(summary = "Lấy lịch sử hoạt động của người dùng (Phân trang)")
    public ResponseEntity<ApiResponse> getUserActivities(
            @RequestParam(name = "userId") Long userId,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size
    ) {
        Pageable pageable = PageRequest.of(page, size);
        Page<ActivityLogResponse> result = activityLogService.getUserActivities(userId, pageable);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy lịch sử hoạt động thành công")
                .data(result)
                .build());
    }

    @PostMapping
    @Operation(summary = "Ghi nhận một hoạt động thành công (Đăng nhập, làm bài, thanh toán...)")
    public ResponseEntity<ApiResponse> logActivity(@RequestBody LogActivityRequest request) {
        ActivityLogResponse res = activityLogService.logActivity(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.builder()
                .status(HttpStatus.CREATED.value())
                .message("Đã ghi nhận lịch sử hoạt động thành công")
                .data(res)
                .build());
    }
}
