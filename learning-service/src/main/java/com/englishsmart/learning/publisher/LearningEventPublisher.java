package com.englishsmart.learning.publisher;

import com.englishsmart.learning.dto.response.SrsReviewResponseDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class LearningEventPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public static final String TOPIC_SRS_REVIEW_COMPLETED = "learning-srs-review-completed";

    public void publishSrsReviewEvent(Long userId, SrsReviewResponseDTO reviewResult) {
        try {
            log.info("Bắn sự kiện Kafka '{}' cho userId: {}, cardId: {}", TOPIC_SRS_REVIEW_COMPLETED, userId, reviewResult.getCardId());
            kafkaTemplate.send(TOPIC_SRS_REVIEW_COMPLETED, String.valueOf(userId), reviewResult);
        } catch (Exception e) {
            log.warn("Không thể gửi sự kiện Kafka: {}", e.getMessage());
        }
    }
}
