package com.englishsmart.learning.entity;

import com.englishsmart.learning.enums.PlanStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;
import java.util.List;

@Entity
@Table(name = "daily_plans", schema = "learning")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DailyPlan {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // Khóa chính kế hoạch ngày

    @Column(nullable = false)
    private Long userId; // Người dùng sở hữu

    private LocalDate planDate; // Ngày áp dụng kế hoạch

    private Integer flashcardTarget; // Chỉ tiêu số thẻ ôn tập

    private Integer quizTarget; // Chỉ tiêu số câu hỏi/quiz

    private Integer flashcardDone; // Số thẻ đã hoàn thành

    private Integer quizDone; // Số quiz đã hoàn thành

    private Integer xpEarned; // Điểm kinh nghiệm tích lũy từ kế hoạch

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private PlanStatus planStatus; // Trạng thái kế hoạch

    @Column(columnDefinition = "TEXT")
    private String aiNotes; // Gợi ý và nhận xét từ AI

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(columnDefinition = "varchar[]")
    private List<String> weakSkillFocus; // Kỹ năng yếu cần ưu tiên cải thiện

    private Integer estimatedTimeMin; // Ước lượng thời gian hoàn thành (phút)
}
