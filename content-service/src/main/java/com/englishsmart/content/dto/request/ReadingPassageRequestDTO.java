package com.englishsmart.content.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;

import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReadingPassageRequestDTO {

    @NotBlank(message = "Tiêu đề bài đọc tiếng Việt không được để trống")
    @Size(max = 200, message = "Tiêu đề tiếng Việt không được vượt quá 200 ký tự")
    private String titleVi;

    @NotBlank(message = "Tiêu đề bài đọc tiếng Anh không được để trống")
    @Size(max = 200, message = "Tiêu đề tiếng Anh không được vượt quá 200 ký tự")
    private String titleEn;

    @Pattern(regexp = "^(A1|A2|B1|B2|C1|C2)?$", message = "Trình độ CEFR phải là A1, A2, B1, B2, C1 hoặc C2")
    private String cefrLevel;

    private Long topicId;

    @NotBlank(message = "Nội dung đoạn văn đọc hiểu không được để trống")
    private String passageText;

    private List<Map<String, Object>> keyVocabulary;

    private List<Map<String, Object>> questions;

    @Min(value = 1, message = "Thời lượng ước tính tối thiểu 1 phút")
    private Short estimatedMin;

    @Min(value = 0, message = "Điểm thưởng XP không được âm")
    private Integer xpReward;
}
