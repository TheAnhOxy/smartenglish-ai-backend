package com.englishsmart.notification.controller;

import com.englishsmart.notification.dto.request.CreateNotificationRequest;
import com.englishsmart.notification.dto.request.SendEmailRequest;
import com.englishsmart.notification.dto.response.ApiResponse;
import com.englishsmart.notification.dto.response.NotificationResponse;
import com.englishsmart.notification.security.AuthenticatedUser;
import com.englishsmart.notification.security.JwtIdentityService;
import com.englishsmart.notification.service.EmailService;
import com.englishsmart.notification.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.englishsmart.notification.dto.request.CanonicalNotificationIntent;
import com.englishsmart.notification.dto.response.DeliveryAttemptResponse;
import com.englishsmart.notification.dto.response.NotificationTemplateResponse;
import com.englishsmart.notification.service.NotificationCoreService;

import java.util.List;

@RestController
@RequestMapping({"/api/v1/notifications", "/notifications", "/api/notification", "/notification"})
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Notification APIs", description = "Quản lý thông báo in-app, chuông thông báo và gửi email")
public class NotificationController {

    private final NotificationService notificationService;
    private final EmailService emailService;
    private final NotificationCoreService coreService;
    private final JwtIdentityService jwtIdentityService;
    private final com.englishsmart.notification.dispatcher.sse.SseEmitterRegistry sseRegistry;
    private final com.englishsmart.notification.service.PushTokenService pushTokenService;

