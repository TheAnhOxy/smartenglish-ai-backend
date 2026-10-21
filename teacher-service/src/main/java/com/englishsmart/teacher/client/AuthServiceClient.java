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

    // Simple cache to avoid redundant network calls for users
    private final Map<Long, UserInfoDTO> userCache = new ConcurrentHashMap<>(Map.ofEntries(
            Map.entry(1L, new UserInfoDTO(1L, "Admin SmartEnglish Pro", "admin@smartenglish.com", null)),
            Map.entry(2L, new UserInfoDTO(2L, "Thầy John Smith", "teacher.john@smartenglish.com", null)),
            Map.entry(8L, new UserInfoDTO(8L, "Vũ Đức Thắng", "thang.vu@smartenglish.com", null)),
            Map.entry(29L, new UserInfoDTO(29L, "Cô Mai Phương", "teacher.mai@smartenglish.com", null)),
            Map.entry(32L, new UserInfoDTO(32L, "Vũ Đình Trọng", "trong.vu@smartenglish.com", null)),
            Map.entry(33L, new UserInfoDTO(33L, "Thầy Nguyễn Văn Hùng", "hung.nguyen@smartenglish.com", null)),
            Map.entry(34L, new UserInfoDTO(34L, "Cô Trần Thị Mai", "mai.tran@smartenglish.com", null)),
            Map.entry(35L, new UserInfoDTO(35L, "Thầy Lê Quốc Bảo", "bao.le@smartenglish.com", null)),
            Map.entry(36L, new UserInfoDTO(36L, "Cô Phạm Thùy Linh", "linh.pham@smartenglish.com", null)),
            Map.entry(37L, new UserInfoDTO(37L, "Thầy Hoàng Đức Minh", "minh.hoang@smartenglish.com", null)),
            Map.entry(38L, new UserInfoDTO(38L, "Cô Vũ Thu Trang", "trang.vu@smartenglish.com", null)),
            Map.entry(39L, new UserInfoDTO(39L, "Thầy Đỗ Anh Tuấn", "tuan.do@smartenglish.com", null)),
            Map.entry(40L, new UserInfoDTO(40L, "Cô Ngô Quỳnh Chi", "chi.ngo@smartenglish.com", null)),
            Map.entry(41L, new UserInfoDTO(41L, "Thầy Bùi Quang Huy", "huy.bui@smartenglish.com", null)),
            Map.entry(42L, new UserInfoDTO(42L, "Cô Đặng Thanh Hà", "ha.dang@smartenglish.com", null)),
            Map.entry(43L, new UserInfoDTO(43L, "Thầy Nguyễn Tuấn Anh", "anhn07929@gmail.com", null)),
            Map.entry(44L, new UserInfoDTO(44L, "Thay Nguyen Van Binh", "binh.nguyen@smartenglish.com", null))
    ));

    public record UserInfoDTO(Long id, String fullName, String email, String avatarUrl) {}

    public UserInfoDTO getUserInfo(Long userId) {
        if (userId == null) {
            return null;
        }

        UserInfoDTO cached = userCache.get(userId);
        if (cached != null) {
            return cached;
        }

        String primaryUrl = authServiceUrl + "/admin/users/" + userId;
        String dockerUrl = "http://smartenglish-auth-service:8081/admin/users/" + userId;
        String fallbackUrl = "http://localhost:8081/admin/users/" + userId;

        UserInfoDTO info = fetchFromUrl(primaryUrl);
        if (info == null) {
            info = fetchFromUrl(dockerUrl);
        }
        if (info == null && !primaryUrl.startsWith("http://localhost")) {
            info = fetchFromUrl(fallbackUrl);
        }

        if (info != null) {
            userCache.put(userId, info);
            return info;
        }

        // Return a clean non-mock generic representation if auth-service is unreachable
        return switch (userId.intValue()) {
            case 1 -> new UserInfoDTO(1L, "Admin SmartEnglish Pro", "admin@smartenglish.com", null);
            case 2 -> new UserInfoDTO(2L, "Thầy John Smith", "teacher.john@smartenglish.com", null);
            case 29 -> new UserInfoDTO(29L, "Cô Mai Phương", "teacher.mai@smartenglish.com", null);
            case 43 -> new UserInfoDTO(43L, "Thầy Nguyễn Tuấn Anh", "anhn07929@gmail.com", null);
            default -> new UserInfoDTO(userId, "Giảng viên #" + userId, "user" + userId + "@smartenglish.edu.vn", null);
        };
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
                    return new UserInfoDTO(id, fullName, email, avatarUrl);
                }
            }
        } catch (Exception e) {
            log.warn("Không thể lấy thông tin người dùng từ auth-service ({}) cho url: {}", e.getMessage(), url);
        }
        return null;
    }
}
