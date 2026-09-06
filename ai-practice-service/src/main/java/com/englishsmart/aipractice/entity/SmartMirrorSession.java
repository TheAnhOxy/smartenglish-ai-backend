package com.englishsmart.aipractice.entity;

import com.englishsmart.aipractice.enums.SmartMirrorSessionType;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

@Entity
@Table(name = "smart_mirror_sessions", schema = "ai_practice")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SmartMirrorSession {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // Khóa chính phiên học qua gương

    @Column(nullable = false)
    private Long userId; // Học viên sử dụng gương

    @Column(length = 100)
    private String mirrorDeviceId; // ID thiết bị phần cứng gương

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private SmartMirrorSessionType sessionType; // Loại phiên học

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(columnDefinition = "bigint[]")
    private List<Long> wordsDisplayed; // Danh sách từ vựng hiển thị trên mặt kính

    @Column(precision = 5, scale = 2)
    private BigDecimal voiceScore; // Điểm phát âm thu qua micro gương

    private OffsetDateTime startedAt; // Thời điểm bắt đầu

    private OffsetDateTime endedAt; // Thời điểm kết thúc
}
