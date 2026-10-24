package com.englishsmart.learning.service;

import com.englishsmart.learning.dto.response.StudentProgressResponseDTO;

public interface StudentAnalyticsService {

    StudentProgressResponseDTO getStudentProgress(Long userId);
}
