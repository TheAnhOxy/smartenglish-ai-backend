package com.englishsmart.notification.consumer;

import com.englishsmart.notification.dto.request.CreateNotificationRequest;
import com.englishsmart.notification.entity.ProcessedEvent;
import com.englishsmart.notification.event.LearningEventEnvelope;
import com.englishsmart.notification.event.LearningKafkaTopics;
import com.englishsmart.notification.event.SrsDueReminderPayload;
import com.englishsmart.notification.repository.ProcessedEventRepository;
import com.englishsmart.notification.service.ActivityLogService;
import com.englishsmart.notification.service.NotificationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Nhắc ôn flashcard hằng ngày: learning.srs-due-reminder.v1 → thông báo trong ứng dụng + thông báo đẩy. */
@ExtendWith(MockitoExtension.class)
class SrsDueReminderConsumerTest {

    @Mock private ProcessedEventRepository processedEventRepository;
    @Mock private NotificationService notificationService;
    @Mock private ActivityLogService activityLogService;
    @Spy private ObjectMapper objectMapper = new ObjectMapper().registerModule(new com.fasterxml.jackson.datatype.jsr310.JavaTimeModule());
    @InjectMocks private LearningEventConsumer consumer;

    private String message(String eventId, Integer version, Long userId, long due) throws Exception {
        return objectMapper.writeValueAsString(LearningEventEnvelope.<SrsDueReminderPayload>builder()
                .eventId(eventId).eventType("SRS_DUE_REMINDER").version(version).occurredAt(Instant.now()).userId(userId)
                .payload(SrsDueReminderPayload.builder().dueCount(due).reminderDate("2026-11-18").build()).build());
    }

    @Test
    @DisplayName("Có thẻ đến hạn: tạo thông báo IN_APP + PUSH, mở thẳng màn ôn tập, ghi nhận đã xử lý")
    void createsReminder() throws Exception {
        when(processedEventRepository.existsByEventId("srs-due-7-2026-11-18")).thenReturn(false);

        consumer.handleSrsDueReminder(message("srs-due-7-2026-11-18", 1, 7L, 12), LearningKafkaTopics.SRS_DUE_REMINDER_V1, "7");

        ArgumentCaptor<CreateNotificationRequest> req = ArgumentCaptor.forClass(CreateNotificationRequest.class);
        verify(notificationService).createNotification(req.capture());
        assertThat(req.getValue().getUserId()).isEqualTo(7L);
        assertThat(req.getValue().getContent()).contains("12 thẻ");
        assertThat(req.getValue().getChannel()).contains("IN_APP").contains("PUSH");
        assertThat(req.getValue().getType()).isEqualTo("REMINDER");
        assertThat(req.getValue().getTargetLink()).isEqualTo("/(student)/review/due");
        ArgumentCaptor<ProcessedEvent> saved = ArgumentCaptor.forClass(ProcessedEvent.class);
        verify(processedEventRepository).save(saved.capture());
        assertThat(saved.getValue().getEventId()).isEqualTo("srs-due-7-2026-11-18");
    }

    @Test
    @DisplayName("Sự kiện gửi lại cùng ngày: bỏ qua, không nhắc trùng")
    void duplicateSkipped() throws Exception {
        when(processedEventRepository.existsByEventId("srs-due-7-2026-11-18")).thenReturn(true);

        consumer.handleSrsDueReminder(message("srs-due-7-2026-11-18", 1, 7L, 12), null, null);

        verifyNoInteractions(notificationService);
        verify(processedEventRepository, never()).save(any());
    }

    @Test
    @DisplayName("Không còn thẻ đến hạn: không gửi thông báo nhưng vẫn ghi nhận đã xử lý")
    void zeroDueNoNotification() throws Exception {
        when(processedEventRepository.existsByEventId("srs-due-8-2026-11-18")).thenReturn(false);

        consumer.handleSrsDueReminder(message("srs-due-8-2026-11-18", 1, 8L, 0), null, null);

        verifyNoInteractions(notificationService);
        verify(processedEventRepository).save(any(ProcessedEvent.class));
    }

    @Test
    @DisplayName("Phiên bản sự kiện không hỗ trợ: bỏ qua")
    void unsupportedVersionSkipped() throws Exception {
        consumer.handleSrsDueReminder(message("srs-due-7-2026-11-18", 2, 7L, 3), null, null);
        verifyNoInteractions(notificationService);
        verify(processedEventRepository, never()).save(any());
    }

    @Test
    @DisplayName("JSON hỏng: ném lỗi để chuyển sang hàng đợi thư lỗi (DLT)")
    void malformedJsonGoesToDlt() {
        assertThatThrownBy(() -> consumer.handleSrsDueReminder("{not-json", null, null))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(notificationService);
    }
}
