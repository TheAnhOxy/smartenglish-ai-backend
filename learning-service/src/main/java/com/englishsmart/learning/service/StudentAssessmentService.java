package com.englishsmart.learning.service;

import com.englishsmart.learning.dto.response.StudentAssessmentResponseDTO;

public interface StudentAssessmentService {

    StudentAssessmentResponseDTO getStudentAssessment(Long userId);
}
