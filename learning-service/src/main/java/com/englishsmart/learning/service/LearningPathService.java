package com.englishsmart.learning.service;

import com.englishsmart.learning.dto.request.SubmitAttemptRequestDTO;
import com.englishsmart.learning.dto.response.LearningPathMilestoneDTO;
import com.englishsmart.learning.dto.response.PlacementTestResultDTO;
import com.englishsmart.learning.dto.response.SkillsAnalysisDTO;

import com.englishsmart.learning.dto.response.LessonCompletionResponseDTO;
import com.englishsmart.learning.dto.response.LessonDetailResponseDTO;

import java.util.List;

public interface LearningPathService {

    PlacementTestResultDTO submitPlacementTest(Long userId, SubmitAttemptRequestDTO request);

    List<LearningPathMilestoneDTO> getLearningPath(Long userId);

    SkillsAnalysisDTO getSkillsAnalysis(Long userId);

    /** canAccessPremium: người gọi được xem bài của khóa Premium (xem LessonAccessPolicy). */
    LessonDetailResponseDTO getLessonDetail(Long userId, String lessonId, boolean canAccessPremium);

    LessonCompletionResponseDTO completeLesson(Long userId, String lessonId);
}

