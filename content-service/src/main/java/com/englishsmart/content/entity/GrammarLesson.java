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
@Table(name = "grammar_lessons", schema = "content")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GrammarLesson {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Tên bài học ngữ pháp — VD: "Present Perfect vs Past Simple" */
    @Column(nullable = false, length = 300)
    private String title;

    /** Chủ điểm ngữ pháp — VD: Tenses, Modals, Conditionals, Passive Voice... */
    @Column(nullable = false, length = 100)
    private String topic;

    /** Trình độ CEFR: A1, A2, B1, B2, C1, C2 */
    @Column(name = "cefr_level", length = 5)
    private String cefrLevel;

    /** Mô tả tóm tắt nội dung bài học */
    @Column(columnDefinition = "TEXT")
    private String description;

    /** Công thức ngữ pháp tóm lược */
    @Column(columnDefinition = "TEXT")
    private String formula;

    /** Danh sách quy tắc ngữ pháp trọng tâm (JSONB: ["Quy tắc 1", "Quy tắc 2"]) */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "key_rules", columnDefinition = "jsonb")
    private List<String> keyRules;

    /** Danh sách ví dụ minh hoạ (JSONB: [{en: "...", vi: "..."}]) */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "examples", columnDefinition = "jsonb")
    private List<Map<String, String>> examples;

    /** Danh sách câu hỏi bài tập mẫu (JSONB: [{question, options, correctIndex, answer, explanation, type}]) */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "sample_exercises", columnDefinition = "jsonb")
    private List<Map<String, Object>> sampleExercises;

    /** Số lượng câu hỏi bài tập */
    @Column(name = "exercise_count")
    @Builder.Default
    private Integer exerciseCount = 0;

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

    /** Thời gian xóa mềm (nếu null = bài học đang hoạt động) */
    @Column(name = "deleted_at")
    private OffsetDateTime deletedAt;

    public boolean isDeleted() {
        return deletedAt != null;
    }
}
