package com.englishsmart.content.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Bộ lọc và tham số phân trang danh sách bài học ngữ pháp")
public class GrammarLessonFilterDTO {

    @Schema(description = "Từ khóa tìm kiếm theo tiêu đề, chủ điểm, mô tả hoặc công thức")
    private String search;

    @Schema(description = "Lọc theo chủ điểm ngữ pháp (Tenses, Conditionals, Modals...)")
    private String topic;

    @Schema(description = "Lọc theo trình độ CEFR (A1, A2, B1, B2, C1, C2)")
    private String cefrLevel;

    @Schema(description = "Lọc theo trạng thái xuất bản (published, draft)")
    private String status;

    @Schema(description = "Tiêu chí sắp xếp: created_desc, created_asc, title_asc, title_desc, updated_desc")
    @Builder.Default
    private String sortBy = "created_desc";

    @Schema(description = "Số trang (1-based, mặc định = 1)")
    @Builder.Default
    private int page = 1;

    @Schema(description = "Số lượng phần tử mỗi trang (mặc định = 8)")
    @Builder.Default
    private int size = 8;

    @Schema(description = "Chế độ xem thùng rác: true = lấy bài trong thùng rác, false = bài đang hoạt động")
    @Builder.Default
    private Boolean trash = false;

    public boolean isTrash() {
        return Boolean.TRUE.equals(trash);
    }
}
