package com.englishsmart.learning.publisher;

import com.englishsmart.learning.client.ContentServiceClient;
import com.englishsmart.learning.constant.LearningKafkaTopics;
import com.englishsmart.learning.dto.response.LessonCompletionResponseDTO;
import com.englishsmart.learning.dto.response.SrsReviewResponseDTO;
import com.englishsmart.learning.entity.LessonProgress;
import com.englishsmart.learning.entity.UserStat;
import com.englishsmart.learning.enums.LessonProgressStatus;
import com.englishsmart.learning.event.*;
import com.englishsmart.learning.listener.AfterCommitLearningEventListener;
import com.englishsmart.learning.repository.ExamAttemptRepository;
import com.englishsmart.learning.repository.LessonProgressRepository;
import com.englishsmart.learning.repository.UserStatRepository;
import com.englishsmart.learning.service.PlacementTestService;
import com.englishsmart.learning.service.impl.LearningPathServiceImpl;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.kafka.KafkaException;
import org.springframework.kafka.core.KafkaTemplate;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LearningKafkaEventFlowTest {

    @Mock
    private KafkaTemplate<String, Object> kafkaTemplate;

    @Mock
    private ApplicationEventPublisher applicationEventPublisher;

    @Mock
    private ContentServiceClient contentServiceClient;

    @Mock
    private LessonProgressRepository lessonProgressRepository;

    @Mock
    private UserStatRepository userStatRepository;

    @Mock
    private ExamAttemptRepository examAttemptRepository;

    @Mock
    private PlacementTestService placementTestService;

    @Mock
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("LearningEventPublisher: publishLessonCompletedEvent generates valid envelope with UUID, version 1, and dispatches domain event")
    void publishLessonCompletedEvent_ValidEnvelope() {
        LearningEventPublisher publisher = new LearningEventPublisher(applicationEventPublisher);

        LessonCompletedPayload payload = LessonCompletedPayload.builder()
                .lessonId(101L)
                .lessonTitle("Vocabulary Basics")
                .xpEarned(25)
                .coinsEarned(5)
                .newTotalXp(250L)
                .newLevel(1)
                .build();

        publisher.publishLessonCompletedEvent(99L, payload, "test-correlation-123");

        ArgumentCaptor<LessonCompletedDomainEvent> captor = ArgumentCaptor.forClass(LessonCompletedDomainEvent.class);
        verify(applicationEventPublisher, times(1)).publishEvent(captor.capture());

        LearningEventEnvelope<LessonCompletedPayload> envelope = captor.getValue().getEnvelope();
        assertNotNull(envelope.getEventId());
        // Verify UUID format
        assertDoesNotThrow(() -> UUID.fromString(envelope.getEventId()));
        assertEquals("LESSON_COMPLETED", envelope.getEventType());
        assertEquals(1, envelope.getVersion());
        assertEquals(99L, envelope.getUserId());
        assertEquals("test-correlation-123", envelope.getCorrelationId());
        assertNotNull(envelope.getOccurredAt());
        assertEquals(101L, envelope.getPayload().getLessonId());
        assertEquals(25, envelope.getPayload().getXpEarned());
    }

    @Test
    @DisplayName("LearningEventPublisher: publishSrsReviewEvent wraps SrsReviewResponseDTO into envelope and dispatches domain event")
    void publishSrsReviewEvent_ValidEnvelope() {
        LearningEventPublisher publisher = new LearningEventPublisher(applicationEventPublisher);

        SrsReviewResponseDTO responseDTO = SrsReviewResponseDTO.builder()
                .cardId(202L)
                .rating((short) 4)
                .repetitions(3)
                .intervalDays(6)
                .easeFactor(BigDecimal.valueOf(2.5))
                .nextDueDate(LocalDate.now().plusDays(6))
                .xpEarned(10)
                .currentStreak(5)
                .build();

        publisher.publishSrsReviewEvent(88L, responseDTO);

        ArgumentCaptor<SrsReviewCompletedDomainEvent> captor = ArgumentCaptor.forClass(SrsReviewCompletedDomainEvent.class);
        verify(applicationEventPublisher, times(1)).publishEvent(captor.capture());

        LearningEventEnvelope<SrsReviewCompletedPayload> envelope = captor.getValue().getEnvelope();
        assertNotNull(envelope.getEventId());
        assertDoesNotThrow(() -> UUID.fromString(envelope.getEventId()));
        assertEquals("SRS_REVIEW_COMPLETED", envelope.getEventType());
        assertEquals(1, envelope.getVersion());
        assertEquals(88L, envelope.getUserId());
        assertEquals(202L, envelope.getPayload().getCardId());
        assertEquals((short) 4, envelope.getPayload().getRating());
        assertEquals(5, envelope.getPayload().getCurrentStreak());
    }

    @Test
    @DisplayName("AfterCommitLearningEventListener: onLessonCompleted sends envelope to learning.lesson-completed.v1")
    void afterCommitListener_LessonCompleted_Success() {
        AfterCommitLearningEventListener listener = new AfterCommitLearningEventListener(kafkaTemplate);

        LessonCompletedPayload payload = LessonCompletedPayload.builder()
                .lessonId(55L)
                .lessonTitle("Grammar 1")
                .xpEarned(30)
                .build();

        LearningEventEnvelope<LessonCompletedPayload> envelope = LearningEventEnvelope.<LessonCompletedPayload>builder()
                .eventId(UUID.randomUUID().toString())
                .eventType("LESSON_COMPLETED")
                .version(1)
                .occurredAt(Instant.now())
                .userId(77L)
                .payload(payload)
                .build();

        listener.onLessonCompleted(new LessonCompletedDomainEvent(envelope));

        verify(kafkaTemplate, times(1)).send(
                eq(LearningKafkaTopics.LESSON_COMPLETED_V1),
                eq("77"),
                eq(envelope)
        );
    }

    @Test
    @DisplayName("AfterCommitLearningEventListener: onSrsReviewCompleted sends envelope to learning.srs-review-completed.v1")
    void afterCommitListener_SrsReviewCompleted_Success() {
        AfterCommitLearningEventListener listener = new AfterCommitLearningEventListener(kafkaTemplate);

        SrsReviewCompletedPayload payload = SrsReviewCompletedPayload.builder()
                .cardId(303L)
                .rating((short) 3)
                .currentStreak(2)
                .build();

        LearningEventEnvelope<SrsReviewCompletedPayload> envelope = LearningEventEnvelope.<SrsReviewCompletedPayload>builder()
                .eventId(UUID.randomUUID().toString())
                .eventType("SRS_REVIEW_COMPLETED")
                .version(1)
                .occurredAt(Instant.now())
                .userId(66L)
                .payload(payload)
                .build();

        listener.onSrsReviewCompleted(new SrsReviewCompletedDomainEvent(envelope));

        verify(kafkaTemplate, times(1)).send(
                eq(LearningKafkaTopics.SRS_REVIEW_COMPLETED_V1),
                eq("66"),
                eq(envelope)
        );
    }

    @Test
    @DisplayName("AfterCommitLearningEventListener: Kafka broker unavailable does NOT throw exception or crash caller")
    void afterCommitListener_KafkaDown_DoesNotThrow() {
        AfterCommitLearningEventListener listener = new AfterCommitLearningEventListener(kafkaTemplate);

        LearningEventEnvelope<LessonCompletedPayload> envelope = LearningEventEnvelope.<LessonCompletedPayload>builder()
                .eventId(UUID.randomUUID().toString())
                .eventType("LESSON_COMPLETED")
                .version(1)
                .occurredAt(Instant.now())
                .userId(77L)
                .payload(LessonCompletedPayload.builder().lessonId(1L).build())
                .build();

        // Simulate Kafka broker failure
        when(kafkaTemplate.send(anyString(), anyString(), any()))
                .thenThrow(new KafkaException("Kafka broker connection refused"));

        assertDoesNotThrow(() ->
                listener.onLessonCompleted(new LessonCompletedDomainEvent(envelope))
        );
    }

    @Test
    @DisplayName("LearningPathServiceImpl: completeLesson successfully saves progress and publishes lesson completed event")
    void learningPathService_CompleteLesson_PublishesEvent() {
        LearningEventPublisher publisherMock = mock(LearningEventPublisher.class);

        LearningPathServiceImpl service = new LearningPathServiceImpl(
                contentServiceClient,
                lessonProgressRepository,
                userStatRepository,
                examAttemptRepository,
                publisherMock,
                objectMapper,
                placementTestService
        );

        Long userId = 10L;
        String lessonId = "105";

        when(lessonProgressRepository.findByUserIdAndLessonId(userId, 105L))
                .thenReturn(Optional.of(LessonProgress.builder()
                        .userId(userId)
                        .lessonId(105L)
                        .status(LessonProgressStatus.IN_PROGRESS)
                        .build()));

        UserStat userStat = UserStat.builder()
                .userId(userId)
                .xpTotal(100L)
                .xpThisWeek(50)
                .coins(20)
                .level(1)
                .streakCurrent(3)
                .build();
        when(userStatRepository.findById(userId)).thenReturn(Optional.of(userStat));

        LessonCompletionResponseDTO response = service.completeLesson(userId, lessonId);

        assertTrue(response.getIsCompleted());
        assertEquals("105", response.getLessonId());
        assertEquals(30, response.getXpEarned());

        // Verify that publishLessonCompletedEvent was called with standard payload
        ArgumentCaptor<LessonCompletedPayload> payloadCaptor = ArgumentCaptor.forClass(LessonCompletedPayload.class);
        verify(publisherMock, times(1)).publishLessonCompletedEvent(eq(userId), payloadCaptor.capture(), isNull());

        LessonCompletedPayload captured = payloadCaptor.getValue();
        assertEquals(105L, captured.getLessonId());
        assertEquals(30, captured.getXpEarned());
        assertEquals(10, captured.getCoinsEarned());
        assertEquals(130L, captured.getNewTotalXp());
    }
}
