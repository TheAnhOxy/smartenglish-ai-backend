package com.smartenglish.auth.entity;

import com.smartenglish.auth.enums.DevicePlatform;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.OffsetDateTime;

@Entity
@Table(name = "user_devices", schema = "auth")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class UserDevice {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // Khóa chính định danh thiết bị

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user; // Người dùng sở hữu thiết bị

    @Column(length = 200)
    private String deviceFingerprint; // Mã vân tay phần cứng chống gian lận

    @Column(length = 100)
    private String deviceName; // Tên dòng máy hiển thị trực quan

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private DevicePlatform platform; // Nền tảng: android, ios, web, desktop

    @Column(length = 20)
    private String appVersion; // Phiên bản ứng dụng cài đặt

    private Boolean isTrusted; // Cờ đánh dấu thiết bị đáng tin cậy

    private OffsetDateTime lastActiveAt; // Lần hoạt động cuối cùng trên thiết bị

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private OffsetDateTime createdAt; // Thời điểm ghi nhận thiết bị
}