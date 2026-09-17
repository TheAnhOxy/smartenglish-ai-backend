package com.englishsmart.content.dto.request;

import com.englishsmart.content.enums.LessonType;
import jakarta.validation.constraints.*;
import lombok.*;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LessonRequestDTO {

    @NotNull(message = "Mã khóa học không được để trống")
    private Long courseId;

    @NotBlank(message = "Tiêu đề tiếng Việt bài học không được để trống")
    @Size(max = 200, message = "Tiêu đề tiếng Việt không được vượt quá 200 ký tự")
    private String titleVi;

    @NotBlank(message = "Tiêu đề tiếng Anh bài học không được để trống")
    @Size(max = 200, message = "Tiêu đề tiếng Anh không được vượt quá 200 ký tự")
    private String titleEn;

    @NotNull(message = "Thể loại bài học không được để trống")
    private LessonType lessonType;

    @Min(value = 1, message = "Thứ tự bài học phải từ 1 trở lên")
    private Short position;

    private Object contentBlocks;

    private List<Long> vocabWordIds;

    @Min(value = 0, message = "Điểm thưởng XP không được âm")
    private Integer xpReward;

    private Long prerequisiteLessonId;

    @Min(value = 1, message = "Thời lượng ước tính phải từ 1 phút trở lên")
    private Short estimatedMin;

    private Boolean isFreePreview;
}
