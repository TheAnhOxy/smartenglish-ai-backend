package com.englishsmart.notification.dispatcher.worker;

import com.englishsmart.notification.dto.request.SendEmailRequest;
import com.englishsmart.notification.entity.DeliveryAttempt;
import com.englishsmart.notification.entity.NotificationEvent;
import com.englishsmart.notification.enums.DeliveryStatus;
import com.englishsmart.notification.enums.NotificationChannel;
import com.englishsmart.notification.service.EmailService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.Collections;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class EmailDeliveryWorker implements ChannelDeliveryWorker {

    private final EmailService emailService;
    private final ObjectMapper objectMapper;

    @Override
    public NotificationChannel getChannel() {
        return NotificationChannel.EMAIL;
    }

    @Override
    public void deliver(DeliveryAttempt attempt, NotificationEvent event) throws Exception {
        Map<String, Object> payloadMap = parsePayload(event.getPayload());

        // Tìm email người nhận từ payload
        String recipientEmail = null;
        if (payloadMap.get("userEmail") != null) {
            recipientEmail = String.valueOf(payloadMap.get("userEmail"));
        } else if (payloadMap.get("email") != null) {
            recipientEmail = String.valueOf(payloadMap.get("email"));
        } else if (payloadMap.get("recipientEmail") != null) {
            recipientEmail = String.valueOf(payloadMap.get("recipientEmail"));
        }

        if (recipientEmail == null || !recipientEmail.contains("@")) {
            log.warn("Không tìm thấy email người nhận hợp lệ cho recipientId: {}. Event: {}",
                    attempt.getRecipientId(), event.getEventId());
            attempt.setStatus(DeliveryStatus.SUPPRESSED);
            attempt.setLastErrorCode("MISSING_RECIPIENT_EMAIL");
            attempt.setLastErrorMessage("Payload không chứa email người nhận hợp lệ.");
            return;
        }

        SendEmailRequest emailReq = SendEmailRequest.builder()
                .to(recipientEmail)
                .subject(event.getTitle())
                .templateType(event.getTemplateKey() != null ? event.getTemplateKey() : "GENERAL")
                .templateVariables(payloadMap)
                .build();

        emailService.sendEmailDirect(emailReq);

        attempt.setStatus(DeliveryStatus.SENT);
        attempt.setSentAt(OffsetDateTime.now());
        attempt.setProvider("SPRING_MAIL");
        attempt.setProviderMessageId("EMAIL-" + event.getEventId());
        log.info("EmailDeliveryWorker phân phối thành công email cho recipient {} (Event: {})",
                attempt.getRecipientId(), event.getEventId());
    }

    private Map<String, Object> parsePayload(String payloadJson) {
        if (payloadJson == null || payloadJson.isBlank() || "{}".equals(payloadJson)) {
            return Collections.emptyMap();
        }
        try {
            return objectMapper.readValue(payloadJson, new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            return Collections.emptyMap();
        }
    }
}
