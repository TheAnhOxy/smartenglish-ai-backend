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
@Table(name = "ai_contents", schema = "content")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AiContent {

    @Id
    @Column(length = 50)
    private String id;

    /** Loại nội dung: reading, quiz, toeic_part_5, toeic_part_6, toeic_part_7, cloze_sentence, cloze_paragraph */
    @Column(nullable = false, length = 50)
    private String type;

    /** Tiêu đề học liệu */
    @Column(nullable = false, length = 300)
    private String title;

    /** Nội dung văn bản / đoạn văn đọc hiểu */
    @Column(columnDefinition = "TEXT")
    private String content;

    /** Định nghĩa / Tóm tắt nội dung */
    @Column(columnDefinition = "TEXT")
    private String definition;

    /** Cấp độ CEFR: A1, A2, B1, B2, C1, C2 */
    @Column(nullable = false, length = 10)
    @Builder.Default
    private String level = "B2";

    /** Danh sách câu hỏi trắc nghiệm (JSONB: [{id, questionText, options: [A,B,C,D], correctAnswer, explanationVi}]) */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "questions", columnDefinition = "jsonb")
    private List<Map<String, Object>> questions;

    /** Prompt AI được dùng để sinh nội dung */
    @Column(name = "gemini_prompt", columnDefinition = "TEXT")
    private String geminiPrompt;

    /** Trạng thái duyệt: PENDING_REVIEW, APPROVED, REJECTED, DELETED */
    @Column(nullable = false, length = 30)
    @Builder.Default
    private String status = "PENDING_REVIEW";

    /** Lý do từ chối (nếu status = REJECTED) */
    @Column(name = "rejection_reason", columnDefinition = "TEXT")
    private String rejectionReason;

    /** Điểm tin cậy của AI (VD: 95) */
    @Column(name = "confidence_score")
    @Builder.Default
    private Integer confidenceScore = 95;

    /** Người tạo / Giáo viên / Admin */
    @Column(name = "created_by", length = 100)
    private String createdBy;

    /** Người duyệt */
    @Column(name = "approved_by", length = 100)
    private String approvedBy;

    /** Thời gian duyệt */
    @Column(name = "approved_at")
    private OffsetDateTime approvedAt;

    /** Người xóa mềm */
    @Column(name = "deleted_by", length = 100)
    private String deletedBy;

    /** Thời gian xóa mềm (nếu null = đang hoạt động) */
    @Column(name = "deleted_at")
    private OffsetDateTime deletedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private OffsetDateTime updatedAt;

    public boolean isDeleted() {
        return deletedAt != null || "DELETED".equalsIgnoreCase(status);
    }
}
