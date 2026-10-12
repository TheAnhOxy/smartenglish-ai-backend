package com.englishsmart.notification.dispatcher.worker;

import com.englishsmart.notification.entity.DeliveryAttempt;
import com.englishsmart.notification.entity.NotificationEvent;
import com.englishsmart.notification.entity.PushToken;
import com.englishsmart.notification.enums.DeliveryStatus;
import com.englishsmart.notification.enums.NotificationChannel;
import com.englishsmart.notification.repository.PushTokenRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.*;

@Component
@RequiredArgsConstructor
@Slf4j
public class PushDeliveryWorker implements ChannelDeliveryWorker {

    private static final String EXPO_PUSH_URL = "https://exp.host/--/api/v2/push/send";

    private final PushTokenRepository pushTokenRepository;
    private final ObjectMapper objectMapper;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    @Override
    public NotificationChannel getChannel() {
        return NotificationChannel.PUSH;
    }

    @Override
    public void deliver(DeliveryAttempt attempt, NotificationEvent event) throws Exception {
        List<PushToken> tokens = pushTokenRepository.findByUserIdAndIsActiveTrue(attempt.getRecipientId());

        if (tokens.isEmpty()) {
            log.info("Bỏ qua gửi PUSH cho user {}: Chưa có push token hoạt động.", attempt.getRecipientId());
            attempt.setStatus(DeliveryStatus.SUPPRESSED);
            attempt.setLastErrorCode("NO_ACTIVE_PUSH_TOKEN");
            attempt.setLastErrorMessage("Người dùng chưa đăng ký thiết bị push notification hoạt động.");
            return;
        }

        // Tạo danh sách message theo chuẩn Expo Push API
        List<Map<String, Object>> messages = new ArrayList<>();
        for (PushToken pt : tokens) {
            Map<String, Object> msg = new HashMap<>();
            msg.put("to", pt.getToken());
            msg.put("title", event.getTitle());
            msg.put("body", event.getBody());
            msg.put("sound", "default");
            msg.put("priority", "high");
            msg.put("channelId", "smartenglish-default");

            Map<String, Object> data = new HashMap<>();
            data.put("eventId", event.getEventId());
            data.put("targetLink", event.getTargetLink() != null ? event.getTargetLink() : "");
            data.put("templateKey", event.getTemplateKey() != null ? event.getTemplateKey() : "SYSTEM");
            msg.put("data", data);

            messages.add(msg);
        }

        String requestBody = objectMapper.writeValueAsString(messages);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(EXPO_PUSH_URL))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .timeout(Duration.ofSeconds(15))
                .build();

        HttpResponse<String> response;
        try {
            response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (Exception e) {
            log.error("Lỗi mạng khi kết nối tới Expo Push API: {}", e.getMessage());
            throw new RuntimeException("Lỗi kết nối Expo Push API: " + e.getMessage(), e);
        }

        if (response.statusCode() >= 400) {
            log.error("Expo Push API trả về mã lỗi {}: {}", response.statusCode(), response.body());
            throw new RuntimeException("Expo Push API lỗi HTTP " + response.statusCode() + ": " + response.body());
        }

        // Xử lý receipts phản hồi từ Expo
        String providerMessageId = "EXPO-" + event.getEventId();
        try {
            JsonNode rootNode = objectMapper.readTree(response.body());
            JsonNode dataNode = rootNode.get("data");
            if (dataNode != null && dataNode.isArray()) {
                for (int i = 0; i < dataNode.size(); i++) {
                    JsonNode ticket = dataNode.get(i);
                    String status = ticket.path("status").asText();
                    if ("error".equalsIgnoreCase(status)) {
                        String errDetail = ticket.path("details").path("error").asText();
                        log.warn("Lỗi gửi push ticket: {} ({})", ticket.path("message").asText(), errDetail);
                        // Tự động thu hồi token nếu thiết bị đã bị gỡ cài đặt (DeviceNotRegistered)
                        if ("DeviceNotRegistered".equalsIgnoreCase(errDetail) && i < tokens.size()) {
                            PushToken invalidToken = tokens.get(i);
                            invalidToken.setIsActive(false);
                            pushTokenRepository.save(invalidToken);
                            log.info("Đã hủy kích hoạt PushToken do DeviceNotRegistered: {}", invalidToken.getToken());
                        }
                    } else if ("ok".equalsIgnoreCase(status) && ticket.has("id")) {
                        providerMessageId = ticket.get("id").asText();
                    }
                }
            }
        } catch (Exception e) {
            log.debug("Lỗi phân tích JSON phản hồi từ Expo: {}", e.getMessage());
        }

        attempt.setStatus(DeliveryStatus.SENT);
        attempt.setProvider("EXPO_PUSH");
        attempt.setSentAt(OffsetDateTime.now());
        attempt.setProviderMessageId(providerMessageId);
        log.info("PushDeliveryWorker đã phân phối thành công tới {} thiết bị cho recipient {}",
                tokens.size(), attempt.getRecipientId());
    }
}
