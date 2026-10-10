package com.englishsmart.notification.controller;

import com.englishsmart.notification.dto.request.CreateScheduleRequest;
import com.englishsmart.notification.dto.response.ApiResponse;
import com.englishsmart.notification.dto.response.ScheduledNotificationResponse;
import com.englishsmart.notification.service.ScheduleNotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping({"/api/v1/notifications/schedules", "/notifications/schedules", "/api/notification/schedules", "/notification/schedules"})
@RequiredArgsConstructor
@Tag(name = "Schedule Notification APIs", description = "Lên lịch hẹn thông báo, nhắc nhở theo lịch cho giáo viên & học viên")
public class ScheduleNotificationController {

    private final ScheduleNotificationService scheduleService;

    @GetMapping
    @Operation(summary = "Lấy danh sách lịch thông báo đã đặt của người dùng / giáo viên")
    public ResponseEntity<ApiResponse> getSchedules(
            @RequestParam(name = "creatorId") Long creatorId,
            @RequestParam(name = "status", required = false) String status
    ) {
        List<ScheduledNotificationResponse> list = scheduleService.getSchedules(creatorId, status);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách lịch thông báo thành công")
                .data(list)
                .build());
    }

    @PostMapping
    @Operation(summary = "Tạo lịch hẹn thông báo mới (Đặt thông báo trong lịch)")
    public ResponseEntity<ApiResponse> createSchedule(@RequestBody CreateScheduleRequest request) {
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
            @PathVariable Long id,
            @RequestParam(name = "creatorId") Long creatorId
    ) {
        ScheduledNotificationResponse res = scheduleService.cancelSchedule(id, creatorId);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Đã hủy lịch thông báo thành công")
                .data(res)
                .build());
    }
}
