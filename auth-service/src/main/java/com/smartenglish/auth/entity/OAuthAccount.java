package com.smartenglish.auth.entity;

import com.smartenglish.auth.enums.OAuthProvider;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.Map;

@Entity
@Table(name = "oauth_accounts", schema = "auth", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"provider", "provider_uid"})
})
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class OAuthAccount {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // Khóa chính

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user; // Người dùng sở hữu tài khoản liên kết

    @Convert(converter = com.smartenglish.auth.converter.OAuthProviderConverter.class)
    @Column(nullable = false, length = 20)
    private OAuthProvider provider; // Nhà cung cấp dịch vụ OAuth

    @Column(name = "provider_uid", nullable = false)
    private String providerUid; // ID định danh trả về từ bên cung cấp

    @Column(columnDefinition = "TEXT")
    private String accessToken; // Access token phía nhà cung cấp

    @Column(columnDefinition = "TEXT")
    private String refreshToken; // Refresh token phía nhà cung cấp

    private OffsetDateTime tokenExpiresAt; // Thời điểm hết hạn của access token

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> profileData; // Thông tin profile người dùng từ Provider

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private OffsetDateTime createdAt; // Thời điểm liên kết tài khoản
}