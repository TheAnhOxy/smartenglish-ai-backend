package com.englishsmart.learning.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GamificationDashboardDTO {

    private Long userId;
    private Integer level;
    private Long xpTotal;
    private Integer xpThisWeek;
    private Integer streakCurrent;
    private Integer streakLongest;
    private Short streakFreezeCount;
    private Integer coins;
    private Integer gems;
    private Short hearts;
    private String leagueLevel; // BRONZE, SILVER, GOLD, PLATINUM, DIAMOND
    private Integer totalWordsLearned;
    private Integer totalStudyDays;
    private Integer longestSessionMin;
    /** Huy hiệu vừa nhận trong thao tác này (chỉ có khi nhận thưởng nhiệm vụ). */
    private java.util.List<BadgeResponseDTO> newBadges;
}
