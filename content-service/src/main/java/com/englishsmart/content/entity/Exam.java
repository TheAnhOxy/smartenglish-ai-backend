package com.englishsmart.content.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

@Entity
@Table(name = "exams", schema = "content")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Exam {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Tên đề thi / bài kiểm tra */
    @Column(nullable = false, length = 300)
    private String title;

    /** Mô tả chi tiết */
    @Column(columnDefinition = "TEXT")
    private String description;

    /** Thể loại: TOEIC_FULL, TOEIC_MINI, PLACEMENT, GRAMMAR, VOCABULARY, READING, LISTENING, GENERAL */
    @Column(nullable = false, length = 50)
    @Builder.Default
    private String category = "GENERAL";

    /** Trình độ CEFR: A1, A2, B1, B2, C1, C2, ALL */
    @Column(name = "cefr_level", length = 10)
    @Builder.Default
    private String cefrLevel = "B1";

    /** Thời lượng làm bài (phút) */
    @Column(name = "duration_minutes", nullable = false)
    @Builder.Default
    private Integer durationMinutes = 45;

    /** Tổng số câu hỏi */
    @Column(name = "total_questions", nullable = false)
    @Builder.Default
    private Integer totalQuestions = 0;

    /** Điểm đạt yêu cầu (Passing score) */
    @Column(name = "passing_score", precision = 5, scale = 2)
    @Builder.Default
    private BigDecimal passingScore = BigDecimal.ZERO;

    /** Điểm thưởng XP khi hoàn thành */
    @Column(name = "xp_reward")
    @Builder.Default
    private Integer xpReward = 50;

    /** Cấu trúc phân khúc bài thi (JSONB: [{id, sectionName, partNumber, title, instructions, audioUrl}]) */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "sections", columnDefinition = "jsonb")
    private List<Map<String, Object>> sections;

    /** Danh sách câu hỏi chi tiết (JSONB: [{id, part, questionNumber, questionText, audioUrl, imageUrl, passageText, options, correctAnswer, explanation, point}]) */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "questions", columnDefinition = "jsonb")
    private List<Map<String, Object>> questions;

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

    /** Thời gian xóa mềm (nếu nằm trong thùng rác) */
    @Column(name = "deleted_at")
    private OffsetDateTime deletedAt;
}
