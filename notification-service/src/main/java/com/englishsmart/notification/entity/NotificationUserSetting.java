package com.englishsmart.notification.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "user_settings", schema = "notification")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationUserSetting {
    @Id
    @Column(name = "user_id")
    private Long userId; // Khóa chính 1-1 với auth.users

    @Column(name = "notification_enabled")
    @Builder.Default
    private Boolean notificationEnabled = true;

    @Column(name = "in_app_enabled")
    @Builder.Default
    private Boolean inAppEnabled = true;

    @Column(name = "web_enabled")
    @Builder.Default
    private Boolean webEnabled = true;

    @Column(name = "push_enabled")
    @Builder.Default
    private Boolean pushEnabled = true;

    @Column(name = "email_enabled")
    @Builder.Default
    private Boolean emailEnabled = true;

    @Column(name = "sound_enabled")
    @Builder.Default
    private Boolean soundEnabled = true;

    @Column(name = "vibration_enabled")
    @Builder.Default
    private Boolean vibrationEnabled = true;

    @Column(name = "timezone", length = 50)
    @Builder.Default
    private String timezone = "Asia/Ho_Chi_Minh";

    @Column(name = "locale", length = 10)
    @Builder.Default
    private String locale = "vi-VN";

    @Column(name = "study_reminder")
    @Builder.Default
    private Boolean studyReminder = true;

    @Column(name = "preferred_hour")
    private Short preferredHour;

    @Column(name = "ai_detected_hour")
    private Short aiDetectedHour;

    @Column(name = "streak_alert")
    @Builder.Default
    private Boolean streakAlert = true;

    @Column(name = "leaderboard_notify")
    @Builder.Default
    private Boolean leaderboardNotify = true;

    @Column(name = "weekly_summary")
    @Builder.Default
    private Boolean weeklySummary = true;

    @Column(name = "new_content_notify")
    @Builder.Default
    private Boolean newContentNotify = true;

    @Column(name = "achievement_notify")
    @Builder.Default
    private Boolean achievementNotify = true;

    @Column(name = "social_notify")
    @Builder.Default
    private Boolean socialNotify = true;

    @Column(name = "marketing_notify")
    @Builder.Default
    private Boolean marketingNotify = false;

    @Column(name = "quiet_hours_start")
    private Short quietHoursStart; // Ví dụ: 22 (22:00)

    @Column(name = "quiet_hours_end")
    private Short quietHoursEnd;   // Ví dụ: 7 (07:00)
}
