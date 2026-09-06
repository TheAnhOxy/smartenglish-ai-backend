package com.englishsmart.learning.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "attempt_answers", schema = "learning")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AttemptAnswer {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // Khóa chính câu trả lời

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "attempt_id", nullable = false)
    private Attempt attempt; // Lượt làm bài trực thuộc

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "question_id", nullable = false)
    private Question question; // Câu hỏi được trả lời

    @Column(columnDefinition = "TEXT")
    private String userAnswer; // Câu trả lời của người học

    private Boolean isCorrect; // Đánh giá đúng hoặc sai

    private Integer responseTimeMs; // Thời gian phản hồi câu hỏi (ms)
}
