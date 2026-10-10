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
public class NotificationResponse {
    private Long id;
    private Long userId;
    private String title;
    private String content;
    private String type;
    private String channel;
    private String targetLink;
    private Long senderId;
    private String senderName;
    private String senderAvatar;
    private String metadata;
    private Boolean isRead;
    private OffsetDateTime readAt;
    private OffsetDateTime createdAt;
    private String timeAgo; // Định dạng thời gian thân thiện: "5 phút trước"
}
