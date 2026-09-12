package com.englishsmart.learning.dto.request;

import com.englishsmart.learning.enums.QuizType;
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
public class AdminQuizRequestDTO {
    private QuizType quizType;
    private Boolean isTemplate;
    private Boolean aiGenerated;
    private BigDecimal passingScore;
    private Short maxAttempts;
    private List<String> tags;
}
