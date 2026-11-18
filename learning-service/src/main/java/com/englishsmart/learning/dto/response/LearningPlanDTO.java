package com.englishsmart.learning.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Kế hoạch học cá nhân hoá sau bài kiểm tra đầu vào: trình độ, kỹ năng cần cải thiện, mục tiêu tuần. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LearningPlanDTO {
    private boolean placementCompleted;
    private String cefrLevel;
    private String recommendedGoal;
    /** Điểm từng kỹ năng 0-100: vocabulary, grammar, reading, listening. */
    private Map<String, Integer> skills;
    /** Kỹ năng dưới 60%, thấp nhất trước (tối đa 2). */
    private List<String> weakSkills;
    private WeeklyGoal weeklyGoal;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class WeeklyGoal {
        private LocalDate weekStart;
        private int lessonsTarget;
        private long lessonsDone;
        private int cardsTarget;
        private long cardsReviewed;
    }
}
