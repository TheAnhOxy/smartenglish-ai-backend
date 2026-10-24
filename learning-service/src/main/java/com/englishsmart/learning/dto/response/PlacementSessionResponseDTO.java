package com.englishsmart.learning.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlacementSessionResponseDTO {

    private Long attemptId;
    private Long examId;
    private String title;
    private Integer durationMinutes;
    private Integer totalQuestions;
    private List<Map<String, Object>> questions; // Sanitized questions: no correctAnswer, no explanation
    private Map<String, String> answers;
}
