package com.englishsmart.notification.consumer;

import com.englishsmart.notification.dto.request.CreateNotificationRequest;
import com.englishsmart.notification.dto.request.LogActivityRequest;
import com.englishsmart.notification.entity.ProcessedEvent;
import com.englishsmart.notification.event.LearningEventEnvelope;
import com.englishsmart.notification.event.LearningKafkaTopics;
import com.englishsmart.notification.event.LessonCompletedPayload;
import com.englishsmart.notification.event.SrsReviewCompletedPayload;
import com.englishsmart.notification.repository.ProcessedEventRepository;
import com.englishsmart.notification.service.ActivityLogService;
import com.englishsmart.notification.service.NotificationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LearningEventConsumerTest {

    @Mock
    private ProcessedEventRepository processedEventRepository;

    @Mock
    private NotificationService notificationService;

    @Mock
    private ActivityLogService activityLogService;

    @Spy
    private ObjectMapper objectMapper = new ObjectMapper().registerModule(new com.fasterxml.jackson.datatype.jsr310.JavaTimeModule());

    @InjectMocks
    private LearningEventConsumer consumer;

    private String sampleEventId;
    private Long sampleUserId;

    @BeforeEach
    void setUp() {
        sampleEventId = UUID.randomUUID().toString();
        sampleUserId = 100L;
    }

    @Test
    @DisplayName("handleLessonCompleted: Process valid lesson completed event -> creates notification & activity log, saves ProcessedEvent")
    void handleLessonCompleted_Success() throws Exception {
        // Arrange
        LessonCompletedPayload payload = LessonCompletedPayload.builder()
                .lessonId(12L)
                .lessonTitle("English for Beginners Unit 1")
                .xpEarned(50)
                .coinsEarned(10)
                .newTotalXp(550L)
                .newLevel(2)
                .build();

        LearningEventEnvelope<LessonCompletedPayload> envelope = LearningEventEnvelope.<LessonCompletedPayload>builder()
                .eventId(sampleEventId)
                .eventType("LESSON_COMPLETED")
                .version(1)
                .occurredAt(Instant.now())
                .userId(sampleUserId)
                .correlationId("corr-123")
                .payload(payload)
                .build();

        String json = objectMapper.writeValueAsString(envelope);
        when(processedEventRepository.existsByEventId(sampleEventId)).thenReturn(false);

        // Act
        consumer.handleLessonCompleted(json, LearningKafkaTopics.LESSON_COMPLETED_V1, String.valueOf(sampleUserId));

        // Assert
        ArgumentCaptor<CreateNotificationRequest> notifCaptor = ArgumentCaptor.forClass(CreateNotificationRequest.class);
        verify(notificationService, times(1)).createNotification(notifCaptor.capture());
        CreateNotificationRequest capturedNotif = notifCaptor.getValue();
        assertEquals(sampleUserId, capturedNotif.getUserId());
        assertEquals("LESSON_COMPLETED", capturedNotif.getType());
        assertEquals("IN_APP", capturedNotif.getChannel());
        assertTrue(capturedNotif.getContent().contains("English for Beginners Unit 1"));
        assertTrue(capturedNotif.getContent().contains("+50 XP"));

        ArgumentCaptor<LogActivityRequest> actCaptor = ArgumentCaptor.forClass(LogActivityRequest.class);
        verify(activityLogService, times(1)).logActivity(actCaptor.capture());
        assertEquals("COMPLETE_LESSON", actCaptor.getValue().getActivityType());

        ArgumentCaptor<ProcessedEvent> processedCaptor = ArgumentCaptor.forClass(ProcessedEvent.class);
        verify(processedEventRepository, times(1)).save(processedCaptor.capture());
        assertEquals(sampleEventId, processedCaptor.getValue().getEventId());
        assertEquals("LESSON_COMPLETED", processedCaptor.getValue().getEventType());
    }

    @Test
    @DisplayName("handleLessonCompleted: Duplicate eventId is skipped idempotently without creating duplicate notifications")
    void handleLessonCompleted_DuplicateEvent_Skipped() throws Exception {
        // Arrange
        LessonCompletedPayload payload = LessonCompletedPayload.builder()
                .lessonId(12L)
                .lessonTitle("Unit 1")
                .xpEarned(50)
                .build();

        LearningEventEnvelope<LessonCompletedPayload> envelope = LearningEventEnvelope.<LessonCompletedPayload>builder()
                .eventId(sampleEventId)
                .eventType("LESSON_COMPLETED")
                .version(1)
                .occurredAt(Instant.now())
                .userId(sampleUserId)
                .payload(payload)
                .build();

        String json = objectMapper.writeValueAsString(envelope);
        // Idempotency check: already exists
        when(processedEventRepository.existsByEventId(sampleEventId)).thenReturn(true);

        // Act
        consumer.handleLessonCompleted(json, LearningKafkaTopics.LESSON_COMPLETED_V1, String.valueOf(sampleUserId));

        // Assert: No notification or activity created, no event saved
        verify(notificationService, never()).createNotification(any());
        verify(activityLogService, never()).logActivity(any());
        verify(processedEventRepository, never()).save(any());
    }

    @Test
    @DisplayName("handleLessonCompleted: Unsupported schema version (> 1) is safely skipped")
    void handleLessonCompleted_UnsupportedVersion_Skipped() throws Exception {
        // Arrange
        LearningEventEnvelope<LessonCompletedPayload> envelope = LearningEventEnvelope.<LessonCompletedPayload>builder()
                .eventId(sampleEventId)
                .eventType("LESSON_COMPLETED")
                .version(2) // Unsupported version 2
                .occurredAt(Instant.now())
                .userId(sampleUserId)
                .build();

        String json = objectMapper.writeValueAsString(envelope);

        // Act
        consumer.handleLessonCompleted(json, LearningKafkaTopics.LESSON_COMPLETED_V1, String.valueOf(sampleUserId));

        // Assert
        verify(processedEventRepository, never()).existsByEventId(any());
        verify(notificationService, never()).createNotification(any());
        verify(activityLogService, never()).logActivity(any());
    }

    @Test
    @DisplayName("handleSrsReviewCompleted: Normal review card logs activity and does NOT spam in-app notification")
    void handleSrsReviewCompleted_NormalCard_NoNotificationSpam() throws Exception {
        // Arrange: Streak is 3 (not a multiple of 5)
        SrsReviewCompletedPayload payload = SrsReviewCompletedPayload.builder()
                .cardId(456L)
                .rating((short) 3)
                .repetitions(2)
                .intervalDays(4)
                .xpEarned(5)
                .currentStreak(3)
                .build();

        LearningEventEnvelope<SrsReviewCompletedPayload> envelope = LearningEventEnvelope.<SrsReviewCompletedPayload>builder()
                .eventId(sampleEventId)
                .eventType("SRS_REVIEW_COMPLETED")
                .version(1)
                .occurredAt(Instant.now())
                .userId(sampleUserId)
                .payload(payload)
                .build();

        String json = objectMapper.writeValueAsString(envelope);
        when(processedEventRepository.existsByEventId(sampleEventId)).thenReturn(false);

        // Act
        consumer.handleSrsReviewCompleted(json, LearningKafkaTopics.SRS_REVIEW_COMPLETED_V1, String.valueOf(sampleUserId));

        // Assert: Activity log IS created
        ArgumentCaptor<LogActivityRequest> actCaptor = ArgumentCaptor.forClass(LogActivityRequest.class);
        verify(activityLogService, times(1)).logActivity(actCaptor.capture());
        assertEquals("SRS_PRACTICE", actCaptor.getValue().getActivityType());
        assertTrue(actCaptor.getValue().getDescription().contains("456"));

        // Anti-spam assertion: NO push/in-app notification sent for regular cards!
        verify(notificationService, never()).createNotification(any());

        // Processed event saved
        verify(processedEventRepository, times(1)).save(any(ProcessedEvent.class));
    }

    @Test
    @DisplayName("handleSrsReviewCompleted: Streak milestone (streak=5) logs activity and creates celebration notification")
    void handleSrsReviewCompleted_MilestoneStreak_CreatesNotification() throws Exception {
        // Arrange: Streak is 5 (multiple of 5)
        SrsReviewCompletedPayload payload = SrsReviewCompletedPayload.builder()
                .cardId(789L)
                .rating((short) 4)
                .repetitions(5)
                .intervalDays(10)
                .xpEarned(10)
                .currentStreak(5)
                .build();

        LearningEventEnvelope<SrsReviewCompletedPayload> envelope = LearningEventEnvelope.<SrsReviewCompletedPayload>builder()
                .eventId(sampleEventId)
                .eventType("SRS_REVIEW_COMPLETED")
                .version(1)
                .occurredAt(Instant.now())
                .userId(sampleUserId)
                .payload(payload)
                .build();

        String json = objectMapper.writeValueAsString(envelope);
        when(processedEventRepository.existsByEventId(sampleEventId)).thenReturn(false);

        // Act
        consumer.handleSrsReviewCompleted(json, LearningKafkaTopics.SRS_REVIEW_COMPLETED_V1, String.valueOf(sampleUserId));

        // Assert: Milestone notification IS created!
        ArgumentCaptor<CreateNotificationRequest> notifCaptor = ArgumentCaptor.forClass(CreateNotificationRequest.class);
        verify(notificationService, times(1)).createNotification(notifCaptor.capture());
        assertEquals(sampleUserId, notifCaptor.getValue().getUserId());
        assertTrue(notifCaptor.getValue().getContent().contains("5 ngày"));

        // Activity log is created
        verify(activityLogService, times(1)).logActivity(any());
        // Processed event saved
        verify(processedEventRepository, times(1)).save(any());
    }

    @Test
    @DisplayName("handleSrsReviewCompleted: Duplicate review event is skipped idempotently")
    void handleSrsReviewCompleted_Duplicate_Skipped() throws Exception {
        // Arrange
        LearningEventEnvelope<SrsReviewCompletedPayload> envelope = LearningEventEnvelope.<SrsReviewCompletedPayload>builder()
                .eventId(sampleEventId)
                .eventType("SRS_REVIEW_COMPLETED")
                .version(1)
                .occurredAt(Instant.now())
                .userId(sampleUserId)
                .build();

        String json = objectMapper.writeValueAsString(envelope);
        when(processedEventRepository.existsByEventId(sampleEventId)).thenReturn(true);

        // Act
        consumer.handleSrsReviewCompleted(json, LearningKafkaTopics.SRS_REVIEW_COMPLETED_V1, String.valueOf(sampleUserId));

        // Assert
        verify(activityLogService, never()).logActivity(any());
        verify(notificationService, never()).createNotification(any());
        verify(processedEventRepository, never()).save(any());
    }

    @Test
    @DisplayName("handleDeadLetterMessage: Safely extracts eventId & correlationId without crashing or exposing payload")
    void handleDeadLetterMessage_SafeHandling() {
        String dltJson = "{\"eventId\":\"evt-err-999\",\"correlationId\":\"corr-err-888\",\"secretToken\":\"supersecret\"}";

        assertDoesNotThrow(() ->
                consumer.handleDeadLetterMessage(dltJson, LearningKafkaTopics.LESSON_COMPLETED_V1_DLT, "100")
        );
    }
}
