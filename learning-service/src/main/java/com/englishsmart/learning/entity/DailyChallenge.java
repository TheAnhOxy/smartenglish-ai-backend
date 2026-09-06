package com.englishsmart.learning.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Entity
@Table(name = "daily_challenges", schema = "learning")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DailyChallenge {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // Khóa chính thử thách ngày

    private LocalDate challengeDate; // Ngày kích hoạt thử thách

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private List<Map<String, Object>> tasks; // Danh sách nhiệm vụ cụ thể

    private Integer totalXp; // Tổng XP thưởng khi hoàn thành

    @Column(length = 20)
    private String difficulty; // Độ khó tổng quát

    @Column(length = 100)
    private String theme; // Chủ đề thử thách
}
