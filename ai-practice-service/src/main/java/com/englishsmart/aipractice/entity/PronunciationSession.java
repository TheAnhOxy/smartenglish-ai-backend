package com.englishsmart.aipractice.entity;

import com.englishsmart.aipractice.enums.SpeakingSessionType;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

@Entity
@Table(name = "pronunciation_sessions", schema = "ai_practice")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PronunciationSession {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // Khóa chính phiên luyện nói

    @Column(nullable = false)
    private Long userId; // Học viên luyện tập

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private SpeakingSessionType sessionType; // Loại phiên: single_word, sentence, roleplay

    @Column(columnDefinition = "TEXT")
    private String targetText; // Đoạn văn bản mẫu cần đọc

    @Column(columnDefinition = "TEXT")
    private String targetIpa; // Phiên âm IPA chuẩn mẫu

    @Column(columnDefinition = "TEXT")
    private String audioUrl; // Bản ghi âm giọng người học

    @Column(precision = 5, scale = 2)
    private BigDecimal overallScore; // Điểm phát âm tổng quan (0-100%)

    @Column(precision = 5, scale = 2)
    private BigDecimal accuracyScore; // Điểm độ chính xác phát âm

    @Column(precision = 5, scale = 2)
    private BigDecimal stressScore; // Điểm nhấn trọng âm

    @Column(precision = 5, scale = 2)
    private BigDecimal intonationScore; // Điểm ngữ điệu câu

    @Column(precision = 5, scale = 2)
    private BigDecimal fluencyScore; // Điểm độ trôi chảy khi nói

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> phonemeErrors; // Chi tiết lỗi phát âm theo phoneme

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(columnDefinition = "text[]")
    private List<String> errorFeedback; // Nhận xét bằng văn bản

    @Column(columnDefinition = "TEXT")
    private String referenceAudioUrl; // Âm thanh giọng bản ngữ đối chiếu

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> waveformData; // Dữ liệu sóng âm để trực quan hóa

    @Column(precision = 5, scale = 2)
    private BigDecimal nativeComparisonScore; // Mức độ tương đồng giọng bản ngữ

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(columnDefinition = "text[]")
    private List<String> improvementTips; // Lời khuyên cải thiện cách phát âm

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private OffsetDateTime createdAt; // Thời điểm thực hiện luyện nói
}
