package com.englishsmart.notification.consumer;

import com.englishsmart.notification.dto.request.CreateNotificationRequest;
import com.englishsmart.notification.dto.request.LogActivityRequest;
import com.englishsmart.notification.entity.ProcessedEvent;
import com.englishsmart.notification.event.LearningEventEnvelope;
import com.englishsmart.notification.event.LearningKafkaTopics;
import com.englishsmart.notification.event.LessonCompletedPayload;
import com.englishsmart.notification.event.SrsDueReminderPayload;
import com.englishsmart.notification.event.SrsReviewCompletedPayload;
import com.englishsmart.notification.repository.ProcessedEventRepository;
import com.englishsmart.notification.service.ActivityLogService;
import com.englishsmart.notification.service.NotificationService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class LearningEventConsumer {

    private final ProcessedEventRepository processedEventRepository;
    private final NotificationService notificationService;
    private final ActivityLogService activityLogService;
    private final ObjectMapper objectMapper;

    public static final String CONSUMER_GROUP = "smartenglish-notification-group";
    public static final String DLT_CONSUMER_GROUP = "smartenglish-notification-dlt-group";

    @Transactional
    @KafkaListener(
            topics = LearningKafkaTopics.LESSON_COMPLETED_V1,
            groupId = CONSUMER_GROUP,
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void handleLessonCompleted(
            @Payload String rawMessage,
            @Header(value = KafkaHeaders.RECEIVED_TOPIC, required = false) String topic,
            @Header(value = KafkaHeaders.RECEIVED_KEY, required = false) String key
    ) {
        LearningEventEnvelope<LessonCompletedPayload> envelope;
        try {
            envelope = objectMapper.readValue(rawMessage, new TypeReference<>() {});
        } catch (Exception e) {
            log.error("Failed to deserialize lesson completed event message: {}", e.getMessage());
            throw new IllegalArgumentException("Invalid JSON format for lesson completed event", e);
        }

        if (envelope == null || envelope.getEventId() == null) {
            log.warn("Skipping malformed lesson completed event: envelope or eventId is null");
            return;
        }

        // 1. Version validation
        if (envelope.getVersion() == null || envelope.getVersion() != 1) {
            log.warn("Skipping unsupported event version: eventId={}, version={}. Only version 1 is supported.",
                    envelope.getEventId(), envelope.getVersion());
            return;
        }

        // 2. Idempotency check
        if (processedEventRepository.existsByEventId(envelope.getEventId())) {
            log.info("Duplicate event detected, skipping execution: eventId={}, eventType={}",
                    envelope.getEventId(), envelope.getEventType());
            return;
        }

        LessonCompletedPayload payload = envelope.getPayload();
        Long userId = envelope.getUserId();

        // 3. Process business logic: create in-app notification & activity log
        try {
            String lessonTitle = payload != null && payload.getLessonTitle() != null ? payload.getLessonTitle() : "Bài học";
            int xpEarned = payload != null && payload.getXpEarned() != null ? payload.getXpEarned() : 0;
            int coinsEarned = payload != null && payload.getCoinsEarned() != null ? payload.getCoinsEarned() : 0;

            String payloadJson = objectMapper.writeValueAsString(payload != null ? payload : "{}");

            // Create In-App notification
            CreateNotificationRequest notifRequest = CreateNotificationRequest.builder()
                    .userId(userId)
                    .title("Chúc mừng bạn đã hoàn thành bài học!")
                    .content("Bạn đã hoàn thành xuất sắc '" + lessonTitle + "' và nhận được +" + xpEarned + " XP, +" + coinsEarned + " Coins!")
                    .type("LESSON_COMPLETED")
                    .channel("IN_APP")
                    .targetLink("/learning")
                    .metadata(payloadJson)
                    .build();
            notificationService.createNotification(notifRequest);

            // Create User Activity Log
            LogActivityRequest activityRequest = LogActivityRequest.builder()
                    .userId(userId)
                    .activityType("COMPLETE_LESSON")
                    .title("Hoàn thành bài học")
                    .description("Hoàn thành " + lessonTitle + " (+" + xpEarned + " XP, +" + coinsEarned + " Coins)")
                    .status("SUCCESS")
                    .metadata(payloadJson)
                    .build();
            activityLogService.logActivity(activityRequest);

            // 4. Record event as processed for idempotency
            ProcessedEvent processedEvent = ProcessedEvent.builder()
                    .eventId(envelope.getEventId())
                    .eventType(envelope.getEventType() != null ? envelope.getEventType() : "LESSON_COMPLETED")
                    .consumerGroup(CONSUMER_GROUP)
                    .processedAt(OffsetDateTime.now())
                    .build();
            processedEventRepository.save(processedEvent);

            log.info("Successfully processed lesson completed event: eventId={}, userId={}, correlationId={}",
                    envelope.getEventId(), userId, envelope.getCorrelationId());
        } catch (Exception e) {
            log.error("Error processing lesson completed event: eventId={}, cause={}", envelope.getEventId(), e.getMessage());
            throw new RuntimeException("Error processing lesson completed event", e);
        }
    }

    @Transactional
    @KafkaListener(
            topics = LearningKafkaTopics.SRS_REVIEW_COMPLETED_V1,
            groupId = CONSUMER_GROUP,
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void handleSrsReviewCompleted(
            @Payload String rawMessage,
            @Header(value = KafkaHeaders.RECEIVED_TOPIC, required = false) String topic,
            @Header(value = KafkaHeaders.RECEIVED_KEY, required = false) String key
    ) {
        LearningEventEnvelope<SrsReviewCompletedPayload> envelope;
        try {
            envelope = objectMapper.readValue(rawMessage, new TypeReference<>() {});
        } catch (Exception e) {
            log.error("Failed to deserialize SRS review completed event message: {}", e.getMessage());
            throw new IllegalArgumentException("Invalid JSON format for SRS review event", e);
        }

        if (envelope == null || envelope.getEventId() == null) {
            log.warn("Skipping malformed SRS review completed event: envelope or eventId is null");
            return;
        }

        // 1. Version validation
        if (envelope.getVersion() == null || envelope.getVersion() != 1) {
            log.warn("Skipping unsupported event version: eventId={}, version={}. Only version 1 is supported.",
                    envelope.getEventId(), envelope.getVersion());
            return;
        }

        // 2. Idempotency check
        if (processedEventRepository.existsByEventId(envelope.getEventId())) {
            log.info("Duplicate SRS review event detected, skipping execution: eventId={}, eventType={}",
                    envelope.getEventId(), envelope.getEventType());
            return;
        }

        SrsReviewCompletedPayload payload = envelope.getPayload();
        Long userId = envelope.getUserId();

        // 3. Process business logic: record activity log & optional milestone notification (no spam per card)
        try {
            Long cardId = payload != null ? payload.getCardId() : null;
            Short rating = payload != null ? payload.getRating() : 0;
            Integer streak = payload != null ? payload.getCurrentStreak() : 0;
            String payloadJson = objectMapper.writeValueAsString(payload != null ? payload : "{}");

            // Record user activity log for SRS review practice
            LogActivityRequest activityRequest = LogActivityRequest.builder()
                    .userId(userId)
                    .activityType("SRS_PRACTICE")
                    .title("Ôn tập Flashcard SRS")
                    .description("Ôn tập thẻ từ vựng #" + cardId + " (Đánh giá: " + rating + ", chuỗi: " + streak + " ngày)")
                    .status("SUCCESS")
                    .metadata(payloadJson)
                    .build();
            activityLogService.logActivity(activityRequest);

            // Anti-spam rule: do not send push/in-app notification for every card.
            // Only send milestone notification if streak is a multiple of 5 (e.g. 5, 10, 15 days).
            if (streak != null && streak > 0 && streak % 5 == 0) {
                CreateNotificationRequest milestoneNotif = CreateNotificationRequest.builder()
                        .userId(userId)
                        .title("Cột mốc chuỗi học tập Flashcard!")
                        .content("Tuyệt vời! Bạn đã duy trì chuỗi học tập Flashcard liên tiếp " + streak + " ngày. Tiếp tục phát huy nhé!")
                        .type("REMINDER")
                        .channel("IN_APP")
                        .targetLink("/learning")
                        .metadata(payloadJson)
                        .build();
                notificationService.createNotification(milestoneNotif);
            }

            // 4. Record event as processed for idempotency
            ProcessedEvent processedEvent = ProcessedEvent.builder()
                    .eventId(envelope.getEventId())
                    .eventType(envelope.getEventType() != null ? envelope.getEventType() : "SRS_REVIEW_COMPLETED")
                    .consumerGroup(CONSUMER_GROUP)
                    .processedAt(OffsetDateTime.now())
                    .build();
            processedEventRepository.save(processedEvent);

            log.info("Successfully processed SRS review completed event: eventId={}, userId={}, cardId={}",
                    envelope.getEventId(), userId, cardId);
        } catch (Exception e) {
            log.error("Error processing SRS review completed event: eventId={}, cause={}", envelope.getEventId(), e.getMessage());
            throw new RuntimeException("Error processing SRS review completed event", e);
        }
    }

    /**
     * Nhắc ôn flashcard hằng ngày: tạo thông báo trong ứng dụng và thông báo đẩy. eventId do learning-service đặt cố định
     * theo (người học, ngày) nên mỗi người chỉ nhận một lời nhắc mỗi ngày dù sự kiện bị gửi lại.
     */
    @Transactional
    @KafkaListener(
            topics = LearningKafkaTopics.SRS_DUE_REMINDER_V1,
            groupId = CONSUMER_GROUP,
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void handleSrsDueReminder(
            @Payload String rawMessage,
            @Header(value = KafkaHeaders.RECEIVED_TOPIC, required = false) String topic,
            @Header(value = KafkaHeaders.RECEIVED_KEY, required = false) String key
    ) {
        LearningEventEnvelope<SrsDueReminderPayload> envelope;
        try {
            envelope = objectMapper.readValue(rawMessage, new TypeReference<>() {});
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid JSON format for SRS due reminder event", e);
        }
        if (envelope == null || envelope.getEventId() == null || envelope.getUserId() == null) {
            log.warn("Skipping malformed SRS due reminder event");
            return;
        }
        if (envelope.getVersion() == null || envelope.getVersion() != 1) {
            log.warn("Skipping unsupported SRS due reminder version: eventId={}", envelope.getEventId());
            return;
        }
        if (processedEventRepository.existsByEventId(envelope.getEventId())) {
            log.info("Duplicate SRS due reminder skipped: eventId={}", envelope.getEventId());
            return;
        }
        long due = envelope.getPayload() != null && envelope.getPayload().getDueCount() != null
                ? envelope.getPayload().getDueCount() : 0L;
        if (due > 0) {
            String metadata;
            try {
                metadata = objectMapper.writeValueAsString(envelope.getPayload());
            } catch (Exception e) {
                metadata = "{}";
            }
            notificationService.createNotification(CreateNotificationRequest.builder()
                    .userId(envelope.getUserId())
                    .title("Đến giờ ôn từ vựng")
                    .content("Bạn có " + due + " thẻ từ vựng cần ôn hôm nay. Ôn ngay để không quên nhé!")
                    .type("REMINDER")
                    .channel("IN_APP,PUSH")
                    .targetLink("/(student)/review/due")
                    .metadata(metadata)
                    .build());
        }
        processedEventRepository.save(ProcessedEvent.builder()
                .eventId(envelope.getEventId())
                .eventType(envelope.getEventType() != null ? envelope.getEventType() : "SRS_DUE_REMINDER")
                .consumerGroup(CONSUMER_GROUP)
                .processedAt(OffsetDateTime.now())
                .build());
        log.info("Processed SRS due reminder: eventId={}, userId={}, due={}", envelope.getEventId(), envelope.getUserId(), due);
    }

    @KafkaListener(
            topics = {LearningKafkaTopics.LESSON_COMPLETED_V1_DLT, LearningKafkaTopics.SRS_REVIEW_COMPLETED_V1_DLT,
                    LearningKafkaTopics.SRS_DUE_REMINDER_V1_DLT},
            groupId = DLT_CONSUMER_GROUP,
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void handleDeadLetterMessage(
            @Payload String rawMessage,
            @Header(value = KafkaHeaders.RECEIVED_TOPIC, required = false) String topic,
            @Header(value = KafkaHeaders.RECEIVED_KEY, required = false) String key
    ) {
        String eventId = "UNKNOWN";
        String correlationId = "UNKNOWN";
        try {
            var node = objectMapper.readTree(rawMessage);
            if (node.has("eventId")) {
                eventId = node.get("eventId").asText();
            }
            if (node.has("correlationId")) {
                correlationId = node.get("correlationId").asText();
            }
        } catch (Exception e) {
            log.warn("Failed to parse eventId/correlationId from dead-letter message: {}", e.getMessage());
        }

        // Log ONLY eventId and correlationId to ensure no sensitive payload or secret leakage
        log.error("Dead-letter event received on topic [{}]: eventId={}, correlationId={}, partitionKey={}",
                topic, eventId, correlationId, key);
    }
}
