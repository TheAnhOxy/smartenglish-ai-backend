package com.englishsmart.content.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Dữ liệu tạo hoặc cập nhật bài thi / kiểm tra")
public class ExamRequestDTO {

    @NotBlank(message = "Tên đề thi không được để trống")
    @Size(max = 300, message = "Tên đề thi không được vượt quá 300 ký tự")
    @Schema(description = "Tên bài thi / đề kiểm tra", example = "ETS TOEIC 2024 Practice Test 1")
    private String title;

    @Schema(description = "Mô tả chi tiết bài thi")
    private String description;

    @NotBlank(message = "Thể loại đề thi không được để trống")
    @Size(max = 50, message = "Thể loại không được vượt quá 50 ký tự")
    @Schema(description = "Thể loại: TOEIC_FULL, TOEIC_MINI, PLACEMENT, GRAMMAR, VOCABULARY, READING, LISTENING, GENERAL", example = "TOEIC_MINI")
    private String category;

    @Pattern(regexp = "^(A1|A2|B1|B2|C1|C2|ALL)?$", message = "Trình độ CEFR phải là A1, A2, B1, B2, C1, C2 hoặc ALL")
    @Schema(description = "Trình độ CEFR phù hợp", example = "B2")
    private String cefrLevel;

    @NotNull(message = "Thời lượng làm bài không được để trống")
    @Min(value = 1, message = "Thời lượng làm bài tối thiểu 1 phút")
    @Max(value = 300, message = "Thời lượng làm bài tối đa 300 phút")
    @Schema(description = "Thời gian làm bài tính theo phút", example = "45")
    private Integer durationMinutes;

    @Min(value = 0, message = "Tổng số câu hỏi không được âm")
    @Schema(description = "Tổng số câu hỏi của bài thi", example = "30")
    private Integer totalQuestions;

    @DecimalMin(value = "0.0", message = "Điểm đạt không được âm")
    @Schema(description = "Điểm số đạt yêu cầu", example = "500.0")
    private BigDecimal passingScore;

    @Min(value = 0, message = "Điểm thưởng XP không được âm")
    @Max(value = 1000, message = "Điểm thưởng XP không được vượt quá 1000")
    @Schema(description = "Điểm kinh nghiệm XP thưởng cho học viên", example = "100")
    private Integer xpReward;

    @Schema(description = "Danh sách các phần thi (Sections)")
    private List<Map<String, Object>> sections;

    @Schema(description = "Danh sách chi tiết câu hỏi (Questions)")
    private List<Map<String, Object>> questions;

    @Pattern(regexp = "^(published|draft)?$", message = "Trạng thái phải là published hoặc draft")
    @Schema(description = "Trạng thái: published hoặc draft", example = "published")
    private String status;

    @Schema(description = "ID tác giả")
    private Long createdBy;

    @Schema(description = "Tên tác giả")
    private String authorName;

    @Email(message = "Email tác giả không hợp lệ")
    @Schema(description = "Email tác giả")
    private String authorEmail;
}
