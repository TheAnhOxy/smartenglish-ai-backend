package com.englishsmart.learning.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlacementTestResultDTO {

    private Long attemptId;
    private Long examId;
    private Integer totalQuestions;
    private Integer correctCount;
    private BigDecimal scorePct;
    private String assessedCefrLevel; // A1, A2, B1, B2, C1, C2
    private String cefrLevel;
    private String recommendedGoal;   // TOEIC 750, IELTS 6.5
    private java.util.Map<String, Integer> skills; // vocabulary, grammar, reading, listening accuracy %
    private List<String> strongSkills;
    private List<String> weakSkills;
    private String feedbackVi;
    private List<java.util.Map<String, Object>> questions; // Question review after submission
}
