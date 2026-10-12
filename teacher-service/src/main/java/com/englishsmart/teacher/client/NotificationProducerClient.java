package com.englishsmart.teacher.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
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

    public void sendHomeworkAssigned(Long studentId, String assignmentTitle, String className, String teacherName, OffsetDateTime dueDate) {
        String dueStr = dueDate != null ? dueDate.format(DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy")) : "Không có hạn chót";
        Map<String, Object> payload = new HashMap<>();
        payload.put("assignmentTitle", assignmentTitle != null ? assignmentTitle : "Bài tập mới");
        payload.put("className", className != null ? className : "Lớp học");
        payload.put("teacherName", teacherName != null ? teacherName : "Giáo viên");
        payload.put("dueDate", dueStr);

        Map<String, Object> intent = new HashMap<>();
        intent.put("eventId", "evt-hw-" + studentId + "-" + System.currentTimeMillis() + "-" + (int)(Math.random() * 1000));
        intent.put("producer", "TEACHER");
        intent.put("notificationType", "HOMEWORK_ASSIGNED");
        intent.put("recipientId", studentId);
        intent.put("templateKey", "homework_assigned");
        intent.put("title", "Bài tập mới: " + assignmentTitle);
        intent.put("body", "Giáo viên " + teacherName + " vừa giao bài tập " + assignmentTitle + " cho lớp " + className + ". Hạn nộp: " + dueStr);
        intent.put("payload", payload);
        intent.put("targetLink", "/assignments");
        intent.put("channels", List.of("IN_APP", "WEB", "PUSH"));
        intent.put("priority", "HIGH");
        intent.put("isMandatory", false);

        dispatchAsync(intent);
    }

    public void sendTeacherFeedback(Long studentId, String assignmentTitle, String teacherName, BigDecimal score, String feedback) {
        String scoreStr = score != null ? score.stripTrailingZeros().toPlainString() : "Đã chấm";
        Map<String, Object> payload = new HashMap<>();
        payload.put("assignmentTitle", assignmentTitle != null ? assignmentTitle : "Bài tập");
        payload.put("teacherName", teacherName != null ? teacherName : "Giáo viên");
        payload.put("score", scoreStr);
        payload.put("feedback", feedback != null ? feedback : "");

        Map<String, Object> intent = new HashMap<>();
        intent.put("eventId", "evt-feedback-" + studentId + "-" + System.currentTimeMillis());
        intent.put("producer", "TEACHER");
        intent.put("notificationType", "TEACHER_FEEDBACK");
        intent.put("recipientId", studentId);
        intent.put("templateKey", "teacher_feedback");
        intent.put("title", "Giáo viên đã nhận xét bài nộp của bạn: " + assignmentTitle);
        intent.put("body", "Giáo viên " + teacherName + " đã chấm điểm bài tập " + assignmentTitle + ": " + scoreStr + "/100. Hãy mở xem nhận xét!");
        intent.put("payload", payload);
        intent.put("targetLink", "/assignments");
        intent.put("channels", List.of("IN_APP", "WEB", "PUSH"));
        intent.put("priority", "HIGH");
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
                            log.info("Teacher -> NotificationService dispatch thành công: eventId={}, status={}",
                                    intent.get("eventId"), res.statusCode());
                        } else {
                            log.warn("Teacher -> NotificationService dispatch thất bại: eventId={}, code={}, body={}",
                                    intent.get("eventId"), res.statusCode(), res.body());
                        }
                    })
                    .exceptionally(ex -> {
                        log.warn("Teacher -> NotificationService kết nối không thành công (async fallback): {}", ex.getMessage());
                        return null;
                    });
        } catch (Exception e) {
            log.warn("Lỗi chuẩn bị notification intent trong teacher-service: {}", e.getMessage());
        }
    }
}
