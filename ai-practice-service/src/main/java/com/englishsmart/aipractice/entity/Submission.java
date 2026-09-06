package com.englishsmart.aipractice.entity;

import com.englishsmart.aipractice.enums.SubmissionType;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity
@Table(name = "submissions", schema = "ai_practice")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Submission {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // Khóa chính bài viết nộp

    @Column(nullable = false)
    private Long userId; // Học viên làm bài

    @Column(columnDefinition = "TEXT")
    private String originalText; // Nội dung bài viết nguyên bản

    private Integer wordCount; // Tổng số từ trong bài viết

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private SubmissionType submissionType; // Thể loại bài viết

    @Column(precision = 3, scale = 1)
    private BigDecimal lexicalScore; // Điểm tiêu chí từ vựng (Lexical Resource)

    @Column(precision = 3, scale = 1)
    private BigDecimal grammarScore; // Điểm tiêu chí ngữ pháp (Grammatical Range)

    @Column(precision = 3, scale = 1)
    private BigDecimal overallScore; // Điểm tổng quát bài viết (IELTS Band)

    private Integer spellingErrors; // Số lỗi chính tả

    private Integer grammarErrors; // Số lỗi ngữ pháp

    private Integer vocabErrors; // Số lỗi dùng từ không phù hợp

    @Column(length = 100)
    private String analysisId; // ID liên kết tài liệu phân tích chi tiết bên MongoDB

    @Column(columnDefinition = "TEXT")
    private String rewrittenText; // Bản bài viết do AI tối ưu viết lại

    @Column(length = 200)
    private String title; // Tiêu đề bài viết

    @Column(columnDefinition = "TEXT")
    private String topicPrompt; // Đề bài viết yêu cầu

    @Column(precision = 2, scale = 1)
    private BigDecimal targetBand; // Band điểm mục tiêu hướng tới

    private Boolean isDraft; // Cờ đánh dấu bản thảo chưa nộp chính thức

    private Long feedbackSessionId; // ID phiên chat hỏi đáp về bài viết

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private OffsetDateTime createdAt; // Thời điểm nộp bài
}
