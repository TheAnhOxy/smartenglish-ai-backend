package com.smartenglish.auth.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationProducerClient {

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .build();

    @Value("${app.services.notification.url:http://localhost:8086}")
    private String notificationServiceUrl;

    @Value("${app.internal.secret:SmartEnglishInternalSecretKey2026}")
    private String internalSecret;

    public void sendAuthOtp(Long userId, String email, String otpCode) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("email", email);
        payload.put("otp", otpCode);
        payload.put("otpCode", otpCode);

        Map<String, Object> intent = new HashMap<>();
        intent.put("eventId", "evt-otp-" + (userId != null ? userId : System.currentTimeMillis()) + "-" + System.currentTimeMillis());
        intent.put("producer", "AUTH");
        intent.put("notificationType", "AUTH_OTP");
        intent.put("recipientId", userId != null ? userId : 0L);
        intent.put("templateKey", "auth_otp");
        intent.put("title", "Mã xác thực SmartEnglish của bạn: " + otpCode);
        intent.put("body", "Mã xác thực OTP của bạn là " + otpCode + ". Mã có hiệu lực trong 5 phút. Vui lòng không chia sẻ mã này với bất kỳ ai.");
        intent.put("payload", payload);
        intent.put("targetLink", "/verify-otp");
        intent.put("channels", List.of("EMAIL"));
        intent.put("priority", "HIGH");
        intent.put("isMandatory", true);

        dispatchAsync(intent);
    }

    public void sendAuthWelcome(Long userId, String email, String fullName) {
        String name = fullName != null && !fullName.isBlank() ? fullName : (email != null ? email.split("@")[0] : "Bạn");
        Map<String, Object> payload = new HashMap<>();
        payload.put("fullName", name);
        payload.put("email", email);

        Map<String, Object> intent = new HashMap<>();
        intent.put("eventId", "evt-welcome-" + userId + "-" + System.currentTimeMillis());
        intent.put("producer", "AUTH");
        intent.put("notificationType", "AUTH_WELCOME");
        intent.put("recipientId", userId);
        intent.put("templateKey", "auth_welcome");
        intent.put("title", "Chào mừng bạn đến với SmartEnglish! 🎉");
        intent.put("body", "Chào mừng " + name + "! Tài khoản của bạn đã sẵn sàng. Hãy bắt đầu hành trình ngay hôm nay!");
        intent.put("payload", payload);
        intent.put("targetLink", "/home");
        intent.put("channels", List.of("IN_APP", "WEB", "PUSH", "EMAIL"));
        intent.put("priority", "HIGH");
        intent.put("isMandatory", false);

        dispatchAsync(intent);
    }

    public void sendTeacherApproved(Long userId, String email, String fullName) {
        String name = fullName != null && !fullName.isBlank() ? fullName : "Giáo viên";
        Map<String, Object> payload = new HashMap<>();
        payload.put("fullName", name);
        payload.put("email", email);

        Map<String, Object> intent = new HashMap<>();
        intent.put("eventId", "evt-teacher-appr-" + userId + "-" + System.currentTimeMillis());
        intent.put("producer", "AUTH");
        intent.put("notificationType", "TEACHER_APPROVED");
        intent.put("recipientId", userId);
        intent.put("templateKey", "teacher_approved");
        intent.put("title", "Chúc mừng! Hồ sơ Giảng viên của bạn đã được phê duyệt ✅");
        intent.put("body", "Ban Quản Trị đã duyệt hồ sơ của bạn. Bạn đã được kích hoạt gói Giáo viên Pro và có thể mở lớp ngay!");
        intent.put("payload", payload);
        intent.put("targetLink", "/teacher/classes");
        intent.put("channels", List.of("IN_APP", "WEB", "PUSH", "EMAIL"));
        intent.put("priority", "HIGH");
        intent.put("isMandatory", true);

        dispatchAsync(intent);
    }

    public void sendTeacherRejected(Long userId, String email, String fullName, String reason) {
        String name = fullName != null && !fullName.isBlank() ? fullName : "Thầy/Cô";
        String note = reason != null && !reason.isBlank() ? reason : "Chưa đủ điều kiện xét duyệt";
        Map<String, Object> payload = new HashMap<>();
        payload.put("fullName", name);
        payload.put("email", email);
        payload.put("reason", note);

        Map<String, Object> intent = new HashMap<>();
        intent.put("eventId", "evt-teacher-rej-" + (userId != null ? userId : System.currentTimeMillis()));
        intent.put("producer", "AUTH");
        intent.put("notificationType", "TEACHER_REJECTED");
        intent.put("recipientId", userId != null ? userId : 0L);
        intent.put("templateKey", "teacher_rejected");
        intent.put("title", "Thông báo kết quả xét duyệt hồ sơ Giảng viên");
        intent.put("body", "Rất tiếc hồ sơ của bạn chưa được duyệt. Lý do: " + note);
        intent.put("payload", payload);
        intent.put("targetLink", "/teacher/register");
        intent.put("channels", List.of("IN_APP", "WEB", "EMAIL"));
        intent.put("priority", "HIGH");
        intent.put("isMandatory", true);

        dispatchAsync(intent);
    }

    private void dispatchAsync(Map<String, Object> intent) {
        try {
            String json = objectMapper.writeValueAsString(intent);
            String url = notificationServiceUrl + "/api/v1/notifications/intent";

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(4))
                    .header("Content-Type", "application/json")
                    .header("X-Internal-Service", internalSecret)
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                    .thenAccept(res -> {
                        if (res.statusCode() >= 200 && res.statusCode() < 300) {
                            log.info("Auth -> NotificationService dispatch thành công: eventId={}, status={}",
                                    intent.get("eventId"), res.statusCode());
                        } else {
                            log.warn("Auth -> NotificationService dispatch thất bại: eventId={}, code={}, body={}",
                                    intent.get("eventId"), res.statusCode(), res.body());
                        }
                    })
                    .exceptionally(ex -> {
                        log.warn("Auth -> NotificationService kết nối không thành công (async fallback): {}", ex.getMessage());
                        return null;
                    });
        } catch (Exception e) {
            log.warn("Lỗi chuẩn bị notification intent trong auth-service: {}", e.getMessage());
        }
    }
}
