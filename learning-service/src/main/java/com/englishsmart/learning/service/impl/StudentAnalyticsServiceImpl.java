package com.englishsmart.learning.service.impl;

import com.englishsmart.learning.dto.response.StudentProgressResponseDTO;
import com.englishsmart.learning.dto.response.StudentProgressResponseDTO.DailyStudyPointDTO;
import com.englishsmart.learning.entity.DailyLearningStat;
import com.englishsmart.learning.entity.StudySession;
import com.englishsmart.learning.entity.UserStat;
import com.englishsmart.learning.enums.LessonProgressStatus;
import com.englishsmart.learning.enums.SrsStage;
import com.englishsmart.learning.repository.*;
import com.englishsmart.learning.service.StudentAnalyticsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.TemporalAdjusters;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class StudentAnalyticsServiceImpl implements StudentAnalyticsService {

    private final UserStatRepository userStatRepository;
    private final StudySessionRepository studySessionRepository;
    private final DailyLearningStatRepository dailyLearningStatRepository;
    private final SrsStateRepository srsStateRepository;
    private final LessonProgressRepository lessonProgressRepository;
    private final AttemptRepository attemptRepository;
    private final AttemptAnswerRepository attemptAnswerRepository;

    @Override
    @Transactional(readOnly = true)
    public StudentProgressResponseDTO getStudentProgress(Long userId) {
        log.info("Fetching real student progress analytics for userId={}", userId);

        // 1. User stat (Streak, XP, etc.)
        Optional<UserStat> userStatOpt = userStatRepository.findById(userId);
        int streakDays = userStatOpt.map(UserStat::getStreakCurrent).orElse(0);

        // 2. Compute weekly calendar (Monday to Sunday)
        LocalDate today = LocalDate.now();
        LocalDate monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate sunday = monday.plusDays(6);

        OffsetDateTime startOfWeek = monday.atStartOfDay().atOffset(ZoneOffset.UTC);
        OffsetDateTime endOfWeek = sunday.plusDays(1).atStartOfDay().atOffset(ZoneOffset.UTC);

        // Query sessions & daily stats for this week
        List<StudySession> weekSessions = studySessionRepository
                .findByUserIdAndStartedAtBetweenOrderByStartedAtAsc(userId, startOfWeek, endOfWeek);

        List<DailyLearningStat> dailyStats = dailyLearningStatRepository
                .findByUserIdAndStatDateBetweenOrderByStatDateAsc(userId, monday, sunday);

        Map<LocalDate, Integer> minutesByDate = new HashMap<>();
        // Populate from StudySessions
        for (StudySession s : weekSessions) {
            if (s.getStartedAt() != null && s.getDurationSec() != null) {
                LocalDate d = s.getStartedAt().toLocalDate();
                minutesByDate.put(d, minutesByDate.getOrDefault(d, 0) + (s.getDurationSec() / 60));
            }
        }
        // Also combine with DailyLearningStat if available
        for (DailyLearningStat ds : dailyStats) {
            if (ds.getStatDate() != null && ds.getStudyMinutes() != null && ds.getStudyMinutes() > 0) {
                minutesByDate.put(ds.getStatDate(),
                        Math.max(minutesByDate.getOrDefault(ds.getStatDate(), 0), ds.getStudyMinutes()));
            }
        }

        List<DailyStudyPointDTO> weeklyChart = new ArrayList<>();
        int weeklyMinutesTotal = 0;
        String[] labels = {"T2", "T3", "T4", "T5", "T6", "T7", "CN"};

        for (int i = 0; i < 7; i++) {
            LocalDate d = monday.plusDays(i);
            int mins = minutesByDate.getOrDefault(d, 0);
            weeklyMinutesTotal += mins;

            weeklyChart.add(DailyStudyPointDTO.builder()
                    .dayLabel(labels[i])
                    .dateStr(d.toString())
                    .minutes(mins)
                    .isToday(d.equals(today))
                    .build());
        }

        // Total study minutes across all time
        Long totalSecAllTime = studySessionRepository.sumDurationSecByUserIdSince(
                userId, OffsetDateTime.of(2000, 1, 1, 0, 0, 0, 0, ZoneOffset.UTC));
        int totalStudyMinutes = (int) (totalSecAllTime / 60);
        if (totalStudyMinutes < weeklyMinutesTotal) {
            totalStudyMinutes = weeklyMinutesTotal;
        }

        // 3. SRS Vocabulary Stats
        long totalWordsLearned = srsStateRepository.countByUserId(userId);
        long masteredWords = srsStateRepository.countByUserIdAndSrsStage(userId, SrsStage.MASTERED);

        // 4. Completed Lessons
        int completedLessons = lessonProgressRepository.findByUserIdAndStatus(
                userId, LessonProgressStatus.COMPLETED).size();

        // 5. Quiz attempts & Accuracy
        long totalQuizCount = attemptRepository.countByUserId(userId);
        Long totalAnswers = attemptAnswerRepository.countTotalAnswersByUserId(userId);
        Long correctAnswers = attemptAnswerRepository.countCorrectAnswersByUserId(userId);
        Double avgResponseTimeMs = attemptAnswerRepository.findAvgResponseTimeMsByUserId(userId);

        long tAnswers = totalAnswers != null ? totalAnswers : 0L;
        long cAnswers = correctAnswers != null ? correctAnswers : 0L;

        double quizAccuracyPct = tAnswers > 0
                ? Math.round((cAnswers * 1000.0) / tAnswers) / 10.0
                : 0.0;

        double avgResponseTimeSec = avgResponseTimeMs != null && avgResponseTimeMs > 0
                ? Math.round(avgResponseTimeMs / 100.0) / 10.0
                : 0.0;

        // 6. Real Radar Chart calculation across 5 key pillars (0 - 100)
        // Vocabulary Pillar: ratio of mastered words or words learned (max cap 100)
        int vocabScore = totalWordsLearned > 0
                ? Math.min(100, (int) Math.round(((double) masteredWords / Math.max(1, totalWordsLearned)) * 80 + Math.min(20, totalWordsLearned * 2)))
                : 0;

        // Grammar Pillar: quiz accuracy weighted with quiz attempts
        int grammarScore = tAnswers > 0
                ? (int) Math.min(100, Math.round(quizAccuracyPct * 0.9 + Math.min(10, totalQuizCount * 2)))
                : 0;

        // Listening Pillar: based on recent daily stats or defaults proportional to completed lessons
        int listeningScore = completedLessons > 0 ? Math.min(100, completedLessons * 12) : 0;

        // Speaking Pillar: based on completed study sessions
        int speakingScore = weekSessions.size() > 0 ? Math.min(100, weekSessions.size() * 15) : 0;

        // Reading Pillar: based on completed lessons and quiz accuracy
        int readingScore = completedLessons > 0 || tAnswers > 0
                ? (int) Math.min(100, Math.round((completedLessons * 10.0 + quizAccuracyPct * 0.5)))
                : 0;

        Map<String, Integer> radarScores = new LinkedHashMap<>();
        radarScores.put("vocabulary", vocabScore);
        radarScores.put("grammar", grammarScore);
        radarScores.put("listening", listeningScore);
        radarScores.put("speaking", speakingScore);
        radarScores.put("reading", readingScore);

        return StudentProgressResponseDTO.builder()
                .totalStudyMinutes(totalStudyMinutes)
                .weeklyMinutes(weeklyMinutesTotal)
                .streakDays(streakDays)
                .totalWordsLearned((int) totalWordsLearned)
                .masteredWords((int) masteredWords)
                .lessonsCompleted(completedLessons)
                .totalQuizCount((int) totalQuizCount)
                .quizAccuracyPct(quizAccuracyPct)
                .avgResponseTimeSec(avgResponseTimeSec)
                .weeklyChart(weeklyChart)
                .skillRadarScores(radarScores)
                .build();
    }
}
