package com.englishsmart.content.dto.response;

import com.englishsmart.content.enums.LessonType;
import lombok.*;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LessonResponseDTO {
    private Long id;
    private Long courseId;
    private String courseTitleVi;
    private String courseTitleEn;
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
    private Boolean coursePremium; // Khóa học chứa bài là Premium (khoá các bài không phải học thử)
}
