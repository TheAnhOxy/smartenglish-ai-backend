package com.englishsmart.teacher.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AssignmentGradeRequest {

    @NotNull(message = "Điểm số không được để trống")
    private BigDecimal score;

    private String feedbackText;

    private Long gradedBy;
}
