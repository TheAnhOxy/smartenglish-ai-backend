package com.englishsmart.learning.service.impl;

import com.englishsmart.learning.dto.response.LearningPlanDTO;
import com.englishsmart.learning.entity.ExamAttempt;
import com.englishsmart.learning.enums.ExamAttemptStatus;
import com.englishsmart.learning.enums.LessonProgressStatus;
import com.englishsmart.learning.repository.ExamAttemptRepository;
import com.englishsmart.learning.repository.LessonProgressRepository;
import com.englishsmart.learning.repository.ReviewLogRepository;
import com.englishsmart.learning.service.LearningPlanService;
import com.englishsmart.learning.util.CefrEvaluationRule;
import com.englishsmart.learning.util.LearningPlanRules;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class LearningPlanServiceImpl implements LearningPlanService {

    static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final List<String> SKILL_KEYS = List.of("vocabulary", "grammar", "reading", "listening");

    private final ExamAttemptRepository examAttemptRepository;
    private final ReviewLogRepository reviewLogRepository;
    private final LessonProgressRepository lessonProgressRepository;

    /** Đồng hồ thay được trong kiểm thử để cố định "hôm nay". */
    Clock clock = Clock.system(ZONE);

    @Override
    @Transactional(readOnly = true)
    public LearningPlanDTO getLearningPlan(Long userId) {
        boolean loggedIn = userId != null && userId > 0;
        Optional<ExamAttempt> latest = loggedIn
                ? examAttemptRepository.findFirstByUserIdAndStatusAndCefrLevelIsNotNullOrderBySubmittedAtDesc(
                        userId, ExamAttemptStatus.SUBMITTED)
                : Optional.empty();

        String cefr = latest.map(ExamAttempt::getCefrLevel).orElse(null);
        Map<String, Integer> skills = latest.map(LearningPlanServiceImpl::readSkills).orElse(Map.of());

        LearningPlanDTO.LearningPlanDTOBuilder plan = LearningPlanDTO.builder()
                .placementCompleted(latest.isPresent())
                .cefrLevel(cefr)
                .recommendedGoal(latest.isPresent() ? CefrEvaluationRule.recommendGoal(cefr) : null)
                .skills(skills)
                .weakSkills(LearningPlanRules.weakSkills(skills));

        if (loggedIn) {
            LocalDate weekStart = LearningPlanRules.weekStart(LocalDate.now(clock));
            OffsetDateTime since = weekStart.atStartOfDay(ZONE).toOffsetDateTime();
            LearningPlanRules.WeeklyTargets targets = LearningPlanRules.weeklyTargets(cefr);
            plan.weeklyGoal(LearningPlanDTO.WeeklyGoal.builder()
                    .weekStart(weekStart)
                    .lessonsTarget(targets.lessons())
                    .lessonsDone(lessonProgressRepository.countCompletedSince(userId, LessonProgressStatus.COMPLETED, since))
                    .cardsTarget(targets.cards())
                    .cardsReviewed(reviewLogRepository.countByUserSince(userId, since))
                    .build());
        }
        return plan.build();
    }

    /** Điểm kỹ năng lưu trong skillBreakdown.skills khi chấm bài đầu vào. */
    static Map<String, Integer> readSkills(ExamAttempt attempt) {
        Map<String, Object> breakdown = attempt.getSkillBreakdown();
        Map<String, Integer> skills = new LinkedHashMap<>();
        if (breakdown != null && breakdown.get("skills") instanceof Map<?, ?> raw) {
            for (String key : SKILL_KEYS) {
                if (raw.get(key) instanceof Number n) {
                    skills.put(key, Math.max(0, Math.min(100, n.intValue())));
                }
            }
        }
        return skills;
    }
}
