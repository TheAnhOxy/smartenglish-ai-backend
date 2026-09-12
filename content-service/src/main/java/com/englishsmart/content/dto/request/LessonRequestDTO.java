package com.englishsmart.content.dto.request;

import com.englishsmart.content.enums.LessonType;
import lombok.*;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LessonRequestDTO {
    private Long courseId;
    private String titleVi;
    private String titleEn;
    private LessonType lessonType;
    private Short position;
    private Object contentBlocks;
    private List<Long> vocabWordIds;
    private Integer xpReward;
    private Long prerequisiteLessonId;
    private Short estimatedMin;
    private Boolean isFreePreview;
}
