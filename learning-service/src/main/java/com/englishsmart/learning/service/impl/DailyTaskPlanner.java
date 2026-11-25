package com.englishsmart.learning.service.impl;

import com.englishsmart.learning.client.ContentServiceClient;
import com.englishsmart.learning.client.dto.ClientApiResponse;
import com.englishsmart.learning.client.dto.PageClientDTO;
import com.englishsmart.learning.entity.ExamAttempt;
import com.englishsmart.learning.enums.ExamAttemptStatus;
import com.englishsmart.learning.repository.ExamAttemptRepository;
import com.englishsmart.learning.repository.ReviewLogRepository;
import com.englishsmart.learning.repository.SrsStateRepository;
import com.englishsmart.learning.util.DailyTaskRules;
import com.englishsmart.learning.util.LearningPlanRules;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lập nhiệm vụ hằng ngày theo trình độ của học viên và tính tiến độ từ hoạt động thật trong ngày.
 * Bài kỹ năng là một đề cụ thể đúng trình độ, cố định trong ngày cho từng người.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DailyTaskPlanner {

    static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final long EXAM_CACHE_MS = 10 * 60 * 1000L;

    private final ExamAttemptRepository examAttemptRepository;
    private final ReviewLogRepository reviewLogRepository;
    private final SrsStateRepository srsStateRepository;
    private final ContentServiceClient contentServiceClient;
    private final com.englishsmart.learning.repository.StudySessionRepository studySessionRepository;

    /** Đồng hồ thay được trong kiểm thử để cố định "hôm nay". */
    Clock clock = Clock.system(ZONE);

    private record CachedExams(long loadedAt, List<Map<String, Object>> exams) {}
    private final Map<String, CachedExams> examCache = new ConcurrentHashMap<>();

    public record DailyPlan(DailyTaskRules.LevelPlan level, List<Map<String, Object>> tasks) {
        public boolean allCompleted() {
            return !tasks.isEmpty() && tasks.stream().allMatch(t -> Boolean.TRUE.equals(t.get("isCompleted")));
        }
    }

    public DailyPlan planFor(Long userId) {
        LocalDate today = LocalDate.now(clock);
        OffsetDateTime startOfDay = today.atStartOfDay(ZONE).toOffsetDateTime();

        Optional<ExamAttempt> placement = examAttemptRepository
                .findFirstByUserIdAndStatusAndCefrLevelIsNotNullOrderBySubmittedAtDesc(userId, ExamAttemptStatus.SUBMITTED);
        String cefr = placement.map(ExamAttempt::getCefrLevel).orElse(null);
        List<String> weak = placement.map(a -> LearningPlanRules.weakSkills(LearningPlanServiceImpl.readSkills(a)))
                .orElse(List.of());
        DailyTaskRules.LevelPlan level = DailyTaskRules.forLevel(cefr, weak);

        long reviewed = reviewLogRepository.countByUserSince(userId, startOfDay);
        long learned = srsStateRepository.countByUserIdAndLearnedAtGreaterThanEqual(userId, startOfDay);
        List<ExamAttempt> submittedToday = examAttemptRepository.findByUserIdAndSubmittedAtGreaterThanEqual(userId, startOfDay)
                .stream().filter(a -> a.getStatus() == ExamAttemptStatus.SUBMITTED).toList();
        // Bài nghe / bài đọc đã hoàn thành hôm nay (học liệu riêng, lưu qua /learning/skill-practice/results)
        Map<String, Long> skillPracticeToday = new HashMap<>();
        studySessionRepository.findByUserIdAndEndedAtGreaterThanEqual(userId, startOfDay).forEach(s -> {
            Object kind = s.getActivities() != null ? s.getActivities().get("kind") : null;
            if (kind != null) skillPracticeToday.merge(String.valueOf(kind).toLowerCase(Locale.ROOT), 1L, Long::sum);
        });

        List<Map<String, Object>> tasks = new ArrayList<>();
        tasks.add(task(1, "REVIEW_CARDS", null, "Ôn tập " + level.reviewCards() + " thẻ từ vựng", level.reviewCards(), reviewed, "thẻ"));
        tasks.add(task(2, "LEARN_WORDS", null, "Học " + level.newWords() + " từ vựng mới", level.newWords(), learned, "từ"));

        int id = 3;
        if (level.level() == null) {
            long placementDone = submittedToday.stream().filter(a -> a.getCefrLevel() != null || matches(a, Set.of("PLACEMENT"))).count();
            tasks.add(task(id, "PLACEMENT", "placement", "Làm bài kiểm tra đầu vào", 1, placementDone, "bài"));
            return new DailyPlan(level, tasks);
        }

        for (String skill : level.skills()) {
            Set<String> categories = DailyTaskRules.examCategories(skill);
            long done = submittedToday.stream().filter(a -> a.getCefrLevel() == null && matches(a, categories)).count()
                    + skillPracticeToday.getOrDefault(skill, 0L);
            Map<String, Object> t = task(id++, "SKILL_EXAM", skill,
                    "Làm 1 bài " + DailyTaskRules.skillLabel(skill) + " trình độ " + level.level(), 1, done, "bài");
            Map<String, Object> exam = pickExam(skill, level.level(), userId, today.toEpochDay());
            if (exam != null) {
                t.put("examId", exam.get("id"));
                t.put("examTitle", exam.get("title"));
            }
            t.put("cefrLevel", level.level());
            tasks.add(t);
        }
        return new DailyPlan(level, tasks);
    }

    private static boolean matches(ExamAttempt attempt, Set<String> categories) {
        Map<String, Object> snapshot = attempt.getExamSnapshot();
        if (snapshot == null || snapshot.get("category") == null) return false;
        return categories.contains(String.valueOf(snapshot.get("category")).toUpperCase(Locale.ROOT));
    }

    static Map<String, Object> task(int id, String kind, String skill, String description, int target, long current, String unit) {
        Map<String, Object> t = new HashMap<>();
        t.put("taskId", id);
        t.put("kind", kind);
        if (skill != null) t.put("skill", skill);
        t.put("descriptionVi", description);
        t.put("targetCount", target);
        t.put("currentCount", (int) Math.min(current, target));
        t.put("isCompleted", current >= target);
        t.put("unit", unit);
        return t;
    }

    /** Đề đúng thể loại và trình độ; không có đề đúng trình độ thì lấy đề cùng thể loại bất kỳ. */
    private Map<String, Object> pickExam(String skill, String level, long userId, long epochDay) {
        String category = DailyTaskRules.primaryCategory(skill);
        List<Map<String, Object>> candidates = publishedExams(category, level);
        if (candidates.isEmpty()) candidates = publishedExams(category, null);
        return DailyTaskRules.pickForDay(candidates, userId, epochDay, skill);
    }

    private List<Map<String, Object>> publishedExams(String category, String level) {
        String key = category + "|" + Objects.toString(level, "");
        CachedExams cached = examCache.get(key);
        long now = System.currentTimeMillis();
        if (cached != null && now - cached.loadedAt() < EXAM_CACHE_MS) return cached.exams();
        List<Map<String, Object>> exams = List.of();
        try {
            ClientApiResponse<PageClientDTO<Map<String, Object>>> res =
                    contentServiceClient.listPublishedExams(category, level, 1, 50);
            if (res != null && res.getData() != null && res.getData().getItems() != null) {
                exams = res.getData().getItems().stream()
                        .filter(e -> e.get("id") instanceof Number)
                        .map(e -> {
                            Map<String, Object> m = new LinkedHashMap<>();
                            m.put("id", e.get("id"));
                            m.put("title", e.get("title"));
                            return m;
                        })
                        .sorted(Comparator.comparingLong(e -> ((Number) e.get("id")).longValue()))
                        .toList();
            }
        } catch (Exception e) {
            log.warn("Không lấy được danh sách đề {} {} cho nhiệm vụ ngày: {}", category, level, e.getMessage());
            return cached != null ? cached.exams() : List.of();
        }
        examCache.put(key, new CachedExams(now, exams));
        return exams;
    }
}
