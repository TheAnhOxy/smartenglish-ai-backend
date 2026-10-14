package com.englishsmart.notification.dispatcher.worker;

import com.englishsmart.notification.dispatcher.sse.SseEmitterRegistry;
import com.englishsmart.notification.entity.DeliveryAttempt;
import com.englishsmart.notification.entity.NotificationEvent;
import com.englishsmart.notification.enums.DeliveryStatus;
import com.englishsmart.notification.enums.NotificationChannel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class WebDeliveryWorker implements ChannelDeliveryWorker {

    private final SseEmitterRegistry sseRegistry;

    @Override
    public NotificationChannel getChannel() {
        return NotificationChannel.WEB;
    }

    @Override
    public void deliver(DeliveryAttempt attempt, NotificationEvent event) throws Exception {
        Map<String, Object> messagePayload = new HashMap<>();
        messagePayload.put("attemptId", attempt.getId());
        messagePayload.put("eventId", event.getEventId());
        messagePayload.put("recipientId", attempt.getRecipientId());
        messagePayload.put("title", event.getTitle());
        messagePayload.put("body", event.getBody());
        messagePayload.put("targetLink", event.getTargetLink() != null ? event.getTargetLink() : "");
        messagePayload.put("templateKey", event.getTemplateKey() != null ? event.getTemplateKey() : "SYSTEM");
        messagePayload.put("timestamp", OffsetDateTime.now().toString());

        boolean isDeliveredRealtime = sseRegistry.sendToUser(attempt.getRecipientId(), "NOTIFICATION", messagePayload);

        attempt.setProvider("WEB_SSE");
        attempt.setSentAt(OffsetDateTime.now());
        attempt.setProviderMessageId("WEB-" + event.getEventId());

        if (isDeliveredRealtime) {
            attempt.setStatus(DeliveryStatus.DELIVERED);
            log.info("WebDeliveryWorker đã phân phối REALTIME qua SSE tới recipient {}", attempt.getRecipientId());
        } else {
            // User hiện không mở trình duyệt; thông báo vẫn an toàn trong durable inbox của database
            attempt.setStatus(DeliveryStatus.SENT);
            log.info("Recipient {} hiện không online SSE; thông báo Web đã lưu sẵn trong inbox (SENT)", attempt.getRecipientId());
        }
    }
}
