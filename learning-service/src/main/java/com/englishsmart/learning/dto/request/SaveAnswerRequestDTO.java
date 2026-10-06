package com.englishsmart.learning.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SaveAnswerRequestDTO {

    @NotBlank(message = "questionId không được để trống")
    private String questionId;

    /** Đáp án học viên chọn (A/B/C/D). Null = xóa câu trả lời. */
    private String selectedAnswer;

    /** Null = không thay đổi trạng thái bookmark. */
    private Boolean bookmarked;
}
