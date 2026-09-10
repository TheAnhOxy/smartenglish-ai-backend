package com.smartenglish.auth.entity;

import com.smartenglish.auth.enums.SubscriptionPlan;
import com.smartenglish.auth.enums.UserRole;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

@Entity
@Table(name = "users", schema = "auth")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // Khóa chính, định danh duy nhất user

    @Column(nullable = false, unique = true)
    private String email; // Email đăng nhập duy nhất

    @Column(length = 20, unique = true)
    private String phone; // Số điện thoại dùng xác thực/liên hệ

    @Column(columnDefinition = "TEXT")
    private String passwordHash; // Mật khẩu băm (null nếu dùng OAuth)

    @Column(length = 100)
    private String displayName; // Tên hiển thị người dùng

    @Column(columnDefinition = "TEXT")
    private String avatarUrl; // Đường dẫn ảnh đại diện

    @Convert(converter = com.smartenglish.auth.converter.UserRoleConverter.class)
    @Column(nullable = false, length = 20)
    private UserRole role; // Vai trò: admin, teacher, student

    @Convert(converter = com.smartenglish.auth.converter.SubscriptionPlanConverter.class)
    @Column(nullable = false, length = 20)
    private SubscriptionPlan plan; // Gói tài khoản hiện tại

    private OffsetDateTime planExpiresAt; // Ngày hết hạn gói Premium

    @Column(length = 5)
    private String cefrLevel; // Trình độ CEFR hiện tại (A1-C2)

    @Column(length = 50)
    private String targetGoal; // Mục tiêu học tập cá nhân

    @Column(length = 10)
    private String uiLanguage; // Ngôn ngữ giao diện người dùng

    @Column(length = 50)
    private String timezone; // Múi giờ hệ thống của người dùng

    @Column(length = 20)
    private String ttsVoice; // Giọng phát âm Text-To-Speech ưa thích

    @Column(precision = 3, scale = 2)
    private BigDecimal ttsSpeed; // Tốc độ phát âm Text-To-Speech

    @Column(nullable = false)
    private Boolean isActive; // Cờ trạng thái tài khoản hoạt động

    @Column(nullable = false)
    private Boolean isEmailVerified; // Cờ xác thực địa chỉ email

    private OffsetDateTime lastLoginAt; // Thời điểm đăng nhập gần nhất

    @Column(length = 50, unique = true)
    private String username; // Tên định danh công khai (handle)

    @Column(columnDefinition = "TEXT")
    private String bio; // Tiểu sử ngắn của người dùng

    @Column(length = 2)
    private String countryCode; // Mã quốc gia theo chuẩn ISO 2 ký tự

    @Column(length = 20, unique = true)
    private String referralCode; // Mã giới thiệu riêng để mời bạn bè

    @Column(name = "referred_by")
    private Long referredBy; // ID của người dùng đã giới thiệu

    private Short dailyGoalXp; // Mục tiêu điểm kinh nghiệm (XP) mỗi ngày

    private Boolean onboardingCompleted; // Cờ hoàn tất luồng khảo sát ban đầu

    private OffsetDateTime deletionRequestedAt; // Thời điểm yêu cầu hủy/xóa tài khoản

    private Short failedLoginAttempts; // Số lần đăng nhập thất bại liên tiếp

    private OffsetDateTime lockedUntil; // Thời điểm mở khóa nếu bị tạm khóa brute-force

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private OffsetDateTime createdAt; // Thời điểm khởi tạo bản ghi

    @UpdateTimestamp
    @Column(nullable = false)
    private OffsetDateTime updatedAt; // Thời điểm cập nhật bản ghi gần nhất

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<OAuthAccount> oauthAccounts;

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<RefreshToken> refreshTokens;

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<UserDevice> devices;
}