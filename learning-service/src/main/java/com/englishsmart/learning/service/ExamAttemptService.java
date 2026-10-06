package com.englishsmart.learning.service;

import com.englishsmart.learning.dto.request.SubmitExamAttemptRequest;
import com.englishsmart.learning.dto.response.ExamAttemptResultResponseDTO;
import com.englishsmart.learning.dto.response.ExamAttemptSessionResponseDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ExamAttemptService {

    ExamAttemptSessionResponseDTO startAttempt(Long userId, Long examId);

    ExamAttemptSessionResponseDTO getActiveAttempt(Long userId, Long examId);

    ExamAttemptResultResponseDTO submitAttempt(Long userId, Long attemptId, SubmitExamAttemptRequest request);

    ExamAttemptResultResponseDTO getAttemptResult(Long userId, Long attemptId);

    Page<ExamAttemptResultResponseDTO> getUserAttempts(Long userId, Long examId, Pageable pageable);

    void saveAnswer(Long userId, Long attemptId, String questionId, String selectedAnswer, Boolean bookmarked);
}
