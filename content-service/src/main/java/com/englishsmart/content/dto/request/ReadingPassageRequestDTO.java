package com.englishsmart.content.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.*;

import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Dữ liệu tạo/cập nhật bài đọc hiểu")
public class ReadingPassageRequestDTO {

    @NotBlank(message = "Tiêu đề bài đọc tiếng Việt không được để trống")
    @Size(max = 300, message = "Tiêu đề tiếng Việt không được vượt quá 300 ký tự")
    @Schema(description = "Tiêu đề bài đọc bằng tiếng Việt")
    private String titleVi;

    @NotBlank(message = "Tiêu đề bài đọc tiếng Anh không được để trống")
    @Size(max = 300, message = "Tiêu đề tiếng Anh không được vượt quá 300 ký tự")
    @Schema(description = "Tiêu đề bài đọc bằng tiếng Anh")
    private String titleEn;

    @NotBlank(message = "Chủ đề không được để trống")
    @Size(max = 100, message = "Chủ đề không được vượt quá 100 ký tự")
    @Schema(description = "Chủ đề bài đọc: Science, Technology, Business, Culture, Health...")
    private String topic;

    @Pattern(regexp = "^(A1|A2|B1|B2|C1|C2)?$", message = "Trình độ CEFR phải là A1, A2, B1, B2, C1 hoặc C2")
    @Schema(description = "Trình độ CEFR của bài đọc")
    private String cefrLevel;

    @NotBlank(message = "Nội dung đoạn văn đọc hiểu không được để trống")
    @Schema(description = "Nội dung đoạn văn đọc hiểu")
    private String passageText;

    @Size(max = 1000, message = "Mô tả không được vượt quá 1000 ký tự")
    @Schema(description = "Mô tả tóm tắt nội dung bài đọc")
    private String description;

    @Min(value = 1, message = "Thời lượng ước tính tối thiểu 1 phút")
    @Max(value = 120, message = "Thời lượng ước tính tối đa 120 phút")
    @Schema(description = "Thời lượng đọc ước tính (phút)")
    private Short estimatedMin;

    @Min(value = 0, message = "Điểm thưởng XP không được âm")
    @Max(value = 500, message = "Điểm thưởng XP không được vượt quá 500")
    @Schema(description = "Điểm thưởng XP khi hoàn thành bài đọc")
    private Integer xpReward;

    @Schema(description = "Từ vựng chủ chốt [{word, meaningVi, ipaUs, example}]")
    private List<Map<String, Object>> keyVocabulary;

    @Schema(description = "Danh sách câu hỏi đọc hiểu [{questionText, options, correctAnswer, explanationVi}]")
    private List<Map<String, Object>> questions;

    @Pattern(regexp = "^(published|draft)?$", message = "Trạng thái phải là published hoặc draft")
    @Schema(description = "Trạng thái: published hoặc draft")
    private String status;

    @Schema(description = "Tên tác giả")
    private String authorName;

    @Email(message = "Email tác giả không hợp lệ")
    @Schema(description = "Email tác giả")
    private String authorEmail;
}
