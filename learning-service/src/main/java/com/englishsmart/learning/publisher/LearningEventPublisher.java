package com.englishsmart.learning.publisher;

import com.englishsmart.learning.constant.LearningKafkaTopics;
import com.englishsmart.learning.dto.response.SrsReviewResponseDTO;
import com.englishsmart.learning.event.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class LearningEventPublisher {

    private final ApplicationEventPublisher applicationEventPublisher;

    public void publishLessonCompletedEvent(Long userId, LessonCompletedPayload payload, String correlationId) {
        LearningEventEnvelope<LessonCompletedPayload> envelope = LearningEventEnvelope.<LessonCompletedPayload>builder()
                .eventId(UUID.randomUUID().toString())
                .eventType("LESSON_COMPLETED")
                .version(1)
                .occurredAt(Instant.now())
                .userId(userId)
                .correlationId(correlationId != null ? correlationId : UUID.randomUUID().toString())
                .payload(payload)
                .build();

        log.debug("Dispatching LessonCompletedDomainEvent for after-commit Kafka publishing: eventId={}", envelope.getEventId());
        applicationEventPublisher.publishEvent(new LessonCompletedDomainEvent(envelope));
    }

    public void publishSrsReviewEvent(Long userId, SrsReviewResponseDTO reviewResult) {
        SrsReviewCompletedPayload payload = SrsReviewCompletedPayload.builder()
                .cardId(reviewResult.getCardId())
                .rating(reviewResult.getRating())
                .repetitions(reviewResult.getRepetitions())
                .intervalDays(reviewResult.getIntervalDays())
                .xpEarned(reviewResult.getXpEarned())
                .currentStreak(reviewResult.getCurrentStreak())
                .build();

        publishSrsReviewEvent(userId, payload, null);
    }

    public void publishSrsReviewEvent(Long userId, SrsReviewCompletedPayload payload, String correlationId) {
        LearningEventEnvelope<SrsReviewCompletedPayload> envelope = LearningEventEnvelope.<SrsReviewCompletedPayload>builder()
                .eventId(UUID.randomUUID().toString())
                .eventType("SRS_REVIEW_COMPLETED")
                .version(1)
                .occurredAt(Instant.now())
                .userId(userId)
                .correlationId(correlationId != null ? correlationId : UUID.randomUUID().toString())
                .payload(payload)
                .build();

        log.debug("Dispatching SrsReviewCompletedDomainEvent for after-commit Kafka publishing: eventId={}", envelope.getEventId());
        applicationEventPublisher.publishEvent(new SrsReviewCompletedDomainEvent(envelope));
    }
}
