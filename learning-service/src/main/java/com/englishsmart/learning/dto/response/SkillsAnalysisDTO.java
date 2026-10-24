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
public class SkillsAnalysisDTO {

    private Boolean hasSufficientData;
    private String statusMessage;
    private BigDecimal readingScorePct;
    private BigDecimal listeningScorePct;
    private BigDecimal grammarScorePct;
    private BigDecimal vocabularyScorePct;
    private BigDecimal speakingScorePct;
    private List<String> strongSkills;
    private List<String> weakSkills;
    private List<String> adaptiveRecommendations;
}
