package com.englishsmart.learning.dto.response;

import com.englishsmart.learning.enums.ExamAttemptStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.Set;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamAttemptResultResponseDTO {
    private Long attemptId;
    private Long examId;
    private Long userId;
    private ExamAttemptStatus status;
    private OffsetDateTime startedAt;
    private OffsetDateTime submittedAt;
    private Integer timeSpentSeconds;
    private BigDecimal scorePercentage;
    private Integer listeningScore;
    private Integer readingScore;
    private Integer totalScore;
    private Integer correctAnswers;
    private Integer wrongAnswers;
    private Integer unanswered;
    private Integer xpEarned;
    private Map<String, String> answers;
    private Set<String> bookmarks;
    private Map<String, Object> skillBreakdown;
    private Map<String, Object> examSnapshot;
    private String title;
    private String category;
    private String cefrLevel;
    private Integer durationMinutes;
    private Integer totalQuestions;
    private BigDecimal passingScore;
    private String scoringType;
    private Integer displayScore;
    private Integer maximumScore;
    private Boolean passed;
    private List<Map<String, Object>> questions;
}

