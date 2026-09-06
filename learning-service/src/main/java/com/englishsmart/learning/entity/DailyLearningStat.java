package com.englishsmart.learning.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Entity
@Table(name = "daily_learning_stats", schema = "learning")
@IdClass(DailyLearningStatId.class)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DailyLearningStat {
    @Id
    @Column(name = "user_id")
    private Long userId; // Người dùng được thống kê

    @Id
    @Column(name = "stat_date")
    private LocalDate statDate; // Ngày ghi nhận thống kê

    private Integer wordsLearned; // Số từ mới học trong ngày

    private Integer wordsReviewed; // Số từ đã ôn tập trong ngày

    private Integer wordsMastered; // Số từ đạt mức thành thạo

    private Integer quizzesDone; // Số bài quiz đã giải

    @Column(precision = 5, scale = 2)
    private BigDecimal quizAvgScore; // Điểm trung bình các bài quiz

    private Integer speakingSessions; // Số phiên luyện nói

    @Column(precision = 5, scale = 2)
    private BigDecimal avgPronunciationScore; // Điểm phát âm trung bình

    private Integer studyMinutes; // Tổng thời lượng học (phút)

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> skillScores; // Điểm chi tiết các kỹ năng

    @Column(precision = 5, scale = 2)
    private BigDecimal vocabAccuracy; // Độ chính xác sử dụng từ vựng

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(columnDefinition = "text[]")
    private List<String> activeFeatures; // Các tính năng đã sử dụng
}

@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
class DailyLearningStatId implements Serializable {
    private Long userId;
    private LocalDate statDate;
}
