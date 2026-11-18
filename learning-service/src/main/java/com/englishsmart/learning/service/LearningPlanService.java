package com.englishsmart.learning.service;

import com.englishsmart.learning.dto.response.LearningPlanDTO;

public interface LearningPlanService {
    /** Kế hoạch học của người dùng dựa trên bài kiểm tra đầu vào gần nhất và tiến độ tuần này. */
    LearningPlanDTO getLearningPlan(Long userId);
}
