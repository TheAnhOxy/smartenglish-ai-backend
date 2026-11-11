package com.englishsmart.social.client;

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

@Slf4j
@Component
@RequiredArgsConstructor
public class AuthServiceClient {

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(4))
            .build();

    @Value("${app.services.auth.url:${APP_SERVICES_AUTH_URL:http://smartenglish-auth-service:8081}}")
    private String authServiceUrl;

    @Value("${app.internal.secret}")
    private String internalSecret;

    /**
     * Lấy email của người dùng từ auth-service để gửi thông báo/email cảnh cáo
     */
    public String getUserEmail(Long userId) {
        if (userId == null) {
            return null;
        }

        String primaryUrl = authServiceUrl + "/admin/users/" + userId;
        String fallbackUrl = "http://localhost:8081/admin/users/" + userId;

        String email = fetchUserEmailFromUrl(primaryUrl);
        if (email == null && !primaryUrl.startsWith("http://localhost")) {
            email = fetchUserEmailFromUrl(fallbackUrl);
        }
        return email;
    }

    private String fetchUserEmailFromUrl(String url) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(4))
                    .header("Content-Type", "application/json")
                    .header("X-Internal-Service", internalSecret)
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                JsonNode root = objectMapper.readTree(response.body());
                JsonNode dataNode = root.path("data");
                if (!dataNode.isMissingNode() && dataNode.has("email")) {
                    return dataNode.get("email").asText();
                }
            }
        } catch (Exception e) {
            log.warn("[AuthServiceClient] Không thể lấy thông tin email từ URL {}: {}", url, e.getMessage());
        }
        return null;
    }

    /**
     * Lấy vai trò của người dùng từ auth-service để kiểm tra Admin Protection
     */
    public String getUserRole(Long userId) {
        if (userId == null) {
            return null;
        }

        String primaryUrl = authServiceUrl + "/admin/users/" + userId;
        String fallbackUrl = "http://localhost:8081/admin/users/" + userId;

        String role = fetchUserRoleFromUrl(primaryUrl);
        if (role == null && !primaryUrl.startsWith("http://localhost")) {
            role = fetchUserRoleFromUrl(fallbackUrl);
        }
        return role;
    }

    private String fetchUserRoleFromUrl(String url) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(4))
                    .header("Content-Type", "application/json")
                    .header("X-Internal-Service", internalSecret)
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                JsonNode root = objectMapper.readTree(response.body());
                JsonNode dataNode = root.path("data");
                if (!dataNode.isMissingNode() && dataNode.has("role")) {
                    return dataNode.get("role").asText();
                }
            }
        } catch (Exception e) {
            log.warn("[AuthServiceClient] Không thể lấy vai trò người dùng từ URL {}: {}", url, e.getMessage());
        }
        return null;
    }

    /**
     * Kiểm tra người dùng có phải là Quản trị viên (ADMIN) hay không
     */
    public boolean isUserAdmin(Long userId) {
        String role = getUserRole(userId);
        return role != null && (
                role.equalsIgnoreCase("admin") ||
                role.equalsIgnoreCase("role_admin") ||
                role.equalsIgnoreCase("super_admin")
        );
    }

    /**
     * Khóa tài khoản người dùng tại auth-service (set isActive = false trong PostgreSQL).
     */
    public boolean lockUser(Long userId) {
        if (userId == null) {
            log.warn("[AuthServiceClient] Bỏ qua khóa tài khoản do userId là null");
            return false;
        }

        String primaryUrl = authServiceUrl + "/admin/users/" + userId + "/lock";
        String fallbackUrl = "http://localhost:8081/admin/users/" + userId + "/lock";

        boolean success = doLockRequest(primaryUrl, userId);
        if (!success && !primaryUrl.startsWith("http://localhost")) {
            log.info("[AuthServiceClient] Thử lại khóa user ID {} với fallback URL: {}", userId, fallbackUrl);
            success = doLockRequest(fallbackUrl, userId);
        }
        return success;
    }

    private boolean doLockRequest(String url, Long userId) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(5))
                    .header("Content-Type", "application/json")
                    .header("X-Internal-Service", internalSecret)
                    .POST(HttpRequest.BodyPublishers.noBody())
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                log.info("[AuthServiceClient] Khóa tài khoản ID: {} thành công tại auth-service (status: {})", userId, response.statusCode());
                return true;
            } else {
                log.warn("[AuthServiceClient] Khóa tài khoản ID: {} thất bại (status: {}, body: {})", userId, response.statusCode(), response.body());
                return false;
            }
        } catch (Exception e) {
            log.warn("[AuthServiceClient] Lỗi kết nối auth-service khi khóa user {}: {}", userId, e.getMessage());
            return false;
        }
    }
}
