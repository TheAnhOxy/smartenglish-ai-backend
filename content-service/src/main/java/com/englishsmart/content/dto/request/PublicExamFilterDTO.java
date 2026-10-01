package com.englishsmart.content.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PublicExamFilterDTO {

    @Size(max = 100, message = "Từ khóa tìm kiếm không được vượt quá 100 ký tự")
    private String search;

    @Pattern(
            regexp = "^(TOEIC_FULL|TOEIC_MINI|PLACEMENT|GRAMMAR|VOCABULARY|READING|LISTENING|GENERAL)?$",
            message = "Thể loại bài thi không hợp lệ"
    )
    private String category;

    @Pattern(regexp = "^(A1|A2|B1|B2|C1|C2|ALL)?$", message = "Trình độ CEFR không hợp lệ")
    private String cefrLevel;

    @Pattern(
            regexp = "^(created_desc|created_asc|title_asc|title_desc|duration_asc|duration_desc|questions_asc|questions_desc)?$",
            message = "Kiểu sắp xếp không hợp lệ"
    )
    @Builder.Default
    private String sortBy = "created_desc";

    @Min(value = 1, message = "Trang phải bắt đầu từ 1")
    @Builder.Default
    private int page = 1;

    @Min(value = 1, message = "Kích thước trang tối thiểu là 1")
    @Max(value = 50, message = "Kích thước trang tối đa là 50")
    @Builder.Default
    private int size = 20;
}
