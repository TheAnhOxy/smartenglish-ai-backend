package com.englishsmart.learning.util;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Map;

/**
 * Quy tắc kế hoạch học sau bài kiểm tra đầu vào:
 * mục tiêu tuần theo trình độ CEFR và các kỹ năng cần cải thiện theo điểm từng kỹ năng.
 */
public final class LearningPlanRules {

    /** Kỹ năng dưới ngưỡng này (%) được xem là cần cải thiện. */
    public static final int WEAK_SKILL_THRESHOLD = 60;
    /** Số kỹ năng yếu tối đa gợi ý cùng lúc. */
    public static final int MAX_WEAK_SKILLS = 2;

    private LearningPlanRules() {}

    /** Mục tiêu một tuần: số bài học và số lượt ôn thẻ, tăng dần theo trình độ. */
    public record WeeklyTargets(int lessons, int cards) {}

    public static WeeklyTargets weeklyTargets(String cefrLevel) {
        return switch (CefrLevels.rank(cefrLevel)) {
            case 1 -> new WeeklyTargets(3, 60);     // A2
            case 2 -> new WeeklyTargets(4, 80);     // B1
            case 3 -> new WeeklyTargets(5, 100);    // B2
            case 4, 5 -> new WeeklyTargets(5, 120); // C1, C2
            default -> new WeeklyTargets(3, 50);    // A1 hoặc chưa rõ
        };
    }

    /** Kỹ năng có điểm dưới ngưỡng, điểm thấp nhất trước, tối đa MAX_WEAK_SKILLS. */
    public static List<String> weakSkills(Map<String, Integer> skills) {
        if (skills == null || skills.isEmpty()) return List.of();
        return skills.entrySet().stream()
                .filter(e -> e.getValue() != null && e.getValue() < WEAK_SKILL_THRESHOLD)
                .sorted(Map.Entry.<String, Integer>comparingByValue().thenComparing(Map.Entry.comparingByKey()))
                .limit(MAX_WEAK_SKILLS)
                .map(Map.Entry::getKey)
                .toList();
    }

    /** Thứ Hai của tuần chứa ngày đã cho. */
    public static LocalDate weekStart(LocalDate day) {
        return day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }
}
