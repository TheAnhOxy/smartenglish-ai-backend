package com.englishsmart.content.dto.request;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ListeningLessonRequestDTO {

    @Size(max = 300, message = "Tiêu đề không được vượt quá 300 ký tự")
    private String title;

    private String titleVi;

    private String titleEn;

    private String description;

    @Builder.Default
    private String cefrLevel = "B1";

    @Builder.Default
    private String topic = "Kinh doanh";

    @Builder.Default
    private String category = "CONVERSATION"; // TOEIC_PART_1, TOEIC_PART_2, TOEIC_PART_3, TOEIC_PART_4, CONVERSATION, SHORT_TALK, NEWS_PODCAST, DICTATION

    @Builder.Default
    private String accent = "US Accent";

    private Integer durationSec;

    @Builder.Default
    private String duration = "01:00";

    private Double defaultPlaybackSpeed;

    private Short estimatedMin;

    private Integer xpReward;

    /** URL file audio thực tế (Tầng 1) */
    private String audioUrl;

    /** URL ảnh mô tả (Đặc biệt cho TOEIC Part 1 - Mô tả tranh) */
    private String imageUrl;

    private String transcript;

    /** Danh sách câu thoại có mốc thời gian */
    private List<Map<String, Object>> syncedTranscripts;

    /** Cấu hình giọng đọc tổng hợp (Tầng 2) */
    private Map<String, Object> voiceConfig;

    /** Danh sách câu hỏi trắc nghiệm */
    private List<Map<String, Object>> questions;

    @Builder.Default
    private String status = "published";

    private String authorName;

    private String authorEmail;

    public String getTitle() {
        if (title != null && !title.isBlank()) return title;
        if (titleEn != null && !titleEn.isBlank()) return titleEn;
        if (titleVi != null && !titleVi.isBlank()) return titleVi;
        return "Bài luyện nghe mới";
    }
}
