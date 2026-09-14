package com.englishsmart.learning.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserAnswerRequestDTO {

    @NotNull(message = "ID câu hỏi không được để trống")
    private Long questionId;

    private String userAnswer;
    private Integer responseTimeMs;
}
