package com.englishsmart.learning.listener;

import com.englishsmart.learning.constant.LearningKafkaTopics;
import com.englishsmart.learning.event.LessonCompletedDomainEvent;
import com.englishsmart.learning.event.SrsDueReminderDomainEvent;
import com.englishsmart.learning.event.SrsReviewCompletedDomainEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class AfterCommitLearningEventListener {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onLessonCompleted(LessonCompletedDomainEvent event) {
        var envelope = event.getEnvelope();
        try {
            log.info("Publishing Kafka event '{}' after commit: eventId={}, userId={}",
                    LearningKafkaTopics.LESSON_COMPLETED_V1, envelope.getEventId(), envelope.getUserId());
            kafkaTemplate.send(LearningKafkaTopics.LESSON_COMPLETED_V1, String.valueOf(envelope.getUserId()), envelope);
        } catch (Exception e) {
            log.warn("Failed to publish lesson completed event {} to Kafka: {}", envelope.getEventId(), e.getMessage());
        }
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onSrsReviewCompleted(SrsReviewCompletedDomainEvent event) {
        var envelope = event.getEnvelope();
        try {
            log.info("Publishing Kafka event '{}' after commit: eventId={}, userId={}",
                    LearningKafkaTopics.SRS_REVIEW_COMPLETED_V1, envelope.getEventId(), envelope.getUserId());
            kafkaTemplate.send(LearningKafkaTopics.SRS_REVIEW_COMPLETED_V1, String.valueOf(envelope.getUserId()), envelope);
        } catch (Exception e) {
            log.warn("Failed to publish SRS review completed event {} to Kafka: {}", envelope.getEventId(), e.getMessage());
        }
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onSrsDueReminder(SrsDueReminderDomainEvent event) {
        var envelope = event.getEnvelope();
        try {
            kafkaTemplate.send(LearningKafkaTopics.SRS_DUE_REMINDER_V1, String.valueOf(envelope.getUserId()), envelope);
        } catch (Exception e) {
            log.warn("Failed to publish SRS due reminder {} to Kafka: {}", envelope.getEventId(), e.getMessage());
        }
    }
}
