package com.englishsmart.notification.entity;

import com.englishsmart.notification.enums.NotificationPlatform;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.OffsetDateTime;

@Entity
@Table(name = "push_tokens", schema = "notification")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PushToken {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // Khóa chính token thiết bị

    @Column(nullable = false)
    private Long userId; // Học viên sở hữu thiết bị

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private NotificationPlatform platform; // Nền tảng: ios, android, web

    @Column(nullable = false, columnDefinition = "TEXT")
    private String token; // Token thiết bị (FCM/APNs)

    private Boolean isActive; // Cờ hoạt động, tránh gửi vào token chết

    private OffsetDateTime revokedAt; // Thời điểm token bị thu hồi

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private OffsetDateTime createdAt; // Thời điểm đăng ký token
}
