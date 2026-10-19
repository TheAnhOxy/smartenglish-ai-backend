package com.englishsmart.social.client;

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

    @Value("${app.services.notification.url:${APP_SERVICES_NOTIFICATION_URL:http://smartenglish-notification-service:8086}}")
    private String notificationServiceUrl;

    @Value("${app.internal.secret:SmartEnglishInternalSecretKey2026}")
    private String internalSecret;

    public void sendFriendRequest(Long recipientId, String requesterName) {
        String name = requesterName != null && !requesterName.isBlank() ? requesterName : "Một người dùng";
        Map<String, Object> payload = new HashMap<>();
        payload.put("requesterName", name);

        Map<String, Object> intent = new HashMap<>();
        intent.put("eventId", "evt-freq-" + recipientId + "-" + System.currentTimeMillis());
        intent.put("producer", "SOCIAL");
        intent.put("notificationType", "FRIEND_REQUEST_RECEIVED");
        intent.put("recipientId", recipientId);
        intent.put("templateKey", "friend_request");
        intent.put("title", name + " đã gửi lời mời kết bạn 🤝");
        intent.put("body", name + " muốn kết nối và cùng học tiếng Anh với bạn trên SmartEnglish.");
        intent.put("payload", payload);
        intent.put("targetLink", "/social/friends");
        intent.put("channels", List.of("IN_APP", "WEB", "PUSH"));
        intent.put("priority", "NORMAL");
        intent.put("isMandatory", false);

        dispatchAsync(intent);
    }

    public void sendFriendAccepted(Long requesterId, String friendName) {
        String name = friendName != null && !friendName.isBlank() ? friendName : "Người bạn";
        Map<String, Object> payload = new HashMap<>();
        payload.put("friendName", name);

        Map<String, Object> intent = new HashMap<>();
        intent.put("eventId", "evt-facc-" + requesterId + "-" + System.currentTimeMillis());
        intent.put("producer", "SOCIAL");
        intent.put("notificationType", "FRIEND_ACCEPTED");
        intent.put("recipientId", requesterId);
        intent.put("templateKey", "friend_accepted");
        intent.put("title", name + " đã chấp nhận lời mời kết bạn 💬");
        intent.put("body", "Hai bạn đã là bạn bè trên SmartEnglish! Hãy nhắn tin và cùng học nhé.");
        intent.put("payload", payload);
        intent.put("targetLink", "/social/chat");
        intent.put("channels", List.of("IN_APP", "WEB", "PUSH"));
        intent.put("priority", "NORMAL");
        intent.put("isMandatory", false);

        dispatchAsync(intent);
    }

    public void sendChatMessage(Long recipientId, String senderName, String messagePreview, String conversationId) {
        String name = senderName != null && !senderName.isBlank() ? senderName : "Tin nhắn";
        String preview = messagePreview != null && !messagePreview.isBlank() ? messagePreview : "Đã gửi một tin nhắn";
        Map<String, Object> payload = new HashMap<>();
        payload.put("senderName", name);
        payload.put("messagePreview", preview);
        payload.put("conversationId", conversationId);

        Map<String, Object> intent = new HashMap<>();
        intent.put("eventId", "evt-chat-" + recipientId + "-" + System.currentTimeMillis() + "-" + (int)(Math.random() * 1000));
        intent.put("producer", "SOCIAL");
        intent.put("notificationType", "CHAT_MESSAGE");
        intent.put("recipientId", recipientId);
        intent.put("templateKey", "chat_message");
        intent.put("title", "Tin nhắn mới từ " + name + " 💬");
        intent.put("body", name + ": " + preview);
        intent.put("payload", payload);
        intent.put("targetLink", "/social/chat?conversationId=" + conversationId);
        intent.put("channels", List.of("IN_APP", "WEB", "PUSH"));
        intent.put("priority", "HIGH");
        intent.put("isMandatory", false);

        dispatchAsync(intent);
    }

    /**
     * Bắn thông báo và gửi email cảnh cáo vi phạm tới người dùng bị báo cáo (WARN_USER)
     */
    public void sendViolationWarning(Long recipientId, String recipientEmail, String violationReason, String adminNote, String reportId) {
        String reason = (violationReason != null && !violationReason.isBlank()) ? violationReason : "Vi phạm tiêu chuẩn cộng đồng";
        String note = (adminNote != null && !adminNote.isBlank()) ? adminNote : "Vui lòng tuân thủ quy tắc ứng xử để giữ gìn môi trường học tập lành mạnh.";
        String body = "Bạn nhận được cảnh cáo từ Quản trị viên do vi phạm: " + reason + ". Chi tiết: " + note;

        Map<String, Object> payload = new HashMap<>();
        payload.put("violationReason", reason);
        payload.put("adminNote", note);
        payload.put("reportId", reportId);
        if (recipientEmail != null && !recipientEmail.isBlank()) {
            payload.put("recipientEmail", recipientEmail);
            payload.put("userEmail", recipientEmail);
            payload.put("email", recipientEmail);
        }

        Map<String, Object> intent = new HashMap<>();
        intent.put("eventId", "evt-warn-" + recipientId + "-" + System.currentTimeMillis());
        intent.put("producer", "SOCIAL");
        intent.put("notificationType", "COMMUNITY_VIOLATION_WARNING");
        intent.put("recipientId", recipientId);
        if (recipientEmail != null && !recipientEmail.isBlank()) {
            intent.put("recipientEmail", recipientEmail);
        }
        intent.put("templateKey", "violation_warning");
        intent.put("title", "Cảnh báo vi phạm tiêu chuẩn cộng đồng SmartEnglish ⚠️");
        intent.put("body", body);
        intent.put("payload", payload);
        intent.put("targetLink", "/app/cong-dong");
        intent.put("channels", List.of("IN_APP", "WEB", "PUSH", "EMAIL"));
        intent.put("priority", "HIGH");
        intent.put("isMandatory", true);

        dispatchAsync(intent);
    }

    /**
     * Bắn thông báo và gửi email thông báo khóa tài khoản do vi phạm nghiêm trọng (BAN_USER)
     */
    public void sendAccountBanned(Long recipientId, String recipientEmail, String violationReason, String adminNote, String reportId) {
        String reason = (violationReason != null && !violationReason.isBlank()) ? violationReason : "Hành vi vi phạm nghiêm trọng quy chuẩn hệ thống";
        String note = (adminNote != null && !adminNote.isBlank()) ? adminNote : "Tài khoản của bạn đã bị khóa đăng nhập.";
        String body = "Tài khoản của bạn đã bị khóa bởi Quản trị viên do vi phạm: " + reason + ". Chi tiết: " + note + ". Mọi khiếu nại xin gửi về support@smartenglish.vn.";

        Map<String, Object> payload = new HashMap<>();
        payload.put("violationReason", reason);
        payload.put("adminNote", note);
        payload.put("reportId", reportId);
        if (recipientEmail != null && !recipientEmail.isBlank()) {
            payload.put("recipientEmail", recipientEmail);
            payload.put("userEmail", recipientEmail);
            payload.put("email", recipientEmail);
        }

        Map<String, Object> intent = new HashMap<>();
        intent.put("eventId", "evt-ban-" + recipientId + "-" + System.currentTimeMillis());
        intent.put("producer", "SOCIAL");
        intent.put("notificationType", "ACCOUNT_LOCKED_VIOLATION");
        intent.put("recipientId", recipientId);
        if (recipientEmail != null && !recipientEmail.isBlank()) {
            intent.put("recipientEmail", recipientEmail);
        }
        intent.put("templateKey", "account_banned");
        intent.put("title", "Thông báo khóa tài khoản do vi phạm tiêu chuẩn SmartEnglish 🚫");
        intent.put("body", body);
        intent.put("payload", payload);
        intent.put("targetLink", "/support");
        intent.put("channels", List.of("IN_APP", "WEB", "PUSH", "EMAIL"));
        intent.put("priority", "CRITICAL");
        intent.put("isMandatory", true);

        dispatchAsync(intent);
    }

    private void dispatchAsync(Map<String, Object> intent) {
        try {
            String json = objectMapper.writeValueAsString(intent);
            String primaryUrl = notificationServiceUrl + "/api/v1/notifications/intent";
            String fallbackUrl = "http://localhost:8086/api/v1/notifications/intent";

            sendHttpRequest(primaryUrl, json, intent, () -> {
                if (!primaryUrl.startsWith("http://localhost")) {
                    log.info("Social -> NotificationService thử lại với fallback URL: {}", fallbackUrl);
                    sendHttpRequest(fallbackUrl, json, intent, null);
                }
            });
        } catch (Exception e) {
            log.warn("Lỗi chuẩn bị notification intent trong social-service: {}", e.getMessage());
        }
    }

    private void sendHttpRequest(String url, String json, Map<String, Object> intent, Runnable onFailureFallback) {
        try {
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
                            log.info("Social -> NotificationService dispatch thành công: eventId={}, status={}",
                                    intent.get("eventId"), res.statusCode());
                        } else {
                            log.warn("Social -> NotificationService dispatch thất bại: eventId={}, code={}, body={}",
                                    intent.get("eventId"), res.statusCode(), res.body());
                            if (onFailureFallback != null) {
                                onFailureFallback.run();
                            }
                        }
                    })
                    .exceptionally(ex -> {
                        log.warn("Social -> NotificationService kết nối không thành công tới {}: {}", url, ex.getMessage());
                        if (onFailureFallback != null) {
                            onFailureFallback.run();
                        }
                        return null;
                    });
        } catch (Exception e) {
            log.warn("Lỗi gửi HTTP request tới NotificationService ({}): {}", url, e.getMessage());
            if (onFailureFallback != null) {
                onFailureFallback.run();
            }
        }
    }
}
