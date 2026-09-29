package com.englishsmart.content.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

@Entity
@Table(name = "listening_lessons", schema = "content")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ListeningLesson {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 300)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "cefr_level", length = 10)
    @Builder.Default
    private String cefrLevel = "B1";

    @Column(length = 100)
    @Builder.Default
    private String topic = "Kinh doanh";

    /**
     * Phân loại: TOEIC_PART_1, TOEIC_PART_2, TOEIC_PART_3, TOEIC_PART_4,
     * CONVERSATION, SHORT_TALK, NEWS_PODCAST, DICTATION
     */
    @Column(length = 50, nullable = false)
    @Builder.Default
    private String category = "CONVERSATION";

    @Column(length = 50)
    @Builder.Default
    private String accent = "US Accent";

    @Column(name = "duration_sec")
    @Builder.Default
    private Integer durationSec = 60;

    @Column(length = 20)
    @Builder.Default
    private String duration = "01:00";

    /** URL file audio thực tế (Tầng 1) */
    @Column(name = "audio_url", columnDefinition = "TEXT")
    private String audioUrl;

    /** URL ảnh mô tả (Đặc biệt cho TOEIC Part 1 - Mô tả tranh) */
    @Column(name = "image_url", columnDefinition = "TEXT")
    private String imageUrl;

    /** Toàn bộ kịch bản / bản chép lời */
    @Column(columnDefinition = "TEXT")
    private String transcript;

    /**
     * Danh sách câu thoại có gắn mốc thời gian:
     * [{"startMs": 0, "endMs": 4000, "text": "...", "textVi": "...", "speaker": "Alex"}]
     */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "synced_transcripts", columnDefinition = "jsonb")
    private List<Map<String, Object>> syncedTranscripts;

    /**
     * Cấu hình giọng đọc tổng hợp Web Speech API (Tầng 2 - khi không có file audio)
     */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "voice_config", columnDefinition = "jsonb")
    private Map<String, Object> voiceConfig;

    /**
     * Bộ câu hỏi trắc nghiệm sau bài nghe:
     * [{"id": "q1", "question": "...", "options": [...], "correctIndex": 0, "explanation": "..."}]
     */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private List<Map<String, Object>> questions;

    /** Trạng thái: published / draft / review */
    @Column(length = 20)
    @Builder.Default
    private String status = "published";

    @Column(name = "author_name", length = 200)
    @Builder.Default
    private String authorName = "Hệ thống SmartEnglish";

    @Column(name = "author_email", length = 200)
    @Builder.Default
    private String authorEmail = "system@smartenglish.vn";

    @Column(name = "is_deleted")
    @Builder.Default
    private Boolean isDeleted = false;

    @Column(name = "deleted_at")
    private OffsetDateTime deletedAt;

    @Column(name = "deleted_by", length = 200)
    private String deletedBy;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private OffsetDateTime updatedAt;
}
