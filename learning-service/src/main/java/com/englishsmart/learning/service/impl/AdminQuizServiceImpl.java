package com.englishsmart.learning.service.impl;

import com.englishsmart.learning.dto.request.AdminQuestionRequestDTO;
import com.englishsmart.learning.dto.request.AdminQuizRequestDTO;
import com.englishsmart.learning.dto.response.AdminQuestionResponseDTO;
import com.englishsmart.learning.dto.response.AdminQuizResponseDTO;
import com.englishsmart.learning.entity.Question;
import com.englishsmart.learning.entity.Quiz;
import com.englishsmart.learning.enums.QuizType;
import com.englishsmart.learning.exception.ResourceNotFoundException;
import com.englishsmart.learning.repository.QuestionRepository;
import com.englishsmart.learning.repository.QuizRepository;
import com.englishsmart.learning.service.AdminQuizService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminQuizServiceImpl implements AdminQuizService {

    private final QuizRepository quizRepository;
    private final QuestionRepository questionRepository;

    @Override
    @Transactional(readOnly = true)
    public List<AdminQuizResponseDTO> getAllQuizzes(QuizType quizType, Boolean isTemplate, String tag) {
        log.info("Admin lấy danh sách bài kiểm tra: quizType={}, isTemplate={}, tag={}", quizType, isTemplate, tag);
        List<Quiz> quizzes = quizRepository.searchQuizzesWithFilter(quizType, isTemplate, tag);
        return quizzes.stream()
                .map(q -> mapToQuizResponse(q, false))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public AdminQuizResponseDTO getQuizById(Long id) {
        Quiz quiz = quizRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài kiểm tra ID: " + id));
        return mapToQuizResponse(quiz, true);
    }

    @Override
    @Transactional
    public AdminQuizResponseDTO createQuiz(AdminQuizRequestDTO request) {
        log.info("Admin tạo bài kiểm tra mới loại: {}", request.getQuizType());
        Quiz quiz = Quiz.builder()
                .quizType(request.getQuizType() != null ? request.getQuizType() : QuizType.DYNAMIC)
                .isTemplate(request.getIsTemplate() != null ? request.getIsTemplate() : true)
                .aiGenerated(request.getAiGenerated() != null ? request.getAiGenerated() : false)
                .passingScore(request.getPassingScore())
                .maxAttempts(request.getMaxAttempts())
                .tags(request.getTags())
                .build();

        quiz = quizRepository.save(quiz);
        return mapToQuizResponse(quiz, false);
    }

    @Override
    @Transactional
    public AdminQuizResponseDTO updateQuiz(Long id, AdminQuizRequestDTO request) {
        log.info("Admin cập nhật bài kiểm tra ID: {}", id);
        Quiz quiz = quizRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài kiểm tra ID: " + id));

        if (request.getQuizType() != null) quiz.setQuizType(request.getQuizType());
        if (request.getIsTemplate() != null) quiz.setIsTemplate(request.getIsTemplate());
        if (request.getAiGenerated() != null) quiz.setAiGenerated(request.getAiGenerated());
        if (request.getPassingScore() != null) quiz.setPassingScore(request.getPassingScore());
        if (request.getMaxAttempts() != null) quiz.setMaxAttempts(request.getMaxAttempts());
        if (request.getTags() != null) quiz.setTags(request.getTags());

        quiz = quizRepository.save(quiz);
        return mapToQuizResponse(quiz, false);
    }

    @Override
    @Transactional
    public void deleteQuiz(Long id) {
        log.info("Admin xóa bài kiểm tra ID: {}", id);
        Quiz quiz = quizRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài kiểm tra ID: " + id));
        quizRepository.delete(quiz);
    }

    @Override
    @Transactional
    public AdminQuestionResponseDTO addQuestion(Long quizId, AdminQuestionRequestDTO request) {
        log.info("Admin thêm câu hỏi vào bài kiểm tra ID: {}", quizId);
        Quiz quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài kiểm tra ID: " + quizId));

        Question question = Question.builder()
                .quiz(quiz)
                .questionType(request.getQuestionType())
                .options(request.getOptions())
                .correctAnswer(request.getCorrectAnswer())
                .explanationVi(request.getExplanationVi())
                .skillTag(request.getSkillTag())
                .grammarPoint(request.getGrammarPoint())
                .distractorQuality(request.getDistractorQuality())
                .timesUsed(0)
                .build();

        question = questionRepository.save(question);
        return mapToQuestionResponse(question);
    }

    @Override
    @Transactional
    public AdminQuestionResponseDTO updateQuestion(Long quizId, Long questionId, AdminQuestionRequestDTO request) {
        log.info("Admin cập nhật câu hỏi ID: {} của bài kiểm tra ID: {}", questionId, quizId);
        Question question = questionRepository.findById(questionId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy câu hỏi ID: " + questionId));

        if (request.getQuestionType() != null) question.setQuestionType(request.getQuestionType());
        if (request.getOptions() != null) question.setOptions(request.getOptions());
        if (request.getCorrectAnswer() != null) question.setCorrectAnswer(request.getCorrectAnswer());
        if (request.getExplanationVi() != null) question.setExplanationVi(request.getExplanationVi());
        if (request.getSkillTag() != null) question.setSkillTag(request.getSkillTag());
        if (request.getGrammarPoint() != null) question.setGrammarPoint(request.getGrammarPoint());
        if (request.getDistractorQuality() != null) question.setDistractorQuality(request.getDistractorQuality());

        question = questionRepository.save(question);
        return mapToQuestionResponse(question);
    }

    @Override
    @Transactional
    public void deleteQuestion(Long quizId, Long questionId) {
        log.info("Admin xóa câu hỏi ID: {} khỏi bài kiểm tra ID: {}", questionId, quizId);
        Question question = questionRepository.findById(questionId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy câu hỏi ID: " + questionId));
        questionRepository.delete(question);
    }

    private AdminQuizResponseDTO mapToQuizResponse(Quiz q, boolean includeQuestions) {
        List<Question> questions = includeQuestions ? questionRepository.findByQuiz(q) : List.of();
        List<AdminQuestionResponseDTO> questionDTOs = questions.stream()
                .map(this::mapToQuestionResponse)
                .collect(Collectors.toList());

        return AdminQuizResponseDTO.builder()
                .id(q.getId())
                .quizType(q.getQuizType())
                .userId(q.getUserId())
                .aiGenerated(q.getAiGenerated())
                .isTemplate(q.getIsTemplate())
                .passingScore(q.getPassingScore())
                .tags(q.getTags())
                .maxAttempts(q.getMaxAttempts())
                .createdAt(q.getCreatedAt())
                .questionCount(includeQuestions ? questionDTOs.size() : 0)
                .questions(questionDTOs)
                .build();
    }

    private AdminQuestionResponseDTO mapToQuestionResponse(Question q) {
        return AdminQuestionResponseDTO.builder()
                .id(q.getId())
                .quizId(q.getQuiz() != null ? q.getQuiz().getId() : null)
                .questionType(q.getQuestionType())
                .options(q.getOptions())
                .correctAnswer(q.getCorrectAnswer())
                .explanationVi(q.getExplanationVi())
                .skillTag(q.getSkillTag())
                .grammarPoint(q.getGrammarPoint())
                .distractorQuality(q.getDistractorQuality())
                .timesUsed(q.getTimesUsed())
                .correctRate(q.getCorrectRate())
                .build();
    }
}
