package com.englishsmart.learning.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.Map;

@Entity
@Table(name = "study_sessions", schema = "learning")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudySession {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // Khóa chính phiên học

    @Column(nullable = false)
    private Long userId; // Người dùng học

    private OffsetDateTime startedAt; // Thời điểm bắt đầu phiên

    private OffsetDateTime endedAt; // Thời điểm kết thúc phiên

    private Integer durationSec; // Tổng thời lượng học (giây)

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> activities; // Chi tiết các hoạt động trong phiên

    private Integer xpEarned; // Điểm kinh nghiệm đạt được

    private Integer wordsStudied; // Số từ vựng được học/ôn

    @Column(length = 20)
    private String platform; // Nền tảng thực hiện: android, ios, web
}
