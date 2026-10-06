package com.englishsmart.content.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PublicExamDetailResponseDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long id;
    private String title;
    private String description;
    private String category;
    private String cefrLevel;
    private Integer durationMinutes;
    private Integer totalQuestions;
    private BigDecimal passingScore;
    private Integer xpReward;
    private List<PublicExamSectionResponseDTO> sections;
    private List<Map<String, Object>> questions;
}

