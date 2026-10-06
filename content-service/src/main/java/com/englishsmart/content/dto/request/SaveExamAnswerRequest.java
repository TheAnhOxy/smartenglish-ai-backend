package com.englishsmart.content.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class SaveExamAnswerRequest {
    @NotBlank(message = "Mã câu hỏi không được để trống")
    private String questionId;

    @Pattern(regexp = "^[A-Za-z0-9_-]{1,20}$", message = "Đáp án không hợp lệ")
    private String selectedAnswer;

    private Boolean bookmarked;
}

