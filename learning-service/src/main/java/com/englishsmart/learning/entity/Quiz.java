package com.englishsmart.learning.entity;

import com.englishsmart.learning.enums.QuizType;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

@Entity
@Table(name = "quizzes", schema = "learning")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Quiz {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // Khóa chính bài quiz

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private QuizType quizType; // Loại bài quiz

    private Long userId; // Người tạo/sở hữu quiz (null nếu là bài mẫu)

    private Boolean aiGenerated; // Cờ đánh dấu quiz do AI tự động sinh

    private Boolean isTemplate; // Cờ đánh dấu đề thi mẫu

    @Column(precision = 5, scale = 2)
    private BigDecimal passingScore; // Điểm số tối thiểu để đạt bài thi

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(columnDefinition = "text[]")
    private List<String> tags; // Nhãn phân loại bài thi

    private Short maxAttempts; // Số lượt thi tối đa cho phép

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private OffsetDateTime createdAt; // Thời điểm tạo đề thi

    @OneToMany(mappedBy = "quiz", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Question> questions;

    @OneToMany(mappedBy = "quiz", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Attempt> attempts;
}
