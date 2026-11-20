package com.englishsmart.learning.entity;

import com.englishsmart.learning.enums.LeagueLevel;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "user_stats", schema = "learning")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserStat {
    @Id
    private Long userId; // Khóa chính 1-1 với auth.users

    private Long xpTotal; // Tổng điểm kinh nghiệm đạt được

    private Integer xpThisWeek; // Điểm kinh nghiệm trong tuần hiện tại

    private Integer level; // Cấp độ người dùng

    private Integer coins; // Số coin ảo sở hữu

    private Integer streakCurrent; // Số ngày học liên tiếp hiện tại

    private Integer streakLongest; // Kỷ lục số ngày học liên tiếp

    private Short streakFreezeCount; // Số vật phẩm đóng băng streak đang có

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private LeagueLevel league; // Hạng giải đấu hiện tại

    private Short hearts; // Số mạng còn lại

    private Integer gems; // Đơn vị tiền tệ cao cấp

    private Integer totalStudyDays; // Tổng số ngày tham gia học

    private Integer longestSessionMin; // Phiên học dài nhất từng đạt (phút)

    private java.time.LocalDate lastStudyDate; // Ngày học gần nhất để tính streak

    private java.time.LocalDate dailyQuestClaimedDate; // Ngày gần nhất đã nhận thưởng nhiệm vụ hằng ngày

    private Integer dailyQuestsCompleted; // Số lần đã hoàn thành và nhận thưởng nhiệm vụ hằng ngày (xét huy hiệu)
}
