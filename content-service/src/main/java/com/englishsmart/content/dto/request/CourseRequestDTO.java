package com.englishsmart.content.dto.request;

import com.englishsmart.content.enums.CourseType;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CourseRequestDTO {

    @NotBlank(message = "Tiêu đề tiếng Việt không được để trống")
    @Size(max = 200, message = "Tiêu đề tiếng Việt không được vượt quá 200 ký tự")
    private String titleVi;

    @NotBlank(message = "Tiêu đề tiếng Anh không được để trống")
    @Size(max = 200, message = "Tiêu đề tiếng Anh không được vượt quá 200 ký tự")
    private String titleEn;

    @Size(max = 2000, message = "Mô tả khóa học không được vượt quá 2000 ký tự")
    private String descriptionVi;

    @NotNull(message = "Loại khóa học không được để trống")
    private CourseType courseType;

    @Pattern(regexp = "^(A1|A2|B1|B2|C1|C2)?$", message = "Trình độ CEFR tối thiểu phải là A1, A2, B1, B2, C1 hoặc C2")
    private String cefrLevelMin;

    @Pattern(regexp = "^(A1|A2|B1|B2|C1|C2)?$", message = "Trình độ CEFR tối đa phải là A1, A2, B1, B2, C1 hoặc C2")
    private String cefrLevelMax;

    @Size(max = 100, message = "Mục tiêu chứng chỉ không được vượt quá 100 ký tự")
    private String targetExam;

    private String thumbnailUrl;

    @Min(value = 0, message = "Tổng số bài học không được âm")
    private Integer totalLessons;

    @DecimalMin(value = "0.0", message = "Thời lượng ước tính không được âm")
    private BigDecimal estimatedHours;

    private Boolean isPremium;

    private Long createdBy;

    private Boolean isPublished;
}
