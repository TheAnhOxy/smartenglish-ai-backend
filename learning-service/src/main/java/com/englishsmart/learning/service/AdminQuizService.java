package com.englishsmart.learning.service;

import com.englishsmart.learning.dto.request.AdminQuestionRequestDTO;
import com.englishsmart.learning.dto.request.AdminQuizRequestDTO;
import com.englishsmart.learning.dto.response.AdminQuestionResponseDTO;
import com.englishsmart.learning.dto.response.AdminQuizResponseDTO;
import com.englishsmart.learning.enums.QuizType;

import java.util.List;

public interface AdminQuizService {

    List<AdminQuizResponseDTO> getAllQuizzes(QuizType quizType, Boolean isTemplate, String tag);

    AdminQuizResponseDTO getQuizById(Long id);

    AdminQuizResponseDTO createQuiz(AdminQuizRequestDTO request);

    AdminQuizResponseDTO updateQuiz(Long id, AdminQuizRequestDTO request);

    void deleteQuiz(Long id);

    AdminQuestionResponseDTO addQuestion(Long quizId, AdminQuestionRequestDTO request);

    AdminQuestionResponseDTO updateQuestion(Long quizId, Long questionId, AdminQuestionRequestDTO request);

    void deleteQuestion(Long quizId, Long questionId);
}
