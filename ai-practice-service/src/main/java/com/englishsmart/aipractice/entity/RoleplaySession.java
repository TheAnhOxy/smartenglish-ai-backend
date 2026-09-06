package com.englishsmart.aipractice.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.util.List;

@Entity
@Table(name = "roleplay_sessions", schema = "ai_practice")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RoleplaySession {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // Khóa chính phiên đàm thoại

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "scenario_id", nullable = false)
    private RoleplayScenario scenario; // Kịch bản đóng vai

    @Column(nullable = false)
    private Long userId; // Học viên tham gia

    private Short turnCount; // Tổng số lượt hội thoại hai bên

    private Short userTurnCount; // Lượt phản hồi của học viên

    @Column(precision = 5, scale = 2)
    private BigDecimal overallScore; // Điểm tổng kết phiên hội thoại

    private Integer grammarErrors; // Số lỗi ngữ pháp phát hiện

    private Integer vocabSuggestions; // Số từ vựng được gợi ý cải thiện

    @Column(columnDefinition = "TEXT")
    private String conversationGoal; // Mục tiêu đàm thoại cần đạt

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(columnDefinition = "bigint[]")
    private List<Long> vocabularyUsed; // Các từ vựng đã vận dụng

    @Column(precision = 5, scale = 2)
    private BigDecimal completionRate; // Tỷ lệ hoàn thành mục tiêu

    private Short difficultyRating; // Độ khó thực tế người học cảm nhận
}
