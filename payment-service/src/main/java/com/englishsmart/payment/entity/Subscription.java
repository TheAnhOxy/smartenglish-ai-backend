package com.englishsmart.payment.entity;

import com.englishsmart.payment.enums.SubscriptionStatus;
import com.englishsmart.payment.enums.SubscriptionStore;
import jakarta.persistence.*;
import lombok.*;

import java.time.OffsetDateTime;

@Entity
@Table(name = "subscriptions", schema = "payment")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Subscription {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // Khóa chính gói đăng ký

    @Column(nullable = false)
    private Long userId; // Người dùng sở hữu gói

    private Integer planId; // ID gói dịch vụ

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private SubscriptionStore store; // Cửa hàng/Kênh quản lý gia hạn

    @Column(columnDefinition = "TEXT")
    private String storeSubscriptionId; // ID thuê bao phía cửa hàng

    private OffsetDateTime currentPeriodStart; // Ngày bắt đầu chu kỳ cước

    private OffsetDateTime currentPeriodEnd; // Ngày kết thúc chu kỳ cước

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private SubscriptionStatus status; // Trạng thái gói: active, past_due, cancelled...

    private Boolean cancelAtPeriodEnd; // Cờ hủy tự động gia hạn khi hết kỳ

    private OffsetDateTime cancelledAt; // Thời điểm học viên thực hiện hủy

    @Column(columnDefinition = "TEXT")
    private String cancelReason; // Lý do ngừng sử dụng dịch vụ
}
