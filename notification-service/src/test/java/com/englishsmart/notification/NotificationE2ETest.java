package com.englishsmart.notification;

import com.englishsmart.notification.dispatcher.NotificationAsyncDispatcher;
import com.englishsmart.notification.dispatcher.RetryPolicy;
import com.englishsmart.notification.dispatcher.worker.ChannelDeliveryWorker;
import com.englishsmart.notification.dto.request.CanonicalNotificationIntent;
import com.englishsmart.notification.dto.response.DeliveryAttemptResponse;
import com.englishsmart.notification.entity.*;
import com.englishsmart.notification.enums.*;
import com.englishsmart.notification.repository.*;
import com.englishsmart.notification.service.impl.NotificationCoreServiceImpl;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;

import java.time.OffsetDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationE2ETest {

    @Mock
    private NotificationEventRepository eventRepository;

    @Mock
    private DeliveryAttemptRepository deliveryRepository;

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private NotificationUserSettingRepository userSettingRepository;

    @Mock
    private NotificationTemplateRepository templateRepository;

    @Mock
    private UserActivityLogRepository activityLogRepository;

    @Mock
    private ChannelDeliveryWorker inAppWorker;

    @Mock
    private ChannelDeliveryWorker pushWorker;

    @Mock
    private ChannelDeliveryWorker emailWorker;

    private NotificationCoreServiceImpl coreService;
    private NotificationAsyncDispatcher dispatcher;
    private RetryPolicy retryPolicy;
    private ObjectMapper objectMapper;
    private ModelMapper modelMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        modelMapper = new ModelMapper();
        retryPolicy = new RetryPolicy();

        coreService = new NotificationCoreServiceImpl(
                eventRepository,
                deliveryRepository,
                notificationRepository,
                userSettingRepository,
                templateRepository,
                activityLogRepository,
                objectMapper,
                modelMapper,
                org.mockito.Mockito.mock(com.englishsmart.notification.dispatcher.ImmediateDispatchTrigger.class)
        );

        lenient().when(inAppWorker.getChannel()).thenReturn(NotificationChannel.IN_APP);
        lenient().when(pushWorker.getChannel()).thenReturn(NotificationChannel.PUSH);
        lenient().when(emailWorker.getChannel()).thenReturn(NotificationChannel.EMAIL);

        lenient().when(eventRepository.save(any(NotificationEvent.class))).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(deliveryRepository.save(any(DeliveryAttempt.class))).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(deliveryRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> {
            Notification n = inv.getArgument(0);
            n.setId(1001L);
            return n;
        });

        dispatcher = new NotificationAsyncDispatcher(
                deliveryRepository,
                eventRepository,
                retryPolicy,
                List.of(inAppWorker, pushWorker, emailWorker)
        );
    }

    @Test
    @DisplayName("E2E: Luồng phát Canonical Intent -> Fan-out đa kênh -> Dispatcher giao thành công")
    void testEndToEnd_IntentFanOutAndDispatchSuccess() throws Exception {
        Long userId = 55L;
        String eventId = "evt-e2e-order-999";

        // 1. Giả lập cài đặt người dùng bật cả 3 kênh
        NotificationUserSetting userSetting = NotificationUserSetting.builder()
                .userId(userId)
                .inAppEnabled(true)
                .pushEnabled(true)
                .emailEnabled(true)
                .quietHoursStart((short) 23)
                .quietHoursEnd((short) 6)
                .build();
        when(userSettingRepository.findByUserId(userId)).thenReturn(Optional.of(userSetting));

        // 2. Không có duplicate event trước đó
        when(eventRepository.findByEventId(eventId)).thenReturn(Optional.empty());

        // 3. Khởi tạo Canonical Notification Intent từ Payment Service
        CanonicalNotificationIntent intent = CanonicalNotificationIntent.builder()
                .eventId(eventId)
                .producer("PAYMENT")
                .notificationType("PAYMENT_RECEIPT")
                .recipientId(userId)
                .templateKey("payment_receipt")
                .title("Biên lai thanh toán thành công gói Giảng Viên Pro")
                .body("Bạn đã thanh toán thành công 399,000 VNĐ. Mã hóa đơn: INV-999")
                .payload(Map.of("planName", "Giảng Viên Pro", "amount", "399000", "invoiceNo", "INV-999"))
                .targetLink("/transactions")
                .channels(Set.of(NotificationChannel.IN_APP, NotificationChannel.PUSH, NotificationChannel.EMAIL))
                .priority(NotificationPriority.HIGH)
                .isMandatory(true)
                .build();

        // 4. Core Service tiếp nhận intent và fan-out sang 3 kênh
        List<DeliveryAttemptResponse> responses = coreService.processIntent(intent);
        assertEquals(3, responses.size(), "Phải sinh đủ 3 delivery attempts cho 3 kênh");

        // 5. Kiểm tra Dispatcher quét batch và giao thành công
        DeliveryAttempt attemptInApp = DeliveryAttempt.builder()
                .id(101L)
                .eventId(eventId)
                .recipientId(userId)
                .channel(NotificationChannel.IN_APP)
                .status(DeliveryStatus.QUEUED)
                .attemptCount(0)
                .build();

        NotificationEvent event = NotificationEvent.builder()
                .eventId(eventId)
                .recipientId(userId)
                .title("Biên lai thanh toán")
                .body("Thanh toán thành công")
                .build();

        when(deliveryRepository.findBatchForProcessing(any(OffsetDateTime.class), eq(20)))
                .thenReturn(List.of(attemptInApp));
        when(eventRepository.findByEventId(eventId)).thenReturn(Optional.of(event));

        doAnswer(inv -> {
            DeliveryAttempt da = inv.getArgument(0);
            da.setStatus(DeliveryStatus.SENT);
            da.setAttemptCount(da.getAttemptCount() + 1);
            return null;
        }).when(inAppWorker).deliver(any(), any());

        dispatcher.dispatchPendingAttempts();

        // Verify worker inAppWorker được gọi và trạng thái chuyển sang SENT
        verify(inAppWorker).deliver(eq(attemptInApp), eq(event));
        assertEquals(DeliveryStatus.SENT, attemptInApp.getStatus());
        assertEquals(1, attemptInApp.getAttemptCount());
    }

    @Test
    @DisplayName("E2E: Idempotency bảo vệ duplicate eventId không bị gửi 2 lần")
    void testEndToEnd_IdempotencyDeduplication() {
        String eventId = "evt-duplicate-check";
        NotificationEvent existing = NotificationEvent.builder()
                .eventId(eventId)
                .recipientId(10L)
                .title("Duplicate Event")
                .build();

        DeliveryAttempt existingAttempt = DeliveryAttempt.builder()
                .id(88L)
                .eventId(eventId)
                .channel(NotificationChannel.IN_APP)
                .status(DeliveryStatus.SENT)
                .build();

        when(eventRepository.findByEventId(eventId)).thenReturn(Optional.of(existing));
        when(deliveryRepository.findByEventId(eventId)).thenReturn(List.of(existingAttempt));

        CanonicalNotificationIntent duplicateIntent = CanonicalNotificationIntent.builder()
                .eventId(eventId)
                .producer("PAYMENT")
                .notificationType("PAYMENT_RECEIPT")
                .recipientId(10L)
                .title("Duplicate Event")
                .channels(Set.of(NotificationChannel.IN_APP))
                .build();

        List<DeliveryAttemptResponse> result = coreService.processIntent(duplicateIntent);

        assertEquals(1, result.size());
        assertEquals(DeliveryStatus.SENT, result.get(0).getStatus());
        verify(eventRepository, never()).save(any());
    }

    @Test
    @DisplayName("E2E: Phân loại thông báo bắt buộc (isMandatory) bỏ qua Quiet Hours")
    void testEndToEnd_MandatoryBypassesQuietHours() {
        Long userId = 77L;
        String eventId = "evt-otp-urgent";

        // Cài đặt đang trong giờ yên tĩnh (Quiet Hours)
        NotificationUserSetting quietSetting = NotificationUserSetting.builder()
                .userId(userId)
                .inAppEnabled(true)
                .pushEnabled(true)
                .emailEnabled(true)
                .quietHoursStart((short) 0)
                .quietHoursEnd((short) 23) // Bao phủ cả ngày
                .build();

        when(userSettingRepository.findByUserId(userId)).thenReturn(Optional.of(quietSetting));
        when(eventRepository.findByEventId(eventId)).thenReturn(Optional.empty());

        // OTP khẩn cấp với isMandatory = true
        CanonicalNotificationIntent otpIntent = CanonicalNotificationIntent.builder()
                .eventId(eventId)
                .producer("AUTH")
                .notificationType("AUTH_OTP")
                .recipientId(userId)
                .title("Mã OTP khẩn cấp")
                .body("Mã xác thực của bạn là: 889922")
                .channels(Set.of(NotificationChannel.PUSH))
                .priority(NotificationPriority.HIGH)
                .isMandatory(true) // Bắt buộc
                .build();

        List<DeliveryAttemptResponse> res = coreService.processIntent(otpIntent);

        assertEquals(1, res.size());
        assertEquals(DeliveryStatus.QUEUED, res.get(0).getStatus(), "Mandatory event phải được QUEUED chứ không bị SUPPRESSED");
    }

    @Test
    @DisplayName("E2E: Cơ chế Retry với Exponential Backoff khi gặp lỗi tạm thời và chuyển FAILED sau 3 lần")
    void testEndToEnd_RetryPipelineAndMaxAttemptsExceeded() throws Exception {
        String eventId = "evt-flaky-worker";
        DeliveryAttempt attempt = DeliveryAttempt.builder()
                .id(202L)
                .eventId(eventId)
                .recipientId(99L)
                .channel(NotificationChannel.EMAIL)
                .status(DeliveryStatus.QUEUED)
                .attemptCount(2) // Lần thử thứ 3
                .build();

        NotificationEvent event = NotificationEvent.builder()
                .eventId(eventId)
                .recipientId(99L)
                .title("Retry Test")
                .build();

        when(deliveryRepository.findBatchForProcessing(any(OffsetDateTime.class), eq(20)))
                .thenReturn(List.of(attempt));
        when(eventRepository.findByEventId(eventId)).thenReturn(Optional.of(event));

        // Giả lập worker quăng Exception
        doThrow(new RuntimeException("SMTP Connection timed out")).when(emailWorker).deliver(any(), any());

        dispatcher.dispatchPendingAttempts();

        // Đã đạt 3 lần thử -> Phải chuyển sang FAILED và lưu sanitized error message
        assertEquals(3, attempt.getAttemptCount());
        assertEquals(DeliveryStatus.FAILED, attempt.getStatus());
        assertEquals("RuntimeException", attempt.getLastErrorCode());
        assertTrue(attempt.getLastErrorMessage().contains("SMTP Connection timed out"));
    }

    @Test
    @DisplayName("E2E: Phục hồi công việc bị kẹt (Stuck Jobs) quá 5 phút")
    void testEndToEnd_RecoverStuckJobs() {
        DeliveryAttempt stuckJob = DeliveryAttempt.builder()
                .id(303L)
                .eventId("evt-stuck")
                .channel(NotificationChannel.PUSH)
                .status(DeliveryStatus.PROCESSING)
                .attemptCount(1)
                .build();

        when(deliveryRepository.findStuckProcessingJobs(any(OffsetDateTime.class), eq(20)))
                .thenReturn(List.of(stuckJob));

        dispatcher.recoverStuckProcessingJobs();

        assertEquals(DeliveryStatus.QUEUED, stuckJob.getStatus(), "Công việc bị kẹt phải được khôi phục về QUEUED");
        verify(deliveryRepository).save(stuckJob);
    }
}
