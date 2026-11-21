package com.englishsmart.learning.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class LessonClientDTO {
    private Long id;
    private Long courseId;
    private String courseTitleVi;
    private String courseTitleEn;
    private String titleVi;
    private String titleEn;
    private String lessonType;
    private Short position;
    private Object contentBlocks;
    private List<Long> vocabWordIds;
    private Integer xpReward;
    private Long prerequisiteLessonId;
    private Short estimatedMin;
    private Boolean isFreePreview;
    private Boolean coursePremium;
}
