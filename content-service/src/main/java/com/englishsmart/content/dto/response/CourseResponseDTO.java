package com.englishsmart.content.dto.response;

import com.englishsmart.content.enums.CourseType;
import lombok.*;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CourseResponseDTO {
    private Long id;
    private String titleVi;
    private String titleEn;
    private String descriptionVi;
    private CourseType courseType;
    private String cefrLevelMin;
    private String cefrLevelMax;
    private String targetExam;
    private String thumbnailUrl;
    private Integer totalLessons;
    private BigDecimal estimatedHours;
    private Boolean isPremium;
    private Long createdBy;
    private String authorName;  // tên thật của người tạo (null với khóa hệ thống)
    private String authorEmail;
    private String source; // SYSTEM or TEACHER
    private String ownership; // SYSTEM or TEACHER
    private Boolean isPublished;
}
