package com.englishsmart.learning.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SrsReviewRequestDTO {

    @NotNull(message = "ID thẻ học không được để trống")
    private Long cardId;

    /**
     * Rating theo SuperMemo-2 / SRS:
     * 0 = Again (Quên hẳn / Trả lời sai)
     * 1 = Hard (Khó / Phải suy nghĩ lâu mới nhớ)
     * 2 = Good (Đạt / Nhớ tương đối dễ dàng)
     * 3 = Easy (Rất dễ / Thuộc lòng)
     */
    @NotNull(message = "Mức độ ghi nhớ (rating) không được để trống")
    @Min(value = 0, message = "Rating nhỏ nhất là 0 (Again)")
    @Max(value = 3, message = "Rating lớn nhất là 3 (Easy)")
    private Short rating;

    private Integer responseTimeMs;
}
