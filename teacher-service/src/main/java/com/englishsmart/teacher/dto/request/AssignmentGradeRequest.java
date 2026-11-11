package com.englishsmart.teacher.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AssignmentGradeRequest {

    @NotNull(message = "Điểm số không được để trống")
    @DecimalMin(value = "0.0", message = "Điểm số phải từ 0 đến 10")
    @DecimalMax(value = "10.0", message = "Điểm số phải từ 0 đến 10")
    private BigDecimal score;

    private String feedbackText;

    private Long gradedBy;
}
