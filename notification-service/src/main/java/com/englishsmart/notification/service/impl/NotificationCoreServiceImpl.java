package com.englishsmart.notification.service.impl;

import com.englishsmart.notification.dispatcher.ImmediateDispatchTrigger;
import com.englishsmart.notification.dto.request.CanonicalNotificationIntent;
import com.englishsmart.notification.dto.request.UpdateUserSettingsRequest;
import com.englishsmart.notification.dto.response.DeliveryAttemptResponse;
import com.englishsmart.notification.dto.response.NotificationTemplateResponse;
import com.englishsmart.notification.dto.response.UserSettingsResponse;
import com.englishsmart.notification.entity.*;
import com.englishsmart.notification.enums.DeliveryStatus;
import com.englishsmart.notification.enums.NotificationChannel;
import com.englishsmart.notification.repository.*;
import com.englishsmart.notification.service.NotificationCoreService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationCoreServiceImpl implements NotificationCoreService {

    private final NotificationEventRepository eventRepository;
    private final DeliveryAttemptRepository deliveryRepository;
    private final NotificationRepository notificationRepository;
    private final NotificationUserSettingRepository userSettingRepository;
    private final NotificationTemplateRepository templateRepository;
    private final UserActivityLogRepository activityLogRepository;
    private final ObjectMapper objectMapper;
    private final ModelMapper modelMapper;
    private final ImmediateDispatchTrigger immediateDispatchTrigger;

    @Override
    @Transactional
    public List<DeliveryAttemptResponse> processIntent(CanonicalNotificationIntent intent) {
        String eventId = (intent.getEventId() != null && !intent.getEventId().isBlank())
                ? intent.getEventId()
                : UUID.randomUUID().toString();
        intent.setEventId(eventId);

        // 1. Idempotency Check: Nếu eventId đã tồn tại, tránh replay/duplicate
        Optional<NotificationEvent> existingEvent = eventRepository.findByEventId(eventId);
        if (existingEvent.isPresent()) {
            log.info("Phát hiện duplicate eventId: {}. Bỏ qua tạo mới và trả về trạng thái hiện tại.", eventId);
            return deliveryRepository.findByEventId(eventId)
                    .stream()
                    .map(this::mapToDeliveryResponse)
                    .collect(Collectors.toList());
        }

        // 2. Resolve Template & Content nếu có templateKey
        String title = intent.getTitle() != null ? intent.getTitle() : "Thông báo mới";
        String body = intent.getBody() != null ? intent.getBody() : "";
        if (intent.getTemplateKey() != null && !intent.getTemplateKey().isBlank()) {
            Optional<NotificationTemplate> tplOpt = templateRepository.findBySlug(intent.getTemplateKey());
            if (tplOpt.isPresent()) {
                NotificationTemplate tpl = tplOpt.get();
                title = resolveVariables(tpl.getTitleVi(), intent.getPayload());
                body = resolveVariables(tpl.getBodyVi(), intent.getPayload());
            }
        }

        // 3. Persist Canonical Notification Event
        Map<String, Object> mergedPayload = new java.util.HashMap<>();
        if (intent.getPayload() != null) {
            mergedPayload.putAll(intent.getPayload());
        }
        if (intent.getRecipientEmail() != null && !intent.getRecipientEmail().isBlank()) {
            mergedPayload.putIfAbsent("recipientEmail", intent.getRecipientEmail());
            mergedPayload.putIfAbsent("userEmail", intent.getRecipientEmail());
            mergedPayload.putIfAbsent("email", intent.getRecipientEmail());
        }
        if (intent.getTargetLink() != null && !intent.getTargetLink().isBlank()) {
            mergedPayload.putIfAbsent("targetLink", intent.getTargetLink());
        }

        String payloadJson = "{}";
        try {
            payloadJson = objectMapper.writeValueAsString(mergedPayload);
        } catch (JsonProcessingException e) {
            log.warn("Lỗi serialize payload JSON: {}", e.getMessage());
        }

        Set<NotificationChannel> channels = intent.getChannels() != null ? intent.getChannels() : Collections.emptySet();
        String channelString = channels.stream().map(Enum::name).collect(Collectors.joining(","));

        NotificationEvent event = NotificationEvent.builder()
                .eventId(eventId)
                .producer(intent.getProducer() != null ? intent.getProducer() : "SYSTEM")
                .notificationType(intent.getNotificationType() != null ? intent.getNotificationType() : "SYSTEM")
                .recipientId(intent.getRecipientId())
                .templateKey(intent.getTemplateKey())
                .templateVersion(intent.getTemplateVersion() != null ? intent.getTemplateVersion() : 1)
                .title(title)
                .body(body)
                .payload(payloadJson)
                .channels(channelString)
                .targetLink(intent.getTargetLink())
                .priority(intent.getPriority() != null ? intent.getPriority().name() : "NORMAL")
                .isMandatory(Boolean.TRUE.equals(intent.getIsMandatory()))
                .build();

        event = eventRepository.save(event);

        // 3.1. Tự động ghi nhận UserActivityLog cho chính người dùng nhận thông báo
        try {
            UserActivityLog activity = UserActivityLog.builder()
                    .userId(intent.getRecipientId())
                    .activityType(intent.getNotificationType() != null ? intent.getNotificationType().toUpperCase() : "GENERAL")
                    .title(title)
                    .description(body)
                    .status("SUCCESS")
                    .metadata(payloadJson)
                    .build();
            activityLogRepository.save(activity);
            log.info("Đã tự động lưu UserActivityLog cho User {}: {}", intent.getRecipientId(), title);
        } catch (Exception ex) {
            log.warn("Không thể lưu UserActivityLog cho User {}: {}", intent.getRecipientId(), ex.getMessage());
        }

        // 4. Lấy cài đặt kênh của User
        NotificationUserSetting userSetting = userSettingRepository.findByUserId(intent.getRecipientId())
                .orElseGet(() -> initDefaultSettings(intent.getRecipientId()));

        boolean isMandatory = Boolean.TRUE.equals(intent.getIsMandatory());
        boolean inQuietHours = !isMandatory && isUserInQuietHours(userSetting);

        // 5. Fan-out Delivery Attempts cho từng kênh
        List<DeliveryAttempt> attempts = new ArrayList<>();

        for (NotificationChannel channel : channels) {
            DeliveryAttempt attempt = DeliveryAttempt.builder()
                    .eventId(eventId)
                    .recipientId(intent.getRecipientId())
                    .channel(channel)
                    .attemptCount(0)
                    .status(DeliveryStatus.QUEUED)
                    .build();

            // Kiểm tra User Preferences (nếu không phải thông báo bắt buộc)
            if (!isMandatory) {
                if (!isChannelEnabled(channel, userSetting)) {
                    attempt.setStatus(DeliveryStatus.SUPPRESSED);
                    attempt.setLastErrorCode("CHANNEL_PREFERENCE_DISABLED");
                    attempt.setLastErrorMessage("Người dùng đã tắt nhận thông báo qua kênh " + channel);
                    attempts.add(attempt);
                    continue;
                }

                if (inQuietHours && (channel == NotificationChannel.PUSH || channel == NotificationChannel.WEB)) {
                    attempt.setStatus(DeliveryStatus.SUPPRESSED);
                    attempt.setLastErrorCode("QUIET_HOURS");
                    attempt.setLastErrorMessage("Đang trong khung giờ yên tĩnh (" + userSetting.getQuietHoursStart() + " - " + userSetting.getQuietHoursEnd() + ")");
                    attempts.add(attempt);
                    continue;
                }
            }

            // Kênh IN_APP: Lưu trực tiếp vào durable Notification inbox
            if (channel == NotificationChannel.IN_APP) {
                Notification inboxNotif = Notification.builder()
                        .userId(intent.getRecipientId())
                        .title(title)
                        .content(body)
                        .type(intent.getNotificationType() != null ? intent.getNotificationType() : "SYSTEM")
                        .channel("IN_APP")
                        .targetLink(intent.getTargetLink())
                        .metadata(payloadJson)
                        .isRead(false)
                        .build();
                Notification savedInbox = notificationRepository.save(inboxNotif);

                attempt.setStatus(DeliveryStatus.DELIVERED);
                attempt.setProvider("SYSTEM_INBOX");
                attempt.setNotificationId(savedInbox.getId());
                attempt.setProviderMessageId(String.valueOf(savedInbox.getId()));
                attempt.setDeliveredAt(OffsetDateTime.now());
                attempt.setSentAt(OffsetDateTime.now());
            } else if (channel == NotificationChannel.EMAIL) {
                attempt.setProvider("SPRING_MAIL");
            } else if (channel == NotificationChannel.PUSH) {
                attempt.setProvider("EXPO_PUSH");
            } else if (channel == NotificationChannel.WEB) {
                attempt.setProvider("WEB_SSE");
            }

            attempts.add(attempt);
        }

        List<DeliveryAttempt> savedAttempts = deliveryRepository.saveAll(attempts);
        if (savedAttempts.stream().anyMatch(x -> x.getStatus() == DeliveryStatus.QUEUED)) {
            immediateDispatchTrigger.dispatchAfterCommit();
        }
        return savedAttempts.stream()
                .map(this::mapToDeliveryResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeliveryAttemptResponse> getDeliveryStatuses(String eventId) {
        return deliveryRepository.findByEventId(eventId)
                .stream()
                .map(this::mapToDeliveryResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<NotificationTemplateResponse> getActiveTemplates() {
        return templateRepository.findByIsActiveTrue()
                .stream()
                .map(this::mapToTemplateResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public UserSettingsResponse getUserSettings(Long userId) {
        NotificationUserSetting setting = userSettingRepository.findByUserId(userId)
                .orElseGet(() -> initDefaultSettings(userId));
        return mapToSettingsResponse(setting);
    }

    @Override
    @Transactional
    public UserSettingsResponse updateUserSettings(Long userId, UpdateUserSettingsRequest request) {
        NotificationUserSetting setting = userSettingRepository.findByUserId(userId)
                .orElseGet(() -> initDefaultSettings(userId));

        if (request.getEmailEnabled() != null) setting.setEmailEnabled(request.getEmailEnabled());
        if (request.getPushEnabled() != null) setting.setPushEnabled(request.getPushEnabled());
        if (request.getInAppEnabled() != null) setting.setInAppEnabled(request.getInAppEnabled());
        if (request.getWebEnabled() != null) setting.setWebEnabled(request.getWebEnabled());
        if (request.getSoundEnabled() != null) setting.setSoundEnabled(request.getSoundEnabled());
        if (request.getVibrationEnabled() != null) setting.setVibrationEnabled(request.getVibrationEnabled());
        if (request.getTimezone() != null) setting.setTimezone(request.getTimezone());
        if (request.getQuietHoursStart() != null) setting.setQuietHoursStart(request.getQuietHoursStart());
        if (request.getQuietHoursEnd() != null) setting.setQuietHoursEnd(request.getQuietHoursEnd());

        NotificationUserSetting saved = userSettingRepository.save(setting);
        return mapToSettingsResponse(saved);
    }

    private boolean isChannelEnabled(NotificationChannel channel, NotificationUserSetting s) {
        return switch (channel) {
            case IN_APP -> Boolean.TRUE.equals(s.getInAppEnabled());
            case EMAIL -> Boolean.TRUE.equals(s.getEmailEnabled());
            case PUSH -> Boolean.TRUE.equals(s.getPushEnabled());
            case WEB -> Boolean.TRUE.equals(s.getWebEnabled());
        };
    }

    private boolean isUserInQuietHours(NotificationUserSetting s) {
        if (s.getQuietHoursStart() == null || s.getQuietHoursEnd() == null) {
            return false;
        }
        try {
            ZoneId zone = (s.getTimezone() != null && !s.getTimezone().isBlank())
                    ? ZoneId.of(s.getTimezone())
                    : ZoneId.of("Asia/Ho_Chi_Minh");
            LocalTime now = LocalTime.now(zone);
            LocalTime start = LocalTime.of(s.getQuietHoursStart(), 0);
            LocalTime end = LocalTime.of(s.getQuietHoursEnd(), 0);

            if (start.isBefore(end)) {
                return now.isAfter(start) && now.isBefore(end);
            } else {
                return now.isAfter(start) || now.isBefore(end);
            }
        } catch (Exception e) {
            return false;
        }
    }

    private NotificationUserSetting initDefaultSettings(Long userId) {
        NotificationUserSetting defaultSetting = NotificationUserSetting.builder()
                .userId(userId)
                .emailEnabled(true)
                .pushEnabled(true)
                .inAppEnabled(true)
                .webEnabled(true)
                .soundEnabled(true)
                .vibrationEnabled(true)
                .timezone("Asia/Ho_Chi_Minh")
                .quietHoursStart((short) 22)
                .quietHoursEnd((short) 7)
                .build();
        return userSettingRepository.save(defaultSetting);
    }

    private String resolveVariables(String template, Map<String, Object> vars) {
        if (template == null) return "";
        if (vars == null || vars.isEmpty()) return template;
        String res = template;
        for (Map.Entry<String, Object> entry : vars.entrySet()) {
            res = res.replace("{{" + entry.getKey() + "}}", String.valueOf(entry.getValue()));
        }
        return res;
    }

    private DeliveryAttemptResponse mapToDeliveryResponse(DeliveryAttempt da) {
        return modelMapper.map(da, DeliveryAttemptResponse.class);
    }

    private NotificationTemplateResponse mapToTemplateResponse(NotificationTemplate t) {
        return modelMapper.map(t, NotificationTemplateResponse.class);
    }

    private UserSettingsResponse mapToSettingsResponse(NotificationUserSetting s) {
        return modelMapper.map(s, UserSettingsResponse.class);
    }
}
