package com.englishsmart.notification.controller;

import com.englishsmart.notification.dto.request.CreateScheduleRequest;
import com.englishsmart.notification.dto.response.ApiResponse;
import com.englishsmart.notification.dto.response.ScheduledNotificationResponse;
import com.englishsmart.notification.security.AuthenticatedUser;
import com.englishsmart.notification.security.JwtIdentityService;
import com.englishsmart.notification.service.ScheduleNotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping({"/api/v1/notifications/schedules", "/notifications/schedules", "/api/notification/schedules", "/notification/schedules"})
@RequiredArgsConstructor
@Tag(name = "Schedule Notification APIs", description = "Lên lịch hẹn thông báo, nhắc nhở theo lịch cho giáo viên & học viên")
public class ScheduleNotificationController {

    private final ScheduleNotificationService scheduleService;
    private final JwtIdentityService jwtIdentityService;

    @GetMapping
    @Operation(summary = "Lấy danh sách lịch thông báo đã đặt của người dùng / giáo viên")
    public ResponseEntity<ApiResponse> getSchedules(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestParam(name = "creatorId", required = false) Long creatorId,
            @RequestParam(name = "status", required = false) String status
    ) {
        AuthenticatedUser currentUser = jwtIdentityService.requireRoles(authorization, "ADMIN", "TEACHER");
        Long targetCreatorId = resolveCreatorId(currentUser, creatorId);

        List<ScheduledNotificationResponse> list = scheduleService.getSchedules(targetCreatorId, status);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách lịch thông báo thành công")
                .data(list)
                .build());
    }

    @PostMapping
    @Operation(summary = "Tạo lịch hẹn thông báo mới (Đặt thông báo trong lịch)")
    public ResponseEntity<ApiResponse> createSchedule(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestBody CreateScheduleRequest request
    ) {
        AuthenticatedUser currentUser = jwtIdentityService.requireRoles(authorization, "ADMIN", "TEACHER");

        if (request.getTitle() == null || request.getTitle().trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tiêu đề không được để trống");
        }
        if (request.getContent() == null || request.getContent().trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nội dung không được để trống");
        }

        // Luôn gán creatorId là người dùng đăng nhập (trừ khi ADMIN chỉ định)
        if (!"ADMIN".equalsIgnoreCase(currentUser.role()) || request.getCreatorId() == null) {
            request.setCreatorId(currentUser.id());
        }

        ScheduledNotificationResponse res = scheduleService.createSchedule(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.builder()
                .status(HttpStatus.CREATED.value())
                .message("Đã đặt lịch thông báo thành công")
                .data(res)
                .build());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Hủy lịch hẹn thông báo")
    public ResponseEntity<ApiResponse> cancelSchedule(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable Long id,
            @RequestParam(name = "creatorId", required = false) Long creatorId
    ) {
        AuthenticatedUser currentUser = jwtIdentityService.requireRoles(authorization, "ADMIN", "TEACHER");
        Long targetCreatorId = resolveCreatorId(currentUser, creatorId);

        ScheduledNotificationResponse res = scheduleService.cancelSchedule(id, targetCreatorId);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Đã hủy lịch thông báo thành công")
                .data(res)
                .build());
    }

    private Long resolveCreatorId(AuthenticatedUser currentUser, Long requestedCreatorId) {
        if (requestedCreatorId == null) {
            return currentUser.id();
        }
        if (requestedCreatorId.equals(currentUser.id())) {
            return currentUser.id();
        }
        if ("ADMIN".equalsIgnoreCase(currentUser.role())) {
            return requestedCreatorId;
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Bạn không có quyền xem/sửa lịch thông báo của người khác");
    }
}
