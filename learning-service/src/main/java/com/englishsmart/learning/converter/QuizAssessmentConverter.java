package com.englishsmart.learning.converter;

import com.englishsmart.learning.dto.response.AttemptAnswerDetailDTO;
import com.englishsmart.learning.dto.response.AttemptResultResponseDTO;
import com.englishsmart.learning.dto.response.QuestionResponseDTO;
import com.englishsmart.learning.dto.response.QuizResponseDTO;
import com.englishsmart.learning.entity.Attempt;
import com.englishsmart.learning.entity.AttemptAnswer;
import com.englishsmart.learning.entity.Question;
import com.englishsmart.learning.entity.Quiz;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class QuizAssessmentConverter {

    private final ModelMapper modelMapper;

    public QuizResponseDTO toQuizResponse(Quiz quiz) {
        QuizResponseDTO dto = QuizResponseDTO.builder()
                .id(quiz.getId())
                .quizType(quiz.getQuizType() != null ? quiz.getQuizType().name() : null)
                .userId(quiz.getUserId())
                .aiGenerated(quiz.getAiGenerated())
                .isTemplate(quiz.getIsTemplate())
                .passingScore(quiz.getPassingScore())
                .tags(quiz.getTags() != null ? quiz.getTags() : Collections.emptyList())
                .maxAttempts(quiz.getMaxAttempts())
                .createdAt(quiz.getCreatedAt())
                .build();

        if (quiz.getQuestions() != null) {
            dto.setQuestions(quiz.getQuestions().stream()
                    .map(this::toQuestionResponse)
                    .collect(Collectors.toList()));
        } else {
            dto.setQuestions(Collections.emptyList());
        }

        return dto;
    }

    public QuestionResponseDTO toQuestionResponse(Question question) {
        return QuestionResponseDTO.builder()
                .id(question.getId())
                .questionType(question.getQuestionType() != null ? question.getQuestionType().name() : null)
                .options(question.getOptions())
                .correctAnswer(question.getCorrectAnswer())
                .explanationVi(question.getExplanationVi())
                .skillTag(question.getSkillTag())
                .grammarPoint(question.getGrammarPoint())
                .distractorQuality(question.getDistractorQuality())
                .timesUsed(question.getTimesUsed())
                .correctRate(question.getCorrectRate())
                .build();
    }

    public AttemptResultResponseDTO toAttemptResultResponse(Attempt attempt) {
        AttemptResultResponseDTO dto = AttemptResultResponseDTO.builder()
                .attemptId(attempt.getId())
                .quizId(attempt.getQuiz() != null ? attempt.getQuiz().getId() : null)
                .quizType(attempt.getQuiz() != null && attempt.getQuiz().getQuizType() != null ? attempt.getQuiz().getQuizType().name() : null)
                .userId(attempt.getUserId())
                .startedAt(attempt.getStartedAt())
                .submittedAt(attempt.getSubmittedAt())
                .timeSpentSec(attempt.getTimeSpentSec())
                .scorePct(attempt.getScorePct())
                .correctCount(attempt.getCorrectCount())
                .wrongCount(attempt.getWrongCount())
                .status(attempt.getStatus() != null ? attempt.getStatus().name() : null)
                .skillBreakdown(attempt.getSkillBreakdown())
                .percentile(attempt.getPercentile())
                .build();

        if (attempt.getAnswers() != null) {
            dto.setAnswerDetails(attempt.getAnswers().stream()
                    .map(this::toAttemptAnswerDetail)
                    .collect(Collectors.toList()));
        } else {
            dto.setAnswerDetails(Collections.emptyList());
        }

        return dto;
    }

    public AttemptAnswerDetailDTO toAttemptAnswerDetail(AttemptAnswer answer) {
        Question q = answer.getQuestion();
        return AttemptAnswerDetailDTO.builder()
                .answerId(answer.getId())
                .questionId(q != null ? q.getId() : null)
                .questionType(q != null && q.getQuestionType() != null ? q.getQuestionType().name() : null)
                .userAnswer(answer.getUserAnswer())
                .correctAnswer(q != null ? q.getCorrectAnswer() : null)
                .isCorrect(answer.getIsCorrect())
                .explanationVi(q != null ? q.getExplanationVi() : null)
                .skillTag(q != null ? q.getSkillTag() : null)
                .responseTimeMs(answer.getResponseTimeMs())
                .build();
    }
}
