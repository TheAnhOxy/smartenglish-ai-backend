package com.englishsmart.content.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;

import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ListeningLessonRequestDTO {

    @NotBlank(message = "Tiêu đề bài nghe tiếng Việt không được để trống")
    @Size(max = 200, message = "Tiêu đề tiếng Việt không được vượt quá 200 ký tự")
    private String titleVi;

    @NotBlank(message = "Tiêu đề bài nghe tiếng Anh không được để trống")
    @Size(max = 200, message = "Tiêu đề tiếng Anh không được vượt quá 200 ký tự")
    private String titleEn;

    @Pattern(regexp = "^(A1|A2|B1|B2|C1|C2)?$", message = "Trình độ CEFR phải là A1, A2, B1, B2, C1 hoặc C2")
    private String cefrLevel;

    private Long topicId;

    @NotBlank(message = "Đường dẫn file âm thanh không được để trống")
    private String audioUrl;

    @Min(value = 1, message = "Thời lượng file nghe phải lớn hơn 0 giây")
    private Integer durationSec;

    @DecimalMin(value = "0.25", message = "Tốc độ phát tối thiểu là 0.25x")
    @DecimalMax(value = "2.0", message = "Tốc độ phát tối đa là 2.0x")
    private Double defaultPlaybackSpeed;

    private List<Map<String, Object>> syncedTranscripts;

    private List<Map<String, Object>> questions;

    @Min(value = 1, message = "Thời lượng ước tính tối thiểu 1 phút")
    private Short estimatedMin;

    @Min(value = 0, message = "Điểm thưởng XP không được âm")
    private Integer xpReward;
}
