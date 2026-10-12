package com.englishsmart.notification.dispatcher;

import com.englishsmart.notification.dispatcher.worker.ChannelDeliveryWorker;
import com.englishsmart.notification.entity.DeliveryAttempt;
import com.englishsmart.notification.entity.NotificationEvent;
import com.englishsmart.notification.enums.DeliveryStatus;
import com.englishsmart.notification.enums.NotificationChannel;
import com.englishsmart.notification.repository.DeliveryAttemptRepository;
import com.englishsmart.notification.repository.NotificationEventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationAsyncDispatcherTest {

    @Mock
    private DeliveryAttemptRepository deliveryRepository;

    @Mock
    private NotificationEventRepository eventRepository;

    @Mock
    private ChannelDeliveryWorker emailWorker;

    private RetryPolicy retryPolicy;
    private NotificationAsyncDispatcher dispatcher;

    @BeforeEach
    void setUp() {
        retryPolicy = new RetryPolicy();
        when(emailWorker.getChannel()).thenReturn(NotificationChannel.EMAIL);
        dispatcher = new NotificationAsyncDispatcher(
                deliveryRepository,
                eventRepository,
                retryPolicy,
                List.of(emailWorker)
        );
    }

    @Test
    @DisplayName("Dispatcher: Phân phối thành công khi worker không lỗi -> chuyển trạng thái SENT")
    void testDispatchPendingAttempts_Success() throws Exception {
        DeliveryAttempt attempt = DeliveryAttempt.builder()
                .id(1L)
                .eventId("evt-success-01")
                .recipientId(100L)
                .channel(NotificationChannel.EMAIL)
                .status(DeliveryStatus.QUEUED)
                .attemptCount(0)
                .build();

        NotificationEvent event = NotificationEvent.builder()
                .eventId("evt-success-01")
                .title("Welcome to SmartEnglish")
                .payload("{\"userEmail\":\"test@smartenglish.vn\"}")
                .build();

        when(deliveryRepository.findBatchForProcessing(any(OffsetDateTime.class), eq(20)))
                .thenReturn(List.of(attempt));
        when(eventRepository.findByEventId("evt-success-01")).thenReturn(Optional.of(event));

        doAnswer(invocation -> {
            DeliveryAttempt att = invocation.getArgument(0);
            att.setStatus(DeliveryStatus.SENT);
            att.setSentAt(OffsetDateTime.now());
            return null;
        }).when(emailWorker).deliver(any(DeliveryAttempt.class), any(NotificationEvent.class));

        dispatcher.dispatchPendingAttempts();

        assertEquals(DeliveryStatus.SENT, attempt.getStatus());
        assertNotNull(attempt.getSentAt());
        verify(emailWorker, times(1)).deliver(attempt, event);
    }

    @Test
    @DisplayName("Dispatcher: Worker ném lỗi lần 1 -> retry backoff và trạng thái vẫn QUEUED")
    void testDispatchPendingAttempts_WorkerThrows_RetriesWhenBelowMax() throws Exception {
        DeliveryAttempt attempt = DeliveryAttempt.builder()
                .id(2L)
                .eventId("evt-fail-retry")
                .recipientId(101L)
                .channel(NotificationChannel.EMAIL)
                .status(DeliveryStatus.QUEUED)
                .attemptCount(0)
                .build();

        NotificationEvent event = NotificationEvent.builder()
                .eventId("evt-fail-retry")
                .title("Test Failure")
                .payload("{}")
                .build();

        when(deliveryRepository.findBatchForProcessing(any(OffsetDateTime.class), eq(20)))
                .thenReturn(List.of(attempt));
        when(eventRepository.findByEventId("evt-fail-retry")).thenReturn(Optional.of(event));

        doThrow(new RuntimeException("SMTP Server timeout connection"))
                .when(emailWorker).deliver(any(DeliveryAttempt.class), any(NotificationEvent.class));

        dispatcher.dispatchPendingAttempts();

        assertEquals(DeliveryStatus.QUEUED, attempt.getStatus());
        assertEquals(1, attempt.getAttemptCount());
        assertNotNull(attempt.getNextRetryAt());
        assertTrue(attempt.getLastErrorMessage().contains("SMTP Server timeout connection"));
    }

    @Test
    @DisplayName("Dispatcher: Quá số lần thử lại tối đa -> chuyển sang FAILED / Dead-Letter")
    void testDispatchPendingAttempts_WorkerThrows_ExceedsMaxAttempts_MarksFailed() throws Exception {
        DeliveryAttempt attempt = DeliveryAttempt.builder()
                .id(3L)
                .eventId("evt-fail-max")
                .recipientId(102L)
                .channel(NotificationChannel.EMAIL)
                .status(DeliveryStatus.QUEUED)
                .attemptCount(2) // Lần thử này sẽ là lần thứ 3 (đạt MAX_ATTEMPTS)
                .build();

        NotificationEvent event = NotificationEvent.builder()
                .eventId("evt-fail-max")
                .title("Fatal error event")
                .payload("{}")
                .build();

        when(deliveryRepository.findBatchForProcessing(any(OffsetDateTime.class), eq(20)))
                .thenReturn(List.of(attempt));
        when(eventRepository.findByEventId("evt-fail-max")).thenReturn(Optional.of(event));

        doThrow(new RuntimeException("Permanent mailbox rejection"))
                .when(emailWorker).deliver(any(DeliveryAttempt.class), any(NotificationEvent.class));

        dispatcher.dispatchPendingAttempts();

        assertEquals(DeliveryStatus.FAILED, attempt.getStatus());
        assertEquals(3, attempt.getAttemptCount());
        assertNull(attempt.getNextRetryAt());
    }

    @Test
    @DisplayName("Dispatcher: Không tìm thấy NotificationEvent tương ứng -> Đánh dấu FAILED ngay")
    void testDispatchPendingAttempts_EventNotFound_MarksFailed() {
        DeliveryAttempt attempt = DeliveryAttempt.builder()
                .id(4L)
                .eventId("evt-missing")
                .recipientId(103L)
                .channel(NotificationChannel.EMAIL)
                .status(DeliveryStatus.QUEUED)
                .attemptCount(0)
                .build();

        when(deliveryRepository.findBatchForProcessing(any(OffsetDateTime.class), eq(20)))
                .thenReturn(List.of(attempt));
        when(eventRepository.findByEventId("evt-missing")).thenReturn(Optional.empty());

        dispatcher.dispatchPendingAttempts();

        assertEquals(DeliveryStatus.FAILED, attempt.getStatus());
        assertEquals("EVENT_NOT_FOUND", attempt.getLastErrorCode());
    }

    @Test
    @DisplayName("Recovery: Khôi phục các công việc bị kẹt PROCESSING quá 5 phút về QUEUED")
    void testRecoverStuckProcessingJobs_RecoversToQueued() {
        DeliveryAttempt stuckAttempt = DeliveryAttempt.builder()
                .id(5L)
                .eventId("evt-stuck-01")
                .recipientId(104L)
                .channel(NotificationChannel.EMAIL)
                .status(DeliveryStatus.PROCESSING)
                .attemptCount(0)
                .build();

        when(deliveryRepository.findStuckProcessingJobs(any(OffsetDateTime.class), eq(20)))
                .thenReturn(List.of(stuckAttempt));

        dispatcher.recoverStuckProcessingJobs();

        assertEquals(DeliveryStatus.QUEUED, stuckAttempt.getStatus());
        assertEquals(1, stuckAttempt.getAttemptCount());
        assertEquals("STUCK_PROCESSING_RECOVERED", stuckAttempt.getLastErrorCode());
        assertNotNull(stuckAttempt.getNextRetryAt());
    }

    @Test
    @DisplayName("RetryPolicy: Khử trùng thông tin nhạy cảm (password, token, secret) trong log lỗi")
    void testRetryPolicy_SanitizesSensitiveData() {
        Exception sensitiveException = new RuntimeException("Auth failed: password=mySuperSecretPass123 & token=eyJhbGciOiJIUzI1Ni");
        String sanitized = retryPolicy.sanitizeErrorMessage(sensitiveException);

        assertFalse(sanitized.contains("mySuperSecretPass123"));
        assertFalse(sanitized.contains("eyJhbGciOiJIUzI1Ni"));
        assertTrue(sanitized.contains("password=***"));
        assertTrue(sanitized.contains("token=***"));
    }
}
