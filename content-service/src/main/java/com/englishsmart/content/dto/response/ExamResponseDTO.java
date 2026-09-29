package com.englishsmart.content.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamResponseDTO {

    private Long id;
    private String title;
    private String description;
    private String category;
    private String cefrLevel;
    private Integer durationMinutes;
    private Integer totalQuestions;
    private BigDecimal passingScore;
    private Integer xpReward;
    private List<Map<String, Object>> sections;
    private List<Map<String, Object>> questions;
    private String status;
    private Long createdBy;
    private String authorName;
    private String authorEmail;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
    private OffsetDateTime deletedAt;
}
