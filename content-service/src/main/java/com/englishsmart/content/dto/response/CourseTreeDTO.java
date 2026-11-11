package com.englishsmart.content.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CourseTreeDTO {
    private Long id;
    private Integer chapterNumber;
    private String titleVi;
    private String titleEn;
    private String descriptionVi;
    private String thumbnailUrl; // Ảnh bìa khóa học (giáo viên tải lên)
    private String cefrLevelMin;
    private String cefrLevelMax;
    private Boolean isPremium;
    private Integer totalLessons;
    private BigDecimal estimatedHours;
    private String source; // SYSTEM or TEACHER
    private String ownership; // SYSTEM or TEACHER
    private Long createdBy;
    private List<LessonResponseDTO> lessons;
}
