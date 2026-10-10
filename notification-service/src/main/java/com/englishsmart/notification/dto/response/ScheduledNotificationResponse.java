package com.englishsmart.notification.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ScheduledNotificationResponse {
    private Long id;
    private Long creatorId;
    private String title;
    private String content;
    private String targetType;
    private String targetId;
    private String targetLabel;
    private OffsetDateTime scheduledAt;
    private String remindType;
    private String repeatType;
    private String status;
    private String channels;
    private OffsetDateTime sentAt;
    private OffsetDateTime createdAt;
}
