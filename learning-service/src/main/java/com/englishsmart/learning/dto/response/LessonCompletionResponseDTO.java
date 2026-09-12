package com.englishsmart.learning.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LessonCompletionResponseDTO {
    private String lessonId;
    private Boolean isCompleted;
    private Integer xpEarned;
    private Long newTotalXp;
    private Integer newLevel;
    private Integer coinsEarned;
    private Integer streakCurrent;
    private String congratulationMessage;
}
