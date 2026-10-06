package com.englishsmart.learning.repository;

import com.englishsmart.learning.entity.ExamAttempt;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class ExamLearningActivityRepository {

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public boolean claimDailyReward(ExamAttempt attempt, LocalDate rewardDate) {
        // Serialize reward decisions for the same user/exam inside the current transaction.
        jdbcTemplate.queryForList(
                "SELECT pg_advisory_xact_lock(?, ?)",
                attempt.getUserId().intValue(),
                attempt.getExamId().intValue());

        Integer claimed = jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM learning.exam_attempts
                WHERE user_id = ? AND exam_id = ? AND reward_date = ? AND xp_earned > 0
                """, Integer.class, attempt.getUserId(), attempt.getExamId(), rewardDate);
        return claimed == null || claimed == 0;
    }

    public void recordSubmission(ExamAttempt attempt, LocalDate statDate, String platform) {
        int durationSec = Math.max(0, attempt.getTimeSpentSeconds() != null ? attempt.getTimeSpentSeconds() : 0);
        int studyMinutes = durationSec == 0 ? 0 : Math.max(1, (int) Math.ceil(durationSec / 60.0));
        BigDecimal score = attempt.getScorePercentage() != null ? attempt.getScorePercentage() : BigDecimal.ZERO;
        int xp = Math.max(0, attempt.getXpEarned() != null ? attempt.getXpEarned() : 0);

        Map<String, Object> activity = new LinkedHashMap<>();
        activity.put("type", "EXAM");
        activity.put("attemptId", attempt.getId());
        activity.put("examId", attempt.getExamId());
        activity.put("category", attempt.getExamSnapshot() != null ? attempt.getExamSnapshot().get("category") : null);
        activity.put("scorePercentage", score);

        jdbcTemplate.update("""
                INSERT INTO learning.study_sessions
                    (user_id, started_at, ended_at, duration_sec, activities, xp_earned, words_studied, platform)
                VALUES (?, ?, ?, ?, ?::jsonb, ?, 0, ?)
                """, attempt.getUserId(), attempt.getStartedAt(), attempt.getSubmittedAt(), durationSec,
                toJson(activity), xp, normalizePlatform(platform));

        jdbcTemplate.update("""
                INSERT INTO learning.daily_learning_stats
                    (user_id, stat_date, quizzes_done, quiz_avg_score, study_minutes, active_features)
                VALUES (?, ?, 1, ?, ?, ARRAY['exam']::text[])
                ON CONFLICT (user_id, stat_date) DO UPDATE SET
                    quiz_avg_score = ROUND((
                        COALESCE(learning.daily_learning_stats.quiz_avg_score, 0)
                        * COALESCE(learning.daily_learning_stats.quizzes_done, 0)
                        + EXCLUDED.quiz_avg_score
                    ) / (COALESCE(learning.daily_learning_stats.quizzes_done, 0) + 1), 2),
                    quizzes_done = COALESCE(learning.daily_learning_stats.quizzes_done, 0) + 1,
                    study_minutes = COALESCE(learning.daily_learning_stats.study_minutes, 0) + EXCLUDED.study_minutes,
                    active_features = CASE
                        WHEN 'exam' = ANY(COALESCE(learning.daily_learning_stats.active_features, ARRAY[]::text[]))
                            THEN learning.daily_learning_stats.active_features
                        ELSE array_append(COALESCE(learning.daily_learning_stats.active_features, ARRAY[]::text[]), 'exam')
                    END
                """, attempt.getUserId(), statDate, score, studyMinutes);

        jdbcTemplate.update("""
                UPDATE learning.daily_plans SET
                    quiz_done = COALESCE(quiz_done, 0) + 1,
                    xp_earned = COALESCE(xp_earned, 0) + ?,
                    plan_status = CASE
                        WHEN COALESCE(quiz_done, 0) + 1 >= COALESCE(quiz_target, 0)
                             AND COALESCE(flashcard_done, 0) >= COALESCE(flashcard_target, 0)
                            THEN 'COMPLETED'
                        ELSE 'PARTIAL'
                    END
                WHERE user_id = ? AND plan_date = ?
                """, xp, attempt.getUserId(), statDate);

        if (xp > 0) {
            jdbcTemplate.update("""
                    UPDATE learning.league_members member SET
                        xp_this_week = COALESCE(member.xp_this_week, 0) + ?
                    FROM learning.league_rooms room
                    WHERE member.league_room_id = room.id
                      AND member.user_id = ?
                      AND ? BETWEEN room.week_start AND room.week_end
                    """, xp, attempt.getUserId(), statDate);
        }
    }

    /** Awards configured QUIZ badges using both micro-quiz and exam histories. */
    public int awardEligibleQuizBadges(Long userId) {
        Integer perfectCount = jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM (
                    SELECT id FROM learning.attempts
                    WHERE user_id = ? AND status = 'COMPLETED' AND score_pct = 100
                    UNION ALL
                    SELECT id FROM learning.exam_attempts
                    WHERE user_id = ? AND status = 'SUBMITTED' AND score_percentage = 100
                ) perfect_attempts
                """, Integer.class, userId, userId);

        List<Map<String, Object>> eligible = jdbcTemplate.queryForList("""
                SELECT id, COALESCE(xp_reward, 0) AS xp_reward
                FROM learning.badge_definitions
                WHERE category = 'QUIZ'
                  AND condition_type = 'PERFECT_QUIZZES'
                  AND condition_value <= ?
                """, perfectCount != null ? perfectCount : 0);

        int awardedXp = 0;
        for (Map<String, Object> badge : eligible) {
            long badgeId = ((Number) badge.get("id")).longValue();
            int inserted = jdbcTemplate.update("""
                    INSERT INTO learning.user_badges(user_id, badge_id, earned_at, is_featured)
                    VALUES (?, ?, NOW(), FALSE)
                    ON CONFLICT (user_id, badge_id) DO NOTHING
                    """, userId, badgeId);
            if (inserted == 1) {
                awardedXp += ((Number) badge.get("xp_reward")).intValue();
            }
        }
        return awardedXp;
    }

    private String normalizePlatform(String platform) {
        String normalized = platform == null ? "WEB" : platform.trim().toUpperCase();
        return switch (normalized) {
            case "ANDROID", "IOS", "WEB" -> normalized;
            default -> "WEB";
        };
    }

    private String toJson(Map<String, Object> value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Không thể ghi nhận hoạt động làm bài thi", exception);
        }
    }
}
