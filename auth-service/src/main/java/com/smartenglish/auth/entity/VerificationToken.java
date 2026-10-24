package com.smartenglish.auth.entity;

import com.smartenglish.auth.enums.VerificationChannel;
import com.smartenglish.auth.enums.VerificationPurpose;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.OffsetDateTime;

@Entity
@Table(name = "verification_tokens", schema = "auth")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class VerificationToken {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // Khóa chính

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user; // Người dùng cần xác thực

    @Convert(converter = com.smartenglish.auth.converter.VerificationPurposeConverter.class)
    @Column(nullable = false, length = 20)
    private VerificationPurpose purpose; // Mục đích: email_verify, password_reset, phone_otp

    @Column(columnDefinition = "TEXT", unique = true)
    private String tokenHash; // Mã token băm dùng cho liên kết xác nhận

    @Column(length = 10)
    private String otpCode; // Mã OTP gửi qua tin nhắn/email

    @Convert(converter = com.smartenglish.auth.converter.VerificationChannelConverter.class)
    @Column(length = 10)
    private VerificationChannel channel; // Kênh gửi mã: email hoặc sms

    private Short attempts; // Số lần nhập sai mã

    @Column(nullable = false)
    private OffsetDateTime expiresAt; // Thời điểm mã hết hạn

    private OffsetDateTime usedAt; // Thời điểm sử dụng mã thành công

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private OffsetDateTime createdAt; // Thời điểm khởi tạo mã
}