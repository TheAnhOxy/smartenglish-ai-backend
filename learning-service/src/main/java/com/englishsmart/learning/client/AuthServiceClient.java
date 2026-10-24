package com.englishsmart.learning.client;

import com.englishsmart.learning.client.dto.ClientApiResponse;
import com.fasterxml.jackson.databind.JsonNode;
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
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class AuthServiceClient {

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .build();

    @Value("${app.services.auth-service.url:${AUTH_SERVICE_URL:http://localhost:8081}}")
    private String authServiceUrl;

    @Value("${app.internal.secret}")
    private String internalSecret;

    /**
     * Lấy thông tin profile người dùng từ auth-service.
     */
    public ClientApiResponse<Map<String, Object>> getUserProfile(Long userId) {
        if (userId == null) {
            return null;
        }

        String primaryUrl = authServiceUrl + "/admin/users/" + userId;
        String fallbackUrl = "http://localhost:8081/admin/users/" + userId;

        Map<String, Object> data = fetchUserProfile(primaryUrl);
        if (data == null && !primaryUrl.startsWith("http://localhost")) {
            data = fetchUserProfile(fallbackUrl);
        }

        if (data == null) {
            return null;
        }

        ClientApiResponse<Map<String, Object>> response = new ClientApiResponse<>();
        response.setStatus(200);
        response.setMessage("OK");
        response.setData(data);
        return response;
    }

    private Map<String, Object> fetchUserProfile(String url) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(3))
                    .header("Content-Type", "application/json")
                    .header("X-Internal-Service", internalSecret)
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                JsonNode root = objectMapper.readTree(response.body());
                JsonNode dataNode = root.has("data") ? root.get("data") : root;
                @SuppressWarnings("unchecked")
                Map<String, Object> profile = objectMapper.convertValue(dataNode, Map.class);
                return profile;
            }
        } catch (Exception e) {
            log.debug("[AuthServiceClient] Không thể lấy profile từ {}: {}", url, e.getMessage());
        }
        return null;
    }

    /**
     * Cập nhật CEFR level và mục tiêu học tập của người dùng.
     */
    public boolean updateUserCefrLevel(Long userId, String cefrLevel, String recommendedGoal) {
        if (userId == null || cefrLevel == null || cefrLevel.isBlank()) {
            return false;
        }

        String primaryUrl = authServiceUrl + "/admin/users/" + userId;
        String fallbackUrl = "http://localhost:8081/admin/users/" + userId;

        Map<String, Object> payload = Map.of(
                "cefrLevel", cefrLevel,
                "targetGoal", recommendedGoal != null && !recommendedGoal.isBlank() ? recommendedGoal : "B2 Vantage"
        );

        boolean updated = sendPatchUpdate(primaryUrl, payload);
        if (!updated && !primaryUrl.startsWith("http://localhost")) {
            updated = sendPatchUpdate(fallbackUrl, payload);
        }

        if (updated) {
            log.info("[AuthServiceClient] Đã cập nhật CEFR level {} cho user ID: {} tại auth-service", cefrLevel, userId);
        } else {
            log.warn("[AuthServiceClient] Không thể cập nhật CEFR level tại auth-service cho user ID: {}", userId);
        }
        return updated;
    }

    private boolean sendPatchUpdate(String url, Map<String, Object> payload) {
        try {
            String bodyJson = objectMapper.writeValueAsString(payload);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(3))
                    .header("Content-Type", "application/json")
                    .header("X-Internal-Service", internalSecret)
                    .method("PATCH", HttpRequest.BodyPublishers.ofString(bodyJson))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            return response.statusCode() >= 200 && response.statusCode() < 300;
        } catch (Exception e) {
            log.warn("[AuthServiceClient] Lỗi kết nối khi cập nhật user profile tại URL {}: {}", url, e.getMessage());
            return false;
        }
    }
}
