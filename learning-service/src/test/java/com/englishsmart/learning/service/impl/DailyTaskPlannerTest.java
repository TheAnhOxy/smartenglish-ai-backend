package com.englishsmart.learning.service.impl;

import com.englishsmart.learning.client.ContentServiceClient;
import com.englishsmart.learning.client.dto.ClientApiResponse;
import com.englishsmart.learning.client.dto.PageClientDTO;
import com.englishsmart.learning.entity.ExamAttempt;
import com.englishsmart.learning.enums.ExamAttemptStatus;
import com.englishsmart.learning.repository.ExamAttemptRepository;
import com.englishsmart.learning.repository.ReviewLogRepository;
import com.englishsmart.learning.repository.SrsStateRepository;
import com.englishsmart.learning.repository.StudySessionRepository;
import com.englishsmart.learning.util.DailyTaskRules;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DailyTaskPlannerTest {

    @Mock private ExamAttemptRepository examAttemptRepository;
    @Mock private ReviewLogRepository reviewLogRepository;
    @Mock private SrsStateRepository srsStateRepository;
    @Mock private ContentServiceClient contentServiceClient;
    @Mock private StudySessionRepository studySessionRepository;

    private static final long USER = 7L;

    private DailyTaskPlanner planner() {
        DailyTaskPlanner p = new DailyTaskPlanner(examAttemptRepository, reviewLogRepository, srsStateRepository, contentServiceClient, studySessionRepository);
        p.clock = Clock.fixed(Instant.parse("2026-11-18T03:00:00Z"), DailyTaskPlanner.ZONE);
        return p;
    }

    private static ExamAttempt placement(String cefr, Map<String, Object> skills) {
        ExamAttempt a = new ExamAttempt();
        a.setCefrLevel(cefr);
        a.setStatus(ExamAttemptStatus.SUBMITTED);
        Map<String, Object> breakdown = new HashMap<>();
        breakdown.put("skills", skills);
        a.setSkillBreakdown(breakdown);
        return a;
    }

    private static ExamAttempt submitted(String category) {
        ExamAttempt a = new ExamAttempt();
        a.setStatus(ExamAttemptStatus.SUBMITTED);
        a.setExamSnapshot(Map.of("category", category));
        return a;
    }

    private void exams(String category, String level, Map<String, Object>... items) {
        PageClientDTO<Map<String, Object>> page = PageClientDTO.<Map<String, Object>>builder().items(List.of(items)).build();
        ClientApiResponse<PageClientDTO<Map<String, Object>>> res = new ClientApiResponse<>();
        res.setData(page);
        if (level == null) {
            when(contentServiceClient.listPublishedExams(eq(category), isNull(), anyInt(), anyInt())).thenReturn(res);
        } else {
            when(contentServiceClient.listPublishedExams(eq(category), eq(level), anyInt(), anyInt())).thenReturn(res);
        }
    }

    @Test
    @DisplayName("Mỗi cấp CEFR có chỉ tiêu, số bài kỹ năng và thưởng khác nhau")
    void levelTargets() {
        assertThat(DailyTaskRules.forLevel("A1", List.of())).extracting("reviewCards", "newWords", "xpReward").containsExactly(10, 5, 30);
        assertThat(DailyTaskRules.forLevel("A2", List.of())).extracting("reviewCards", "newWords", "xpReward").containsExactly(15, 8, 40);
        assertThat(DailyTaskRules.forLevel("B1", List.of())).extracting("reviewCards", "newWords", "xpReward").containsExactly(20, 10, 50);
        assertThat(DailyTaskRules.forLevel("B2", List.of()).skills()).hasSize(3);
        assertThat(DailyTaskRules.forLevel("C1", List.of())).extracting("reviewCards", "newWords", "xpReward").containsExactly(30, 15, 70);
        assertThat(DailyTaskRules.forLevel(null, List.of())).isSameAs(DailyTaskRules.NO_PLACEMENT);
    }

    @Test
    @DisplayName("Kỹ năng yếu được ưu tiên, từ vựng không thành bài kỹ năng")
    void weakSkillsFirst() {
        assertThat(DailyTaskRules.forLevel("B1", List.of("vocabulary", "grammar")).skills())
                .containsExactly("grammar", "listening");
        assertThat(DailyTaskRules.forLevel("A1", List.of("reading")).skills())
                .containsExactly("reading", "grammar");
    }

    @Test
    @DisplayName("Bài giao trong ngày cố định cho cùng người, cùng ngày")
    void pickIsStablePerDay() {
        List<Integer> ids = List.of(1, 2, 3, 4, 5);
        assertThat(DailyTaskRules.pickForDay(ids, 7, 100, "listening"))
                .isEqualTo(DailyTaskRules.pickForDay(ids, 7, 100, "listening"));
        assertThat(DailyTaskRules.<Integer>pickForDay(List.of(), 7, 100, "x")).isNull();
    }

    @Test
    @DisplayName("Chưa làm bài đầu vào: nhiệm vụ mặc định kèm làm bài kiểm tra đầu vào")
    void noPlacement() {
        when(examAttemptRepository.findFirstByUserIdAndStatusAndCefrLevelIsNotNullOrderBySubmittedAtDesc(USER, ExamAttemptStatus.SUBMITTED))
                .thenReturn(Optional.empty());
        when(examAttemptRepository.findByUserIdAndSubmittedAtGreaterThanEqual(eq(USER), any())).thenReturn(List.of());

        DailyTaskPlanner.DailyPlan plan = planner().planFor(USER);

        assertThat(plan.tasks()).extracting(t -> t.get("kind")).containsExactly("REVIEW_CARDS", "LEARN_WORDS", "PLACEMENT");
        assertThat(plan.allCompleted()).isFalse();
    }

    @Test
    @DisplayName("Trình độ B1 yếu nghe: giao bài nghe B1 cụ thể, tiến độ đếm từ bài đã nộp hôm nay")
    void levelPlanWithExamAndProgress() {
        when(examAttemptRepository.findFirstByUserIdAndStatusAndCefrLevelIsNotNullOrderBySubmittedAtDesc(USER, ExamAttemptStatus.SUBMITTED))
                .thenReturn(Optional.of(placement("B1", Map.of("listening", 40, "reading", 70, "grammar", 80, "vocabulary", 90))));
        when(reviewLogRepository.countByUserSince(eq(USER), any())).thenReturn(25L);
        when(srsStateRepository.countByUserIdAndLearnedAtGreaterThanEqual(eq(USER), any())).thenReturn(3L);
        when(examAttemptRepository.findByUserIdAndSubmittedAtGreaterThanEqual(eq(USER), any()))
                .thenReturn(List.of(submitted("LISTENING")));
        exams("LISTENING", "B1", Map.of("id", 11, "title", "Listening B1"));
        exams("READING", "B1");
        exams("READING", null, Map.of("id", 21, "title", "Reading any"));

        DailyTaskPlanner.DailyPlan plan = planner().planFor(USER);
        List<Map<String, Object>> tasks = plan.tasks();

        assertThat(plan.level().level()).isEqualTo("B1");
        assertThat(tasks).hasSize(4);
        assertThat(tasks.get(0)).containsEntry("targetCount", 20).containsEntry("currentCount", 20).containsEntry("isCompleted", true);
        assertThat(tasks.get(1)).containsEntry("targetCount", 10).containsEntry("currentCount", 3).containsEntry("isCompleted", false);
        assertThat(tasks.get(2)).containsEntry("skill", "listening").containsEntry("examId", 11).containsEntry("isCompleted", true);
        assertThat(tasks.get(3)).containsEntry("skill", "reading").containsEntry("examId", 21).containsEntry("isCompleted", false);
        assertThat(plan.allCompleted()).isFalse();
    }

    @Test
    @DisplayName("Bài đọc học xong hôm nay (học liệu riêng) được tính cho nhiệm vụ đọc hiểu")
    void readingLessonCountsForReadingTask() {
        when(examAttemptRepository.findFirstByUserIdAndStatusAndCefrLevelIsNotNullOrderBySubmittedAtDesc(USER, ExamAttemptStatus.SUBMITTED))
                .thenReturn(Optional.of(placement("B1", Map.of("listening", 40, "reading", 70, "grammar", 80, "vocabulary", 90))));
        when(examAttemptRepository.findByUserIdAndSubmittedAtGreaterThanEqual(eq(USER), any())).thenReturn(List.of());
        com.englishsmart.learning.entity.StudySession reading = new com.englishsmart.learning.entity.StudySession();
        reading.setActivities(Map.of("kind", "READING", "contentId", "14"));
        when(studySessionRepository.findByUserIdAndEndedAtGreaterThanEqual(eq(USER), any())).thenReturn(List.of(reading));

        List<Map<String, Object>> tasks = planner().planFor(USER).tasks();

        assertThat(tasks.get(2)).containsEntry("skill", "listening").containsEntry("isCompleted", false);
        assertThat(tasks.get(3)).containsEntry("skill", "reading").containsEntry("currentCount", 1).containsEntry("isCompleted", true);
    }

    @Test
    @DisplayName("Đăng nhập mới, chưa học gì: không nhiệm vụ nào hoàn thành")
    void nothingDoneYet() {
        when(examAttemptRepository.findFirstByUserIdAndStatusAndCefrLevelIsNotNullOrderBySubmittedAtDesc(USER, ExamAttemptStatus.SUBMITTED))
                .thenReturn(Optional.of(placement("A2", Map.of())));
        when(examAttemptRepository.findByUserIdAndSubmittedAtGreaterThanEqual(eq(USER), any())).thenReturn(List.of());

        DailyTaskPlanner.DailyPlan plan = planner().planFor(USER);

        assertThat(plan.tasks()).allSatisfy(t -> assertThat(t).containsEntry("isCompleted", false).containsEntry("currentCount", 0));
        assertThat(plan.allCompleted()).isFalse();
    }

    @Test
    @DisplayName("Bài kiểm tra đầu vào không được tính là bài kỹ năng")
    void placementAttemptDoesNotCountAsSkillExam() {
        ExamAttempt placementToday = placement("A2", Map.of());
        placementToday.setExamSnapshot(Map.of("category", "LISTENING"));
        when(examAttemptRepository.findFirstByUserIdAndStatusAndCefrLevelIsNotNullOrderBySubmittedAtDesc(USER, ExamAttemptStatus.SUBMITTED))
                .thenReturn(Optional.of(placementToday));
        when(examAttemptRepository.findByUserIdAndSubmittedAtGreaterThanEqual(eq(USER), any())).thenReturn(List.of(placementToday));
        when(contentServiceClient.listPublishedExams(any(), any(), anyInt(), anyInt())).thenThrow(new RuntimeException("down"));

        DailyTaskPlanner.DailyPlan plan = planner().planFor(USER);

        assertThat(plan.tasks()).filteredOn(t -> "SKILL_EXAM".equals(t.get("kind")))
                .allSatisfy(t -> {
                    assertThat(t).containsEntry("currentCount", 0);
                    assertThat(t).doesNotContainKey("examId");
                });
    }
}
