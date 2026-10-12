package com.englishsmart.notification.dto.request;

import com.englishsmart.notification.enums.NotificationChannel;
import com.englishsmart.notification.enums.NotificationPriority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CanonicalNotificationIntent {

    @Builder.Default
    @Size(max = 100, message = "EventId không được vượt quá 100 ký tự")
    private String eventId = UUID.randomUUID().toString();

    @NotBlank(message = "Producer không được để trống (ví dụ: AUTH, PAYMENT, TEACHER, LEARNING, AI, SOCIAL, SYSTEM)")
    @Size(max = 50, message = "Producer tối đa 50 ký tự")
    private String producer;

    @NotBlank(message = "NotificationType không được để trống")
    @Size(max = 50, message = "NotificationType tối đa 50 ký tự")
    private String notificationType;

    @NotNull(message = "RecipientId không được để trống")
    private Long recipientId;

    @Size(max = 150, message = "Email người nhận tối đa 150 ký tự")
    private String recipientEmail;

    @Size(max = 100, message = "TemplateKey tối đa 100 ký tự")
    private String templateKey;

    @Builder.Default
    private Integer templateVersion = 1;

    @Size(max = 255, message = "Tiêu đề không được vượt quá 255 ký tự")
    private String title;

    private String body;

    private Map<String, Object> payload;

    @Size(max = 500, message = "TargetLink không được vượt quá 500 ký tự")
    private String targetLink;

    @Builder.Default
    @NotEmpty(message = "Phải chỉ định ít nhất 1 kênh phân phối thông báo")
    private Set<NotificationChannel> channels = Set.of(NotificationChannel.IN_APP);

    @Builder.Default
    private NotificationPriority priority = NotificationPriority.NORMAL;

    @Builder.Default
    private Boolean isMandatory = false;

    private OffsetDateTime scheduledAt;

    @Size(max = 100, message = "CorrelationId tối đa 100 ký tự")
    private String correlationId;

    @Builder.Default
    private String locale = "vi-VN";

    @Builder.Default
    private String timezone = "Asia/Ho_Chi_Minh";
}
