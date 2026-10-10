package com.englishsmart.notification.controller;

import com.englishsmart.notification.dto.request.CreateNotificationRequest;
import com.englishsmart.notification.dto.request.SendEmailRequest;
import com.englishsmart.notification.dto.response.ApiResponse;
import com.englishsmart.notification.dto.response.NotificationResponse;
import com.englishsmart.notification.service.EmailService;
import com.englishsmart.notification.service.NotificationService;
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
@RequestMapping({"/api/v1/notifications", "/notifications", "/api/notification", "/notification"})
@RequiredArgsConstructor
@Tag(name = "Notification APIs", description = "Quản lý thông báo in-app, chuông thông báo và gửi email")
public class NotificationController {

    private final NotificationService notificationService;
    private final EmailService emailService;

    @GetMapping
    @Operation(summary = "Lấy danh sách thông báo của người dùng / giáo viên (Phân trang, lọc chưa đọc)")
    public ResponseEntity<ApiResponse> getNotifications(
            @RequestParam(name = "userId") Long userId,
            @RequestParam(name = "unreadOnly", required = false, defaultValue = "false") Boolean unreadOnly,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size
    ) {
        Pageable pageable = PageRequest.of(page, size);
        Page<NotificationResponse> result = notificationService.getNotifications(userId, unreadOnly, pageable);

        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách thông báo thành công")
                .data(result)
                .build());
    }

    @GetMapping("/unread-count")
    @Operation(summary = "Đếm số lượng thông báo chưa đọc (Dành cho icon chuông thông báo)")
    public ResponseEntity<ApiResponse> getUnreadCount(@RequestParam(name = "userId") Long userId) {
        long count = notificationService.getUnreadCount(userId);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy số lượng thông báo chưa đọc thành công")
                .data(count)
                .build());
    }

    @PatchMapping("/{id}/read")
    @Operation(summary = "Đánh dấu 1 thông báo là đã đọc")
    public ResponseEntity<ApiResponse> markAsRead(
            @PathVariable Long id,
            @RequestParam(name = "userId") Long userId
    ) {
        NotificationResponse res = notificationService.markAsRead(id, userId);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Đã đánh dấu thông báo là đã đọc")
                .data(res)
                .build());
    }

    @PatchMapping("/read-all")
    @Operation(summary = "Đánh dấu tất cả thông báo của người dùng là đã đọc")
    public ResponseEntity<ApiResponse> markAllAsRead(@RequestParam(name = "userId") Long userId) {
        int updatedCount = notificationService.markAllAsRead(userId);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Đã đánh dấu toàn bộ thông báo là đã đọc")
                .data(updatedCount)
                .build());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Xóa thông báo")
    public ResponseEntity<ApiResponse> deleteNotification(
            @PathVariable Long id,
            @RequestParam(name = "userId") Long userId
    ) {
        notificationService.deleteNotification(id, userId);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Đã xóa thông báo thành công")
                .build());
    }

    @PostMapping
    @Operation(summary = "Tạo và gửi thông báo mới tới người dùng (In-App / Email / Push)")
    public ResponseEntity<ApiResponse> createNotification(@RequestBody CreateNotificationRequest request) {
        NotificationResponse res = notificationService.createNotification(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.builder()
                .status(HttpStatus.CREATED.value())
                .message("Đã tạo và gửi thông báo thành công")
                .data(res)
                .build());
    }

    @PostMapping("/email")
    @Operation(summary = "Gửi email trực tiếp qua template (Hóa đơn, nhắc bài tập, chào mừng)")
    public ResponseEntity<ApiResponse> sendEmail(@RequestBody SendEmailRequest request) {
        emailService.sendEmail(request);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Yêu cầu gửi email đã được tiếp nhận và xử lý ngầm")
                .build());
    }
}
