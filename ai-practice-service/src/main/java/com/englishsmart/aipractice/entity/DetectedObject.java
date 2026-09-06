package com.englishsmart.aipractice.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.util.Map;

@Entity
@Table(name = "detected_objects", schema = "ai_practice")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DetectedObject {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // Khóa chính vật thể nhận diện

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "scan_id", nullable = false)
    private Scan scan; // Lượt quét chứa vật thể

    private Long wordId; // ID từ vựng tương ứng trong từ điển

    @Column(precision = 4, scale = 3)
    private BigDecimal confidence; // Độ tin cậy nhận diện (0.000 - 1.000)

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> boundingBox; // Tọa độ khung bao vật thể

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> generatedExamples; // Câu ví dụ AI sinh theo bối cảnh
}
