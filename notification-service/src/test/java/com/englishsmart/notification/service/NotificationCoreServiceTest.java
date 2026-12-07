package com.englishsmart.notification.service;

import com.englishsmart.notification.dto.request.CanonicalNotificationIntent;
import com.englishsmart.notification.dto.request.UpdateUserSettingsRequest;
import com.englishsmart.notification.dto.response.DeliveryAttemptResponse;
import com.englishsmart.notification.dto.response.UserSettingsResponse;
import com.englishsmart.notification.entity.*;
import com.englishsmart.notification.enums.DeliveryStatus;
import com.englishsmart.notification.enums.NotificationChannel;
import com.englishsmart.notification.repository.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationCoreServiceTest {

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

    @Spy
    private ObjectMapper objectMapper = new ObjectMapper();

    @Spy
    private org.modelmapper.ModelMapper modelMapper = new org.modelmapper.ModelMapper();

    @Mock
    private com.englishsmart.notification.dispatcher.ImmediateDispatchTrigger immediateDispatchTrigger;

    @InjectMocks
    private com.englishsmart.notification.service.impl.NotificationCoreServiceImpl coreService;

    private final Long testUserId = 100L;

    @BeforeEach
    void setUp() {
    }

    @Test
    @DisplayName("Idempotency: Replay cùng một eventId không tạo bản ghi trùng lặp")
    void testProcessIntent_IdempotentReplay_DoesNotDuplicate() {
        String eventId = "evt-order-success-12345";
        CanonicalNotificationIntent intent = CanonicalNotificationIntent.builder()
                .eventId(eventId)
                .recipientId(testUserId)
                .title("Thanh toán thành công")
                .body("Cảm ơn bạn")
                .channels(Set.of(NotificationChannel.IN_APP))
                .build();

        NotificationEvent existingEvent = NotificationEvent.builder()
                .eventId(eventId)
                .recipientId(testUserId)
                .title("Thanh toán thành công")
                .build();

        DeliveryAttempt existingAttempt = DeliveryAttempt.builder()
                .id(1L)
                .eventId(eventId)
                .recipientId(testUserId)
                .channel(NotificationChannel.IN_APP)
                .status(DeliveryStatus.DELIVERED)
                .build();

        when(eventRepository.findByEventId(eventId)).thenReturn(Optional.of(existingEvent));
        when(deliveryRepository.findByEventId(eventId)).thenReturn(List.of(existingAttempt));

        List<DeliveryAttemptResponse> responses = coreService.processIntent(intent);

        assertEquals(1, responses.size());
        assertEquals(DeliveryStatus.DELIVERED, responses.get(0).getStatus());
        verify(eventRepository, never()).save(any());
        verify(deliveryRepository, never()).saveAll(any());
    }

    @Test
    @DisplayName("Fan-out độc lập: IN_APP lưu ngay inbox record DELIVERED, EMAIL xếp hàng QUEUED")
    void testProcessIntent_FanOutIndependentChannels() {
        String eventId = "evt-homework-999";
        CanonicalNotificationIntent intent = CanonicalNotificationIntent.builder()
                .eventId(eventId)
                .recipientId(testUserId)
                .title("Bài tập mới")
                .body("Hãy làm bài tập nhé")
                .channels(Set.of(NotificationChannel.IN_APP, NotificationChannel.EMAIL))
                .build();

        NotificationUserSetting setting = NotificationUserSetting.builder()
                .userId(testUserId)
                .notificationEnabled(true)
                .inAppEnabled(true)
                .emailEnabled(true)
                .build();

        when(eventRepository.findByEventId(eventId)).thenReturn(Optional.empty());
        when(eventRepository.save(any(NotificationEvent.class))).thenAnswer(i -> i.getArgument(0));
        when(userSettingRepository.findByUserId(testUserId)).thenReturn(Optional.of(setting));

        Notification mockInbox = Notification.builder().id(55L).userId(testUserId).build();
        when(notificationRepository.save(any(Notification.class))).thenReturn(mockInbox);
        when(deliveryRepository.saveAll(anyList())).thenAnswer(i -> i.getArgument(0));

        List<DeliveryAttemptResponse> responses = coreService.processIntent(intent);

        assertEquals(2, responses.size());

        DeliveryAttemptResponse inAppAttempt = responses.stream()
                .filter(r -> r.getChannel() == NotificationChannel.IN_APP)
                .findFirst()
                .orElseThrow();
        assertEquals(DeliveryStatus.DELIVERED, inAppAttempt.getStatus());
        assertEquals("SYSTEM_INBOX", inAppAttempt.getProvider());
        assertEquals(55L, inAppAttempt.getNotificationId());

        DeliveryAttemptResponse emailAttempt = responses.stream()
                .filter(r -> r.getChannel() == NotificationChannel.EMAIL)
                .findFirst()
                .orElseThrow();
        assertEquals(DeliveryStatus.QUEUED, emailAttempt.getStatus());
        assertEquals("SPRING_MAIL", emailAttempt.getProvider());
    }

    @Test
    @DisplayName("User Preference: Tắt email thì delivery attempt EMAIL bị SUPPRESSED")
    void testProcessIntent_UserDisabledEmail_DeliverySuppressed() {
        String eventId = "evt-marketing-888";
        CanonicalNotificationIntent intent = CanonicalNotificationIntent.builder()
                .eventId(eventId)
                .recipientId(testUserId)
                .title("Khuyến mãi")
                .body("Giảm 50%")
                .channels(Set.of(NotificationChannel.EMAIL))
                .isMandatory(false)
                .build();

        NotificationUserSetting setting = NotificationUserSetting.builder()
                .userId(testUserId)
                .notificationEnabled(true)
                .emailEnabled(false) // Tắt email
                .build();

        when(eventRepository.findByEventId(eventId)).thenReturn(Optional.empty());
        when(eventRepository.save(any(NotificationEvent.class))).thenAnswer(i -> i.getArgument(0));
        when(userSettingRepository.findByUserId(testUserId)).thenReturn(Optional.of(setting));
        when(deliveryRepository.saveAll(anyList())).thenAnswer(i -> i.getArgument(0));

        List<DeliveryAttemptResponse> responses = coreService.processIntent(intent);

        assertEquals(1, responses.size());
        assertEquals(DeliveryStatus.SUPPRESSED, responses.get(0).getStatus());
        assertEquals("CHANNEL_PREFERENCE_DISABLED", responses.get(0).getLastErrorCode());
    }

    @Test
    @DisplayName("Mandatory Override: Notification bắt buộc (bảo mật/thanh toán) vẫn gửi dù tắt preference")
    void testProcessIntent_MandatoryNotification_BypassesPreference() {
        String eventId = "evt-security-alert";
        CanonicalNotificationIntent intent = CanonicalNotificationIntent.builder()
                .eventId(eventId)
                .recipientId(testUserId)
                .title("Mã OTP Đăng nhập")
                .body("Mã của bạn là 123456")
                .channels(Set.of(NotificationChannel.EMAIL))
                .isMandatory(true) // Bắt buộc
                .build();

        NotificationUserSetting setting = NotificationUserSetting.builder()
                .userId(testUserId)
                .notificationEnabled(false) // Người dùng đã tắt hết
                .emailEnabled(false)
                .build();

        when(eventRepository.findByEventId(eventId)).thenReturn(Optional.empty());
        when(eventRepository.save(any(NotificationEvent.class))).thenAnswer(i -> i.getArgument(0));
        when(userSettingRepository.findByUserId(testUserId)).thenReturn(Optional.of(setting));
        when(deliveryRepository.saveAll(anyList())).thenAnswer(i -> i.getArgument(0));

        List<DeliveryAttemptResponse> responses = coreService.processIntent(intent);

        assertEquals(1, responses.size());
        assertEquals(DeliveryStatus.QUEUED, responses.get(0).getStatus()); // Vẫn được gửi
    }

    @Test
    @DisplayName("Cập nhật Preferences: Âm thanh, rung và giờ yên tĩnh")
    void testUpdateUserSettings_Success() {
        NotificationUserSetting setting = NotificationUserSetting.builder()
                .userId(testUserId)
                .soundEnabled(true)
                .vibrationEnabled(true)
                .build();

        when(userSettingRepository.findByUserId(testUserId)).thenReturn(Optional.of(setting));
        when(userSettingRepository.save(any(NotificationUserSetting.class))).thenAnswer(i -> i.getArgument(0));

        UpdateUserSettingsRequest req = UpdateUserSettingsRequest.builder()
                .soundEnabled(false)
                .vibrationEnabled(true)
                .quietHoursStart((short) 22)
                .quietHoursEnd((short) 7)
                .build();

        UserSettingsResponse res = coreService.updateUserSettings(testUserId, req);

        assertFalse(res.getSoundEnabled());
        assertTrue(res.getVibrationEnabled());
        assertEquals((short) 22, res.getQuietHoursStart());
        assertEquals((short) 7, res.getQuietHoursEnd());
    }
}
