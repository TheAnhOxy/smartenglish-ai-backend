package com.englishsmart.learning.util;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Nhiệm vụ hằng ngày theo trình độ CEFR từ bài kiểm tra đầu vào.
 * Mỗi cấp có số thẻ ôn, số từ mới, các bài kỹ năng, thời gian ước tính và phần thưởng khác nhau;
 * kỹ năng yếu được ưu tiên đứng trước các kỹ năng mặc định của cấp.
 */
public final class DailyTaskRules {

    private DailyTaskRules() {}

    public record LevelPlan(
            String level,
            int reviewCards,
            int newWords,
            List<String> skills,
            int minutes,
            int xpReward,
            int gemReward
    ) {}

    /** Kế hoạch cho người chưa làm bài kiểm tra đầu vào (kèm nhiệm vụ làm bài đầu vào). */
    public static final LevelPlan NO_PLACEMENT = new LevelPlan(null, 10, 5, List.of(), 10, 30, 10);

    /** Kỹ năng luyện bằng đề trắc nghiệm; từ vựng đã có nhiệm vụ ôn thẻ và học từ mới riêng. */
    private static final Set<String> EXAM_SKILLS = Set.of("grammar", "reading", "listening");

    public static LevelPlan forLevel(String cefrLevel, List<String> weakSkills) {
        if (cefrLevel == null || cefrLevel.isBlank()) return NO_PLACEMENT;
        String level = cefrLevel.trim().toUpperCase(Locale.ROOT);
        return switch (CefrLevels.rank(level)) {
            case 1 -> plan(level, 15, 8, List.of("grammar", "listening"), 2, 15, 40, 10, weakSkills);
            case 2 -> plan(level, 20, 10, List.of("listening", "reading"), 2, 20, 50, 15, weakSkills);
            case 3 -> plan(level, 25, 12, List.of("listening", "reading", "grammar"), 3, 25, 60, 15, weakSkills);
            case 4, 5 -> plan(level, 30, 15, List.of("listening", "reading", "grammar"), 3, 30, 70, 20, weakSkills);
            default -> plan(level, 10, 5, List.of("grammar", "listening"), 2, 10, 30, 10, weakSkills);
        };
    }

    private static LevelPlan plan(String level, int cards, int words, List<String> defaults, int skillCount,
                                  int minutes, int xp, int gems, List<String> weakSkills) {
        LinkedHashSet<String> skills = new LinkedHashSet<>();
        if (weakSkills != null) {
            weakSkills.stream().filter(EXAM_SKILLS::contains).forEach(skills::add);
        }
        skills.addAll(defaults);
        return new LevelPlan(level, cards, words, skills.stream().limit(skillCount).toList(), minutes, xp, gems);
    }

    /** Thể loại đề tính cho từng kỹ năng. */
    public static Set<String> examCategories(String skill) {
        return switch (skill) {
            case "grammar" -> Set.of("GRAMMAR");
            case "reading" -> Set.of("READING");
            case "listening" -> Set.of("LISTENING", "TOEIC_MINI");
            case "vocabulary" -> Set.of("VOCABULARY");
            case "placement" -> Set.of("PLACEMENT");
            default -> Set.of();
        };
    }

    /** Thể loại đề ưu tiên khi chọn bài cụ thể cho kỹ năng. */
    public static String primaryCategory(String skill) {
        return switch (skill) {
            case "grammar" -> "GRAMMAR";
            case "reading" -> "READING";
            case "listening" -> "LISTENING";
            default -> "GENERAL";
        };
    }

    public static String skillLabel(String skill) {
        return switch (skill) {
            case "grammar" -> "ngữ pháp";
            case "reading" -> "đọc hiểu";
            case "listening" -> "nghe hiểu";
            default -> "luyện tập";
        };
    }

    /** Chọn cố định một bài trong ngày cho mỗi người: cùng ngày luôn ra cùng bài, ngày khác đổi bài. */
    public static <T> T pickForDay(List<T> candidates, long userId, long epochDay, String salt) {
        if (candidates == null || candidates.isEmpty()) return null;
        int seed = (Long.hashCode(userId) * 31 + Long.hashCode(epochDay)) * 31 + salt.hashCode();
        return candidates.get(Math.floorMod(seed, candidates.size()));
    }
}
