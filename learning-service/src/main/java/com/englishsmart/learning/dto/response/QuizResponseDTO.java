package com.englishsmart.learning.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuizResponseDTO {

    private Long id;
    private String quizType;
    private Long userId;
    private Boolean aiGenerated;
    private Boolean isTemplate;
    private BigDecimal passingScore;
    private List<String> tags;
    private Short maxAttempts;
    private OffsetDateTime createdAt;
    private List<QuestionResponseDTO> questions;
}
