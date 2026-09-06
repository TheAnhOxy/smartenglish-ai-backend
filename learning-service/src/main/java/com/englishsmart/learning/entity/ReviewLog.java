package com.englishsmart.learning.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.OffsetDateTime;

@Entity
@Table(name = "review_logs", schema = "learning")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReviewLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // Khóa chính nhật ký ôn tập

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "srs_state_id", nullable = false)
    private SrsState srsState; // Trạng thái SRS tương ứng

    private Short rating; // Đánh giá độ khó (0-3)

    private Integer responseTimeMs; // Thời gian phản hồi thẻ (ms)

    private Integer prevInterval; // Khoảng thời gian trước lần đánh giá

    private Integer newInterval; // Khoảng thời gian mới tính toán

    private Long sessionId; // ID phiên học chứa lần ôn này

    @Column(length = 20)
    private String studyMode; // Chế độ học khi ghi nhật ký

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private OffsetDateTime createdAt; // Thời điểm thực hiện đánh giá
}
