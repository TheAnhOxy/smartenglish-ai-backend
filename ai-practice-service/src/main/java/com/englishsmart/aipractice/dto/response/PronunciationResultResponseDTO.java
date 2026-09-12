package com.englishsmart.aipractice.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PronunciationResultResponseDTO {

    private Long sessionId;
    private String sessionType;
    private String targetText;
    private String targetIpa;
    private String audioUrl;
    private BigDecimal overallScore;
    private BigDecimal accuracyScore;
    private BigDecimal stressScore;
    private BigDecimal intonationScore;
    private BigDecimal fluencyScore;
    private Map<String, Object> phonemeErrors;
    private List<String> errorFeedback;
    private List<String> improvementTips;
    private BigDecimal nativeComparisonScore;
    private OffsetDateTime createdAt;
}
