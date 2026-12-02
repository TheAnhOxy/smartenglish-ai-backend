package com.englishsmart.content.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tên và email thật của người tạo học liệu, lấy từ auth-service theo id.
 * Không gọi được hoặc tài khoản không tồn tại thì trả null (không tự sinh tên giả).
 */
@Slf4j
@Component
public class AuthUserClient {

    public record UserInfo(Long id, String name, String email) {}

    private static final long CACHE_TTL_MS = 5 * 60 * 1000L;
    private static final String DOCKER_AUTH_URL = "http://smartenglish-auth-service:8081";

    private record Cached(UserInfo info, long expiresAt) {}

    private final Map<Long, Cached> cache = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(2))
            .build();

    @Value("${app.services.auth.url:${AUTH_SERVICE_URL:http://localhost:8081}}")
    private String authServiceUrl;

    @Value("${app.internal.secret:${INTERNAL_SECRET:}}")
    private String internalSecret;

    public UserInfo getUser(Long userId) {
        if (userId == null || userId <= 1L) {
            return null;
        }
        Cached cached = cache.get(userId);
        if (cached != null && cached.expiresAt() > System.currentTimeMillis()) {
            return cached.info();
        }
        UserInfo info = fetch(authServiceUrl + "/admin/users/" + userId);
        if (info == null && !authServiceUrl.contains("smartenglish-auth-service")) {
            info = fetch(DOCKER_AUTH_URL + "/admin/users/" + userId);
        }
        if (info != null) {
            cache.put(userId, new Cached(info, System.currentTimeMillis() + CACHE_TTL_MS));
        }
        return info;
    }

    private UserInfo fetch(String url) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(3))
                    .header("Content-Type", "application/json")
                    .header("X-Internal-Service", internalSecret == null ? "" : internalSecret)
                    .GET()
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200 || response.body() == null) {
                return null;
            }
            JsonNode root = objectMapper.readTree(response.body());
            JsonNode data = root.has("data") ? root.get("data") : root;
            if (data == null || data.isNull()) {
                return null;
            }
            String name = text(data, "displayName");
            if (name == null) name = text(data, "fullName");
            return new UserInfo(data.has("id") ? data.get("id").asLong() : null, name, text(data, "email"));
        } catch (Exception e) {
            log.warn("Không lấy được người tạo từ auth-service ({}): {}", url, e.getMessage());
            return null;
        }
    }

    private static String text(JsonNode node, String field) {
        return node.has(field) && !node.get(field).isNull() && !node.get(field).asText().isBlank()
                ? node.get(field).asText()
                : null;
    }
}
