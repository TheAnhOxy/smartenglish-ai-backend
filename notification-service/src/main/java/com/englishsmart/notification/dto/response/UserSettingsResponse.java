package com.englishsmart.notification.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserSettingsResponse {
    private Long userId;
    private Boolean notificationEnabled;
    private Boolean inAppEnabled;
    private Boolean webEnabled;
    private Boolean pushEnabled;
    private Boolean emailEnabled;
    private Boolean soundEnabled;
    private Boolean vibrationEnabled;
    private String timezone;
    private String locale;
    private Boolean studyReminder;
    private Short preferredHour;
    private Short aiDetectedHour;
    private Boolean streakAlert;
    private Boolean leaderboardNotify;
    private Boolean weeklySummary;
    private Boolean newContentNotify;
    private Boolean achievementNotify;
    private Boolean socialNotify;
    private Boolean marketingNotify;
    private Short quietHoursStart;
    private Short quietHoursEnd;
}
