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

    private Integer totalQuestions;
    private Integer correctCount;
    private BigDecimal scorePct;
    private String assessedCefrLevel; // A1, A2, B1, B2, C1, C2
    private String recommendedGoal;   // TOEIC 750, IELTS 6.5
    private List<String> strongSkills;
    private List<String> weakSkills;
    private String feedbackVi;
}
