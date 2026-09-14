package com.englishsmart.learning.dto.response;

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
public class AttemptResultResponseDTO {

    private Long attemptId;
    private Long quizId;
    private String quizType;
    private Long userId;
    private OffsetDateTime startedAt;
    private OffsetDateTime submittedAt;
    private Integer timeSpentSec;
    private BigDecimal scorePct;
    private Short correctCount;
    private Short wrongCount;
    private String status; // IN_PROGRESS, COMPLETED, TIMED_OUT, ABANDONED
    private Map<String, Object> skillBreakdown;
    private BigDecimal percentile;
    private List<AttemptAnswerDetailDTO> answerDetails;
}
