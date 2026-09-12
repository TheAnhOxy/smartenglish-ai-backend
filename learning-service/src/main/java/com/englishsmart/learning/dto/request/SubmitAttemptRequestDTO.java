package com.englishsmart.learning.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubmitAttemptRequestDTO {

    @NotNull(message = "ID lượt làm bài (attemptId) không được để trống")
    private Long attemptId;

    private Integer timeSpentSec;

    @NotNull(message = "Danh sách câu trả lời không được để trống")
    private List<UserAnswerRequestDTO> answers;
}