    @GetMapping
    @Operation(summary = "Lấy danh sách thông báo của người dùng / giáo viên (Phân trang, lọc chưa đọc)")
    public ResponseEntity<ApiResponse> getNotifications(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestParam(name = "userId", required = false) Long userId,
            @RequestParam(name = "unreadOnly", required = false, defaultValue = "false") Boolean unreadOnly,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size
    ) {
        AuthenticatedUser currentUser = jwtIdentityService.requireUser(authorization);

        // Ownership & RBAC check: người dùng chỉ xem thông báo của chính mình trừ khi là ADMIN
        Long targetUserId = resolveTargetUserId(currentUser, userId);

        // Bounded pagination: giới hạn page >= 0, 1 <= size <= 100
        int validPage = Math.max(page, 0);
        int validSize = Math.min(Math.max(size, 1), 100);

        Pageable pageable = PageRequest.of(validPage, validSize);
        Page<NotificationResponse> result = notificationService.getNotifications(targetUserId, unreadOnly, pageable);

        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách thông báo thành công")
                .data(result)
                .build());
    }

    @GetMapping("/unread-count")
    @Operation(summary = "Đếm số lượng thông báo chưa đọc (Dành cho icon chuông thông báo)")
    public ResponseEntity<ApiResponse> getUnreadCount(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestParam(name = "userId", required = false) Long userId
    ) {
        AuthenticatedUser currentUser = jwtIdentityService.requireUser(authorization);
        Long targetUserId = resolveTargetUserId(currentUser, userId);

        long count = notificationService.getUnreadCount(targetUserId);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy số lượng thông báo chưa đọc thành công")
                .data(count)
                .build());
    }

    @PatchMapping("/{id}/read")
    @Operation(summary = "Đánh dấu 1 thông báo là đã đọc")
    public ResponseEntity<ApiResponse> markAsRead(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable Long id,
            @RequestParam(name = "userId", required = false) Long userId
    ) {
        AuthenticatedUser currentUser = jwtIdentityService.requireUser(authorization);
        Long targetUserId = resolveTargetUserId(currentUser, userId);

        NotificationResponse res = notificationService.markAsRead(id, targetUserId);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Đã đánh dấu thông báo là đã đọc")
                .data(res)
                .build());
    }

    @PatchMapping("/read-all")
    @Operation(summary = "Đánh dấu tất cả thông báo của người dùng là đã đọc")
    public ResponseEntity<ApiResponse> markAllAsRead(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestParam(name = "userId", required = false) Long userId
    ) {
        AuthenticatedUser currentUser = jwtIdentityService.requireUser(authorization);
        Long targetUserId = resolveTargetUserId(currentUser, userId);

        int updatedCount = notificationService.markAllAsRead(targetUserId);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Đã đánh dấu toàn bộ thông báo là đã đọc")
                .data(updatedCount)
                .build());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Xóa thông báo")
    public ResponseEntity<ApiResponse> deleteNotification(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable Long id,
            @RequestParam(name = "userId", required = false) Long userId
    ) {
        AuthenticatedUser currentUser = jwtIdentityService.requireUser(authorization);
        Long targetUserId = resolveTargetUserId(currentUser, userId);

        notificationService.deleteNotification(id, targetUserId);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Đã xóa thông báo thành công")
                .build());
    }

    @PostMapping
    @Operation(summary = "Tạo và gửi thông báo mới tới người dùng (In-App / Email / Push)")
    public ResponseEntity<ApiResponse> createNotification(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestBody CreateNotificationRequest request
    ) {
        // Chỉ ADMIN, TEACHER hoặc SYSTEM được tạo thông báo phát tán
        AuthenticatedUser currentUser = jwtIdentityService.requireRoles(authorization, "ADMIN", "TEACHER", "SYSTEM");

        if (request.getTitle() == null || request.getTitle().trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tiêu đề thông báo không được để trống");
        }
        if (request.getContent() == null || request.getContent().trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nội dung thông báo không được để trống");
        }
        if (request.getUserId() == null && (request.getUserIds() == null || request.getUserIds().isEmpty())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ID người nhận không được để trống");
        }

        // Validate targetLink allowlist
        if (request.getTargetLink() != null) {
            String link = request.getTargetLink().trim().toLowerCase();
            if (link.startsWith("javascript:") || link.startsWith("data:") || link.startsWith("vbscript:")) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Đường dẫn targetLink không hợp lệ");
            }
        }

        // Không cho phép giả mạo senderId từ client
        if (!"ADMIN".equalsIgnoreCase(currentUser.role())) {
            request.setSenderId(currentUser.id());
            request.setSenderName(currentUser.displayName());
        }

        if (request.getUserIds() != null && !request.getUserIds().isEmpty()) {
            List<NotificationResponse> list = notificationService.createBulkNotifications(request);
            return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.builder()
                    .status(HttpStatus.CREATED.value())
                    .message("Đã tạo và gửi thông báo thành công tới " + list.size() + " người nhận")
                    .data(list)
                    .build());
        }

        NotificationResponse res = notificationService.createNotification(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.builder()
                .status(HttpStatus.CREATED.value())
                .message("Đã tạo và gửi thông báo thành công")
                .data(res)
                .build());
    }

    @GetMapping("/email/verify")
    @Operation(summary = "Kiểm tra tính tồn tại thực tế của hòm thư Gmail (tránh gửi vào email ảo/fake gây bounce failure)")
    public ResponseEntity<ApiResponse> verifyEmailExistence(@RequestParam String email) {
        boolean deliverable = emailService.isRealDeliverableEmail(email);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message(deliverable ? "Email tồn tại và có thể nhận thư" : "Email không tồn tại hoặc không thể nhận thư")
                .data(java.util.Map.of("email", email, "deliverable", deliverable))
                .build());
    }

    @PostMapping("/email")
    @Operation(summary = "Gửi email trực tiếp qua template (Hóa đơn, nhắc bài tập, chào mừng)")
    public ResponseEntity<ApiResponse> sendEmail(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestHeader(value = "X-Internal-Service", required = false) String internalKey,
            @RequestBody SendEmailRequest request
    ) {
        // Mẫu email mã xác thực (OTP, đặt lại mật khẩu) chỉ do service nội bộ gửi (auth-service tự sinh mã).
        // Người dùng không được tự gửi các mẫu này, tránh bị dùng để gửi thư giả mạo "mã xác thực".
        boolean isOtpTemplate = request != null && request.getTemplateType() != null &&
                ("AUTH_OTP".equalsIgnoreCase(request.getTemplateType()) || "PASSWORD_RESET".equalsIgnoreCase(request.getTemplateType()));

        if (isOtpTemplate) {
            jwtIdentityService.requireUserOrInternalService(authorization, internalKey, "SYSTEM");
        } else {
            jwtIdentityService.requireUserOrInternalService(authorization, internalKey, "ADMIN", "TEACHER", "SYSTEM");
        }

        if (request.getTo() == null || !request.getTo().contains("@")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Địa chỉ email người nhận không hợp lệ");
        }

        emailService.sendEmail(request);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Yêu cầu gửi email đã được tiếp nhận và xử lý ngầm")
                .build());
    }

    @PostMapping("/intent")
    @Operation(summary = "Tiếp nhận Canonical Notification Intent (Chuẩn kiến trúc Fan-out độc lập, Idempotency)")
    public ResponseEntity<ApiResponse> sendCanonicalIntent(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestHeader(value = "X-Internal-Service", required = false) String internalServiceKey,
            @RequestBody @jakarta.validation.Valid CanonicalNotificationIntent intent
    ) {
        AuthenticatedUser currentUser = jwtIdentityService.requireUserOrInternalService(authorization, internalServiceKey, "ADMIN", "TEACHER", "SYSTEM");

        if (intent.getRecipientId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ID người nhận không được để trống");
        }
        if ((intent.getTitle() == null || intent.getTitle().isBlank()) && (intent.getTemplateKey() == null || intent.getTemplateKey().isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Yêu cầu có tiêu đề hoặc templateKey hợp lệ");
        }

        // Tự động gán producer nếu không có
        if (intent.getProducer() == null || intent.getProducer().isBlank()) {
            intent.setProducer(currentUser.role());
        }

        List<DeliveryAttemptResponse> attempts = coreService.processIntent(intent);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.builder()
                .status(HttpStatus.CREATED.value())
                .message("Đã tiếp nhận và phân phối Canonical Notification Intent thành công")
                .data(attempts)
                .build());
    }

    @GetMapping("/deliveries/{eventId}")
    @Operation(summary = "Lấy lịch sử và trạng thái delivery attempts theo eventId")
    public ResponseEntity<ApiResponse> getDeliveryStatuses(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String eventId
    ) {
        jwtIdentityService.requireUser(authorization);
        List<DeliveryAttemptResponse> attempts = coreService.getDeliveryStatuses(eventId);

        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách trạng thái phân phối thành công")
                .data(attempts)
                .build());
    }

    @GetMapping("/templates")
    @Operation(summary = "Lấy danh sách các mẫu thông báo (Templates) đang hoạt động")
    public ResponseEntity<ApiResponse> getTemplates(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization
    ) {
        jwtIdentityService.requireUser(authorization);
        List<NotificationTemplateResponse> templates = coreService.getActiveTemplates();

        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy danh sách mẫu thông báo thành công")
                .data(templates)
                .build());
    }

    public org.springframework.web.servlet.mvc.method.annotation.SseEmitter streamNotifications(
            String authorization,
            String tokenParam
    ) {
        return streamNotifications(authorization, tokenParam, null);
    }

    @GetMapping(value = "/stream", produces = org.springframework.http.MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "Mở kết nối Server-Sent Events (SSE) để nhận thông báo realtime trên trình duyệt")
    public org.springframework.web.servlet.mvc.method.annotation.SseEmitter streamNotifications(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestParam(value = "token", required = false) String tokenParam,
            @RequestParam(value = "userId", required = false) Long queryUserId
    ) {
        String token = (authorization != null && !authorization.isBlank()) ? authorization : tokenParam;

        // Bắt buộc token hợp lệ; danh tính lấy từ JWT. Không tin userId trên query
        // (trước đây chỉ cần ?userId= là nghe được thông báo của người khác).
        AuthenticatedUser currentUser = jwtIdentityService.requireUser(token);
        Long targetUserId = resolveTargetUserId(currentUser, queryUserId);

        return sseRegistry.register(targetUserId);
    }

    @PostMapping("/push-tokens")
    @Operation(summary = "Đăng ký thiết bị Expo Push Token của người dùng")
    public ResponseEntity<ApiResponse> registerPushToken(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestBody @jakarta.validation.Valid com.englishsmart.notification.dto.request.RegisterPushTokenRequest request
    ) {
        AuthenticatedUser currentUser = jwtIdentityService.requireUser(authorization);
        com.englishsmart.notification.entity.PushToken saved = pushTokenService.registerToken(currentUser.id(), request);

        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Đăng ký Expo Push Token thành công")
                .data(saved)
                .build());
    }

    @DeleteMapping("/push-tokens/{token}")
    @Operation(summary = "Hủy đăng ký thiết bị push token (khi logout)")
    public ResponseEntity<ApiResponse> unregisterPushToken(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String token
    ) {
        AuthenticatedUser currentUser = jwtIdentityService.requireUser(authorization);
        pushTokenService.unregisterToken(currentUser.id(), token);

        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Hủy đăng ký thiết bị push thành công")
                .build());
    }

    @GetMapping(value = "/unsubscribe", produces = org.springframework.http.MediaType.TEXT_HTML_VALUE)
    @Operation(summary = "Hủy nhận thông báo qua email (Opt-out link từ footer email)")
    public ResponseEntity<String> unsubscribeEmail(
            @RequestParam(name = "email", required = false) String email,
            @RequestParam(name = "userId", required = false) Long userId
    ) {
        if (userId != null) {
            coreService.updateUserSettings(userId, com.englishsmart.notification.dto.request.UpdateUserSettingsRequest.builder().emailEnabled(false).build());
        }
        String safeEmail = email != null ? email.replace("<", "&lt;").replace(">", "&gt;") : "tài khoản của bạn";

        String html = "<!DOCTYPE html><html><head><meta charset='utf-8'><title>Hủy nhận email thành công</title></head>" +
                "<body style='font-family:-apple-system,BlinkMacSystemFont,\"Segoe UI\",Roboto,sans-serif; background:#f8fafc; display:flex; align-items:center; justify-content:center; height:100vh; margin:0;'>" +
                "<div style='max-width:500px; background:#fff; padding:36px; border-radius:12px; box-shadow:0 4px 6px -1px rgba(0,0,0,0.1); text-align:center;'>" +
                "  <div style='font-size:48px; margin-bottom:16px;'>✅</div>" +
                "  <h2 style='color:#1e293b; margin:0 0 12px 0;'>Hủy nhận thông báo email thành công</h2>" +
                "  <p style='color:#64748b; line-height:1.6;'>Bạn đã hủy đăng ký nhận thông báo email cho <strong>" + safeEmail + "</strong>. Các thông báo quan trọng về bảo mật và biên lai thanh toán vẫn sẽ được gửi theo quy định.</p>" +
                "  <p style='color:#64748b; font-size:13px;'>Bạn có thể bật lại tùy chọn này bất cứ lúc nào trong mục Cài đặt thông báo trên ứng dụng SmartEnglish.</p>" +
                "  <a href='https://smartenglish.vn' style='display:inline-block; margin-top:20px; background:#2563eb; color:#fff; text-decoration:none; padding:10px 24px; border-radius:6px; font-weight:600;'>Về trang chủ</a>" +
                "</div></body></html>";

        return ResponseEntity.ok(html);
    }

    private Long resolveTargetUserId(AuthenticatedUser currentUser, Long requestedUserId) {
        if (requestedUserId == null) {
            return currentUser.id();
        }
        if (requestedUserId.equals(currentUser.id())) {
            return currentUser.id();
        }
        if ("ADMIN".equalsIgnoreCase(currentUser.role())) {
            return requestedUserId;
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Bạn không có quyền truy cập thông báo của người dùng khác");
    }
}
