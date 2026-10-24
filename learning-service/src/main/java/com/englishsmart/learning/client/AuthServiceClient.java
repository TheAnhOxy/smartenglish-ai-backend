
package com.englishsmart.learning.client;

import com.englishsmart.learning.client.dto.ClientApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@FeignClient(
        name = "auth-service",
        url = "${app.services.auth-service.url:${AUTH_SERVICE_URL:http://localhost:8081}}"
)
public interface AuthServiceClient {

    /**
     * Lấy thông tin profile người dùng từ auth-service.
     */
    @GetMapping("/users/me")
    ClientApiResponse<Map<String, Object>> getUserProfile(
            @RequestParam("userId") Long userId
    );

    /**
     * Cập nhật CEFR level và mục tiêu học tập của người dùng.
     */
    @PatchMapping("/admin/users/{userId}")
    ClientApiResponse<Map<String, Object>> updateUserProfile(
            @PathVariable("userId") Long userId,
            @RequestBody Map<String, Object> payload,
            @RequestHeader("X-Internal-Service") String internalSecret
    );

    /**
     * Cập nhật CEFR level.
     *
     * Giữ lại chữ ký phương thức cũ để các service đang gọi
     * updateUserCefrLevel(userId, cefrLevel, recommendedGoal)
     * không phải thay đổi cách gọi.
     */
    default boolean updateUserCefrLevel(
            Long userId,
            String cefrLevel,
            String recommendedGoal
    ) {
        if (userId == null || cefrLevel == null || cefrLevel.isBlank()) {
            log.warn(
                    "[AuthServiceClient] Dữ liệu cập nhật CEFR không hợp lệ: userId={}, cefrLevel={}",
                    userId,
                    cefrLevel
            );
            return false;
        }

        Map<String, Object> payload = new HashMap<>();
        payload.put("cefrLevel", cefrLevel);
        payload.put(
                "targetGoal",
                recommendedGoal != null && !recommendedGoal.isBlank()
                        ? recommendedGoal
                        : "B2 Vantage"
        );

        try {
            ClientApiResponse<Map<String, Object>> response =
                    updateUserProfile(
                            userId,
                            payload,
                            getInternalSecret()
                    );

            log.info(
                    "[AuthServiceClient] Đã gửi yêu cầu cập nhật CEFR level {} cho user ID: {}",
                    cefrLevel,
                    userId
            );

            return response != null;

        } catch (Exception e) {
            log.warn(
                    "[AuthServiceClient] Không thể cập nhật CEFR cho user ID {}: {}",
                    userId,
                    e.getMessage()
            );
            return false;
        }
    }

    String getInternalSecret();
}
