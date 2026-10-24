package com.englishsmart.learning.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StudentProgressResponseDTO {

    private Integer totalStudyMinutes;
    private Integer weeklyMinutes;
    private Integer streakDays;
    private Integer totalWordsLearned;
    private Integer masteredWords;
    private Integer lessonsCompleted;
    private Integer totalQuizCount;
    private Double quizAccuracyPct;
    private Double avgResponseTimeSec;
    private List<DailyStudyPointDTO> weeklyChart;
    private Map<String, Integer> skillRadarScores;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DailyStudyPointDTO {
        private String dayLabel; // "T2", "T3", "T4", "T5", "T6", "T7", "CN"
        private String dateStr;  // "2026-10-19"
        private Integer minutes;
        private Boolean isToday;
    }
}
