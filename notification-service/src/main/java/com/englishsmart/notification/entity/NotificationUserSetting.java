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
    private Long userId; // Khóa chính 1-1 với auth.users

    private Boolean studyReminder; // Bật/Tắt nhắc nhở học tập

    private Short preferredHour; // Khung giờ mong muốn nhận nhắc nhở

    private Short aiDetectedHour; // Khung giờ vàng AI phát hiện thói quen học

    private Boolean streakAlert; // Cảnh báo nguy cơ đứt chuỗi streak

    private Boolean leaderboardNotify; // Thông báo biến động giải đấu

    private Boolean weeklySummary; // Báo cáo tổng kết tuần

    private Boolean newContentNotify; // Thông báo khi có học liệu mới

    private Boolean achievementNotify; // Thông báo khi đạt thành tích mới

    private Short quietHoursStart; // Giờ bắt đầu chế độ yên tĩnh không làm phiền

    private Short quietHoursEnd; // Giờ kết thúc chế độ yên tĩnh
}
