package com.englishsmart.notification.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LogActivityRequest {
    private Long userId;
    private String activityType; // LOGIN, PAYMENT_SUCCESS, SUBMIT_ASSIGNMENT, JOIN_CLASS, COMPLETE_LESSON, UPDATE_PROFILE
    private String title;
    private String description;
    private String ipAddress;
    private String deviceInfo;
    private String status; // SUCCESS, FAILED
    private String metadata;
}
