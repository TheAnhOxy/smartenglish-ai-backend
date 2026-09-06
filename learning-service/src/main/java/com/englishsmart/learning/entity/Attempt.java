package com.englishsmart.learning.entity;

import com.englishsmart.learning.enums.AttemptStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

@Entity
@Table(name = "attempts", schema = "learning")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Attempt {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // Khóa chính lượt làm bài

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "quiz_id", nullable = false)
    private Quiz quiz; // Đề quiz được thực hiện

    @Column(nullable = false)
    private Long userId; // Người làm bài thi

    private OffsetDateTime startedAt; // Thời điểm bắt đầu làm

    private OffsetDateTime submittedAt; // Thời điểm nộp bài

    private Integer timeSpentSec; // Thời gian làm bài (giây)

    @Column(precision = 5, scale = 2)
    private BigDecimal scorePct; // Điểm số quy đổi phần trăm

    private Short correctCount; // Số lượng câu trả lời đúng

    private Short wrongCount; // Số lượng câu trả lời sai

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private AttemptStatus status; // Trạng thái lượt thi

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> skillBreakdown; // Điểm phân tách theo kỹ năng

    @Column(precision = 5, scale = 2)
    private BigDecimal percentile; // Thứ hạng phần trăm so với toàn hệ thống

    @OneToMany(mappedBy = "attempt", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<AttemptAnswer> answers;
}
