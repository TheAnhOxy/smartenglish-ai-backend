package com.englishsmart.payment.client;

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
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class AuthServiceClient {

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    @Value("${app.services.auth.url:${AUTH_SERVICE_URL:http://smartenglish-auth-service:8081}}")
    private String authServiceUrl;

    @Value("${app.internal.secret:SmartEnglishInternalSecretKey2026}")
    private String internalSecret;

    /**
     * Đồng bộ gói tài khoản và thời hạn sang auth-service để cập nhật bảng auth.users
     * @param userId ID người dùng
     * @param planEnum Tên enum gói (FREE, PREMIUM_MONTHLY, PREMIUM_YEARLY, LIFETIME, TEACHER_PRO, SCHOOL_CENTER)
     * @param planExpiresAt Thời điểm hết hạn gói
     */
    public boolean updateUserPlan(Long userId, String planEnum, OffsetDateTime planExpiresAt) {
        if (userId == null || planEnum == null) {
            return false;
        }

        Map<String, Object> payload = new HashMap<>();
        payload.put("plan", planEnum.trim().toUpperCase());
        if (planExpiresAt != null) {
            payload.put("planExpiresAt", planExpiresAt.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME));
        }

        String primaryUrl = (authServiceUrl != null ? authServiceUrl : "http://smartenglish-auth-service:8081") + "/admin/users/" + userId;
        String fallbackUrl = "http://localhost:8081/admin/users/" + userId;

        boolean success = sendPatch(primaryUrl, payload);
        if (!success && !primaryUrl.startsWith("http://localhost")) {
            success = sendPatch(fallbackUrl, payload);
        }

        if (success) {
            log.info("[AuthServiceClient] Đồng bộ thành công Plan {} (hết hạn: {}) cho user ID: {} tại auth-service",
                    planEnum, planExpiresAt, userId);
        } else {
            log.warn("[AuthServiceClient] Thất bại khi đồng bộ Plan {} cho user ID: {} tại auth-service",
                    planEnum, userId);
        }
        return success;
    }

    private boolean sendPatch(String url, Map<String, Object> payload) {
        try {
            String json = objectMapper.writeValueAsString(payload);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(5))
                    .header("Content-Type", "application/json")
                    .header("X-Internal-Service", internalSecret)
                    .method("PATCH", HttpRequest.BodyPublishers.ofString(json))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            return response.statusCode() >= 200 && response.statusCode() < 300;
        } catch (Exception e) {
            log.warn("[AuthServiceClient] Lỗi kết nối auth-service tại {}: {}", url, e.getMessage());
            return false;
        }
    }
}

