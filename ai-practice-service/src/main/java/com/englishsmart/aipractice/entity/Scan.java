package com.englishsmart.aipractice.entity;

import com.englishsmart.aipractice.enums.ScanSource;
import com.englishsmart.aipractice.enums.ScanStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.OffsetDateTime;
import java.util.List;

@Entity
@Table(name = "scans", schema = "ai_practice")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Scan {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // Khóa chính lượt quét ảnh

    @Column(nullable = false)
    private Long userId; // Học viên quét ảnh

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private ScanSource source; // Nguồn ảnh: camera, gallery, nfc_trigger

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private ScanStatus scanStatus; // Trạng thái xử lý: pending, processing, completed, failed

    @Column(length = 30)
    private String aiProvider; // Bên cung cấp AI Vision

    private Short detectedCount; // Số lượng vật thể nhận diện được

    @Column(columnDefinition = "TEXT")
    private String sceneDescription; // Mô tả bối cảnh do AI tổng hợp

    @Column(length = 100)
    private String locationContext; // Ngữ cảnh vị trí không gian

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private OffsetDateTime createdAt; // Thời điểm chụp/quét ảnh

    @OneToMany(mappedBy = "scan", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<DetectedObject> detectedObjects;
}
