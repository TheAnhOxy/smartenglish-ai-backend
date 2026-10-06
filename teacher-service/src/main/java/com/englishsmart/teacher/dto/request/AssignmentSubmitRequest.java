package com.englishsmart.teacher.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AssignmentSubmitRequest {

    @NotNull(message = "studentId không được để trống")
    private Long studentId;

    private Long referenceResultId;

    private BigDecimal score;

    private String submissionText;
}
