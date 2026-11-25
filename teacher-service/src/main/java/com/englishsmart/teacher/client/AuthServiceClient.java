package com.englishsmart.teacher.client;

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
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
@RequiredArgsConstructor
public class AuthServiceClient {

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .build();

    @Value("${app.services.auth.url:http://localhost:8081}")
    private String authServiceUrl;

    @Value("${app.internal.secret}")
    private String internalSecret;

    /** Cache ngắn hạn thông tin người dùng lấy từ auth-service (tránh gọi lặp khi hiển thị danh sách lớp). */
    private static final long CACHE_TTL_MS = 5 * 60 * 1000L;
    private record CachedUser(UserInfoDTO info, long expiresAt) {}
    private final Map<Long, CachedUser> userCache = new ConcurrentHashMap<>();

    public record UserInfoDTO(Long id, String fullName, String email, String avatarUrl,
                              String plan, java.time.OffsetDateTime planExpiresAt) {}

    /**
     * Học viên có gói Premium còn hiệu lực không — lấy từ auth-service, không tin cờ do ứng dụng gửi lên.
     * Gói trọn đời không có ngày hết hạn; các gói còn lại phải còn hạn.
     */
    public boolean hasActivePremium(Long userId) {
        // Gói vừa mua phải có hiệu lực ngay, nên bỏ qua cache 5 phút của thông tin hiển thị
        if (userId != null) {
            userCache.remove(userId);
        }
        UserInfoDTO info = getUserInfo(userId);
        if (info == null || info.plan() == null) {
            return false;
        }
        String plan = info.plan().toLowerCase();
        if (plan.equals("lifetime")) {
            return true;
        }
        if (!plan.startsWith("premium")) {
            return false;
        }
        return info.planExpiresAt() != null && info.planExpiresAt().isAfter(java.time.OffsetDateTime.now());
    }

    /**
     * Thông tin người dùng thật từ auth-service. Trả về null khi tài khoản không tồn tại hoặc không gọi được —
     * không tự sinh tên/email giả (trước đây trả "Giảng viên #id" và danh sách người dùng gán cứng theo id).
     */
    public UserInfoDTO getUserInfo(Long userId) {
        if (userId == null) {
            return null;
        }
        CachedUser cached = userCache.get(userId);
        if (cached != null && cached.expiresAt() > System.currentTimeMillis()) {
            return cached.info();
        }

        UserInfoDTO info = fetchFromUrl(authServiceUrl + "/admin/users/" + userId);
        String dockerUrl = "http://smartenglish-auth-service:8081/admin/users/" + userId;
        if (info == null && !authServiceUrl.contains("smartenglish-auth-service")) {
            info = fetchFromUrl(dockerUrl);
        }
        if (info != null) {
            userCache.put(userId, new CachedUser(info, System.currentTimeMillis() + CACHE_TTL_MS));
        }
        return info;
    }

    private UserInfoDTO fetchFromUrl(String url) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(3))
                    .header("Content-Type", "application/json")
                    .header("X-Internal-Service", internalSecret)
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 200 && response.body() != null) {
                JsonNode root = objectMapper.readTree(response.body());
                JsonNode data = root.has("data") ? root.get("data") : root;
                if (data != null && !data.isNull()) {
                    Long id = data.has("id") ? data.get("id").asLong() : null;
                    String fullName = null;
                    if (data.has("displayName") && !data.get("displayName").isNull()) {
                        fullName = data.get("displayName").asText();
                    } else if (data.has("fullName") && !data.get("fullName").isNull()) {
                        fullName = data.get("fullName").asText();
                    }
                    String email = data.has("email") ? data.get("email").asText() : null;
                    String avatarUrl = data.has("avatarUrl") && !data.get("avatarUrl").isNull() ? data.get("avatarUrl").asText() : null;
                    String plan = data.has("plan") && !data.get("plan").isNull() ? data.get("plan").asText() : null;
                    java.time.OffsetDateTime planExpiresAt = null;
                    if (data.has("planExpiresAt") && !data.get("planExpiresAt").isNull()) {
                        try {
                            planExpiresAt = java.time.OffsetDateTime.parse(data.get("planExpiresAt").asText());
                        } catch (Exception ignored) {
                            // định dạng lạ → coi như không có hạn dùng
                        }
                    }
                    return new UserInfoDTO(id, fullName, email, avatarUrl, plan, planExpiresAt);
                }
            }
        } catch (Exception e) {
            log.warn("Không thể lấy thông tin người dùng từ auth-service ({}) cho url: {}", e.getMessage(), url);
        }
        return null;
    }
}
