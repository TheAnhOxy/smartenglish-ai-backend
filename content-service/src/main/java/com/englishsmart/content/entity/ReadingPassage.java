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
@Table(name = "reading_passages", schema = "content")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReadingPassage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Tiêu đề bài đọc tiếng Việt */
    @Column(name = "title_vi", nullable = false, length = 300)
    private String titleVi;

    /** Tiêu đề bài đọc tiếng Anh */
    @Column(name = "title_en", nullable = false, length = 300)
    private String titleEn;

    /** Chủ đề: Science, Technology, Business, Culture... */
    @Column(nullable = false, length = 100)
    @Builder.Default
    private String topic = "General";

    /** Trình độ CEFR: A1, A2, B1, B2, C1, C2 */
    @Column(name = "cefr_level", length = 5)
    @Builder.Default
    private String cefrLevel = "B1";

    /** Nội dung đoạn văn đọc hiểu */
    @Column(name = "passage_text", columnDefinition = "TEXT", nullable = false)
    private String passageText;

    /** Mô tả tóm tắt */
    @Column(columnDefinition = "TEXT")
    private String description;

    /** Số từ của đoạn văn */
    @Column(name = "word_count")
    @Builder.Default
    private Integer wordCount = 0;

    /** Thời lượng đọc ước tính (phút) */
    @Column(name = "estimated_min")
    @Builder.Default
    private Short estimatedMin = (short) 5;

    /** Điểm thưởng XP */
    @Column(name = "xp_reward")
    @Builder.Default
    private Integer xpReward = 30;

    /** Từ vựng chủ chốt (JSONB: [{word, meaningVi, ipaUs, example}]) */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "key_vocabulary", columnDefinition = "jsonb")
    private List<Map<String, Object>> keyVocabulary;

    /** Danh sách câu hỏi đọc hiểu (JSONB) */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "questions", columnDefinition = "jsonb")
    private List<Map<String, Object>> questions;

    /** Số lượng câu hỏi */
    @Column(name = "question_count")
    @Builder.Default
    private Integer questionCount = 0;

    /** Trạng thái: "published" / "draft" */
    @Column(length = 20)
    @Builder.Default
    private String status = "published";

    /** ID người tạo */
    @Column(name = "created_by")
    private Long createdBy;

    /** Tên tác giả */
    @Column(name = "author_name", length = 200)
    private String authorName;

    /** Email tác giả */
    @Column(name = "author_email", length = 200)
    private String authorEmail;

    /** Thời gian tạo */
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    /** Thời gian cập nhật */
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
