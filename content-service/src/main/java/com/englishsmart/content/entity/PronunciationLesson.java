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
@Table(name = "pronunciation_lessons", schema = "content")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PronunciationLesson {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Tên bài học — VD: "Mastering the Schwa Sound /ə/" */
    @Column(nullable = false, length = 300)
    private String title;

    /** Ký hiệu IPA chính — VD: "/ə/" */
    @Column(name = "ipa_symbol", length = 100)
    private String ipaSymbol;

    /**
     * Phân loại âm: Vowels / Consonants / Diphthongs / Stress / Intonation / Connected Speech
     */
    @Column(length = 60)
    private String category;

    /** Trình độ CEFR: A1, A2, B1, B2, C1, C2 */
    @Column(name = "cefr_level", length = 5)
    private String cefrLevel;

    /** Mô tả / giải thích chi tiết bài học */
    @Column(columnDefinition = "TEXT")
    private String description;

    /** Hướng dẫn hình miệng, vị trí lưỡi */
    @Column(name = "mouth_shape_guide", columnDefinition = "TEXT")
    private String mouthShapeGuide;

    /** Ngưỡng điểm AI tối thiểu (0–100) để coi là phát âm đúng */
    @Column(name = "ai_min_score_threshold")
    private Integer aiMinScoreThreshold;

    /**
     * Danh sách từ mẫu — lưu dạng JSONB:
     * [{word: "About", ipa: "/əˈbaʊt/", meaning: "Về, khoảng"}, ...]
     */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "sample_words", columnDefinition = "jsonb")
    private List<Map<String, Object>> sampleWords;

    /**
     * Danh sách câu mẫu — lưu dạng JSONB:
     * [{text: "A cup of tea...", ipa: "/ə kʌp əv tiː.../"}]
     */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "sample_sentences", columnDefinition = "jsonb")
    private List<Map<String, Object>> sampleSentences;

    /** URL file âm thanh mẫu */
    @Column(name = "audio_sample_url", columnDefinition = "TEXT")
    private String audioSampleUrl;

    /** URL ảnh minh hoạ */
    @Column(name = "image_url", columnDefinition = "TEXT")
    private String imageUrl;

    /** Trạng thái: "published" / "draft" */
    @Column(length = 20)
    @Builder.Default
    private String status = "draft";

    /** Số lượng âm mẫu / bài tập nghe */
    @Column(name = "audio_sample_count")
    @Builder.Default
    private Integer audioSampleCount = 0;

    /** ID người tạo */
    @Column(name = "created_by")
    private Long createdBy;

    /** Tên tác giả */
    @Column(name = "author_name", length = 200)
    private String authorName;

    /** Email tác giả */
    @Column(name = "author_email", length = 200)
    private String authorEmail;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private OffsetDateTime updatedAt;

    /** Thời gian xóa mềm (null = đang hoạt động) */
    @Column(name = "deleted_at")
    private OffsetDateTime deletedAt;

    public boolean isDeleted() {
        return deletedAt != null;
    }
}

