package com.englishsmart.learning.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SrsReviewResponseDTO {

    private Long cardId;
    private Short rating;
    private String srsStage;
    private Integer repetitions;
    private Integer intervalDays;
    private BigDecimal easeFactor;
    private LocalDate nextDueDate;
    private Integer xpEarned;
    private Integer currentStreak;
}
