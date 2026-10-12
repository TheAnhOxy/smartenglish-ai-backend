package com.englishsmart.notification.dispatcher.worker;

import com.englishsmart.notification.entity.DeliveryAttempt;
import com.englishsmart.notification.entity.NotificationEvent;
import com.englishsmart.notification.enums.DeliveryStatus;
import com.englishsmart.notification.enums.NotificationChannel;
import com.englishsmart.notification.repository.PushTokenRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PushDeliveryWorkerTest {

    @Mock
    private PushTokenRepository pushTokenRepository;

    @Spy
    private ObjectMapper objectMapper = new ObjectMapper();

    @InjectMocks
    private PushDeliveryWorker pushDeliveryWorker;

    @Test
    @DisplayName("PushWorker: Kênh là PUSH")
    void testGetChannel() {
        assertEquals(NotificationChannel.PUSH, pushDeliveryWorker.getChannel());
    }

    @Test
    @DisplayName("PushWorker: Khi user chưa có push token -> SUPPRESSED và ghi mã lỗi")
    void testDeliver_NoActiveTokens_SuppressesDelivery() throws Exception {
        DeliveryAttempt attempt = DeliveryAttempt.builder()
                .id(10L)
                .eventId("evt-push-01")
                .recipientId(99L)
                .channel(NotificationChannel.PUSH)
                .status(DeliveryStatus.QUEUED)
                .build();

        NotificationEvent event = NotificationEvent.builder()
                .eventId("evt-push-01")
                .title("Nhắc nhở học tập")
                .body("Đến giờ luyện phát âm rồi bạn ơi!")
                .build();

        when(pushTokenRepository.findByUserIdAndIsActiveTrue(99L)).thenReturn(Collections.emptyList());

        pushDeliveryWorker.deliver(attempt, event);

        assertEquals(DeliveryStatus.SUPPRESSED, attempt.getStatus());
        assertEquals("NO_ACTIVE_PUSH_TOKEN", attempt.getLastErrorCode());
    }
}
