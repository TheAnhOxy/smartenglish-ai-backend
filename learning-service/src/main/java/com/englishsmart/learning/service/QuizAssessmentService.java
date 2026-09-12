package com.englishsmart.learning.service;

import com.englishsmart.learning.dto.request.SubmitAttemptRequestDTO;
import com.englishsmart.learning.dto.response.AttemptResultResponseDTO;
import com.englishsmart.learning.dto.response.QuizResponseDTO;

import java.util.List;

public interface QuizAssessmentService {

    List<QuizResponseDTO> getQuizzes(String quizType, String skillTag);

    QuizResponseDTO getQuizDetail(Long quizId);

    AttemptResultResponseDTO startAttempt(Long userId, Long quizId);

    AttemptResultResponseDTO submitAttempt(Long userId, SubmitAttemptRequestDTO request);

    AttemptResultResponseDTO getAttemptResult(Long userId, Long attemptId);
}
