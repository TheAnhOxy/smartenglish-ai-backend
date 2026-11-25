package com.englishsmart.teacher.dto.request;

import com.englishsmart.teacher.enums.AssignmentType;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AssignmentCreateRequest {

    @NotBlank(message = "Tiêu đề bài tập không được để trống")
    @Size(max = 200, message = "Tiêu đề bài tập không được vượt quá 200 ký tự")
    private String title;

    @NotNull(message = "Loại bài tập không được để trống")
    private AssignmentType assignmentType;

    private Long referenceId;

    private String referenceTitle;

    private String attachmentUrl;

    private String attachmentName;

    private String instructions;

    private OffsetDateTime dueDate;

    @DecimalMin(value = "0.0", message = "Điểm đạt phải từ 0 đến 10")
    @DecimalMax(value = "10.0", message = "Điểm đạt phải từ 0 đến 10")
    private BigDecimal passingScore;

    private Boolean isGraded;

    /** Cho phép học viên làm lại / nộp lại khi còn hạn (mặc định không). */
    private Boolean allowRetake;
}
