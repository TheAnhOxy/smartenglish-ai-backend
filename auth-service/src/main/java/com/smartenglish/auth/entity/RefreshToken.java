package com.smartenglish.auth.entity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "refresh_tokens", schema = "auth")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class RefreshToken {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // Khóa chính

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user; // Người dùng sở hữu token

    @Column(nullable = false, unique = true, columnDefinition = "TEXT")
    private String tokenHash; // Mã băm của Refresh Token

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> deviceInfo; // Chi tiết thiết bị cấp phát token

    @JdbcTypeCode(SqlTypes.INET)
    @Column(columnDefinition = "inet")
    private String ipAddress; // Địa chỉ IP khi cấp token

    private OffsetDateTime expiresAt; // Thời điểm token hết hạn

    private OffsetDateTime revokedAt; // Thời điểm token bị thu hồi

    @Column(columnDefinition = "TEXT")
    private String userAgent; // Thông tin User-Agent của ứng dụng/trình duyệt

    private OffsetDateTime lastUsedAt; // Lần sử dụng token gần nhất

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private OffsetDateTime createdAt; // Thời điểm khởi tạo token
}
