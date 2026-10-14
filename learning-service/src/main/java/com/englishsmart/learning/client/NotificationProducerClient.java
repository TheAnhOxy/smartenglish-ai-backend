package com.englishsmart.learning.client;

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

    public void sendStreakWarning(Long userId, int streakDays) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("streakDays", streakDays > 0 ? streakDays : 1);

        Map<String, Object> intent = new HashMap<>();
        intent.put("eventId", "evt-streak-" + userId + "-" + System.currentTimeMillis());
        intent.put("producer", "LEARNING");
        intent.put("notificationType", "STREAK_WARNING");
        intent.put("recipientId", userId);
        intent.put("templateKey", "streak_warning");
        intent.put("title", "Cảnh báo nguy cơ mất chuỗi Streak " + streakDays + " ngày! 🔥");
        intent.put("body", "Chỉ còn vài giờ trước khi chuỗi " + streakDays + " ngày của bạn bị reset! Hãy vào luyện tập 1 bài ngay!");
        intent.put("payload", payload);
        intent.put("targetLink", "/learning");
        intent.put("channels", List.of("IN_APP", "WEB", "PUSH"));
        intent.put("priority", "HIGH");
        intent.put("isMandatory", false);

        dispatchAsync(intent);
    }

    public void sendLevelUp(Long userId, int level, long xpTotal) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("level", level);
        payload.put("xpTotal", xpTotal);

        Map<String, Object> intent = new HashMap<>();
        intent.put("eventId", "evt-lvl-" + userId + "-" + level);
        intent.put("producer", "LEARNING");
        intent.put("notificationType", "LEVEL_UP");
        intent.put("recipientId", userId);
        intent.put("templateKey", "level_up");
        intent.put("title", "Chúc mừng bạn đã thăng cấp Level " + level + "! 🏆");
        intent.put("body", "Thành tích xuất sắc! Bạn vừa đạt " + xpTotal + " XP và mở khóa Level " + level + ". Giữ vững phong độ nhé!");
        intent.put("payload", payload);
        intent.put("targetLink", "/profile");
        intent.put("channels", List.of("IN_APP", "WEB", "PUSH"));
        intent.put("priority", "NORMAL");
        intent.put("isMandatory", false);

        dispatchAsync(intent);
    }

    public void sendDailyGoalAchieved(Long userId, int dailyGoalXp) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("dailyGoalXp", dailyGoalXp);

        Map<String, Object> intent = new HashMap<>();
        intent.put("eventId", "evt-goal-" + userId + "-" + System.currentTimeMillis());
        intent.put("producer", "LEARNING");
        intent.put("notificationType", "DAILY_GOAL_ACHIEVED");
        intent.put("recipientId", userId);
        intent.put("templateKey", "daily_goal_achieved");
        intent.put("title", "Mục tiêu học tập hôm nay đã hoàn thành! 🎯");
        intent.put("body", "Tuyệt vời! Bạn đã tích lũy đủ " + dailyGoalXp + " XP mục tiêu hôm nay. Hãy tự hào về nỗ lực của mình!");
        intent.put("payload", payload);
        intent.put("targetLink", "/learning");
        intent.put("channels", List.of("IN_APP", "WEB", "PUSH"));
        intent.put("priority", "NORMAL");
        intent.put("isMandatory", false);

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
                            log.info("Learning -> NotificationService dispatch thành công: eventId={}, status={}",
                                    intent.get("eventId"), res.statusCode());
                        } else {
                            log.warn("Learning -> NotificationService dispatch thất bại: eventId={}, code={}, body={}",
                                    intent.get("eventId"), res.statusCode(), res.body());
                        }
                    })
                    .exceptionally(ex -> {
                        log.warn("Learning -> NotificationService kết nối không thành công (async fallback): {}", ex.getMessage());
                        return null;
                    });
        } catch (Exception e) {
            log.warn("Lỗi chuẩn bị notification intent trong learning-service: {}", e.getMessage());
        }
    }
}
