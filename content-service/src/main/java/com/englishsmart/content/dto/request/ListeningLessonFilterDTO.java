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
@Schema(description = "Bộ lọc và tham số phân trang danh sách bài học nghe hiểu")
public class ListeningLessonFilterDTO {

    @Schema(description = "Từ khóa tìm kiếm theo tiêu đề, mô tả, chủ đề hoặc transcript")
    private String search;

    @Schema(description = "Lọc theo danh mục/dạng bài (TOEIC_PART_1, TOEIC_PART_2, TOEIC_PART_3, TOEIC_PART_4, CONVERSATION, SHORT_TALK, NEWS_PODCAST, DICTATION)")
    private String category;

    @Schema(description = "Lọc theo trình độ CEFR (A1, A2, B1, B2, C1, C2)")
    private String cefrLevel;

    @Schema(description = "Lọc theo chủ đề bài học")
    private String topic;

    @Schema(description = "Lọc theo giọng phát âm (US Accent, UK Accent, AUS Accent...)")
    private String accent;

    @Schema(description = "Lọc theo trạng thái (published, draft, review)")
    private String status;

    @Schema(description = "Tiêu chí sắp xếp: created_desc, created_asc, title_asc, title_desc, updated_desc")
    @Builder.Default
    private String sortBy = "created_desc";

    @Schema(description = "Số trang (1-based, mặc định = 1)")
    @Builder.Default
    private int page = 1;

    @Schema(description = "Số lượng phần tử mỗi trang (mặc định = 10)")
    @Builder.Default
    private int size = 10;

    @Schema(description = "Chế độ xem thùng rác: true = bài trong thùng rác, false = bài đang hoạt động")
    @Builder.Default
    private Boolean trash = false;

    public boolean isTrash() {
        return Boolean.TRUE.equals(trash);
    }
}
