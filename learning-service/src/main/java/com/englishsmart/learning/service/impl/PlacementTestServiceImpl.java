package com.englishsmart.learning.service.impl;

import com.englishsmart.learning.client.AuthServiceClient;
import com.englishsmart.learning.client.ContentServiceClient;
import com.englishsmart.learning.client.dto.ClientApiResponse;
import com.englishsmart.learning.dto.request.PlacementSubmitRequestDTO;
import com.englishsmart.learning.dto.response.PlacementSessionResponseDTO;
import com.englishsmart.learning.dto.response.PlacementTestResultDTO;
import com.englishsmart.learning.entity.ExamAttempt;
import com.englishsmart.learning.entity.UserStat;
import com.englishsmart.learning.enums.ExamAttemptStatus;
import com.englishsmart.learning.enums.LeagueLevel;
import com.englishsmart.learning.exception.ForBiddenException;
import com.englishsmart.learning.exception.ResourceNotFoundException;
import com.englishsmart.learning.repository.ExamAttemptRepository;
import com.englishsmart.learning.repository.UserStatRepository;
import com.englishsmart.learning.service.PlacementTestService;
import com.englishsmart.learning.util.CefrEvaluationRule;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class PlacementTestServiceImpl implements PlacementTestService {

    private final ExamAttemptRepository examAttemptRepository;
    private final UserStatRepository userStatRepository;
    private final ContentServiceClient contentServiceClient;
    private final AuthServiceClient authServiceClient;

    @Override
    @Transactional
    public PlacementSessionResponseDTO startPlacementSession(Long userId) {
        log.info("[PlacementTest] Bắt đầu phiên làm bài kiểm tra đầu vào cho user ID: {}", userId);

        // 1. Lấy dữ liệu đề thi Placement Test đầy đủ từ content-service
        Map<String, Object> examSnapshot = fetchPlacementExamSnapshot();
        Long examId = extractLong(examSnapshot.get("id"), 2L);
        String title = String.valueOf(examSnapshot.getOrDefault("title", "Bài Kiểm Tra Năng Lực Đầu Vào"));
        int durationMinutes = extractInt(examSnapshot.get("durationMinutes"), 20);
        int totalQuestions = extractInt(examSnapshot.get("totalQuestions"), 15);

        // 2. Kiểm tra nếu người dùng đã có phiên đang làm chưa hết hạn -> khôi phục
        OffsetDateTime now = OffsetDateTime.now();
        Optional<ExamAttempt> activeOpt = examAttemptRepository
                .findFirstByUserIdAndExamIdAndStatusOrderByStartedAtDesc(userId, examId, ExamAttemptStatus.IN_PROGRESS);

        if (activeOpt.isPresent()) {
            ExamAttempt existing = activeOpt.get();
            if (existing.getExpiresAt().isAfter(now)) {
                log.info("[PlacementTest] Khôi phục phiên làm bài đang diễn ra: attemptId={}", existing.getId());
                return PlacementSessionResponseDTO.builder()
                        .attemptId(existing.getId())
                        .examId(existing.getExamId())
                        .title(title)
                        .durationMinutes(durationMinutes)
                        .totalQuestions(totalQuestions)
                        .questions(sanitizeQuestions(existing.getExamSnapshot()))
                        .answers(existing.getAnswers() != null ? existing.getAnswers() : Collections.emptyMap())
                        .build();
            } else {
                existing.setStatus(ExamAttemptStatus.EXPIRED);
                examAttemptRepository.save(existing);
            }
        }

        // 3. Tạo mới phiên làm bài thi Placement
        ExamAttempt attempt = ExamAttempt.builder()
                .userId(userId)
                .examId(examId)
                .status(ExamAttemptStatus.IN_PROGRESS)
                .examSnapshot(examSnapshot)
                .answers(new LinkedHashMap<>())
                .bookmarks(new LinkedHashSet<>())
                .startedAt(now)
                .expiresAt(now.plusMinutes(durationMinutes))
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
        log.info("[PlacementTest] Đã khởi tạo lượt thi mới ID: {}", saved.getId());

        return PlacementSessionResponseDTO.builder()
                .attemptId(saved.getId())
                .examId(saved.getExamId())
                .title(title)
                .durationMinutes(durationMinutes)
                .totalQuestions(totalQuestions)
                .questions(sanitizeQuestions(examSnapshot))
                .answers(Collections.emptyMap())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public PlacementSessionResponseDTO getActivePlacementSession(Long userId) {
        Map<String, Object> examSnapshot = fetchPlacementExamSnapshot();
        Long examId = extractLong(examSnapshot.get("id"), 2L);

        ExamAttempt existing = examAttemptRepository
                .findFirstByUserIdAndExamIdAndStatusOrderByStartedAtDesc(userId, examId, ExamAttemptStatus.IN_PROGRESS)
                .orElseThrow(() -> new ResourceNotFoundException("Chưa có phiên làm bài Placement Test nào đang diễn ra"));

        if (existing.getExpiresAt().isBefore(OffsetDateTime.now())) {
            throw new ResourceNotFoundException("Phiên làm bài Placement Test đã hết hạn");
        }

        return PlacementSessionResponseDTO.builder()
                .attemptId(existing.getId())
                .examId(existing.getExamId())
                .title(String.valueOf(examSnapshot.getOrDefault("title", "Bài Kiểm Tra Năng Lực Đầu Vào")))
                .durationMinutes(extractInt(examSnapshot.get("durationMinutes"), 20))
                .totalQuestions(extractInt(examSnapshot.get("totalQuestions"), 15))
                .questions(sanitizeQuestions(existing.getExamSnapshot()))
                .answers(existing.getAnswers() != null ? existing.getAnswers() : Collections.emptyMap())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public com.englishsmart.learning.dto.response.PlacementStatusDTO getPlacementStatus(Long userId) {
        if (userId == null || userId <= 0) {
            return com.englishsmart.learning.dto.response.PlacementStatusDTO.builder().completed(false).build();
        }
        return examAttemptRepository
                .findFirstByUserIdAndStatusAndCefrLevelIsNotNullOrderBySubmittedAtDesc(userId, ExamAttemptStatus.SUBMITTED)
                .map(a -> com.englishsmart.learning.dto.response.PlacementStatusDTO.builder()
                        .completed(true)
                        .cefrLevel(a.getCefrLevel())
                        .attemptId(a.getId())
                        .completedAt(a.getSubmittedAt())
                        .recommendedGoal(CefrEvaluationRule.recommendGoal(a.getCefrLevel()))
                        .build())
                .orElseGet(() -> com.englishsmart.learning.dto.response.PlacementStatusDTO.builder().completed(false).build());
    }

    /** Mở phiên Placement mới (đề lấy từ content-service, đáp án nằm trong snapshot của máy chủ) để chấm bài khách nộp sau khi đăng nhập. */
    private ExamAttempt openAttemptForSubmission(Long userId) {
        Long attemptId = startPlacementSession(userId).getAttemptId();
        return examAttemptRepository.findById(attemptId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiên làm bài Placement Test vừa tạo"));
    }

    @Override
    @Transactional
    // Kết quả đầu vào quyết định điểm bắt đầu của lộ trình → xóa lộ trình đã lưu đệm
    @org.springframework.cache.annotation.CacheEvict(value = "learning_path", key = "#userId", condition = "#userId != null")
    public PlacementTestResultDTO submitPlacementTest(Long userId, PlacementSubmitRequestDTO request) {
        log.info("[PlacementTest] Nộp bài thi Placement Test cho userId={}, attemptId={}", userId, request.getAttemptId());

        // 1. Tìm bản ghi ExamAttempt
        ExamAttempt attempt;
        if (request.getAttemptId() != null) {
            attempt = examAttemptRepository.findById(request.getAttemptId())
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lượt thi với ID: " + request.getAttemptId()));
        } else if (request.getExamId() != null) {
            // Khách làm bài trước khi đăng nhập không có phiên trên máy chủ → tạo phiên mới rồi chấm như bình thường
            attempt = examAttemptRepository.findFirstByUserIdAndExamIdAndStatusOrderByStartedAtDesc(userId, request.getExamId(), ExamAttemptStatus.IN_PROGRESS)
                    .orElseGet(() -> openAttemptForSubmission(userId));
        } else {
            Map<String, Object> examSnapshot = fetchPlacementExamSnapshot();
            Long examId = extractLong(examSnapshot.get("id"), 2L);
            attempt = examAttemptRepository.findFirstByUserIdAndExamIdAndStatusOrderByStartedAtDesc(userId, examId, ExamAttemptStatus.IN_PROGRESS)
                    .orElseGet(() -> openAttemptForSubmission(userId));
        }

        // 2. Kiểm tra quyền sở hữu bài thi (Security Check: Chống truy cập chéo giữa các user)
        if (!attempt.getUserId().equals(userId)) {
            throw new ForBiddenException("Lượt thi không thuộc về người dùng này");
        }

        // 3. Tính Idempotent: Nếu bài thi đã submit trước đó, trả về ngay kết quả đã lưu mà không chấm lại hay cộng dồn XP
        if (attempt.getStatus() == ExamAttemptStatus.SUBMITTED) {
            log.info("[PlacementTest] Lượt thi ID {} đã nộp trước đó. Trả về kết quả hiện tại (Idempotent).", attempt.getId());
            return buildResultDTO(attempt);
        }

        // 4. Chấm điểm server-side độc lập (ZERO TRUST: Tuyệt đối không tin score, cefr hay correctCount từ client gửi lên)
        Map<String, Object> snapshot = attempt.getExamSnapshot();
        List<Map<String, Object>> questions = extractQuestions(snapshot);
        Map<String, String> userAnswers = request.getAnswers() != null ? request.getAnswers() : attempt.getAnswers();

        Map<String, Integer> skillTotals = new LinkedHashMap<>();
        Map<String, Integer> skillCorrects = new LinkedHashMap<>();
        for (String s : List.of("vocabulary", "grammar", "reading", "listening")) {
            skillTotals.put(s, 0);
            skillCorrects.put(s, 0);
        }

        int totalQuestions = questions != null && !questions.isEmpty() ? questions.size() : 15;
        int correctCount = 0;

        if (questions != null) {
            for (Map<String, Object> q : questions) {
                String qId = String.valueOf(q.getOrDefault("questionId", q.get("id")));
                String qNum = q.get("questionNumber") != null ? String.valueOf(q.get("questionNumber")) : null;
                String expected = q.get("correctAnswer") != null ? String.valueOf(q.get("correctAnswer")).trim() : "";

                String skill = resolveSkill(q);
                skillTotals.merge(skill, 1, Integer::sum);

                String given = null;
                if (userAnswers != null) {
                    if (userAnswers.containsKey(qId)) given = userAnswers.get(qId);
                    else if (qNum != null && userAnswers.containsKey(qNum)) given = userAnswers.get(qNum);
                    else if (userAnswers.containsKey("q" + qNum)) given = userAnswers.get("q" + qNum);
                }

                if (given != null && !given.isBlank() && !expected.isEmpty()) {
                    boolean isCorrect = given.trim().equalsIgnoreCase(expected);
                    if (!isCorrect && q.get("options") instanceof List<?> optList) {
                        for (Object optObj : optList) {
                            if (optObj instanceof Map<?, ?> optMap) {
                                String optId = optMap.get("id") != null ? String.valueOf(optMap.get("id")).trim() : "";
                                String optText = optMap.get("text") != null ? String.valueOf(optMap.get("text")).trim() : "";
                                if (expected.equalsIgnoreCase(optId) && given.trim().equalsIgnoreCase(optText)) {
                                    isCorrect = true;
                                    break;
                                }
                                if (expected.equalsIgnoreCase(optText) && given.trim().equalsIgnoreCase(optId)) {
                                    isCorrect = true;
                                    break;
                                }
                            }
                        }
                    }
                    if (isCorrect) {
                        correctCount++;
                        skillCorrects.merge(skill, 1, Integer::sum);
                    }
                }
            }
        }

        double scorePctVal = totalQuestions > 0 ? ((double) correctCount / totalQuestions) * 100.0 : 0.0;
        BigDecimal scorePct = BigDecimal.valueOf(scorePctVal).setScale(2, RoundingMode.HALF_UP);
        int displayPct = (int) Math.round(scorePctVal);

        // 5. Xác định CEFR theo rule có cấu hình rõ ràng tại ranh giới (Boundary evaluation)
        String assessedCefr = CefrEvaluationRule.evaluateCefr(scorePctVal);
        String recommendedGoal = CefrEvaluationRule.recommendGoal(assessedCefr);

        // 6. Tính toán % độ chính xác cho từng kỹ năng
        Map<String, Integer> skillAccuracies = new LinkedHashMap<>();
        for (String skillKey : List.of("vocabulary", "grammar", "reading", "listening")) {
            int tot = skillTotals.getOrDefault(skillKey, 0);
            int cor = skillCorrects.getOrDefault(skillKey, 0);
            int pct = tot > 0 ? (int) Math.round(((double) cor / tot) * 100.0) : 0;
            skillAccuracies.put(skillKey, pct);
        }

        List<String> strongSkills = new ArrayList<>();
        List<String> weakSkills = new ArrayList<>();
        identifySkillsFeedback(skillAccuracies, strongSkills, weakSkills);

        String feedbackVi = CefrEvaluationRule.generateFeedbackVi(assessedCefr, displayPct);

        // 7. Lưu kết quả và cập nhật trạng thái trong learning.exam_attempts
        attempt.setStatus(ExamAttemptStatus.SUBMITTED);
        attempt.setSubmittedAt(OffsetDateTime.now());
        attempt.setTimeSpentSeconds(request.getTimeSpentSeconds() != null ? request.getTimeSpentSeconds() : 0);
        attempt.setAnswers(userAnswers != null ? new LinkedHashMap<>(userAnswers) : new LinkedHashMap<>());
        attempt.setScorePercentage(scorePct);
        attempt.setTotalScore(displayPct);
        attempt.setCorrectAnswers(correctCount);
        attempt.setWrongAnswers(totalQuestions - correctCount);
        attempt.setUnanswered(Math.max(0, totalQuestions - (userAnswers != null ? userAnswers.size() : 0)));
        attempt.setCefrLevel(assessedCefr);

        Map<String, Object> breakdown = new LinkedHashMap<>();
        breakdown.put("skills", skillAccuracies);
        breakdown.put("strongSkills", strongSkills);
        breakdown.put("weakSkills", weakSkills);
        breakdown.put("feedbackVi", feedbackVi);
        breakdown.put("assessedCefrLevel", assessedCefr);
        breakdown.put("recommendedGoal", recommendedGoal);
        attempt.setSkillBreakdown(breakdown);

        int xpEarned = correctCount > 0 ? Math.max(30, correctCount * 5) : 0;
        attempt.setXpEarned(xpEarned);
        examAttemptRepository.saveAndFlush(attempt);

        // 8. Cập nhật UserStat và gọi AuthServiceClient cập nhật hồ sơ người học
        if (userId != null && userId > 0) {
            updateUserStat(userId, xpEarned);
            authServiceClient.updateUserCefrLevel(userId, assessedCefr, recommendedGoal);
        }

        log.info("[PlacementTest] Hoàn tất chấm điểm: userId={}, attemptId={}, score={}% ({} / {}), CEFR={}",
                userId, attempt.getId(), scorePct, correctCount, totalQuestions, assessedCefr);

        return PlacementTestResultDTO.builder()
                .attemptId(attempt.getId())
                .examId(attempt.getExamId())
                .totalQuestions(totalQuestions)
                .correctCount(correctCount)
                .scorePct(scorePct)
                .assessedCefrLevel(assessedCefr)
                .cefrLevel(assessedCefr)
                .recommendedGoal(recommendedGoal)
                .skills(skillAccuracies)
                .strongSkills(strongSkills)
                .weakSkills(weakSkills)
                .feedbackVi(feedbackVi)
                .questions(buildResultQuestions(attempt.getExamSnapshot(), attempt.getAnswers()))
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public PlacementTestResultDTO getPlacementResult(Long userId, Long attemptId) {
        ExamAttempt attempt = examAttemptRepository.findById(attemptId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy kết quả lượt thi với ID: " + attemptId));

        if (!attempt.getUserId().equals(userId)) {
            throw new ForBiddenException("Lượt thi không thuộc về người dùng này");
        }

        return buildResultDTO(attempt);
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    private Map<String, Object> fetchPlacementExamSnapshot() {
        try {
            ClientApiResponse<Map<String, Object>> response = contentServiceClient.getPlacementExamInternal();
            if (response != null && response.getData() != null) {
                return response.getData();
            }
        } catch (Exception e) {
            log.warn("[PlacementTest] Không thể gọi getPlacementExamInternal: {}. Thử fallback.", e.getMessage());
        }

        try {
            ClientApiResponse<Map<String, Object>> fallback = contentServiceClient.getExamById(2L);
            if (fallback != null && fallback.getData() != null) {
                return fallback.getData();
            }
        } catch (Exception ex) {
            log.error("[PlacementTest] Fallback gọi đề thi placement thất bại: {}", ex.getMessage());
        }
        throw new ResourceNotFoundException("Không thể tải ngân hàng câu hỏi đề thi Placement Test từ content-service");
    }

    private List<Map<String, Object>> sanitizeQuestions(Map<String, Object> snapshot) {
        List<Map<String, Object>> rawQuestions = extractQuestions(snapshot);
        if (rawQuestions == null || rawQuestions.isEmpty()) {
            return Collections.emptyList();
        }

        List<Map<String, Object>> sanitized = new ArrayList<>(rawQuestions.size());
        for (Map<String, Object> q : rawQuestions) {
            Map<String, Object> clean = new LinkedHashMap<>(q);
            clean.remove("correctAnswer");
            clean.remove("explanation");
            clean.remove("explanationVi");
            sanitized.add(clean);
        }
        return sanitized;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> extractQuestions(Map<String, Object> snapshot) {
        if (snapshot == null) return Collections.emptyList();
        Object raw = snapshot.get("questions");
        if (raw instanceof List<?> list) {
            return (List<Map<String, Object>>) list;
        }
        return Collections.emptyList();
    }

    private String resolveSkill(Map<String, Object> question) {
        if (question == null) return "grammar";
        Object skillObj = question.get("skill");
        if (skillObj != null && !String.valueOf(skillObj).isBlank()) {
            String s = String.valueOf(skillObj).trim().toLowerCase(Locale.ROOT);
            if (s.contains("vocab")) return "vocabulary";
            if (s.contains("gram")) return "grammar";
            if (s.contains("read")) return "reading";
            if (s.contains("listen")) return "listening";
        }
        Object catObj = question.get("category");
        if (catObj != null && !String.valueOf(catObj).isBlank()) {
            String c = String.valueOf(catObj).trim().toLowerCase(Locale.ROOT);
            if (c.contains("vocab")) return "vocabulary";
            if (c.contains("gram")) return "grammar";
            if (c.contains("read")) return "reading";
            if (c.contains("listen")) return "listening";
        }
        return "grammar";
    }

    private void identifySkillsFeedback(Map<String, Integer> accuracies, List<String> strongSkills, List<String> weakSkills) {
        Map<String, String> labels = Map.of(
                "vocabulary", "Từ vựng (Vocabulary)",
                "grammar", "Ngữ pháp (Grammar)",
                "reading", "Đọc hiểu (Reading)",
                "listening", "Nghe hiểu (Listening)"
        );

        accuracies.forEach((skill, pct) -> {
            String label = labels.getOrDefault(skill, skill);
            if (pct >= 70) {
                strongSkills.add(label);
            } else {
                weakSkills.add(label);
            }
        });

        if (strongSkills.isEmpty()) {
            strongSkills.add("Ý thức học tập & Tinh thần sẵn sàng bứt phá");
        }
        if (weakSkills.isEmpty()) {
            weakSkills.add("Tiếp tục duy trì luyện tập hàng ngày");
        }
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> buildResultQuestions(Map<String, Object> snapshot, Map<String, String> answers) {
        List<Map<String, Object>> questions = extractQuestions(snapshot);
        if (questions == null || questions.isEmpty()) return Collections.emptyList();

        List<Map<String, Object>> list = new ArrayList<>();
        for (Map<String, Object> rawMap : questions) {
            Map<String, Object> question = new LinkedHashMap<>(rawMap);
            String id = String.valueOf(question.getOrDefault("questionId", question.get("id")));
            String number = question.get("questionNumber") != null ? String.valueOf(question.get("questionNumber")) : null;

            String selected = answers != null ? answers.get(id) : null;
            if (selected == null && number != null && answers != null) selected = answers.get(number);
            if (selected == null && number != null && answers != null) selected = answers.get("q" + number);

            String correct = question.get("correctAnswer") != null ? String.valueOf(question.get("correctAnswer")).trim() : null;
            question.put("selectedAnswer", selected);
            question.put("isCorrect", selected != null && correct != null && selected.equalsIgnoreCase(correct));
            list.add(question);
        }
        return list;
    }

    @SuppressWarnings("unchecked")
    private PlacementTestResultDTO buildResultDTO(ExamAttempt attempt) {
        Map<String, Object> breakdown = attempt.getSkillBreakdown() != null ? attempt.getSkillBreakdown() : Collections.emptyMap();

        Map<String, Integer> skills = new LinkedHashMap<>();
        Object rawSkills = breakdown.get("skills");
        if (rawSkills instanceof Map<?, ?> map) {
            map.forEach((k, v) -> {
                if (v instanceof Number n) skills.put(String.valueOf(k), n.intValue());
            });
        }
        if (skills.isEmpty()) {
            int score = attempt.getTotalScore() != null ? attempt.getTotalScore() : 50;
            skills.put("vocabulary", score);
            skills.put("grammar", score);
            skills.put("reading", score);
            skills.put("listening", score);
        }

        String cefr = attempt.getCefrLevel() != null ? attempt.getCefrLevel()
                : (breakdown.get("assessedCefrLevel") != null ? String.valueOf(breakdown.get("assessedCefrLevel")) : "A1");

        String goal = breakdown.get("recommendedGoal") != null
                ? String.valueOf(breakdown.get("recommendedGoal"))
                : CefrEvaluationRule.recommendGoal(cefr);

        String feedback = breakdown.get("feedbackVi") != null
                ? String.valueOf(breakdown.get("feedbackVi"))
                : CefrEvaluationRule.generateFeedbackVi(cefr, attempt.getTotalScore() != null ? attempt.getTotalScore() : 0);

        List<String> strongSkills = (List<String>) breakdown.getOrDefault("strongSkills", List.of("Từ vựng (Vocabulary)"));
        List<String> weakSkills = (List<String>) breakdown.getOrDefault("weakSkills", List.of("Ngữ pháp (Grammar)"));

        int totalQuestions = attempt.getCorrectAnswers() != null && attempt.getWrongAnswers() != null
                ? attempt.getCorrectAnswers() + attempt.getWrongAnswers() + (attempt.getUnanswered() != null ? attempt.getUnanswered() : 0)
                : 15;

        return PlacementTestResultDTO.builder()
                .attemptId(attempt.getId())
                .examId(attempt.getExamId())
                .totalQuestions(totalQuestions)
                .correctCount(attempt.getCorrectAnswers() != null ? attempt.getCorrectAnswers() : 0)
                .scorePct(attempt.getScorePercentage() != null ? attempt.getScorePercentage() : BigDecimal.ZERO)
                .assessedCefrLevel(cefr)
                .cefrLevel(cefr)
                .recommendedGoal(goal)
                .skills(skills)
                .strongSkills(strongSkills)
                .weakSkills(weakSkills)
                .feedbackVi(feedback)
                .questions(buildResultQuestions(attempt.getExamSnapshot(), attempt.getAnswers()))
                .build();
    }

    private void updateUserStat(Long userId, int xpEarned) {
        if (userId == null) return;
        try {
            UserStat stat = userStatRepository.findById(userId)
                    .orElseGet(() -> UserStat.builder()
                            .userId(userId)
                            .xpTotal(0L)
                            .xpThisWeek(0)
                            .level(1)
                            .coins(0)
                            .streakCurrent(1)
                            .streakLongest(1)
                            .streakFreezeCount((short) 1)
                            .league(LeagueLevel.BRONZE)
                            .hearts((short) 5)
                            .gems(50)
                            .totalStudyDays(1)
                            .longestSessionMin(15)
                            .build());

            long newTotal = (stat.getXpTotal() != null ? stat.getXpTotal() : 0L) + xpEarned;
            stat.setXpTotal(newTotal);
            stat.setXpThisWeek((stat.getXpThisWeek() != null ? stat.getXpThisWeek() : 0) + xpEarned);
            stat.setCoins((stat.getCoins() != null ? stat.getCoins() : 0) + Math.max(10, xpEarned / 2));
            userStatRepository.save(stat);
        } catch (Exception e) {
            log.warn("[PlacementTest] Lỗi khi cập nhật UserStat cho userId {}: {}", userId, e.getMessage());
        }
    }

    private Long extractLong(Object value, Long fallback) {
        if (value instanceof Number n) return n.longValue();
        if (value != null) {
            try { return Long.parseLong(String.valueOf(value)); } catch (Exception ignored) {}
        }
        return fallback;
    }

    private int extractInt(Object value, int fallback) {
        if (value instanceof Number n) return n.intValue();
        if (value != null) {
            try { return Integer.parseInt(String.valueOf(value)); } catch (Exception ignored) {}
        }
        return fallback;
    }
}
