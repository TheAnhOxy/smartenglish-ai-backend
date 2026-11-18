package com.englishsmart.learning.service;

import com.englishsmart.learning.dto.response.LearningPlanDTO;
import com.englishsmart.learning.entity.ExamAttempt;
import com.englishsmart.learning.enums.ExamAttemptStatus;
import com.englishsmart.learning.enums.LessonProgressStatus;
import com.englishsmart.learning.repository.ExamAttemptRepository;
import com.englishsmart.learning.repository.LessonProgressRepository;
import com.englishsmart.learning.repository.ReviewLogRepository;
import com.englishsmart.learning.service.impl.LearningPlanServiceImpl;
import com.englishsmart.learning.util.LearningPlanRules;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LearningPlanServiceTest {

    @Mock
    private ExamAttemptRepository examAttemptRepository;
    @Mock
    private ReviewLogRepository reviewLogRepository;
    @Mock
    private LessonProgressRepository lessonProgressRepository;

    private LearningPlanServiceImpl service() {
        return new LearningPlanServiceImpl(examAttemptRepository, reviewLogRepository, lessonProgressRepository);
    }

    private ExamAttempt attempt(String cefr, Map<String, Object> skills) {
        ExamAttempt a = new ExamAttempt();
        a.setCefrLevel(cefr);
        Map<String, Object> breakdown = new HashMap<>();
        breakdown.put("skills", skills);
        a.setSkillBreakdown(breakdown);
        return a;
    }

    @Test
    @DisplayName("Mục tiêu tuần tăng theo trình độ CEFR")
    void weeklyTargetsByLevel() {
        assertThat(LearningPlanRules.weeklyTargets("A1")).isEqualTo(new LearningPlanRules.WeeklyTargets(3, 50));
        assertThat(LearningPlanRules.weeklyTargets("A2")).isEqualTo(new LearningPlanRules.WeeklyTargets(3, 60));
        assertThat(LearningPlanRules.weeklyTargets("B1")).isEqualTo(new LearningPlanRules.WeeklyTargets(4, 80));
        assertThat(LearningPlanRules.weeklyTargets("B2")).isEqualTo(new LearningPlanRules.WeeklyTargets(5, 100));
        assertThat(LearningPlanRules.weeklyTargets("C1")).isEqualTo(new LearningPlanRules.WeeklyTargets(5, 120));
        assertThat(LearningPlanRules.weeklyTargets(null)).isEqualTo(new LearningPlanRules.WeeklyTargets(3, 50));
    }

    @Test
    @DisplayName("Kỹ năng yếu: dưới 60%, thấp nhất trước, tối đa 2")
    void weakSkillsBelowThreshold() {
        Map<String, Integer> skills = new LinkedHashMap<>();
        skills.put("vocabulary", 100);
        skills.put("grammar", 55);
        skills.put("reading", 50);
        skills.put("listening", 0);
        assertThat(LearningPlanRules.weakSkills(skills)).containsExactly("listening", "reading");
        assertThat(LearningPlanRules.weakSkills(Map.of("vocabulary", 60, "grammar", 90))).isEmpty();
        assertThat(LearningPlanRules.weakSkills(null)).isEmpty();
    }

    @Test
    @DisplayName("Tuần bắt đầu từ thứ Hai")
    void weekStartsOnMonday() {
        assertThat(LearningPlanRules.weekStart(LocalDate.of(2026, 11, 18))).isEqualTo(LocalDate.of(2026, 11, 16));
        assertThat(LearningPlanRules.weekStart(LocalDate.of(2026, 11, 16))).isEqualTo(LocalDate.of(2026, 11, 16));
        assertThat(LearningPlanRules.weekStart(LocalDate.of(2026, 11, 22))).isEqualTo(LocalDate.of(2026, 11, 16));
    }

    @Test
    @DisplayName("Kế hoạch lấy kỹ năng từ bài đầu vào gần nhất và đếm tiến độ từ thứ Hai")
    void planFromLatestPlacement() {
        Map<String, Object> skills = new LinkedHashMap<>();
        skills.put("vocabulary", 100);
        skills.put("grammar", 100);
        skills.put("reading", 50);
        skills.put("listening", 0);
        when(examAttemptRepository.findFirstByUserIdAndStatusAndCefrLevelIsNotNullOrderBySubmittedAtDesc(58L, ExamAttemptStatus.SUBMITTED))
                .thenReturn(Optional.of(attempt("B1", skills)));
        when(lessonProgressRepository.countCompletedSince(eq(58L), eq(LessonProgressStatus.COMPLETED), any())).thenReturn(1L);
        when(reviewLogRepository.countByUserSince(eq(58L), any())).thenReturn(15L);

        LearningPlanDTO plan = service().getLearningPlan(58L);

        assertThat(plan.isPlacementCompleted()).isTrue();
        assertThat(plan.getCefrLevel()).isEqualTo("B1");
        assertThat(plan.getRecommendedGoal()).isEqualTo("TOEIC 650+ / B1 Preliminary");
        assertThat(plan.getSkills()).containsEntry("listening", 0).containsEntry("reading", 50);
        assertThat(plan.getWeakSkills()).containsExactly("listening", "reading");
        assertThat(plan.getWeeklyGoal().getLessonsTarget()).isEqualTo(4);
        assertThat(plan.getWeeklyGoal().getCardsTarget()).isEqualTo(80);
        assertThat(plan.getWeeklyGoal().getLessonsDone()).isEqualTo(1);
        assertThat(plan.getWeeklyGoal().getCardsReviewed()).isEqualTo(15);

        ArgumentCaptor<OffsetDateTime> since = ArgumentCaptor.forClass(OffsetDateTime.class);
        verify(reviewLogRepository).countByUserSince(eq(58L), since.capture());
        assertThat(since.getValue().getDayOfWeek()).isEqualTo(java.time.DayOfWeek.MONDAY);
        assertThat(since.getValue().getHour()).isZero();
        assertThat(plan.getWeeklyGoal().getWeekStart()).isEqualTo(since.getValue().toLocalDate());
    }

    @Test
    @DisplayName("Chưa làm bài đầu vào: không có kỹ năng, mục tiêu tuần mặc định A1")
    void planWithoutPlacement() {
        when(examAttemptRepository.findFirstByUserIdAndStatusAndCefrLevelIsNotNullOrderBySubmittedAtDesc(58L, ExamAttemptStatus.SUBMITTED))
                .thenReturn(Optional.empty());

        LearningPlanDTO plan = service().getLearningPlan(58L);

        assertThat(plan.isPlacementCompleted()).isFalse();
        assertThat(plan.getSkills()).isEmpty();
        assertThat(plan.getWeakSkills()).isEmpty();
        assertThat(plan.getWeeklyGoal().getCardsTarget()).isEqualTo(50);
    }

    @Test
    @DisplayName("Khách (userId 0): không truy vấn dữ liệu cá nhân")
    void guestGetsEmptyPlan() {
        LearningPlanDTO plan = service().getLearningPlan(0L);

        assertThat(plan.isPlacementCompleted()).isFalse();
        assertThat(plan.getWeeklyGoal()).isNull();
        assertThat(plan.getWeakSkills()).isEqualTo(List.of());
        verifyNoInteractions(examAttemptRepository, reviewLogRepository, lessonProgressRepository);
    }
}
