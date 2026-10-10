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
public class ActivityLogResponse {
    private Long id;
    private Long userId;
    private String activityType;
    private String title;
    private String description;
    private String ipAddress;
    private String deviceInfo;
    private String status;
    private String metadata;
    private OffsetDateTime createdAt;
}
