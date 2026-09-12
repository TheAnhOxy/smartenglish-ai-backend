package com.englishsmart.learning.service.impl;

import com.englishsmart.learning.converter.QuizAssessmentConverter;
import com.englishsmart.learning.dto.request.SubmitAttemptRequestDTO;
import com.englishsmart.learning.dto.request.UserAnswerRequestDTO;
import com.englishsmart.learning.dto.response.AttemptResultResponseDTO;
import com.englishsmart.learning.dto.response.QuizResponseDTO;
import com.englishsmart.learning.entity.Attempt;
import com.englishsmart.learning.entity.AttemptAnswer;
import com.englishsmart.learning.entity.Question;
import com.englishsmart.learning.entity.Quiz;
import com.englishsmart.learning.enums.AttemptStatus;
import com.englishsmart.learning.enums.QuizType;
import com.englishsmart.learning.repository.AttemptAnswerRepository;
import com.englishsmart.learning.repository.AttemptRepository;
import com.englishsmart.learning.repository.QuestionRepository;
import com.englishsmart.learning.repository.QuizRepository;
import com.englishsmart.learning.service.QuizAssessmentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class QuizAssessmentServiceImpl implements QuizAssessmentService {

    private final QuizRepository quizRepository;
    private final QuestionRepository questionRepository;
    private final AttemptRepository attemptRepository;
    private final AttemptAnswerRepository attemptAnswerRepository;
    private final QuizAssessmentConverter converter;

    @Override
    @Transactional(readOnly = true)
    public List<QuizResponseDTO> getQuizzes(String quizTypeStr, String skillTag) {
        List<Quiz> quizzes;
        if (quizTypeStr != null && !quizTypeStr.isBlank()) {
            try {
                QuizType type = QuizType.valueOf(quizTypeStr.toUpperCase());
                quizzes = quizRepository.findByQuizType(type);
            } catch (IllegalArgumentException e) {
                log.warn("Invalid QuizType passed: {}", quizTypeStr);
                quizzes = quizRepository.findAll();
            }
        } else {
            quizzes = quizRepository.findAll();
        }

        return quizzes.stream()
                .filter(q -> {
                    if (skillTag == null || skillTag.isBlank()) return true;
                    if (q.getQuestions() == null) return false;
                    return q.getQuestions().stream()
                            .anyMatch(ques -> skillTag.equalsIgnoreCase(ques.getSkillTag()));
                })
                .map(converter::toQuizResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public QuizResponseDTO getQuizDetail(Long quizId) {
        Quiz quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new RuntimeException("Quiz không tồn tại với ID: " + quizId));
        return converter.toQuizResponse(quiz);
    }

    @Override
    @Transactional
    public AttemptResultResponseDTO startAttempt(Long userId, Long quizId) {
        Quiz quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new RuntimeException("Quiz không tồn tại với ID: " + quizId));

        Attempt attempt = Attempt.builder()
                .quiz(quiz)
                .userId(userId)
                .startedAt(OffsetDateTime.now())
                .status(AttemptStatus.IN_PROGRESS)
                .scorePct(BigDecimal.ZERO)
                .correctCount((short) 0)
                .wrongCount((short) 0)
                .timeSpentSec(0)
                .build();

        Attempt saved = attemptRepository.save(attempt);
        return converter.toAttemptResultResponse(saved);
    }

    @Override
    @Transactional
    public AttemptResultResponseDTO submitAttempt(Long userId, SubmitAttemptRequestDTO request) {
        Attempt attempt = attemptRepository.findById(request.getAttemptId())
                .orElseThrow(() -> new RuntimeException("Lượt làm bài không tồn tại với ID: " + request.getAttemptId()));

        if (!attempt.getUserId().equals(userId)) {
            throw new RuntimeException("Lượt thi không thuộc về người dùng này");
        }

        if (attempt.getStatus() == AttemptStatus.COMPLETED) {
            return converter.toAttemptResultResponse(attempt);
        }

        Quiz quiz = attempt.getQuiz();
        List<Question> questions = quiz.getQuestions() != null ? quiz.getQuestions() : Collections.emptyList();
        Map<Long, Question> questionMap = questions.stream()
                .collect(Collectors.toMap(Question::getId, Function.identity()));

        int correctCount = 0;
        int wrongCount = 0;
        List<AttemptAnswer> answerEntities = new ArrayList<>();
        Map<String, int[]> skillStats = new HashMap<>(); // skillTag -> [correct, total]

        if (request.getAnswers() != null) {
            for (UserAnswerRequestDTO ansReq : request.getAnswers()) {
                Question question = questionMap.get(ansReq.getQuestionId());
                if (question == null) continue;

                boolean isCorrect = question.getCorrectAnswer() != null
                        && question.getCorrectAnswer().trim().equalsIgnoreCase(
                                ansReq.getUserAnswer() != null ? ansReq.getUserAnswer().trim() : "");

                if (isCorrect) {
                    correctCount++;
                } else {
                    wrongCount++;
                }

                AttemptAnswer attemptAnswer = AttemptAnswer.builder()
                        .attempt(attempt)
                        .question(question)
                        .userAnswer(ansReq.getUserAnswer())
                        .isCorrect(isCorrect)
                        .responseTimeMs(ansReq.getResponseTimeMs() != null ? ansReq.getResponseTimeMs() : 0)
                        .build();

                answerEntities.add(attemptAnswer);

                // Skill breakdown stats
                String skill = question.getSkillTag() != null ? question.getSkillTag() : "GENERAL";
                skillStats.putIfAbsent(skill, new int[]{0, 0});
                skillStats.get(skill)[1]++; // total
                if (isCorrect) {
                    skillStats.get(skill)[0]++; // correct
                }
            }
        }

        List<AttemptAnswer> savedAnswers = attemptAnswerRepository.saveAll(answerEntities);

        int totalQuestions = questions.isEmpty() ? 1 : questions.size();
        double scorePctVal = (double) correctCount / totalQuestions * 100.0;
        BigDecimal scorePct = BigDecimal.valueOf(scorePctVal).setScale(2, RoundingMode.HALF_UP);

        Map<String, Object> breakdownMap = new HashMap<>();
        for (Map.Entry<String, int[]> entry : skillStats.entrySet()) {
            int c = entry.getValue()[0];
            int t = entry.getValue()[1];
            double s = (double) c / t * 100.0;
            Map<String, Object> details = new HashMap<>();
            details.put("correct", c);
            details.put("total", t);
            details.put("scorePct", BigDecimal.valueOf(s).setScale(2, RoundingMode.HALF_UP));
            breakdownMap.put(entry.getKey(), details);
        }

        attempt.setSubmittedAt(OffsetDateTime.now());
        attempt.setTimeSpentSec(request.getTimeSpentSec() != null ? request.getTimeSpentSec() : 0);
        attempt.setCorrectCount((short) correctCount);
        attempt.setWrongCount((short) wrongCount);
        attempt.setScorePct(scorePct);
        attempt.setStatus(AttemptStatus.COMPLETED);
        attempt.setSkillBreakdown(breakdownMap);
        attempt.setPercentile(BigDecimal.valueOf(82.50));
        attempt.setAnswers(savedAnswers);

        Attempt updatedAttempt = attemptRepository.save(attempt);
        return converter.toAttemptResultResponse(updatedAttempt);
    }

    @Override
    @Transactional(readOnly = true)
    public AttemptResultResponseDTO getAttemptResult(Long userId, Long attemptId) {
        Attempt attempt = attemptRepository.findById(attemptId)
                .orElseThrow(() -> new RuntimeException("Lượt làm bài không tồn tại với ID: " + attemptId));

        if (!attempt.getUserId().equals(userId)) {
            throw new RuntimeException("Lượt thi không thuộc về người dùng này");
        }

        return converter.toAttemptResultResponse(attempt);
    }
}
