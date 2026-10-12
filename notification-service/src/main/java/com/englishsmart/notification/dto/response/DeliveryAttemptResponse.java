package com.englishsmart.notification.dto.response;

import com.englishsmart.notification.enums.DeliveryStatus;
import com.englishsmart.notification.enums.NotificationChannel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DeliveryAttemptResponse {
    private Long id;
    private String eventId;
    private Long notificationId;
    private Long recipientId;
    private NotificationChannel channel;
    private String provider;
    private String providerMessageId;
    private DeliveryStatus status;
    private Integer attemptCount;
    private OffsetDateTime nextRetryAt;
    private String lastErrorCode;
    private String lastErrorMessage;
    private OffsetDateTime sentAt;
    private OffsetDateTime deliveredAt;
    private OffsetDateTime createdAt;
}
