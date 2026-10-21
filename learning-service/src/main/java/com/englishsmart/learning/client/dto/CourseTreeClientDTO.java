package com.englishsmart.learning.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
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
@JsonIgnoreProperties(ignoreUnknown = true)
public class CourseTreeClientDTO {
    private Long id;
    private Integer chapterNumber;
    private String titleVi;
    private String titleEn;
    private String descriptionVi;
    private String cefrLevelMin;
    private String cefrLevelMax;
    private Boolean isPremium;
    private String source;
    private String ownership;
    private Long createdBy;
    private Integer totalLessons;
    private BigDecimal estimatedHours;
    private List<LessonClientDTO> lessons;
}
