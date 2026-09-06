package com.englishsmart.learning.entity;

import com.englishsmart.learning.enums.LessonProgressStatus;
import jakarta.persistence.*;
import lombok.*;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity
@Table(name = "lesson_progress", schema = "learning")
@IdClass(LessonProgressId.class)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LessonProgress {
    @Id
    @Column(name = "user_id")
    private Long userId; // Học viên

    @Id
    @Column(name = "lesson_id")
    private Long lessonId; // Bài học

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private LessonProgressStatus status; // Trạng thái tiến độ bài học

    @Column(precision = 5, scale = 2)
    private BigDecimal progressPct; // Tiến độ hoàn thành (%)

    @Column(precision = 5, scale = 2)
    private BigDecimal score; // Điểm đạt được

    private OffsetDateTime startedAt; // Thời điểm bắt đầu học

    private OffsetDateTime completedAt; // Thời điểm hoàn thành bài

    private Integer xpEarned; // Điểm kinh nghiệm nhận được
}

@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
class LessonProgressId implements Serializable {
    private Long userId;
    private Long lessonId;
}
