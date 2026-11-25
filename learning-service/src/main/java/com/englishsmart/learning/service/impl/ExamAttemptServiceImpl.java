package com.englishsmart.learning.service.impl;

import com.englishsmart.learning.client.ContentServiceClient;
import com.englishsmart.learning.client.dto.ClientApiResponse;
import com.englishsmart.learning.dto.request.SubmitExamAttemptRequest;
import com.englishsmart.learning.dto.response.ExamAttemptResultResponseDTO;
import com.englishsmart.learning.dto.response.ExamAttemptSessionResponseDTO;
import com.englishsmart.learning.entity.ExamAttempt;
import com.englishsmart.learning.entity.UserStat;
import com.englishsmart.learning.enums.ExamAttemptStatus;
import com.englishsmart.learning.enums.LeagueLevel;
import com.englishsmart.learning.exception.ForBiddenException;
import com.englishsmart.learning.exception.ResourceNotFoundException;
import com.englishsmart.learning.repository.ExamAttemptRepository;
import com.englishsmart.learning.repository.ExamLearningActivityRepository;
import com.englishsmart.learning.repository.UserStatRepository;
import com.englishsmart.learning.service.ExamAttemptService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class ExamAttemptServiceImpl implements ExamAttemptService {

    private final ExamAttemptRepository examAttemptRepository;
    private final ExamLearningActivityRepository examLearningActivityRepository;
    private final UserStatRepository userStatRepository;
    private final ContentServiceClient contentServiceClient;
    private final ModelMapper modelMapper;

    // Bảng quy đổi điểm TOEIC Listening chuẩn ETS (0 - 100 câu đúng, thang điểm 5 - 495)
    private static final int[] TOEIC_LISTENING_SCORES = {
        5,   // 0
        5, 5, 5, 5, 5, 5,   // 1 - 6
        10, 15, 20, 25, 30, // 7 - 11
        35, 40, 45, 50, 55, // 12 - 16
        60, 65, 70, 75, 80, // 17 - 21
        85, 90, 95, 100, 110, // 22 - 26
        115, 120, 125, 130, 135, // 27 - 31
        140, 145, 150, 160, 165, // 32 - 36
        170, 175, 180, 185, 190, // 37 - 41
        195, 200, 210, 215, 220, // 42 - 46
        230, 240, 245, 250, 255, // 47 - 51
        260, 270, 275, 280, 290, // 52 - 56
        295, 300, 310, 315, 320, // 57 - 61
        325, 330, 340, 345, 350, // 62 - 66
        360, 365, 370, 380, 385, // 67 - 71
        390, 395, 400, 405, 410, // 72 - 76
        420, 425, 430, 440, 445, // 77 - 81
        450, 460, 465, 470, 475, // 82 - 86
        480, 485, 490, 495, 495, // 87 - 91
        495, 495, 495, 495, 495, 495, 495, 495, 495 // 92 - 100
    };

    // Bảng quy đổi điểm TOEIC Reading chuẩn ETS (0 - 100 câu đúng, thang điểm 5 - 495)
    private static final int[] TOEIC_READING_SCORES = {
        5,   // 0
        5, 5, 5, 5, 5, 5, 5, 5, 5, // 1 - 9
        10, 15, 20, 25, 30, // 10 - 14
        35, 40, 45, 50, 55, // 15 - 19
        60, 65, 70, 75, 80, // 20 - 24
        85, 90, 95, 100, 110, // 25 - 29
        115, 120, 125, 130, 135, // 30 - 34
        140, 145, 150, 155, 160, // 35 - 39
        165, 170, 175, 180, 185, // 40 - 44
        190, 195, 200, 205, 210, // 45 - 49
        215, 220, 225, 230, 235, // 50 - 54
        240, 250, 255, 260, 265, // 55 - 59
        270, 280, 285, 290, 300, // 60 - 64
        305, 310, 320, 325, 330, // 65 - 69
        335, 340, 350, 355, 360, // 70 - 74
        365, 370, 380, 385, 390, // 75 - 79
        395, 400, 405, 410, 415, // 80 - 84
        420, 425, 430, 435, 445, // 85 - 89
        450, 455, 465, 470, 480, // 90 - 94
        485, 490, 495, 495, 495, 495 // 95 - 100
    };

    @Override
    @Transactional
    public ExamAttemptSessionResponseDTO startAttempt(Long userId, Long examId) {
        log.info("Bắt đầu lượt làm bài thi: userId={}, examId={}", userId, examId);

        // 1. Kiểm tra xem có phiên làm bài đang dang dở không
        Optional<ExamAttempt> activeOpt = examAttemptRepository
                .findFirstByUserIdAndExamIdAndStatusOrderByStartedAtDesc(userId, examId, ExamAttemptStatus.IN_PROGRESS);

        OffsetDateTime now = OffsetDateTime.now();

        if (activeOpt.isPresent()) {
            ExamAttempt existing = activeOpt.get();
            if (existing.getExpiresAt().isAfter(now)) {
                log.info("Khôi phục phiên làm bài thi đang diễn ra: attemptId={}", existing.getId());
                return mapToSessionDTO(existing);
            } else {
                log.info("Phiên làm bài cũ đã hết giờ, chuyển trạng thái EXPIRED: attemptId={}", existing.getId());
                existing.setStatus(ExamAttemptStatus.EXPIRED);
                examAttemptRepository.save(existing);
            }
        }

        // 2. Lấy dữ liệu đề thi từ content-service để đóng băng Snapshot
        Map<String, Object> examSnapshot = fetchExamSnapshot(examId);

        int durationMinutes = 45;
        if (examSnapshot.containsKey("durationMinutes") && examSnapshot.get("durationMinutes") instanceof Number num) {
            durationMinutes = num.intValue();
        }

        OffsetDateTime expiresAt = now.plusMinutes(durationMinutes);

        // 3. Khởi tạo bản ghi ExamAttempt mới
        ExamAttempt attempt = ExamAttempt.builder()
                .userId(userId)
                .examId(examId)
                .status(ExamAttemptStatus.IN_PROGRESS)
                .examSnapshot(examSnapshot)
                .answers(new LinkedHashMap<>())
                .bookmarks(new LinkedHashSet<>())
                .startedAt(now)
                .expiresAt(expiresAt)
                .timeSpentSeconds(0)
                .scorePercentage(BigDecimal.ZERO)
                .listeningScore(0)
                .readingScore(0)
                .totalScore(0)
                .correctAnswers(0)
                .wrongAnswers(0)
                .unanswered(0)
                .xpEarned(0)
                .build();

        ExamAttempt saved = examAttemptRepository.save(attempt);
        log.info("Tạo mới thành công phiên thi: attemptId={}", saved.getId());
        return mapToSessionDTO(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public ExamAttemptSessionResponseDTO getActiveAttempt(Long userId, Long examId) {
        ExamAttempt attempt = examAttemptRepository
                .findFirstByUserIdAndExamIdAndStatusOrderByStartedAtDesc(userId, examId, ExamAttemptStatus.IN_PROGRESS)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiên làm bài thi đang hoạt động"));

        if (attempt.getExpiresAt().isBefore(OffsetDateTime.now())) {
            throw new ResourceNotFoundException("Phiên làm bài thi đã hết hạn");
        }

        return mapToSessionDTO(attempt);
    }

    @Override
    @Transactional
    public ExamAttemptResultResponseDTO submitAttempt(Long userId, Long attemptId, SubmitExamAttemptRequest request) {
        log.info("Nộp bài thi: userId={}, attemptId={}", userId, attemptId);

        ExamAttempt attempt = examAttemptRepository.findById(attemptId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lượt thi ID: " + attemptId));

        if (!attempt.getUserId().equals(userId)) {
            throw new ForBiddenException("Lượt thi không thuộc về người dùng này");
        }

        // Nếu đã nộp trước đó thì trả về kết quả
        if (attempt.getStatus() == ExamAttemptStatus.SUBMITTED) {
            return mapToResultDTO(attempt);
        }

        OffsetDateTime now = OffsetDateTime.now();
        attempt.setSubmittedAt(now);
        attempt.setStatus(ExamAttemptStatus.SUBMITTED);
        attempt.setTimeSpentSeconds(request.getTimeSpentSeconds() != null ? request.getTimeSpentSeconds() : 0);

        if (request.getAnswers() != null) {
            attempt.setAnswers(new LinkedHashMap<>(request.getAnswers()));
        }
        if (request.getBookmarks() != null) {
            attempt.setBookmarks(new LinkedHashSet<>(request.getBookmarks()));
        }

        // Tính toán điểm số dựa trên đáp án học viên đã chọn
        calculateScores(attempt, request.getAnswers());

        LocalDate learningDate = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"));

        // Persist and credit XP once per user/exam/day. A repeated submission is still graded.
        awardDailyXp(attempt, learningDate);

        ExamAttempt saved = examAttemptRepository.saveAndFlush(attempt);
        int badgeXp = examLearningActivityRepository.awardEligibleQuizBadges(userId);
        if (badgeXp > 0) {
            creditUserXp(userId, badgeXp);
            saved.setXpEarned(Optional.ofNullable(saved.getXpEarned()).orElse(0) + badgeXp);
            saved = examAttemptRepository.saveAndFlush(saved);
        }
        examLearningActivityRepository.recordSubmission(saved, learningDate, request.getPlatform());
        log.info("Đã chấm điểm và lưu kết quả bài thi: attemptId={}, totalScore={}, xpEarned={}",
                saved.getId(), saved.getTotalScore(), saved.getXpEarned());

        return mapToResultDTO(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public ExamAttemptResultResponseDTO getAttemptResult(Long userId, Long attemptId) {
        ExamAttempt attempt = examAttemptRepository.findById(attemptId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lượt thi ID: " + attemptId));

        if (!attempt.getUserId().equals(userId)) {
            throw new ForBiddenException("Lượt thi không thuộc về người dùng này");
        }

        return mapToResultDTO(attempt);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ExamAttemptResultResponseDTO> getUserAttempts(Long userId, Long examId, Pageable pageable) {
        Page<ExamAttempt> page = (examId != null)
                ? examAttemptRepository.findByUserIdAndExamIdOrderByStartedAtDesc(userId, examId, pageable)
                : examAttemptRepository.findByUserIdOrderByStartedAtDesc(userId, pageable);

        return page.map(this::mapToResultDTO);
    }

    @Override
    @Transactional
    public void saveAnswer(Long userId, Long attemptId, String questionId, String selectedAnswer, Boolean bookmarked) {
        ExamAttempt attempt = examAttemptRepository.findById(attemptId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lượt thi ID: " + attemptId));

        if (!attempt.getUserId().equals(userId)) {
            throw new ForBiddenException("Lượt thi không thuộc về người dùng này");
        }

        if (attempt.getStatus() != ExamAttemptStatus.IN_PROGRESS) {
            // Ignore saves after submission (idempotent)
            return;
        }

        if (questionId != null && selectedAnswer != null && !selectedAnswer.isBlank()) {
            Map<String, String> answers = new LinkedHashMap<>(attempt.getAnswers());
            answers.put(questionId, selectedAnswer.trim().toUpperCase());
            attempt.setAnswers(answers);
        }

        if (bookmarked != null && questionId != null) {
            Set<String> bookmarks = new LinkedHashSet<>(attempt.getBookmarks());
            if (bookmarked) {
                bookmarks.add(questionId);
            } else {
                bookmarks.remove(questionId);
            }
            attempt.setBookmarks(bookmarks);
        }

        examAttemptRepository.save(attempt);
        log.debug("saveAnswer: attemptId={}, questionId={}, answer={}, bookmarked={}", attemptId, questionId, selectedAnswer, bookmarked);
    }

    // ─── Private Helpers ────────────────────────────────────────────────────────

    private Map<String, Object> fetchExamSnapshot(Long examId) {
        try {
            ClientApiResponse<Map<String, Object>> response = contentServiceClient.getExamInternalById(examId);
            if (response != null && response.getData() != null) {
                return response.getData();
            }
        } catch (Exception ex) {
            log.warn("getExamInternalById không thành công, thử fallback sang getExamById (examId={}): {}", examId, ex.getMessage());
        }

        try {
            ClientApiResponse<Map<String, Object>> response = contentServiceClient.getExamById(examId);
            if (response != null && response.getData() != null) {
                return response.getData();
            }
        } catch (Exception ex) {
            log.error("Không thể lấy dữ liệu đề thi từ content-service (examId={})", examId, ex);
            throw new ResourceNotFoundException("Không thể tải dữ liệu bài thi ID: " + examId);
        }
        throw new ResourceNotFoundException("Bài thi ID " + examId + " không có dữ liệu");
    }

    @SuppressWarnings("unchecked")
    private void calculateScores(ExamAttempt attempt, Map<String, String> userAnswers) {
        Map<String, Object> snapshot = attempt.getExamSnapshot();
        List<Map<String, Object>> questions = null;
        if (snapshot != null && snapshot.get("questions") instanceof List<?> list) {
            questions = (List<Map<String, Object>>) list;
        }

        int totalQuestions = (questions != null && !questions.isEmpty())
                ? questions.size()
                : (snapshot != null && snapshot.get("totalQuestions") instanceof Number num ? num.intValue() : 30);

        int correct = 0;
        int wrong = 0;
        int listeningCorrect = 0;
        int readingCorrect = 0;
        int listeningTotal = 0;
        int readingTotal = 0;
        String category = snapshot != null && snapshot.get("category") != null
                ? String.valueOf(snapshot.get("category")).toUpperCase(Locale.ROOT)
                : "";
        boolean isToeic = category.startsWith("TOEIC");

        if (questions != null && !questions.isEmpty()) {
            for (Map<String, Object> q : questions) {
                Object rawQuestionId = q.get("questionId") != null ? q.get("questionId") : q.get("id");
                String qId = rawQuestionId != null ? String.valueOf(rawQuestionId) : "";
                String qNum = q.get("questionNumber") != null ? String.valueOf(q.get("questionNumber")) : null;
                String expected = q.get("correctAnswer") != null ? String.valueOf(q.get("correctAnswer")).trim() : "";

                int partNumber = 1;
                if (q.get("part") instanceof Number num) {
                    partNumber = num.intValue();
                } else if (q.get("part") != null) {
                    String partStr = String.valueOf(q.get("part")).replaceAll("\\D", "");
                    if (!partStr.isEmpty()) {
                        partNumber = Integer.parseInt(partStr);
                    }
                }

                boolean isListening = isToeic && partNumber <= 4;
                if (isToeic) {
                    if (isListening) listeningTotal++;
                    else readingTotal++;
                }

                String given = null;
                if (userAnswers != null) {
                    if (userAnswers.containsKey(qId)) {
                        given = userAnswers.get(qId);
                    } else if (qNum != null && userAnswers.containsKey(qNum)) {
                        given = userAnswers.get(qNum);
                    } else if (userAnswers.containsKey("q" + qNum)) {
                        given = userAnswers.get("q" + qNum);
                    }
                }

                if (given != null && !given.trim().isEmpty()) {
                    if (!expected.isEmpty() && answerMatches(given, expected, q.get("options"))) {
                        correct++;
                        if (isToeic) {
                            if (isListening) listeningCorrect++;
                            else readingCorrect++;
                        }
                    } else {
                        wrong++;
                    }
                }
            }
        } else {
            int answeredCount = userAnswers != null ? userAnswers.size() : 0;
            correct = answeredCount;
            wrong = 0;
        }

        int unanswered = Math.max(0, totalQuestions - (correct + wrong));
        double pct = totalQuestions > 0 ? ((double) correct / (double) totalQuestions) * 100.0 : 0.0;
        BigDecimal scorePercentage = BigDecimal.valueOf(pct).setScale(2, RoundingMode.HALF_UP);

        int listeningScore = 0;
        int readingScore = 0;
        int totalScore = 0;

        if (isToeic) {
            // Chuẩn hóa về thang 100 câu nếu đề thi rút gọn/mini, hoặc tra trực tiếp nếu đề chuẩn 100 câu
            if (listeningTotal > 0) {
                int rawL100 = (int) Math.round(((double) listeningCorrect / listeningTotal) * 100.0);
                rawL100 = Math.max(0, Math.min(100, rawL100));
                listeningScore = TOEIC_LISTENING_SCORES[rawL100];
            } else {
                listeningScore = 5; // Mức sàn chuẩn ETS TOEIC Listening
            }

            if (readingTotal > 0) {
                int rawR100 = (int) Math.round(((double) readingCorrect / readingTotal) * 100.0);
                rawR100 = Math.max(0, Math.min(100, rawR100));
                readingScore = TOEIC_READING_SCORES[rawR100];
            } else {
                readingScore = 5; // Mức sàn chuẩn ETS TOEIC Reading
            }

            // Bảng ETS có mức sàn 5 điểm/phần; không làm đúng câu nào thì tính 0 để học viên không thấy "10 điểm" khi bỏ trống
            if (listeningCorrect == 0) listeningScore = 0;
            if (readingCorrect == 0) readingScore = 0;
            totalScore = listeningScore + readingScore;
        } else {
            listeningScore = 0;
            readingScore = 0;
            totalScore = (int) Math.round(pct);
        }

        int configuredXp = snapshot != null && snapshot.get("xpReward") instanceof Number number
                ? Math.max(0, number.intValue())
                : 100;
        int xpEarned = correct > 0 ? (int) Math.round(configuredXp * pct / 100.0) : 0;

        attempt.setCorrectAnswers(correct);
        attempt.setWrongAnswers(wrong);
        attempt.setUnanswered(unanswered);
        attempt.setScorePercentage(scorePercentage);
        attempt.setListeningScore(listeningScore);
        attempt.setReadingScore(readingScore);
        attempt.setTotalScore(totalScore);
        attempt.setXpEarned(xpEarned);

        Map<String, Object> skillBreakdown = new LinkedHashMap<>();
        skillBreakdown.put("listeningAccuracy", listeningTotal > 0 ? (int) Math.round(((double) listeningCorrect / listeningTotal) * 100) : 0);
        skillBreakdown.put("readingAccuracy", readingTotal > 0 ? (int) Math.round(((double) readingCorrect / readingTotal) * 100) : 0);
        attempt.setSkillBreakdown(skillBreakdown);
    }

    private void awardDailyXp(ExamAttempt attempt, LocalDate rewardDate) {
        int candidateXp = attempt.getXpEarned() != null ? attempt.getXpEarned() : 0;
        if (candidateXp <= 0) {
            attempt.setXpEarned(0);
            return;
        }

        boolean claimed = examLearningActivityRepository.claimDailyReward(attempt, rewardDate);
        if (!claimed) {
            attempt.setXpEarned(0);
            attempt.setRewardDate(null);
            log.info("Không cộng XP do user đã nhận thưởng bài thi trong ngày: userId={}, examId={}, date={}",
                    attempt.getUserId(), attempt.getExamId(), rewardDate);
            return;
        }
        attempt.setRewardDate(rewardDate);

        creditUserXp(attempt.getUserId(), candidateXp);
    }

    private void creditUserXp(Long userId, int xp) {
        if (xp <= 0) return;
        UserStat stat = userStatRepository.findById(userId)
                .orElseGet(() -> UserStat.builder()
                        .userId(userId)
                        .xpTotal(0L)
                        .xpThisWeek(0)
                        .level(1)
                        .coins(0)
                        .streakCurrent(0)
                        .streakLongest(0)
                        .streakFreezeCount((short) 0)
                        .league(LeagueLevel.BRONZE)
                        .hearts((short) 5)
                        .gems(0)
                        .totalStudyDays(0)
                        .longestSessionMin(0)
                        .build());

        long newTotalXp = (stat.getXpTotal() != null ? stat.getXpTotal() : 0L) + xp;
        stat.setXpTotal(newTotalXp);
        stat.setXpThisWeek((stat.getXpThisWeek() != null ? stat.getXpThisWeek() : 0) + xp);
        stat.setLevel((int) Math.floor(Math.sqrt(newTotalXp / 100.0)) + 1);
        userStatRepository.save(stat);
    }

    private ExamAttemptSessionResponseDTO mapToSessionDTO(ExamAttempt attempt) {
        ExamAttemptSessionResponseDTO dto = modelMapper.map(attempt, ExamAttemptSessionResponseDTO.class);
        dto.setAttemptId(attempt.getId());

        int durationMinutes = 45;
        if (attempt.getExamSnapshot() != null && attempt.getExamSnapshot().get("durationMinutes") instanceof Number num) {
            durationMinutes = num.intValue();
        }
        dto.setDurationMinutes(durationMinutes);
        return dto;
    }

    private ExamAttemptResultResponseDTO mapToResultDTO(ExamAttempt attempt) {
        ExamAttemptResultResponseDTO dto = modelMapper.map(attempt, ExamAttemptResultResponseDTO.class);
        dto.setAttemptId(attempt.getId());
        Map<String, Object> snapshot = attempt.getExamSnapshot() != null
                ? attempt.getExamSnapshot()
                : Collections.emptyMap();
        dto.setExamSnapshot(snapshot);

        String category = String.valueOf(snapshot.getOrDefault("category", "GENERAL")).toUpperCase(Locale.ROOT);
        boolean isToeic = category.startsWith("TOEIC");
        BigDecimal passingScore = toBigDecimal(snapshot.get("passingScore"), BigDecimal.ZERO);
        BigDecimal scorePercentage = attempt.getScorePercentage() != null ? attempt.getScorePercentage() : BigDecimal.ZERO;

        dto.setTitle(String.valueOf(snapshot.getOrDefault("title", "Kết quả bài kiểm tra")));
        dto.setCategory(category);
        dto.setCefrLevel(String.valueOf(snapshot.getOrDefault("cefrLevel", "")));
        dto.setDurationMinutes(toInt(snapshot.get("durationMinutes"), 0));
        int answeredTotal = Optional.ofNullable(attempt.getCorrectAnswers()).orElse(0)
                + Optional.ofNullable(attempt.getWrongAnswers()).orElse(0)
                + Optional.ofNullable(attempt.getUnanswered()).orElse(0);
        dto.setTotalQuestions(toInt(snapshot.get("totalQuestions"), answeredTotal));
        dto.setPassingScore(passingScore);
        dto.setScoringType(isToeic ? "TOEIC_ESTIMATED" : "PERCENTAGE");
        dto.setDisplayScore(isToeic ? attempt.getTotalScore() : scorePercentage.setScale(0, RoundingMode.HALF_UP).intValue());
        dto.setMaximumScore(isToeic ? 990 : 100);
        boolean passed;
        if (isToeic && passingScore.compareTo(BigDecimal.valueOf(100)) > 0) {
            passed = attempt.getTotalScore() != null && attempt.getTotalScore() >= passingScore.intValue();
        } else {
            passed = scorePercentage.compareTo(passingScore) >= 0;
        }
        dto.setPassed(passed);
        dto.setQuestions(buildResultQuestions(snapshot, attempt.getAnswers()));
        return dto;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> buildResultQuestions(Map<String, Object> snapshot, Map<String, String> answers) {
        if (!(snapshot.get("questions") instanceof List<?> rawQuestions)) return Collections.emptyList();

        List<Map<String, Object>> result = new ArrayList<>();
        for (Object rawQuestion : rawQuestions) {
            if (!(rawQuestion instanceof Map<?, ?> rawMap)) continue;
            Map<String, Object> question = new LinkedHashMap<>((Map<String, Object>) rawMap);
            String id = String.valueOf(question.getOrDefault("questionId", question.get("id")));
            String number = question.get("questionNumber") != null ? String.valueOf(question.get("questionNumber")) : null;
            String selected = answers != null ? answers.get(id) : null;
            if (selected == null && number != null && answers != null) selected = answers.get(number);
            if (selected == null && number != null && answers != null) selected = answers.get("q" + number);
            String correct = question.get("correctAnswer") != null ? String.valueOf(question.get("correctAnswer")) : null;
            question.put("selectedAnswer", selected);
            question.put("isCorrect", selected != null && correct != null && answerMatches(selected, correct, question.get("options")));
            result.add(question);
        }
        return result;
    }

    /**
     * So khớp đáp án: học viên gửi khoá (A/B/C/D) còn đề soạn trên web có thể lưu đáp án đúng là chữ ("whom"),
     * và lựa chọn có thể là chuỗi thuần hoặc đối tượng {key, text}.
     */
    static boolean answerMatches(String given, String expected, Object rawOptions) {
        if (given == null || expected == null) return false;
        String g = given.trim();
        String e = expected.trim();
        if (g.isEmpty() || e.isEmpty()) return false;
        if (!(rawOptions instanceof List<?> options) || options.isEmpty()) return g.equalsIgnoreCase(e);
        // Đáp án đúng có thể là khoá (A/B/C/D) hoặc chính chữ của lựa chọn ("a", "whom").
        // Chữ của lựa chọn được ưu tiên: câu về mạo từ có đáp án "a" không được hiểu là khoá A.
        String expectedText = isOptionText(options, e) ? e : optionText(options, e);
        String givenText = isOptionText(options, g) && optionText(options, g) == null ? g : optionText(options, g);
        if (givenText == null) givenText = g;
        if (expectedText == null) return g.equalsIgnoreCase(e);
        return givenText.equalsIgnoreCase(expectedText);
    }

    private static boolean isOptionText(List<?> options, String value) {
        for (int i = 0; i < options.size(); i++) {
            Object option = options.get(i);
            Object text = option instanceof Map<?, ?> map
                    ? (map.get("text") != null ? map.get("text") : map.get("content"))
                    : option;
            if (text != null && String.valueOf(text).trim().equalsIgnoreCase(value)) return true;
        }
        return false;
    }

    /** Nội dung của lựa chọn có khoá A/B/C/D…; null nếu khoá không hợp lệ. */
    private static String optionText(List<?> options, String key) {
        if (key.length() != 1) return null;
        int index = Character.toUpperCase(key.charAt(0)) - 'A';
        for (Object option : options) {
            if (option instanceof Map<?, ?> map) {
                Object k = map.get("key") != null ? map.get("key") : map.get("id");
                if (k != null && String.valueOf(k).equalsIgnoreCase(key)) {
                    Object text = map.get("text") != null ? map.get("text") : map.get("content");
                    return text != null ? String.valueOf(text).trim() : null;
                }
            }
        }
        if (index < 0 || index >= options.size()) return null;
        Object option = options.get(index);
        if (option instanceof Map<?, ?> map) {
            Object text = map.get("text") != null ? map.get("text") : map.get("content");
            return text != null ? String.valueOf(text).trim() : null;
        }
        return option != null ? String.valueOf(option).trim() : null;
    }

    private int toInt(Object value, int fallback) {
        if (value instanceof Number number) return number.intValue();
        try {
            return value != null ? Integer.parseInt(String.valueOf(value)) : fallback;
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private BigDecimal toBigDecimal(Object value, BigDecimal fallback) {
        if (value instanceof BigDecimal decimal) return decimal;
        if (value instanceof Number number) return BigDecimal.valueOf(number.doubleValue());
        try {
            return value != null ? new BigDecimal(String.valueOf(value)) : fallback;
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }
}
