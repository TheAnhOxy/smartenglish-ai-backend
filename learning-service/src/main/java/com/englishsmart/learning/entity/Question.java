package com.englishsmart.learning.entity;

import com.englishsmart.learning.enums.QuestionType;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Entity
@Table(name = "questions", schema = "learning")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Question {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // Khóa chính câu hỏi

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "quiz_id", nullable = false)
    private Quiz quiz; // Bài quiz trực thuộc

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private QuestionType questionType; // Định dạng câu hỏi

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private List<Map<String, Object>> options; // Các lựa chọn đáp án

    @Column(columnDefinition = "TEXT")
    private String correctAnswer; // Đáp án đúng chuẩn

    @Column(columnDefinition = "TEXT")
    private String explanationVi; // Lời giải thích cặn kẽ bằng tiếng Việt

    @Column(length = 20)
    private String skillTag; // Kỹ năng kiểm tra

    @Column(length = 100)
    private String grammarPoint; // Điểm ngữ pháp liên quan

    private Short distractorQuality; // Điểm đánh giá chất lượng đáp án nhiễu

    private Integer timesUsed; // Số lượt câu hỏi đã được sử dụng

    @Column(precision = 5, scale = 2)
    private BigDecimal correctRate; // Tỷ lệ người học trả lời đúng
}
