package com.englishsmart.notification.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdateUserSettingsRequest {
    private Boolean notificationEnabled;
    private Boolean inAppEnabled;
    private Boolean webEnabled;
    private Boolean pushEnabled;
    private Boolean emailEnabled;
    private Boolean soundEnabled;
    private Boolean vibrationEnabled;

    @Size(max = 50, message = "Timezone tối đa 50 ký tự")
    private String timezone;

    @Size(max = 10, message = "Locale tối đa 10 ký tự")
    private String locale;

    private Boolean studyReminder;

    @Min(value = 0, message = "preferredHour phải từ 0 đến 23")
    @Max(value = 23, message = "preferredHour phải từ 0 đến 23")
    private Short preferredHour;

    @Min(value = 0, message = "aiDetectedHour phải từ 0 đến 23")
    @Max(value = 23, message = "aiDetectedHour phải từ 0 đến 23")
    private Short aiDetectedHour;

    private Boolean streakAlert;
    private Boolean leaderboardNotify;
    private Boolean weeklySummary;
    private Boolean newContentNotify;
    private Boolean achievementNotify;
    private Boolean socialNotify;
    private Boolean marketingNotify;

    @Min(value = 0, message = "quietHoursStart phải từ 0 đến 23")
    @Max(value = 23, message = "quietHoursStart phải từ 0 đến 23")
    private Short quietHoursStart;

    @Min(value = 0, message = "quietHoursEnd phải từ 0 đến 23")
    @Max(value = 23, message = "quietHoursEnd phải từ 0 đến 23")
    private Short quietHoursEnd;
}
