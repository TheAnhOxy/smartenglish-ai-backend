package com.englishsmart.notification.dispatcher.worker;

import com.englishsmart.notification.dispatcher.sse.SseEmitterRegistry;
import com.englishsmart.notification.entity.DeliveryAttempt;
import com.englishsmart.notification.entity.NotificationEvent;
import com.englishsmart.notification.enums.DeliveryStatus;
import com.englishsmart.notification.enums.NotificationChannel;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WebDeliveryWorkerTest {

    @Mock
    private SseEmitterRegistry sseRegistry;

    @InjectMocks
    private WebDeliveryWorker webDeliveryWorker;

    @Test
    @DisplayName("WebWorker: Kênh là WEB")
    void testGetChannel() {
        assertEquals(NotificationChannel.WEB, webDeliveryWorker.getChannel());
    }

    @Test
    @DisplayName("WebWorker: Khi người dùng online SSE -> Chuyển trạng thái DELIVERED")
    void testDeliver_UserOnline_SetsStatusDelivered() throws Exception {
        DeliveryAttempt attempt = DeliveryAttempt.builder()
                .id(1L)
                .eventId("evt-web-01")
                .recipientId(50L)
                .channel(NotificationChannel.WEB)
                .status(DeliveryStatus.QUEUED)
                .build();

        NotificationEvent event = NotificationEvent.builder()
                .eventId("evt-web-01")
                .title("Thông báo bài tập mới")
                .body("Bạn có bài tập cần hoàn thành")
                .targetLink("/app/bai-tap/123")
                .templateKey("HOMEWORK_ASSIGNED")
                .build();

        when(sseRegistry.sendToUser(eq(50L), eq("NOTIFICATION"), any())).thenReturn(true);

        webDeliveryWorker.deliver(attempt, event);

        assertEquals(DeliveryStatus.DELIVERED, attempt.getStatus());
        assertEquals("WEB_SSE", attempt.getProvider());
        assertNotNull(attempt.getSentAt());
        verify(sseRegistry).sendToUser(eq(50L), eq("NOTIFICATION"), any());
    }

    @Test
    @DisplayName("WebWorker: Khi người dùng offline SSE -> Chuyển trạng thái SENT (Lưu durable inbox)")
    void testDeliver_UserOffline_SetsStatusSent() throws Exception {
        DeliveryAttempt attempt = DeliveryAttempt.builder()
                .id(2L)
                .eventId("evt-web-02")
                .recipientId(51L)
                .channel(NotificationChannel.WEB)
                .status(DeliveryStatus.QUEUED)
                .build();

        NotificationEvent event = NotificationEvent.builder()
                .eventId("evt-web-02")
                .title("Thông báo nhắc nhở")
                .body("Đừng quên học tiếng Anh hôm nay")
                .build();

        when(sseRegistry.sendToUser(eq(51L), eq("NOTIFICATION"), any())).thenReturn(false);

        webDeliveryWorker.deliver(attempt, event);

        assertEquals(DeliveryStatus.SENT, attempt.getStatus());
        assertEquals("WEB_SSE", attempt.getProvider());
        assertNotNull(attempt.getSentAt());
    }
}
